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
    private static final int ME = 0xFF55FF55, RIVAL = 0xFFFF5555, ACCENT = 0xFFB060FF;
    private static final long[] RANGES = {24L * 3600_000, 7L * 24 * 3600_000, 30L * 24 * 3600_000};
    private static final String[] RANGE_NAMES = {"24H", "7D", "30D"};
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd.MM.").withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("dd.MM. HH:mm").withZone(ZoneId.systemDefault());

    private final Screen parent;
    private int range = 1;
    // layout of the plot (set while drawing, used for the buttons)
    private int px1, py1, px2, py2;
    private final int[] buttonX = new int[3];
    private int buttonY;

    public RaceGraphScreen(Screen parent) {
        super(Component.literal("Race history"));
        this.parent = parent;
    }

    private static String num(long v) {
        return NumberFormat.getIntegerInstance(Locale.US).format(v);
    }

    private static String shortNum(double v) {
        double a = Math.abs(v);
        if (a >= 1e9) return String.format(Locale.US, "%.2fB", v / 1e9);
        if (a >= 1e6) return String.format(Locale.US, "%.2fM", v / 1e6);
        if (a >= 1e4) return String.format(Locale.US, "%.1fk", v / 1e3);
        return String.valueOf(Math.round(v));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        Font font = this.font;
        int w = Math.min(this.width - 30, 520), h = Math.min(this.height - 30, 300);
        int x = (this.width - w) / 2, y = (this.height - h) / 2;
        TrackerHud.rrect(g, x, y, x + w, y + h, 0xF00E0E14);
        TrackerHud.border(g, x, y, x + w, y + h, 0x99B060FF);
        GlowBorder.decorate(g, x, y, w, h, "race");

        CollectionRace.View view = CollectionRace.view();
        String title = view != null ? view.title() : RaceConfig.collection;
        String rival = view != null ? view.rivalName() : RaceConfig.rival;
        Logo.crystal(g, x + 8, y + 7, 12);
        g.text(font, Component.literal("RACE HISTORY  ").append(Component.literal(title.toUpperCase(Locale.ROOT))), x + 24, y + 9, 0xFFFFFFFF, true);

        // range buttons
        buttonY = y + 6;
        int bx = x + w - 8;
        for (int i = RANGE_NAMES.length - 1; i >= 0; i--) {
            int bw = font.width(RANGE_NAMES[i]) + 10;
            bx -= bw;
            buttonX[i] = bx;
            boolean active = i == range, hover = mouseX >= bx && mouseX < bx + bw && mouseY >= buttonY && mouseY < buttonY + 13;
            TrackerHud.rrect(g, bx, buttonY, bx + bw, buttonY + 13, active ? 0x80B060FF : hover ? 0x30FFFFFF : 0x18FFFFFF);
            g.text(font, RANGE_NAMES[i], bx + 5, buttonY + 3, active ? 0xFFFFFFFF : 0xFFB8BEC8, false);
            bx -= 3;
        }

        // plot area
        px1 = x + 50;
        py1 = y + 30;
        px2 = x + w - 12;
        py2 = y + h - 34;
        TrackerHud.rect(g, px1, py1, px2, py2, 0x14FFFFFF);

        List<RaceForecast.Sample> all = RaceForecast.samples(view != null ? view.boardId() : "", rival);
        long now = System.currentTimeMillis();
        long span = RANGES[range];
        long tStart = now - span, tEnd = now + span / 4; // a quarter into the future for the projection
        List<RaceForecast.Sample> pts = new ArrayList<>();
        RaceForecast.Sample before = null;
        for (RaceForecast.Sample s : all) {
            if (s.t() < tStart) before = s;
            else pts.add(s);
        }
        if (before != null) pts.add(0, before); // so the line starts at the left edge
        // your newest point is live (from the tracker), so your line moves while you farm
        if (view != null && !view.boardId().isEmpty() && !pts.isEmpty()) {
            TrackedCollection tracked = CollectionTracker.bySlug(view.boardId());
            if (tracked != null && tracked.total() >= 0) {
                RaceForecast.Sample lastStored = pts.get(pts.size() - 1);
                if (now - lastStored.t() > 1000) pts.add(new RaceForecast.Sample(now, tracked.total(), lastStored.rival()));
            }
        }
        if (pts.size() < 2) {
            String msg = view == null ? "No race data yet." : "Not enough data yet: the history fills up with every race update.";
            g.text(font, msg, (px1 + px2 - font.width(msg)) / 2, (py1 + py2) / 2 - 4, 0xFF9AA0AA, false);
            footer(g, font, x, y, w, h, rival);
            return;
        }

        // projection from the forecast speeds
        double daysLeft = Math.max(0, (RaceConfig.deadlineDate().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() - now) / 86_400_000.0);
        RaceForecast.Sample last = pts.get(pts.size() - 1);
        RaceForecast.Result f = RaceForecast.compute(view != null ? view.boardId() : "", rival, last.mine(), last.rival(), daysLeft);
        boolean project = f.myPerDay() >= 0;

        // value range
        double min = Double.MAX_VALUE, max = -Double.MAX_VALUE;
        for (RaceForecast.Sample s : pts) {
            min = Math.min(min, Math.min(s.mine(), s.rival()));
            max = Math.max(max, Math.max(s.mine(), s.rival()));
        }
        if (project) {
            double days = (tEnd - last.t()) / 86_400_000.0;
            max = Math.max(max, Math.max(last.mine() + f.myPerDay() * days, last.rival() + f.rivalPerDay() * days));
        }
        double pad = Math.max(1, (max - min) * 0.08);
        min -= pad;
        max += pad;

        // grid and value labels
        for (int i = 0; i <= 4; i++) {
            int gy = py2 - (py2 - py1) * i / 4;
            TrackerHud.rect(g, px1, gy, px2, gy + 1, 0x14FFFFFF);
            String label = shortNum(min + (max - min) * i / 4);
            g.text(font, label, px1 - 4 - font.width(label), gy - 4, 0xFF7A8090, false);
        }
        // time labels
        for (int i = 0; i <= 4; i++) {
            long t = tStart + (now - tStart) * i / 4;
            int gx = xOf(t, tStart, tEnd);
            TrackerHud.rect(g, gx, py1, gx + 1, py2, 0x10FFFFFF);
            String label = (range == 0 ? HOUR : DAY).format(Instant.ofEpochMilli(t));
            g.text(font, label, gx - font.width(label) / 2, py2 + 4, 0xFF7A8090, false);
        }
        // "now" line
        int nowX = xOf(now, tStart, tEnd);
        TrackerHud.rect(g, nowX, py1, nowX + 1, py2, 0x55B060FF);
        g.text(font, "now", nowX - font.width("now") / 2, py1 - 9, 0xFFB060FF, false);

        // the lines: one column after another, with the gap between them shaded
        int prevMe = -1, prevRi = -1;
        for (int cx = px1; cx < nowX; cx++) {
            long t = tOf(cx, tStart, tEnd);
            double[] v = valueAt(pts, t);
            if (v == null) continue;
            int ym = yOf(v[0], min, max), yr = yOf(v[1], min, max);
            int top = Math.min(ym, yr), bottom = Math.max(ym, yr);
            if (bottom - top > 1) TrackerHud.rect(g, cx, top, cx + 1, bottom, v[0] >= v[1] ? 0x2255FF55 : 0x22FF5555);
            line(g, cx, prevMe, ym, ME);
            line(g, cx, prevRi, yr, RIVAL);
            prevMe = ym;
            prevRi = yr;
        }

        // projection (dotted)
        if (project) {
            for (int cx = nowX; cx < px2; cx++) {
                if ((cx / 3) % 2 == 1) continue;
                double days = (tOf(cx, tStart, tEnd) - last.t()) / 86_400_000.0;
                int ym = yOf(last.mine() + f.myPerDay() * days, min, max), yr = yOf(last.rival() + f.rivalPerDay() * days, min, max);
                TrackerHud.rect(g, cx, ym, cx + 1, ym + 1, 0x9955FF55);
                TrackerHud.rect(g, cx, yr, cx + 1, yr + 1, 0x99FF5555);
            }
        }

        // overtakes
        for (int i = 1; i < pts.size(); i++) {
            RaceForecast.Sample a = pts.get(i - 1), b = pts.get(i);
            long da = a.mine() - a.rival(), db = b.mine() - b.rival();
            if (da == 0 || db == 0 || (da > 0) == (db > 0)) continue;
            double k = da / (double) (da - db);
            long t = a.t() + Math.round((b.t() - a.t()) * k);
            if (t < tStart) continue;
            int mx = xOf(t, tStart, tEnd), my = yOf(a.mine() + (b.mine() - a.mine()) * k, min, max);
            TrackerHud.rect(g, mx - 2, my - 2, mx + 3, my + 3, 0xFFFFD040);
            String label = db > 0 ? "overtaken!" : "lost the lead";
            g.text(font, label, mx - font.width(label) / 2, my - 12, 0xFFFFD040, true);
        }

        // hover: exact values
        if (mouseX >= px1 && mouseX < nowX && mouseY >= py1 && mouseY < py2) {
            long t = tOf(mouseX, tStart, tEnd);
            double[] v = valueAt(pts, t);
            if (v != null) {
                TrackerHud.rect(g, mouseX, py1, mouseX + 1, py2, 0x66FFFFFF);
                List<String> lines = List.of(FULL.format(Instant.ofEpochMilli(t)), "You: " + num(Math.round(v[0])),
                        rival + ": " + num(Math.round(v[1])), "Gap: " + num(Math.round(v[1] - v[0])));
                int tw = 0;
                for (String l : lines) tw = Math.max(tw, font.width(l));
                int tx = mouseX + 8 + tw + 8 > px2 ? mouseX - tw - 16 : mouseX + 8, ty = mouseY - 10;
                TrackerHud.rrect(g, tx, ty, tx + tw + 8, ty + lines.size() * 10 + 6, 0xF0141018);
                TrackerHud.border(g, tx, ty, tx + tw + 8, ty + lines.size() * 10 + 6, ACCENT);
                int[] colors = {0xFFFFFFFF, ME, RIVAL, 0xFFFFFF55};
                for (int i = 0; i < lines.size(); i++) g.text(font, lines.get(i), tx + 4, ty + 4 + i * 10, colors[i], false);
            }
        }
        footer(g, font, x, y, w, h, rival);
        g.text(font, f.text(), px2 - font.width(f.text()), y + h - 14, f.color(), false);
    }

    private void footer(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, String rival) {
        int fy = y + h - 14;
        TrackerHud.rect(g, x + 12, fy + 3, x + 22, fy + 5, ME);
        g.text(font, "You", x + 26, fy, 0xFFB8BEC8, false);
        int rx = x + 26 + font.width("You") + 12;
        TrackerHud.rect(g, rx, fy + 3, rx + 10, fy + 5, RIVAL);
        g.text(font, rival, rx + 14, fy, 0xFFB8BEC8, false);
    }

    private static void line(GuiGraphicsExtractor g, int cx, int prev, int y, int color) {
        int a = prev < 0 ? y : prev;
        int top = Math.min(a, y), bottom = Math.max(a, y);
        TrackerHud.rect(g, cx, top, cx + 1, bottom + 2, color);
    }

    /** Your value and the rival's at time t (straight between two points), or null outside the data. */
    private static double[] valueAt(List<RaceForecast.Sample> pts, long t) {
        if (t < pts.get(0).t()) return null;
        for (int i = 1; i < pts.size(); i++) {
            RaceForecast.Sample a = pts.get(i - 1), b = pts.get(i);
            if (t <= b.t()) {
                double k = b.t() == a.t() ? 1 : (t - a.t()) / (double) (b.t() - a.t());
                return new double[]{a.mine() + (b.mine() - a.mine()) * k, a.rival() + (b.rival() - a.rival()) * k};
            }
        }
        RaceForecast.Sample last = pts.get(pts.size() - 1);
        return new double[]{last.mine(), last.rival()};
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

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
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
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }
}
