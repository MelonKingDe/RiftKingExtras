package de.example.riftkingextras;

import net.minecraft.client.Minecraft;

import java.lang.reflect.Method;

/**
 * Small world visuals: the block outline in the RKE colors (purple, pulsing, with a soft glow) and purple water in
 * the Rift.
 */
public final class RiftVisuals {
    private RiftVisuals() {}

    // ------------------------------------------------------------------ block outline

    public static boolean outlineOn() {
        return MiscConfig.outlineEnabled;
    }

    /** The color of the outline lines (ARGB). */
    public static int outlineColor() {
        float pulse = MiscConfig.outlinePulse ? 0.5f + 0.5f * (float) Math.sin(System.currentTimeMillis() / 1000.0 * 2.6) : 1f;
        int a = 0xFF, r = (int) (0xB0 + (0xE8 - 0xB0) * pulse), g = (int) (0x60 + (0xC8 - 0x60) * pulse), b = 0xFF;
        return a << 24 | r << 16 | g << 8 | b;
    }

    public static float outlineWidth(float vanilla) {
        return vanilla * (0.5f + MiscConfig.outlineThickness * 0.5f);
    }

    /** The soft glow behind the lines (thick and see-through), or 0 if off. */
    public static int glowColor() {
        if (!MiscConfig.outlineGlow) return 0;
        float pulse = 0.5f + 0.5f * (float) Math.sin(System.currentTimeMillis() / 1000.0 * 2.6);
        int a = (int) (0x30 + 0x30 * pulse);
        return a << 24 | 0xB060FF;
    }

    // ------------------------------------------------------------------ purple water

    private static boolean lastRiftWater = false;

    public static int waterColor(int vanilla) {
        if (!MiscConfig.riftWater || !SkyBlockState.inRift) return vanilla;
        int target = 0x9A48F0;
        float k = 0.75f;
        int r = (int) ((vanilla >> 16 & 0xFF) * (1 - k) + (target >> 16 & 0xFF) * k);
        int g = (int) ((vanilla >> 8 & 0xFF) * (1 - k) + (target >> 8 & 0xFF) * k);
        int b = (int) ((vanilla & 0xFF) * (1 - k) + (target & 0xFF) * k);
        return (vanilla & 0xFF000000) | r << 16 | g << 8 | b;
    }

    /** Water colors are baked into the chunks: rebuild them when the purple water turns on or off. */
    static void tick(Minecraft mc) {
        boolean now = MiscConfig.riftWater && SkyBlockState.inRift;
        if (now != lastRiftWater) {
            lastRiftWater = now;
            if (mc.level != null) {
                try {
                    Method m = mc.levelRenderer.getClass().getMethod("allChanged");
                    m.invoke(mc.levelRenderer);
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                }
            }
        }
    }
}
