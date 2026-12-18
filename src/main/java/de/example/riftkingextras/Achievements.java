package de.example.riftkingextras;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.ToLongFunction;

/**
 * MelonClient achievements about play time and the Rift. Everything is counted on your own computer: time on SkyBlock,
 * sessions, days in a row, time in the Rift, motes, punchcards ... An unlocked achievement pops up at the top with a
 * sound, and the companion cheers. All of them: /mc achievements.
 */
public final class Achievements {
    private Achievements() {}

    public enum Cat { PLAYTIME, RIFT, MELON }

    /** goal: the number to reach; progress: how far you are; unit: how the numbers are shown. */
    public record Ach(String id, Cat cat, String name, String desc, long goal, ToLongFunction<Data> progress, String unit, boolean secret) {}

    public static final class Data {
        public long playMs = 0, longestSessionMs = 0, riftMs = 0, longestRiftMs = 0, maxMotes = 0;
        public int punchcards = 0, riftDeaths = 0, riftRareDrops = 0, bestStreak = 0;
        public int crazyDrops = 0, rareSeaCreatures = 0, waypointsAdded = 0, profilesViewed = 0, slayerKills = 0, confettiSeen = 0, petFed = 0;
        public boolean nightOwl = false, earlyBird = false, wizardTower = false, riftEntered = false, lowRiftTime = false, joined = false;
        public Set<String> days = new HashSet<>();
        public Map<String, Long> unlocked = new HashMap<>();
    }

    private static final long MIN = 60_000L, HOUR = 60 * MIN;

    public static final List<Ach> ALL = List.of(
            // ---- play time
            new Ach("first_melon", Cat.PLAYTIME, "First Melon", "Join SkyBlock with MelonClient", 1, d -> d.joined ? 1 : 0, "", false),
            new Ach("warmed_up", Cat.PLAYTIME, "Warmed Up", "Play 1 hour on SkyBlock", HOUR, d -> d.playMs, "h", false),
            new Ach("regular", Cat.PLAYTIME, "Regular", "Play 10 hours on SkyBlock", 10 * HOUR, d -> d.playMs, "h", false),
            new Ach("full_time_job", Cat.PLAYTIME, "Full-Time Job", "Play 100 hours on SkyBlock", 100 * HOUR, d -> d.playMs, "h", false),
            new Ach("touch_grass", Cat.PLAYTIME, "Touch Grass?", "Play 500 hours on SkyBlock", 500 * HOUR, d -> d.playMs, "h", false),
            new Ach("marathon", Cat.PLAYTIME, "Marathon", "Play 3 hours in one session", 3 * HOUR, d -> d.longestSessionMs, "h", false),
            new Ach("ultra_marathon", Cat.PLAYTIME, "Ultra Marathon", "Play 8 hours in one session", 8 * HOUR, d -> d.longestSessionMs, "h", false),
            new Ach("night_owl", Cat.PLAYTIME, "Night Owl", "Be on SkyBlock at 3 in the morning", 1, d -> d.nightOwl ? 1 : 0, "", true),
            new Ach("early_bird", Cat.PLAYTIME, "Early Bird", "Be on SkyBlock between 5 and 7 in the morning", 1, d -> d.earlyBird ? 1 : 0, "", true),
            new Ach("streak_7", Cat.PLAYTIME, "Daily Grind", "Play 7 days in a row", 7, d -> d.bestStreak, "days", false),
            new Ach("streak_30", Cat.PLAYTIME, "No Days Off", "Play 30 days in a row", 30, d -> d.bestStreak, "days", false),
            new Ach("days_100", Cat.PLAYTIME, "Loyal Melon", "Play on 100 different days", 100, d -> d.days.size(), "days", false),
            // ---- Rift
            new Ach("rift_welcome", Cat.RIFT, "Welcome to the Rift", "Enter the Rift", 1, d -> d.riftEntered ? 1 : 0, "", false),
            new Ach("rift_resident", Cat.RIFT, "Rift Resident", "Spend 1 hour in the Rift", HOUR, d -> d.riftMs, "h", false),
            new Ach("rift_addict", Cat.RIFT, "Rift Addict", "Spend 24 hours in the Rift", 24 * HOUR, d -> d.riftMs, "h", false),
            new Ach("rift_lives_here", Cat.RIFT, "Lives in the Rift", "Spend 100 hours in the Rift", 100 * HOUR, d -> d.riftMs, "h", false),
            new Ach("time_traveler", Cat.RIFT, "Time Traveler", "Stay 2 hours in the Rift without leaving", 2 * HOUR, d -> d.longestRiftMs, "h", false),
            new Ach("motes_million", Cat.RIFT, "Mote Millionaire", "Have 1,000,000 motes", 1_000_000, d -> d.maxMotes, "motes", false),
            new Ach("motes_10m", Cat.RIFT, "Mote Mogul", "Have 10,000,000 motes", 10_000_000, d -> d.maxMotes, "motes", false),
            new Ach("punchcard", Cat.RIFT, "Punch Card", "Regain Rift time with 10 punchcards", 10, d -> d.punchcards, "", false),
            new Ach("punchcard_100", Cat.RIFT, "Punch Drunk", "Regain Rift time with 100 punchcards", 100, d -> d.punchcards, "", false),
            new Ach("wizard", Cat.RIFT, "You're a Wizard", "Visit the Wizard Tower", 1, d -> d.wizardTower ? 1 : 0, "", false),
            new Ach("close_call", Cat.RIFT, "Close Call", "Have less than 30 seconds of Rift time left", 1, d -> d.lowRiftTime ? 1 : 0, "", true),
            new Ach("rift_luck", Cat.RIFT, "Rift Luck", "Get a rare drop in the Rift", 1, d -> d.riftRareDrops, "", false),
            new Ach("rift_death", Cat.RIFT, "Lost in Time", "Die in the Rift", 1, d -> d.riftDeaths, "", true),
            // ---- MelonClient
            new Ach("jackpot", Cat.MELON, "Jackpot", "Get a CRAZY RARE or INSANE drop", 1, d -> d.crazyDrops, "", false),
            new Ach("jackpot_10", Cat.MELON, "Slot Machine", "Get 10 CRAZY RARE or INSANE drops", 10, d -> d.crazyDrops, "", false),
            new Ach("sea_legend", Cat.MELON, "Sea Legend", "Catch a legendary or mythic sea creature", 1, d -> d.rareSeaCreatures, "", false),
            new Ach("slayer_25", Cat.MELON, "Exterminator", "Kill 25 slayer bosses with MelonClient", 25, d -> d.slayerKills, "", false),
            new Ach("slayer_250", Cat.MELON, "Boss Hunter", "Kill 250 slayer bosses with MelonClient", 250, d -> d.slayerKills, "", false),
            new Ach("cartographer", Cat.MELON, "Cartographer", "Set 5 waypoints", 5, d -> d.waypointsAdded, "", false),
            new Ach("nosy", Cat.MELON, "Nosy", "Look at 10 profiles with /mc pv", 10, d -> d.profilesViewed, "", true),
            new Ach("snack", Cat.MELON, "Snack Time", "Feed your companion 20 times (/mc pet feed)", 20, d -> d.petFed, "", false),
            new Ach("party", Cat.MELON, "Party Time", "See confetti 25 times", 25, d -> d.confettiSeen, "", true),
            new Ach("arcade", Cat.MELON, "Arcade Star", "Score 100 in Melon Catcher (/mc game)", 100, d -> MiscConfig.melonGameBest, "", false),
            new Ach("arcade_250", Cat.MELON, "Melon Master", "Score 250 in Melon Catcher", 250, d -> MiscConfig.melonGameBest, "", true),
            new Ach("tile_2048", Cat.MELON, "Tile Slider", "Score 2,000 in 2048 (/mc 2048)", 2000, d -> FunConfig.c.best2048, "", false),
            new Ach("sweeper", Cat.MELON, "Bomb Squad", "Win 5 games of Minesweeper", 5, d -> FunConfig.c.minesWins, "", false),
            new Ach("ttt", Cat.MELON, "Melon Beater", "Beat the melon at Tic-Tac-Toe 3 times", 3, d -> FunConfig.c.tttWins, "", false),
            new Ach("reflex", Cat.MELON, "Reflexes", "Get under 250 ms in the reaction test", 1, d -> FunConfig.c.bestReactionMs > 0 && FunConfig.c.bestReactionMs < 250 ? 1 : 0, "", false),
            new Ach("memory", Cat.MELON, "Elephant Brain", "Finish Memory in 12 moves or less", 1, d -> FunConfig.c.bestMemoryMoves > 0 && FunConfig.c.bestMemoryMoves <= 12 ? 1 : 0, "", true),
            new Ach("clicker", Cat.MELON, "Melon Tycoon", "Own 1,000,000 melons in Melon Clicker", 1000000, d -> (long) Math.min(Long.MAX_VALUE, FunConfig.c.clickerMelons), "", true),
            new Ach("blocks", Cat.MELON, "Line Clearer", "Score 2,000 in Blocks", 2000, d -> FunConfig.c.bestTetris, "", false),
            new Ach("sudoku", Cat.MELON, "Number Wizard", "Solve a Sudoku", 1, d -> FunConfig.c.sudokuWins, "", false),
            new Ach("invaders", Cat.MELON, "Defender", "Score 500 in Melon Invaders", 500, d -> FunConfig.c.bestInvaders, "", false),
            new Ach("blackjack", Cat.MELON, "Card Shark", "Win 5 hands of Blackjack", 5, d -> FunConfig.c.bjWins, "", false),
            new Ach("jackpot", Cat.MELON, "Jackpot!", "Hit three of a kind in Melon Slots", 1, d -> FunConfig.c.slotsBest >= 50 ? 1 : 0, "", true),
            new Ach("hilo", Cat.MELON, "Card Counter", "A streak of 10 in Higher or Lower", 10, d -> FunConfig.c.hiloBest, "", false),
            new Ach("codebreaker", Cat.MELON, "Codebreaker", "Win Mastermind 3 times", 3, d -> FunConfig.c.mastermindWins, "", false),
            new Ach("skyscraper", Cat.MELON, "Skyscraper", "Stack a tower 20 high", 20, d -> FunConfig.c.bestTower, "", false),
            new Ach("bubbles", Cat.MELON, "Stress Free", "Pop 1,000 bubbles", 1000, d -> FunConfig.c.bubblesPopped, "", false),
            new Ach("prestige", Cat.MELON, "Melon Mogul", "Prestige in Melon Clicker", 1, d -> FunConfig.c.clickerPrestige, "", true),
            new Ach("snake", Cat.MELON, "Snake Charmer", "Score 30 in Melon Snake (/mc snake)", 30, d -> MiscConfig.snakeBest, "", false)
    );

    /** Counts something for the MelonClient achievements (crazyDrops, rareSeaCreatures ...). */
    static void count(java.util.function.Consumer<Data> change) {
        if (!MiscConfig.achievements) return;
        change.accept(data());
        dirty = true;
        check();
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("riftkingextras-achievements.json");
    private static Data data = null;
    private static long lastTick = 0, lastOnSkyBlock = 0, sessionMs = 0, riftStreakMs = 0, lastSave = 0;
    private static int ticks = 0;
    private static boolean dirty = false;

    public static Data data() {
        if (data == null) {
            try {
                if (Files.exists(FILE)) data = GSON.fromJson(Files.readString(FILE, StandardCharsets.UTF_8), Data.class);
            } catch (Exception e) {
                System.err.println("[MelonClient] achievements: " + e);
            }
            if (data == null) data = new Data();
            if (data.days == null) data.days = new HashSet<>();
            if (data.unlocked == null) data.unlocked = new HashMap<>();
        }
        return data;
    }

    private static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(data()), StandardCharsets.UTF_8);
            dirty = false;
        } catch (Exception e) {
            System.err.println("[MelonClient] achievements: " + e);
        }
    }

    public static boolean unlocked(Ach a) {
        return data().unlocked.containsKey(a.id());
    }

    public static int unlockedCount() {
        int n = 0;
        for (Ach a : ALL) if (unlocked(a)) n++;
        return n;
    }

    // ------------------------------------------------------------------ counting

    static void tick(Minecraft mc) {
        if (!MiscConfig.achievements || mc.player == null) return;
        if (++ticks % 20 != 0) return;
        long now = System.currentTimeMillis();
        long dt = lastTick == 0 ? 0 : Math.min(5_000, now - lastTick);
        lastTick = now;
        Data d = data();
        if (SkyBlockState.onSkyBlock) {
            if (now - lastOnSkyBlock > 5 * MIN) sessionMs = 0; // a new session after 5 minutes away
            lastOnSkyBlock = now;
            d.joined = true;
            d.playMs += dt;
            sessionMs += dt;
            d.longestSessionMs = Math.max(d.longestSessionMs, sessionMs);
            String today = LocalDate.now().toString();
            if (d.days.add(today)) d.bestStreak = Math.max(d.bestStreak, streak(d));
            int hour = LocalTime.now().getHour();
            if (hour == 3) d.nightOwl = true;
            if (hour >= 5 && hour < 7) d.earlyBird = true;
            if (SkyBlockState.inRift) {
                d.riftEntered = true;
                d.riftMs += dt;
                riftStreakMs += dt;
                d.longestRiftMs = Math.max(d.longestRiftMs, riftStreakMs);
                int left = StatsTracker.riftSeconds;
                if (left > 0 && left < 30) d.lowRiftTime = true;
                riftWarning(left);
                readSidebar(mc, d);
            } else {
                riftStreakMs = 0;
            }
            dirty = true;
        }
        check();
        if (dirty && now - lastSave > 30_000) {
            lastSave = now;
            save();
        }
    }

    private static int lastLeft = -1;

    /** Warnings when the Rift time runs low (2 minutes, 30 seconds). */
    private static void riftWarning(int left) {
        if (!MiscConfig.riftTimeWarning || left <= 0) {
            lastLeft = left;
            return;
        }
        if (lastLeft > 120 && left <= 120) Titles.show("rifttime", "2 minutes of Rift time left", 0xFFFFAA00, 3000, true);
        if (lastLeft > 30 && left <= 30) Titles.show("rifttime", "30 SECONDS LEFT!", 0xFFFF5555, 3000, true);
        lastLeft = left;
    }

    /** Days in a row up to today (for /mc streak). */
    static int currentStreak() {
        Data d = data();
        return d == null ? 0 : streak(d);
    }

    /** Days in a row up to today. */
    private static int streak(Data d) {
        int n = 0;
        LocalDate day = LocalDate.now();
        while (d.days.contains(day.toString())) {
            n++;
            day = day.minusDays(1);
        }
        return n;
    }

    private static void readSidebar(Minecraft mc, Data d) {
        try {
            ScoreboardReader.Board board = ScoreboardReader.read(mc);
            if (board == null) return;
            for (Component line : board.lines()) {
                String s = ScoreboardModel.letters(line);
                if (s.contains("Wizard Tower")) d.wizardTower = true;
                if (s.startsWith("Motes")) {
                    String digits = s.replaceAll("[^0-9]", "");
                    if (!digits.isEmpty() && digits.length() < 13) d.maxMotes = Math.max(d.maxMotes, Long.parseLong(digits));
                }
            }
        } catch (RuntimeException ignored) {
        }
    }

    static void onChat(String raw) {
        if (!MiscConfig.achievements || raw == null) return;
        String t = raw.replaceAll("§.", "").trim();
        Data d = data();
        boolean rift = SkyBlockState.inRift;
        if (t.startsWith("PUNCHCARD!")) d.punchcards++;
        if (rift && (t.startsWith("☠ You") || t.startsWith("You died"))) d.riftDeaths++;
        if (rift && (t.startsWith("RARE DROP!") || t.startsWith("VERY RARE DROP!") || t.startsWith("CRAZY RARE DROP!")
                || t.startsWith("INSANE DROP!") || t.startsWith("PET DROP!"))) d.riftRareDrops++;
        dirty = true;
        check();
    }

    private static void check() {
        Data d = data();
        for (Ach a : ALL) {
            if (d.unlocked.containsKey(a.id())) continue;
            if (a.progress().applyAsLong(d) >= a.goal()) unlock(a);
        }
    }

    private static void unlock(Ach a) {
        data().unlocked.put(a.id(), System.currentTimeMillis());
        SessionStats.achievements++;
        MoreFun.onAchievement();
        save();
        if (!MiscConfig.achievementPopups) return;
        TOASTS.add(new Toast(a, System.currentTimeMillis()));
        try {
            Minecraft.getInstance().getSoundManager().play(de.example.riftkingextras.compat.Sounds.forUI(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 0.8f));
        } catch (Throwable ignored) {
        }
        Companion.cheer("Achievement: " + a.name() + "!");
    }

    /** For the trophy wall: "37 / 100 h", "640,000 / 1,000,000 motes" ... */
    public static String progressText(Ach a) {
        long p = Math.min(a.progress().applyAsLong(data()), a.goal());
        return switch (a.unit()) {
            case "h" -> String.format(Locale.ROOT, "%.1f / %d h", p / (double) HOUR, a.goal() / HOUR);
            case "" -> a.goal() == 1 ? "" : p + " / " + a.goal();
            default -> TrackerHud.fmt(p) + " / " + TrackerHud.fmt(a.goal()) + " " + a.unit();
        };
    }

    public static float progress(Ach a) {
        return Math.min(1f, a.progress().applyAsLong(data()) / (float) a.goal());
    }

    // ------------------------------------------------------------------ the popup

    private record Toast(Ach ach, long start) {}

    private static final ArrayDeque<Toast> TOASTS = new ArrayDeque<>();
    private static final long SHOW = 5_500;

    static void render(GuiGraphicsExtractor g) {
        if (TOASTS.isEmpty()) return;
        Toast t = TOASTS.peek();
        long age = System.currentTimeMillis() - t.start();
        if (age > SHOW) {
            TOASTS.poll();
            if (!TOASTS.isEmpty()) TOASTS.add(new Toast(TOASTS.poll().ach(), System.currentTimeMillis()));
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        int sw = mc.getWindow().getGuiScaledWidth();
        float in = Math.min(1f, age / 300f), out = Math.min(1f, (SHOW - age) / 300f);
        float k = Math.min(in, out);
        k = 1 - (1 - k) * (1 - k) * (1 - k);
        String title = t.ach().name(), desc = t.ach().desc();
        int w = Math.max(font.width(title), font.width(desc)) + 46, h = 34;
        int x = (sw - w) / 2, y = Math.round(-h + (h + 8) * k);
        int accent = Theme.accent();
        ClientSettingsScreen.fillRound(g, x, y, x + w, y + h, 6, 0xEE0A0E0C);
        ClientSettingsScreen.outlineRound(g, x, y, x + w, y + h, 6, accent);
        // shine that runs over the toast once
        int sx = x + (int) ((age / 900f) * (w + 40)) - 20;
        if (sx < x + w) for (int i = 0; i < 6; i++) g.fill(Math.max(x + 2, sx + i), y + 2, Math.min(x + w - 2, sx + i + 1), y + h - 2, 0x22FFFFFF);
        drawTrophy(g, x + 8, y + 9, accent, true);
        g.text(font, "ACHIEVEMENT UNLOCKED", x + 34, y + 4, accent, false);
        g.text(font, title, x + 34, y + 14, 0xFFFFFFFF, true);
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(x + 34, y + 25);
        pose.scale(0.75f, 0.75f);
        g.text(font, desc, 0, 0, 0xFFA8E6C4, false);
        pose.popMatrix();
    }

    /** A small pixel trophy, 16 x 16. */
    static void drawTrophy(GuiGraphicsExtractor g, int x, int y, int color, boolean on) {
        int c = on ? 0xFFF0C850 : 0xFF4A5058, dark = on ? 0xFFB08A2A : 0xFF33383E;
        g.fill(x + 3, y, x + 13, y + 7, c);       // cup
        g.fill(x + 4, y + 7, x + 12, y + 9, c);
        g.fill(x, y + 1, x + 3, y + 2, c);        // handles
        g.fill(x, y + 1, x + 1, y + 5, c);
        g.fill(x + 1, y + 5, x + 3, y + 6, c);
        g.fill(x + 13, y + 1, x + 16, y + 2, c);
        g.fill(x + 15, y + 1, x + 16, y + 5, c);
        g.fill(x + 13, y + 5, x + 15, y + 6, c);
        g.fill(x + 7, y + 9, x + 9, y + 12, dark); // stem
        g.fill(x + 4, y + 12, x + 12, y + 15, dark);
        if (on) g.fill(x + 5, y + 1, x + 7, y + 4, 0xFFFFF4C0);
    }
}
