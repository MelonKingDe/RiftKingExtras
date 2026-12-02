package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.HashMap;
import java.util.Map;

/**
 * The loading screen in the RKE style (game start and resource reloads). At that time no textures and no font are
 * loaded yet, so everything is drawn from plain rectangles: the crystal, a small pixel font and the progress bar.
 */
public final class RkeLoading {
    private static final Map<Character, String[]> GLYPHS = new HashMap<>();

    static {
        glyph('A', " ### ", "#   #", "#   #", "#####", "#   #", "#   #", "#   #");
        glyph('D', "#### ", "#   #", "#   #", "#   #", "#   #", "#   #", "#### ");
        glyph('E', "#####", "#    ", "#    ", "#### ", "#    ", "#    ", "#####");
        glyph('F', "#####", "#    ", "#    ", "#### ", "#    ", "#    ", "#    ");
        glyph('G', " ####", "#    ", "#    ", "#  ##", "#   #", "#   #", " ### ");
        glyph('I', "#####", "  #  ", "  #  ", "  #  ", "  #  ", "  #  ", "#####");
        glyph('K', "#   #", "#  # ", "# #  ", "##   ", "# #  ", "#  # ", "#   #");
        glyph('L', "#    ", "#    ", "#    ", "#    ", "#    ", "#    ", "#####");
        glyph('N', "#   #", "##  #", "# # #", "#  ##", "#   #", "#   #", "#   #");
        glyph('O', " ### ", "#   #", "#   #", "#   #", "#   #", "#   #", " ### ");
        glyph('R', "#### ", "#   #", "#   #", "#### ", "# #  ", "#  # ", "#   #");
        glyph('S', " ####", "#    ", "#    ", " ### ", "    #", "    #", "#### ");
        glyph('T', "#####", "  #  ", "  #  ", "  #  ", "  #  ", "  #  ", "  #  ");
        glyph('X', "#   #", "#   #", " # # ", "  #  ", " # # ", "#   #", "#   #");
        glyph('0', " ### ", "#   #", "#  ##", "# # #", "##  #", "#   #", " ### ");
        glyph('1', "  #  ", " ##  ", "  #  ", "  #  ", "  #  ", "  #  ", " ### ");
        glyph('2', " ### ", "#   #", "    #", "   # ", "  #  ", " #   ", "#####");
        glyph('3', "#### ", "    #", "    #", " ### ", "    #", "    #", "#### ");
        glyph('4', "#   #", "#   #", "#   #", "#####", "    #", "    #", "    #");
        glyph('5', "#####", "#    ", "#### ", "    #", "    #", "#   #", " ### ");
        glyph('6', " ### ", "#    ", "#    ", "#### ", "#   #", "#   #", " ### ");
        glyph('7', "#####", "    #", "   # ", "  #  ", " #   ", " #   ", " #   ");
        glyph('8', " ### ", "#   #", "#   #", " ### ", "#   #", "#   #", " ### ");
        glyph('9', " ### ", "#   #", "#   #", " ####", "    #", "    #", " ### ");
        glyph('%', "##  #", "##  #", "   # ", "  #  ", " #   ", "#  ##", "#  ##");
        glyph('.', "     ", "     ", "     ", "     ", "     ", " ##  ", " ##  ");
        glyph(' ', "     ", "     ", "     ", "     ", "     ", "     ", "     ");
    }

    private static void glyph(char c, String... rows) {
        GLYPHS.put(c, rows);
    }

    private RkeLoading() {}

    private static int a(float alpha, int rgb) {
        return Math.max(0, Math.min(255, Math.round(alpha * 255))) << 24 | (rgb & 0xFFFFFF);
    }

    private static int textWidth(String s, int px) {
        return s.length() * 6 * px - px;
    }

    private static void text(GuiGraphicsExtractor g, String s, int x, int y, int px, int color) {
        for (int i = 0; i < s.length(); i++) {
            String[] rows = GLYPHS.get(Character.toUpperCase(s.charAt(i)));
            if (rows == null) rows = GLYPHS.get(' ');
            for (int r = 0; r < 7; r++) {
                for (int c = 0; c < 5; c++) {
                    if (rows[r].charAt(c) == '#') {
                        int gx = x + (i * 6 + c) * px, gy = y + r * px;
                        g.fill(gx, gy, gx + px, gy + px, color);
                    }
                }
            }
        }
    }

    /** Draws the whole loading screen; alpha is the fade of the overlay, progress 0..1. */
    public static void draw(GuiGraphicsExtractor g, int w, int h, float progress, float alpha) {
        if (alpha <= 0.003f) return;
        float t = (System.currentTimeMillis() % 3_600_000L) / 1000f;

        // background: dark purple, a little lighter in the middle
        int bands = 32;
        for (int i = 0; i < bands; i++) {
            float k = Math.abs(i - bands / 2f) / (bands / 2f);
            int r = (int) (0x1A - 0x10 * k), gg = (int) (0x0C - 0x07 * k), b = (int) (0x2E - 0x1C * k);
            g.fill(0, i * h / bands, w, (i + 1) * h / bands, a(alpha, r << 16 | gg << 8 | b));
        }
        // floating splinters
        for (int i = 0; i < 26; i++) {
            float fx = (float) (((Math.sin(i * 12.9898) * 43758.5453) % 1 + 1) % 1);
            float sp = 0.02f + (i % 5) * 0.012f;
            float fy = 1f - ((t * sp + i * 0.173f) % 1f);
            int x = (int) (fx * w), y = (int) (fy * (h + 20)) - 10, s = 1 + i % 3;
            g.fill(x, y, x + s, y + s * 2, a(alpha * 0.35f, 0xD8B8FF));
        }

        int cx = w / 2, cy = (int) (h * 0.40f);
        int ch = (int) Math.max(40, Math.min(h * 0.26f, 130));
        float pulse = 0.5f + 0.5f * (float) Math.sin(t * 2.4f);

        // glow behind the crystal
        for (int k = 4; k >= 1; k--) {
            int r = ch * (5 + k) / 10;
            g.fill(cx - r, cy - r, cx + r, cy + r, a(alpha * (0.035f + 0.02f * pulse), 0xB060FF));
        }
        crystal(g, cx, cy, ch, alpha, t);

        // the name in pixel letters
        int px = Math.max(2, ch / 34);
        String name = "RIFTKING EXTRAS";
        int ty = cy + ch / 2 + ch / 5;
        text(g, name, cx - textWidth(name, px) / 2 + px, ty + px, px, a(alpha * 0.5f, 0x2A0F4A)); // shadow
        int split = name.indexOf(' ');
        text(g, name.substring(0, split), cx - textWidth(name, px) / 2, ty, px, a(alpha, 0xFFFFFF));
        text(g, name.substring(split + 1), cx - textWidth(name, px) / 2 + (split + 1) * 6 * px, ty, px, a(alpha, 0xB060FF));

        // progress bar with a moving shine
        int bw = Math.min(w - 60, 300), bh = Math.max(4, px * 2), bx = cx - bw / 2, by = ty + 7 * px + 18;
        g.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, a(alpha * 0.55f, 0x5A2A9A));
        g.fill(bx, by, bx + bw, by + bh, a(alpha * 0.85f, 0x0E0A16));
        int fill = Math.round(bw * Math.max(0f, Math.min(1f, progress)));
        for (int x = 0; x < fill; x += 2) {
            float k = x / (float) bw;
            int r = (int) (0x7A + (0xD8 - 0x7A) * k), gg = (int) (0x3A + (0x70 - 0x3A) * k), b = 0xFF;
            g.fill(bx + x, by, bx + Math.min(fill, x + 2), by + bh, a(alpha, r << 16 | gg << 8 | b));
        }
        if (fill > 6) {
            int shine = (int) ((t * 160) % (fill + 40)) - 20;
            for (int k = -10; k <= 10; k++) {
                int sx = bx + shine + k;
                if (sx < bx || sx >= bx + fill) continue;
                g.fill(sx, by, sx + 1, by + bh, a(alpha * 0.5f * (1f - Math.abs(k) / 10f), 0xFFFFFF));
            }
        }
        // "LOADING" with dots and the percentage
        int spx = Math.max(1, px / 2);
        String dots = ".".repeat(1 + (int) (t * 2.5f) % 3);
        String left = "LOADING" + dots;
        text(g, left, bx, by + bh + 8, spx, a(alpha * 0.8f, 0xC9B4F0));
        String pct = Math.round(Math.max(0f, Math.min(1f, progress)) * 100) + "%";
        text(g, pct, bx + bw - textWidth(pct, spx), by + bh + 8, spx, a(alpha * 0.8f, 0xC9B4F0));
    }

    /** The crystal: a pointed gem with a light and a dark half and a glowing rift through the middle. */
    private static void crystal(GuiGraphicsExtractor g, int cx, int cy, int h, float alpha, float t) {
        float half = h / 2f, wide = h * 0.36f;
        float pulse = 0.5f + 0.5f * (float) Math.sin(t * 2.4f);
        for (int y = (int) -half; y <= (int) half; y++) {
            float v = y / half; // -1 top .. 1 bottom
            float hw;
            if (v < -0.35f) hw = wide * (v + 1f) / 0.65f;            // top point
            else if (v < 0.45f) hw = wide * (1f - (v + 0.35f) * 0.12f); // body
            else hw = wide * 0.904f * (1f - (v - 0.45f) / 0.55f);     // bottom point
            if (hw <= 0.5f) continue;
            int left = Math.round(cx - hw), right = Math.round(cx + hw);
            boolean upper = v < -0.35f;
            // left half light, right half dark, the top left facet the lightest
            g.fill(left, cy + y, cx, cy + y + 1, a(alpha, upper ? 0xDCC8FF : 0xB57BFF));
            g.fill(cx, cy + y, right, cy + y + 1, a(alpha, upper ? 0x9A5CE8 : 0x7E3FD0));
        }
        // the rift through the middle, a bit longer than the gem, with a pulsing glow
        int top = Math.round(cy - half * 1.12f), bottom = Math.round(cy + half * 1.12f);
        g.fill(cx - 3, top, cx + 3, bottom, a(alpha * (0.12f + 0.12f * pulse), 0xE8C8FF));
        g.fill(cx - 1, top, cx + 1, bottom, a(alpha, 0xFFFFFF));
    }
}
