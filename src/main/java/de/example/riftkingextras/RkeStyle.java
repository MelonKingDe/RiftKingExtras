package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The RiftKingExtras look for code outside this package (the dye features): panels like the other HUDs. */
public final class RkeStyle {
    public static final int ACCENT = 0xFFB060FF;

    private RkeStyle() {}

    /** A dark rounded panel with a thin border and the glow border (if it is on), like every RKE HUD. */
    public static void panel(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2) {
        TrackerHud.rrect(g, x1, y1, x2, y2, 0xCC0E0E14);
        TrackerHud.border(g, x1, y1, x2, y2, 0x33FFFFFF);
        GlowBorder.decorate(g, x1, y1, x2 - x1, y2 - y1, "dyes");
    }

    /** The glow border of the RKE HUDs around (x, y, w, h), if it is switched on. */
    public static void glow(GuiGraphicsExtractor g, int x, int y, int w, int h, String feature) {
        GlowBorder.decorate(g, x, y, w, h, feature);
    }

    /** A button in the settings style (no glow). */
    public static void button(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2) {
        TrackerHud.rrect(g, x1, y1, x2, y2, 0xE01A1424);
        TrackerHud.border(g, x1, y1, x2, y2, Theme.tint(0x66B060FF));
    }

    /** A card inside a panel; highlighted in the accent color when hovered. */
    public static void card(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, boolean hover) {
        TrackerHud.rrect(g, x1, y1, x2, y2, hover ? Theme.tint(0x40B060FF) : 0x14FFFFFF);
        if (hover) TrackerHud.border(g, x1, y1, x2, y2, Theme.tint(ACCENT));
    }
}
