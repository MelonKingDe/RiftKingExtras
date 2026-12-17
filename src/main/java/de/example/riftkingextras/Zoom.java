package de.example.riftkingextras;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * Zoom like OptiFine: hold the zoom key (default C), scroll to zoom further in or out, smooth in and out, and the
 * mouse turns slower while zoomed.
 */
public final class Zoom {
    private Zoom() {}

    private static KeyMapping key;
    private static float target = 4f;      // how many times closer while zoomed
    private static float current = 1f;    // eased factor, 1 = no zoom
    private static long last = 0;

    static void init(KeyMapping.Category category) {
        key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.riftkingextras.zoom", de.example.riftkingextras.compat.Input.KEYBOARD, InputConstants.KEY_C, category));
    }

    public static boolean zooming() {
        return MiscConfig.zoom && key != null && key.isDown() && Minecraft.getInstance().gui.screen() == null;
    }

    /** The FOV divisor right now (1 = normal); eased so zooming is smooth. */
    public static float factor() {
        long now = System.nanoTime();
        float dt = last == 0 ? 0.016f : Math.min(0.1f, (now - last) / 1e9f);
        last = now;
        float want = zooming() ? target : 1f;
        if (!MiscConfig.zoomSmooth) current = want;
        else current += (want - current) * (1f - (float) Math.exp(-dt * 14f));
        if (Math.abs(current - want) < 0.001f) current = want;
        return current;
    }

    public static float fov(float fov) {
        float f = factor();
        return f <= 1.0001f ? fov : fov / f;
    }

    /** Scrolling while zoomed changes the zoom instead of the hotbar slot; true = handled. */
    public static boolean scroll(double amount) {
        if (!zooming()) return false;
        target = Math.max(1.5f, Math.min(30f, target * (amount > 0 ? 1.2f : 1 / 1.2f)));
        return true;
    }

    /** Mouse turning is slowed down by the zoom so aiming stays steady. */
    public static double turn(double v) {
        return current > 1.01f ? v / current : v;
    }
}
