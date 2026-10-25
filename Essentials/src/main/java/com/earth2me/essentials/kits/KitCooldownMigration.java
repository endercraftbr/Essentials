package com.earth2me.essentials.kits;

import com.earth2me.essentials.CommandSource;
import com.earth2me.essentials.Essentials;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

import java.io.File;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;

public class KitCooldownMigration {
    public static final int DEFAULT_BATCH_SIZE = 1000;
    public static final int MAX_BATCH_SIZE = 10000;
    private static final int IMPORT_BATCH_SIZE = 1000;

    private final Essentials ess;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private volatile boolean cancelled = false;
    private volatile MigrationProgress progress = new MigrationProgress();

    public KitCooldownMigration(final Essentials ess) {
        this.ess = ess;
    }

    public boolean start(final CommandSource sender, final int batchSize) {
        final GlobalKitCooldownStore store = ess.getGlobalKitCooldownStore();
        if (!store.isEnabled()) {
            sender.sendTl("kitCooldownMigrationDisabled");
            return false;
        }
        if (store instanceof UnavailableGlobalKitCooldownStore) {
            sender.sendTl("kitCooldownMigrationUnavailable");
            return false;
        }
        if (!running.compareAndSet(false, true)) {
            sendStatus(sender);
            return false;
        }

        final Map<String, Double> kitDelays = snapshotKitDelays();
        cancelled = false;
        progress = new MigrationProgress();
        sender.sendTl("kitCooldownMigrationStarted", batchSize, kitDelays.size());
        ess.runTaskAsynchronously(() -> runMigration(sender, store, kitDelays, batchSize));
        return true;
    }

    public void sendStatus(final CommandSource sender) {
        final MigrationProgress current = progress;
        if (!running.get()) {
            sender.sendTl("kitCooldownMigrationIdle");
            return;
        }
        sender.sendTl("kitCooldownMigrationProgress", current.filesScanned.get(), current.recordsScanned.get(), current.imported.get(), current.skippedExpired.get(), current.skippedUnknown.get(), current.failedFiles.get());
    }

    public void cancel() {
        cancelled = true;
    }

    public boolean isRunning() {
        return running.get();
    }

    private Map<String, Double> snapshotKitDelays() {
        final Map<String, Double> delays = new HashMap<>();
        for (final String kitName : ess.getKits().getKitKeys()) {
            final Map<String, Object> kit = ess.getKits().getKit(kitName);
            if (kit == null) {
                continue;
            }

            final Double delay = getDelay(kit);
            if (delay == null) {
                ess.getLogger().warning("Skipping kit cooldown migration for kit '" + kitName + "' because its delay is invalid.");
                continue;
            }
            delays.put(KitCooldown.normalizeKitName(kitName), delay);
        }
        return delays;
    }

    private Double getDelay(final Map<String, Object> kit) {
        final Object delay = kit.get("delay");
        if (delay == null) {
            return 0.0d;
        }
        if (delay instanceof Number) {
            return ((Number) delay).doubleValue();
        }
        try {
            return Double.parseDouble(String.valueOf(delay));
        } catch (final NumberFormatException ignored) {
            return null;
        }
    }

    private void runMigration(final CommandSource sender, final GlobalKitCooldownStore store, final Map<String, Double> kitDelays, final int batchSize) {
        try {
            final File userdataFolder = new File(ess.getDataFolder(), "userdata");
            if (!userdataFolder.isDirectory()) {
                finish(sender);
                return;
            }

            int batchCount = 0;
            final List<KitCooldownTimestamp> pendingImports = new ArrayList<>();
            try (DirectoryStream<Path> files = Files.newDirectoryStream(userdataFolder.toPath(), "*.yml")) {
                for (final Path file : files) {
                    if (cancelled) {
                        finish(sender);
                        return;
                    }

                    scanUserdataFile(file, kitDelays, pendingImports);
                    if (pendingImports.size() >= IMPORT_BATCH_SIZE) {
                        flushImports(store, pendingImports);
                    }

                    batchCount++;
                    if (batchCount >= batchSize) {
                        batchCount = 0;
                        flushImports(store, pendingImports);
                        sendProgress(sender);
                        Thread.sleep(5L);
                    }
                }
            }

            flushImports(store, pendingImports);
            finish(sender);
        } catch (final InterruptedException e) {
            Thread.currentThread().interrupt();
            finish(sender);
        } catch (final Exception e) {
            ess.getLogger().log(Level.SEVERE, "Kit cooldown migration failed.", e);
            sendSync(sender, "kitCooldownMigrationFailed", e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
        } finally {
            running.set(false);
        }
    }

    private void scanUserdataFile(final Path file, final Map<String, Double> kitDelays, final List<KitCooldownTimestamp> pendingImports) {
        progress.filesScanned.incrementAndGet();
        final UUID playerUuid;
        try {
            playerUuid = getUuid(file);
        } catch (final IllegalArgumentException e) {
            progress.failedFiles.incrementAndGet();
            return;
        }

        try {
            final YamlConfigurationLoader loader = YamlConfigurationLoader.builder().file(file.toFile()).build();
            final CommentedConfigurationNode kits = loader.load().node("timestamps", "kits");
            if (!kits.isMap()) {
                return;
            }

            for (final Map.Entry<Object, CommentedConfigurationNode> entry : kits.childrenMap().entrySet()) {
                progress.recordsScanned.incrementAndGet();
                final String kitName = KitCooldown.normalizeKitName(String.valueOf(entry.getKey()));
                final Double delay = kitDelays.get(kitName);
                if (delay == null) {
                    progress.skippedUnknown.incrementAndGet();
                    continue;
                }

                final long lastUsed = entry.getValue().getLong(0L);
                if (!KitCooldown.shouldImportTimestamp(lastUsed, delay, System.currentTimeMillis())) {
                    progress.skippedExpired.incrementAndGet();
                    continue;
                }

                pendingImports.add(new KitCooldownTimestamp(playerUuid, kitName, lastUsed));
            }
        } catch (final Exception e) {
            progress.failedFiles.incrementAndGet();
            ess.getLogger().log(Level.WARNING, "Failed to migrate kit cooldowns from " + file + ".", e);
        }
    }

    private void flushImports(final GlobalKitCooldownStore store, final List<KitCooldownTimestamp> pendingImports) throws Exception {
        if (pendingImports.isEmpty()) {
            return;
        }

        store.importTimestamps(pendingImports);
        progress.imported.addAndGet(pendingImports.size());
        pendingImports.clear();
    }

    private UUID getUuid(final Path file) {
        final String fileName = file.getFileName().toString();
        final int extension = fileName.toLowerCase(Locale.ENGLISH).lastIndexOf(".yml");
        if (extension <= 0) {
            throw new IllegalArgumentException("Not a userdata YAML file: " + fileName);
        }
        final String uuid = fileName.substring(0, extension);
        return UUID.fromString(uuid);
    }

    private void sendProgress(final CommandSource sender) {
        final MigrationProgress current = progress;
        ess.getLogger().info("Kit cooldown migration progress: files=" + current.filesScanned.get()
                + ", records=" + current.recordsScanned.get()
                + ", imported=" + current.imported.get()
                + ", skippedExpired=" + current.skippedExpired.get()
                + ", skippedUnknown=" + current.skippedUnknown.get()
                + ", failedFiles=" + current.failedFiles.get());
        sendSync(sender, "kitCooldownMigrationProgress", current.filesScanned.get(), current.recordsScanned.get(), current.imported.get(), current.skippedExpired.get(), current.skippedUnknown.get(), current.failedFiles.get());
    }

    private void finish(final CommandSource sender) {
        final MigrationProgress current = progress;
        if (cancelled) {
            sendSync(sender, "kitCooldownMigrationCancelled", current.filesScanned.get(), current.recordsScanned.get(), current.imported.get(), current.failedFiles.get());
            return;
        }
        sendSync(sender, "kitCooldownMigrationFinished", current.filesScanned.get(), current.recordsScanned.get(), current.imported.get(), current.skippedExpired.get(), current.skippedUnknown.get(), current.failedFiles.get());
    }

    private void sendSync(final CommandSource sender, final String message, final Object... args) {
        final Runnable send = () -> sender.sendTl(message, args);
        if (sender.isPlayer() && sender.getPlayer() != null) {
            ess.scheduleEntityDelayedTask(sender.getPlayer(), send);
        } else {
            ess.scheduleGlobalDelayedTask(send);
        }
    }

    private static final class MigrationProgress {
        private final AtomicLong filesScanned = new AtomicLong();
        private final AtomicLong recordsScanned = new AtomicLong();
        private final AtomicLong imported = new AtomicLong();
        private final AtomicLong skippedExpired = new AtomicLong();
        private final AtomicLong skippedUnknown = new AtomicLong();
        private final AtomicLong failedFiles = new AtomicLong();
    }
}
