package com.pmdeveloper.loomsound;

import java.util.Locale;

/**
 * Pure-Java layer gating, sleep countdown formatter, and gentle 60-second fade-out curve.
 */
public final class LoomCore {

    public static final int MAX_FREE_LAYERS = 2;
    public static final int CHANNEL_COUNT = 6;

    private LoomCore() {}

    public static int countActiveChannels(float[] levels) {
        if (levels == null) return 0;
        int c = 0;
        for (float v : levels) {
            if (v > 0.02f) c++;
        }
        return c;
    }

    public static boolean exceedsFreeLayers(float[] levels, boolean hasProOrPass) {
        if (hasProOrPass) return false;
        return countActiveChannels(levels) > MAX_FREE_LAYERS;
    }

    public static float fadeGain(int remainingSeconds, int fadeWindowSec) {
        if (remainingSeconds < 0) return 1f; // Continuous mode
        if (remainingSeconds == 0) return 0f;
        int w = Math.max(1, fadeWindowSec);
        if (remainingSeconds >= w) return 1f;
        return Math.max(0f, Math.min(1f, remainingSeconds / (float) w));
    }

    public static String formatCountdown(int remainingSeconds, boolean thai) {
        if (remainingSeconds < 0) {
            return thai ? "เล่นต่อเนื่องทั้งคืน" : "All Night Loop";
        }
        int m = remainingSeconds / 60;
        int s = remainingSeconds % 60;
        return String.format(Locale.US, "%02d:%02d", m, s);
    }
}
