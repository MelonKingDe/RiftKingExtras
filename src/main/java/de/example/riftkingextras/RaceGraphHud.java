package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2fStack;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The race graph as a small HUD: you (green) and the rivals of one page over 24 hours, 7 or 30 days, with the
 * forecast as dotted lines. Which page it shows: the one open in the graph screen, a fixed one, or all in turn.
 */
final class RaceGraphHud {
    private RaceGraphHud() {}

    private static final int W = 220, H = 112;
    private static final int ME = 0xFF55FF55;
    private static final long[] RANGES = {3600_000L, 24L * 3600_000, 7L * 24 * 3600_000, 30L * 24 * 3600_000};
    private static final String[] RANGE_NAMES = {"1H", "24H", "7D", "30D"};

    static int scaledWidth() { return (int) Math.ceil(W * RaceConfig.gscale); }
    static int scaledHeight() { return (int) Math.ceil(H * RaceConfig.gscale); }

    static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (!RaceConfig.graphHud || mc.player == null) return;
        if (HudEditScreen.previewing(mc, HudKind.RACE_GRAPH)) return;
        int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();
        draw(g, HudKind.RACE_GRAPH.clampX(sw, RaceConfig.gx), HudKind.RACE_GRAPH.clampY(sh, RaceConfig.gy));
    }

    static void draw(GuiGraphicsExtractor g, int x, int y) {
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(RaceConfig.gscale, RaceConfig.gscale);
        drawContent(g);
        pose.popMatrix();
    }

    // ------------------------------------------------------------------ data (rebuilt at most once a second)

    private record Series(String name, int color, List<long[]> pts) {}

    private record Data(String title, String boardId, List<long[]> mine, List<Series> rivals, double myPerDay, double[] rivalPerDay,
                        long built, int page, int range) {}

    private static Data cache;

    private static int currentPage(int pages) {
        if (RaceConfig.graphCycle > 0 && pages > 1) return (int) ((System.currentTimeMillis() / 1000 / RaceConfig.graphCycle) % pages);
        int p = RaceConfig.graphPage < 0 ? RaceGraphScreen.page : RaceConfig.graphPage;
        return Math.max(0, Math.min(p, pages - 1));
    }

    private static Data data(int page, int range) {
        long now = System.currentTimeMillis();
        Data c = cache;
        if (c != null && c.page == page && c.range == range && now - c.built < 1000) return c;
        List<String[]> pages = RaceTracks.pages();
        String[] pg = pages.get(page);
        RaceTracks.PageView pv = RaceTracks.view(pg[0], pg[1]);
        CollectionRace.View main = page == 0 ? CollectionRace.view() : null;
        String title = pv != null ? pv.title() : main != null ? main.title() : pg[0];
        String boardId = pv != null ? pv.boardId() : main != null ? main.boardId() : "";
        List<String> names = new ArrayList<>();
        if (pv != null) for (RaceTracks.Rival r : pv.rivals()) names.add(r.name());
        if (names.isEmpty() && main != null) names.add(main.rivalName());

        long tStart = now - RANGES[range];
        List<long[]> mine = new ArrayList<>();
        List<Series> rivals = new ArrayList<>();
        for (int i = 0; i < names.size(); i++) {
            List<RaceForecast.Sample> all = RaceForecast.samples(boardId, names.get(i));
            List<long[]> m = RaceGraphScreen.window(all, tStart, true);
            if (m.size() > mine.size()) mine = m;
            rivals.add(new Series(names.get(i), RaceGraphScreen.RIVAL_COLORS[i % RaceGraphScreen.RIVAL_COLORS.length],
                    RaceGraphScreen.window(all, tStart, false)));
        }
        double daysLeft = Math.max(0, (RaceConfig.deadlineDate().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() - now) / 86_400_000.0);
        double myPerDay = -1;
        double[] rivalPerDay = new double[rivals.size()];
        long lastMine = mine.isEmpty() ? 0 : mine.get(mine.size() - 1)[1];
        for (int i = 0; i < rivals.size(); i++) {
            List<long[]> rp = rivals.get(i).pts;
            RaceForecast.Result f = RaceForecast.compute(boardId, rivals.get(i).name, lastMine, rp.isEmpty() ? 0 : rp.get(rp.size() - 1)[1], daysLeft);
            if (f.myPerDay() >= 0) myPerDay = f.myPerDay();
            rivalPerDay[i] = f.rivalPerDay();
        }
        Data d = new Data(title, boardId, mine, rivals, myPerDay, rivalPerDay, now, page, range);
        cache = d;
        return d;
    }

    // ------------------------------------------------------------------ drawing

    private static void small(GuiGraphicsExtractor g, Font font, String text, float x, float y, int color) {
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(0.75f, 0.75f);
        g.text(font, text, 0, 0, color, false);
        pose.popMatrix();
    }

    private static void drawContent(GuiGraphicsExtractor g) {
        Font font = Minecraft.getInstance().font;
        TrackerHud.rrect(g, 0, 0, W, H, 0xD00E0E14);
        TrackerHud.border(g, 0, 0, W, H, Theme.tint(0x99B060FF));
        GlowBorder.decorate(g, 0, 0, W, H, "race");

        List<String[]> pages = RaceTracks.pages();
        int page = currentPage(pages.size());
        int range = Math.max(0, Math.min(3, RaceConfig.graphRange));
        Data d = data(page, range);

        String head = "RACE  " + d.title.toUpperCase(Locale.ROOT);
        g.text(font, font.plainSubstrByWidth(head, W - 60), 5, 4, 0xFFFFFFFF, false);
        String right = (pages.size() > 1 ? (page + 1) + "/" + pages.size() + "  " : "") + RANGE_NAMES[range];
        small(g, font, right, W - 5 - font.width(right) * 0.75f, 5, 0xFFB8BEC8);

        int px1 = 30, py1 = 16, px2 = W - 6, py2 = H - 16;
        TrackerHud.rect(g, px1, py1, px2, py2, 0x10FFFFFF);

        long now = System.currentTimeMillis();
        long tStart = now - RANGES[range], tEnd = now + RANGES[range] / 4;
        List<long[]> mine = new ArrayList<>(d.mine);
        if (!d.boardId.isEmpty() && !mine.isEmpty()) {
            TrackedCollection tracked = CollectionTracker.bySlug(d.boardId);
            if (tracked != null && tracked.total() >= 0 && now - mine.get(mine.size() - 1)[0] > 1000) mine.add(new long[]{now, tracked.total()});
        }
        if (mine.size() < 2 || d.rivals.isEmpty()) {
            String msg = "Collecting data...";
            small(g, font, msg, (px1 + px2 - font.width(msg) * 0.75f) / 2, (py1 + py2) / 2f - 3, 0xFF9AA0AA);
            return;
        }
        long[] lastMe = mine.get(mine.size() - 1);
        boolean project = d.myPerDay >= 0;

        double min = Double.MAX_VALUE, max = -Double.MAX_VALUE;
        for (long[] p : mine) { min = Math.min(min, p[1]); max = Math.max(max, p[1]); }
        for (Series s : d.rivals) for (long[] p : s.pts) { min = Math.min(min, p[1]); max = Math.max(max, p[1]); }
        if (project) {
            double days = (tEnd - lastMe[0]) / 86_400_000.0;
            max = Math.max(max, lastMe[1] + d.myPerDay * days);
            for (int i = 0; i < d.rivals.size(); i++) {
                List<long[]> rp = d.rivals.get(i).pts;
                if (!rp.isEmpty() && d.rivalPerDay[i] >= 0) max = Math.max(max, rp.get(rp.size() - 1)[1] + d.rivalPerDay[i] * (tEnd - rp.get(rp.size() - 1)[0]) / 86_400_000.0);
            }
        }
        double pad = Math.max(1, (max - min) * 0.08);
        min -= pad;
        max += pad;

        small(g, font, RaceGraphScreen.shortNum(max), 2, py1, 0xFF7A8090);
        small(g, font, RaceGraphScreen.shortNum(min), 2, py2 - 6, 0xFF7A8090);

        int nowX = px1 + (int) Math.round((px2 - px1) * (now - tStart) / (double) (tEnd - tStart));
        TrackerHud.rect(g, nowX, py1, nowX + 1, py2, Theme.tint(0x55B060FF));

        int[] prevR = new int[d.rivals.size()];
        java.util.Arrays.fill(prevR, -1);
        int prevMe = -1;
        for (int cx = px1; cx < nowX; cx++) {
            long t = tStart + Math.round((tEnd - tStart) * (cx - px1) / (double) (px2 - px1));
            for (int i = 0; i < d.rivals.size(); i++) {
                double vr = RaceGraphScreen.valueAt(d.rivals.get(i).pts, t);
                if (Double.isNaN(vr)) continue;
                int yr = yOf(vr, min, max, py1, py2);
                line(g, cx, prevR[i], yr, d.rivals.get(i).color);
                prevR[i] = yr;
            }
            double vm = RaceGraphScreen.valueAt(mine, t);
            if (!Double.isNaN(vm)) {
                int ym = yOf(vm, min, max, py1, py2);
                line(g, cx, prevMe, ym, ME);
                prevMe = ym;
            }
        }
        if (project) {
            for (int cx = nowX; cx < px2; cx += 3) {
                long t = tStart + Math.round((tEnd - tStart) * (cx - px1) / (double) (px2 - px1));
                int ym = yOf(lastMe[1] + d.myPerDay * (t - lastMe[0]) / 86_400_000.0, min, max, py1, py2);
                TrackerHud.rect(g, cx, ym - 1, cx + 2, ym + 1, 0x9955FF55);
                for (int i = 0; i < d.rivals.size(); i++) {
                    List<long[]> rp = d.rivals.get(i).pts;
                    if (rp.isEmpty() || d.rivalPerDay[i] < 0) continue;
                    long[] rl = rp.get(rp.size() - 1);
                    int yr = yOf(rl[1] + d.rivalPerDay[i] * (t - rl[0]) / 86_400_000.0, min, max, py1, py2);
                    TrackerHud.rect(g, cx, yr - 1, cx + 2, yr + 1, (d.rivals.get(i).color & 0xFFFFFF) | 0x99000000);
                }
            }
        }

        // legend
        float lx = 5;
        int ly = H - 11;
        TrackerHud.rect(g, (int) lx, ly + 2, (int) lx + 6, ly + 4, ME);
        small(g, font, "You", lx + 8, ly, 0xFFB8BEC8);
        lx += 8 + font.width("You") * 0.75f + 6;
        for (Series s : d.rivals) {
            if (lx > W - 20) break;
            TrackerHud.rect(g, (int) lx, ly + 2, (int) lx + 6, ly + 4, s.color);
            small(g, font, s.name, lx + 8, ly, 0xFFB8BEC8);
            lx += 8 + font.width(s.name) * 0.75f + 6;
        }
    }

    private static int yOf(double v, double min, double max, int py1, int py2) {
        return py2 - (int) Math.round((py2 - py1) * (v - min) / (max - min));
    }

    /** One column of a line, 2 px thick (easier to see in a small HUD). */
    private static void line(GuiGraphicsExtractor g, int cx, int prev, int y, int color) {
        int a = prev < 0 ? y : prev;
        TrackerHud.rect(g, cx, Math.min(a, y) - 1, cx + 1, Math.max(a, y) + 1, color);
    }
}
