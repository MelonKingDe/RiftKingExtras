package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/** Calculator, number tools, bookmarks, reminders, pins, copy tools, fun commands, screen weather and the AFK screensaver. */
public final class Toolbox {
    private Toolbox() {}

    private static final Random R = new Random();

    static void out(String s) {
        ChatOut.send(Component.literal("§a[Melon] §7" + s));
    }

    // ------------------------------------------------------------------ numbers

    static double parseNum(String s) {
        s = s.trim().toLowerCase(Locale.ROOT).replace(",", "").replace("_", "");
        double mul = 1;
        if (s.endsWith("k")) mul = 1e3; else if (s.endsWith("m")) mul = 1e6; else if (s.endsWith("b")) mul = 1e9; else if (s.endsWith("t")) mul = 1e12;
        if (mul > 1) s = s.substring(0, s.length() - 1);
        return Double.parseDouble(s) * mul;
    }

    static String full(double v) {
        return String.format(Locale.US, "%,.0f", v);
    }

    static void num(String s) {
        try {
            double v = parseNum(s);
            out(s + " = §f" + full(v) + " §7(" + Arcade.Clicker.fmt(v) + ")");
        } catch (Exception e) { out("Use: /mc num 1.5m"); }
    }

    static void cph(String coins, int minutes) {
        try {
            double v = parseNum(coins);
            double ph = v / Math.max(1, minutes) * 60;
            out(Arcade.Clicker.fmt(v) + " in " + minutes + " min = §e" + Arcade.Clicker.fmt(ph) + " coins/hour §7(" + Arcade.Clicker.fmt(ph * 24) + " per day)");
        } catch (Exception e) { out("Use: /mc cph 2.5m 45"); }
    }

    static void timeUntil(String hhmm) {
        try {
            String[] p = hhmm.split(":");
            LocalTime t = LocalTime.of(Integer.parseInt(p[0]), Integer.parseInt(p[1]));
            long mins = Duration.between(LocalTime.now(), t).toMinutes();
            if (mins < 0) mins += 24 * 60;
            out("Until " + t + ": §f" + mins / 60 + "h " + mins % 60 + "min");
        } catch (Exception e) { out("Use: /mc timeuntil 18:30"); }
    }

    private static final Map<String, String> ZONES = Map.ofEntries(Map.entry("est", "America/New_York"), Map.entry("ny", "America/New_York"),
            Map.entry("pst", "America/Los_Angeles"), Map.entry("la", "America/Los_Angeles"), Map.entry("uk", "Europe/London"),
            Map.entry("london", "Europe/London"), Map.entry("berlin", "Europe/Berlin"), Map.entry("de", "Europe/Berlin"),
            Map.entry("tokyo", "Asia/Tokyo"), Map.entry("jp", "Asia/Tokyo"), Map.entry("sydney", "Australia/Sydney"),
            Map.entry("au", "Australia/Sydney"), Map.entry("utc", "UTC"), Map.entry("moscow", "Europe/Moscow"), Map.entry("india", "Asia/Kolkata"));

    static void time(String zone) {
        try {
            String id = ZONES.getOrDefault(zone.toLowerCase(Locale.ROOT), zone);
            ZonedDateTime t = ZonedDateTime.now(ZoneId.of(id));
            out(zone + ": §f" + String.format("%02d:%02d", t.getHour(), t.getMinute()) + " §7(" + t.getDayOfWeek().toString().charAt(0) + t.getDayOfWeek().toString().substring(1, 3).toLowerCase(Locale.ROOT) + ")");
        } catch (Exception e) { out("Unknown zone. Try est, pst, uk, berlin, tokyo, sydney, utc or a name like Europe/Paris."); }
    }

    // ------------------------------------------------------------------ bookmarks

    static void bookmark(String action, String name) {
        LocalPlayer p = Minecraft.getInstance().player;
        Map<String, int[]> b = FunConfig.c.bookmarks;
        switch (action) {
            case "add" -> {
                if (p == null || name.isBlank()) { out("Use: /mc bookmark add <name>"); return; }
                b.put(name, new int[]{p.getBlockX(), p.getBlockY(), p.getBlockZ()});
                out("Saved §f" + name + " §7at " + p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ());
            }
            case "go" -> {
                int[] v = b.get(name);
                if (v == null) { out("No bookmark called " + name); return; }
                out(Utilities.go(v[0], v[2]));
            }
            case "remove" -> out(b.remove(name) != null ? "Removed " + name : "No bookmark called " + name);
            default -> {
                if (b.isEmpty()) out("No bookmarks. /mc bookmark add <name>");
                b.forEach((k, v) -> out("§f" + k + " §7" + v[0] + " " + v[1] + " " + v[2]));
            }
        }
        FunConfig.save();
    }

    // ------------------------------------------------------------------ copy tools

    static void copyName() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || p.getMainHandItem().isEmpty()) { out("Hold an item first."); return; }
        String n = p.getMainHandItem().getHoverName().getString();
        Minecraft.getInstance().keyboardHandler.setClipboard(n);
        out("Copied: §f" + n);
    }

    static void copyLore() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || p.getMainHandItem().isEmpty()) { out("Hold an item first."); return; }
        ItemStack s = p.getMainHandItem();
        StringBuilder sb = new StringBuilder();
        for (Component c : s.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(mc.level), p, net.minecraft.world.item.TooltipFlag.NORMAL))
            sb.append(c.getString()).append('\n');
        mc.keyboardHandler.setClipboard(sb.toString().trim());
        out("Copied the tooltip of §f" + s.getHoverName().getString());
    }

    // ------------------------------------------------------------------ random warp

    private static final String[] WARPS = {"hub", "island", "garden", "dungeon_hub", "park", "barn", "desert", "gold", "deep", "mines", "forge", "crystals", "spider", "crimson", "end"};

    static void randomWarp() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        String w = WARPS[R.nextInt(WARPS.length)];
        out("Adventure time! Warping to §f" + w);
        mc.player.connection.sendCommand("warp " + w);
    }

    // ------------------------------------------------------------------ fun text

    private static final String[] COOKIES = {"A pleasant surprise is waiting for you.", "Your next RNG drop is closer than you think.",
            "Patience is a virtue, especially at the Bazaar.", "You will find something shiny today.", "Today is a good day to farm melons.",
            "An old friend will message you soon.", "Trust your instincts – but check the price first.", "Good things come to those who grind.",
            "A big decision is ahead. Choose the melon.", "Someone admires your SkyBlock setup."};
    private static final String[] JOKES = {"Why don't skeletons fight each other? They don't have the guts.",
            "What do you call a Creeper that's good at math? A calcu-later... BOOM.", "Why did the pig leave the party? It was a boar.",
            "How do you know a Zealot is lying? It's ender-handed.", "What's a ghast's favourite country? The Nether-lands.",
            "Why are Minecraft players bad at hiding? They always leave a block trail.", "I tried to grab the fog. I mist.",
            "Why did the Enderman cross the road? He didn't, he teleported.", "What do you call a sheep with no legs? A cloud.",
            "My minion asked for a raise. I put it on a higher block."};
    private static final String[][] RIDDLES = {{"What has keys but can't open locks?", "A piano (or a keyboard)"},
            {"The more you take, the more you leave behind. What am I?", "Footsteps"}, {"What gets wetter the more it dries?", "A towel"},
            {"What has a head and a tail but no body?", "A coin"}, {"I'm green outside and red inside. What am I?", "A melon!"},
            {"What can you catch but not throw?", "A cold"}, {"What runs but never walks?", "Water"},
            {"What has hands but can't clap?", "A clock"}, {"What goes up but never comes down?", "Your age"},
            {"What has many teeth but can't bite?", "A comb"}};
    private static String riddleAnswer = null;
    private static long riddleAt = 0;
    private static final String[] SIGNS = {"Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo", "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces"};
    private static final String[] FORTUNES = {"a great day for farming", "lucky with drops", "a little sleepy – take breaks", "full of energy for dungeons",
            "in a trading mood", "ready for an adventure", "best at fishing", "unstoppable in the Rift", "lucky at the Dark Auction", "great company in a party"};

    static void cookie() { out("§6🥠 ".replace("🥠", "◒") + "§f" + COOKIES[R.nextInt(COOKIES.length)] + " §8Lucky numbers: " + (R.nextInt(98) + 1) + ", " + (R.nextInt(98) + 1) + ", " + (R.nextInt(98) + 1)); }

    static void joke() { out("§f" + JOKES[R.nextInt(JOKES.length)]); }

    static void riddle(boolean answer) {
        if (answer) { out(riddleAnswer == null ? "No riddle yet. /mc riddle" : "Answer: §e" + riddleAnswer); riddleAnswer = null; return; }
        String[] r = RIDDLES[R.nextInt(RIDDLES.length)];
        riddleAnswer = r[1];
        riddleAt = System.currentTimeMillis() + 20000;
        out("§d" + r[0] + " §8(answer in 20s or /mc riddle answer)");
    }

    static void love(String name) {
        Minecraft mc = Minecraft.getInstance();
        String me = mc.player == null ? "you" : mc.player.getName().getString();
        int score = Math.floorMod((me.toLowerCase(Locale.ROOT) + "+" + name.toLowerCase(Locale.ROOT)).hashCode(), 101);
        String bar = "❤".repeat(score / 10) + "♡".repeat(10 - score / 10);
        out(me + " ❤ " + name + ": §d" + bar + " §f" + score + "%" + (score > 80 ? " §aA perfect match!" : score < 25 ? " §7Just friends." : ""));
    }

    static void emojis() {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : ChatFun.EMOTES.entrySet()) sb.append("§7").append(e.getKey()).append(" §f").append(e.getValue()).append("  ");
        out("Chat emotes: " + sb);
    }

    static void horoscope(String sign) {
        String s = sign.isEmpty() ? SIGNS[(int) (LocalDate.now().toEpochDay() % 12)] : sign;
        int seed = Math.floorMod((s.toLowerCase(Locale.ROOT) + LocalDate.now()).hashCode(), 1000);
        out("§5" + s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1).toLowerCase(Locale.ROOT) + "§7 today: you are §f" + FORTUNES[seed % FORTUNES.length] + "§7. Lucky item: §f" + Arcade2.WORDS[seed % Arcade2.WORDS.length]);
    }

    static void lottery() {
        String today = LocalDate.now().toString();
        if (today.equals(FunConfig.c.lastLottery)) { out("You already played today's melon lottery. Come back tomorrow!"); return; }
        FunConfig.c.lastLottery = today;
        int roll = R.nextInt(1000);
        double prize = roll == 0 ? 1_000_000 : roll < 10 ? 50_000 : roll < 100 ? 5_000 : roll < 400 ? 500 : 50;
        FunConfig.c.clickerMelons += prize;
        FunConfig.save();
        Titles.show("lottery", "+" + Arcade.Clicker.fmt(prize) + " melons!", prize >= 5000 ? 0xFFFFD84A : 0xFF2BD67B, 2500, prize >= 50000);
        if (prize >= 50000) Extras.confetti();
        out("Melon lottery: you won §e" + Arcade.Clicker.fmt(prize) + " melons §7for Melon Clicker!");
    }

    static void dailyBonus() {
        String today = LocalDate.now().toString();
        if (today.equals(FunConfig.c.lastBonus)) return;
        FunConfig.c.lastBonus = today;
        FunConfig.c.chips += 50;
        FunConfig.c.clickerMelons += 250;
        FunConfig.save();
        out("Daily bonus: §e+50 arcade chips §7and §a+250 melons§7! (/mc arcade)");
    }

    // ------------------------------------------------------------------ tick: reminders, riddle, afk

    private static long sessionStart = 0, lastWater = 0, lastPosture = 0, afkSince = 0;
    private static double lx, ly, lz;
    private static float lyaw, lpitch;
    private static boolean bonusChecked = false;

    static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        long now = System.currentTimeMillis();
        if (p == null) { sessionStart = 0; return; }
        if (sessionStart == 0) { sessionStart = lastWater = lastPosture = afkSince = now; }
        if (!bonusChecked && now - sessionStart > 6000) { bonusChecked = true; dailyBonus(); }
        if (riddleAnswer != null && now > riddleAt) { out("Riddle answer: §e" + riddleAnswer); riddleAnswer = null; }
        if (FunConfig.c.hydration > 0 && now - lastWater > FunConfig.c.hydration * 60_000L) {
            lastWater = now;
            Titles.show("water", "Drink some water!", 0xFF55C8FF, 3000, true);
        }
        if (FunConfig.c.posture > 0 && now - lastPosture > FunConfig.c.posture * 60_000L) {
            lastPosture = now;
            Titles.show("posture", "Sit up straight!", 0xFFFFD84A, 3000, true);
        }
        if (FunConfig.c.playGoal > 0) {
            String today = LocalDate.now().toString();
            if (!today.equals(FunConfig.c.goalDay)) { FunConfig.c.goalDay = today; FunConfig.c.goalMs = 0; FunConfig.c.goalDone = false; }
            FunConfig.c.goalMs += 50;
            if (!FunConfig.c.goalDone && FunConfig.c.goalMs >= FunConfig.c.playGoal * 60_000L) {
                FunConfig.c.goalDone = true;
                Titles.show("goal", "Daily goal reached!", 0xFF2BD67B, 3500, true);
                FunConfig.save();
            }
            if (FunConfig.c.goalMs % 60_000 == 0) FunConfig.save();
        }
        boolean moved = Math.abs(p.getX() - lx) + Math.abs(p.getY() - ly) + Math.abs(p.getZ() - lz) > 0.01 || p.getYRot() != lyaw || p.getXRot() != lpitch || mc.gui.screen() != null;
        if (moved) afkSince = now;
        lx = p.getX(); ly = p.getY(); lz = p.getZ(); lyaw = p.getYRot(); lpitch = p.getXRot();
    }

    // ------------------------------------------------------------------ HUD bits

    private static float dvdX = 30, dvdY = 30, dvdVX = 40, dvdVY = 30;
    private static int dvdColor = 0;
    private static long lastFrame = 0;
    private static final List<float[]> DROPS = new ArrayList<>(); // x, y, len, speed
    private static final List<float[]> STARS = new ArrayList<>(); // x, y, vx, vy, age

    static void render(GuiGraphicsExtractor g, Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null) return;
        Font font = mc.font;
        long now = System.currentTimeMillis();
        float dt = lastFrame == 0 ? 0.016f : Math.min(0.05f, (now - lastFrame) / 1000f);
        lastFrame = now;
        int w = g.guiWidth(), h = g.guiHeight();

        // pinned note
        if (!FunConfig.c.pin.isEmpty()) {
            int tw = font.width(FunConfig.c.pin) + 12;
            int x = w - tw - 6, y = h / 2 - 40;
            TrackerHud.rrect(g, x, y, x + tw, y + 16, 0xE0FFE680);
            g.text(font, FunConfig.c.pin, x + 6, y + 4, 0xFF302810, false);
        }
        // daily goal bar
        if (FunConfig.c.playGoal > 0) {
            double k = Math.min(1, FunConfig.c.goalMs / (FunConfig.c.playGoal * 60_000.0));
            int bw = 80, x = w / 2 - bw / 2, y = 2;
            g.fill(x, y, x + bw, y + 3, 0x50000000);
            g.fill(x, y, x + (int) (bw * k), y + 3, k >= 1 ? 0xFF2BD67B : Theme.accent());
        }
        // rain on the screen
        boolean raining = FunConfig.c.screenRain && mc.level.isRainingAt(p.blockPosition().above());
        if (raining) {
            while (DROPS.size() < 40) DROPS.add(new float[]{R.nextFloat() * w, R.nextFloat() * h, 3 + R.nextInt(6), 20 + R.nextFloat() * 50});
            for (float[] d : DROPS) {
                d[1] += d[3] * dt;
                if (d[1] > h) { d[0] = R.nextFloat() * w; d[1] = -10; }
                g.fill((int) d[0], (int) d[1], (int) d[0] + 1, (int) (d[1] + d[2]), 0x50C8E0FF);
                g.fill((int) d[0], (int) (d[1] + d[2]), (int) d[0] + 2, (int) (d[1] + d[2]) + 2, 0x60E0F0FF);
            }
        } else DROPS.clear();
        // underwater bubbles
        if (FunConfig.c.screenBubbles && p.isUnderWater()) {
            for (int i = 0; i < 14; i++) {
                float ph = ((now / 1000f) * (0.3f + i * 0.04f) + i * 0.37f) % 1f;
                int x = (int) ((i * 97 % w) + Math.sin(now / 400.0 + i) * 6), y = (int) (h - ph * (h + 20));
                int s = 2 + i % 3;
                g.fill(x, y, x + s, y + s, 0x50FFFFFF);
                g.fill(x, y, x + 1, y + 1, 0x90FFFFFF);
            }
        }
        // night sky: shooting stars + aurora (real time evening)
        int hour = LocalTime.now().getHour();
        boolean night = hour >= 21 || hour < 5;
        if (FunConfig.c.shootingStars && night) {
            if (R.nextFloat() < dt * 0.25f) STARS.add(new float[]{R.nextFloat() * w, R.nextFloat() * h * 0.3f, 160 + R.nextFloat() * 80, 60 + R.nextFloat() * 40, 0});
            Iterator<float[]> it = STARS.iterator();
            while (it.hasNext()) {
                float[] s = it.next();
                s[4] += dt;
                if (s[4] > 0.9f) { it.remove(); continue; }
                s[0] += s[2] * dt; s[1] += s[3] * dt;
                for (int i = 0; i < 12; i++) {
                    int a = (int) (200 * (1 - i / 12f) * (1 - s[4] / 0.9f));
                    g.fill((int) (s[0] - s[2] * i * 0.006f), (int) (s[1] - s[3] * i * 0.006f), (int) (s[0] - s[2] * i * 0.006f) + 1, (int) (s[1] - s[3] * i * 0.006f) + 1, (a << 24) | 0xFFFFF0);
                }
            }
        }
        if (FunConfig.c.aurora && night) {
            for (int x = 0; x < w; x += 2) {
                double wave = Math.sin(x / 40.0 + now / 1800.0) * 8 + Math.sin(x / 17.0 + now / 900.0) * 4;
                int top = (int) (10 + wave);
                for (int y = 0; y < 22; y++) {
                    int a = (int) (0x28 * Math.sin(Math.PI * y / 22.0));
                    int c = y < 11 ? 0x40FFA0 : 0x8060FF;
                    g.fill(x, top + y, x + 2, top + y + 1, (a << 24) | c);
                }
            }
        }
        // AFK screensaver
        if (FunConfig.c.screensaver && now - afkSince > 120_000) {
            g.fill(0, 0, w, h, 0x90000000);
            String s = "MelonClient";
            int tw = font.width(s) * 2 + 16, th = 28;
            dvdX += dvdVX * dt; dvdY += dvdVY * dt;
            boolean bounced = false;
            if (dvdX < 0 || dvdX + tw > w) { dvdVX = -dvdVX; dvdX = Math.max(0, Math.min(w - tw, dvdX)); bounced = true; }
            if (dvdY < 0 || dvdY + th > h) { dvdVY = -dvdVY; dvdY = Math.max(0, Math.min(h - th, dvdY)); bounced = true; }
            if (bounced) dvdColor = (dvdColor + 1) % 6;
            int[] cols = {0xFF2BD67B, 0xFFFF5F73, 0xFF55C8FF, 0xFFFFD84A, 0xFFB060FF, 0xFFFFA030};
            var pose = g.pose();
            pose.pushMatrix();
            pose.translate(dvdX + 8, dvdY + 6);
            pose.scale(2, 2);
            g.text(font, s, 0, 0, cols[dvdColor], false);
            pose.popMatrix();
            String hint = "AFK " + (now - afkSince) / 60000 + " min – move to wake up";
            g.text(font, hint, w / 2 - font.width(hint) / 2, h - 30, 0x90FFFFFF, false);
        }
    }

    // ------------------------------------------------------------------ calculator screen

    static final class Calculator extends Arcade.Base {
        private String expr = "", result = "";
        private static final String[] KEYS = {"7", "8", "9", "/", "4", "5", "6", "*", "1", "2", "3", "-", "0", ".", "=", "+", "(", ")", "C", "<"};

        Calculator(Screen p) { super("Calculator", p); }

        private int[] f() { return new int[]{(this.width - 132) / 2, (this.height - (30 + 5 * 24 + 4)) / 2 + 8}; }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
            super.extractBackground(g);
            int[] f = frame(g, 132, 30 + 5 * 24, "k / m / b work");
            TrackerHud.rrect(g, f[0], f[1], f[0] + 132, f[1] + 26, 0xFF0C1010);
            String e = expr.length() > 20 ? "…" + expr.substring(expr.length() - 19) : expr;
            g.text(this.font, e, f[0] + 128 - this.font.width(e), f[1] + 3, 0xFFB0B0B0, false);
            g.text(this.font, result, f[0] + 128 - this.font.width(result), f[1] + 15, 0xFFFFFFFF, false);
            for (int i = 0; i < KEYS.length; i++) {
                int x = f[0] + (i % 4) * 33, y = f[1] + 30 + (i / 4) * 24;
                boolean hover = in(mx, my, x, y, 31, 22);
                boolean op = "/*-+=".contains(KEYS[i]);
                TrackerHud.rrect(g, x, y, x + 31, y + 22, hover ? 0xFF2A3A32 : op ? 0xFF1C3A2A : 0xFF161C1C);
                center(g, KEYS[i], x + 16, y + 7, op ? Theme.accent() : 0xFFFFFFFF);
            }
        }

        private void press(String k) {
            switch (k) {
                case "C" -> { expr = ""; result = ""; }
                case "<" -> { if (!expr.isEmpty()) expr = expr.substring(0, expr.length() - 1); }
                case "=" -> {
                    try {
                        double v = Extras.calc(expr);
                        result = Math.abs(v) >= 1e4 ? full(v) + " (" + Arcade.Clicker.fmt(v) + ")" : String.valueOf(Math.round(v * 1e6) / 1e6);
                    } catch (Exception e) { result = "Error"; }
                }
                default -> expr += k;
            }
            sound(SoundEvents.UI_BUTTON_CLICK.value(), 1.6f);
        }

        @Override public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
            int[] f = f();
            for (int i = 0; i < KEYS.length; i++) {
                int x = f[0] + (i % 4) * 33, y = f[1] + 30 + (i / 4) * 24;
                if (in(e.x(), e.y(), x, y, 31, 22)) { press(KEYS[i]); return true; }
            }
            return super.mouseClicked(e, dbl);
        }

        @Override public boolean keyPressed(KeyEvent e) {
            int k = e.key();
            if (k >= 48 && k <= 57) { press(String.valueOf((char) k)); return true; }
            if (k >= 320 && k <= 329) { press(String.valueOf((char) ('0' + k - 320))); return true; }
            switch (k) {
                case 257, 335, 61 -> press("=");
                case 259 -> press("<");
                case 334 -> press("+");
                case 333, 45 -> press("-");
                case 332 -> press("*");
                case 331, 47 -> press("/");
                case 46, 330 -> press(".");
                case 75 -> press("k");
                case 77 -> press("m");
                case 66 -> press("b");
                default -> { return super.keyPressed(e); }
            }
            return true;
        }
    }

    // ------------------------------------------------------------------ bubble wrap

    static final class BubbleWrap extends Arcade.Base {
        private final boolean[] popped = new boolean[96];

        BubbleWrap(Screen p) { super("Bubble Wrap", p); }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
            super.extractBackground(g);
            int[] f = frame(g, 12 * 18, 8 * 18 + 12, FunConfig.c.bubblesPopped + " popped");
            for (int i = 0; i < 96; i++) {
                int cx = f[0] + (i % 12) * 18 + 9, cy = f[1] + (i / 12) * 18 + 9;
                int r = popped[i] ? 4 : 7, c = popped[i] ? 0x40C8E8FF : 0xA0D8F0FF;
                for (int dy = -r; dy <= r; dy++) {
                    int dx = (int) Math.round(Math.sqrt(r * r - dy * dy));
                    g.fill(cx - dx, cy + dy, cx + dx, cy + dy + 1, c);
                }
                if (!popped[i]) g.fill(cx - 3, cy - 4, cx - 1, cy - 2, 0xE0FFFFFF);
            }
            boolean all = true;
            for (boolean b : popped) all &= b;
            center(g, all ? "All popped! Click for a new sheet" : "Pop them all", f[0] + 108, f[1] + 8 * 18 + 2, 0xFF909090);
        }

        @Override public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
            int x0 = (this.width - 12 * 18) / 2, y0 = (this.height - (8 * 18 + 12)) / 2 + 8;
            boolean all = true;
            for (boolean b : popped) all &= b;
            if (all) { java.util.Arrays.fill(popped, false); return true; }
            int c = (int) Math.floor((e.x() - x0) / 18), r = (int) Math.floor((e.y() - y0) / 18);
            if (c < 0 || r < 0 || c > 11 || r > 7) return super.mouseClicked(e, dbl);
            int i = r * 12 + c;
            if (!popped[i]) {
                popped[i] = true;
                FunConfig.c.bubblesPopped++;
                if (FunConfig.c.bubblesPopped % 50 == 0) FunConfig.save();
                sound(SoundEvents.CHICKEN_EGG, 1.6f + R.nextFloat() * 0.4f);
            }
            return true;
        }

        @Override public void removed() { FunConfig.save(); super.removed(); }
    }
}
