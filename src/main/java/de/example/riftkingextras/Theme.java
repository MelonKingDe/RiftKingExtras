package de.example.riftkingextras;

/** The look of HUDs, menus and the brand: Melon (green, default) or Rift (purple, the old RiftKingExtras look). */
public final class Theme {
    private Theme() {}

    static final String[] NAMES = {"Melon", "Rift"};
    static final int MELON_GREEN = 0xFF2BD67B, RIFT_PURPLE = 0xFFB060FF;

    public static boolean melon() {
        return MiscConfig.theme == 0;
    }

    /** The accent color of the current theme (ARGB). */
    public static int accent() {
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
        return argb;
    }
}
