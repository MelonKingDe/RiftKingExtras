package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;

/**
 * 30 more HUD styles (drawn on the panel background, under the text), in three groups:
 * Rift (Glitch ... Timewarp), Wild (Matrix ... Blueprint) and Wilder (Black hole ... Rain on glass).
 * Everything is drawn with fills, clipped to the inside of the panel, and only depends on the time, so it costs
 * no state and nothing piles up.
 */
final class HudStylesExtra {
    static final String[] NAMES = {
            "Glitch", "Synthwave", "Hyperspace", "Mote liquid", "CRT", "Runes", "Embers", "Prism", "Rift vines", "Timewarp",
            "Matrix", "Underwater", "Lava lamp", "Thunderstorm", "Snowfall", "Hologram", "Heartbeat", "Pixel fire", "Disco", "Blueprint",
            "Black hole", "Falling blocks", "Aquarium", "Radar", "Rainbow dash", "Circuit board", "Snake", "Confetti", "Bouncing logo", "Rain on glass"};

    private HudStylesExtra() {}

    private static int cx1, cy1, cx2, cy2;
    private static GuiGraphicsExtractor G;

    static void draw(GuiGraphicsExtractor g, int index, int x, int y, int w, int h, float t, int seed) {
        G = g;
        PixelRuns.begin(g);
        cx1 = x + 1;
        cy1 = y + 1;
        cx2 = x + w - 1;
        cy2 = y + h - 1;
        switch (index) {
            case 0 -> glitch(x, y, w, h, t, seed);
            case 1 -> synthwave(x, y, w, h, t);
            case 2 -> hyperspace(x, y, w, h, t, seed);
            case 3 -> moteLiquid(x, y, w, h, t);
            case 4 -> crt(x, y, w, h, t, seed);
            case 5 -> runes(x, y, w, h, t);
            case 6 -> embers(x, y, w, h, t, seed);
            case 7 -> prism(x, y, w, h, t);
            case 8 -> vines(x, y, w, h, t, seed);
            case 9 -> timewarp(x, y, w, h, t);
            case 10 -> matrix(x, y, w, h, t, seed);
            case 11 -> underwater(x, y, w, h, t, seed);
            case 12 -> lavaLamp(x, y, w, h, t, seed);
            case 13 -> thunderstorm(x, y, w, h, t, seed);
            case 14 -> snowfall(x, y, w, h, t, seed);
            case 15 -> hologram(x, y, w, h, t);
            case 16 -> heartbeat(x, y, w, h, t);
            case 17 -> pixelFire(x, y, w, h, t, seed);
            case 18 -> disco(x, y, w, h, t, seed);
            case 19 -> blueprint(x, y, w, h, t);
            case 20 -> blackHole(x, y, w, h, t, seed);
            case 21 -> fallingBlocks(x, y, w, h, t, seed);
            case 22 -> aquarium(x, y, w, h, t, seed);
            case 23 -> radar(x, y, w, h, t, seed);
            case 24 -> rainbowDash(x, y, w, h, t, seed);
            case 25 -> circuit(x, y, w, h, t, seed);
            case 26 -> snake(x, y, w, h, t);
            case 27 -> confetti(x, y, w, h, t, seed);
            case 28 -> bouncingLogo(x, y, w, h, t);
            case 29 -> rainOnGlass(x, y, w, h, t, seed);
            default -> { }
        }
        PixelRuns.flush();
    }

    // ------------------------------------------------------------------ helpers

    private static void r(int x1, int y1, int x2, int y2, int c) {
        PixelRuns.flush();
        x1 = Math.max(x1, cx1);
        y1 = Math.max(y1, cy1);
        x2 = Math.min(x2, cx2);
        y2 = Math.min(y2, cy2);
        if (x2 > x1 && y2 > y1 && (c >>> 24) > 0) G.fill(x1, y1, x2, y2, c);
    }

    private static void px(int x, int y, int c) {
        if (x < cx1 || y < cy1 || x >= cx2 || y >= cy2 || (c >>> 24) == 0) return;
        PixelRuns.add(x, y, PixelRuns.quantize(c));
    }

    private static float hash(int a, int b) {
        int n = a * 374761393 + b * 668265263;
        n = (n ^ (n >>> 13)) * 1274126177;
        return ((n ^ (n >>> 16)) & 0xFFFFFF) / (float) 0xFFFFFF;
    }

    private static int argb(float a, int rgb) {
        int al = Math.max(0, Math.min(255, Math.round(a * 255)));
        return al << 24 | (rgb & 0xFFFFFF);
    }

    private static int hue(float h) {
        return Mth.hsvToRgb(((h % 1f) + 1f) % 1f, 0.75f, 1f);
    }

    private static final int[] PARTY = {0xFF3CAC, 0x2BD2FF, 0xFFE14D, 0x7DFF6A, 0xB060FF, 0xFF8A3D};

    /** A point on the inner border at distance d (clockwise from the top left). */
    private static int[] perimeter(int x, int y, int w, int h, int d) {
        int iw = w - 3, ih = h - 3, per = 2 * (iw + ih);
        d = ((d % per) + per) % per;
        if (d < iw) return new int[]{x + 1 + d, y + 1};
        d -= iw;
        if (d < ih) return new int[]{x + w - 2, y + 1 + d};
        d -= ih;
        if (d < iw) return new int[]{x + w - 2 - d, y + h - 2};
        d -= iw;
        return new int[]{x + 1, y + h - 2 - d};
    }

    private static void disc(int cx, int cy, int rad, int c) {
        for (int dy = -rad; dy <= rad; dy++) {
            int half = (int) Math.sqrt(Math.max(0, rad * rad - dy * dy));
            r(cx - half, cy + dy, cx + half + 1, cy + dy + 1, c);
        }
    }

    private static void text(String s, int x, int y, int c) {
        PixelRuns.flush();
        Font font = Minecraft.getInstance().font;
        G.text(font, s, x, y, c, false);
    }

    // ------------------------------------------------------------------ Rift

    private static void glitch(int x, int y, int w, int h, float t, int seed) {
        float cycle = t / 2.4f;
        float ph = cycle - (float) Math.floor(cycle);
        int n = (int) Math.floor(cycle);
        if (ph > 0.88f && ph < 0.97f) {
            for (int i = 0; i < 4; i++) {
                int gy = y + 2 + (int) (hash(n, i + seed) * (h - 6));
                int gw = 10 + (int) (hash(n, i + 9) * w * 0.5f);
                int gx = x + (int) (hash(n, i + 21) * (w - gw));
                int off = 2 + (int) (hash(n, i + 33) * 3);
                r(gx + off, gy, gx + off + gw, gy + 2, 0x70FF3060);
                r(gx - off, gy + 2, gx - off + gw, gy + 3, 0x7030E0FF);
            }
            int c = ph < 0.93f ? 0xCCFF3060 : 0xCC30E0FF;
            r(x, y, x + w, y + 1, c);
            r(x, y + h - 1, x + w, y + h, c);
        }
    }

    private static void synthwave(int x, int y, int w, int h, float t) {
        int gh = Math.max(8, h * 2 / 5), top = y + h - gh, cx = x + w / 2;
        r(x + 1, top, x + w - 1, top + 1, 0x88FF4FD8);
        for (int k = 0; k < 6; k++) {
            float v = ((k + t * 1.5f) % 6f) / 6f;
            int ly = top + (int) (v * v * gh);
            r(x + 1, ly, x + w - 1, ly + 1, argb(0.15f + 0.35f * v, 0xB060FF));
        }
        for (int i = -8; i <= 8; i++) {
            for (int row = 0; row < gh; row += 2) {
                float f = row / (float) gh;
                px(cx + Math.round(i * (w / 12f) * f), top + row, argb(0.35f * f + 0.05f, 0xB060FF));
            }
        }
    }

    private static void hyperspace(int x, int y, int w, int h, float t, int seed) {
        int count = Math.max(6, w * h / 300);
        for (int i = 0; i < count; i++) {
            float speed = 0.4f + hash(seed, i) * 0.9f;
            int len = 4 + (int) (hash(i, 5) * 16);
            float p = (t * speed + hash(i, seed + 3)) % 1f;
            int sx = x + w - (int) (p * (w + len));
            int sy = y + 2 + (int) (hash(i, 7) * (h - 4));
            r(sx, sy, sx + len, sy + 1, argb(0.25f + 0.5f * hash(i, 11), 0xFFFFFF));
            px(sx, sy, 0xFFFFFFFF);
        }
    }

    private static void moteLiquid(int x, int y, int w, int h, float t) {
        int base = Math.max(4, h / 5);
        for (int c = 0; c < w; c += 2) {
            float wave = (float) (Math.sin(c * 0.12f + t * 2.2f) * 2.5f + Math.sin(c * 0.05f - t * 1.3f) * 1.5f);
            int top = y + h - base - Math.round(wave);
            r(x + c, top, x + c + 2, y + h, 0x707A3FD1);
            r(x + c, top, x + c + 2, top + 1, 0xC0C9A0FF);
        }
    }

    private static void crt(int x, int y, int w, int h, float t, int seed) {
        for (int ly = y + 1; ly < y + h - 1; ly += 2) r(x + 1, ly, x + w - 1, ly + 1, 0x22000000);
        int band = y + (int) ((t * 18) % (h + 20)) - 10;
        r(x + 1, band, x + w - 1, band + 6, 0x12FFFFFF);
        float cycle = t / 3f, ph = cycle - (float) Math.floor(cycle);
        if (ph > 0.96f && ph < 0.99f) r(x + 1, y + 1, x + w - 1, y + h - 1, 0x30000000);
        r(x, y, x + w, y + 1, 0x4033FF99);
    }

    private static void runes(int x, int y, int w, int h, float t) {
        int rad = Math.max(5, Math.min(11, h / 4));
        int[][] centers = {{x + w - 3, y + 2, 1}, {x + 2, y + h - 3, -1}};
        for (int[] cc : centers) {
            for (int k = 0; k < 24; k++) {
                if (k % 3 == 2) continue;
                double a = k / 24.0 * Math.PI * 2 + t * 0.9 * cc[2];
                px(cc[0] + (int) Math.round(Math.cos(a) * rad), cc[1] + (int) Math.round(Math.sin(a) * rad), 0xCCB060FF);
            }
        }
        float pulse = 0.4f + 0.4f * (float) Math.sin(t * 2);
        text("ᚱ", x + w - 7, y + 1, argb(pulse, 0xD8B8FF));
    }

    private static void embers(int x, int y, int w, int h, float t, int seed) {
        int count = Math.max(8, w / 6);
        for (int i = 0; i < count; i++) {
            float speed = 0.25f + hash(seed, i) * 0.4f;
            float p = (t * speed + hash(i, 3)) % 1f;
            int ex = x + 2 + (int) (hash(i, 5) * (w - 4)) + (int) (Math.sin(t * 2 + i) * 2);
            int ey = y + h - 2 - (int) (p * (h - 2));
            int c = hash(i, 9) < 0.5f ? 0xFF9A3C : 0xB060FF;
            r(ex, ey, ex + (hash(i, 13) < 0.3f ? 2 : 1), ey + 1, argb(1f - p, c));
        }
    }

    private static void prism(int x, int y, int w, int h, float t) {
        int per = 2 * (w - 3 + h - 3);
        for (int d = 0; d < per; d++) {
            int[] p = perimeter(x, y, w, h, d);
            px(p[0], p[1], argb(0.9f, hue(t * 0.15f + (d / 6) * 6 / (float) per)));
        }
    }

    private static void vines(int x, int y, int w, int h, float t, int seed) {
        float grow = 0.55f + 0.45f * (float) Math.sin(t * 0.7f);
        int len = Math.min(w, h * 3) / 2;
        for (int v = 0; v < 2; v++) {
            int steps = (int) (len * grow);
            for (int s = 0; s < steps; s++) {
                float f = s / (float) len;
                int vx = v == 0 ? x + 1 + s : x + w - 2 - s;
                int vy = v == 0 ? y + h - 2 - (int) (f * h * 0.6f + Math.sin(s * 0.25f + seed) * 3) : y + 1 + (int) (f * h * 0.6f + Math.sin(s * 0.25f) * 3);
                px(vx, vy, 0xC03FBF6A);
                if (s % 9 == 4) {
                    px(vx, vy - 1, 0xA05ADF8A);
                    px(vx + 1, vy - 1, 0xA05ADF8A);
                }
            }
        }
    }

    private static void timewarp(int x, int y, int w, int h, float t) {
        int per = 2 * (w - 3 + h - 3);
        int head = (int) ((t / 5f % 1f) * per);
        for (int d = 0; d <= head; d++) {
            int[] p = perimeter(x, y, w, h, d);
            px(p[0], p[1], argb(0.35f + 0.6f * d / Math.max(1f, head), 0xFFCC55));
        }
        int[] p = perimeter(x, y, w, h, head);
        r(p[0] - 1, p[1] - 1, p[0] + 2, p[1] + 2, 0xFFFFE9A0);
    }

    // ------------------------------------------------------------------ Wild

    private static void matrix(int x, int y, int w, int h, float t, int seed) {
        int cols = Math.max(3, w / 7);
        for (int c = 0; c < cols; c++) {
            float speed = 0.3f + hash(seed, c) * 0.5f;
            float p = (t * speed + hash(c, 3)) % 1.4f;
            int headY = y + (int) (p * (h + 30)) - 10;
            int cx = x + 2 + c * 7;
            for (int k = 0; k < 5; k++) {
                int cy = headY - k * 7;
                if (cy < y - 2 || cy > y + h - 6) continue;
                char ch = (char) (0x30A2 + (int) (hash(c * 31 + k, (int) (t * 4)) * 60));
                float a = k == 0 ? 0.75f : 0.45f - k * 0.08f;
                text(String.valueOf(ch), cx, cy, argb(a, k == 0 ? 0xC8FFD8 : 0x33FF77));
            }
        }
    }

    private static void underwater(int x, int y, int w, int h, float t, int seed) {
        r(x + 1, y + 1, x + w - 1, y + h - 1, 0x40063050);
        for (int k = -h; k < w; k += 14) {
            int off = (int) ((t * 10) % 14);
            for (int row = 0; row < h; row += 2) px(x + k + off + row / 2, y + row, 0x14FFFFFF);
        }
        for (int i = 0; i < Math.max(4, w / 20); i++) {
            float p = (t * (0.15f + hash(seed, i) * 0.25f) + hash(i, 4)) % 1f;
            int bx = x + 3 + (int) (hash(i, 6) * (w - 6)) + (int) (Math.sin(t * 3 + i) * 1.5);
            int by = y + h - 2 - (int) (p * h);
            int s = hash(i, 8) < 0.4f ? 2 : 1;
            r(bx, by, bx + s + 1, by + s + 1, 0x709FE8FF);
        }
    }

    private static void lavaLamp(int x, int y, int w, int h, float t, int seed) {
        int[] cols = {0xFF4FA3, 0xFF8A3D, 0xC04BFF};
        for (int i = 0; i < 4; i++) {
            int rad = 4 + (int) (hash(seed, i) * Math.max(3, h / 5));
            int bx = x + (int) ((i + 0.5f) * w / 4f);
            int by = y + h / 2 + (int) (Math.sin(t * (0.4f + hash(i, 2) * 0.4f) + i * 2) * (h / 2f - rad));
            disc(bx, by, rad, argb(0.33f, cols[i % 3]));
        }
    }

    private static void thunderstorm(int x, int y, int w, int h, float t, int seed) {
        float cycle = t / 5f, ph = cycle - (float) Math.floor(cycle);
        int n = (int) Math.floor(cycle);
        for (int i = 0; i < Math.max(6, w / 10); i++) {
            float p = (t * 1.6f + hash(seed, i)) % 1f;
            int rx = x + (int) (hash(i, 3) * w), ry = y + (int) (p * h);
            r(rx, ry, rx + 1, ry + 3, 0x5590A8D0);
        }
        if (ph > 0.80f && ph < 0.86f) {
            boolean bright = ph < 0.81f || (ph > 0.83f && ph < 0.845f);
            r(x + 1, y + 1, x + w - 1, y + h - 1, bright ? 0x40D8E0FF : 0x18D8E0FF);
            int bx = x + 6 + (int) (hash(n, seed) * (w - 12)), by = y + 1;
            while (by < y + h - 2) {
                int nx = bx + (hash(n, by) < 0.5f ? -2 : 2);
                r(Math.min(bx, nx), by, Math.max(bx, nx) + 1, by + 3, 0xEEFFFFFF);
                bx = nx;
                by += 3;
            }
        }
    }

    private static void snowfall(int x, int y, int w, int h, float t, int seed) {
        for (int i = 0; i < Math.max(8, w * h / 250); i++) {
            float p = (t * (0.08f + hash(seed, i) * 0.12f) + hash(i, 2)) % 1f;
            int sx = x + 2 + (int) (hash(i, 4) * (w - 4)) + (int) (Math.sin(t * 1.5f + i) * 2);
            int sy = y + 1 + (int) (p * (h - 4));
            px(sx, sy, argb(0.6f + 0.4f * hash(i, 6), 0xFFFFFF));
        }
        for (int c = 0; c < w; c += 2) {
            int ph = 2 + (int) (hash(c / 2, seed) * 2);
            r(x + c, y + h - 1 - ph, x + c + 2, y + h - 1, 0x90E8F2FF);
        }
    }

    private static void hologram(int x, int y, int w, int h, float t) {
        float ph = (t / 2.6f) % 1f;
        int bandX = x - 30 + (int) (ph * (w + 60));
        for (int row = 0; row < h; row++) {
            int bx = bandX + row / 2;
            r(bx, y + row, bx + 6, y + row + 1, 0x18FFFFFF);
            r(bx + 6, y + row, bx + 12, y + row + 1, 0x207AF9FF);
            r(bx + 12, y + row, bx + 18, y + row + 1, 0x18FF7AF5);
        }
        int c = argb(0.5f, hue(t * 0.1f));
        r(x, y, x + w, y + 1, c);
        r(x, y + h - 1, x + w, y + h, c);
    }

    private static int ecg(int i, int w) {
        int m = i % 60;
        if (m == 30) return -8;
        if (m == 31) return 6;
        if (m == 32) return -12;
        if (m == 33) return 3;
        if (m == 27 || m == 28) return -1;
        return 0;
    }

    private static void heartbeat(int x, int y, int w, int h, float t) {
        int base = y + h - Math.max(8, h / 3);
        int head = (int) ((t * 70) % (w + 20));
        for (int i = 0; i < head && i < w - 2; i++) {
            float age = (head - i) / 60f;
            if (age > 1f) continue;
            int a0 = ecg(i, w), a1 = ecg(i + 1, w);
            int y1 = base + Math.min(a0, a1), y2 = base + Math.max(a0, a1) + 1;
            r(x + 1 + i, y1, x + 2 + i, y2, argb(1f - age, 0xFF4D6D));
        }
    }

    private static void pixelFire(int x, int y, int w, int h, float t, int seed) {
        int frame = (int) (t * 8);
        int maxH = Math.max(6, h / 3);
        for (int c = 0; c < w; c += 2) {
            float n = hash(c / 2 + seed, frame) * 0.6f + hash(c / 2, frame / 2) * 0.4f;
            int fh = 2 + (int) (n * maxH);
            for (int k = 0; k < fh; k += 2) {
                float f = k / (float) fh;
                int col = f < 0.35f ? 0xFF3B00 : f < 0.7f ? 0xFF8A00 : 0xFFD000;
                r(x + c, y + h - 1 - k - 2, x + c + 2, y + h - 1 - k, argb(0.55f * (1f - f * 0.4f), col));
            }
        }
    }

    private static void disco(int x, int y, int w, int h, float t, int seed) {
        for (int i = 0; i < 7; i++) {
            float sx = 0.5f + 0.45f * (float) Math.sin(t * (0.7f + hash(seed, i)) + i * 1.7f);
            float sy = 0.5f + 0.42f * (float) Math.sin(t * (0.9f + hash(i, seed)) + i * 2.3f);
            int cx = x + (int) (sx * w), cy = y + (int) (sy * h);
            disc(cx, cy, 2, argb(0.55f, PARTY[i % PARTY.length]));
        }
        int bx = x + w / 2;
        r(bx, y + 1, bx + 1, y + 3, 0x80FFFFFF);
        disc(bx, y + 5, 2, (int) (t * 4) % 2 == 0 ? 0xC0E0E0E0 : 0xC0A0A0B0);
    }

    private static void blueprint(int x, int y, int w, int h, float t) {
        r(x + 1, y + 1, x + w - 1, y + h - 1, 0x3014306A);
        for (int gx = x + 6; gx < x + w - 1; gx += 6) r(gx, y + 1, gx + 1, y + h - 1, 0x183A78C8);
        for (int gy = y + 6; gy < y + h - 1; gy += 6) r(x + 1, gy, x + w - 1, gy + 1, 0x183A78C8);
        int frame = (int) (t * 3);
        int seg = 8;
        for (int sx = x; sx < x + w; sx += seg) {
            int jt = hash(sx, frame) < 0.5f ? 0 : 1, jb = hash(sx + 7, frame) < 0.5f ? 0 : 1;
            G.fill(sx, y + jt, Math.min(sx + seg, x + w), y + jt + 1, 0xCCDDE8FF);
            G.fill(sx, y + h - 1 - jb, Math.min(sx + seg, x + w), y + h - jb, 0xCCDDE8FF);
        }
        for (int sy = y; sy < y + h; sy += seg) {
            int jl = hash(sy, frame + 3) < 0.5f ? 0 : 1, jr = hash(sy + 5, frame + 3) < 0.5f ? 0 : 1;
            G.fill(x + jl, sy, x + jl + 1, Math.min(sy + seg, y + h), 0xCCDDE8FF);
            G.fill(x + w - 1 - jr, sy, x + w - jr, Math.min(sy + seg, y + h), 0xCCDDE8FF);
        }
    }

    // ------------------------------------------------------------------ Wilder

    private static void blackHole(int x, int y, int w, int h, float t, int seed) {
        int rad = Math.max(5, Math.min(h / 2 - 3, 16));
        int cx = x + w - rad - 4, cy = y + h / 2;
        for (int k = 0; k < 48; k++) {
            double a = k / 48.0 * Math.PI * 2 + t * 2.5;
            for (int ring = 0; ring < 3; ring++) {
                int rr = rad - ring;
                px(cx + (int) Math.round(Math.cos(a) * rr), cy + (int) Math.round(Math.sin(a) * rr * 0.9),
                        argb(0.7f - ring * 0.18f, hue(0.75f + k / 48f * 0.3f)));
            }
        }
        disc(cx, cy, Math.max(2, rad - 3), 0xF0000000);
        for (int i = 0; i < 6; i++) {
            float p = (t * 0.4f + hash(seed, i)) % 1f;
            double a = hash(i, 3) * Math.PI * 2 + p * 6;
            int d = (int) ((1f - p) * rad * 2.2f) + rad - 2;
            px(cx + (int) (Math.cos(a) * d), cy + (int) (Math.sin(a) * d * 0.9), argb(p, 0xFFFFFF));
        }
    }

    private static void fallingBlocks(int x, int y, int w, int h, float t, int seed) {
        int cell = 5, cols = Math.max(2, (w - 2) / cell);
        int rows = Math.max(2, (h - 2) / cell);
        float round = t / 20f;
        int n = (int) Math.floor(round);
        float ph = round - n;
        int settled = (int) (ph * cols * 1.5f);
        for (int i = 0; i < settled && i < cols * 2; i++) {
            int col = (int) (hash(n, i) * cols);
            int level = (i / cols);
            int bx = x + 1 + col * cell, by = y + h - 1 - (level + 1) * cell;
            r(bx, by, bx + cell - 1, by + cell - 1, argb(0.55f, PARTY[(int) (hash(i, n) * PARTY.length)]));
        }
        for (int i = 0; i < 3; i++) {
            float p = (t * 0.5f + i / 3f) % 1f;
            int col = (int) (hash(n * 7 + (int) (t * 0.5f + i / 3f), i + seed) * cols);
            int bx = x + 1 + col * cell, by = y + 1 + (int) (p * (rows - 1)) * cell;
            r(bx, by, bx + cell - 1, by + cell - 1, argb(0.7f, PARTY[(i + n) % PARTY.length]));
        }
    }

    private static void aquarium(int x, int y, int w, int h, float t, int seed) {
        r(x + 1, y + 1, x + w - 1, y + h - 1, 0x40071A2A);
        for (int i = 0; i < Math.max(3, w / 40); i++) {
            float speed = 0.06f + hash(seed, i) * 0.08f;
            boolean right = hash(i, 5) < 0.5f;
            float p = (t * speed + hash(i, 2)) % 1f;
            int fx = right ? x - 10 + (int) (p * (w + 20)) : x + w + 10 - (int) (p * (w + 20));
            int fy = y + 3 + (int) (hash(i, 3) * (h - 8)) + (int) (Math.sin(t * 2 + i) * 1.5);
            int c = argb(0.8f, PARTY[i % PARTY.length]);
            r(fx, fy, fx + 5, fy + 3, c);
            if (right) {
                r(fx - 2, fy - 1, fx, fy, c);
                r(fx - 2, fy + 3, fx, fy + 4, c);
                px(fx + 3, fy + 1, 0xFF000000);
            } else {
                r(fx + 5, fy - 1, fx + 7, fy, c);
                r(fx + 5, fy + 3, fx + 7, fy + 4, c);
                px(fx + 1, fy + 1, 0xFF000000);
            }
        }
        for (int i = 0; i < 3; i++) {
            float p = (t * 0.25f + hash(i, seed + 1)) % 1f;
            px(x + 4 + (int) (hash(i, 9) * (w - 8)), y + h - 2 - (int) (p * h), 0x909FE8FF);
        }
    }

    private static void radar(int x, int y, int w, int h, float t, int seed) {
        int rad = Math.max(5, Math.min(h / 2 - 3, 16));
        int cx = x + w - rad - 4, cy = y + h / 2;
        for (int k = 0; k < 64; k++) {
            double a = k / 64.0 * Math.PI * 2;
            px(cx + (int) Math.round(Math.cos(a) * rad), cy + (int) Math.round(Math.sin(a) * rad), 0x802FD07A);
        }
        double sweep = t * 2.4;
        for (int trail = 0; trail < 8; trail++) {
            double a = sweep - trail * 0.09;
            for (int d = 0; d < rad; d++) px(cx + (int) Math.round(Math.cos(a) * d), cy + (int) Math.round(Math.sin(a) * d), argb(0.7f - trail * 0.085f, 0x2FD07A));
        }
        for (int i = 0; i < 4; i++) {
            double a = hash(seed, i) * Math.PI * 2;
            int d = (int) (rad * (0.3f + 0.6f * hash(i, 4)));
            double diff = ((sweep - a) % (Math.PI * 2) + Math.PI * 2) % (Math.PI * 2);
            float glow = (float) Math.max(0, 1 - diff / 2.5);
            int bx = cx + (int) (Math.cos(a) * d), by = cy + (int) (Math.sin(a) * d);
            r(bx, by, bx + 2, by + 2, argb(glow, 0x9CFFB8));
        }
    }

    private static void rainbowDash(int x, int y, int w, int h, float t, int seed) {
        int[] cols = {0xFF3B3B, 0xFF9A3B, 0xFFE14D, 0x5DFF6A, 0x3BB5FF, 0xB060FF};
        float cycle = t / 2.2f;
        int n = (int) Math.floor(cycle);
        float ph = cycle - n;
        int len = Math.max(30, w / 3), stripe = 2;
        int dy = y + 2 + (int) (hash(n, seed) * Math.max(1, h - 4 - cols.length * stripe));
        int head = x - len + (int) (ph * (w + len * 2));
        for (int s = 0; s < cols.length; s++) {
            r(head - len, dy + s * stripe, head, dy + (s + 1) * stripe, argb(0.6f, cols[s]));
            for (int k = 0; k < 8; k++) px(head - len - k * 3 - 2, dy + s * stripe + (k % 2), argb(0.4f - k * 0.05f, cols[s]));
        }
    }

    private static void circuit(int x, int y, int w, int h, float t, int seed) {
        r(x + 1, y + 1, x + w - 1, y + h - 1, 0x2808140C);
        int traces = Math.max(2, h / 14);
        for (int i = 0; i < traces; i++) {
            int ty = y + 4 + (int) (hash(seed, i) * (h - 8));
            int jog = x + (int) ((0.2f + 0.6f * hash(i, 3)) * w);
            int ty2 = Math.max(y + 3, Math.min(y + h - 4, ty + (hash(i, 5) < 0.5f ? -6 : 6)));
            r(x + 1, ty, jog, ty + 1, 0x702A5D3A);
            r(jog, Math.min(ty, ty2), jog + 1, Math.max(ty, ty2) + 1, 0x702A5D3A);
            r(jog, ty2, x + w - 1, ty2 + 1, 0x702A5D3A);
            r(jog - 1, ty2 - 1, jog + 2, ty2 + 2, 0x904A8D5A);
            int len = (jog - x) + Math.abs(ty2 - ty) + (x + w - jog);
            int head = (int) (((t * 60 + hash(i, 7) * len) % (len + 20)));
            for (int k = 0; k < 6; k++) {
                int d = head - k;
                if (d < 0 || d > len) continue;
                int[] p;
                if (d < jog - x) p = new int[]{x + 1 + d, ty};
                else if (d < jog - x + Math.abs(ty2 - ty)) p = new int[]{jog, ty + (ty2 > ty ? 1 : -1) * (d - (jog - x))};
                else p = new int[]{jog + (d - (jog - x) - Math.abs(ty2 - ty)), ty2};
                px(p[0], p[1], argb(1f - k / 6f, 0x7DFF9A));
            }
        }
    }

    private static void snake(int x, int y, int w, int h, float t) {
        int per = 2 * (w - 3 + h - 3);
        int head = (int) (t * 30);
        for (int s = 0; s < 12; s++) {
            int[] p = perimeter(x, y, w, h, head - s * 3);
            r(p[0] - 1, p[1] - 1, p[0] + 2, p[1] + 2, argb(1f - s * 0.06f, s == 0 ? 0xB8FF9A : 0x5DDF4A));
        }
        int food = (int) (hash((head / per) + 1, 3) * per);
        int[] f = perimeter(x, y, w, h, food);
        r(f[0] - 1, f[1] - 1, f[0] + 1, f[1] + 1, 0xFFFF4040);
    }

    private static void confetti(int x, int y, int w, int h, float t, int seed) {
        for (int i = 0; i < Math.max(10, w * h / 220); i++) {
            float p = (t * (0.15f + hash(seed, i) * 0.2f) + hash(i, 1)) % 1f;
            int cx = x + 1 + (int) (hash(i, 2) * (w - 2)) + (int) (Math.sin(t * 3 + i) * 2);
            int cy = y + (int) (p * h);
            boolean flat = ((int) (t * 6 + i) % 2) == 0;
            r(cx, cy, cx + (flat ? 3 : 1), cy + (flat ? 1 : 3), argb(0.85f, PARTY[i % PARTY.length]));
        }
    }

    private static int tri(float v, int range) {
        if (range <= 0) return 0;
        float m = v % (2f * range);
        return (int) (m < range ? m : 2f * range - m);
    }

    private static void bouncingLogo(int x, int y, int w, int h, float t) {
        Font font = Minecraft.getInstance().font;
        int lw = font.width("MELON") + 4, lh = 10;
        int rx = Math.max(1, w - 2 - lw), ry = Math.max(1, h - 2 - lh);
        float vx = t * 22, vy = t * 15;
        int bx = x + 1 + tri(vx, rx), by = y + 1 + tri(vy, ry);
        int bounces = (int) (vx / rx) + (int) (vy / ry);
        int c = PARTY[bounces % PARTY.length];
        r(bx, by, bx + lw, by + lh, argb(0.55f, c));
        text("MELON", bx + 2, by + 1, 0xE0FFFFFF);
    }

    private static void rainOnGlass(int x, int y, int w, int h, float t, int seed) {
        r(x + 1, y + 1, x + w - 1, y + h - 1, 0x241A2230);
        for (int i = 0; i < Math.max(6, w / 9); i++) {
            float speed = 0.2f + hash(seed, i) * 0.5f;
            float p = (t * speed + hash(i, 2)) % 1.2f;
            int dx = x + 2 + (int) (hash(i, 3) * (w - 4));
            int dy = y + (int) (p * h);
            r(dx, dy - 5, dx + 1, dy, 0x40A9D6FF);
            r(dx, dy, dx + 2, dy + 2, 0x90C8E6FF);
        }
    }
}
