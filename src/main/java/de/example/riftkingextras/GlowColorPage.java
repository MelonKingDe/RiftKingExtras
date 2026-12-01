package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

/** Any color for the glow border as #RRGGBB, with a live preview, in the client style. */
public class GlowColorPage extends ClientPage {
    private static final int[] PRESETS = {0xB060FF, 0x4D7CFF, 0x2DD4BF, 0x7BD88F, 0xE8C468, 0xE0524B, 0xFF7BC8, 0xFFFFFF};

    public GlowColorPage(Screen parent) {
        super(parent, "Glow color");
    }

    @Override
    protected void build() {
        field("color", "#RRGGBB", RkeConfig.glowColor, 7);
    }

    @Override
    protected void onEnter() {
        apply();
    }

    private void apply() {
        String c = text("color");
        if (c.matches("#?[0-9A-Fa-f]{6}")) {
            RkeConfig.glowColor = c.startsWith("#") ? c.toUpperCase() : "#" + c.toUpperCase();
            RkeConfig.save();
            ok("Color saved.");
        } else {
            error("Use six hex digits, e.g. #B060FF");
        }
    }

    @Override
    protected int drawRows(GuiGraphicsExtractor g, int x0, int x1, int y, int mouseX, int mouseY) {
        int start = y;

        y += heading(g, "Presets", x0, y);
        card(g, x0, x1, y, 24);
        int sx = x0 + 8, current = GlowBorder.rgb();
        for (int color : PRESETS) {
            final int c = color;
            TrackerHud.rrect(g, sx, y + 6, sx + 12, y + 18, 0xFF000000 | c);
            if (c == current) TrackerHud.border(g, sx - 1, y + 5, sx + 13, y + 19, 0xFFFFFFFF);
            hit(sx, y + 6, 12, 12, () -> {
                RkeConfig.glowColor = String.format("#%06X", c);
                setText("color", RkeConfig.glowColor);
                RkeConfig.save();
            });
            sx += 15;
        }
        y += 30;

        y += heading(g, "Own color", x0, y);
        card(g, x0, x1, y, 24);
        label(g, "Hex color", x0 + 8, y + 8, 0xFFFFFFFF);
        int applyX = buttonRight(g, x1 - 6, y + 4, "Apply", mouseX, mouseY, this::apply);
        fieldAt("color", applyX - 6 - 80, y + 4, 80);
        y += 30;

        // preview: a small panel with the glow as it looks in the game
        y += heading(g, "Preview", x0, y);
        int pw = Math.min(180, x1 - x0 - 20), ph = 44;
        int px = x0 + (x1 - x0 - pw) / 2, py = y + 8;
        TrackerHud.rrect(g, px, py, px + pw, py + ph, 0xCC0E0E14);
        TrackerHud.border(g, px, py, px + pw, py + ph, 0x33FFFFFF);
        boolean was = RkeConfig.glowEnabled;
        RkeConfig.glowEnabled = true; // the preview shows the glow even while it is switched off
        GlowBorder.decorate(g, px, py, pw, ph, "preview");
        RkeConfig.glowEnabled = was;
        String text = "RIFTKING EXTRAS";
        label(g, text, px + (pw - this.font.width(text)) / 2, py + ph / 2 - 4, 0xFFFFFFFF);
        y += ph + 16;
        return y - start;
    }

    @Override
    protected void saveFields() {
        String c = text("color");
        if (c.matches("#?[0-9A-Fa-f]{6}")) RkeConfig.glowColor = c.startsWith("#") ? c.toUpperCase() : "#" + c.toUpperCase();
        RkeConfig.save();
    }
}
