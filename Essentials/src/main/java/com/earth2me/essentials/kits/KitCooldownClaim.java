package com.earth2me.essentials.kits;

public final class KitCooldownClaim {
    private final boolean allowed;
    private final long nextUse;
    private final long claimedTimestamp;

    private KitCooldownClaim(final boolean allowed, final long nextUse, final long claimedTimestamp) {
        this.allowed = allowed;
        this.nextUse = nextUse;
        this.claimedTimestamp = claimedTimestamp;
    }

    public static KitCooldownClaim allowed(final long claimedTimestamp) {
        return new KitCooldownClaim(true, 0L, claimedTimestamp);
    }

    public static KitCooldownClaim denied(final long nextUse) {
        return new KitCooldownClaim(false, nextUse, 0L);
    }

    public boolean isAllowed() {
        return allowed;
    }

    public long getNextUse() {
        return nextUse;
    }

    public long getClaimedTimestamp() {
        return claimedTimestamp;
    }
}
