package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Screen effects (matrix rain, fireflies, disco, fireworks show), theme presets, hit sounds and text fun commands. */
public final class FunExtras {
    private FunExtras() {}

    private static final Random R = new Random();

    private static void out(String s) {
        ChatOut.send(Component.literal("§a[Melon] §7" + s));
    }

    // ------------------------------------------------------------------ accent presets

    static final String[] PRESETS = {"Theme", "Melon", "Ocean", "Sunset", "Rose", "Gold", "Mint", "Lavender", "Ice", "Blood", "Coral", "Teal", "Silver"};
    private static final int[] PRESET_COLORS = {0, 0xFF2BD67B, 0xFF3AA0FF, 0xFFFF7A40, 0xFFFF5FA0, 0xFFFFC830, 0xFF60F0C0, 0xFFB090FF, 0xFFA0E8FF, 0xFFE02030, 0xFFFF7F6A, 0xFF20B0A8, 0xFFC8D0D8};

    /** 0 = no override. */
    static int presetAccent() {
        int p = FunConfig.c.accentPreset;
        return p > 0 && p < PRESET_COLORS.length ? PRESET_COLORS[p] : 0;
    }

    // ------------------------------------------------------------------ hit sounds

    static final String[] HIT_SOUNDS = {"Tick", "Bell", "Pling", "XP", "Bass", "Chime", "Squish", "Anvil", "Glass", "Pop"};

    static void hitSound() {
        var s = switch (FunConfig.c.hitSound) {
            case 1 -> SoundEvents.NOTE_BLOCK_BELL.value();
            case 2 -> SoundEvents.NOTE_BLOCK_PLING.value();
            case 3 -> SoundEvents.EXPERIENCE_ORB_PICKUP;
            case 4 -> SoundEvents.NOTE_BLOCK_BASS.value();
            case 5 -> SoundEvents.NOTE_BLOCK_CHIME.value();
            case 6 -> SoundEvents.SLIME_SQUISH_SMALL;
            case 7 -> SoundEvents.ANVIL_LAND;
            case 8 -> de.example.riftkingextras.compat.Sounds.event("block.glass.break");
            case 9 -> SoundEvents.ITEM_PICKUP;
            default -> SoundEvents.NOTE_BLOCK_HAT.value();
        };
        FunEffects.sound(s, FunConfig.c.hitSound == 0 ? 1.8f : 1.5f, 0.35f);
    }

    // ------------------------------------------------------------------ screen effects

    private static long last = 0;
    private static final int[] MATRIX_Y = new int[200];
    private static final float[] MATRIX_SPEED = new float[200];
    private static final List<float[]> FLIES = new ArrayList<>();
    private static long discoUntil = 0, nextDiscoNote = 0, fireworksUntil = 0, nextRocket = 0;
    private static final List<float[]> ROCKETS = new ArrayList<>(); // x, y, vx, vy, color, life, isSpark
    private static final String GLYPHS = "ｱｲｳｴｵｶｷｸｹｺｻｼｽｾｿﾀﾁﾂﾃﾄ0123456789MELON";

    static void render(GuiGraphicsExtractor g) {
        long now = System.currentTimeMillis();
        float dt = last == 0 ? 0.016f : Math.min(0.05f, (now - last) / 1000f);
        last = now;
        Font font = Minecraft.getInstance().font;
        int w = g.guiWidth(), h = g.guiHeight();
        if (FunConfig.c.matrix) matrix(g, font, w, h, dt);
        boolean night = FunConfig.c.fireflies == 2 || FunConfig.c.fireflies == 1 && (LocalTime.now().getHour() >= 20 || LocalTime.now().getHour() < 6);
        if (night) fireflies(g, w, h, dt, now);
        else FLIES.clear();
        if (now < discoUntil) disco(g, w, h, now);
        if (now < fireworksUntil || !ROCKETS.isEmpty()) fireworks(g, w, h, dt, now);
    }

    private static void matrix(GuiGraphicsExtractor g, Font font, int w, int h, float dt) {
        int cols = Math.min(200, w / 10);
        for (int c = 0; c < cols; c++) {
            if (MATRIX_SPEED[c] == 0) { MATRIX_SPEED[c] = 40 + R.nextFloat() * 90; MATRIX_Y[c] = -R.nextInt(h); }
            MATRIX_Y[c] += (int) Math.max(1, MATRIX_SPEED[c] * dt);
            if (MATRIX_Y[c] - 12 * 10 > h) { MATRIX_Y[c] = -R.nextInt(80); MATRIX_SPEED[c] = 40 + R.nextFloat() * 90; }
            for (int i = 0; i < 12; i++) {
                int y = MATRIX_Y[c] - i * 10;
                if (y < -10 || y > h) continue;
                int a = (int) (0x90 * (1 - i / 12.0));
                char ch = GLYPHS.charAt(Math.floorMod(c * 31 + y / 10 * 7, GLYPHS.length()));
                g.text(font, String.valueOf(ch), c * 10, y, (a << 24) | (i == 0 ? 0xD0FFD0 : 0x30E060), false);
            }
        }
    }

    private static void fireflies(GuiGraphicsExtractor g, int w, int h, float dt, long now) {
        while (FLIES.size() < 22) FLIES.add(new float[]{R.nextFloat() * w, R.nextFloat() * h, R.nextFloat() * 6, R.nextFloat() * 6});
        for (float[] f : FLIES) {
            f[2] += dt * 0.6f;
            f[0] += (float) Math.cos(f[2]) * 12 * dt;
            f[1] += (float) Math.sin(f[2] * 1.3) * 9 * dt;
            if (f[0] < 0) f[0] += w; if (f[0] > w) f[0] -= w;
            if (f[1] < 0) f[1] += h; if (f[1] > h) f[1] -= h;
            float k = (float) Math.max(0, Math.sin(now / 700.0 + f[3]));
            int a = (int) (k * 200);
            int x = (int) f[0], y = (int) f[1];
            g.fill(x - 1, y - 1, x + 2, y + 2, ((a / 4) << 24) | 0xE8FF60);
            g.fill(x, y, x + 1, y + 1, (a << 24) | 0xF8FFA0);
        }
    }

    static void disco() {
        discoUntil = System.currentTimeMillis() + 20_000;
        Companion.emote("dance");
        out("Disco time! 20 seconds of party.");
    }

    private static void disco(GuiGraphicsExtractor g, int w, int h, long now) {
        int c = java.awt.Color.HSBtoRGB((now % 1500) / 1500f, 0.9f, 1f) & 0xFFFFFF;
        g.fill(0, 0, w, h, 0x30000000 | c);
        for (int i = 0; i < 6; i++) {
            double a = now / 600.0 + i * Math.PI / 3;
            int x = (int) (w / 2 + Math.cos(a) * w * 0.4), y = (int) (h / 2 + Math.sin(a * 1.3) * h * 0.35);
            int cc = java.awt.Color.HSBtoRGB(((now / 300) % 6 + i) / 6f, 0.8f, 1f) & 0xFFFFFF;
            g.fill(x - 6, y - 6, x + 6, y + 6, 0x50000000 | cc);
        }
        if (now > nextDiscoNote) {
            nextDiscoNote = now + 250;
            float[] scale = {0.5f, 0.6f, 0.75f, 0.84f, 1.0f, 1.12f, 1.33f, 1.5f};
            FunEffects.sound(R.nextInt(3) == 0 ? SoundEvents.NOTE_BLOCK_BASEDRUM.value() : SoundEvents.NOTE_BLOCK_BIT.value(), scale[R.nextInt(scale.length)], 0.35f);
        }
    }

    static void fireworks() {
        fireworksUntil = System.currentTimeMillis() + 10_000;
    }

    private static void fireworks(GuiGraphicsExtractor g, int w, int h, float dt, long now) {
        if (now < fireworksUntil && now > nextRocket) {
            nextRocket = now + 350 + R.nextInt(500);
            int col = java.awt.Color.HSBtoRGB(R.nextFloat(), 0.7f, 1f) & 0xFFFFFF;
            ROCKETS.add(new float[]{w * (0.15f + R.nextFloat() * 0.7f), h, (R.nextFloat() - 0.5f) * 40, -(h * 0.9f + R.nextFloat() * h * 0.4f), col, 0, 0});
            FunEffects.sound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.0f, 0.5f);
        }
        List<float[]> add = new ArrayList<>();
        Iterator<float[]> it = ROCKETS.iterator();
        while (it.hasNext()) {
            float[] r = it.next();
            r[5] += dt;
            r[0] += r[2] * dt;
            r[1] += r[3] * dt;
            r[3] += (r[6] == 0 ? h * 0.9f : 90) * dt;
            if (r[6] == 0 && r[3] > -20) {
                it.remove();
                FunEffects.sound(SoundEvents.FIREWORK_ROCKET_BLAST, 0.9f + R.nextFloat() * 0.3f, 0.5f);
                for (int i = 0; i < 40; i++) {
                    double a = i * Math.PI * 2 / 40, sp = 50 + R.nextFloat() * 40;
                    add.add(new float[]{r[0], r[1], (float) (Math.cos(a) * sp), (float) (Math.sin(a) * sp), r[4], 0, 1});
                }
                continue;
            }
            if (r[6] == 1 && r[5] > 1.4f) { it.remove(); continue; }
            int a = r[6] == 1 ? (int) (255 * (1 - r[5] / 1.4f)) : 255;
            int x = (int) r[0], y = (int) r[1];
            g.fill(x, y, x + (r[6] == 0 ? 2 : 1), y + (r[6] == 0 ? 3 : 1) + (r[6] == 1 ? 1 : 0), (a << 24) | (int) r[4]);
        }
        ROCKETS.addAll(add);
    }

    // ------------------------------------------------------------------ text fun

    private static final String[] COMPLIMENTS = {"Your farming rates are an inspiration to us all.", "You have the reflexes of a Livid clone.",
            "Your inventory is beautifully organized. Probably.", "Even Jerry would vote for you as mayor.", "You make grinding look easy.",
            "Your melons are the juiciest on the server.", "You're rarer than a Crazy Rare Drop.", "Your build skills are chef's kiss.",
            "The Rift is a little brighter with you in it.", "You'd survive a Kuudra run with a wooden sword."};
    private static final String[] QUOTES = {"\"The best time to plant a melon was 20 days ago. The second best time is now.\"",
            "\"One more run.\" – every dungeon player, ever", "\"Success is not final, failure is not fatal – it's the RNG.\"",
            "\"Grind smart, not just hard.\"", "\"Every Hyperion started with a single coin.\"", "\"Touch grass, then farm it.\"",
            "\"Small progress is still progress.\"", "\"Don't watch the clock; do what it does. Keep going.\"",
            "\"Your only limit is your Magic Find.\""};

    static void compliment() { out("§d" + COMPLIMENTS[R.nextInt(COMPLIMENTS.length)]); }

    static void quote() { out("§f" + QUOTES[R.nextInt(QUOTES.length)]); }

    static void hug() {
        Companion.react("*hugs you tight* ❤");
        out("§d(っ◕‿◕)っ §7Your companion hugs you!");
        FunEffects.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 0.8f);
    }

    static void ascii() {
        String[] art = {"§2      ▄▄████▄▄", "§2   ▄█§a▀▀§2██§a▀▀§2██▄", "§2  ██§a▀§2███§a▀§2████", "§f  ▀▄▄▄▄▄▄▄▄▄▄▀",
                "§c  ▀█▀▀§0●§c▀▀▀§0●§c▀█▀", "§c    ▀▀▄▄▄▄▄▀▀", "§a     MelonClient"};
        for (String l : art) ChatOut.send(Component.literal(l));
    }

    private static final String NORMAL = "abcdefghijklmnopqrstuvwxyz";
    private static final String FLIPPED = "ɐqɔpǝɟƃɥᴉɾʞlɯuodbɹsʇnʌʍxʎz";
    private static final String SMALL = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀsᴛᴜᴠᴡxʏᴢ";

    private static void copy(String label, String s) {
        Minecraft.getInstance().keyboardHandler.setClipboard(s);
        out(label + ": §f" + s + " §8(copied)");
    }

    static void flip(String text) {
        StringBuilder sb = new StringBuilder();
        String t = text.toLowerCase(java.util.Locale.ROOT);
        for (int i = t.length() - 1; i >= 0; i--) {
            char c = t.charAt(i);
            int k = NORMAL.indexOf(c);
            sb.append(k >= 0 ? FLIPPED.charAt(k) : c == '!' ? '¡' : c == '?' ? '¿' : c == '.' ? '˙' : c);
        }
        copy("Flipped", sb.toString());
    }

    static void small(String text) {
        StringBuilder sb = new StringBuilder();
        for (char c : text.toLowerCase(java.util.Locale.ROOT).toCharArray()) {
            int k = NORMAL.indexOf(c);
            sb.append(k >= 0 ? SMALL.charAt(k) : c);
        }
        copy("Small caps", sb.toString());
    }

    static void reverse(String text) {
        copy("Reversed", new StringBuilder(text).reverse().toString());
    }
}
