package de.example.riftkingextras;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Death quotes, achievement fireworks, a daily greeting, hotbar rarity bars and a rainbow selector, armor / effects /
 * FPS / mobs / players HUDs, landing puffs, speed lines, a hit flash, and sparkles + a cursor trail in menus.
 */
public final class MoreFun {
    private MoreFun() {}

    private static final Random R = new Random();

    static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) ->
                ScreenEvents.afterExtract(screen).register((scr, g) -> { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
                    try {
                        menuFx(g, mx, my);
                    } catch (Throwable ignored) {
                    }
                }));
    }

    // ------------------------------------------------------------------ tick

    private static final String[] DEATH = {"Skill issue?", "Respawn and revenge!", "That mob is telling its friends now.", "Oops.",
            "F in the chat.", "Not like this...", "Plot armor: expired.", "It was lag. Definitely lag.", "Back to the lobby we go!",
            "You'll get them next time!", "Gravity: 1, You: 0", "Have you tried not dying?"};
    private static boolean wasDead = false, wasOnGround = true, greeted = false;
    private static double fallStart = 0;
    private static int lastHurt = 0;
    private static long hitFlashAt = 0;

    static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null) return;
        boolean dead = p.isDeadOrDying();
        if (dead && !wasDead && FunConfig.c.deathQuotes) Titles.show("death", DEATH[R.nextInt(DEATH.length)], 0xFFFF5A6E, 3000, false);
        wasDead = dead;

        if (!greeted && FunConfig.c.greeting) {
            greeted = true;
            String today = LocalDate.now().toString();
            if (!today.equals(FunConfig.c.lastGreeting)) {
                FunConfig.c.lastGreeting = today;
                FunConfig.save();
                int h = LocalTime.now().getHour();
                String hi = h < 5 ? "Up late, huh?" : h < 12 ? "Good morning!" : h < 18 ? "Good afternoon!" : "Good evening!";
                Titles.show("greeting", hi, Theme.accent(), 3500, true);
                Companion.react(hi + " Ready for today?");
            }
        }

        // landing puff after a fall of 4+ blocks
        if (FunConfig.c.landing) {
            if (wasOnGround && !p.onGround()) fallStart = p.getY();
            if (!p.onGround()) fallStart = Math.max(fallStart, p.getY());
            if (!wasOnGround && p.onGround() && fallStart - p.getY() >= 4 && !p.isInWater()) {
                try {
                    for (int i = 0; i < 16; i++) {
                        double a = i * Math.PI / 8;
                        mc.level.addParticle(ParticleTypes.POOF, p.getX() + Math.cos(a) * 0.4, p.getY() + 0.1, p.getZ() + Math.sin(a) * 0.4, Math.cos(a) * 0.15, 0.02, Math.sin(a) * 0.15);
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        wasOnGround = p.onGround();

        int hurt = p.hurtTime;
        if (hurt > lastHurt && hurt >= 8) hitFlashAt = System.currentTimeMillis();
        lastHurt = hurt;
    }

    static void onAchievement() {
        if (FunConfig.c.achievementFireworks) FunExtras.fireworks();
    }

    // ------------------------------------------------------------------ HUD

    static void render(GuiGraphicsExtractor g, Minecraft mc, int[] used) {
        LocalPlayer p = mc.player;
        if (p == null) return;
        Font font = mc.font;
        int w = g.guiWidth(), h = g.guiHeight();
        if (FunConfig.c.hitFlash) {
            long age = System.currentTimeMillis() - hitFlashAt;
            if (age < 300) {
                int a = (int) (0x70 * (1 - age / 300.0));
                for (int i = 0; i < 12; i++) {
                    int c = ((a * (12 - i) / 12) << 24) | 0xFF2020;
                    g.fill(0, i, w, i + 1, c);
                    g.fill(0, h - i - 1, w, h - i, c);
                    g.fill(i, 0, i + 1, h, c);
                    g.fill(w - i - 1, 0, w - i, h, c);
                }
            }
        }
        if (FunConfig.c.speedLines && p.isSprinting()) speedLines(g, w, h);
        if (FunConfig.c.rarityBars || FunConfig.c.rainbowSelector) hotbar(g, p);
        if (FunConfig.c.fpsHud) used[FunConfig.c.fpsCorner] += fps(g, mc, used[FunConfig.c.fpsCorner]) + 4;
        if (FunConfig.c.armorHud) used[FunConfig.c.armorCorner] += armor(g, p, used[FunConfig.c.armorCorner]) + 4;
        if (FunConfig.c.effectsHud) used[FunConfig.c.effectsCorner] += effects(g, font, p, used[FunConfig.c.effectsCorner]) + 4;
        if (FunConfig.c.mobsHud || FunConfig.c.playersHud) used[FunConfig.c.radarCorner] += radar(g, mc, p, used[FunConfig.c.radarCorner]) + 4;
    }

    private static void speedLines(GuiGraphicsExtractor g, int w, int h) {
        long t = System.currentTimeMillis();
        for (int i = 0; i < 14; i++) {
            long seed = (t / 90 + i * 7919L) * 2654435761L;
            int side = (int) (Math.abs(seed) % 4);
            int pos = (int) (Math.abs(seed >> 8) % Math.max(1, side < 2 ? h : w));
            int len = 20 + (int) (Math.abs(seed >> 16) % 40);
            int c = 0x30FFFFFF;
            switch (side) {
                case 0 -> g.fill(0, pos, len, pos + 1, c);
                case 1 -> g.fill(w - len, pos, w, pos + 1, c);
                case 2 -> g.fill(pos, 0, pos + 1, len / 2, c);
                default -> g.fill(pos, h - len / 2, pos + 1, h, c);
            }
        }
    }

    private static void hotbar(GuiGraphicsExtractor g, LocalPlayer p) {
        int x0 = g.guiWidth() / 2 - 91, y = g.guiHeight() - 22;
        if (FunConfig.c.rarityBars)
            for (int i = 0; i < 9; i++) {
                int c = ItemRarity.colorOf(p.getInventory().getItem(i));
                if (c != 0) g.fill(x0 + i * 20 + 3, y + 19, x0 + i * 20 + 19, y + 21, 0xFF000000 | (c & 0xFFFFFF));
            }
        if (FunConfig.c.rainbowSelector) {
            int sel = p.getInventory().getSelectedSlot();
            int sx = x0 + sel * 20 - 1, sy = y - 1;
            long t = System.currentTimeMillis();
            for (int i = 0; i < 24; i++) {
                int c = java.awt.Color.HSBtoRGB(((t / 1200f) + i / 24f) % 1f, 0.8f, 1f);
                g.fill(sx + i, sy, sx + i + 1, sy + 1, c);
                g.fill(sx + i, sy + 23, sx + i + 1, sy + 24, c);
                g.fill(sx, sy + i, sx + 1, sy + i + 1, c);
                g.fill(sx + 23, sy + i, sx + 24, sy + i + 1, c);
            }
        }
    }

    private static int panel(GuiGraphicsExtractor g, int[] pos, int w, int h) {
        TrackerHud.rrect(g, pos[0], pos[1], pos[0] + w, pos[1] + h, 0xB0101418);
        TrackerHud.border(g, pos[0], pos[1], pos[0] + w, pos[1] + h, (Theme.accent() & 0xFFFFFF) | 0x90000000);
        return h;
    }

    private static int fps(GuiGraphicsExtractor g, Minecraft mc, int slot) {
        int f = mc.getFps();
        String s = f + " FPS";
        int w = mc.font.width(s) + 10, h = 14;
        int[] pos = FunHud.corner(g, FunConfig.c.fpsCorner, w, h, slot);
        panel(g, pos, w, h);
        g.text(mc.font, s, pos[0] + 5, pos[1] + 3, f >= 60 ? 0xFF2BD67B : f >= 30 ? 0xFFFFD24A : 0xFFFF5A6E, false);
        return h;
    }

    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};

    private static int armor(GuiGraphicsExtractor g, LocalPlayer p, int slot) {
        int w = 5 * 18 + 6, h = 22;
        int[] pos = FunHud.corner(g, FunConfig.c.armorCorner, w, h, slot);
        panel(g, pos, w, h);
        for (int i = 0; i < ARMOR.length; i++) {
            ItemStack s = p.getItemBySlot(ARMOR[i]);
            if (!s.isEmpty()) g.item(s, pos[0] + 3 + i * 18, pos[1] + 3);
        }
        return h;
    }

    private static int effects(GuiGraphicsExtractor g, Font font, LocalPlayer p, int slot) {
        List<String> ls = new ArrayList<>();
        for (MobEffectInstance e : p.getActiveEffects()) {
            String name = e.getEffect().value().getDisplayName().getString();
            int amp = e.getAmplifier() + 1;
            String time = e.isInfiniteDuration() ? "∞" : String.format("%d:%02d", e.getDuration() / 1200, e.getDuration() / 20 % 60);
            ls.add(name + (amp > 1 ? " " + amp : "") + "  " + time);
            if (ls.size() >= 8) break;
        }
        if (ls.isEmpty()) return -4;
        int w = 0;
        for (String s : ls) w = Math.max(w, font.width(s));
        w += 10;
        int h = ls.size() * 10 + 6;
        int[] pos = FunHud.corner(g, FunConfig.c.effectsCorner, w, h, slot);
        panel(g, pos, w, h);
        for (int i = 0; i < ls.size(); i++) g.text(font, ls.get(i), pos[0] + 5, pos[1] + 4 + i * 10, 0xFFE0E0E0, false);
        return h;
    }

    private static long mobsAt = 0;
    private static int mobsNear = 0;

    private static int radar(GuiGraphicsExtractor g, Minecraft mc, LocalPlayer p, int slot) {
        List<String> ls = new ArrayList<>();
        if (FunConfig.c.mobsHud) {
            long now = System.currentTimeMillis();
            if (now - mobsAt > 500) {
                mobsAt = now;
                mobsNear = mc.level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(16), m -> m.isAlive()).size();
            }
            ls.add("Mobs nearby  " + mobsNear);
        }
        if (FunConfig.c.playersHud) {
            List<AbstractClientPlayer> near = new ArrayList<>();
            for (AbstractClientPlayer o : mc.level.players())
                if (o != p && o.getUUID().version() == 4 && o.getName().getString().matches("[A-Za-z0-9_]{3,16}") && o.distanceTo(p) < 64) near.add(o);
            near.sort((a, b) -> Float.compare(a.distanceTo(p), b.distanceTo(p)));
            ls.add("Players nearby  " + near.size());
            for (int i = 0; i < Math.min(5, near.size()); i++)
                ls.add(" " + near.get(i).getName().getString() + "  " + (int) near.get(i).distanceTo(p) + "m");
        }
        int w = 0;
        for (String s : ls) w = Math.max(w, mc.font.width(s));
        w += 10;
        int h = ls.size() * 10 + 6;
        int[] pos = FunHud.corner(g, FunConfig.c.radarCorner, w, h, slot);
        panel(g, pos, w, h);
        for (int i = 0; i < ls.size(); i++) g.text(mc.font, ls.get(i), pos[0] + 5, pos[1] + 4 + i * 10, i == 0 || ls.get(i).startsWith("Players") ? 0xFFFFFFFF : 0xFFB0B0B0, false);
        return h;
    }

    // ------------------------------------------------------------------ menus: click sparkles + cursor trail

    private static final List<float[]> SPARKS = new ArrayList<>(); // x, y, vx, vy, age, color
    private static final List<float[]> TRAIL = new ArrayList<>();   // x, y, age
    private static boolean wasDown = false;
    private static long lastFx = 0;

    private static void menuFx(GuiGraphicsExtractor g, int mx, int my) {
        if (!FunConfig.c.clickSparkles && !FunConfig.c.cursorTrail) return;
        long now = System.currentTimeMillis();
        float dt = lastFx == 0 ? 0.016f : Math.min(0.05f, (now - lastFx) / 1000f);
        lastFx = now;
        Minecraft mc = Minecraft.getInstance();
        boolean down = de.example.riftkingextras.compat.Input.mouseDown(0);
        if (FunConfig.c.clickSparkles && down && !wasDown)
            for (int i = 0; i < 10; i++) {
                double a = R.nextDouble() * Math.PI * 2, sp = 30 + R.nextDouble() * 50;
                SPARKS.add(new float[]{mx, my, (float) (Math.cos(a) * sp), (float) (Math.sin(a) * sp), 0, Theme.accent() & 0xFFFFFF});
            }
        wasDown = down;
        if (FunConfig.c.cursorTrail) {
            if (TRAIL.isEmpty() || Math.abs(TRAIL.get(TRAIL.size() - 1)[0] - mx) + Math.abs(TRAIL.get(TRAIL.size() - 1)[1] - my) > 2)
                TRAIL.add(new float[]{mx, my, 0});
        }
        Iterator<float[]> it = SPARKS.iterator();
        while (it.hasNext()) {
            float[] s = it.next();
            s[4] += dt;
            if (s[4] > 0.5f) { it.remove(); continue; }
            s[0] += s[2] * dt; s[1] += s[3] * dt; s[3] += 80 * dt;
            int a = (int) (255 * (1 - s[4] / 0.5f));
            g.fill((int) s[0], (int) s[1], (int) s[0] + 2, (int) s[1] + 2, (a << 24) | (int) s[5]);
        }
        Iterator<float[]> t2 = TRAIL.iterator();
        while (t2.hasNext()) {
            float[] t = t2.next();
            t[2] += dt;
            if (t[2] > 0.35f) { t2.remove(); continue; }
            int a = (int) (180 * (1 - t[2] / 0.35f));
            int c = java.awt.Color.HSBtoRGB((now / 1500f + t[2]) % 1f, 0.6f, 1f) & 0xFFFFFF;
            g.fill((int) t[0], (int) t[1], (int) t[0] + 2, (int) t[1] + 2, (a << 24) | c);
        }
        if (TRAIL.size() > 60) TRAIL.subList(0, TRAIL.size() - 60).clear();
    }
}
