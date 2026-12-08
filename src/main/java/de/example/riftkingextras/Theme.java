package de.example.riftkingextras;

/** The look of HUDs, menus and the brand: Melon (green, default) or Rift (purple, the old RiftKingExtras look). */
final class Theme {
    private Theme() {}

    static final String[] NAMES = {"Melon", "Rift"};
    static final int MELON_GREEN = 0xFF2BD67B, RIFT_PURPLE = 0xFFB060FF;

    static boolean melon() {
        return MiscConfig.theme == 0;
    }

    /** The accent color of the current theme (ARGB). */
    static int accent() {
        return melon() ? MELON_GREEN : RIFT_PURPLE;
    }
}
