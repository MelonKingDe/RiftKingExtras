package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.HashMap;
import java.util.Map;

/**
 * The MelonClient loading screen (game start and resource reloads). At that time no textures and no font are loaded
 * yet, so everything is drawn from plain rectangles: the melon logo as pixels, a small pixel font and the progress bar.
 */
public final class RkeLoading {
    private static final Map<Character, String[]> GLYPHS = new HashMap<>();

    static {
        glyph('A', " ### ", "#   #", "#   #", "#####", "#   #", "#   #", "#   #");
        glyph('B', "#### ", "#   #", "#   #", "#### ", "#   #", "#   #", "#### ");
        glyph('C', " ####", "#    ", "#    ", "#    ", "#    ", "#    ", " ####");
        glyph('H', "#   #", "#   #", "#   #", "#####", "#   #", "#   #", "#   #");
        glyph('M', "#   #", "## ##", "# # #", "# # #", "#   #", "#   #", "#   #");
        glyph('P', "#### ", "#   #", "#   #", "#### ", "#    ", "#    ", "#    ");
        glyph('U', "#   #", "#   #", "#   #", "#   #", "#   #", "#   #", " ### ");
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

    /** The melon logo as a 40 x 40 pixel mask. */
    private static final String[] MELON = {
            "........................................",
            "........#...............................",
            ".......###..............................",
            "......#####.............................",
            ".....#####..............................",
            ".....#####..............................",
            "....#####...............................",
            "....####....##..........................",
            "....####...###..........................",
            "...#####...####.........................",
            "...####...######........................",
            "...####...#######.......................",
            "...####...########......................",
            "...####..##...#####.....................",
            "..#####..##....#####....................",
            "..####...###..######....................",
            "..####...############...................",
            "..####...#############..................",
            "..#####..##############.................",
            "...####...##############................",
            "...####...##....#########...............",
            "...####...##...##########...............",
            "...####...##..############..............",
            "....####...################.............",
            "....####...#################............",
            "....#####...#######.#########...........",
            ".....####....#####..#####.####..........",
            ".....#####....####..#####..###..........",
            "......#####....###..#####..####.........",
            ".......#####....#########..#####........",
            ".......######.....##############........",
            "........######.......########...........",
            ".........######.........................",
            "..........#######.................#.....",
            "...........#########............####....",
            ".............###########...##########...",
            "..............#######################...",
            "................###################.....",
            "...................#############........",
            "........................................"};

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

        // background: almost black with a hint of green, a little lighter in the middle
        int bands = 32;
        for (int i = 0; i < bands; i++) {
            float k = Math.abs(i - bands / 2f) / (bands / 2f);
            int r = (int) (0x10 - 0x0A * k), gg = (int) (0x16 - 0x0D * k), b = (int) (0x14 - 0x0C * k);
            g.fill(0, i * h / bands, w, (i + 1) * h / bands, a(alpha, r << 16 | gg << 8 | b));
        }
        // floating splinters
        for (int i = 0; i < 26; i++) {
            float fx = (float) (((Math.sin(i * 12.9898) * 43758.5453) % 1 + 1) % 1);
            float sp = 0.02f + (i % 5) * 0.012f;
            float fy = 1f - ((t * sp + i * 0.173f) % 1f);
            int x = (int) (fx * w), y = (int) (fy * (h + 20)) - 10, s = 1 + i % 3;
            g.fill(x, y, x + s, y + s, a(alpha * 0.30f, 0x2BD67B));
        }

        int cx = w / 2, cy = (int) (h * 0.40f);
        int ch = (int) Math.max(40, Math.min(h * 0.26f, 130));
        float pulse = 0.5f + 0.5f * (float) Math.sin(t * 2.4f);

        // soft glow behind the melon
        for (int k = 4; k >= 1; k--) { // round, soft: stacked discs drawn in thin strips
            int r = ch * (5 + k) / 10;
            int color = a(alpha * (0.025f + 0.015f * pulse), 0x2BD67B);
            for (int dy = -r; dy < r; dy += 2) {
                int half = (int) Math.sqrt(Math.max(0, r * r - (dy + 1) * (dy + 1)));
                if (half > 0) g.fill(cx - half, cy + dy, cx + half, cy + dy + 2, color);
            }
        }
        melon(g, cx, cy, ch, alpha);

        // the name in pixel letters
        int px = Math.max(2, ch / 34);
        String name = "MELON CLIENT";
        int ty = cy + ch / 2 + ch / 5;
        text(g, name, cx - textWidth(name, px) / 2 + px, ty + px, px, a(alpha * 0.5f, 0x05120B)); // shadow
        int split = name.indexOf(' ');
        text(g, name.substring(0, split), cx - textWidth(name, px) / 2, ty, px, a(alpha, 0xFFFFFF));
        text(g, name.substring(split + 1), cx - textWidth(name, px) / 2 + (split + 1) * 6 * px, ty, px, a(alpha, 0x2BD67B));

        // progress bar with a moving shine
        int bw = Math.min(w - 60, 300), bh = Math.max(4, px * 2), bx = cx - bw / 2, by = ty + 7 * px + 18;
        g.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, a(alpha * 0.55f, 0x1F9E5A));
        g.fill(bx, by, bx + bw, by + bh, a(alpha * 0.85f, 0x08100C));
        int fill = Math.round(bw * Math.max(0f, Math.min(1f, progress)));
        for (int x = 0; x < fill; x += 2) {
            float k = x / (float) bw;
            int r = (int) (0x1A + (0x7C - 0x1A) * k), gg = (int) (0xA8 + (0xFF - 0xA8) * k), b = (int) (0x5C + (0xB4 - 0x5C) * k);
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
        text(g, left, bx, by + bh + 8, spx, a(alpha * 0.8f, 0xA8E6C4));
        String pct = Math.round(Math.max(0f, Math.min(1f, progress)) * 100) + "%";
        text(g, pct, bx + bw - textWidth(pct, spx), by + bh + 8, spx, a(alpha * 0.8f, 0xA8E6C4));
    }

    /** The melon logo, centered on cx, cy, about h pixels tall: the 40 x 40 mask drawn row by row in runs. */
    private static void melon(GuiGraphicsExtractor g, int cx, int cy, int h, float alpha) {
        int px = Math.max(1, h / MELON.length);
        int size = px * MELON.length, x0 = cx - size / 2, y0 = cy - size / 2;
        int color = a(alpha, 0xFFFFFF);
        for (int r = 0; r < MELON.length; r++) {
            String row = MELON[r];
            int c = 0;
            while (c < row.length()) {
                if (row.charAt(c) != '#') { c++; continue; }
                int end = c;
                while (end < row.length() && row.charAt(end) == '#') end++;
                g.fill(x0 + c * px, y0 + r * px, x0 + end * px, y0 + (r + 1) * px, color);
                c = end;
            }
        }
    }
}
