package de.example.riftkingextras;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** RKE Wrapped: your year as a story, slide by slide (click / Space / arrow keys, Esc to close). */
public class WrappedScreen extends Screen {
    private record Slide(String kicker, String big, String sub, List<String> list, int colorA, int colorB) {}
    private record Stat(String label, String value) {}

    private static final long SLIDE_MS = 8000;
    private final Screen parent;
    private final Wrapped.Year y;
    private final List<Slide> slides = new ArrayList<>();
    private final List<Stat> summary = new ArrayList<>();
    private int index = 0;
    private long slideStart = System.currentTimeMillis();

    public WrappedScreen(Screen parent) {
        super(Component.literal("RKE Wrapped"));
        this.parent = parent;
        Wrapped.save();
        this.y = Wrapped.load(Wrapped.storyYear());
        build();
    }

    private static String num(long v) {
        return NumberFormat.getIntegerInstance(Locale.US).format(v);
    }

    private static String hours(long ms) {
        long h = ms / 3_600_000L, m = ms / 60_000L % 60;
        return h > 0 ? h + "h " + m + "m" : m + "m";
    }

    private void build() {
        int P = 0xFF2A0F4A, M = 0xFF6A1FB0, K = 0xFFB040C0, B = 0xFF1A3A8A, G = 0xFF0E5A4A, R = 0xFF7A1530, O = 0xFF8A4A10;
        slides.add(new Slide("RIFTKING EXTRAS", "Wrapped " + y.year, "Your year in SkyBlock. Ready?", List.of(), P, M));

        long hoursPlayed = y.playMs / 3_600_000L;
        String compare = hoursPlayed >= 2 ? "That is about " + num(hoursPlayed / 2) + " movies back to back." : "Just getting started!";
        slides.add(new Slide("YOU PLAYED", hours(y.playMs), "on " + y.days.size() + " days in SkyBlock", List.of(compare), M, K));

        slides.add(new Slide("YOUR LONGEST SESSION", hours(y.longestSessionMs), "in one go. Respect. (Did you drink water?)", List.of(), B, P));

        Map<String, Long> areas = Wrapped.top(y.areaMs, 5);
        if (!areas.isEmpty()) {
            String fav = areas.keySet().iterator().next();
            long favMs = areas.get(fav);
            List<String> list = new ArrayList<>();
            int i = 1;
            for (var e : areas.entrySet()) list.add(i++ + ".  " + e.getKey() + "   " + hours(e.getValue()));
            slides.add(new Slide("YOUR FAVORITE PLACE", fav, hours(favMs) + " spent here", list, G, B));
        }
        if (y.riftMs > 0) {
            slides.add(new Slide("IN THE RIFT", hours(y.riftMs), "between the dimensions. True RiftKing.", List.of(), M, R));
        }

        Map<String, Integer> warps = Wrapped.top(y.warps, 5);
        if (!warps.isEmpty()) {
            int total = y.warps.values().stream().mapToInt(Integer::intValue).sum();
            String fav = warps.keySet().iterator().next();
            List<String> list = new ArrayList<>();
            for (var e : warps.entrySet()) list.add("/warp " + e.getKey() + "   " + num(e.getValue()) + "x");
            slides.add(new Slide("YOUR FAVORITE WARP", "/warp " + fav, num(warps.get(fav)) + " times  •  " + num(total) + " warps in total", list, O, R));
        }

        List<Map.Entry<String, Long>> gains = new ArrayList<>();
        for (var e : y.collectionNow.entrySet()) {
            long start = y.collectionStart.getOrDefault(e.getKey(), e.getValue());
            if (e.getValue() - start > 0) gains.add(Map.entry(e.getKey(), e.getValue() - start));
        }
        gains.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        if (!gains.isEmpty()) {
            var best = gains.get(0);
            String name = y.collectionNames.getOrDefault(best.getKey(), best.getKey());
            List<String> list = new ArrayList<>();
            for (int i = 0; i < Math.min(5, gains.size()); i++) {
                var g = gains.get(i);
                list.add("+" + num(g.getValue()) + "  " + y.collectionNames.getOrDefault(g.getKey(), g.getKey()));
            }
            slides.add(new Slide("YOU COLLECTED", "+" + num(best.getValue()), name, list, G, M));
        }

        long musicMs = y.songMs.values().stream().mapToLong(Long::longValue).sum();
        if (musicMs > 60_000) {
            Map<String, Long> songs = Wrapped.top(y.songMs, 5);
            List<String> list = new ArrayList<>();
            int i = 1;
            for (var e : songs.entrySet()) list.add(i++ + ".  " + cut(e.getKey(), 46) + "   " + hours(e.getValue()));
            slides.add(new Slide("YOU LISTENED TO", num(musicMs / 60_000L) + " minutes", "of music while playing", list, K, P));
            Map<String, Long> artists = Wrapped.top(y.artistMs, 1);
            if (!artists.isEmpty()) {
                String a = artists.keySet().iterator().next();
                slides.add(new Slide("YOUR TOP ARTIST", cut(a, 22), hours(artists.get(a)) + " together", List.of(), P, K));
            }
        }

        slides.add(new Slide("THE GOOD AND THE BAD", num(y.rareDrops) + " rare drops", "and " + num(y.deaths) + " deaths",
                List.of(y.deaths > y.rareDrops ? "More deaths than drops. Next year!" : "More drops than deaths. Lucky!"), R, O));

        if (!y.rkeUsersSeen.isEmpty()) {
            slides.add(new Slide("RKE COMMUNITY", num(y.rkeUsersSeen.size()) + " players", "with RiftKingExtras crossed your way",
                    new ArrayList<>(y.rkeUsersSeen).subList(0, Math.min(5, y.rkeUsersSeen.size())), B, M));
        }

        summary.add(new Stat("Played", hours(y.playMs)));
        summary.add(new Stat("Days", num(y.days.size())));
        summary.add(new Stat("Longest session", hours(y.longestSessionMs)));
        summary.add(new Stat("Favorite place", areas.isEmpty() ? "-" : cut(areas.keySet().iterator().next(), 16)));
        summary.add(new Stat("Favorite warp", warps.isEmpty() ? "-" : cut(warps.keySet().iterator().next(), 16)));
        summary.add(new Stat("Music", num(musicMs / 60_000L) + " min"));
        summary.add(new Stat("Rare drops", num(y.rareDrops)));
        summary.add(new Stat("Deaths", num(y.deaths)));
        slides.add(new Slide("SUMMARY", "", "", List.of(), P, M));
    }

    private static String cut(String s, int max) {
        return s.length() > max ? s.substring(0, max - 1) + "…" : s;
    }

    // ------------------------------------------------------------------ drawing

    private static int mix(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        int ar = a >> 16 & 0xFF, ag = a >> 8 & 0xFF, ab = a & 0xFF, br = b >> 16 & 0xFF, bg = b >> 8 & 0xFF, bb = b & 0xFF;
        return 0xFF000000 | (int) (ar + (br - ar) * t) << 16 | (int) (ag + (bg - ag) * t) << 8 | (int) (ab + (bb - ab) * t);
    }

    private static int alpha(int color, float a) {
        return (int) (Math.max(0.02f, Math.min(1f, a)) * 255) << 24 | (color & 0xFFFFFF);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        Slide s = slides.get(index);
        float t = System.currentTimeMillis() / 1000f;
        int bands = 48;
        for (int i = 0; i < bands; i++) {
            float k = i / (float) bands;
            float wave = 0.5f + 0.5f * (float) Math.sin(t * 0.6f + k * 3.2f);
            int c = mix(mix(s.colorA(), s.colorB(), k), 0xFF08060E, 0.25f + 0.25f * wave);
            int y1 = i * this.height / bands, y2 = (i + 1) * this.height / bands;
            TrackerHud.rect(g, 0, y1, this.width, y2, c);
        }
        // floating crystal splinters
        for (int i = 0; i < 18; i++) {
            float sx = (float) ((Math.sin(i * 12.9898) * 43758.5453) % 1 + 1) % 1;
            float speed = 0.02f + (i % 5) * 0.01f;
            float sy = 1f - ((t * speed + i * 0.137f) % 1f);
            int x = (int) (sx * this.width), yy = (int) (sy * (this.height + 20)) - 10;
            int size = 2 + i % 3;
            TrackerHud.rect(g, x, yy, x + size, yy + size * 2, 0x40E8C8FF);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        long age = System.currentTimeMillis() - slideStart;
        if (age > SLIDE_MS && index < slides.size() - 1) next();
        Font font = this.font;
        Slide s = slides.get(index);

        // story bars at the top
        int n = slides.size(), gap = 3, barW = (this.width - 40 - gap * (n - 1)) / n;
        for (int i = 0; i < n; i++) {
            int x = 20 + i * (barW + gap);
            TrackerHud.rect(g, x, 10, x + barW, 12, 0x40FFFFFF);
            float fill = i < index ? 1f : i > index ? 0f : (index == n - 1 ? 1f : Math.min(1f, age / (float) SLIDE_MS));
            TrackerHud.rect(g, x, 10, x + Math.round(barW * fill), 12, 0xFFFFFFFF);
        }

        float in = Math.min(1f, age / 600f);
        float ease = 1f - (float) Math.pow(1f - in, 3);
        int cx = this.width / 2;

        if (s.kicker().equals("SUMMARY")) {
            drawSummary(g, font, ease);
            return;
        }

        int yy = this.height / 2 - 60 + Math.round((1f - ease) * 20);
        center(g, font, s.kicker(), cx, yy, alpha(0xFFE8C8FF, ease), 1.5f);
        yy += 22;
        float bigScale = Math.min(4f, (this.width - 40) / Math.max(1f, font.width(s.big())));
        float in2 = Math.min(1f, Math.max(0f, (age - 200) / 600f));
        float e2 = 1f - (float) Math.pow(1f - in2, 3);
        center(g, font, s.big(), cx, yy + Math.round((1f - e2) * 16), alpha(0xFFFFFFFF, e2), bigScale);
        yy += Math.round(font.lineHeight * bigScale) + 8;
        float in3 = Math.min(1f, Math.max(0f, (age - 500) / 600f));
        center(g, font, s.sub(), cx, yy, alpha(0xFFD9C8FF, in3), 1.25f);
        yy += 22;
        for (int i = 0; i < s.list().size(); i++) {
            float li = Math.min(1f, Math.max(0f, (age - 800 - i * 180) / 400f));
            center(g, font, s.list().get(i), cx, yy + i * 13, alpha(0xFFFFFFFF, li), 1f);
        }

        String hint = index < n - 1 ? "Click or Space: next   •   Esc: close" : "Esc: close";
        center(g, font, hint, cx, this.height - 16, 0x99FFFFFF, 1f);
    }

    private void drawSummary(GuiGraphicsExtractor g, Font font, float ease) {
        int w = Math.min(340, this.width - 40), h = 210;
        int x = (this.width - w) / 2, top = (this.height - h) / 2 + Math.round((1f - ease) * 20);
        TrackerHud.rrect(g, x, top, x + w, top + h, alpha(0xFF0E0A16, 0.9f * ease));
        TrackerHud.border(g, x, top, x + w, top + h, alpha(0xFFB060FF, ease));
        Logo.crystal(g, x + 10, top + 9, 14);
        g.text(font, Component.literal("RKE WRAPPED " + y.year), x + 28, top + 12, alpha(0xFFFFFFFF, ease), true);
        String who = this.minecraft.player != null ? this.minecraft.player.getName().getString() : "";
        g.text(font, who, x + w - 10 - font.width(who), top + 12, alpha(0xFFC890FF, ease), false);
        int cols = 2, cw = (w - 30) / cols, ch = 38;
        for (int i = 0; i < summary.size(); i++) {
            Stat st = summary.get(i);
            int cx = x + 10 + (i % cols) * (cw + 10), cy = top + 34 + (i / cols) * (ch + 6);
            float li = Math.min(1f, Math.max(0f, ((System.currentTimeMillis() - slideStart) - 200 - i * 120) / 400f));
            TrackerHud.rrect(g, cx, cy, cx + cw, cy + ch, alpha(0xFF241634, li));
            TrackerHud.rect(g, cx, cy + 4, cx + 2, cy + ch - 4, alpha(0xFFB060FF, li));
            g.text(font, st.label(), cx + 8, cy + 6, alpha(0xFF9AA0AA, li), false);
            Matrix3x2fStack pose = g.pose();
            pose.pushMatrix();
            pose.translate(cx + 8, cy + 18);
            pose.scale(1.5f, 1.5f);
            g.text(font, st.value(), 0, 0, alpha(0xFFFFFFFF, li), true);
            pose.popMatrix();
        }
        center(g, font, "Take a screenshot (F2) to share it!  •  Esc: close", this.width / 2, this.height - 16, 0x99FFFFFF, 1f);
    }

    private void center(GuiGraphicsExtractor g, Font font, String text, int cx, int y, int color, float scale) {
        if (text == null || text.isEmpty()) return;
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(cx, y);
        pose.scale(scale, scale);
        g.text(font, text, -font.width(text) / 2, 0, color, true);
        pose.popMatrix();
    }

    // ------------------------------------------------------------------ input

    private void next() {
        if (index < slides.size() - 1) {
            index++;
            slideStart = System.currentTimeMillis();
        }
    }

    private void previous() {
        if (index > 0) {
            index--;
            slideStart = System.currentTimeMillis();
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.x() < this.width / 3.0) previous();
        else next();
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int k = event.key();
        if (k == 32 || k == 262 || k == 257) { // space, right, enter
            next();
            return true;
        }
        if (k == 263) { // left
            previous();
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
