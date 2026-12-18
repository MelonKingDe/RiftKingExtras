package de.example.riftkingextras;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * RKE Look, Rift textures: every texture is recolored while it is loaded (on your computer, nothing is shipped):
 * greens become magenta and purple like the Rift, blues violet, yellows warm pink, and grays get a violet tint.
 * Reds, browns and oranges stay, so the world keeps some contrast. Costs time only while loading, no FPS.
 */
public final class RiftTextures {
    private RiftTextures() {}

    public static boolean active() {
        return MiscConfig.lookTextures;
    }

    /** Textures that are not recolored: the title logo, fonts and RKE's own. */
    public static boolean skip(Identifier id) {
        if (id == null) return false;
        String ns = id.getNamespace(), path = id.getPath();
        return ns.equals("riftkingextras") || path.contains("gui/title") || path.contains("font/") || path.startsWith("textures/font");
    }

    public static void recolor(NativeImage image) {
        if (image == null) return;
        int w = image.getWidth(), h = image.getHeight();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int c = image.getPixel(x, y);
                if ((c >>> 24) == 0) continue;
                int n = rift(c);
                if (n != c) image.setPixel(x, y, n);
            }
        }
    }

    public static void recolor(int[] argb) {
        if (argb == null) return;
        for (int i = 0; i < argb.length; i++) argb[i] = rift(argb[i]);
    }

    /** One ARGB color in the Rift style. */
    public static int rift(int argb) {
        int a = argb >>> 24;
        float r = ((argb >> 16) & 255) / 255f, g = ((argb >> 8) & 255) / 255f, b = (argb & 255) / 255f;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        float v = max, d = max - min, s = max == 0 ? 0 : d / max;
        float hue;
        if (d == 0) hue = 0;
        else if (max == r) hue = 60 * (((g - b) / d) % 6);
        else if (max == g) hue = 60 * ((b - r) / d + 2);
        else hue = 60 * ((r - g) / d + 4);
        if (hue < 0) hue += 360;

        if (s < 0.18f) {
            // grays: a clear violet tint
            hue = 275;
            s = Math.min(1f, s + 0.16f * (1f - v * 0.3f));
            v *= 0.96f;
        } else if (hue >= 60 && hue <= 175 && s > 0.12f) {
            // greens: magenta and purple
            float t = (hue - 60) / 115f;
            hue = 300 - 40 * t;
            s = Math.min(1f, s * 1.05f);
        } else if (hue > 175 && hue <= 250) {
            // blues: violet
            hue = hue + (265 - hue) * 0.6f;
        } else if (hue >= 40 && hue < 60 && s > 0.2f) {
            // yellows: warm pink
            hue = hue - (hue - 20) * 0.35f;
        } else {
            return argb;
        }
        return (a << 24) | hsv(hue, s, v);
    }

    private static int hsv(float hue, float s, float v) {
        hue = ((hue % 360) + 360) % 360;
        float c = v * s, x = c * (1 - Math.abs((hue / 60) % 2 - 1)), m = v - c;
        float r, g, b;
        if (hue < 60) { r = c; g = x; b = 0; }
        else if (hue < 120) { r = x; g = c; b = 0; }
        else if (hue < 180) { r = 0; g = c; b = x; }
        else if (hue < 240) { r = 0; g = x; b = c; }
        else if (hue < 300) { r = x; g = 0; b = c; }
        else { r = c; g = 0; b = x; }
        int ri = Math.round((r + m) * 255), gi = Math.round((g + m) * 255), bi = Math.round((b + m) * 255);
        return (Math.max(0, Math.min(255, ri)) << 16) | (Math.max(0, Math.min(255, gi)) << 8) | Math.max(0, Math.min(255, bi));
    }

    /** Switches the Rift textures on or off (reloads all textures). */
    public static void set(boolean on) {
        if (MiscConfig.lookTextures == on) return;
        MiscConfig.lookTextures = on;
        MiscConfig.save();
        try {
            Minecraft.getInstance().reloadResourcePacks();
        } catch (Throwable ignored) {
        }
    }
}
