package com.github.tartaricacid.touhoulittlemaid.util;

/**
 * 26.4 移除了 {@code Mth.clamp}，这里补上常用重载，避免大量调用点散落手写 Math.min/Math.max。
 */
public final class MathUtil {
    private MathUtil() {
    }

    public static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    public static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
