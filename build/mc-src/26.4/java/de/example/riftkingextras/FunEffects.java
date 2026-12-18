package de.example.riftkingextras;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Seasonal screen effects (autumn leaves, Halloween bats, Valentine hearts, New Year sparkles), birthday mode, typing
 * sounds in chat, a "touch grass" reminder, a flash on rare drops and a kill streak announcer.
 */
public final class FunEffects {
    private FunEffects() {}

    private static final Random R = new Random();

    static void sound(Object e, float pitch, float vol) {
        try {
            Minecraft.getInstance().getSoundManager().play(de.example.riftkingextras.compat.Sounds.forUI(e, pitch, vol));
        } catch (Throwable ignored) {
        }
    }

    static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof ChatScreen)
                ScreenKeyboardEvents.afterKeyPress(screen).register((scr, key) -> {
                    if (!FunConfig.c.typingSounds) return;
                    int k = key.key();
                    SoundEvent ev = switch (FunConfig.c.typingStyle) {
                        case 1 -> SoundEvents.WOODEN_BUTTON_CLICK_ON;
                        case 2 -> SoundEvents.BUBBLE_COLUMN_BUBBLE_POP;
                        case 3 -> SoundEvents.NOTE_BLOCK_HARP.value();
                        default -> SoundEvents.NOTE_BLOCK_HAT.value();
                    };
                    if (k == 257 || k == 335) sound(FunConfig.c.typingStyle == 1 ? SoundEvents.NOTE_BLOCK_BELL.value() : ev, 0.7f, 0.35f);
                    else if (k == 259) sound(ev, 1.3f, 0.2f);
                    else sound(ev, FunConfig.c.typingStyle == 3 ? new float[]{0.7f, 0.8f, 0.9f, 1.0f, 1.2f, 1.35f, 1.5f}[R.nextInt(7)] : 1.6f + R.nextFloat() * 0.3f, 0.18f);
                });
        });
    }

    // ------------------------------------------------------------------ seasons

    /** 0 none, 1 autumn leaves, 2 Halloween bats, 3 Valentine hearts, 4 New Year sparkles. */
    static int season() {
        if (!FunConfig.c.seasonal) return 0;
        LocalDate d = LocalDate.now();
        int m = d.getMonthValue(), day = d.getDayOfMonth();
        if (m == 10 && day >= 28 || m == 11 && day == 1) return 2;
        if (m == 10 || m == 11 && day <= 20) return 1;
        if (m == 2 && day >= 12 && day <= 15) return 3;
        if (m == 12 && day == 31 || m == 1 && day <= 2) return 4;
        return 0;
    }

    private static final List<float[]> PARTS = new ArrayList<>(); // x, y, vx, vy, phase, kind/color
    private static long last = 0;

    static void renderSeason(GuiGraphicsExtractor g) {
        int s = season();
        long now = System.currentTimeMillis();
        float dt = last == 0 ? 0.016f : Math.min(0.05f, (now - last) / 1000f);
        last = now;
        if (s == 0) {
            PARTS.clear();
            return;
        }
        int w = g.guiWidth(), h = g.guiHeight();
        int max = s == 4 ? 30 : 18;
        if (PARTS.size() < max && R.nextFloat() < dt * (s == 4 ? 12 : 4)) {
            if (s == 4) PARTS.add(new float[]{R.nextFloat() * w, R.nextFloat() * h * 0.6f, 0, 0, 0, R.nextInt(4)});
            else PARTS.add(new float[]{R.nextFloat() * w, -8, (R.nextFloat() - 0.5f) * 20, 15 + R.nextFloat() * 20, R.nextFloat() * 6, R.nextInt(3)});
        }
        Iterator<float[]> it = PARTS.iterator();
        while (it.hasNext()) {
            float[] p = it.next();
            p[4] += dt * 2;
            if (s == 4) {
                if (p[4] > 3) { it.remove(); continue; }
                float k = p[4] < 1.5f ? p[4] / 1.5f : (3 - p[4]) / 1.5f;
                int a = (int) (k * 200) << 24;
                int[] cols = {0xFFD84A, 0xFF6FA8, 0x55C8FF, 0x7CF0B0};
                int c = a | cols[(int) p[5]];
                int x = (int) p[0], y = (int) p[1], r = 1 + (int) (k * 2);
                g.fill(x - r, y, x + r + 1, y + 1, c);
                g.fill(x, y - r, x + 1, y + r + 1, c);
                continue;
            }
            p[0] += (p[2] + (float) Math.sin(p[4]) * 18) * dt;
            p[1] += p[3] * dt;
            if (p[1] > h + 10) { it.remove(); continue; }
            int x = (int) p[0], y = (int) p[1];
            if (s == 1) {
                int[] cols = {0xC0D86A20, 0xC0C03A20, 0xC0E0A030};
                int c = cols[(int) p[5]];
                boolean flip = Math.sin(p[4] * 1.5) > 0;
                g.fill(x, y + 1, x + 4, y + 3, c);
                g.fill(flip ? x + 1 : x, y, flip ? x + 4 : x + 3, y + 1, c);
                g.fill(x + 1, y + 3, x + 2, y + 5, 0xC0603010);
            } else if (s == 2) {
                int flap = Math.sin(p[4] * 6) > 0 ? 1 : 0;
                int c = 0xD0201020;
                g.fill(x + 2, y + 1, x + 4, y + 4, c);
                g.fill(x, y + flap, x + 2, y + 2 + flap, c);
                g.fill(x + 4, y + flap, x + 6, y + 2 + flap, c);
                g.fill(x + 2, y + 2, x + 3, y + 3, 0xFFFF6020);
            } else {
                g.text(Minecraft.getInstance().font, "❤", x, y, 0xB0FF6FA8, false);
            }
        }
    }

    // ------------------------------------------------------------------ flash on rare drops

    private static long flashAt = 0;
    private static int flashColor = 0xFFFFFF;

    static void flash(int rgb) {
        if (!FunConfig.c.dropFlash) return;
        flashAt = System.currentTimeMillis();
        flashColor = rgb;
    }

    static void renderFlash(GuiGraphicsExtractor g) {
        long age = System.currentTimeMillis() - flashAt;
        if (age > 700) return;
        int a = (int) (0x90 * (1 - age / 700.0));
        g.fill(0, 0, g.guiWidth(), g.guiHeight(), (a << 24) | flashColor);
    }

    // ------------------------------------------------------------------ kill streaks

    private static final String[] STREAKS = {"", "", "DOUBLE KILL!", "TRIPLE KILL!", "MULTI KILL!", "RAMPAGE!", "UNSTOPPABLE!", "GODLIKE!", "LEGENDARY!"};
    private static long lastKill = 0;
    private static int streak = 0;

    static void onKill() {
        if (!FunConfig.c.killStreaks) return;
        long now = System.currentTimeMillis();
        streak = now - lastKill < 2500 ? streak + 1 : 1;
        lastKill = now;
        if (streak >= 2) {
            String t = STREAKS[Math.min(streak, STREAKS.length - 1)];
            if (streak >= STREAKS.length) t = "LEGENDARY x" + streak + "!";
            if (streak == 3 || streak == 5) Companion.react(streak == 3 ? "Triple! Wow!" : "RAMPAGE!! Go go go!");
            Titles.show("killstreak", t, streak >= 5 ? 0xFFFF5A6E : streak >= 3 ? 0xFFFFAA00 : 0xFFFFD84A, 1300, false);
            sound(SoundEvents.NOTE_BLOCK_PLING.value(), 0.8f + Math.min(streak, 8) * 0.12f, 0.5f);
        }
    }

    // ------------------------------------------------------------------ birthday + touch grass

    private static boolean birthdayChecked = false;
    private static long sessionStart = 0, lastGrass = 0;

    static void tick(Minecraft mc) {
        if (mc.player == null) {
            sessionStart = 0;
            return;
        }
        long now = System.currentTimeMillis();
        if (sessionStart == 0) {
            sessionStart = now;
            lastGrass = now;
        }
        if (!birthdayChecked && now - sessionStart > 4000) {
            birthdayChecked = true;
            if (isBirthday() && FunConfig.c.birthdayCelebrated != LocalDate.now().getYear()) {
                FunConfig.c.birthdayCelebrated = LocalDate.now().getYear();
                FunConfig.save();
                celebrateBirthday();
            }
        }
        int hrs = FunConfig.c.touchGrassHours;
        if (hrs > 0 && now - lastGrass > hrs * 3_600_000L) {
            lastGrass = now;
            Titles.show("grass", "Time to touch some grass!", 0xFF2BD67B, 5000, true);
            Companion.say("You've played " + hrs + "h straight. Stretch a bit? Drink water!");
        }
    }

    static boolean isBirthday() {
        String b = FunConfig.c.birthday;
        if (b == null || !b.matches("\\d{1,2}\\.\\d{1,2}\\.?")) return false;
        String[] p = b.replace(".", " ").trim().split(" ");
        LocalDate d = LocalDate.now();
        return Integer.parseInt(p[0]) == d.getDayOfMonth() && Integer.parseInt(p[1]) == d.getMonthValue();
    }

    static void celebrateBirthday() {
        Titles.show("birthday", "Happy Birthday!", 0xFFFF6FA8, 6000, false);
        sound(SoundEvents.PLAYER_LEVELUP, 1.0f, 0.8f);
        Extras.confetti();
        Extras.melonRain();
        Companion.cheer("Happy birthday!! Cake time!");
    }

    static String setBirthday(String s) {
        if (s.equalsIgnoreCase("off") || s.equalsIgnoreCase("clear")) {
            FunConfig.c.birthday = "";
            FunConfig.save();
            return "Birthday removed.";
        }
        if (!s.matches("\\d{1,2}\\.\\d{1,2}\\.?")) return "Use: /mc birthday DD.MM (for example 24.03)";
        String[] p = s.replace(".", " ").trim().split(" ");
        int d = Integer.parseInt(p[0]), m = Integer.parseInt(p[1]);
        if (m < 1 || m > 12 || d < 1 || d > 31) return "That date does not exist.";
        FunConfig.c.birthday = d + "." + m;
        FunConfig.save();
        return "Birthday saved: " + d + "." + m + ". There will be a party on that day!";
    }
}
