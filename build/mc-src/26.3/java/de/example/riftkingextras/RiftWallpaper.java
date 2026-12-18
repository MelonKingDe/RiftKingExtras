package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2fStack;

import java.util.Random;

/**
 * The live wallpaper of the main menu in the style of the Hypixel Rift: a swirling vortex with a glowing eye, blocks
 * that get pulled into it, floating and upside-down (mirrorverse) islands with purple trees and a wizard tower,
 * spinning crystals, purple lightning, shooting stars, rising splinters and now and then a glitch.
 * Everything is drawn in a fixed 1360 x 766 space that is scaled to cover the screen.
 */
final class RiftWallpaper {
    private static final int W = 1360, H = 766, VX = 960, VY = 250;

    private record Island(int px, int py, int w, int seed, float depth, boolean flip, int[] cols, int[] trees, boolean tower, float bob) {}

    private static final float[][] STARS = new float[240][5];
    private static final float[][] DEBRIS = new float[44][5]; // angle, radius, size, spin, color
    private static final float[][] PARTS = new float[110][4];
    private static final Island[] ISLANDS;
    private static final int[] DEBRIS_COLORS = {0xFF3F8F3A, 0xFF6B4A2E, 0xFF5B5B66, 0xFF7A3FC0, 0xFFB57BFF};
    private static final Random RANDOM = new Random();

    static {
        Random r = new Random(42);
        for (float[] s : STARS) { s[0] = r.nextFloat() * W; s[1] = r.nextFloat() * H; s[2] = 1 + r.nextFloat() * 2; s[3] = r.nextFloat() * 6.28f; s[4] = 1 + r.nextFloat() * 3; }
        for (float[] d : DEBRIS) { d[0] = r.nextFloat() * 6.28f; d[1] = 120 + r.nextFloat() * 560; d[2] = 6 + r.nextFloat() * 14; d[3] = r.nextFloat() * 6.28f; d[4] = r.nextInt(DEBRIS_COLORS.length); }
        for (float[] p : PARTS) { p[0] = r.nextFloat() * W; p[1] = r.nextFloat() * H; p[2] = 0.3f + r.nextFloat() * 1.2f; p[3] = r.nextFloat(); }
        ISLANDS = new Island[]{island(430, 300, 8, 13, 0.5f, false), island(700, 120, 9, 9, 0.45f, true), island(520, 540, 12, 3, 0.55f, false),
                island(1220, 330, 10, 5, 0.6f, true), island(860, 660, 9, 17, 0.6f, true), island(1010, 520, 22, 11, 0.85f, false)};
    }

    private static Island island(int px, int py, int w, int seed, float depth, boolean flip) {
        Random r = new Random(seed);
        int[] cols = new int[w];
        for (int i = 0; i < w; i++) cols[i] = 2 + r.nextInt(3) + (int) (Math.sin(i / (double) w * Math.PI) * (w / 2.6));
        int[] trees = new int[Math.max(1, w / 4)];
        for (int i = 0; i < trees.length; i++) trees[i] = r.nextInt(w);
        return new Island(px, py, w, seed, depth, flip, cols, trees, w >= 18, r.nextFloat() * 6.28f);
    }

    private RiftWallpaper() {}

    private static long last = 0;
    private static float boltAlpha = 0, flash = 0, glitch = 0, boltIn = 1.2f, glitchIn = 2f, starIn = 0.8f, shootT = -1;
    private static float[][] bolt = null;
    private static float shootX, shootY, shootA;

    private static int argb(float a, int rgb) {
        return Math.max(0, Math.min(255, Math.round(a * 255))) << 24 | (rgb & 0xFFFFFF);
    }

    private static void fill(GuiGraphicsExtractor g, float x1, float y1, float x2, float y2, int color) {
        g.fill(Math.round(x1), Math.round(y1), Math.round(x2), Math.round(y2), color);
    }

    private static void circle(GuiGraphicsExtractor g, float cx, float cy, float r, float sy, int color) {
        float st = Math.max(2f, r / 45f); // big soft circles need fewer rows
        for (float dy = -r; dy <= r; dy += st) {
            float hw = (float) Math.sqrt(Math.max(0, r * r - dy * dy));
            fill(g, cx - hw, cy + dy * sy, cx + hw, cy + (dy + st) * sy, color);
        }
    }

    static void draw(GuiGraphicsExtractor g, int screenW, int screenH) {
        long nowMs = System.currentTimeMillis();
        float dt = last == 0 ? 0.016f : Math.min(0.1f, (nowMs - last) / 1000f);
        last = nowMs;
        float t = (nowMs % 3_600_000L) / 1000f;
        float step = dt * 60f; // movement per 1/60 s like the preview

        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        float s = Math.max(screenW / (float) W, screenH / (float) H); // cover
        pose.translate((screenW - W * s) / 2f, (screenH - H * s) / 2f);
        pose.scale(s, s);

        // sky
        for (int i = 0; i < 48; i++) {
            float k = i / 47f;
            int r = (int) (k < 0.5f ? 0x05 + (0x1D - 0x05) * k * 2 : 0x1D + (0x3A - 0x1D) * (k - 0.5f) * 2);
            int gg = (int) (k < 0.5f ? 0x02 + (0x08 - 0x02) * k * 2 : 0x08 + (0x0D - 0x08) * (k - 0.5f) * 2);
            int b = (int) (k < 0.5f ? 0x0C + (0x33 - 0x0C) * k * 2 : 0x33 + (0x4E - 0x33) * (k - 0.5f) * 2);
            fill(g, 0, i * H / 48f, W, (i + 1) * H / 48f + 1, 0xFF000000 | r << 16 | gg << 8 | b);
        }
        // pink haze around the vortex
        for (int k = 0; k < 6; k++) circle(g, VX, VY, 520 - k * 80, 1f, argb(0.05f, k % 2 == 0 ? 0xB43CE6 : 0xFF5AD2));
        // stars
        for (float[] st : STARS) {
            float a = 0.3f + 0.7f * (0.5f + 0.5f * (float) Math.sin(t * st[4] + st[3]));
            fill(g, st[0], st[1], st[0] + st[2], st[1] + st[2], argb(a, 0xFFE8FF));
        }

        // vortex: four spiral arms
        for (int arm = 0; arm < 4; arm++) {
            for (int i = 0; i < 70; i++) {
                float k = i / 70f;
                double ang = arm * Math.PI / 2 + k * 7 - t * 0.9;
                float rad = 12 + k * 420;
                float px = VX + (float) Math.cos(ang) * rad, py = VY + (float) Math.sin(ang) * rad * 0.55f;
                float sz = (1 - k) * 16 + 3;
                fill(g, px - sz / 2, py - sz / 2, px + sz / 2, py + sz / 2, argb((1 - k) * 0.55f, arm % 2 == 1 ? 0xFF5ADC : 0xAA50FF));
            }
        }
        // the eye
        float eye = 40 + (float) Math.sin(t * 2.5) * 8;
        circle(g, VX, VY, eye * 2.4f, 1f, argb(0.18f, 0x9620DC));
        circle(g, VX, VY, eye * 1.6f, 1f, argb(0.35f, 0xFFA0FA));
        circle(g, VX, VY, eye * 0.95f, 1f, argb(0.9f, 0xFFFFFF));
        pose.pushMatrix();
        pose.translate(VX, VY);
        pose.rotate((float) Math.sin(t) * 0.2f);
        for (float dy = -eye * 0.95f; dy <= eye * 0.95f; dy += 2) {
            float hw = eye * 0.45f * (float) Math.sqrt(Math.max(0, 1 - (dy / (eye * 0.95f)) * (dy / (eye * 0.95f))));
            fill(g, -hw, dy, hw, dy + 2, 0xFF08020F);
        }
        pose.popMatrix();

        // blocks pulled into the vortex
        for (float[] d : DEBRIS) {
            d[1] -= (0.9f + (700 - d[1]) * 0.004f) * step;
            d[0] += (0.012f + 60f / (d[1] + 40) * 0.02f) * step;
            d[3] += 0.05f * step;
            if (d[1] < 20) { d[1] = 520 + RANDOM.nextFloat() * 200; d[0] = RANDOM.nextFloat() * 6.28f; }
            float px = VX + (float) Math.cos(d[0]) * d[1], py = VY + (float) Math.sin(d[0]) * d[1] * 0.55f;
            float sz = d[2] * Math.min(1f, d[1] / 200f);
            pose.pushMatrix();
            pose.translate(px, py);
            pose.rotate(d[3]);
            fill(g, -sz / 2, -sz / 2, sz / 2, sz / 2, DEBRIS_COLORS[(int) d[4]]);
            pose.popMatrix();
        }

        for (Island o : ISLANDS) drawIsland(g, pose, o, t);

        // spinning crystals in the air
        gem(g, pose, 640 + (float) Math.sin(t * 0.4) * 12, 360 + (float) Math.sin(t * 0.9) * 14, 26, t * 1.3f, 0.9f);
        gem(g, pose, 1250 + (float) Math.sin(t * 0.5) * 10, 480 + (float) Math.sin(t * 0.7) * 12, 20, t * 1.6f, 0.9f);

        // rising splinters
        for (float[] p : PARTS) {
            p[1] -= p[2] * step;
            if (p[1] < -5) { p[1] = H + 5; p[0] = RANDOM.nextFloat() * W; }
            float px = p[0] + (float) Math.sin(t * 2 + p[1] * 0.02) * 8;
            fill(g, px, p[1], px + 2, p[1] + 4, argb(0.5f, p[3] > 0.5f ? 0xFF78E6 : 0xC8A0FF));
        }

        // lightning out of the vortex
        boltIn -= dt;
        if (MiscConfig.wallpaperLightning && bolt == null && boltIn <= 0) {
            bolt = new float[15][2];
            float px = VX + (RANDOM.nextFloat() - 0.5f) * 80, py = VY;
            float tx = 200 + RANDOM.nextFloat() * 1100, ty = H * 0.55f + RANDOM.nextFloat() * H * 0.4f;
            for (int i = 0; i < 15; i++) {
                float k = i / 14f;
                bolt[i][0] = px + (tx - px) * k + (i == 0 ? 0 : (RANDOM.nextFloat() - 0.5f) * 70);
                bolt[i][1] = py + (ty - py) * k + (i == 0 ? 0 : (RANDOM.nextFloat() - 0.5f) * 30);
            }
            boltAlpha = 1;
            flash = 0.3f;
        }
        if (bolt != null) {
            for (int i = 1; i < bolt.length; i++) {
                line(g, bolt[i - 1][0], bolt[i - 1][1], bolt[i][0], bolt[i][1], 10, argb(boltAlpha * 0.3f, 0xB040FF));
                line(g, bolt[i - 1][0], bolt[i - 1][1], bolt[i][0], bolt[i][1], 3, argb(boltAlpha, 0xE6BEFF));
            }
            boltAlpha -= 0.06f * step;
            if (boltAlpha <= 0) { bolt = null; boltIn = 1 + RANDOM.nextFloat() * 2.5f; }
        }

        // shooting stars
        starIn -= dt;
        if (shootT < 0 && starIn <= 0) {
            shootT = 0;
            shootX = 500 + RANDOM.nextFloat() * 800;
            shootY = 20 + RANDOM.nextFloat() * 160;
            shootA = 0.3f + RANDOM.nextFloat() * 0.4f;
        }
        if (shootT >= 0) {
            shootT += dt;
            float k = shootT / 0.7f;
            float hx = shootX - (float) Math.cos(shootA) * k * 520, hy = shootY + (float) Math.sin(shootA) * k * 520;
            float al = Math.min(1, k / 0.1f) * Math.min(1, (1 - k) / 0.3f);
            for (int i = 0; i < 20; i++) {
                float q = i / 20f;
                float x1 = hx + (float) Math.cos(shootA) * 200 * q, y1 = hy - (float) Math.sin(shootA) * 200 * q;
                fill(g, x1 - 2, y1 - 2, x1 + 2, y1 + 2, argb(al * (1 - q), q < 0.3f ? 0xFFFFFF : 0xFF50DC));
            }
            if (k >= 1) { shootT = -1; starIn = 0.6f + RANDOM.nextFloat() * 1.5f; }
        }

        if (flash > 0) {
            fill(g, 0, 0, W, H, argb(flash, 0xDCAAFF));
            flash -= 0.04f * step;
        }

        // glitch: bands that jump sideways with cyan and magenta lines
        glitchIn -= dt;
        if (MiscConfig.wallpaperGlitch && glitchIn <= 0) { glitch = 0.18f; glitchIn = 1.5f + RANDOM.nextFloat() * 2.5f; }
        if (glitch > 0) {
            glitch -= dt;
            for (int k = 0; k < 6; k++) {
                float sy = RANDOM.nextFloat() * H, sh = 6 + RANDOM.nextFloat() * 40, off = (RANDOM.nextFloat() - 0.5f) * 90;
                fill(g, Math.max(0, off), sy, Math.min(W, W + off), sy + sh, argb(0.18f, 0x1A0830));
                fill(g, 0, sy, W, sy + 2, argb(0.3f, RANDOM.nextBoolean() ? 0x40E8FF : 0xFF40C0));
            }
        }
        pose.popMatrix();
    }

    private static void line(GuiGraphicsExtractor g, float x1, float y1, float x2, float y2, float width, int color) {
        float len = (float) Math.hypot(x2 - x1, y2 - y1);
        int steps = Math.max(1, (int) (len / 3));
        for (int i = 0; i <= steps; i++) {
            float k = i / (float) steps, x = x1 + (x2 - x1) * k, y = y1 + (y2 - y1) * k;
            fill(g, x - width / 2, y - width / 2, x + width / 2, y + width / 2, color);
        }
    }

    private static void drawIsland(GuiGraphicsExtractor g, Matrix3x2fStack pose, Island o, float t) {
        float b = 22 * o.depth() + 8;
        float ox = o.px() + (float) Math.sin(t * 0.35 + o.seed()) * 40 * o.depth();
        float oy = o.py() + (float) Math.sin(t * 0.8 + o.bob()) * 16 * o.depth();
        pose.pushMatrix();
        pose.translate(ox + o.w() * b / 2, oy);
        pose.rotate((float) Math.sin(t * 0.3 + o.seed()) * 0.08f);
        if (o.flip()) pose.scale(1, -1);
        pose.translate(-o.w() * b / 2, 0);
        for (int i = 0; i < o.w(); i++) {
            int n = o.cols()[i];
            for (int j = 0; j < n; j++) {
                int c = j == 0 ? (o.flip() ? 0xFFA23CC8 : 0xFF3F8F3A) : j == 1 ? 0xFF6B4A2E : j < n - 1 ? 0xFF4C4458 : 0xFF2C2236;
                fill(g, i * b, j * b, i * b + b + 0.5f, j * b + b + 0.5f, c);
                if (j > 0 && (i * 7 + j * 3 + o.seed()) % 4 == 0) {
                    fill(g, i * b + b * 0.25f, j * b + b * 0.25f, i * b + b * 0.75f, j * b + b * 0.75f,
                            argb(0.5f + 0.4f * (float) Math.sin(t * 4 + i + j), 0xD278FF));
                }
            }
        }
        for (int tr : o.trees()) {
            float tx = tr * b;
            fill(g, tx + b * 0.35f, -b * 1.8f, tx + b * 0.65f, 0, 0xFF4A2A5E);
            fill(g, tx - b * 0.5f, -b * 2.9f, tx + b * 1.5f, -b * 1.7f, o.flip() ? 0xFFFF5FD2 : 0xFFC040FF);
            fill(g, tx - b * 0.1f, -b * 3.5f, tx + b * 1.1f, -b * 2.8f, o.flip() ? 0xFFFFA0E8 : 0xFFE08CFF);
        }
        if (o.tower()) {
            float tx = o.w() * b * 0.62f;
            fill(g, tx, -b * 7, tx + b * 1.6f, 0, 0xFF3A2F4A);
            for (int k = 0; k < 6; k++) fill(g, tx - b * 0.2f, -b * (1.2f * k + 1), tx + b * 1.8f, -b * (1.2f * k + 1) + b * 0.25f, 0xFF5B4A74);
            for (float dy = 0; dy < b * 2.8f; dy += 2) {
                float hw = (b * 1.4f) * (1 - dy / (b * 2.8f));
                fill(g, tx + b * 0.8f - hw, -b * 7 - dy, tx + b * 0.8f + hw, -b * 7 - dy + 2, 0xFF7A3FC0);
            }
            gem(g, pose, tx + b * 0.8f, -b * 10.6f, b * 0.7f, t * 3, 1f);
        }
        pose.popMatrix();
    }

    /** A spinning crystal (light and dark half swap while it turns) with a white rift line. */
    private static void gem(GuiGraphicsExtractor g, Matrix3x2fStack pose, float cx, float cy, float h, float turn, float a) {
        float w = h * 0.72f, sq = (float) Math.cos(turn), sx = Math.max(0.15f, Math.abs(sq));
        circle(g, cx, cy, h * 1.2f + (float) Math.sin(turn * 3) * 4, 1f, argb(0.2f * a, 0xD060FF));
        int light = sq > 0 ? 0xFFC98BFF : 0xFF7E3FD0, dark = sq > 0 ? 0xFF7E3FD0 : 0xFFC98BFF;
        for (float y = -h; y < h; y += 1.5f) {
            float v = y / h, hw;
            if (v < -0.3f) hw = (w / 2) * (v + 1) / 0.7f;
            else if (v < 0.45f) hw = (w / 2) * (1 - (v + 0.3f) * 0.21f);
            else hw = (w * 0.42f) * (1 - (v - 0.45f) / 0.55f);
            hw *= sx;
            fill(g, cx - hw, cy + y, cx, cy + y + 1.5f, light);
            fill(g, cx, cy + y, cx + hw, cy + y + 1.5f, dark);
        }
        fill(g, cx - 1.5f, cy - h * 1.08f, cx + 1.5f, cy + h * 1.08f, argb(a, 0xFFFFFF));
    }
}
