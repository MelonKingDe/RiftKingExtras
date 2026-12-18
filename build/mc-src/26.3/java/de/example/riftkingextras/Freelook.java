package de.example.riftkingextras;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * Freelook: hold the key (default Left Alt) to look around your character in third person while you keep walking in
 * the same direction; let go and the camera snaps back. Switched off on Hypixel, where freelook is not allowed.
 */
public final class Freelook {
    private Freelook() {}

    private static KeyMapping key;
    private static boolean active = false;
    private static CameraType before = null;
    private static float yaw = 0, pitch = 0;

    static void init(KeyMapping.Category category) {
        key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.riftkingextras.freelook", de.example.riftkingextras.compat.Input.KEYBOARD, InputConstants.KEY_LALT, category));
    }

    public static boolean active() {
        return active;
    }

    static void tick(Minecraft mc) {
        // not allowed on Hypixel: there it never turns on
        boolean want = MiscConfig.freelook && key != null && key.isDown() && mc.player != null && mc.gui.screen() == null
                && !AutoRejoin.onHypixel(mc) && !SkyBlockState.onSkyBlock;
        if (want && !active) {
            active = true;
            yaw = pitch = 0;
            before = mc.options.getCameraType();
            if (before.isFirstPerson()) mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (!want && active) {
            active = false;
            if (before != null) mc.options.setCameraType(before);
            before = null;
        }
    }

    /** Mouse movement while freelooking turns the camera, not the player. */
    public static void turn(double dYaw, double dPitch) {
        yaw += (float) dYaw * 0.15f;
        pitch = Math.max(-90f, Math.min(90f, pitch + (float) dPitch * 0.15f));
    }

    public static float yaw(float v) {
        return active ? v + yaw : v;
    }

    public static float pitch(float v) {
        return active ? Math.max(-90f, Math.min(90f, v + pitch)) : v;
    }
}
