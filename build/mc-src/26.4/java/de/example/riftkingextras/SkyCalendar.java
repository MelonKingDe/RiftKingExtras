package de.example.riftkingextras;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * SkyBlock calendar: today's SkyBlock date and time, and countdowns to the next events (Spooky Festival, Traveling
 * Zoo, Season of Jerry, New Year, Cult of the Fallen Star, Dark Auction, Jacob's Contest, mayor election). /mc calendar;
 * optional reminders a few minutes before the big festivals.
 */
public final class SkyCalendar {
    private SkyCalendar() {}

    private static final long YEAR_ZERO = 1560275700000L;   // start of SkyBlock year 1
    private static final long DAY = 20 * 60_000L;           // one SkyBlock day = 20 real minutes
    private static final long MONTH = 31 * DAY;
    private static final long YEAR = 12 * MONTH;
    static final String[] MONTHS = {"Early Spring", "Spring", "Late Spring", "Early Summer", "Summer", "Late Summer",
            "Early Autumn", "Autumn", "Late Autumn", "Early Winter", "Winter", "Late Winter"};

    record Event(String name, long start, long end, int color) {}

    static int year(long t) {
        return (int) ((t - YEAR_ZERO) / YEAR) + 1;
    }

    static String date(long t) {
        long in = (t - YEAR_ZERO) % YEAR;
        int month = (int) (in / MONTH), day = (int) ((in % MONTH) / DAY) + 1;
        long dayMs = (in % MONTH) % DAY;
        int minutes = (int) (dayMs * 24 * 60 / DAY);
        String suffix = day % 10 == 1 && day != 11 ? "st" : day % 10 == 2 && day != 12 ? "nd" : day % 10 == 3 && day != 13 ? "rd" : "th";
        return MONTHS[month] + " " + day + suffix + ", Year " + year(t) + "  " + String.format(Locale.ROOT, "%02d:%02d", minutes / 60, (minutes % 60) / 10 * 10);
    }

    /** Real time of a SkyBlock date (month 0..11, day 1..31) in the year containing t, or the next year if passed. */
    private static long at(long t, int month, int day, int hour) {
        long yearStart = YEAR_ZERO + (long) (year(t) - 1) * YEAR;
        long when = yearStart + month * MONTH + (day - 1) * DAY + hour * DAY / 24;
        return when;
    }

    private static void yearly(List<Event> out, long now, String name, int month, int dayFrom, int dayTo, int color) {
        for (int k = 0; k < 2; k++) {
            long s = at(now, month, dayFrom, 0) + k * YEAR, e = at(now, month, dayTo, 0) + DAY + k * YEAR;
            if (e > now) {
                out.add(new Event(name, s, e, color));
                return;
            }
        }
    }

    static List<Event> upcoming(long now) {
        List<Event> out = new ArrayList<>();
        yearly(out, now, "Traveling Zoo", 3, 1, 3, 0xFF55FF55);
        yearly(out, now, "Spooky Festival", 7, 29, 31, 0xFFFFAA00);
        yearly(out, now, "Traveling Zoo (Winter)", 9, 1, 3, 0xFF55FF55);
        yearly(out, now, "Season of Jerry", 11, 24, 26, 0xFF55FFFF);
        yearly(out, now, "New Year Celebration", 11, 29, 31, 0xFFFF55FF);
        yearly(out, now, "Mayor election closes", 2, 27, 27, 0xFFFFFF55);
        // Cult of the Fallen Star: the 7th, 14th, 21st and 28th of every month, from midnight to 6am SkyBlock time
        long monthStart = YEAR_ZERO + ((now - YEAR_ZERO) / MONTH) * MONTH;
        outer:
        for (int m = 0; m < 2; m++) {
            for (int d : new int[]{7, 14, 21, 28}) {
                long s = monthStart + m * MONTH + (d - 1) * DAY, e = s + DAY / 4;
                if (e > now) {
                    out.add(new Event("Cult of the Fallen Star", s, e, 0xFFAA00AA));
                    break outer;
                }
            }
        }
        // hourly real-time events
        long hour = 3_600_000L;
        long base = now - now % hour;
        long da = base + 55 * 60_000L;
        if (da + 5 * 60_000L <= now) da += hour;
        out.add(new Event("Dark Auction", da, da + 5 * 60_000L, 0xFFAA00AA));
        long jc = base + 15 * 60_000L;
        if (jc + 20 * 60_000L <= now) jc += hour;
        out.add(new Event("Jacob's Contest", jc, jc + 20 * 60_000L, 0xFFFFAA00));
        out.sort(Comparator.comparingLong(Event::start));
        return out;
    }

    static String until(long ms) {
        long s = Math.max(0, ms / 1000);
        long d = s / 86400, h = (s % 86400) / 3600, m = (s % 3600) / 60;
        if (d > 0) return d + "d " + h + "h";
        if (h > 0) return h + "h " + m + "m";
        return m + "m " + (s % 60) + "s";
    }

    // ---- the current mayor and minister from the public Hypixel API

    private static volatile String mayor = "", minister = "";
    private static volatile List<String> perks = List.of();
    private static volatile long mayorLoaded = 0;

    static void loadMayor() {
        if (System.currentTimeMillis() - mayorLoaded < 10 * 60_000L) return;
        mayorLoaded = System.currentTimeMillis();
        Thread t = new Thread(() -> {
            try {
                var o = Stalker.get("https://api.hypixel.net/v2/resources/skyblock/election", false);
                var m = o.getAsJsonObject("mayor");
                mayor = m.get("name").getAsString();
                List<String> p = new ArrayList<>();
                for (var e : m.getAsJsonArray("perks")) p.add(e.getAsJsonObject().get("name").getAsString());
                perks = p;
                if (m.has("minister") && m.get("minister").isJsonObject()) {
                    var mi = m.getAsJsonObject("minister");
                    minister = mi.get("name").getAsString() + (mi.has("perk") ? " (" + mi.getAsJsonObject("perk").get("name").getAsString() + ")" : "");
                }
            } catch (Exception e) {
                mayorLoaded = 0;
            }
        }, "MelonClient mayor");
        t.setDaemon(true);
        t.start();
    }

    private static final java.util.Set<String> REMINDED = new java.util.HashSet<>();
    private static int ticks = 0;

    /** Reminders 5 minutes before the big festivals (not the hourly ones, they have their own). */
    static void tick() {
        if (!MiscConfig.festivalReminders || !SkyBlockState.onSkyBlock || ++ticks % 100 != 0) return;
        long now = System.currentTimeMillis();
        for (Event e : upcoming(now)) {
            if (e.name().equals("Dark Auction") || e.name().equals("Jacob's Contest")) continue;
            long left = e.start() - now;
            String key = e.name() + e.start();
            if (left > 0 && left < 5 * 60_000L && REMINDED.add(key)) {
                Titles.show("festival", e.name() + " in 5 minutes", e.color(), 3500, true);
                ChatOut.send(Component.literal("§a[Melon] §f" + e.name() + " §7starts in about 5 minutes."));
            }
        }
    }

    public static class CalendarScreen extends Screen {
        private final Screen parent;

        public CalendarScreen(Screen parent) {
            super(Component.literal("Calendar"));
            this.parent = parent;
        }

        @Override
        public void onClose() {
            this.minecraft.gui.setScreen(parent);
        }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float delta = g.partialTicks();
            super.extractBackground(g);
            Font font = this.font;
            long now = System.currentTimeMillis();
            List<Event> ev = upcoming(now);
            loadMayor();
            int extra = mayor.isEmpty() ? 0 : 30 + (minister.isEmpty() ? 0 : 10);
            int pw = Math.min(this.width - 20, 340), ph = 46 + ev.size() * 22 + extra;
            int px = (this.width - pw) / 2, py = (this.height - ph) / 2;
            int accent = Theme.accent();
            ClientSettingsScreen.fillRound(g, px, py, px + pw, py + ph, 8, 0xE005080A);
            ClientSettingsScreen.outlineRound(g, px, py, px + pw, py + ph, 8, 0x40FFFFFF);
            g.text(font, "SKYBLOCK CALENDAR", px + 12, py + 9, accent, false);
            Matrix3x2fStack pose = g.pose();
            pose.pushMatrix();
            pose.translate(px + 12, py + 22);
            pose.scale(1.2f, 1.2f);
            g.text(font, date(now), 0, 0, 0xFFFFFFFF, true);
            pose.popMatrix();
            int y = py + 42;
            for (Event e : ev) {
                boolean running = e.start() <= now;
                ClientSettingsScreen.fillRound(g, px + 10, y, px + pw - 10, y + 18, 4, running ? RkeColors.withAlpha(e.color(), 0x30) : 0x14FFFFFF);
                g.fill(px + 12, y + 3, px + 14, y + 15, e.color());
                g.text(font, e.name(), px + 20, y + 5, 0xFFFFFFFF, false);
                String right = running ? "now - ends in " + until(e.end() - now) : "in " + until(e.start() - now);
                g.text(font, right, px + pw - 16 - font.width(right), y + 5, running ? TrackerHud.GREEN : TrackerHud.LIGHT, false);
                y += 22;
            }
            if (!mayor.isEmpty()) {
                y += 4;
                g.text(font, "Mayor: ", px + 12, y, accent, false);
                g.text(font, mayor, px + 12 + font.width("Mayor: "), y, 0xFFFFFFFF, false);
                y += 10;
                g.text(font, font.plainSubstrByWidth(String.join(", ", perks), pw - 24), px + 12, y, TrackerHud.LIGHT, false);
                y += 10;
                if (!minister.isEmpty()) g.text(font, font.plainSubstrByWidth("Minister: " + minister, pw - 24), px + 12, y, TrackerHud.LIGHT, false);
            }
        }
    }
}
