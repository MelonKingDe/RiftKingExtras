package de.example.riftkingextras.chat;

import de.example.riftkingextras.mixin.ChatComponentAccessor;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/**
 * Tabs with "own window": an extra chat window that shows only the messages of that tab. Same text size and line
 * spacing as the main chat (chat scale option), and its own window look.
 */
public final class SplitWindows {
    private SplitWindows() {}

    private static final Minecraft MC = Minecraft.getInstance();

    public record WindowHit(ChatSettings.Tab tab, boolean resize) {}

    private record Rect(ChatSettings.Tab tab, int x1, int y1, int x2, int y2) {}

    private static final List<Rect> rects = new ArrayList<>();

    private record Row(FormattedCharSequence text, float alpha) {}

    private static float scale() {
        return Math.max(0.05f, (float) (double) MC.options.chatScale().get());
    }

    private static int lineH() {
        return (int) (9 * (MC.options.chatLineSpacing().get() + 1));
    }

    private static int textOff() {
        double sp = MC.options.chatLineSpacing().get();
        return lineH() - (int) Math.round(8 * (sp + 1) - 4 * sp);
    }

    /** Height of the window in screen pixels. */
    public static int height(ChatSettings.Tab tab) {
        return Math.round(tab.windowLines * lineH() * scale()) + 2;
    }

    /** The wrapped lines of a tab window, newest first; only rebuilt when the chat or the window changed. */
    private record Line(FormattedCharSequence text, GuiMessage msg) {}

    private record Cache(int version, int wrap, int lines, int rulesHash, List<Line> list) {}

    private static final java.util.Map<ChatSettings.Tab, Cache> CACHE = new java.util.IdentityHashMap<>();

    private static List<Line> lines(ChatSettings.Tab tab, Font font, int wrap) {
        int rulesHash = 1;
        for (ChatSettings.Rule r : tab.rules) rulesHash = rulesHash * 31 + java.util.Objects.hash(r.type, r.value, r.enabled);
        Cache c = CACHE.get(tab);
        if (c != null && c.version == ChatCore.version && c.wrap == wrap && c.lines == tab.windowLines && c.rulesHash == rulesHash) return c.list;
        List<Line> out = new ArrayList<>();
        ChatComponentAccessor chat = ChatCore.chat();
        if (chat != null) {
            for (GuiMessage m : chat.rke$all()) {
                if (out.size() >= tab.windowLines) break;
                if (!ChatText.matchesTab(tab, ChatText.plain(m), ChatText.sender(m))) continue;
                List<FormattedCharSequence> split = font.split(m.content(), wrap);
                for (int i = split.size() - 1; i >= 0 && out.size() < tab.windowLines; i--) out.add(new Line(split.get(i), m));
            }
        }
        if (CACHE.size() > 64) CACHE.clear();
        CACHE.put(tab, new Cache(ChatCore.version, wrap, tab.windowLines, rulesHash, out));
        return out;
    }

    private static List<Row> rows(ChatSettings.Tab tab, Font font, boolean open) {
        List<Row> out = new ArrayList<>();
        int wrap = Math.max(20, (int) ((tab.windowWidth - 6) / scale()));
        int ticks = MC.gui.hud.getGuiTicks();
        for (Line l : lines(tab, font, wrap)) {
            float a = 1;
            if (!open) {
                double t = (ticks - l.msg.addedTime()) / 200.0;
                a = (float) de.example.riftkingextras.compat.Maths.clamp((1 - t) * 10, 0, 1);
                a *= a;
                if (a <= 0.01f) break;  // older lines are faded too
            }
            out.add(new Row(l.text, a));
        }
        return out;
    }

    private static void rounded(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int color, int r) {
        r = Math.min(r, Math.min((x2 - x1) / 2, (y2 - y1) / 2));
        if (r <= 0) {
            g.fill(x1, y1, x2, y2, color);
            return;
        }
        g.fill(x1, y1 + r, x2, y2 - r, color);
        for (int k = 0; k < r; k++) {
            double dy = r - k - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
            g.fill(x1 + inset, y1 + k, x2 - inset, y1 + k + 1, color);
            g.fill(x1 + inset, y2 - k - 1, x2 - inset, y2 - k, color);
        }
    }

    private static void draw(GuiGraphicsExtractor g, Font font, ChatSettings.Tab tab, boolean open) {
        ChatSettings.Look look = tab.look;
        List<Row> rows = rows(tab, font, open);
        float s = scale();
        int lh = lineH();
        int x1 = tab.windowX, x2 = tab.windowX + tab.windowWidth;
        int y1 = tab.windowY, y2 = tab.windowY + height(tab);
        int base = look.rkeStyle ? 0x0E0E14 : 0;
        int r = look.rkeStyle ? Math.max(2, look.roundedCorners) : look.roundedCorners;
        if (look.showWindow) {
            if (open) {
                rounded(g, x1, y1, x2, y2, (Math.round(255 * look.background / 100f) << 24) | base, r);
            } else if (!rows.isEmpty()) {
                float a = 0;
                for (Row row : rows) a = Math.max(a, row.alpha);
                int rowsH = Math.round(rows.size() * lh * s) + 2;
                int by1 = look.newestOnTop ? y1 : y2 - rowsH, by2 = look.newestOnTop ? y1 + rowsH : y2;
                rounded(g, x1, by1, x2, by2, (Math.round(255 * de.example.riftkingextras.compat.Maths.clamp(a * look.background / 100f, 0, 1)) << 24) | base, r);
            }
            if (open && look.rkeStyle) {
                g.fill(x1, y2 - 1, x2, y2, de.example.riftkingextras.Theme.tint(0x88B060FF));
                g.fill(x1, y1, x1 + 1, y2, de.example.riftkingextras.Theme.tint(0x88B060FF));
                g.fill(x2 - 1, y1, x2, y2, de.example.riftkingextras.Theme.tint(0x88B060FF));
            }
        }
        int wrap = (int) ((tab.windowWidth - 6) / s);
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            int a = Math.round(255 * row.alpha);
            if (a < 5) continue;
            float top = look.newestOnTop ? y1 + 1 + i * lh * s : y2 - 1 - (i + 1) * lh * s;
            g.pose().pushMatrix();
            g.pose().translate(x1 + 3, top);
            g.pose().scale(s, s);
            int tx = look.alignRight ? wrap - font.width(row.text) : 0;
            g.text(font, ChatUi.shadowless(row.text, look.fontShadow), tx, textOff(), (a << 24) | 0xFFFFFF);
            g.pose().popMatrix();
        }
    }

    public static void renderHud(GuiGraphicsExtractor g, Font font) {
        for (ChatSettings.Tab t : ChatSettings.d.tabs) if (t.ownWindow) draw(g, font, t, false);
    }

    /** With the chat open: all lines, a title bar to move the window and a corner to resize it. */
    public static void renderFrames(GuiGraphicsExtractor g, Font font, int mx, int my) {
        rects.clear();
        for (ChatSettings.Tab t : ChatSettings.d.tabs) {
            if (!t.ownWindow) continue;
            draw(g, font, t, true);
            int x1 = t.windowX, x2 = t.windowX + t.windowWidth, y1 = t.showTitle ? t.windowY - 11 : t.windowY, y2 = t.windowY + height(t);
            boolean rke = t.look.rkeStyle;
            if (t.showTitle) {
                boolean hov = mx >= x1 && mx < x2 && my >= y1 && my < t.windowY;
                g.fill(x1, y1, x2, t.windowY, hov ? (rke ? 0xE03A3150 : 0xC0333333) : (rke ? 0xE01A1424 : 0xA0000000));
                g.fill(x1, t.windowY - 1, x2, t.windowY, rke ? de.example.riftkingextras.Theme.tint(0xFFB060FF) : 0x80FFFFFF);
                g.text(font, t.name, x1 + 4, y1 + 2, 0xFFFFFFFF, false);
            }
            if (!t.look.lockWindow) {
                int c = rke ? de.example.riftkingextras.Theme.tint(0xFFB060FF) : 0xFFFFFFFF;
                g.fill(x2 - 4, y2 - 1, x2, y2, c);
                g.fill(x2 - 1, y2 - 4, x2, y2, c);
            }
            rects.add(new Rect(t, x1, y1, x2, y2));
        }
    }

    public static WindowHit hitAt(double mx, double my) {
        for (Rect r : rects) {
            if (mx >= r.x2 - 6 && mx <= r.x2 + 1 && my >= r.y2 - 6 && my <= r.y2 + 1) return new WindowHit(r.tab, true);
            // with the name bar it is the handle, without it the whole window
            int handleBottom = r.tab.showTitle ? r.tab.windowY : r.y2;
            if (mx >= r.x1 && mx < r.x2 && my >= r.y1 && my < handleBottom) return new WindowHit(r.tab, false);
        }
        return null;
    }

    /** Pixels per window line on screen (for resizing). */
    public static float rowHeight() {
        return lineH() * scale();
    }
}
