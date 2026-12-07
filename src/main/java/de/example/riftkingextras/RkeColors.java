package de.example.riftkingextras;

/** Shared color math (ARGB ints) for screens and HUDs. */
public final class RkeColors {
    private RkeColors() {}

    /** Linear mix of the RGB parts, t clamped to 0..1; the result has no alpha (0x00RRGGBB). */
    public static int rgb(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    /** Like {@link #rgb} but fully opaque. */
    public static int opaque(int a, int b, float t) {
        return 0xFF000000 | rgb(a, b, t);
    }

    /** Linear mix including the alpha part. */
    public static int argb(int a, int b, float t) {
        float k = Math.max(0f, Math.min(1f, t));
        int al = Math.round(((a >>> 24) & 255) * (1 - k) + ((b >>> 24) & 255) * k);
        return (al << 24) | rgb(a, b, k);
    }

    /** The color with a new alpha (0-255). */
    public static int withAlpha(int color, int alpha) {
        return (alpha << 24) | (color & 0xFFFFFF);
    }
}
