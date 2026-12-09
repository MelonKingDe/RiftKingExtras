package de.example.riftkingextras;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;

/** A small X around the crosshair when you hit something (like in shooters), with an optional soft tick. */
public final class HitMarker {
    private HitMarker() {}

    private static long hitAt = 0;

    static void init() {
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && MiscConfig.hitMarker && player == Minecraft.getInstance().player) {
                hitAt = System.currentTimeMillis();
                if (MiscConfig.hitMarkerSound) {
                    try {
                        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HAT.value(), 1.8f, 0.35f));
                    } catch (Throwable ignored) {
                    }
                }
            }
            return InteractionResult.PASS;
        });
    }

    static void render(GuiGraphicsExtractor g) {
        long age = System.currentTimeMillis() - hitAt;
        if (!MiscConfig.hitMarker || age > 260) return;
        float k = 1 - age / 260f;
        int a = (int) (k * 255) << 24;
        int c = a | 0xFFFFFF;
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        int r0 = 4 + (int) ((1 - k) * 2), r1 = r0 + 3;
        for (int i = r0; i < r1; i++) {
            g.fill(cx - i, cy - i, cx - i + 1, cy - i + 1, c);
            g.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, c);
            g.fill(cx - i, cy + i, cx - i + 1, cy + i + 1, c);
            g.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, c);
        }
    }
}
