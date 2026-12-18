package de.example.riftkingextras.compat;

/** Mth.clamp for versions that no longer have it (same behaviour: no exception when min > max). */
public final class Maths {
    private Maths() {}

    public static int clamp(int v, int min, int max) {
        return v < min ? min : Math.min(v, max);
    }

    public static int clamp(long v, int min, int max) {
        return (int) (v < min ? min : Math.min(v, max));
    }

    public static float clamp(float v, float min, float max) {
        return v < min ? min : Math.min(v, max);
    }

    public static double clamp(double v, double min, double max) {
        return v < min ? min : Math.min(v, max);
    }
}
