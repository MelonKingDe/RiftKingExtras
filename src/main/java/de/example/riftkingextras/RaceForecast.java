package de.example.riftkingextras;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Rival forecast for the Collection Race: every refresh stores your amount and the rival's with the time. From the
 * last 7 days the speed of both (per day) is worked out (a straight line through the points), and from that when you
 * overtake the rival, or when the rival catches you.
 */
final class RaceForecast {
    record Sample(long t, long mine, long rival) {}

    /** What the HUD shows: a line, its color and the two speeds (or -1 if not known yet). */
    record Result(String text, int color, double myPerDay, double rivalPerDay) {}

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("riftkingextras-race-history.json");
    private static final long WINDOW_MS = 7L * 24 * 3600 * 1000, KEEP_MS = 30L * 24 * 3600 * 1000;
    private static final long MIN_SPAN_MS = 3L * 3600 * 1000;
    private static final Gson GSON = new Gson();
    private static Map<String, List<Sample>> history = null;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.");

    private RaceForecast() {}

    private static String key(String board, String rival) {
        return board + "|" + rival.toLowerCase(Locale.ROOT);
    }

    private static synchronized Map<String, List<Sample>> history() {
        if (history == null) {
            try {
                if (Files.exists(FILE)) {
                    history = GSON.fromJson(Files.readString(FILE, StandardCharsets.UTF_8),
                            new TypeToken<Map<String, List<Sample>>>() {}.getType());
                }
            } catch (Exception ignored) {
            }
            if (history == null) history = new HashMap<>();
        }
        return history;
    }

    /** Called after every successful refresh. */
    static synchronized void record(String board, String rival, long mine, long rivalAmount) {
        if (board == null || board.isEmpty() || mine < 0 || rivalAmount < 0) return;
        long now = System.currentTimeMillis();
        List<Sample> list = history().computeIfAbsent(key(board, rival), k -> new ArrayList<>());
        Sample last = list.isEmpty() ? null : list.get(list.size() - 1);
        // at most one point every 10 minutes, unless something changed
        if (last != null && now - last.t() < 10 * 60_000L && last.mine() == mine && last.rival() == rivalAmount) return;
        if (last != null && now - last.t() < 2 * 60_000L) list.remove(list.size() - 1);
        list.add(new Sample(now, mine, rivalAmount));
        list.removeIf(s -> now - s.t() > KEEP_MS);
        if (list.size() > 3000) list.subList(0, list.size() - 3000).clear();
        dirty = true;
    }

    private static volatile boolean dirty = false;

    /**
     * Writes the history file if something changed. Called once after an update (background thread) instead of after
     * every single point, and the file is written without holding the lock the HUD needs every frame.
     */
    static void flush() {
        if (!dirty) return;
        String json;
        synchronized (RaceForecast.class) {
            dirty = false;
            json = GSON.toJson(history());
        }
        try {
            Files.writeString(FILE, json, StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    /** Deletes the stored points of these rivals on this board: their graph starts again from now. */
    static void reset(String board, java.util.Collection<String> rivals) {
        if (board == null || board.isEmpty()) return;
        synchronized (RaceForecast.class) {
            for (String r : rivals) if (r != null) history().remove(key(board, r));
            dirty = true;
        }
        COMPUTED.clear();
        flush();
    }

    /** A copy of all stored points for this race (oldest first). */
    static synchronized List<Sample> samples(String board, String rival) {
        if (board == null || board.isEmpty() || rival == null) return List.of();
        List<Sample> list = history().get(key(board, rival));
        return list == null ? List.of() : new ArrayList<>(list);
    }

    /** Speed per day by a straight line through the points (least squares). */
    private static double perDay(List<Sample> list, boolean mine) {
        int n = list.size();
        double t0 = list.get(0).t(), sx = 0, sy = 0, sxx = 0, sxy = 0;
        for (Sample s : list) {
            double x = (s.t() - t0) / 86_400_000.0, yv = mine ? s.mine() : s.rival();
            sx += x;
            sy += yv;
            sxx += x * x;
            sxy += x * yv;
        }
        double d = n * sxx - sx * sx;
        return d == 0 ? 0 : (n * sxy - sx * sy) / d;
    }

    private static final java.util.Map<String, Object[]> COMPUTED = new java.util.concurrent.ConcurrentHashMap<>();

    /** Same as {@link #computeNow}, but the HUD asks every frame: the result is reused for half a second. */
    static Result compute(String board, String rival, long mine, long rivalAmount, double daysLeft) {
        String k = board + "|" + rival + "|" + mine + "|" + rivalAmount + "|" + Math.round(daysLeft * 100);
        long now = System.currentTimeMillis();
        Object[] c = COMPUTED.get(k);
        if (c != null && now - (long) c[0] < 500) return (Result) c[1];
        Result r = computeNow(board, rival, mine, rivalAmount, daysLeft);
        if (COMPUTED.size() > 64) COMPUTED.clear();
        COMPUTED.put(k, new Object[]{now, r});
        return r;
    }

    static synchronized Result computeNow(String board, String rival, long mine, long rivalAmount, double daysLeft) {
        if (board == null || board.isEmpty() || mine < 0 || rivalAmount < 0) return new Result("Forecast: -", 0xFF9AA0AA, -1, -1);
        List<Sample> all = history().get(key(board, rival));
        long now = System.currentTimeMillis();
        List<Sample> list = new ArrayList<>();
        if (all != null) for (Sample s : all) if (now - s.t() <= WINDOW_MS) list.add(s);
        if (list.size() < 2 || list.get(list.size() - 1).t() - list.get(0).t() < MIN_SPAN_MS) {
            long have = list.size() < 2 ? 0 : list.get(list.size() - 1).t() - list.get(0).t();
            long left = Math.max(0, MIN_SPAN_MS - have);
            return new Result("Forecast: collecting data (~" + Math.max(1, left / 3_600_000L) + "h)", 0xFF9AA0AA, -1, -1);
        }
        // your speed is live: your current amount (live from the tracker) counts as the newest point, so the value
        // moves while you farm; the rival's speed only changes with the Elite data
        List<Sample> mineList = new ArrayList<>(list);
        if (now - mineList.get(mineList.size() - 1).t() > 1000) mineList.add(new Sample(now, mine, rivalAmount));
        else mineList.set(mineList.size() - 1, new Sample(now, mine, rivalAmount));
        double me = Math.max(0, perDay(mineList, true)), them = Math.max(0, perDay(list, false));
        long gap = rivalAmount - mine;
        if (gap > 0) { // behind
            double closing = me - them;
            if (closing <= 0) return new Result("Not catching up at this pace", 0xFFFF5555, me, them);
            double days = gap / closing;
            String when = date(days);
            if (days <= daysLeft) return new Result("Overtake in " + fmtDays(days) + " (" + when + ")", 0xFF55FF55, me, them);
            return new Result("Overtake in " + fmtDays(days) + " - after deadline", 0xFFFFAA33, me, them);
        }
        // ahead
        double closing = them - me;
        if (closing <= 0) return new Result("Your lead grows", 0xFF55FF55, me, them);
        double days = -gap / closing;
        if (days <= daysLeft) return new Result("Rival catches you in " + fmtDays(days), 0xFFFF5555, me, them);
        return new Result("Lead holds until the deadline", 0xFFFFAA33, me, them);
    }

    private static String fmtDays(double days) {
        if (days < 1) return Math.max(1, Math.round(days * 24)) + "h";
        return days < 10 ? String.format(Locale.US, "%.1f d", days) : Math.round(days) + " d";
    }

    private static String date(double days) {
        return LocalDate.now().plusDays((long) Math.ceil(days)).format(DATE);
    }
}
