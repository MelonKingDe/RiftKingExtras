package de.example.riftkingextras;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Random;

/** Purely visual kill effects: when a mob you hit dies, a little burst of particles and a sound (only you see it). */
public final class KillEffects {
    private KillEffects() {}

    static final String[] NAMES = {"Off", "Melon burst", "Hearts", "Fireworks", "Souls", "Sparks", "Notes", "Totem", "Poof", "Witch magic", "Explosion", "Smoke", "Squid ink"};
    private static final Map<Integer, double[]> HIT = new HashMap<>(); // id -> x, y, z, height, time
    private static final Random RNG = new Random();
    static int kills = 0;

    static void init() {
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && MiscConfig.killEffect > 0 && player == Minecraft.getInstance().player && entity instanceof LivingEntity)
                HIT.put(entity.getId(), new double[]{entity.getX(), entity.getY(), entity.getZ(), entity.getBbHeight(), System.currentTimeMillis()});
            return InteractionResult.PASS;
        });
    }

    static void tick(Minecraft mc) {
        if (HIT.isEmpty()) return;
        if (mc.level == null || MiscConfig.killEffect <= 0) {
            HIT.clear();
            return;
        }
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<Integer, double[]>> it = HIT.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, double[]> e = it.next();
            double[] d = e.getValue();
            Entity en = mc.level.getEntity(e.getKey());
            boolean dead;
            if (en instanceof LivingEntity le) {
                d[0] = le.getX();
                d[1] = le.getY();
                d[2] = le.getZ();
                dead = le.isDeadOrDying();
            } else dead = now - d[4] < 1500; // vanished right after your hit
            if (dead) {
                it.remove();
                burst(mc, d[0], d[1] + d[3] * 0.6, d[2]);
            } else if (en == null || now - d[4] > 12000) it.remove();
        }
    }

    static void burst(Minecraft mc, double x, double y, double z) {
        int style = MiscConfig.killEffect;
        kills++;
        FunEffects.onKill();
        ParticleOptions p = switch (style) {
            case 1 -> ParticleTypes.HAPPY_VILLAGER;
            case 2 -> ParticleTypes.HEART;
            case 3 -> ParticleTypes.FIREWORK;
            case 4 -> ParticleTypes.SOUL;
            case 5 -> ParticleTypes.ELECTRIC_SPARK;
            case 7 -> ParticleTypes.TOTEM_OF_UNDYING;
            case 8 -> ParticleTypes.POOF;
            case 9 -> ParticleTypes.WITCH;
            case 10 -> ParticleTypes.EXPLOSION;
            case 11 -> ParticleTypes.LARGE_SMOKE;
            case 12 -> ParticleTypes.SQUID_INK;
            default -> ParticleTypes.NOTE;
        };
        int n = style == 2 || style == 6 ? 8 : style == 10 ? 3 : 22;
        try {
            for (int i = 0; i < n; i++) {
                double vx = (RNG.nextDouble() - 0.5) * 0.4, vy = RNG.nextDouble() * 0.3, vz = (RNG.nextDouble() - 0.5) * 0.4;
                if (style == 6) {
                    vx = RNG.nextInt(25) / 24.0; // note colour
                    vy = vz = 0;
                }
                mc.level.addParticle(p, x + (RNG.nextDouble() - 0.5) * 0.8, y + (RNG.nextDouble() - 0.5) * 0.8, z + (RNG.nextDouble() - 0.5) * 0.8, vx, vy, vz);
            }
            if (style == 1) for (int i = 0; i < 10; i++)
                mc.level.addParticle(ParticleTypes.CRIT, x, y, z, (RNG.nextDouble() - 0.5) * 0.6, RNG.nextDouble() * 0.4, (RNG.nextDouble() - 0.5) * 0.6);
        } catch (Throwable ignored) {
        }
        if (!MiscConfig.killEffectSound) return;
        SoundEvent s = switch (style) {
            case 1 -> SoundEvents.SLIME_SQUISH_SMALL;
            case 2 -> SoundEvents.AMETHYST_BLOCK_CHIME;
            case 3 -> SoundEvents.FIREWORK_ROCKET_BLAST;
            case 4 -> SoundEvents.SOUL_ESCAPE.value();
            case 5 -> SoundEvents.TRIDENT_HIT;
            case 7 -> SoundEvents.AMETHYST_CLUSTER_BREAK;
            case 8 -> SoundEvents.PUFFER_FISH_BLOW_UP;
            case 9 -> SoundEvents.WITCH_CELEBRATE;
            case 10 -> SoundEvents.GENERIC_EXPLODE.value();
            case 11 -> SoundEvents.FIRE_EXTINGUISH;
            case 12 -> SoundEvents.SQUID_SQUIRT;
            default -> SoundEvents.NOTE_BLOCK_BELL.value();
        };
        try {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(s, 0.9f + RNG.nextFloat() * 0.3f, 0.35f));
        } catch (Throwable ignored) {
        }
    }
}
