package com.earth2me.essentials.kits;

import java.util.Locale;

public final class KitCooldown {
    private KitCooldown() {
    }

    public static long getNextUse(final long lastTime, final double delaySeconds, final long nowMillis) {
        if (lastTime == 0L || lastTime > nowMillis) {
            return 0L;
        }

        if (delaySeconds < 0d) {
            return -1L;
        }

        final long nextUse = lastTime + getDelayMillis(delaySeconds);
        return nextUse < nowMillis ? 0L : nextUse;
    }

    public static boolean shouldImportTimestamp(final long lastTime, final double delaySeconds, final long nowMillis) {
        return lastTime > 0L && getNextUse(lastTime, delaySeconds, nowMillis) != 0L;
    }

    public static long getDelayMillis(final double delaySeconds) {
        return (long) (delaySeconds * 1000.0d);
    }

    public static String normalizeKitName(final String name) {
        return name.replace('.', '_').replace('/', '_').toLowerCase(Locale.ENGLISH);
    }
}
