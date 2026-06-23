package com.earth2me.essentials.kits;

import java.util.List;
import java.util.UUID;

public interface GlobalKitCooldownStore {
    GlobalKitCooldownStore DISABLED = new GlobalKitCooldownStore() {
        @Override
        public boolean isEnabled() {
            return false;
        }

        @Override
        public long getNextUse(final UUID playerUuid, final String kitName, final double delaySeconds, final long nowMillis) {
            return 0L;
        }

        @Override
        public KitCooldownClaim claim(final UUID playerUuid, final String kitName, final double delaySeconds, final long nowMillis) {
            return KitCooldownClaim.allowed(nowMillis);
        }

        @Override
        public void rollbackClaim(final UUID playerUuid, final String kitName, final long claimedTimestamp) {
        }

        @Override
        public void reset(final UUID playerUuid, final String kitName) {
        }

        @Override
        public void importTimestamp(final UUID playerUuid, final String kitName, final long lastUsed) {
        }

        @Override
        public void close() {
        }
    };

    static GlobalKitCooldownStore disabled() {
        return DISABLED;
    }

    boolean isEnabled();

    long getNextUse(UUID playerUuid, String kitName, double delaySeconds, long nowMillis) throws Exception;

    KitCooldownClaim claim(UUID playerUuid, String kitName, double delaySeconds, long nowMillis) throws Exception;

    void rollbackClaim(UUID playerUuid, String kitName, long claimedTimestamp) throws Exception;

    void reset(UUID playerUuid, String kitName) throws Exception;

    void importTimestamp(UUID playerUuid, String kitName, long lastUsed) throws Exception;

    default void importTimestamps(final List<KitCooldownTimestamp> timestamps) throws Exception {
        for (final KitCooldownTimestamp timestamp : timestamps) {
            importTimestamp(timestamp.getPlayerUuid(), timestamp.getKitName(), timestamp.getLastUsed());
        }
    }

    void close();
}
