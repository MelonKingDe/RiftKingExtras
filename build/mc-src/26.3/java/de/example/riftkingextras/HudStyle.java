package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * HUD styles. "Original" is the normal look; the others add an animated layer on top of the panel background (under
 * the text), each in the colors of the Rift:
 * <ul>
 *   <li>Void: the panel turns into deep space with twinkling stars, a light runs around the border</li>
 *   <li>Rift Tear: a glowing crack runs through the panel and pulses, now and then the panel glitches</li>
 *   <li>Aurora: soft bands of purple, pink and cyan flow through the panel like northern lights</li>
 * </ul>
 */
final class HudStyle {
    static final String[] NAMES;

    static {
        String[] base = {"Original", "Void", "Rift Tear", "Aurora"};
        NAMES = new String[base.length + HudStylesExtra.NAMES.length];
        System.arraycopy(base, 0, NAMES, 0, base.length);
        System.arraycopy(HudStylesExtra.NAMES, 0, NAMES, base.length, HudStylesExtra.NAMES.length);
    }
    private static final String[] HUDS = {"tracker", "timewarp", "scoreboard", "inventory", "music", "social", "race",
            "stalk", "dyes", "preview"};
    private static final String[] MENUS = {"invscreen", "menus", "storage", "settings"};

    private HudStyle() {}

    private static boolean applies(String feature) {
        for (String h : HUDS) if (h.equals(feature)) return true;
        if (MiscConfig.hudStyleMenus) for (String m : MENUS) if (m.equals(feature)) return true;
        return false;
    }

    static void draw(GuiGraphicsExtractor g, int x, int y, int w, int h, String feature) {
        int style = MiscConfig.hudStyle;
        if (w < 10 || h < 10 || !applies(feature)) return;
        if (Theme.rind()) {
            rindStyle(g, x, y, w, h);
            return;
        }
        if (style <= 0) {
            if (Theme.melon()) melonStyle(g, x, y, w, h);
            return;
        }
        try {
            float t = (System.currentTimeMillis() % 3_600_000L) / 1000f;
            int seed = feature.hashCode();
            switch (style) {
                case 1 -> voidStyle(g, x, y, w, h, t, seed);
                case 2 -> tearStyle(g, x, y, w, h, t, seed);
                case 3 -> auroraStyle(g, x, y, w, h, t, seed);
                default -> HudStylesExtra.draw(g, style - 4, x, y, w, h, t, seed);
            }
        } catch (RuntimeException ignored) {
        }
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

    // ------------------------------------------------------------------ Melon (the normal look of the Melon theme)

    /** Glass: a bit darker inside, soft green light from the top, a thin green outline with a bright tab on top. */
    /** Rind: a hairline frame and a short accent mark on the left edge, nothing glows or moves. */
    private static void rindStyle(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        TrackerHud.border(g, x, y, x + w, y + h, Theme.HAIRLINE);
        Theme.markLeft(g, x, y, y + Math.min(h, 22));
    }

    private static void melonStyle(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        TrackerHud.rect(g, x + 1, y + 1, x + w - 1, y + h - 1, 0x2A000000);
        int glow = Math.min(8, h / 3);
        for (int i = 0; i < glow; i++) {
            TrackerHud.rect(g, x + 2, y + 1 + i, x + w - 2, y + 2 + i, argb(0.11f * (1f - i / (float) glow), 0x2BD67B));
        }
        TrackerHud.border(g, x, y, x + w, y + h, 0xA02BD67B);
        int tab = Math.max(8, Math.min(28, w / 4));
        TrackerHud.rect(g, x + 4, y, x + 4 + tab, y + 1, 0xFF2BD67B);
    }

    // ------------------------------------------------------------------ Void

    private static void voidStyle(GuiGraphicsExtractor g, int x, int y, int w, int h, float t, int seed) {
        // deeper, darker inside with a faint purple haze at the bottom
        TrackerHud.rect(g, x + 1, y + 1, x + w - 1, y + h - 1, 0x66000004);
        int haze = Math.max(1, h / 3);
        for (int i = 0; i < haze; i += 2) {
            float a = 0.10f * i / haze;
            TrackerHud.rect(g, x + 1, y + h - 1 - haze + i, x + w - 1, y + h - 1 - haze + i + 2, argb(a, 0x6A2AB0));
        }
        // stars: a few per 400 pixels, each twinkling in its own rhythm, slowly drifting left
        int count = Math.max(4, w * h / 420);
        for (int i = 0; i < count; i++) {
            float fx = hash(seed, i * 2), fy = hash(seed, i * 2 + 1);
            float drift = (fx + t * (0.004f + 0.006f * hash(i, 7))) % 1f;
            int sx = x + 2 + (int) ((1f - drift) * (w - 5)), sy = y + 2 + (int) (fy * (h - 5));
            float tw = 0.35f + 0.65f * (0.5f + 0.5f * (float) Math.sin(t * (1.2f + 2f * hash(i, 3)) + i));
            int color = hash(i, 11) < 0.25f ? 0xD8B8FF : hash(i, 13) < 0.15f ? 0xA8E8FF : 0xFFFFFF;
            TrackerHud.rect(g, sx, sy, sx + 1, sy + 1, argb(0.85f * tw, color));
            if (hash(i, 17) < 0.12f && tw > 0.8f) { // a few bigger ones with a small cross
                TrackerHud.rect(g, sx - 1, sy, sx + 2, sy + 1, argb(0.35f * tw, color));
                TrackerHud.rect(g, sx, sy - 1, sx + 1, sy + 2, argb(0.35f * tw, color));
            }
        }
        // a light that runs around the border
        int per = 2 * (w + h - 2);
        float head = (t * 70f + hash(seed, 99) * per) % per;
        int len = Math.min(48, per / 4);
        for (int k = 0; k < len; k++) {
            int[] p = perimeter(x, y, w, h, Math.floorMod((int) head - k, per));
            float a = 1f - k / (float) len;
            TrackerHud.rect(g, p[0], p[1], p[0] + 1, p[1] + 1, argb(a, k < 3 ? 0xFFFFFF : 0xC890FF));
        }
    }

    private static int[] perimeter(int x, int y, int w, int h, int d) {
        if (d < w) return new int[]{x + d, y};
        d -= w;
        if (d < h - 1) return new int[]{x + w - 1, y + 1 + d};
        d -= h - 1;
        if (d < w - 1) return new int[]{x + w - 2 - d, y + h - 1};
        d -= w - 1;
        return new int[]{x, y + h - 2 - Math.min(d, h - 2)};
    }

    // ------------------------------------------------------------------ Rift Tear

    private static void tearStyle(GuiGraphicsExtractor g, int x, int y, int w, int h, float t, int seed) {
        float pulse = 0.55f + 0.45f * (float) Math.sin(t * 2.2f + seed % 7);
        // a jagged crack from left to right, a little above the middle
        float base = 0.35f + 0.3f * hash(seed, 1);
        int prev = -1;
        for (int cx = x + 2; cx < x + w - 2; cx++) {
            float u = (cx - x) / (float) w;
            float zig = (float) (Math.sin(u * 23 + seed) * 0.45 + Math.sin(u * 61 + seed * 0.3) * 0.25
                    + Math.sin(u * 7 + t * 0.6) * 0.3);
            int cy = y + (int) (h * base + zig * h * 0.12f);
            int top = prev < 0 ? cy : Math.min(prev, cy), bottom = prev < 0 ? cy : Math.max(prev, cy);
            // wide soft glow, then the bright core
            TrackerHud.rect(g, cx, top - 4, cx + 1, bottom + 5, argb(0.07f * pulse, 0xB040FF));
            TrackerHud.rect(g, cx, top - 2, cx + 1, bottom + 3, argb(0.16f * pulse, 0xC060FF));
            TrackerHud.rect(g, cx, top, cx + 1, bottom + 1, argb(0.55f + 0.4f * pulse, 0xF0D8FF));
            prev = cy;
            // small side cracks
            if (hash(seed, cx - x) < 0.04f) {
                int len = 2 + (int) (hash(cx, seed) * 6);
                int dir = hash(cx, 5) < 0.5f ? -1 : 1;
                for (int k = 1; k <= len; k++) {
                    TrackerHud.rect(g, cx + k / 2, cy + dir * k, cx + k / 2 + 1, cy + dir * k + 1, argb(0.5f * pulse * (1f - k / (float) (len + 1)), 0xE0B0FF));
                }
            }
        }
        // glitch: every few seconds for a moment, two rows jump sideways in cyan and magenta
        float cycle = (t + hash(seed, 3) * 4f) % 3.2f;
        if (cycle < 0.14f) {
            int phase = (int) ((t + hash(seed, 3) * 4f) / 3.2f);
            for (int k = 0; k < 3; k++) {
                int gy = y + 2 + (int) (hash(phase, k + seed) * (h - 4));
                int gx = x + 1 + (int) (hash(k, phase) * w * 0.5f);
                int gw = (int) (w * (0.2f + 0.4f * hash(phase, k * 3)));
                int off = (hash(k, phase * 7) < 0.5f ? -1 : 1) * (2 + (int) (hash(phase, k * 11) * 4));
                TrackerHud.rect(g, Math.max(x + 1, gx + off), gy, Math.min(x + w - 1, gx + off + gw), gy + 1, 0x8840E8FF);
                TrackerHud.rect(g, Math.max(x + 1, gx - off), gy + 1, Math.min(x + w - 1, gx - off + gw), gy + 2, 0x88FF40C0);
            }
        }
    }

    // ------------------------------------------------------------------ Aurora

    private static final int[] AURORA = {0x9A40FF, 0xFF50C8, 0x40D8FF, 0x6A2AFF};

    private static void auroraStyle(GuiGraphicsExtractor g, int x, int y, int w, int h, float t, int seed) {
        for (int band = 0; band < 2; band++) {
            float speed = band == 0 ? 0.5f : -0.35f;
            for (int cx = x + 1; cx < x + w - 1; cx += 2) {
                float u = (cx - x) / 60f;
                float center = 0.35f + band * 0.3f + 0.16f * (float) Math.sin(u * 1.3f + t * speed + seed + band * 2)
                        + 0.06f * (float) Math.sin(u * 3.1f - t * 0.9f);
                float thick = 0.18f + 0.08f * (float) Math.sin(u * 0.8f + t * 0.7f + band);
                float hue = (u * 0.35f + t * 0.08f + band * 0.5f) % 1f;
                if (hue < 0) hue += 1f;
                float pos = hue * AURORA.length;
                int c = RkeColors.rgb(AURORA[(int) pos % AURORA.length], AURORA[((int) pos + 1) % AURORA.length], pos - (int) pos);
                float bright = 0.6f + 0.4f * (float) Math.sin(u * 2.2f + t * 1.3f + band * 3);
                int cy = y + (int) (h * center), half = Math.max(2, (int) (h * thick / 2));
                // soft: three layers getting thinner and stronger toward the middle
                for (int layer = 0; layer < 3; layer++) {
                    int hh = half * (3 - layer) / 3;
                    float a = (0.05f + 0.045f * layer) * bright;
                    int y1 = Math.max(y + 1, cy - hh), y2 = Math.min(y + h - 1, cy + hh);
                    if (y2 > y1) TrackerHud.rect(g, cx, y1, Math.min(cx + 2, x + w - 1), y2, argb(a, c));
                }
            }
        }
        // a shimmer that moves along the top edge
        float sx = ((t * 0.25f + hash(seed, 2)) % 1f) * (w + 60) - 30;
        for (int k = -30; k <= 30; k++) {
            int px = x + (int) sx + k;
            if (px <= x || px >= x + w - 1) continue;
            float a = 0.55f * (1f - Math.abs(k) / 30f);
            TrackerHud.rect(g, px, y + 1, px + 1, y + 2, argb(a, 0xF0E0FF));
        }
    }
}
