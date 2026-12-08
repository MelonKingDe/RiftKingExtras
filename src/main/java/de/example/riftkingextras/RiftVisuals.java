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
        if (Theme.melon()) { // melon green, pulsing toward a light mint
            int r = (int) (0x2B + (0xA8 - 0x2B) * pulse), g = (int) (0xD6 + (0xFF - 0xD6) * pulse), b = (int) (0x7B + (0xC8 - 0x7B) * pulse);
            return 0xFF000000 | r << 16 | g << 8 | b;
        }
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
        return a << 24 | (Theme.melon() ? 0x2BD67B : 0xB060FF);
    }

    // ------------------------------------------------------------------ rift light

    private static final org.joml.Vector3f RIFT_TINT = new org.joml.Vector3f(0.86f, 0.52f, 1.0f);
    private static boolean lightApplied = false;

    /** Before the lightmap is built: torches and lamps light in purple while you are in the Rift. */
    public static void lightmap(net.minecraft.client.renderer.state.LightmapRenderState state) {
        boolean on = MiscConfig.riftLight && SkyBlockState.inRift;
        if (on) state.blockLightTint = RIFT_TINT;
        if (on != lightApplied) {
            lightApplied = on;
            state.needsUpdate = true;
        }
    }

    // ------------------------------------------------------------------ water sparkles

    private static final java.util.Random RANDOM = new java.util.Random();

    /** Little glints on the water surface around you, as if the sky shone in it. */
    private static void sparkle(Minecraft mc) {
        if (!MiscConfig.waterSparkle || mc.level == null || mc.player == null) return;
        if (!SkyBlockState.inRift && !MiscConfig.waterSparkleEverywhere) return;
        net.minecraft.core.BlockPos.MutableBlockPos pos = new net.minecraft.core.BlockPos.MutableBlockPos();
        int px = mc.player.getBlockX(), py = mc.player.getBlockY(), pz = mc.player.getBlockZ();
        for (int i = 0; i < 10; i++) {
            int x = px + RANDOM.nextInt(29) - 14, z = pz + RANDOM.nextInt(29) - 14;
            for (int y = py + 4; y >= py - 10; y--) {
                pos.set(x, y, z);
                net.minecraft.world.level.material.FluidState fluid = mc.level.getFluidState(pos);
                if (fluid.isEmpty()) continue;
                if (!fluid.is(net.minecraft.tags.FluidTags.WATER)) break;
                pos.set(x, y + 1, z);
                if (!mc.level.getFluidState(pos).isEmpty() || !mc.level.getBlockState(pos).isAir()) break;
                pos.set(x, y, z);
                float h = fluid.getHeight(mc.level, pos);
                mc.level.addParticle(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
                        x + RANDOM.nextDouble(), y + h + 0.02, z + RANDOM.nextDouble(), 0, 0, 0);
                break;
            }
        }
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
        try {
            sparkle(mc);
        } catch (RuntimeException ignored) {
        }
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
