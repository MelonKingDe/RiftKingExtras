package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3x2fStack;

/**
 * The fun features:
 * <ul>
 *   <li>Rift transition: after a warp (a new world) the screen opens like a rift</li>
 *   <li>Rift trail: purple splinters behind you (and other RKE users), only on your screen</li>
 *   <li>Panic mode: the race HUD shakes and turns red when your rival comes close, fireworks when you overtake</li>
 *   <li>Head bob: your character nods along while music plays (third person)</li>
 * </ul>
 */
public final class FunFeatures {
    private static final RandomSource RANDOM = RandomSource.create();

    private FunFeatures() {}

    // ================================================================== every tick

    private static ClientLevel lastLevel = null;
    private static int tickCount = 0;

    static void tick(Minecraft mc) {
        tickCount++;
        // a new world = a warp or server switch: play the rift transition
        if (mc.level != lastLevel) {
            if (mc.level != null && lastLevel != null && MiscConfig.funTransition) startTransition();
            lastLevel = mc.level;
        }
        if (mc.level == null || mc.player == null) return;
        if (MiscConfig.funTrail) trail(mc);
        panicTick(mc);
    }

    // ================================================================== rift transition

    private static long transitionStart = 0;
    private static final long TRANSITION_MS = 1100;

    private static void startTransition() {
        transitionStart = System.currentTimeMillis();
        try {
            Minecraft.getInstance().getSoundManager().play(de.example.riftkingextras.compat.Sounds.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 0.6f, 1.0f));
        } catch (RuntimeException ignored) {
        }
    }

    /** The screen starts as a purple rift; a jagged crack opens in the middle until the world is free again. */
    static void renderTransition(GuiGraphicsExtractor g) {
        if (transitionStart == 0) return;
        long age = System.currentTimeMillis() - transitionStart;
        if (age > TRANSITION_MS) {
            transitionStart = 0;
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        float t = age / (float) TRANSITION_MS;
        float open = ease(Math.min(1f, t / 0.75f));                 // how far the crack is open
        float fade = t < 0.6f ? 1f : 1f - (t - 0.6f) / 0.4f;         // the rest fades out at the end
        int fillA = (int) (0xF0 * fade), glowA = (int) (0xFF * fade);
        int fill = fillA << 24 | 0x1A0A2E, edge = glowA << 24 | 0xE8C8FF, glow = (int) (0x90 * fade) << 24 | 0xB060FF;
        float cx = w / 2f;
        float maxHalf = w * 0.62f;
        for (int y = 0; y < h; y += 2) {
            // a zigzag line down the screen, wider in the middle of the screen
            float zig = (float) (Math.sin(y * 0.09) * 0.6 + Math.sin(y * 0.031 + 1.7) + Math.sin(y * 0.23) * 0.25);
            float mid = 1f - Math.abs(y - h / 2f) / (h / 2f) * 0.35f;
            float half = open * maxHalf * mid * (0.75f + 0.25f * (float) Math.sin(y * 0.05 + 0.6)) + 1.5f;
            int c = Math.round(cx + zig * w * 0.035f);
            int left = Math.round(c - half), right = Math.round(c + half);
            if (left > 0) TrackerHud.rect(g, 0, y, left, y + 2, fill);
            if (right < w) TrackerHud.rect(g, right, y, w, y + 2, fill);
            // glowing edges of the crack
            TrackerHud.rect(g, left - 4, y, left, y + 2, glow);
            TrackerHud.rect(g, right, y, right + 4, y + 2, glow);
            TrackerHud.rect(g, left - 1, y, left + 1, y + 2, edge);
            TrackerHud.rect(g, right - 1, y, right + 1, y + 2, edge);
        }
    }

    private static float ease(float x) {
        return 1f - (float) Math.pow(1f - x, 3);
    }

    // ================================================================== rift trail

    private static void trail(Minecraft mc) {
        int every = Math.max(1, 4 - MiscConfig.funTrailDensity); // density 1..3
        if (tickCount % every != 0) return;
        spawnTrail(mc, mc.player);
        if (MiscConfig.funTrailOthers) {
            for (Player p : mc.level.players()) {
                if (p == mc.player || p.distanceToSqr(mc.player) > 48 * 48) continue;
                try {
                    if (RkeUsers.isUser(p.getName().getString())) spawnTrail(mc, p);
                } catch (RuntimeException ignored) {
                }
            }
        }
    }

    private static void spawnTrail(Minecraft mc, Player p) {
        Vec3 motion = p.getDeltaMovement();
        double speed = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        boolean firstPersonSelf = p == mc.player && mc.options.getCameraType().isFirstPerson();
        // standing still: only now and then a little sparkle
        if (speed < 0.03 && RANDOM.nextInt(6) != 0) return;
        double back = firstPersonSelf ? 0.9 : 0.35; // in first person further behind, so it is not in your face
        double dx = speed > 0.01 ? -motion.x / speed * back : 0, dz = speed > 0.01 ? -motion.z / speed * back : 0;
        double x = p.getX() + dx + (RANDOM.nextDouble() - 0.5) * 0.5;
        double y = p.getY() + 0.1 + RANDOM.nextDouble() * 0.6;
        double z = p.getZ() + dz + (RANDOM.nextDouble() - 0.5) * 0.5;
        mc.level.addParticle(ParticleTypes.REVERSE_PORTAL, x, y, z, 0, 0.02, 0);
        if (RANDOM.nextInt(3) == 0) mc.level.addParticle(ParticleTypes.WITCH, x, y + 0.2, z, 0, 0, 0);
        if (RANDOM.nextInt(10) == 0) mc.level.addParticle(ParticleTypes.END_ROD, x, y + 0.3, z,
                (RANDOM.nextDouble() - 0.5) * 0.02, 0.015, (RANDOM.nextDouble() - 0.5) * 0.02);
    }

    // ================================================================== panic mode

    private static boolean panic = false;
    private static Boolean wasAhead = null;
    private static long celebrateUntil = 0;
    private static int beat = 0;

    static boolean panic() {
        return panic && MiscConfig.funPanic;
    }

    static boolean celebrating() {
        return System.currentTimeMillis() < celebrateUntil;
    }

    private static void panicTick(Minecraft mc) {
        if (!MiscConfig.funPanic || !RaceConfig.enabled) {
            panic = false;
            wasAhead = null;
            return;
        }
        CollectionRace.View view = CollectionRace.view();
        if (view == null || view.error() != null || view.rivalAmount() < 0 || view.mine() < 0) {
            panic = false;
            return;
        }
        long mine = view.mine();
        if (!view.boardId().isEmpty()) {
            TrackedCollection tracked = CollectionTracker.bySlug(view.boardId());
            if (tracked != null && tracked.total() >= 0) mine = tracked.total();
        }
        long rival = view.rivalAmount();
        boolean ahead = mine > rival;
        long gap = Math.abs(mine - rival);
        long limit = Math.max(1, Math.round(Math.max(mine, rival) * MiscConfig.funPanicPercent / 1000.0));
        panic = ahead && gap <= limit;

        // overtaken: fireworks
        if (wasAhead != null && !wasAhead && ahead) celebrate(mc);
        wasAhead = ahead;

        // dramatic music: dun ... dun ... DUUUN, every 3 seconds
        if (panic && MiscConfig.funPanicSound) {
            int step = beat++ % 60;
            if (step == 0) note(mc, 0.6f, 0.9f);
            else if (step == 8) note(mc, 0.6f, 0.9f);
            else if (step == 16) note(mc, 0.5f, 1.0f);
            else if (step == 18) note(mc, 0.5f, 0.7f);
        } else {
            beat = 0;
        }
    }

    private static void note(Minecraft mc, float pitch, float volume) {
        try {
            mc.getSoundManager().play(de.example.riftkingextras.compat.Sounds.forUI(SoundEvents.NOTE_BLOCK_BASS.value(), pitch, volume));
        } catch (RuntimeException ignored) {
        }
    }

    private static void celebrate(Minecraft mc) {
        celebrateUntil = System.currentTimeMillis() + 4000;
        try {
            mc.getSoundManager().play(de.example.riftkingextras.compat.Sounds.forUI(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.0f, 1.0f));
            mc.getSoundManager().play(de.example.riftkingextras.compat.Sounds.forUI(SoundEvents.FIREWORK_ROCKET_TWINKLE, 1.0f, 0.8f));
        } catch (RuntimeException ignored) {
        }
        // a few bursts above you
        Player p = mc.player;
        for (int burst = 0; burst < 4; burst++) {
            double bx = p.getX() + (RANDOM.nextDouble() - 0.5) * 6, by = p.getY() + 4 + RANDOM.nextDouble() * 3,
                    bz = p.getZ() + (RANDOM.nextDouble() - 0.5) * 6;
            for (int i = 0; i < 40; i++) {
                double a = RANDOM.nextDouble() * Math.PI * 2, b = Math.acos(2 * RANDOM.nextDouble() - 1), v = 0.25;
                mc.level.addParticle(ParticleTypes.FIREWORK, bx, by, bz,
                        Math.sin(b) * Math.cos(a) * v, Math.cos(b) * v, Math.sin(b) * Math.sin(a) * v);
            }
        }
    }

    /** Before the race HUD is drawn: shaking while in panic. */
    static void racePre(Matrix3x2fStack pose) {
        if (!panic()) return;
        float t = System.currentTimeMillis() / 1000f;
        pose.translate((float) Math.sin(t * 47) * 1.6f, (float) Math.cos(t * 39) * 1.2f);
    }

    /** After the race HUD is drawn (in its own coordinates): red pulse, or gold after an overtake. */
    static void racePost(GuiGraphicsExtractor g, int w, int h) {
        Font font = Minecraft.getInstance().font;
        if (panic()) {
            float pulse = 0.5f + 0.5f * (float) Math.sin(System.currentTimeMillis() / 120.0);
            int a = (int) (0x20 + 0x30 * pulse);
            TrackerHud.rrect(g, 0, 0, w, h, a << 24 | 0xFF1020);
            TrackerHud.border(g, 0, 0, w, h, (int) (0x90 + 0x6F * pulse) << 24 | 0xFF3040);
            String txt = "!! PANIC !!";
            g.text(font, Component.literal(txt), (w - font.width(txt)) / 2, h - 11, 0xFFFF5060, true);
        } else if (celebrating()) {
            float pulse = 0.5f + 0.5f * (float) Math.sin(System.currentTimeMillis() / 90.0);
            TrackerHud.border(g, 0, 0, w, h, (int) (0xA0 + 0x5F * pulse) << 24 | 0xFFD040);
            String txt = "OVERTAKEN!";
            g.text(font, Component.literal(txt), (w - font.width(txt)) / 2, h - 11, 0xFFFFD040, true);
        }
    }

    // ================================================================== head bob

    /** Extra head pitch for your own player while music plays. */
    public static float headBob(boolean self) {
        if (!self || !MiscConfig.funHeadBob) return 0f;
        try {
            MusicState.Snapshot s = MusicState.get();
            if (s == null || !s.active() || !s.playing()) return 0f;
        } catch (RuntimeException e) {
            return 0f;
        }
        double beatsPerSecond = MiscConfig.funBpm / 60.0;
        double phase = System.currentTimeMillis() / 1000.0 * beatsPerSecond * Math.PI * 2;
        // a quick nod down on the beat and a slower way back up
        double nod = Math.pow(Math.max(0, Math.sin(phase)), 2);
        return (float) (nod * 14.0);
    }
}
