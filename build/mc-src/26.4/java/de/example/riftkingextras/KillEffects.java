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

    static final String[] CLASSIC = {"Off", "Melon burst", "Hearts", "Fireworks", "Souls", "Sparks", "Notes", "Totem", "Poof", "Witch magic", "Explosion", "Smoke", "Squid ink"};
    /** After the classic particle effects: an HD burst for every orbiting sprite. */
    static final String[] NAMES = names();
    private static final java.util.List<double[]> BURSTS = new java.util.ArrayList<>(); // x, y, z, start time, design

    private static String[] names() {
        String[] n = new String[CLASSIC.length + CosmeticArt.ORBITS.length];
        System.arraycopy(CLASSIC, 0, n, 0, CLASSIC.length);
        for (int i = 0; i < CosmeticArt.ORBITS.length; i++) n[CLASSIC.length + i] = CosmeticArt.ORBITS[i].name() + " burst (HD)";
        return n;
    }

    /** Draws the HD bursts: a flash in the middle and little pictures flying out and falling. */
    private static void drawBursts(WorldDraw.Frame f) {
        if (BURSTS.isEmpty()) return;
        long now = System.currentTimeMillis();
        BURSTS.removeIf(b -> now - b[3] > 1100);
        for (double[] b : BURSTS) {
            CosmeticArt.Design d = CosmeticArt.ORBITS[(int) b[4]];
            net.minecraft.resources.Identifier tex = CosmeticTextures.get(d);
            if (tex == null) continue;
            double age = (now - b[3]) / 1000.0;
            if (age < 0.35) { // the flash
                double k = age / 0.35;
                f.spriteFacing(tex, b[0], b[1], b[2], 0.3 + k * 1.1, 0.3 + k * 1.1, ((int) ((1 - k) * 200) << 24) | 0xFFFFFF);
            }
            java.util.Random r = new java.util.Random((long) b[3]);
            for (int i = 0; i < 10; i++) {
                double ang = i * Math.PI * 2 / 10 + r.nextDouble() * 0.5, sp = 1.4 + r.nextDouble() * 1.2, up = 1.6 + r.nextDouble() * 1.6;
                double px = b[0] + Math.cos(ang) * sp * age, pz = b[2] + Math.sin(ang) * sp * age, py = b[1] + up * age - 4.5 * age * age;
                double s = 0.22 * (1 - age * 0.6);
                int a = (int) (255 * Math.max(0, Math.min(1, (1.1 - age) / 0.4)));
                f.spriteFacing(tex, px, py, pz, s, s, (a << 24) | 0xFFFFFF);
            }
        }
    }
    private static final Map<Integer, double[]> HIT = new HashMap<>(); // id -> x, y, z, height, time
    private static final Random RNG = new Random();
    static int kills = 0;

    static void init() {
        WorldDraw.register(KillEffects::drawBursts);
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && (MiscConfig.killEffect > 0 || FunConfig.c.killCounter) && player == Minecraft.getInstance().player && entity instanceof LivingEntity)
                HIT.put(entity.getId(), new double[]{entity.getX(), entity.getY(), entity.getZ(), entity.getBbHeight(), System.currentTimeMillis()});
            return InteractionResult.PASS;
        });
    }

    static void tick(Minecraft mc) {
        if (HIT.isEmpty()) return;
        if (mc.level == null || (MiscConfig.killEffect <= 0 && !FunConfig.c.killCounter)) {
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
                if (FunConfig.c.killCounter) CoinGraph.kill(en == null ? "Mob" : en.getType().getDescription().getString());
                if (MiscConfig.killEffect > 0) burst(mc, d[0], d[1] + d[3] * 0.6, d[2]);
            } else if (en == null || now - d[4] > 12000) it.remove();
        }
    }

    static void burst(Minecraft mc, double x, double y, double z) {
        int style = MiscConfig.killEffect;
        kills++;
        FunEffects.onKill();
        if (style >= CLASSIC.length && style < NAMES.length) {
            BURSTS.add(new double[]{x, y, z, System.currentTimeMillis(), style - CLASSIC.length});
            if (BURSTS.size() > 20) BURSTS.remove(0);
            if (MiscConfig.killEffectSound) try {
                mc.getSoundManager().play(de.example.riftkingextras.compat.Sounds.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f + RNG.nextFloat() * 0.3f, 0.4f));
            } catch (Throwable ignored) {
            }
            return;
        }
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
            case 7 -> de.example.riftkingextras.compat.Sounds.event("block.amethyst_cluster.break");
            case 8 -> SoundEvents.PUFFER_FISH_BLOW_UP;
            case 9 -> SoundEvents.WITCH_CELEBRATE;
            case 10 -> SoundEvents.GENERIC_EXPLODE.value();
            case 11 -> SoundEvents.FIRE_EXTINGUISH;
            case 12 -> SoundEvents.SQUID_SQUIRT;
            default -> SoundEvents.NOTE_BLOCK_BELL.value();
        };
        try {
            mc.getSoundManager().play(de.example.riftkingextras.compat.Sounds.forUI(s, 0.9f + RNG.nextFloat() * 0.3f, 0.35f));
        } catch (Throwable ignored) {
        }
    }
}
