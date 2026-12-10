package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

import java.util.Random;

/** A particle trail behind you while you move (client-side: only you see it). */
public final class Trails {
    private Trails() {}

    static final String[] NAMES = {"Off", "Melon", "Hearts", "Flames", "Souls", "End rods", "Notes", "Snow", "Bubbles", "Cherry", "Enchant", "Totem", "Glow", "Ash", "Water drops", "Sculk souls", "Nautilus"};
    private static final Random R = new Random();
    private static int t = 0;

    static void tick(Minecraft mc) {
        int style = MiscConfig.trail;
        LocalPlayer p = mc.player;
        if (style <= 0 || p == null || mc.level == null || p.isInvisible()) return;
        double dx = p.getX() - p.xo, dz = p.getZ() - p.zo;
        boolean moving = dx * dx + dz * dz > 0.0016;
        if (!moving) return;
        t++;
        int every = style == 2 || style == 6 ? 4 : 1;
        if (t % every != 0) return;
        ParticleOptions o = switch (style) {
            case 1 -> ParticleTypes.HAPPY_VILLAGER;
            case 2 -> ParticleTypes.HEART;
            case 3 -> ParticleTypes.SMALL_FLAME;
            case 4 -> ParticleTypes.SOUL_FIRE_FLAME;
            case 5 -> ParticleTypes.END_ROD;
            case 6 -> ParticleTypes.NOTE;
            case 7 -> ParticleTypes.SNOWFLAKE;
            case 8 -> ParticleTypes.BUBBLE_POP;
            case 9 -> ParticleTypes.CHERRY_LEAVES;
            case 10 -> ParticleTypes.ENCHANT;
            case 11 -> ParticleTypes.TOTEM_OF_UNDYING;
            case 12 -> ParticleTypes.GLOW;
            case 13 -> ParticleTypes.ASH;
            case 14 -> ParticleTypes.DRIPPING_WATER;
            case 15 -> ParticleTypes.SCULK_SOUL;
            default -> ParticleTypes.NAUTILUS;
        };
        try {
            double x = p.getX() - dx * 2 + (R.nextDouble() - 0.5) * 0.4, y = p.getY() + 0.1 + R.nextDouble() * 0.2, z = p.getZ() - dz * 2 + (R.nextDouble() - 0.5) * 0.4;
            double vx = style == 6 ? R.nextInt(25) / 24.0 : 0, vy = style == 5 || style == 7 ? 0.02 : 0;
            mc.level.addParticle(o, x, y, z, vx, vy, 0);
        } catch (Throwable ignored) {
        }
    }
}
