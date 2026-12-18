package de.example.riftkingextras;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.text.NumberFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The race history as a graph: your line (green) and the rival's (red) over time, the gap between them shaded,
 * the points where one overtook the other marked, and (dotted) where both are heading at the current speed.
 * Hover for the exact values; 24H / 7D / 30D at the top right.
 */
public class RaceGraphScreen extends Screen {
    private static final int ME = 0xFF55FF55, ACCENT = 0xFFB060FF;
    private static final long[] RANGES = {3600_000L, 24L * 3600_000, 7L * 24 * 3600_000, 30L * 24 * 3600_000};
    private static final String[] RANGE_NAMES = {"1H", "24H", "7D", "30D"};
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd.MM.").withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("dd.MM. HH:mm").withZone(ZoneId.systemDefault());

    private final Screen parent;
    private int range = 2;
    // layout of the plot (set while drawing, used for the buttons)
    private int px1, py1, px2, py2;
    private final int[] buttonX = new int[4];
    private int buttonY;

    public RaceGraphScreen(Screen parent) {
        super(Component.literal("Race history"));
        this.parent = parent;
    }

    private static String num(long v) {
        return NumberFormat.getIntegerInstance(Locale.US).format(v);
    }

    static String shortNum(double v) {
        double a = Math.abs(v);
        if (a >= 1e9) return String.format(Locale.US, "%.2fB", v / 1e9);
        if (a >= 1e6) return String.format(Locale.US, "%.2fM", v / 1e6);
        if (a >= 1e4) return String.format(Locale.US, "%.1fk", v / 1e3);
        return String.valueOf(Math.round(v));
    }

    static final int[] RIVAL_COLORS = {0xFFFF5555, 0xFFFFAA33, 0xFF55DDFF, 0xFFFF66CC, 0xFFFFFF55, 0xFFAA88FF};
    static int page = 0;
    /** Header buttons of the last frame. */
    private final List<int[]> navHits = new ArrayList<>(); // x, y, w, h, action (0 prev, 1 next, 2 add, 3 edit, 4 reset)
    /** Board and rivals of the page on screen (for Reset). */
    private String shownBoard = "";
    private final List<String> shownRivals = new ArrayList<>();
    /** Reset asks once: a second click within 3 seconds on the same page resets it. */
    private long resetArmedUntil = 0;
    private int resetArmedPage = -1;

    /** One line of the graph: (time, value) points. */
    private record Series(String name, int color, List<long[]> pts) {}

    static double valueAt(List<long[]> pts, long t) {
        if (pts.isEmpty() || t < pts.get(0)[0]) return Double.NaN;
        for (int i = 1; i < pts.size(); i++) {
            long[] a = pts.get(i - 1), b = pts.get(i);
            if (t <= b[0]) {
                double k = b[0] == a[0] ? 1 : (t - a[0]) / (double) (b[0] - a[0]);
                return a[1] + (b[1] - a[1]) * k;
            }
        }
        return pts.get(pts.size() - 1)[1];
    }

    static List<long[]> window(List<RaceForecast.Sample> all, long tStart, boolean mine) {
        List<long[]> out = new ArrayList<>();
        long[] before = null;
        for (RaceForecast.Sample s : all) {
            long[] p = {s.t(), mine ? s.mine() : s.rival()};
            if (s.t() < tStart) before = p;
            else out.add(p);
        }
        if (before != null) out.add(0, before);
        return out;
    }

    private void navButton(GuiGraphicsExtractor g, Font font, int x, int y, String text, int action, int mouseX, int mouseY) {
        int bw = font.width(text) + 10;
        boolean hover = mouseX >= x && mouseX < x + bw && mouseY >= y && mouseY < y + 13;
        TrackerHud.rrect(g, x, y, x + bw, y + 13, hover ? Theme.tint(0x50B060FF) : 0x18FFFFFF);
        g.text(font, text, x + 5, y + 3, hover ? 0xFFFFFFFF : 0xFFB8BEC8, false);
        navHits.add(new int[]{x, y, bw, 13, action});
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) { int mouseX = g.mouseX(); int mouseY = g.mouseY(); float delta = g.partialTicks();
        super.extractRenderState(g);
        Font font = this.font;
        navHits.clear();
        int w = Math.min(this.width - 30, 560), h = Math.min(this.height - 30, 310);
        int x = (this.width - w) / 2, y = (this.height - h) / 2;
        TrackerHud.rrect(g, x, y, x + w, y + h, 0xF00E0E14);
        TrackerHud.border(g, x, y, x + w, y + h, Theme.tint(0x99B060FF));
        GlowBorder.decorate(g, x, y, w, h, "race");

        List<String[]> pages = RaceTracks.pages();
        page = Math.max(0, Math.min(page, pages.size() - 1));
        String[] pg = pages.get(page);
        RaceTracks.PageView pv = RaceTracks.view(pg[0], pg[1]);
        CollectionRace.View main = page == 0 ? CollectionRace.view() : null;
        String title = pv != null ? pv.title() : main != null ? main.title() : pg[0];
        String boardId = pv != null ? pv.boardId() : main != null ? main.boardId() : "";

        Logo.crystal(g, x + 8, y + 7, 12);
        g.text(font, Component.literal("RACE  ").append(Component.literal(title.toUpperCase(Locale.ROOT))), x + 24, y + 9, 0xFFFFFFFF, true);

        // page navigation: < 1/3 >  + Edit
        int nx = x + 24 + font.width("RACE  " + title.toUpperCase(Locale.ROOT)) + 10;
        navButton(g, font, nx, y + 6, "<", 0, mouseX, mouseY);
        nx += font.width("<") + 13;
        String pageText = (page + 1) + "/" + pages.size();
        g.text(font, pageText, nx, y + 9, 0xFFB8BEC8, false);
        nx += font.width(pageText) + 3;
        navButton(g, font, nx, y + 6, ">", 1, mouseX, mouseY);
        nx += font.width(">") + 13;
        navButton(g, font, nx, y + 6, "+", 2, mouseX, mouseY);
        nx += font.width("+") + 13;
        navButton(g, font, nx, y + 6, "Edit", 3, mouseX, mouseY);
        nx += font.width("Edit") + 13;
        boolean armed = resetArmedPage == page && System.currentTimeMillis() < resetArmedUntil;
        navButton(g, font, nx, y + 6, armed ? "Sure? Click again" : "Reset", 4, mouseX, mouseY);
        if (armed) TrackerHud.border(g, nx, y + 6, nx + font.width("Sure? Click again") + 10, y + 19, 0xFFFF5555);

        // range buttons
        buttonY = y + 6;
        int bx = x + w - 8;
        for (int i = RANGE_NAMES.length - 1; i >= 0; i--) {
            int bw = font.width(RANGE_NAMES[i]) + 10;
            bx -= bw;
            buttonX[i] = bx;
            boolean active = i == range, hover = mouseX >= bx && mouseX < bx + bw && mouseY >= buttonY && mouseY < buttonY + 13;
            TrackerHud.rrect(g, bx, buttonY, bx + bw, buttonY + 13, active ? Theme.tint(0x80B060FF) : hover ? 0x30FFFFFF : 0x18FFFFFF);
            g.text(font, RANGE_NAMES[i], bx + 5, buttonY + 3, active ? 0xFFFFFFFF : 0xFFB8BEC8, false);
            bx -= 3;
        }

        // plot area
        px1 = x + 50;
        py1 = y + 30;
        px2 = x + w - 12;
        py2 = y + h - 34;
        TrackerHud.rect(g, px1, py1, px2, py2, 0x14FFFFFF);

        long now = System.currentTimeMillis();
        long span = RANGES[range];
        long tStart = now - span, tEnd = now + span / 4; // a quarter into the future for the projection

        // the rivals of this page (names from the last update; on page 0 before the first update the HUD's rival)
        List<String> rivalNames = new ArrayList<>();
        if (pv != null) for (RaceTracks.Rival r : pv.rivals()) rivalNames.add(r.name());
        if (rivalNames.isEmpty() && main != null) rivalNames.add(main.rivalName());
        shownBoard = boardId;
        shownRivals.clear();
        shownRivals.addAll(rivalNames);

        List<Series> rivals = new ArrayList<>();
        List<long[]> mine = new ArrayList<>();
        for (int i = 0; i < rivalNames.size(); i++) {
            List<RaceForecast.Sample> all = RaceForecast.samples(boardId, rivalNames.get(i));
            List<long[]> m = window(all, tStart, true); // your amount is stored with every rival: take the fullest
            if (m.size() > mine.size()) mine = m;
            rivals.add(new Series(rivalNames.get(i), RIVAL_COLORS[i % RIVAL_COLORS.length], window(all, tStart, false)));
        }
        // your newest point is live (from the tracker), so your line moves while you farm
        if (!boardId.isEmpty() && !mine.isEmpty()) {
            TrackedCollection tracked = CollectionTracker.bySlug(boardId);
            if (tracked != null && tracked.total() >= 0 && now - mine.get(mine.size() - 1)[0] > 1000) mine.add(new long[]{now, tracked.total()});
        }

        if (mine.size() < 2 || rivals.isEmpty()) {
            String msg = pv == null && main == null ? "No data yet: the first update comes within 5 minutes."
                    : pv != null && pv.error() != null ? "Error: " + pv.error()
                    : "Not enough data yet: the history fills up with every update (every 5 minutes).";
            g.text(font, msg, (px1 + px2 - font.width(msg)) / 2, (py1 + py2) / 2 - 4, 0xFF9AA0AA, false);
            footer(g, font, x, y, w, h, rivals);
            return;
        }

        double daysLeft = Math.max(0, (RaceConfig.deadlineDate().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() - now) / 86_400_000.0);
        long[] lastMe = mine.get(mine.size() - 1);
        double myPerDay = -1;
        double[] rivalPerDay = new double[rivals.size()];
        RaceForecast.Result firstResult = null;
        for (int i = 0; i < rivals.size(); i++) {
            List<long[]> rp = rivals.get(i).pts;
            long rLast = rp.isEmpty() ? 0 : rp.get(rp.size() - 1)[1];
            RaceForecast.Result f = RaceForecast.compute(boardId, rivals.get(i).name, lastMe[1], rLast, daysLeft);
            if (i == 0) firstResult = f;
            if (f.myPerDay() >= 0) myPerDay = f.myPerDay();
            rivalPerDay[i] = f.rivalPerDay();
        }
        boolean project = myPerDay >= 0;

        // value range
        double min = Double.MAX_VALUE, max = -Double.MAX_VALUE;
        for (long[] p : mine) { min = Math.min(min, p[1]); max = Math.max(max, p[1]); }
        for (Series s : rivals) for (long[] p : s.pts) { min = Math.min(min, p[1]); max = Math.max(max, p[1]); }
        if (project) {
            double days = (tEnd - lastMe[0]) / 86_400_000.0;
            max = Math.max(max, lastMe[1] + myPerDay * days);
            for (int i = 0; i < rivals.size(); i++) {
                List<long[]> rp = rivals.get(i).pts;
                if (!rp.isEmpty() && rivalPerDay[i] >= 0) max = Math.max(max, rp.get(rp.size() - 1)[1] + rivalPerDay[i] * (tEnd - rp.get(rp.size() - 1)[0]) / 86_400_000.0);
            }
        }
        if (min == Double.MAX_VALUE) { min = 0; max = 1; }
        double pad = Math.max(1, (max - min) * 0.08);
        min -= pad;
        max += pad;

        for (int i = 0; i <= 4; i++) {
            int gy = py2 - (py2 - py1) * i / 4;
            TrackerHud.rect(g, px1, gy, px2, gy + 1, 0x14FFFFFF);
            String label = shortNum(min + (max - min) * i / 4);
            g.text(font, label, px1 - 4 - font.width(label), gy - 4, 0xFF7A8090, false);
        }
        for (int i = 0; i <= 4; i++) {
            long t = tStart + (now - tStart) * i / 4;
            int gx = xOf(t, tStart, tEnd);
            TrackerHud.rect(g, gx, py1, gx + 1, py2, 0x10FFFFFF);
            String label = (range <= 1 ? HOUR : DAY).format(Instant.ofEpochMilli(t));
            g.text(font, label, gx - font.width(label) / 2, py2 + 4, 0xFF7A8090, false);
        }
        int nowX = xOf(now, tStart, tEnd);
        TrackerHud.rect(g, nowX, py1, nowX + 1, py2, Theme.tint(0x55B060FF));
        g.text(font, "now", nowX - font.width("now") / 2, py1 - 9, Theme.tint(0xFFB060FF), false);

        // lines; with one rival the gap between you two is shaded
        int prevMe = -1;
        int[] prevR = new int[rivals.size()];
        java.util.Arrays.fill(prevR, -1);
        for (int cx = px1; cx < nowX; cx++) {
            long t = tOf(cx, tStart, tEnd);
            double vm = valueAt(mine, t);
            int ym = Double.isNaN(vm) ? -1 : yOf(vm, min, max);
            for (int i = 0; i < rivals.size(); i++) {
                double vr = valueAt(rivals.get(i).pts, t);
                if (Double.isNaN(vr)) continue;
                int yr = yOf(vr, min, max);
                if (rivals.size() == 1 && ym >= 0) {
                    int top = Math.min(ym, yr), bottom = Math.max(ym, yr);
                    if (bottom - top > 1) TrackerHud.rect(g, cx, top, cx + 1, bottom, vm >= vr ? 0x2255FF55 : 0x22FF5555);
                }
                line(g, cx, prevR[i], yr, rivals.get(i).color);
                prevR[i] = yr;
            }
            if (ym >= 0) {
                line(g, cx, prevMe, ym, ME);
                prevMe = ym;
            }
        }

        if (project) {
            for (int cx = nowX; cx < px2; cx++) {
                if ((cx / 3) % 2 == 1) continue;
                long t = tOf(cx, tStart, tEnd);
                int ym = yOf(lastMe[1] + myPerDay * (t - lastMe[0]) / 86_400_000.0, min, max);
                TrackerHud.rect(g, cx, ym, cx + 1, ym + 1, 0x9955FF55);
                for (int i = 0; i < rivals.size(); i++) {
                    List<long[]> rp = rivals.get(i).pts;
                    if (rp.isEmpty() || rivalPerDay[i] < 0) continue;
                    long[] rl = rp.get(rp.size() - 1);
                    int yr = yOf(rl[1] + rivalPerDay[i] * (t - rl[0]) / 86_400_000.0, min, max);
                    TrackerHud.rect(g, cx, yr, cx + 1, yr + 1, (rivals.get(i).color & 0xFFFFFF) | 0x99000000);
                }
            }
        }

        // overtakes (you against each rival)
        for (Series s : rivals) {
            for (int i = 1; i < mine.size(); i++) {
                long[] a = mine.get(i - 1), b = mine.get(i);
                double ra = valueAt(s.pts, a[0]), rb = valueAt(s.pts, b[0]);
                if (Double.isNaN(ra) || Double.isNaN(rb)) continue;
                double da = a[1] - ra, db = b[1] - rb;
                if (da == 0 || db == 0 || (da > 0) == (db > 0)) continue;
                double k = da / (da - db);
                long t = a[0] + Math.round((b[0] - a[0]) * k);
                if (t < tStart) continue;
                int mx = xOf(t, tStart, tEnd), my = yOf(a[1] + (b[1] - a[1]) * k, min, max);
                TrackerHud.rect(g, mx - 2, my - 2, mx + 3, my + 3, 0xFFFFD040);
                String label = (db > 0 ? "passed " : "passed by ") + s.name;
                g.text(font, label, mx - font.width(label) / 2, my - 12, 0xFFFFD040, true);
            }
        }

        // hover: exact values
        if (mouseX >= px1 && mouseX < nowX && mouseY >= py1 && mouseY < py2) {
            long t = tOf(mouseX, tStart, tEnd);
            double vm = valueAt(mine, t);
            if (!Double.isNaN(vm)) {
                TrackerHud.rect(g, mouseX, py1, mouseX + 1, py2, 0x66FFFFFF);
                List<String> lines = new ArrayList<>();
                List<Integer> colors = new ArrayList<>();
                lines.add(FULL.format(Instant.ofEpochMilli(t)));
                colors.add(0xFFFFFFFF);
                lines.add("You: " + num(Math.round(vm)));
                colors.add(ME);
                for (Series s : rivals) {
                    double vr = valueAt(s.pts, t);
                    if (Double.isNaN(vr)) continue;
                    long gap = Math.round(vr - vm);
                    lines.add(s.name + ": " + num(Math.round(vr)) + "  (" + (gap > 0 ? "+" : "") + num(gap) + ")");
                    colors.add(s.color);
                }
                int tw = 0;
                for (String l : lines) tw = Math.max(tw, font.width(l));
                int tx = mouseX + 8 + tw + 8 > px2 ? mouseX - tw - 16 : mouseX + 8, ty = mouseY - 10;
                TrackerHud.rrect(g, tx, ty, tx + tw + 8, ty + lines.size() * 10 + 6, 0xF0141018);
                TrackerHud.border(g, tx, ty, tx + tw + 8, ty + lines.size() * 10 + 6, Theme.tint(ACCENT));
                for (int i = 0; i < lines.size(); i++) g.text(font, lines.get(i), tx + 4, ty + 4 + i * 10, colors.get(i), false);
            }
        }
        footer(g, font, x, y, w, h, rivals);
        if (firstResult != null && rivals.size() == 1) g.text(font, firstResult.text(), px2 - font.width(firstResult.text()), y + h - 14, firstResult.color(), false);
    }

    private void footer(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, List<Series> rivals) {
        int fy = y + h - 14;
        TrackerHud.rect(g, x + 12, fy + 3, x + 22, fy + 5, ME);
        g.text(font, "You", x + 26, fy, 0xFFB8BEC8, false);
        int rx = x + 26 + font.width("You") + 12;
        for (Series s : rivals) {
            TrackerHud.rect(g, rx, fy + 3, rx + 10, fy + 5, s.color);
            g.text(font, s.name, rx + 14, fy, 0xFFB8BEC8, false);
            rx += 14 + font.width(s.name) + 12;
        }
    }

    private static void line(GuiGraphicsExtractor g, int cx, int prev, int y, int color) {
        int a = prev < 0 ? y : prev;
        int top = Math.min(a, y), bottom = Math.max(a, y);
        TrackerHud.rect(g, cx, top, cx + 1, bottom + 2, color);
    }

    private int xOf(long t, long t0, long t1) {
        return px1 + (int) Math.round((px2 - px1) * (t - t0) / (double) (t1 - t0));
    }

    private long tOf(int x, long t0, long t1) {
        return t0 + Math.round((t1 - t0) * (x - px1) / (double) (px2 - px1));
    }

    private int yOf(double v, double min, double max) {
        return py2 - (int) Math.round((py2 - py1) * (v - min) / (max - min));
    }

    /** Reset of this page only: same collection, same rivals, the graph starts again from now. */
    private void resetClicked() {
        long now = System.currentTimeMillis();
        if (resetArmedPage != page || now >= resetArmedUntil) {
            resetArmedPage = page;
            resetArmedUntil = now + 3000;
            return;
        }
        resetArmedUntil = 0;
        if (shownBoard.isEmpty() || shownRivals.isEmpty()) return;
        RaceForecast.reset(shownBoard, shownRivals);
        // the first point of the new graph right away, from the last update
        List<String[]> pages = RaceTracks.pages();
        String[] pg = pages.get(Math.max(0, Math.min(page, pages.size() - 1)));
        RaceTracks.PageView pv = RaceTracks.view(pg[0], pg[1]);
        if (pv != null && pv.mine() >= 0) {
            for (RaceTracks.Rival r : pv.rivals()) RaceForecast.record(pv.boardId(), r.name(), pv.mine(), r.amount());
            RaceForecast.flush();
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (int[] b : navHits) {
            if (event.x() >= b[0] && event.x() < b[0] + b[2] && event.y() >= b[1] && event.y() < b[1] + b[3]) {
                int pages = RaceTracks.pages().size();
                switch (b[4]) {
                    case 0 -> page = (page - 1 + pages) % pages;
                    case 1 -> page = (page + 1) % pages;
                    case 2 -> this.minecraft.gui.setScreen(new RaceTrackPage(this, -1));
                    case 4 -> resetClicked();
                    default -> this.minecraft.gui.setScreen(page == 0 ? new RacePage(this) : new RaceTrackPage(this, page - 1));
                }
                return true;
            }
        }
        for (int i = 0; i < RANGE_NAMES.length; i++) {
            int bw = this.font.width(RANGE_NAMES[i]) + 10;
            if (event.x() >= buttonX[i] && event.x() < buttonX[i] + bw && event.y() >= buttonY && event.y() < buttonY + 13) {
                range = i;
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        int pages = RaceTracks.pages().size();
        if (event.key() == 263) { // left
            page = (page - 1 + pages) % pages;
            return true;
        }
        if (event.key() == 262) { // right
            page = (page + 1) % pages;
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }
}
