package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

import java.text.NumberFormat;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * The collection race HUD in the RiftKingExtras style: your amount against your rival's, the gap or lead, how much you
 * need per day to catch up before the deadline, the days left and your progress.
 */
public final class RaceHud {
    private static final int W = 190;

    private static int h() {
        return RaceConfig.forecast ? 141 : 116;
    }
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault());
    private static final int PURPLE = 0xFFB060FF;

    private RaceHud() {}

    static int width() { return W; }
    static int height() { return h(); }
    static int scaledWidth() { return (int) Math.ceil(width() * RaceConfig.scale); }
    static int scaledHeight() { return (int) Math.ceil(height() * RaceConfig.scale); }

    static void render(GuiGraphicsExtractor graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (!RaceConfig.enabled || mc.player == null) return;
        if (HudEditScreen.previewing(mc, HudKind.RACE)) return; // preview instead
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        draw(graphics, HudKind.RACE.clampX(sw, RaceConfig.x), HudKind.RACE.clampY(sh, RaceConfig.y));
    }

    static void draw(GuiGraphicsExtractor g, int x, int y) {
        float s = RaceConfig.scale;
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(s, s);
        FunFeatures.racePre(pose);
        drawContent(g);
        FunFeatures.racePost(g, W, h());
        pose.popMatrix();
    }

    private static String fmt(long v) {
        return NumberFormat.getIntegerInstance(Locale.US).format(v);
    }

    private static String cut(String text, int max) {
        return text.length() > max ? text.substring(0, max - 1) + "." : text;
    }

    private static Component bold(String text, ChatFormatting color) {
        return Component.literal(text).withStyle(color, ChatFormatting.BOLD);
    }

    /** 1px accent line that fades out to the right. */
    private static void accentLine(GuiGraphicsExtractor g, int x, int y, int len, int rgb) {
        int steps = Math.max(1, len / 4);
        for (int i = 0; i < steps; i++) {
            int a = 255 - (int) (215.0 * i / steps);
            int x1 = x + i * len / steps, x2 = x + (i + 1) * len / steps;
            TrackerHud.rect(g, x1, y, x2, y + 1, (a << 24) | (rgb & 0xFFFFFF));
        }
    }

    /** A stat card: dark box, accent bar on the left, grey label and a bold value. */
    private static void card(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, String label, Component value) {
        TrackerHud.rrect(g, x, y, x + w, y + h, 0x22FFFFFF);
        TrackerHud.rect(g, x, y + 3, x + 1, y + h - 3, PURPLE);
        g.text(font, label, x + 6, y + 4, 0xFF9AA0AA, false);
        g.text(font, value, x + 6, y + 5 + font.lineHeight, 0xFFFFFFFF, true);
    }

    private static void drawContent(GuiGraphicsExtractor g) {
        Font font = Minecraft.getInstance().font;
        final int w = W, h = h(), pad = 6, headerH = 18, rowH = font.lineHeight + 3, cardH = font.lineHeight * 2 + 9;

        // ---- values ----
        CollectionRace.View view = CollectionRace.view();
        String title = view != null ? view.title() : RaceConfig.collection;
        long mine = view != null ? view.mine() : -1;
        long rivalAmount = view != null ? view.rivalAmount() : -1;
        String rivalName = view != null ? view.rivalName() : RaceConfig.rival;
        int myRank = view != null ? view.myRank() : 0;
        if (view != null && !view.boardId().isEmpty()) {
            TrackedCollection tracked = CollectionTracker.bySlug(view.boardId());
            if (tracked != null && tracked.total() >= 0) mine = tracked.total(); // live if it is in the tracker
        }
        if (view == null && Minecraft.getInstance().gui.screen() != null) { // a sample in the HUD editor
            mine = 509_331;
            rivalAmount = 549_102;
            rivalName = "Rival";
            myRank = 2;
        }
        String cleanTitle = title.replaceAll("(?i)\\s*collection\\s*$", "").trim().toUpperCase(Locale.ROOT);

        boolean known = mine >= 0 && rivalAmount >= 0;
        long gap = known ? rivalAmount - mine : 0;
        boolean lead = known && gap <= 0;
        Instant deadline = RaceConfig.deadlineDate().atStartOfDay(ZoneId.systemDefault()).toInstant();
        double daysRaw = Duration.between(Instant.now(), deadline).toSeconds() / 86400.0;
        boolean passed = daysRaw <= 0;
        double days = Math.max(0.01, daysRaw);
        long need = known && !lead && !passed ? (long) Math.ceil(gap / days) : 0;
        double progress = known && rivalAmount > 0 ? Math.min(1.0, mine / (double) rivalAmount) : -1;

        // ---- panel and header ----
        TrackerHud.rrect(g, 0, 0, w, h, 0xE60E0E14);
        TrackerHud.rrect(g, 0, 0, w, headerH, 0x30000000);
        TrackerHud.border(g, 0, 0, w, h, TrackerHud.withAlpha(PURPLE, 0x99));
        GlowBorder.decorate(g, 0, 0, w, h, "race");

        Component titleText = bold(cut(cleanTitle, 14), ChatFormatting.GOLD);
        g.text(font, titleText, pad, 5, 0xFFFFFFFF, true);
        g.text(font, " COLLECTION", pad + font.width(titleText), 5, 0xFF9AA0AA, false);

        Component rank = bold(myRank > 0 ? "#" + myRank : "#-", ChatFormatting.GREEN);
        int chipW = font.width(rank) + 10;
        TrackerHud.rrect(g, w - pad - chipW, 3, w - pad, headerH - 3, 0x5530D060);
        g.text(font, rank, w - pad - chipW + 5, 5, 0xFFFFFFFF, true);
        accentLine(g, pad, headerH, w - pad * 2, PURPLE);

        int cx = pad, iw = w - pad * 2, cy = headerH + 1 + 5;

        // ---- you and the rival ----
        g.text(font, "You", cx, cy, 0xFFB8BEC8, false);
        TrackerHud.right(g, font, mine >= 0 ? fmt(mine) : "...", cx + iw, cy, 0xFF55FF55);
        cy += rowH;
        g.text(font, cut(rivalName, 18), cx, cy, 0xFFB8BEC8, false);
        TrackerHud.right(g, font, rivalAmount >= 0 ? fmt(rivalAmount) : "...", cx + iw, cy, 0xFFFF5555);
        cy += rowH + 3;

        // ---- stat cards ----
        if (lead) {
            card(g, font, cx, cy, iw, cardH, "LEAD", bold("+" + fmt(-gap), ChatFormatting.AQUA));
        } else {
            int cw = (iw - 4) / 2;
            card(g, font, cx, cy, cw, cardH, "GAP", bold(known ? fmt(gap) : "-", ChatFormatting.YELLOW));
            card(g, font, cx + cw + 4, cy, iw - cw - 4, cardH, "NEED / DAY",
                    bold(known && !passed ? fmt(need) : "-", ChatFormatting.AQUA));
        }
        cy += cardH + 5;

        // ---- days left and progress ----
        g.text(font, "Days left", cx, cy, 0xFFB8BEC8, false);
        TrackerHud.right(g, font, passed ? "0.0" : String.format(Locale.US, "%.1f", days), cx + iw, cy, 0xFFFFFFFF);
        cy += rowH;
        g.text(font, "Progress", cx, cy, 0xFFB8BEC8, false);
        TrackerHud.right(g, font, progress >= 0 ? String.format(Locale.US, "%.2f%%", progress * 100) : "-", cx + iw, cy, 0xFFFFFFFF);
        cy += rowH;
        TrackerHud.rrect(g, cx, cy, cx + iw, cy + 4, 0x33FFFFFF);
        if (progress > 0) {
            int filled = Math.max(4, (int) Math.round(iw * progress));
            TrackerHud.rrect(g, cx, cy, cx + filled, cy + 4, PURPLE);
        }

        // ---- rival forecast ----
        if (RaceConfig.forecast) {
            int fy = cy + 9;
            RaceForecast.Result f;
            if (view == null && Minecraft.getInstance().gui.screen() != null) {
                f = new RaceForecast.Result("Overtake in 12.4 d (14.12.)", 0xFF55FF55, 1402, 980);
            } else {
                f = RaceForecast.compute(view != null ? view.boardId() : "", rivalName, mine, rivalAmount, passed ? 0 : days);
            }
            TrackerHud.rect(g, cx, fy - 3, cx + iw, fy - 2, 0x22FFFFFF);
            g.text(font, cut(f.text(), 34), cx, fy, f.color(), false);
            if (f.myPerDay() >= 0) {
                String rates = "You " + fmt(Math.round(f.myPerDay())) + "/d  \u2022  " + cut(rivalName, 12) + " " + fmt(Math.round(f.rivalPerDay())) + "/d";
                g.text(font, rates, cx, fy + rowH - 1, 0xFF9AA0AA, false);
            }
        }

        // ---- only when something is wrong: a short note over the bottom ----
        String note = null;
        if (view != null && view.error() != null) note = cut(view.error(), 30);
        else if (view == null && Minecraft.getInstance().gui.screen() == null) note = "Loading...";
        else if (passed) note = "Deadline passed";
        if (note != null) {
            int nw = font.width(note) + 8;
            TrackerHud.rrect(g, w - pad - nw, cy - 13, w - pad, cy - 2, 0xCC0E0E14);
            g.text(font, note, w - pad - nw + 4, cy - 11, view != null && view.error() != null ? 0xFFFF5555 : 0xFFFFFF55, false);
        }
    }
}
