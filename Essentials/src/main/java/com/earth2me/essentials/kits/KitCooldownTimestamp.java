package com.earth2me.essentials.kits;

import java.util.UUID;

public final class KitCooldownTimestamp {
    private final UUID playerUuid;
    private final String kitName;
    private final long lastUsed;

    public KitCooldownTimestamp(final UUID playerUuid, final String kitName, final long lastUsed) {
        this.playerUuid = playerUuid;
        this.kitName = kitName;
        this.lastUsed = lastUsed;
    }

    public UUID getPlayerUuid() {
        return playerUuid;
    }

    public String getKitName() {
        return kitName;
    }

    public long getLastUsed() {
        return lastUsed;
    }
}
