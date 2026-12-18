package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

/** Title, footer and accent color of the scoreboard, in the client style. */
public class ScoreboardTextPage extends ClientPage {
    private static final int[] PRESETS = {0xB060FF, 0x4D7CFF, 0x2DD4BF, 0x7BD88F, 0xE8C468, 0xE0524B, 0xFF7BC8, 0xFFFFFF};

    public ScoreboardTextPage(Screen parent) {
        super(parent, "Scoreboard texts");
    }

    @Override
    protected void build() {
        field("title", "Custom title, e.g. &6&lMy Board", ScoreboardConfig.customTitle, 64);
        field("footer", "Custom footer, e.g. &7play.example.net", ScoreboardConfig.customFooter, 64);
        field("accent", "#B060FF", ScoreboardConfig.accent, 7);
    }

    @Override
    protected void onEnter() {
        saveFields();
        ok("Saved.");
    }

    @Override
    protected int drawRows(GuiGraphicsExtractor g, int x0, int x1, int y, int mouseX, int mouseY) {
        int start = y;
        int fieldW = Math.min(220, (x1 - x0) - 120);

        label(g, "Color codes: &6 gold, &b aqua, &c red, &l bold, &r reset", x0 + 2, y + 2, TrackerHud.MUTED);
        y += 14;

        y += heading(g, "Title", x0, y);
        card(g, x0, x1, y, 24);
        label(g, "Use the Hypixel title", x0 + 8, y + 8, 0xFFFFFFFF);
        switchAt(g, "hypixelTitle", x1 - 8 - 24, y + 6, ScoreboardConfig.useHypixelTitle, () -> {
            ScoreboardConfig.useHypixelTitle = !ScoreboardConfig.useHypixelTitle;
            ScoreboardConfig.save();
        });
        y += 28;
        card(g, x0, x1, y, 24);
        label(g, "Show logo (crystal in front of the title)", x0 + 8, y + 8, 0xFFFFFFFF);
        switchAt(g, "showLogo", x1 - 8 - 24, y + 6, ScoreboardConfig.showLogo, () -> {
            ScoreboardConfig.showLogo = !ScoreboardConfig.showLogo;
            ScoreboardConfig.save();
        });
        y += 28;
        card(g, x0, x1, y, 24);
        label(g, "Own title", x0 + 8, y + 8, ScoreboardConfig.useHypixelTitle ? TrackerHud.MUTED : 0xFFFFFFFF);
        fieldAt("title", x1 - 6 - fieldW, y + 4, fieldW);
        y += 30;

        y += heading(g, "Footer", x0, y);
        card(g, x0, x1, y, 24);
        label(g, "Use an own footer", x0 + 8, y + 8, 0xFFFFFFFF);
        switchAt(g, "customFooter", x1 - 8 - 24, y + 6, ScoreboardConfig.useCustomFooter, () -> {
            ScoreboardConfig.useCustomFooter = !ScoreboardConfig.useCustomFooter;
            ScoreboardConfig.save();
        });
        y += 28;
        card(g, x0, x1, y, 24);
        label(g, "Own footer", x0 + 8, y + 8, ScoreboardConfig.useCustomFooter ? 0xFFFFFFFF : TrackerHud.MUTED);
        fieldAt("footer", x1 - 6 - fieldW, y + 4, fieldW);
        y += 30;

        y += heading(g, "Accent color (line under the title)", x0, y);
        card(g, x0, x1, y, 24);
        int sx = x0 + 8;
        int current = accentRgb();
        for (int color : PRESETS) {
            final int c = color;
            TrackerHud.rrect(g, sx, y + 6, sx + 12, y + 18, 0xFF000000 | c);
            if (c == current) TrackerHud.border(g, sx - 1, y + 5, sx + 13, y + 19, 0xFFFFFFFF);
            hit(sx, y + 6, 12, 12, () -> {
                ScoreboardConfig.accent = String.format("#%06X", c);
                setText("accent", ScoreboardConfig.accent);
                ScoreboardConfig.save();
            });
            sx += 15;
        }
        fieldAt("accent", x1 - 6 - 70, y + 4, 70);
        y += 28;
        return y - start;
    }

    private static int accentRgb() {
        String a = ScoreboardConfig.accent == null ? "" : ScoreboardConfig.accent.trim();
        return a.matches("#?[0-9A-Fa-f]{6}") ? Integer.parseInt(a.replace("#", ""), 16) : -1;
    }

    @Override
    protected void saveFields() {
        ScoreboardConfig.customTitle = text("title");
        ScoreboardConfig.footerSet(text("footer"));
        String accent = text("accent");
        if (accent.matches("#?[0-9A-Fa-f]{6}")) ScoreboardConfig.accent = accent.startsWith("#") ? accent : "#" + accent;
        ScoreboardConfig.save();
    }
}
