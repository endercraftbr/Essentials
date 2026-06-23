package com.earth2me.essentials.kits;

import java.sql.SQLException;
import java.util.UUID;

public class UnavailableGlobalKitCooldownStore implements GlobalKitCooldownStore {
    private final Exception cause;

    public UnavailableGlobalKitCooldownStore(final Exception cause) {
        this.cause = cause;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public long getNextUse(final UUID playerUuid, final String kitName, final double delaySeconds, final long nowMillis) throws Exception {
        throw unavailable();
    }

    @Override
    public KitCooldownClaim claim(final UUID playerUuid, final String kitName, final double delaySeconds, final long nowMillis) throws Exception {
        throw unavailable();
    }

    @Override
    public void rollbackClaim(final UUID playerUuid, final String kitName, final long claimedTimestamp) throws Exception {
        throw unavailable();
    }

    @Override
    public void reset(final UUID playerUuid, final String kitName) throws Exception {
        throw unavailable();
    }

    @Override
    public void importTimestamp(final UUID playerUuid, final String kitName, final long lastUsed) throws Exception {
        throw unavailable();
    }

    @Override
    public void close() {
    }

    private SQLException unavailable() {
        return new SQLException("Global kit cooldown storage is unavailable", cause);
    }
}
