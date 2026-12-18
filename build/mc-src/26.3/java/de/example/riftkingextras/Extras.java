package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Small extras: custom crosshair styles, a red vignette when your health is low, confetti when a skill (or anything)
 * levels up, reminders (/mc remind 10m text) and a calculator (/mc calc 3.5m*4).
 */
public final class Extras {
    private Extras() {}

    // ------------------------------------------------------------------ crosshair

    static final String[] CROSSHAIRS = {"Vanilla", "Cross", "Dot", "Circle", "Plus with gap", "Melon", "Heart", "X", "Chevron"};

    /** True when our crosshair replaces the vanilla one. */
    static boolean customCrosshair() {
        Minecraft mc = Minecraft.getInstance();
        return MiscConfig.crosshairStyle > 0 && mc.player != null && mc.options.getCameraType().isFirstPerson();
    }

    static void renderCrosshair(GuiGraphicsExtractor g) {
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        int c = MiscConfig.crosshairAccent ? Theme.accent() : 0xFFFFFFFF;
        int o = 0xA0000000;
        switch (MiscConfig.crosshairStyle) {
            case 1 -> {
                g.fill(cx - 5, cy - 1, cx + 6, cy + 2, o);
                g.fill(cx - 1, cy - 5, cx + 2, cy + 6, o);
                g.fill(cx - 4, cy, cx + 5, cy + 1, c);
                g.fill(cx, cy - 4, cx + 1, cy + 5, c);
            }
            case 2 -> {
                g.fill(cx - 2, cy - 2, cx + 3, cy + 3, o);
                g.fill(cx - 1, cy - 1, cx + 2, cy + 2, c);
            }
            case 3 -> {
                for (int i = 0; i < 24; i++) {
                    double a = i * Math.PI / 12;
                    int x = cx + (int) Math.round(Math.cos(a) * 4), y = cy + (int) Math.round(Math.sin(a) * 4);
                    g.fill(x, y, x + 1, y + 1, c);
                }
                g.fill(cx, cy, cx + 1, cy + 1, c);
            }
            case 4 -> {
                g.fill(cx - 6, cy, cx - 2, cy + 1, c);
                g.fill(cx + 3, cy, cx + 7, cy + 1, c);
                g.fill(cx, cy - 6, cx + 1, cy - 2, c);
                g.fill(cx, cy + 3, cx + 1, cy + 7, c);
            }
            case 5 -> {
                // a tiny melon slice
                g.fill(cx - 3, cy + 1, cx + 4, cy + 2, 0xFF2BD67B);
                g.fill(cx - 2, cy + 2, cx + 3, cy + 3, 0xFF2BD67B);
                g.fill(cx - 3, cy - 1, cx + 4, cy + 1, 0xFFFF5A6E);
                g.fill(cx - 2, cy - 2, cx + 3, cy - 1, 0xFFFF5A6E);
                g.fill(cx - 1, cy - 1, cx, cy, 0xFF202020);
                g.fill(cx + 1, cy, cx + 2, cy + 1, 0xFF202020);
            }
            case 6 -> {
                int h2 = MiscConfig.crosshairAccent ? c : 0xFFFF4060;
                g.fill(cx - 3, cy - 2, cx - 1, cy - 1, h2);
                g.fill(cx + 1, cy - 2, cx + 3, cy - 1, h2);
                g.fill(cx - 4, cy - 1, cx + 4, cy + 1, h2);
                g.fill(cx - 3, cy + 1, cx + 3, cy + 2, h2);
                g.fill(cx - 2, cy + 2, cx + 2, cy + 3, h2);
                g.fill(cx - 1, cy + 3, cx + 1, cy + 4, h2);
            }
            case 7 -> {
                for (int i = -4; i <= 4; i++) {
                    g.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, c);
                    g.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, c);
                }
            }
            case 8 -> {
                for (int i = 0; i < 5; i++) {
                    g.fill(cx - i, cy + i - 1, cx - i + 1, cy + i, c);
                    g.fill(cx + i, cy + i - 1, cx + i + 1, cy + i, c);
                }
            }
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------ low health vignette

    static void renderLowHealth(GuiGraphicsExtractor g) {
        if (!MiscConfig.lowHealthVignette) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        float frac;
        if (StatsTracker.health > 0 && StatsTracker.maxHealth > 0) frac = StatsTracker.health / (float) StatsTracker.maxHealth;
        else frac = mc.player.getHealth() / Math.max(1f, mc.player.getMaxHealth());
        if (frac >= 0.35f) return;
        float k = (0.35f - frac) / 0.35f;
        float pulse = 0.75f + 0.25f * (float) Math.sin(System.currentTimeMillis() / 180.0);
        int w = g.guiWidth(), h = g.guiHeight();
        int depth = (int) (30 + 50 * k);
        for (int i = 0; i < depth; i += 2) {
            int a = (int) ((1 - i / (float) depth) * k * pulse * 140);
            int col = (a << 24) | 0xD01010;
            g.fill(0, i, w, i + 2, col);
            g.fill(0, h - i - 2, w, h - i, col);
            g.fill(i, 0, i + 2, h, col);
            g.fill(w - i - 2, 0, w - i, h, col);
        }
    }

    // ------------------------------------------------------------------ confetti

    private static final List<float[]> CONFETTI = new ArrayList<>(); // x, y, vx, vy, color, spin
    private static final Random RNG = new Random();
    private static final int[] COLORS = {0xFF2BD67B, 0xFFFF5A6E, 0xFFFFD24A, 0xFF55C8FF, 0xFFFFFFFF, 0xFFB060FF};
    private static long lastFrame = 0;

    static final String[] CONFETTI_STYLES = {"Confetti", "Melon rain", "Both"};
    private static final List<float[]> MELONS = new ArrayList<>(); // x, y, vy, phase, size

    static void melonRain() {
        Minecraft mc = Minecraft.getInstance();
        int w = mc.getWindow().getGuiScaledWidth();
        for (int i = 0; i < 45; i++)
            MELONS.add(new float[]{RNG.nextFloat() * w, -10 - RNG.nextFloat() * 160, 50 + RNG.nextFloat() * 70, RNG.nextFloat() * 6, 1 + RNG.nextInt(2)});
        try {
            mc.getSoundManager().play(de.example.riftkingextras.compat.Sounds.forUI(SoundEvents.SLIME_SQUISH_SMALL, 1.2f, 0.6f));
        } catch (Throwable ignored) {
        }
    }

    private static void renderMelons(GuiGraphicsExtractor g, float dt) {
        if (MELONS.isEmpty()) return;
        int h = g.guiHeight();
        Iterator<float[]> it = MELONS.iterator();
        while (it.hasNext()) {
            float[] m = it.next();
            m[1] += m[2] * dt;
            m[3] += dt * 2.5f;
            if (m[1] > h + 12) {
                it.remove();
                continue;
            }
            int s = (int) m[4];
            int x = Math.round(m[0] + (float) Math.sin(m[3]) * 8), y = Math.round(m[1]);
            // a tiny melon slice: pink flesh, white line, green rind, black seeds
            g.fill(x + s, y, x + 5 * s, y + s, 0xFFFF5F73);
            g.fill(x, y + s, x + 6 * s, y + 3 * s, 0xFFFF5F73);
            g.fill(x, y + 3 * s, x + 6 * s, y + 4 * s, 0xFFE8FFE8);
            g.fill(x, y + 4 * s, x + 6 * s, y + 5 * s, 0xFF2BA85B);
            g.fill(x + 2 * s, y + s, x + 3 * s, y + 2 * s, 0xFF1E1414);
            g.fill(x + 4 * s, y + 2 * s, x + 5 * s, y + 3 * s, 0xFF1E1414);
        }
    }

    static void confetti() {
        Minecraft mc = Minecraft.getInstance();
        Achievements.count(a -> a.confettiSeen++);
        if (MiscConfig.confettiStyle >= 1) melonRain();
        if (MiscConfig.confettiStyle == 1) return;
        int w = mc.getWindow().getGuiScaledWidth();
        for (int i = 0; i < 90; i++) {
            boolean left = i % 2 == 0;
            CONFETTI.add(new float[]{left ? 0 : w, mc.getWindow().getGuiScaledHeight() * 0.6f,
                    (left ? 1 : -1) * (80 + RNG.nextFloat() * 220), -(160 + RNG.nextFloat() * 220), COLORS[RNG.nextInt(COLORS.length)], RNG.nextFloat() * 6});
        }
        try {
            mc.getSoundManager().play(de.example.riftkingextras.compat.Sounds.forUI(SoundEvents.FIREWORK_ROCKET_TWINKLE, 1.0f, 0.6f));
        } catch (Throwable ignored) {
        }
    }

    static void renderConfetti(GuiGraphicsExtractor g) {
        long now = System.currentTimeMillis();
        float dt = lastFrame == 0 ? 0.016f : Math.min(0.05f, (now - lastFrame) / 1000f);
        lastFrame = now;
        renderMelons(g, dt);
        if (CONFETTI.isEmpty()) return;
        int h = g.guiHeight();
        Iterator<float[]> it = CONFETTI.iterator();
        while (it.hasNext()) {
            float[] c = it.next();
            c[0] += c[2] * dt;
            c[1] += c[3] * dt;
            c[3] += 260 * dt;
            c[2] *= 0.99f;
            c[5] += dt * 8;
            if (c[1] > h + 10) {
                it.remove();
                continue;
            }
            int wdt = Math.abs((int) Math.round(Math.sin(c[5]) * 3)) + 1;
            g.fill(Math.round(c[0]), Math.round(c[1]), Math.round(c[0]) + wdt, Math.round(c[1]) + 3, (int) c[4]);
        }
    }

    // ------------------------------------------------------------------ reminders

    private record Reminder(long at, String text) {}

    private static final List<Reminder> REMINDERS = new ArrayList<>();

    /** "10m", "1h30m", "45s", "2h" -> milliseconds, or -1. */
    static long duration(String s) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)([hms])").matcher(s.toLowerCase(Locale.ROOT));
        long ms = 0;
        int end = 0;
        while (m.find()) {
            long v = Long.parseLong(m.group(1));
            ms += switch (m.group(2)) {
                case "h" -> v * 3_600_000;
                case "m" -> v * 60_000;
                default -> v * 1000;
            };
            end = m.end();
        }
        return end == s.length() && ms > 0 ? ms : -1;
    }

    static String remind(String time, String text) {
        long ms = duration(time);
        if (ms < 0) return "Use a time like 10m, 1h30m or 45s.";
        REMINDERS.add(new Reminder(System.currentTimeMillis() + ms, text.isBlank() ? "Reminder!" : text));
        return "I will remind you in " + time + ".";
    }

    private static int fortuneTicks = 0;

    static void tick() {
        if (++fortuneTicks % 200 == 0) dailyFortune();
        long now = System.currentTimeMillis();
        for (Iterator<Reminder> it = REMINDERS.iterator(); it.hasNext(); ) {
            Reminder r = it.next();
            if (r.at() <= now) {
                it.remove();
                Titles.show("remind" + r.at(), r.text(), 0xFFFFD24A, 5000, true);
                ChatOut.send(Component.literal("§a[Melon] §e⏰ " + r.text()));
            }
        }
    }

    static void onChat(String raw) {
        if (raw == null) return;
        String t = raw.replaceAll("§.", "").trim();
        if (MiscConfig.abilityReady && t.endsWith(" is now available!") && t.length() < 60) Titles.show("ability", t.substring(0, t.length() - 18) + " ready!", 0xFF55FFFF, 1800, true);
        if (MiscConfig.levelConfetti && (t.startsWith("SKILL LEVEL UP") || t.startsWith("LVL UP! ➜") || t.contains("SKYBLOCK LEVEL UP") || t.startsWith("SLAYER LVL UP") || t.startsWith("GARDEN MILESTONE") || t.contains("GARDEN LEVEL UP") || t.startsWith("CROP MILESTONE") || t.matches("^Your .+ leveled up to level \\d+!$"))) confetti();
    }

    // ------------------------------------------------------------------ settings backup

    /** Zips every MelonClient settings and data file into config/MelonClient-backups/. */
    static String backup() {
        try {
            java.nio.file.Path cfg = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir();
            java.nio.file.Path dir = cfg.resolve("MelonClient-backups");
            java.nio.file.Files.createDirectories(dir);
            String name = "MelonClient-" + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm")) + ".zip";
            java.nio.file.Path zip = dir.resolve(name);
            int n = 0;
            try (var out = new java.util.zip.ZipOutputStream(java.nio.file.Files.newOutputStream(zip));
                 var files = java.nio.file.Files.list(cfg)) {
                for (java.nio.file.Path p : (Iterable<java.nio.file.Path>) files::iterator) {
                    String f = p.getFileName().toString();
                    if (!java.nio.file.Files.isRegularFile(p) || !f.startsWith("riftkingextras")) continue;
                    out.putNextEntry(new java.util.zip.ZipEntry(f));
                    java.nio.file.Files.copy(p, out);
                    out.closeEntry();
                    n++;
                }
            }
            de.example.riftkingextras.compat.Input.openPath(dir);
            return "Saved " + n + " files to config/MelonClient-backups/" + name + ". To restore, unzip them into your config folder.";
        } catch (Exception e) {
            return "Backup failed: " + e.getMessage();
        }
    }

    // ------------------------------------------------------------------ what your inventory is worth

    static void inventoryValue() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        var inv = mc.player.getInventory();
        double total = 0, best = 0;
        String bestName = "";
        for (int i = 0; i < inv.getContainerSize(); i++) {
            var st = inv.getItem(i);
            if (st.isEmpty()) continue;
            double v = ItemPrices.value(st);
            if (v <= 0) continue;
            total += v * st.getCount();
            if (v * st.getCount() > best) {
                best = v * st.getCount();
                bestName = st.getHoverName().getString();
            }
        }
        ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77Your inventory and armor are worth about \u00A76" + TrackerHud.fmt(Math.round(total))
                + "\u00A77 coins" + (best > 0 ? " (most valuable: \u00A7f" + bestName + "\u00A77, " + TrackerHud.fmt(Math.round(best)) + ")" : "") + "."));
    }

    // ------------------------------------------------------------------ the magic melon

    private static final String[] ANSWERS = {"Yes, definitely.", "The melon says yes.", "Without a doubt.", "Ask again after your next drop.",
            "Better not tell you now.", "My sources say no.", "Very doubtful.", "Outlook good.", "The Rift says maybe.", "Signs point to yes.",
            "Not before your Booster Cookie runs out.", "Only if RNGesus wills it.", "No. But the next one will.", "Absolutely, go for it!"};

    private static final String[] FORTUNES = {"Today smells like a CRAZY RARE drop.", "The melon sees motes in your future.",
            "Beware of rotten melons and empty quivers.", "A good day to finally finish that collection.", "Your next Enigma Soul is closer than you think.",
            "Luck +100 today. Probably.", "Today the Rift is kind to you.", "Someone will ask you for coins today. Say no.",
            "Your Booster Cookie loves you.", "Go touch some grass. Garden grass counts."};
    private static String fortuneDay = "";

    /** Once a day on SkyBlock: a little fortune from the melon (and the companion says hi). */
    static void dailyFortune() {
        if (!MiscConfig.dailyFortune || !SkyBlockState.onSkyBlock) return;
        String today = java.time.LocalDate.now().toString();
        if (today.equals(fortuneDay) || today.equals(MiscConfig.lastFortuneDay)) return;
        fortuneDay = today;
        MiscConfig.lastFortuneDay = today;
        MiscConfig.save();
        String f = FORTUNES[Math.floorMod(today.hashCode(), FORTUNES.length)];
        ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77Your melon fortune for today: \u00A7a" + f));
        Companion.cheer("Good to see you!");
    }

    static String eightBall(String question) {
        return "\u00A7a[Melon] \u00A77" + question + " \u00A78\u2192 \u00A7a" + ANSWERS[new Random().nextInt(ANSWERS.length)];
    }

    // ------------------------------------------------------------------ calculator

    /** Evaluates + - * / ^ and brackets; k, m, b suffixes (3.5m = 3,500,000). */
    static double calc(String expr) {
        return new Object() {
            int pos = -1, ch;
            final String s = expr.replace(" ", "").replace(",", "").toLowerCase(Locale.ROOT);

            void next() {
                ch = ++pos < s.length() ? s.charAt(pos) : -1;
            }

            boolean eat(int c) {
                if (ch == c) {
                    next();
                    return true;
                }
                return false;
            }

            double parse() {
                next();
                double x = expression();
                if (pos < s.length()) throw new IllegalArgumentException("Unexpected: " + (char) ch);
                return x;
            }

            double expression() {
                double x = term();
                while (true) {
                    if (eat('+')) x += term();
                    else if (eat('-')) x -= term();
                    else return x;
                }
            }

            double term() {
                double x = factor();
                while (true) {
                    if (eat('*') || eat('x')) x *= factor();
                    else if (eat('/')) x /= factor();
                    else return x;
                }
            }

            double factor() {
                if (eat('+')) return factor();
                if (eat('-')) return -factor();
                double x;
                int start = pos;
                if (eat('(')) {
                    x = expression();
                    eat(')');
                } else if ((ch >= '0' && ch <= '9') || ch == '.') {
                    while ((ch >= '0' && ch <= '9') || ch == '.') next();
                    x = Double.parseDouble(s.substring(start, pos));
                    if (eat('k')) x *= 1e3;
                    else if (eat('m')) x *= 1e6;
                    else if (eat('b')) x *= 1e9;
                    else if (eat('t')) x *= 1e12;
                    if (eat('%')) x /= 100;
                } else throw new IllegalArgumentException("Unexpected: " + (char) ch);
                if (eat('^')) x = Math.pow(x, factor());
                return x;
            }
        }.parse();
    }

    static String calcText(String expr) {
        try {
            double v = calc(expr);
            String plain = v == Math.floor(v) && Math.abs(v) < 1e15 ? String.format(Locale.ROOT, "%,d", (long) v) : String.format(Locale.ROOT, "%,.4f", v).replaceAll("0+$", "").replaceAll("\\.$", "");
            return "§a[Melon] §7" + expr + " = §f" + plain;
        } catch (RuntimeException e) {
            return "§a[Melon] §cCould not calculate that.";
        }
    }

    static void renderAll(GuiGraphicsExtractor g) {
        WorldCosmetics.renderSnow(g);
        renderLowHealth(g);
        renderConfetti(g);
    }
}
