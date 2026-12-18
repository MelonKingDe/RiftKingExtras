package de.example.riftkingextras;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * RKE Wrapped: collects your year in SkyBlock (one file per year) and shows it as a story at the end of the year
 * (31.12. to 7.1.), or at any time with /mc wrapped. Everything stays on your computer.
 */
public final class Wrapped {
    /** The data of one year. */
    public static final class Year {
        public int year;
        public long playMs = 0;
        public long longestSessionMs = 0;
        public Set<String> days = new HashSet<>();
        public Map<String, Long> areaMs = new HashMap<>();
        public Map<String, Integer> warps = new HashMap<>();
        public Map<String, Long> songMs = new HashMap<>();
        public Map<String, Long> artistMs = new HashMap<>();
        public Map<String, Long> collectionStart = new HashMap<>();
        public Map<String, Long> collectionNow = new HashMap<>();
        public Map<String, String> collectionNames = new HashMap<>();
        public Set<String> rkeUsersSeen = new HashSet<>();
        public int deaths = 0;
        public int rareDrops = 0;
        public long riftMs = 0;
        public long gardenMs = 0;
        public boolean announced = false;
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Year data = null;
    private static long lastTick = 0, sessionStart = 0, lastOnSkyBlock = 0, lastSave = 0;
    private static String area = "";
    private static int ticks = 0;

    private Wrapped() {}

    private static Path file(int year) {
        return FabricLoader.getInstance().getConfigDir().resolve("riftkingextras-wrapped-" + year + ".json");
    }

    /** The year the story is about: in the first week of January still the old year. */
    public static int storyYear() {
        LocalDate d = LocalDate.now();
        return d.getMonthValue() == 1 && d.getDayOfMonth() <= 7 ? d.getYear() - 1 : d.getYear();
    }

    private static boolean storyTime() {
        LocalDate d = LocalDate.now();
        return (d.getMonthValue() == 12 && d.getDayOfMonth() == 31) || (d.getMonthValue() == 1 && d.getDayOfMonth() <= 7);
    }

    public static Year load(int year) {
        if (data != null && data.year == year) return data;
        Year y = null;
        try {
            Path f = file(year);
            if (Files.exists(f)) y = GSON.fromJson(Files.readString(f, StandardCharsets.UTF_8), Year.class);
        } catch (Exception ignored) {
        }
        if (y == null) y = new Year();
        y.year = year;
        if (y.days == null) y.days = new HashSet<>();
        if (y.areaMs == null) y.areaMs = new HashMap<>();
        if (y.warps == null) y.warps = new HashMap<>();
        if (y.songMs == null) y.songMs = new HashMap<>();
        if (y.artistMs == null) y.artistMs = new HashMap<>();
        if (y.collectionStart == null) y.collectionStart = new HashMap<>();
        if (y.collectionNow == null) y.collectionNow = new HashMap<>();
        if (y.collectionNames == null) y.collectionNames = new HashMap<>();
        if (y.rkeUsersSeen == null) y.rkeUsersSeen = new HashSet<>();
        return y;
    }

    private static Year current() {
        int year = LocalDate.now().getYear();
        if (data == null || data.year != year) {
            if (data != null) save();
            data = load(year);
        }
        return data;
    }

    static void save() {
        if (data == null) return;
        try {
            Files.writeString(file(data.year), GSON.toJson(data), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    // ------------------------------------------------------------------ collecting

    static void tick(Minecraft mc) {
        if (!MiscConfig.wrappedCollect) return;
        if (++ticks % 20 != 0) return; // once a second
        long now = System.currentTimeMillis();
        long dt = lastTick == 0 ? 0 : Math.min(5_000, now - lastTick);
        lastTick = now;
        Year y = current();

        // music, also outside SkyBlock
        try {
            MusicState.Snapshot s = MusicState.get();
            if (s != null && s.active() && s.playing() && !s.title().isBlank()) {
                String song = s.title() + (s.artist().isBlank() ? "" : " — " + s.artist());
                y.songMs.merge(song, dt, Long::sum);
                if (!s.artist().isBlank()) y.artistMs.merge(s.artist(), dt, Long::sum);
            }
        } catch (RuntimeException ignored) {
        }

        if (mc.player == null || !SkyBlockState.onSkyBlock) {
            if (now - lastOnSkyBlock > 5 * 60_000L) sessionStart = 0; // a break of 5 minutes ends the session
            maybeSave(now);
            return;
        }
        lastOnSkyBlock = now;
        if (sessionStart == 0) sessionStart = now;
        y.playMs += dt;
        y.longestSessionMs = Math.max(y.longestSessionMs, now - sessionStart);
        y.days.add(LocalDate.now().toString());
        if (SkyBlockState.inRift) y.riftMs += dt;
        if (SkyBlockState.inGarden) y.gardenMs += dt;

        // where you are (the scoreboard line with the location symbol), every 10 seconds
        if (ticks % 200 == 0) area = readArea(mc);
        if (!area.isEmpty()) y.areaMs.merge(area, dt, Long::sum);

        // collections: the first value of the year and the newest one
        for (TrackedCollection c : RkeConfig.collections) {
            long total = c.total();
            if (total < 0 || c.slug.isEmpty()) continue;
            y.collectionStart.putIfAbsent(c.slug, total);
            y.collectionNow.put(c.slug, total);
            y.collectionNames.put(c.slug, c.name);
        }

        // other RKE users around you
        if (ticks % 100 == 0 && mc.level != null) {
            for (Player p : mc.level.players()) {
                if (p == mc.player) continue;
                String name = p.getName().getString();
                try {
                    if (RkeUsers.isUser(name)) y.rkeUsersSeen.add(name);
                } catch (RuntimeException ignored) {
                }
            }
        }

        // tell once at the end of the year that the story is ready
        if (storyTime() && !y.announced && storyYear() == y.year) {
            y.announced = true;
            ChatOut.send(Component.literal("[Melon] ").withStyle(ChatFormatting.LIGHT_PURPLE)
                    .append(Component.literal("Your Melon Wrapped " + y.year + " is ready! Type /mc wrapped").withStyle(ChatFormatting.WHITE)));
        }
        maybeSave(now);
    }

    private static void maybeSave(long now) {
        if (now - lastSave > 60_000) {
            lastSave = now;
            // written in the background, so the game does not wait for the disk every minute
            if (data == null) return;
            String json = GSON.toJson(data);
            java.nio.file.Path f = file(data.year);
            java.util.concurrent.CompletableFuture.runAsync(() -> {
                try {
                    Files.writeString(f, json, StandardCharsets.UTF_8);
                } catch (Exception ignored) {
                }
            });
        }
    }

    private static String readArea(Minecraft mc) {
        try {
            ScoreboardReader.Board board = ScoreboardReader.read(mc);
            if (board == null) return "";
            for (Component line : board.lines()) {
                String plain = ScoreboardModel.plain(line).trim();
                int i = plain.indexOf('⏣'); // ⏣
                if (i < 0) i = plain.indexOf('ф'); // ф (Rift)
                if (i >= 0) return plain.substring(i + 1).trim();
            }
        } catch (RuntimeException ignored) {
        }
        return "";
    }

    /** Commands you type: warps are counted. */
    static void onCommand(String command) {
        if (!MiscConfig.wrappedCollect) return;
        String c = command.trim().toLowerCase(Locale.ROOT);
        String target = null;
        if (c.startsWith("warp ")) target = c.substring(5).trim();
        else if (c.equals("is") || c.equals("island") || c.equals("home")) target = "island";
        else if (c.equals("hub")) target = "hub";
        else if (c.equals("garden")) target = "garden";
        if (target == null || target.isEmpty()) return;
        current().warps.merge(target.split(" ")[0], 1, Integer::sum);
    }

    /** Chat: deaths and rare drops. */
    static void onChat(String text) {
        String t = text.trim();
        if (t.startsWith("\u2620 You ") || t.startsWith("You died")) FourthWall.onDeath();
        if (!MiscConfig.wrappedCollect) return;
        if (t.startsWith("☠ You ") || t.startsWith("You died")) current().deaths++;
        if (t.startsWith("RARE DROP!") || t.startsWith("PET DROP!") || t.startsWith("VERY RARE DROP!")
                || t.startsWith("CRAZY RARE DROP!") || t.startsWith("INSANE DROP!")) current().rareDrops++;
    }

    // ------------------------------------------------------------------ for the story

    static <K, V extends Comparable<V>> Map<K, V> top(Map<K, V> map, int n) {
        Map<K, V> out = new LinkedHashMap<>();
        map.entrySet().stream().sorted((a, b) -> b.getValue().compareTo(a.getValue())).limit(n)
                .forEach(e -> out.put(e.getKey(), e.getValue()));
        return out;
    }
}
