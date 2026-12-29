package com.pyforge.app.core;

/** Battery Guard rule: below 5 percent and not on a charger. */
public final class BatteryPolicy {
    public static final int THRESHOLD_PERCENT = 5;

    private BatteryPolicy() { }

    public static boolean isCritical(int level, int scale, boolean plugged) {
        if (level < 0 || scale <= 0 || plugged) return false;
        return level * 100 < THRESHOLD_PERCENT * scale;
    }
}
