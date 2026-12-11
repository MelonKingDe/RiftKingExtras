package de.example.riftkingextras;

/** The look of HUDs, menus and the brand: Melon (green, default) or Rift (purple, the old RiftKingExtras look). */
public final class Theme {
    private Theme() {}

    static final String[] NAMES = {"Melon", "Rift", "Rind"};
    static final int MELON_GREEN = 0xFF2BD67B, RIFT_PURPLE = 0xFFB060FF;

    public static boolean melon() {
        return MiscConfig.theme != 1;
    }

    /** The quiet Melon look: neutral surfaces and hairlines, the accent only as a small mark on what is selected. */
    public static boolean rind() {
        return MiscConfig.theme == 2;
    }

    /** Text roles and surfaces of the Rind look (graphite with a hint of green). */
    public static final int TEXT = 0xFFE8ECE9, TEXT2 = 0xFF98A29C, TEXT3 = 0xFF5C6560;
    public static final int HAIRLINE = 0x1AE8F0EA, HAIRLINE_HOVER = 0x30E8F0EA, STEP = 0x14E8F0EA;

    /** True for a clearly colored green, cyan or violet (the accent family), not for grays, reds, golds. */
    private static boolean accentish(int argb) {
        int r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
        int max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        if (max - min < 40) return false;
        if (max == r) return false; // reds, oranges, golds, pinks keep their meaning
        return true;
    }

    /** Color for a 1px outline: in the Rind look colored outlines become a quiet hairline. */
    public static int line(int argb) {
        if (rind() && accentish(argb)) return ((argb >>> 24) >= 0xF0 ? HAIRLINE_HOVER : HAIRLINE);
        return tint(argb);
    }

    /** Color for a filled shape: in the Rind look see-through accent washes become a neutral surface step. */
    public static int fill(int argb) {
        if (rind() && (argb >>> 24) < 0x90 && accentish(argb)) return STEP;
        return tint(argb);
    }

    /** A label as written in the Rind look: sentence case instead of SHOUTING CAPS. */
    public static String label(String s) {
        if (!rind() || s == null || s.isEmpty() || !s.equals(s.toUpperCase(java.util.Locale.ROOT))) return s;
        String low = s.toLowerCase(java.util.Locale.ROOT);
        return Character.toUpperCase(low.charAt(0)) + low.substring(1);
    }

    /** The Rind mark: a short 2px accent bar on the left edge of a selected element. */
    public static void markLeft(net.minecraft.client.gui.GuiGraphicsExtractor g, int x, int y0, int y1) {
        int inset = Math.max(2, (y1 - y0) / 5);
        g.fill(x, y0 + inset, x + 2, y1 - inset, accent());
    }

    /** The Rind mark on the top edge (for tabs along the top). */
    public static void markTop(net.minecraft.client.gui.GuiGraphicsExtractor g, int x0, int x1, int y) {
        int inset = Math.max(2, (x1 - x0) / 5);
        g.fill(x0 + inset, y, x1 - inset, y + 2, accent());
    }

    /** The accent color of the current theme (ARGB). */
    public static int accent() {
        int preset = FunExtras.presetAccent();
        if (preset != 0 && !MiscConfig.chromaAccent) return preset;
        if (MiscConfig.chromaAccent) {
            float h = (System.currentTimeMillis() % 8000L) / 8000f;
            return 0xFF000000 | (java.awt.Color.HSBtoRGB(h, 0.62f, 0.9f) & 0xFFFFFF);
        }
        return melon() ? MELON_GREEN : RIFT_PURPLE;
    }

    /** The violet colors of the Rift look and their green counterparts in the Melon theme (RGB). */
    private static final int[][] SWAP = {
            {0xB060FF, 0x2BD67B}, {0xC890FF, 0x7CFFB4}, {0x8A4FD8, 0x1F9E5A}, {0xD9C8FF, 0xC8F0DC}, {0xC9B4F0, 0xA8E6C4},
            {0x3C2560, 0x1E4030}, {0x120A1E, 0x0A140F}, {0x1E1230, 0x0E1A14}, {0x6A2AB0, 0x17784A}, {0x5A2A9A, 0x1F9E5A}};

    /** A violet UI color turned green in the Melon theme (alpha stays); any other color is returned as it is. */
    public static int tint(int argb) {
        if (!melon()) return argb;
        int rgb = argb & 0xFFFFFF;
        for (int[] s : SWAP) if (s[0] == rgb) return (argb & 0xFF000000) | s[1];
        Integer cached = CACHE.get(rgb);
        if (cached == null) {
            cached = violetToGreen(rgb);
            if (CACHE.size() > 4096) CACHE.clear();
            CACHE.put(rgb, cached);
        }
        return (argb & 0xFF000000) | cached;
    }

    private static final java.util.Map<Integer, Integer> CACHE = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Any violet of the old look (hue about 245 to 290 degrees, also the dark gray-violets of buttons) turned into the
     * same shade of green. Magenta and pink (rarity colors) are left alone.
     */
    private static int violetToGreen(int rgb) {
        float r = ((rgb >> 16) & 255) / 255f, g = ((rgb >> 8) & 255) / 255f, b = (rgb & 255) / 255f;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), d = max - min;
        if (d < 0.035f) return rgb; // gray
        float h;
        if (max == r) h = ((g - b) / d) % 6f;
        else if (max == g) h = (b - r) / d + 2f;
        else h = (r - g) / d + 4f;
        h /= 6f;
        if (h < 0) h += 1f;
        if (h < 0.68f || h > 0.81f) return rgb;
        float l = (max + min) / 2f, s = d / (1f - Math.abs(2f * l - 1f));
        float nh = h - 0.757f + 0.41f; // the violet B060FF lands on the melon green
        float c = (1f - Math.abs(2f * l - 1f)) * s, x = c * (1f - Math.abs((nh * 6f) % 2f - 1f)), m = l - c / 2f;
        float rr, gg, bb;
        int sector = (int) (nh * 6f);
        switch (sector) {
            case 0 -> { rr = c; gg = x; bb = 0; }
            case 1 -> { rr = x; gg = c; bb = 0; }
            case 2 -> { rr = 0; gg = c; bb = x; }
            case 3 -> { rr = 0; gg = x; bb = c; }
            case 4 -> { rr = x; gg = 0; bb = c; }
            default -> { rr = c; gg = 0; bb = x; }
        }
        int ri = Math.round((rr + m) * 255), gi = Math.round((gg + m) * 255), bi = Math.round((bb + m) * 255);
        return Math.max(0, Math.min(255, ri)) << 16 | Math.max(0, Math.min(255, gi)) << 8 | Math.max(0, Math.min(255, bi));
    }
}
