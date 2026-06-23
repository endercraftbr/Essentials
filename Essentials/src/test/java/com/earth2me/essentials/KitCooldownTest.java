package com.earth2me.essentials;

import com.earth2me.essentials.kits.GlobalKitCooldownStore;
import com.earth2me.essentials.kits.KitCooldown;
import com.earth2me.essentials.kits.KitCooldownClaim;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class KitCooldownTest {
    @Test
    public void testNeverUsedKitIsAvailable() {
        assertEquals(0L, KitCooldown.getNextUse(0L, 3600.0d, 1_000L));
    }

    @Test
    public void testActiveDelayReturnsNextUseTimestamp() {
        assertEquals(61_000L, KitCooldown.getNextUse(1_000L, 60.0d, 30_000L));
    }

    @Test
    public void testExpiredDelayIsAvailable() {
        assertEquals(0L, KitCooldown.getNextUse(1_000L, 60.0d, 62_000L));
    }

    @Test
    public void testNegativeDelayIsOneTimeUse() {
        assertEquals(-1L, KitCooldown.getNextUse(1_000L, -1.0d, 2_000L));
    }

    @Test
    public void testFutureTimestampIsTreatedAsAvailable() {
        assertEquals(0L, KitCooldown.getNextUse(10_000L, 60.0d, 2_000L));
    }

    @Test
    public void testFractionalDelayUsesMilliseconds() {
        assertEquals(2_500L, KitCooldown.getNextUse(1_000L, 1.5d, 2_000L));
    }

    @Test
    public void testMigrationImportsActiveCooldown() {
        assertTrue(KitCooldown.shouldImportTimestamp(1_000L, 60.0d, 30_000L));
    }

    @Test
    public void testMigrationSkipsExpiredCooldown() {
        assertFalse(KitCooldown.shouldImportTimestamp(1_000L, 60.0d, 62_000L));
    }

    @Test
    public void testMigrationKeepsOneTimeKitClaim() {
        assertTrue(KitCooldown.shouldImportTimestamp(1_000L, -1.0d, 62_000L));
    }

    @Test
    public void testMigrationSkipsNeverUsedKit() {
        assertFalse(KitCooldown.shouldImportTimestamp(0L, -1.0d, 62_000L));
    }

    @Test
    public void testMigrationSkipsFutureTimestamp() {
        assertFalse(KitCooldown.shouldImportTimestamp(100_000L, -1.0d, 62_000L));
    }

    @Test
    public void testSharedStoreOnlyAllowsOneClaimDuringActiveCooldown() throws Exception {
        final GlobalKitCooldownStore store = new MemoryGlobalKitCooldownStore();
        final UUID uuid = UUID.fromString("00000000-0000-0000-0000-000000000001");

        final KitCooldownClaim first = store.claim(uuid, "Tools", 60.0d, 1_000L);
        final KitCooldownClaim second = store.claim(uuid, "tools", 60.0d, 1_001L);

        assertTrue(first.isAllowed());
        assertFalse(second.isAllowed());
        assertEquals(61_000L, second.getNextUse());
    }

    @Test
    public void testImportedTimestampKeepsNewestValue() throws Exception {
        final MemoryGlobalKitCooldownStore store = new MemoryGlobalKitCooldownStore();
        final UUID uuid = UUID.fromString("00000000-0000-0000-0000-000000000002");

        store.importTimestamp(uuid, "starter", 10_000L);
        store.importTimestamp(uuid, "starter", 5_000L);

        assertEquals(-1L, store.getNextUse(uuid, "starter", -1.0d, 20_000L));
        assertEquals(70_000L, store.getNextUse(uuid, "starter", 60.0d, 20_000L));
    }

    private static final class MemoryGlobalKitCooldownStore implements GlobalKitCooldownStore {
        private final Map<String, Long> timestamps = new HashMap<>();

        @Override
        public boolean isEnabled() {
            return true;
        }

        @Override
        public synchronized long getNextUse(final UUID playerUuid, final String kitName, final double delaySeconds, final long nowMillis) {
            return KitCooldown.getNextUse(getLastUsed(playerUuid, kitName), delaySeconds, nowMillis);
        }

        @Override
        public synchronized KitCooldownClaim claim(final UUID playerUuid, final String kitName, final double delaySeconds, final long nowMillis) {
            final long nextUse = getNextUse(playerUuid, kitName, delaySeconds, nowMillis);
            if (nextUse != 0L) {
                return KitCooldownClaim.denied(nextUse);
            }

            timestamps.put(key(playerUuid, kitName), nowMillis);
            return KitCooldownClaim.allowed(nowMillis);
        }

        @Override
        public synchronized void rollbackClaim(final UUID playerUuid, final String kitName, final long claimedTimestamp) {
            final String key = key(playerUuid, kitName);
            if (timestamps.getOrDefault(key, 0L) == claimedTimestamp) {
                timestamps.remove(key);
            }
        }

        @Override
        public synchronized void reset(final UUID playerUuid, final String kitName) {
            timestamps.remove(key(playerUuid, kitName));
        }

        @Override
        public synchronized void importTimestamp(final UUID playerUuid, final String kitName, final long lastUsed) {
            final String key = key(playerUuid, kitName);
            timestamps.put(key, Math.max(timestamps.getOrDefault(key, 0L), lastUsed));
        }

        @Override
        public void close() {
        }

        private long getLastUsed(final UUID playerUuid, final String kitName) {
            return timestamps.getOrDefault(key(playerUuid, kitName), 0L);
        }

        private String key(final UUID playerUuid, final String kitName) {
            return playerUuid + ":" + KitCooldown.normalizeKitName(kitName);
        }
    }
}
