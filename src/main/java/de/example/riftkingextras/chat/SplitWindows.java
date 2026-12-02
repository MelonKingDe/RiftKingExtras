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

/** Tabs with "own window": an extra chat window that shows only the messages of that tab. */
public final class SplitWindows {
    private SplitWindows() {}

    private static final Minecraft MC = Minecraft.getInstance();

    public record WindowHit(ChatSettings.Tab tab, boolean resize) {}

    private record Rect(ChatSettings.Tab tab, int x1, int y1, int x2, int y2) {}

    private static final List<Rect> rects = new ArrayList<>();

    private record Row(FormattedCharSequence text, float alpha) {}

    private static List<Row> rows(ChatSettings.Tab tab, Font font, boolean open) {
        List<Row> out = new ArrayList<>();
        ChatComponentAccessor chat = ChatCore.chat();
        if (chat == null) return out;
        int ticks = MC.gui.hud.getGuiTicks();
        for (GuiMessage m : chat.rke$all()) {
            if (out.size() >= tab.windowLines) break;
            if (!ChatText.matchesTab(tab, ChatText.plain(m), ChatText.sender(m))) continue;
            float a = 1;
            if (!open) {
                double t = (ticks - m.addedTime()) / 200.0;
                a = (float) Mth.clamp((1 - t) * 10, 0, 1);
                a *= a;
                if (a <= 0.01f) break;
            }
            List<FormattedCharSequence> lines = font.split(m.content(), Math.max(20, tab.windowWidth - 6));
            for (int i = lines.size() - 1; i >= 0 && out.size() < tab.windowLines; i--) out.add(new Row(lines.get(i), a));
        }
        return out;
    }

    private static void draw(GuiGraphicsExtractor g, Font font, ChatSettings.Tab tab, boolean open) {
        ChatSettings.Data d = ChatSettings.d;
        List<Row> rows = rows(tab, font, open);
        int x1 = tab.windowX, x2 = tab.windowX + tab.windowWidth;
        int y2 = tab.windowY + tab.windowLines * 9 + 2;
        if (open) {
            int y1 = tab.windowY;
            if (d.showWindow) {
                g.fill(x1, y1, x2, y2, (Math.round(255 * d.background / 100f * 0.8f) << 24) | (d.rkeStyle ? 0x0E0E14 : 0));
                if (d.rkeStyle) {
                    g.fill(x1, y2 - 1, x2, y2, 0x88B060FF);
                    g.fill(x1, y1, x1 + 1, y2, 0x88B060FF);
                    g.fill(x2 - 1, y1, x2, y2, 0x88B060FF);
                }
            }
        }
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            int y = d.newestOnTop ? tab.windowY + 1 + i * 9 : y2 - 1 - (i + 1) * 9;
            if (!open && d.showWindow) g.fill(x1, y, x2, y + 9, (Math.round(255 * Mth.clamp(r.alpha * d.background / 100f, 0, 1)) << 24) | (d.rkeStyle ? 0x0E0E14 : 0));
            int a = Math.round(255 * r.alpha);
            if (a < 5) continue;
            g.text(font, ChatUi.shadowless(r.text), x1 + 3, y + 1, (a << 24) | 0xFFFFFF);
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
            int x1 = t.windowX, x2 = t.windowX + t.windowWidth, y1 = t.windowY - 11, y2 = t.windowY + t.windowLines * 9 + 2;
            boolean hov = mx >= x1 && mx < x2 && my >= y1 && my < t.windowY;
            g.fill(x1, y1, x2, t.windowY, hov ? 0xE03A3150 : 0xE01A1424);
            g.fill(x1, t.windowY - 1, x2, t.windowY, 0xFFB060FF);
            g.text(font, t.name, x1 + 4, y1 + 2, 0xFFFFFFFF, false);
            if (!ChatSettings.d.lockWindow) {
                g.fill(x2 - 4, y2 - 1, x2, y2, 0xFFB060FF);
                g.fill(x2 - 1, y2 - 4, x2, y2, 0xFFB060FF);
            }
            rects.add(new Rect(t, x1, y1, x2, y2));
        }
    }

    public static WindowHit hitAt(double mx, double my) {
        for (Rect r : rects) {
            if (mx >= r.x2 - 6 && mx <= r.x2 + 1 && my >= r.y2 - 6 && my <= r.y2 + 1) return new WindowHit(r.tab, true);
            if (mx >= r.x1 && mx < r.x2 && my >= r.y1 && my < r.tab.windowY) return new WindowHit(r.tab, false);
        }
        return null;
    }
}
