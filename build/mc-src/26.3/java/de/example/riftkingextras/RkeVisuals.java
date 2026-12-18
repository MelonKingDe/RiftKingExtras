package de.example.riftkingextras;

import de.example.riftkingextras.mixin.AbstractContainerScreenAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.phys.Vec3;

/**
 * The smaller parts of RKE Look: vanilla containers (hopper, dropper, shulker box, chests when the RKE menus are off)
 * as an RKE panel, glowing particles, violet hit flash, camera lean and hit shake, and amethyst UI clicks.
 */
public final class RkeVisuals {
    private RkeVisuals() {}

    public static final int HIT_COLOR = 0xB39B30FF; // ARGB, vanilla is 0xB3FF0000
    private static final int PANEL = 0xF6120A1E, PANEL_BORDER = 0xFF8A4FD8, SLOT = 0xFF1E1230, SLOT_BORDER = 0xFF3C2560;

    /** Called after a vanilla container drew its texture: an RKE panel and slot frames on top of it. */
    public static void containerPanel(AbstractContainerScreen<?> screen, GuiGraphicsExtractor g) {
        if (!MiscConfig.lookChests) return;
        try {
            AbstractContainerScreenAccessor a = (AbstractContainerScreenAccessor) screen;
            int l = a.riftkingextras$leftPos(), t = a.riftkingextras$topPos();
            int w = a.riftkingextras$imageWidth(), h = a.riftkingextras$imageHeight();
            TrackerHud.rrect(g, l - 1, t - 1, l + w + 1, t + h + 1, Theme.tint(0x558A4FD8)); // soft glow
            TrackerHud.rrect(g, l, t, l + w, t + h, Theme.tint(PANEL));
            TrackerHud.border(g, l, t, l + w, t + h, Theme.tint(PANEL_BORDER));
            for (Slot s : a.riftkingextras$getMenu().slots) {
                if (!s.isActive()) continue;
                int x = l + s.x - 1, y = t + s.y - 1;
                g.fill(x, y, x + 18, y + 18, Theme.tint(SLOT_BORDER));
                g.fill(x + 1, y + 1, x + 17, y + 17, Theme.tint(SLOT));
            }
        } catch (Throwable ignored) {
        }
    }

    public static int labelColor(Object screen, int original) {
        return MiscConfig.lookChests && isVanillaPanel(screen) ? Theme.tint(0xFFD9C8FF) : original;
    }

    public static boolean isVanillaPanel(Object screen) {
        return screen instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen
                || screen instanceof net.minecraft.client.gui.screens.inventory.HopperScreen
                || screen instanceof net.minecraft.client.gui.screens.inventory.DispenserScreen
                || screen instanceof net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
    }

    // ------------------------------------------------------------------ camera

    private static float roll = 0;
    private static long lastNanos = 0;

    /** Camera roll in degrees: leaning into sideways movement, and a short shake when hit. */
    public static float cameraRoll() {
        if (!MiscConfig.camLean && !MiscConfig.camShake) {
            roll = 0;
            return 0;
        }
        LocalPlayer p = Minecraft.getInstance().player;
        long now = System.nanoTime();
        float dt = lastNanos == 0 ? 0.016f : Math.min(0.1f, (now - lastNanos) / 1e9f);
        lastNanos = now;
        if (p == null) return 0;
        float target = 0;
        if (MiscConfig.camLean) {
            Vec3 v = p.getDeltaMovement();
            double yaw = Math.toRadians(p.getYRot());
            double sideways = v.x * -Math.cos(yaw) + v.z * -Math.sin(yaw); // positive = moving right
            target = (float) Math.max(-2.5, Math.min(2.5, sideways * 10));
        }
        roll += (target - roll) * Math.min(1f, dt * 7f);
        float shake = 0;
        if (MiscConfig.camShake && p.hurtTime > 0) shake = (float) Math.sin(now / 1e9 * 55) * p.hurtTime * 0.3f;
        return roll + shake;
    }

    // ------------------------------------------------------------------ sounds

    /** Amethyst chime instead of the vanilla button click. Returns false if the vanilla sound should play. */
    public static boolean uiClick(SoundManager sounds) {
        if (!MiscConfig.uiSounds) return false;
        try {
            sounds.play(de.example.riftkingextras.compat.Sounds.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.35f + (float) Math.random() * 0.25f, 0.8f));
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
