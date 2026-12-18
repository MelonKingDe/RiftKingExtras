package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Collects single pixels and draws neighbours with the same color as one rectangle. Effects along a border (glow
 * streaks, some HUD styles) set hundreds of pixels per HUD and frame; drawn as runs that becomes a few dozen fills.
 */
final class PixelRuns {
    private PixelRuns() {}

    private static GuiGraphicsExtractor g;
    private static int x1, y1, x2, y2, color;
    private static boolean open = false;

    static void begin(GuiGraphicsExtractor graphics) {
        g = graphics;
        open = false;
    }

    /** Alpha rounded to 16 steps, so neighbouring pixels of a fading tail share a color and merge. */
    static int quantize(int argb) {
        int a = (argb >>> 24) & 0xFF;
        a = Math.min(255, (a + 8) & 0xF0);
        return (a << 24) | (argb & 0xFFFFFF);
    }

    static void add(int x, int y, int c) {
        if (((c >>> 24) & 0xFF) == 0) return;
        if (open && c == color) {
            if (y == y1 && y2 == y1 + 1 && x == x2) { x2++; return; }        // continues to the right
            if (y == y1 && y2 == y1 + 1 && x == x1 - 1) { x1--; return; }    // continues to the left
            if (x == x1 && x2 == x1 + 1 && y == y2) { y2++; return; }        // continues down
            if (x == x1 && x2 == x1 + 1 && y == y1 - 1) { y1--; return; }    // continues up
        }
        flush();
        x1 = x;
        y1 = y;
        x2 = x + 1;
        y2 = y + 1;
        color = c;
        open = true;
    }

    static void flush() {
        if (open && g != null) g.fill(x1, y1, x2, y2, color);
        open = false;
    }
}
