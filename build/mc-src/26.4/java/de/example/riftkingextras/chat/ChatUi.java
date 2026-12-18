package de.example.riftkingextras.chat;

import com.mojang.blaze3d.platform.InputConstants;
import de.example.riftkingextras.RkeStyle;
import de.example.riftkingextras.mixin.ChatComponentAccessor;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/**
 * Everything the chat window does on top of vanilla: the tab bar, search, text selection, click to copy, the
 * message menu, moving and resizing the window, peek chat, smooth new messages and the window look.
 */
public final class ChatUi {
    private ChatUi() {}

    private static final Minecraft MC = Minecraft.getInstance();
    private static KeyMapping peekKey;

    // ------------------------------------------------------------------ setup

    public static void init(KeyMapping.Category category) {
        ChatSettings.load();
        peekKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.riftkingextras.chat_peek", de.example.riftkingextras.compat.Input.KEYBOARD, InputConstants.KEY_Z, category));
    }

    public static boolean peeking() {
        try {
            return ChatSettings.d.peekChat && peekKey != null && MC.gui.screen() == null && peekKey.isDown();
        } catch (Throwable t) {
            return false;
        }
    }

    // ------------------------------------------------------------------ geometry

    /** The layout of the chat window in the current frame (see ChatComponent#extractRenderState). */
    public static final class Geo {
        public float s;
        public int w, bottomY, lineH, textOff, linesPerPage, scroll, visible;
        public List<GuiMessage.Line> lines;

        /** Local chat x/y to screen. */
        public float sx(float lx) {
            return ChatSettings.d.offsetX + (lx + 4) * s;
        }

        public float sy(float ly) {
            return ChatSettings.d.offsetY + drop() + ly * s;
        }

        public float lx(double screenX) {
            return (float) ((screenX - ChatSettings.d.offsetX) / s - 4);
        }

        public float ly(double screenY) {
            return (float) ((screenY - ChatSettings.d.offsetY - drop()) / s);
        }

        public int left() {
            return ChatSettings.d.offsetX;
        }

        public int right() {
            return Math.round(sx(w + 8));
        }

        public int top() {
            return Math.round(sy(bottomY - linesPerPage * lineH));
        }

        public int bottom() {
            return Math.round(sy(bottomY));
        }

        /** Index in {@link #lines} of the line at the screen position, or -1. */
        public int lineAt(double mx, double my) {
            float x = lx(mx), y = ly(my);
            if (x < -4 || x > w + 8) return -1;
            int i = Mth.floor((bottomY - y) / lineH);
            if (i < 0 || i >= visible) return -1;
            if (ChatSettings.d.main.newestOnTop) i = visible - 1 - i;
            return i + scroll;
        }

        public float lineTop(int index) {
            int p = index - scroll;
            if (ChatSettings.d.main.newestOnTop) p = visible - 1 - p;
            return bottomY - (p + 1) * lineH;
        }

        public float textX(FormattedCharSequence seq) {
            return ChatSettings.d.main.alignRight ? w - MC.font.width(seq) : 0;
        }
    }

    public static Geo geo() {
        ChatComponent chat = MC.gui.hud.getChat();
        ChatComponentAccessor a = (ChatComponentAccessor) chat;
        Options o = MC.options;
        Geo g = new Geo();
        g.s = (float) (double) o.chatScale().get();
        if (g.s <= 0.01f) g.s = 0.01f;
        g.w = Mth.ceil(chatPixelWidth() / g.s);
        g.bottomY = Mth.floor((MC.getWindow().getGuiScaledHeight() - 40) / g.s);
        double sp = o.chatLineSpacing().get();
        g.lineH = (int) (9 * (sp + 1));
        g.textOff = (int) Math.round(8 * (sp + 1) - 4 * sp);
        g.linesPerPage = chat.getLinesPerPage();
        g.lines = a.rke$trimmed();
        g.scroll = a.rke$scroll();
        g.visible = Math.max(0, Math.min(g.lines.size() - g.scroll, g.linesPerPage));
        return g;
    }

    /** Width of the main chat in pixels: the width RKE stores when you resize it, otherwise the vanilla option. */
    public static int chatPixelWidth() {
        int w = ChatSettings.d.mainWidth;
        return w > 0 ? w : ChatComponent.getWidth(MC.options.chatWidth().get());
    }

    /** Width of the chat text area in local (scaled) pixels, for right-aligned text. */
    public static int localWidth() {
        Options o = MC.options;
        float s = (float) (double) o.chatScale().get();
        return Mth.ceil(chatPixelWidth() / Math.max(0.01f, s));
    }

    // ------------------------------------------------------------------ chat rendering hooks

    // chat closed: the whole chat slides down into the place of the input line (option), and back up when you open it
    private static final float DROP = 38f;
    private static float dropNow = 0f;
    private static long dropFrame = 0;

    /** How far the chat is moved down right now (0 while the chat is open), animated. */
    public static float drop() {
        boolean open = MC.gui.screen() instanceof ChatScreen;
        float target = 0f;
        if (ChatSettings.d.bottomWhenClosed && !open) {
            // so far down that the bottom of the newest line sits at the screen edge (minus the chosen gap),
            // wherever the chat was moved to and whatever the chat scale is
            int h = MC.getWindow().getGuiScaledHeight();
            float s = Math.max(0.01f, (float) (double) MC.options.chatScale().get());
            float lineBottom = Mth.floor((h - 40) / s) * s + ChatSettings.d.offsetY;
            target = Math.max(0f, Math.min(DROP, h - ChatSettings.d.bottomGap - lineBottom));
        }
        long now = System.nanoTime();
        float dt = dropFrame == 0 ? 1f : Math.min(0.1f, (now - dropFrame) / 1e9f);
        dropFrame = now;
        dropNow += (target - dropNow) * (1f - (float) Math.exp(-dt * 16f));
        if (Math.abs(target - dropNow) < 0.3f) dropNow = target;
        return Math.round(dropNow);
    }

    private static long lastNewMessage = 0;
    private static boolean firstLine = true;
    private static boolean scissor = false;

    public static void onNewVisibleMessage() {
        lastNewMessage = System.currentTimeMillis();
    }

    public static void startPass() {
        firstLine = true;
    }

    /** Right after the chat pushed its pose: move the window and slide in new messages. */
    public static void beginChatRender(GuiGraphicsExtractor g) {
        ChatSettings.Data d = ChatSettings.d;
        float slide = 0;
        int blockTop = 0;
        long t = System.currentTimeMillis() - lastNewMessage;
        if (d.smoothChat && t < 220) {
            try {
                Geo geo = geo();
                if (geo.scroll == 0) {
                    float p = t / 220f;
                    float e = 1 - (1 - p) * (1 - p) * (1 - p);
                    slide = (1 - e) * geo.lineH * geo.s;
                    blockTop = Math.round((geo.bottomY - geo.visible * geo.lineH) * geo.s) + d.offsetY + Math.round(drop());
                }
            } catch (Throwable ignored) {
            }
        }
        if (slide > 0.01f) {
            if (d.main.newestOnTop) g.enableScissor(0, blockTop, g.guiWidth(), g.guiHeight());
            else g.enableScissor(0, 0, g.guiWidth(), g.guiHeight() - 40 + d.offsetY + Math.round(drop()) + 2);
            scissor = true;
        }
        g.pose().translate(d.offsetX, d.offsetY + drop() + (d.main.newestOnTop ? -slide : slide));
    }

    public static void endChatRender(GuiGraphicsExtractor g) {
        if (scissor) {
            g.disableScissor();
            scissor = false;
        }
    }

    /** Draws the background of one chat line (replaces vanilla): window look, rounded corners and highlights. */
    public static void drawLineBackground(ChatComponent.ChatGraphicsAccess g, int chatBottom, int entryHeight, int width, float vanillaBg,
                                          GuiMessage.Line line, int index, float alpha) {
        ChatSettings.Data d = ChatSettings.d;
        int yBottom = chatBottom - index * entryHeight;
        int yTop = yBottom - entryHeight;
        boolean first = firstLine;
        firstLine = false;
        // forEachLine goes from the oldest visible line to the newest (index 0)
        boolean top = d.main.newestOnTop ? index == 0 : first;
        boolean bottom = d.main.newestOnTop ? first : index == 0;
        int x1 = -4, x2 = width + 8;
        if (d.main.showWindow) {
            float bg = d.main.background / 100f;
            int a = Math.round(255 * de.example.riftkingextras.compat.Maths.clamp(alpha * bg, 0, 1));
            int r = Math.min(d.main.rkeStyle ? Math.max(2, d.main.roundedCorners) : d.main.roundedCorners, entryHeight / 2);
            if (a > 0) roundedFill(g, x1, yTop, x2, yBottom, (a << 24) | (d.main.rkeStyle ? 0x0E0E14 : 0), top, bottom, r);
            if (d.main.rkeStyle) {
                int ba = Math.round(255 * de.example.riftkingextras.compat.Maths.clamp(alpha * 0.55f, 0, 1));
                int border = (ba << 24) | (de.example.riftkingextras.Theme.tint(0xFFB060FF) & 0xFFFFFF);
                int sTop = top ? yTop + r : yTop, sBottom = bottom ? yBottom - r : yBottom;
                if (sBottom > sTop) {
                    g.fill(x1, sTop, x1 + 1, sBottom, border);
                    g.fill(x2 - 1, sTop, x2, sBottom, border);
                }
                if (top) g.fill(x1 + r, yTop, x2 - r, yTop + 1, border);
                if (bottom) g.fill(x1 + r, yBottom - 1, x2 - r, yBottom, border);
                if (r > 0) {
                    for (int k = 0; k < r; k++) {
                        double dy = r - k - 0.5;
                        int inset = (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
                        if (top) {
                            g.fill(x1 + inset, yTop + k, x1 + inset + 1, yTop + k + 1, border);
                            g.fill(x2 - inset - 1, yTop + k, x2 - inset, yTop + k + 1, border);
                        }
                        if (bottom) {
                            g.fill(x1 + inset, yBottom - k - 1, x1 + inset + 1, yBottom - k, border);
                            g.fill(x2 - inset - 1, yBottom - k - 1, x2 - inset, yBottom - k, border);
                        }
                    }
                }
            }
        }
        int hc = ChatCore.highlightColor(line.parent());
        if (hc >= 0) {
            int a = Math.round(255 * de.example.riftkingextras.compat.Maths.clamp(alpha * 0.33f, 0, 1));
            g.fill(x1, yTop, x2, yBottom, (a << 24) | (hc & 0xFFFFFF));
            g.fill(x1, yTop, x1 + 2, yBottom, (Math.round(255 * de.example.riftkingextras.compat.Maths.clamp(alpha, 0, 1)) << 24) | (hc & 0xFFFFFF));
        }
    }

    private static void roundedFill(ChatComponent.ChatGraphicsAccess g, int x1, int y1, int x2, int y2, int color, boolean roundTop, boolean roundBottom, int r) {
        if (r <= 0 || (!roundTop && !roundBottom)) {
            g.fill(x1, y1, x2, y2, color);
            return;
        }
        int midTop = roundTop ? y1 + r : y1, midBottom = roundBottom ? y2 - r : y2;
        if (midBottom > midTop) g.fill(x1, midTop, x2, midBottom, color);
        for (int k = 0; k < r; k++) {
            double dy = r - k - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
            if (roundTop) g.fill(x1 + inset, y1 + k, x2 - inset, y1 + k + 1, color);
            if (roundBottom) g.fill(x1 + inset, y2 - k - 1, x2 - inset, y2 - k, color);
        }
    }

    /** Text without shadow when the window look says so. */
    public static FormattedCharSequence shadowless(FormattedCharSequence seq) {
        return shadowless(seq, ChatSettings.d.main.fontShadow);
    }

    public static FormattedCharSequence shadowless(FormattedCharSequence seq, boolean shadow) {
        if (shadow || seq == null) return seq;
        return sink -> seq.accept((i, style, cp) -> sink.accept(i, style.withoutShadow(), cp));
    }

    // ------------------------------------------------------------------ chat screen state

    private static EditBox searchBox;
    private static String query = "";
    private static Consumer<String> setInput = s -> {};

    private record Hit(int x, int y, int w, int h, Runnable action) {
        boolean in(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private static final List<Hit> hits = new ArrayList<>();

    // selection
    private static GuiMessage.Line selA, selB;
    private static int selACh, selBCh;
    private static boolean selecting = false, selectionMoved = false;
    private static double pressX, pressY;

    // message menu
    private static GuiMessage menuMsg;
    private static int menuX, menuY;
    private static final List<Hit> menuHits = new ArrayList<>();

    // window drag
    private static int dragMode = 0;  // 1 move, 2 resize, 3 move split window, 4 resize split window
    private static boolean barPressed = false;
    private static Hit barPress = null;
    private static ChatSettings.Tab dragTab;
    private static double dragStartX, dragStartY;
    private static int dragOrigX, dragOrigY, dragOrigW, dragOrigH;

    private static String feedback = "";
    private static long feedbackTime = 0;
    private static int feedbackX, feedbackY;

    public static String searchQuery() {
        return query;
    }

    /** ChatScreen.init: the search box. Returns it so the screen can add it as a widget. */
    public static EditBox createSearchBox(Font font, Consumer<String> inputSetter) {
        setInput = inputSetter;
        searchBox = new EditBox(font, 0, 0, 110, 12, Component.literal("Search"));
        searchBox.setMaxLength(100);
        searchBox.setHint(Component.literal("Search chat..."));
        searchBox.setValue(query);
        searchBox.setVisible(!query.isEmpty());
        searchBox.setResponder(v -> {
            if (!v.equals(query)) {
                query = v;
                ChatCore.refresh();
            }
        });
        return searchBox;
    }

    public static void onScreenClosed() {
        if (!query.isEmpty()) {
            query = "";
            ChatCore.refresh();
        }
        searchBox = null;
        menuMsg = null;
        barPressed = false;
        barPress = null;
        selA = selB = null;
        selecting = false;
        dragMode = 0;
        ChatSettings.save();
    }

    private static void toggleSearch(ChatScreen screen) {
        if (searchBox == null || !ChatSettings.d.search) return;
        boolean show = !searchBox.isVisible();
        searchBox.setVisible(show);
        if (show) {
            screen.setFocused(searchBox);
        } else {
            searchBox.setValue("");
            screen.setFocused(null);
        }
    }

    private static void selectTab(int index) {
        ChatSettings.Data d = ChatSettings.d;
        d.activeTab = index;
        if (index >= 0 && index < d.tabs.size()) {
            d.tabs.get(index).unread = 0;
            d.tabs.get(index).mentioned = false;
        }
        ChatCore.refresh();
        ChatSettings.save();
    }

    private static void copy(String text, double mx, double my) {
        MC.keyboardHandler.setClipboard(text);
        feedback = "Copied!";
        feedbackTime = System.currentTimeMillis();
        feedbackX = (int) mx;
        feedbackY = (int) my;
    }

    // ------------------------------------------------------------------ chat screen rendering

    /** Drawn after the chat screen: tab bar, selection, menu dots, menu, split window frames, feedback. */
    public static void renderScreen(ChatScreen screen, GuiGraphicsExtractor g, int mx, int my) {
        Font font = MC.font;
        ChatSettings.Data d = ChatSettings.d;
        hits.clear();
        Geo geo;
        try {
            geo = geo();
        } catch (Throwable t) {
            return;
        }

        // the input field in the RKE style
        if (d.main.rkeStyle) {
            int h = g.guiHeight(), w = g.guiWidth();
            g.fill(2, h - 15, w - 2, h - 14, de.example.riftkingextras.Theme.tint(0xAAB060FF));
            g.fill(2, h - 2, w - 2, h - 1, de.example.riftkingextras.Theme.tint(0x66B060FF));
            g.fill(1, h - 15, 2, h - 1, de.example.riftkingextras.Theme.tint(0x66B060FF));
            g.fill(w - 2, h - 15, w - 1, h - 1, de.example.riftkingextras.Theme.tint(0x66B060FF));
        }

        // where typed messages go (the open tab)
        String cmd = ChatCore.sendCommand();
        if (!cmd.isEmpty()) {
            String hint = "-> " + d.tabs.get(d.activeTab).name + " (" + cmd + ")";
            int hw = smallWidth(font, hint);
            smallText(g, font, hint, g.guiWidth() - 6 - hw, g.guiHeight() - 11, de.example.riftkingextras.Theme.tint(0xFFC9B4F0));
        }

        // selection
        if (selA != null && selB != null && d.textSelection) drawSelection(g, geo);

        // tab bar
        int barY2 = geo.top() - 1, barY1 = barY2 - 12;
        int left = geo.left(), right = Math.max(geo.right(), left + 160);
        if (d.splitChat || d.search) {
            g.fill(left, barY1, right, barY2, d.main.rkeStyle ? 0xB00E0E14 : 0x80000000);
            g.fill(left, barY2 - 1, right, barY2, d.main.rkeStyle ? de.example.riftkingextras.Theme.tint(0x66B060FF) : 0x40FFFFFF);
        }
        int x = left + 2;
        if (d.splitChat) {
            x = tab(g, font, "All", 0, false, d.activeTab == -1, x, barY1, mx, my, () -> selectTab(-1));
            for (int i = 0; i < d.tabs.size(); i++) {
                int idx = i;
                ChatSettings.Tab t = d.tabs.get(i);
                x = tab(g, font, t.name, t.unread, t.mentioned, d.activeTab == i, x, barY1, mx, my, () -> selectTab(idx));
            }
            x = tab(g, font, "+", 0, false, false, x, barY1, mx, my, () -> MC.gui.setScreen(new ChatTabsScreen(screen)));
        }
        int ix = right - 12;
        if (d.splitChat || d.highlights) {
            boolean hov = mx >= ix && mx < ix + 11 && my >= barY1 && my < barY2;
            drawGear(g, ix + 2, barY1 + 2, hov ? 0xFFFFFFFF : de.example.riftkingextras.Theme.tint(0xFFC9B4F0));
            hits.add(new Hit(ix, barY1, 11, 12, () -> MC.gui.setScreen(new ChatTabsScreen(screen))));
            ix -= 12;
        }
        if (d.search) {
            boolean hov = mx >= ix && mx < ix + 11 && my >= barY1 && my < barY2;
            drawLens(g, ix + 2, barY1 + 2, hov || (searchBox != null && searchBox.isVisible()) ? 0xFFFFFFFF : de.example.riftkingextras.Theme.tint(0xFFC9B4F0));
            hits.add(new Hit(ix, barY1, 11, 12, () -> toggleSearch(screen)));
            if (searchBox != null) {
                int bw = Math.min(110, Math.max(40, ix - x - 4));
                searchBox.setX(ix - bw - 2);
                searchBox.setY(barY1);
                searchBox.setWidth(bw);
            }
        }
        if (!d.main.lockWindow && (d.splitChat || d.search)) {
            // resize grip in the top right corner
            int gx = right - 5, gy = barY1 - 5;
            int gc = d.main.rkeStyle ? de.example.riftkingextras.Theme.tint(0xFFB060FF) : 0xFFFFFFFF;
            g.fill(gx, gy, gx + 5, gy + 1, gc);
            g.fill(gx + 4, gy, gx + 5, gy + 5, gc);
        }

        // split windows (frames, drag handles)
        if (d.splitChat) SplitWindows.renderFrames(g, font, mx, my);

        // message menu dots
        if (d.messageMenu && menuMsg == null && dragMode == 0) {
            int li = geo.lineAt(mx, my);
            if (li >= 0) {
                float top = geo.lineTop(li);
                int dx = geo.right() + 2;
                int dy = Math.round(geo.sy(top + geo.lineH / 2f)) - 4;
                boolean hov = mx >= dx - 1 && mx < dx + 5 && my >= dy - 1 && my < dy + 9;
                g.fill(dx - 1, dy - 1, dx + 4, dy + 9, hov ? 0xC03A3150 : 0x901A1424);
                for (int k = 0; k < 3; k++) g.fill(dx + 1, dy + 1 + k * 3, dx + 2, dy + 2 + k * 3, hov ? 0xFFFFFFFF : de.example.riftkingextras.Theme.tint(0xFFC9B4F0));
                GuiMessage m = geo.lines.get(li).parent();
                hits.add(new Hit(dx - 1, dy - 1, 6, 10, () -> openMenu(m, dx + 6, dy)));
            }
        }

        if (menuMsg != null) drawMenu(screen, g, font, mx, my);

        if (!feedback.isEmpty() && System.currentTimeMillis() - feedbackTime < 1000) {
            int w = font.width(feedback) + 6;
            g.fill(feedbackX + 6, feedbackY - 12, feedbackX + 6 + w, feedbackY - 1, 0xE01A1424);
            g.text(font, feedback, feedbackX + 9, feedbackY - 10, de.example.riftkingextras.Theme.tint(0xFFB060FF), false);
        }
    }

    /** Text size of the tab labels (smaller than the chat, so more tabs fit). */
    private static final float TAB_SCALE = 0.75f;

    private static void smallText(GuiGraphicsExtractor g, Font font, String text, float x, float y, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(TAB_SCALE, TAB_SCALE);
        g.text(font, text, 0, 0, color, false);
        g.pose().popMatrix();
    }

    private static int smallWidth(Font font, String text) {
        return (int) Math.ceil(font.width(text) * TAB_SCALE);
    }

    private static boolean blinkOn() {
        return (System.currentTimeMillis() / 350) % 2 == 0;
    }

    private static int tab(GuiGraphicsExtractor g, Font font, String name, int unread, boolean mentioned, boolean active, int x, int y, int mx, int my, Runnable action) {
        int lw = smallWidth(font, name);
        int w = lw + 6;
        String badge = unread > 0 ? (unread > 99 ? "99+" : String.valueOf(unread)) : "";
        int bw = badge.isEmpty() ? 0 : smallWidth(font, badge) + 3;
        if (bw > 0) w += bw + 1;
        boolean hov = mx >= x && mx < x + w && my >= y && my < y + 12;
        boolean rke = ChatSettings.d.main.rkeStyle;
        if (active) {
            g.fill(x, y + 1, x + w, y + 11, rke ? de.example.riftkingextras.Theme.tint(0x80B060FF) : 0x50FFFFFF);
            g.fill(x, y + 10, x + w, y + 11, rke ? de.example.riftkingextras.Theme.tint(0xFFB060FF) : 0xFFFFFFFF);
        } else if (mentioned && blinkOn()) {
            g.fill(x, y + 1, x + w, y + 11, 0xD0E0A020);  // your name was written here: blinks until you open the tab
        } else if (hov) {
            g.fill(x, y + 1, x + w, y + 11, rke ? de.example.riftkingextras.Theme.tint(0x40B060FF) : 0x25FFFFFF);
        }
        smallText(g, font, name, x + 3, y + 3.5f, active || hov ? 0xFFFFFFFF : rke ? de.example.riftkingextras.Theme.tint(0xFFC9B4F0) : 0xFFAAAAAA);
        if (!badge.isEmpty()) {
            int bx = x + 3 + lw + 1;
            g.fill(bx, y + 2, bx + bw, y + 10, 0xFFD0453F);
            smallText(g, font, badge, bx + 2, y + 3.5f, 0xFFFFFFFF);
        }
        hits.add(new Hit(x, y, w, 12, action));
        return x + w + 1;
    }

    private static void drawLens(GuiGraphicsExtractor g, int x, int y, int c) {
        g.fill(x + 1, y, x + 5, y + 1, c);
        g.fill(x + 1, y + 5, x + 5, y + 6, c);
        g.fill(x, y + 1, x + 1, y + 5, c);
        g.fill(x + 5, y + 1, x + 6, y + 5, c);
        g.fill(x + 5, y + 5, x + 7, y + 7, c);
        g.fill(x + 6, y + 6, x + 8, y + 8, c);
    }

    private static void drawGear(GuiGraphicsExtractor g, int x, int y, int c) {
        g.fill(x, y + 1, x + 7, y + 2, c);
        g.fill(x, y + 4, x + 7, y + 5, c);
        g.fill(x, y + 7, x + 7, y + 8, c);
    }

    private record Chars(int[] cps, boolean[] real, float[] x) {
        String text(int from, int to) {
            StringBuilder b = new StringBuilder();
            for (int i = Math.max(0, from); i < Math.min(to, cps.length); i++) if (real[i]) b.appendCodePoint(cps[i]);
            return b.toString();
        }

        int indexAt(float lx) {
            for (int i = 0; i < cps.length; i++) if (lx < (x[i] + x[i + 1]) / 2f) return i;
            return cps.length;
        }
    }

    private static Chars chars(FormattedCharSequence seq) {
        List<int[]> list = new ArrayList<>();
        List<Boolean> real = new ArrayList<>();
        List<Float> xs = new ArrayList<>();
        float[] acc = {0};
        Font font = MC.font;
        seq.accept((i, style, cp) -> {
            xs.add(acc[0]);
            acc[0] += font.width(FormattedCharSequence.codepoint(cp, style));
            list.add(new int[]{cp});
            real.add(cp != 0x200b && (style.getFont() == null || (style.getFont() instanceof FontDescription.Resource r && !r.id().getPath().startsWith("pillbg_") && !r.id().getPath().equals("space"))));
            return true;
        });
        int n = list.size();
        int[] cps = new int[n];
        boolean[] r = new boolean[n];
        float[] x = new float[n + 1];
        for (int i = 0; i < n; i++) {
            cps[i] = list.get(i)[0];
            r[i] = real.get(i);
            x[i] = xs.get(i);
        }
        x[n] = acc[0];
        return new Chars(cps, r, x);
    }

    /** Selection end points ordered from older (top) to newer (bottom). */
    private static String selectedText(Geo geo) {
        int ia = indexOf(geo.lines, selA), ib = indexOf(geo.lines, selB);
        if (ia < 0 || ib < 0) return "";
        int top = Math.max(ia, ib), bottom = Math.min(ia, ib);
        int topCh = ia == ib ? Math.min(selACh, selBCh) : (ia > ib ? selACh : selBCh);
        int botCh = ia == ib ? Math.max(selACh, selBCh) : (ia > ib ? selBCh : selACh);
        StringBuilder b = new StringBuilder();
        for (int i = top; i >= bottom; i--) {
            GuiMessage.Line line = geo.lines.get(i);
            Chars c = chars(line.content());
            int from = i == top ? topCh : 0, to = i == bottom ? botCh : c.cps.length;
            b.append(c.text(from, to));
            if (line.endOfEntry() && i != bottom) b.append('\n');
        }
        return b.toString();
    }

    private static void drawSelection(GuiGraphicsExtractor g, Geo geo) {
        int ia = indexOf(geo.lines, selA), ib = indexOf(geo.lines, selB);
        if (ia < 0 || ib < 0 || (ia == ib && selACh == selBCh)) return;
        int top = Math.max(ia, ib), bottom = Math.min(ia, ib);
        int topCh = ia == ib ? Math.min(selACh, selBCh) : (ia > ib ? selACh : selBCh);
        int botCh = ia == ib ? Math.max(selACh, selBCh) : (ia > ib ? selBCh : selACh);
        for (int i = top; i >= bottom; i--) {
            if (i < geo.scroll || i >= geo.scroll + geo.visible) continue;
            GuiMessage.Line line = geo.lines.get(i);
            Chars c = chars(line.content());
            int from = i == top ? topCh : 0, to = i == bottom ? botCh : c.cps.length;
            float tx = geo.textX(line.content());
            float ly = geo.lineTop(i);
            int x1 = Math.round(geo.sx(tx + c.x[Math.min(from, c.cps.length)]));
            int x2 = Math.round(geo.sx(tx + c.x[Math.min(to, c.cps.length)]));
            g.fill(x1, Math.round(geo.sy(ly)), Math.max(x1 + 1, x2), Math.round(geo.sy(ly + geo.lineH)), 0x703D7BFF);
        }
    }

    private static int indexOf(List<GuiMessage.Line> lines, GuiMessage.Line l) {
        if (l == null) return -1;
        for (int i = 0; i < lines.size(); i++) if (lines.get(i) == l) return i;
        return -1;
    }

    // ------------------------------------------------------------------ message menu

    private static void openMenu(GuiMessage m, int x, int y) {
        menuMsg = m;
        menuX = x;
        menuY = y;
    }

    private static void drawMenu(ChatScreen screen, GuiGraphicsExtractor g, Font font, int mx, int my) {
        GuiMessage m = menuMsg;
        String sender = ChatText.sender(m);
        List<String> labels = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        labels.add("Copy text");
        actions.add(() -> copy(ChatText.plain(m), menuX, menuY));
        if (sender != null) {
            labels.add("Copy name");
            actions.add(() -> copy(sender, menuX, menuY));
            labels.add("Message " + sender);
            actions.add(() -> setInput.accept("/msg " + sender + " "));
            labels.add("Highlight " + sender);
            actions.add(() -> {
                ChatSettings.d.highlightRules.add(new ChatSettings.Highlight(new ChatSettings.Rule("PLAYER", sender), 0x6FD3FF, false, false));
                ChatCore.clearHighlightCache();
                ChatSettings.save();
            });
            labels.add("Hide " + sender);
            actions.add(() -> {
                ChatSettings.d.highlightRules.add(new ChatSettings.Highlight(new ChatSettings.Rule("PLAYER", sender), -1, false, true));
                ChatSettings.save();
            });
            labels.add("New tab for " + sender);
            actions.add(() -> {
                ChatSettings.d.tabs.add(new ChatSettings.Tab(sender, new ChatSettings.Rule("PLAYER", sender)));
                ChatSettings.save();
            });
        }
        labels.add("Search similar");
        actions.add(() -> {
            if (searchBox != null) {
                String p = ChatText.plain(m);
                searchBox.setVisible(true);
                searchBox.setValue(p.length() > 30 ? p.substring(0, 30) : p);
                screen.setFocused(searchBox);
            }
        });
        labels.add("Delete message");
        actions.add(() -> ChatCore.delete(m));

        int w = 0;
        for (String l : labels) w = Math.max(w, font.width(l));
        w += 12;
        int h = labels.size() * 12 + 4;
        int x = Math.min(menuX, g.guiWidth() - w - 2), y = Math.max(2, Math.min(menuY, g.guiHeight() - h - 16));
        RkeStyle.panel(g, x, y, x + w, y + h);
        menuHits.clear();
        for (int i = 0; i < labels.size(); i++) {
            int iy = y + 2 + i * 12;
            boolean hov = mx >= x && mx < x + w && my >= iy && my < iy + 12;
            if (hov) g.fill(x + 1, iy, x + w - 1, iy + 12, de.example.riftkingextras.Theme.tint(0x50B060FF));
            g.text(font, labels.get(i), x + 6, iy + 2, hov ? 0xFFFFFFFF : 0xFFE0D6F5, false);
            Runnable a = actions.get(i);
            menuHits.add(new Hit(x, iy, w, 12, a));
        }
    }

    // ------------------------------------------------------------------ input

    /** ChatScreen.mouseClicked, before vanilla. Returns true when RKE used the click. */
    public static boolean mouseClicked(ChatScreen screen, double mx, double my, int button, int modifiers) {
        ChatSettings.Data d = ChatSettings.d;
        if (menuMsg != null) {
            for (Hit h : menuHits) {
                if (h.in(mx, my)) {
                    menuMsg = null;
                    h.action.run();
                    return true;
                }
            }
            menuMsg = null;
            return true;
        }
        if (searchBox != null && searchBox.isVisible() && mx >= searchBox.getX() && mx < searchBox.getX() + searchBox.getWidth()
                && my >= searchBox.getY() && my < searchBox.getY() + searchBox.getHeight()) {
            return false;  // the widget takes it
        }
        Geo geo = geo();
        int barY2 = geo.top() - 1, barY1 = barY2 - 12;
        int right = Math.max(geo.right(), geo.left() + 160);
        boolean onBar = (d.splitChat || d.search) && mx >= geo.left() && mx < right && my >= barY1 && my < barY2;
        Hit clicked = null;
        for (Hit h : hits) {
            if (h.in(mx, my) && button == 0) {
                clicked = h;
                break;
            }
        }
        if (onBar && button == 0 && !d.main.lockWindow) {
            // press on the tab bar: a click runs the tab/button on release, dragging moves the window
            barPress = clicked;
            barPressed = true;
            startDrag(0, mx, my, geo);
            return true;
        }
        if (clicked != null) {
            clicked.action.run();
            return true;
        }
        // split windows
        if (d.splitChat && button == 0) {
            SplitWindows.WindowHit wh = SplitWindows.hitAt(mx, my);
            if (wh != null && !wh.tab().look.lockWindow) {
                dragMode = wh.resize() ? 4 : 3;
                dragTab = wh.tab();
                dragStartX = mx;
                dragStartY = my;
                dragOrigX = dragTab.windowX;
                dragOrigY = dragTab.windowY;
                dragOrigW = dragTab.windowWidth;
                dragOrigH = dragTab.windowLines;
                return true;
            }
        }
        // the main window: resize with the corner above the top right of the tab bar
        if (!d.main.lockWindow && button == 0 && (d.splitChat || d.search)) {
            if (mx >= right - 6 && mx <= right + 2 && my >= barY1 - 6 && my < barY1) {
                startDrag(2, mx, my, geo);
                return true;
            }
        }
        int li = geo.lineAt(mx, my);
        if (li >= 0) {
            GuiMessage.Line line = geo.lines.get(li);
            int mod = d.copyModifier == 1 ? com.mojang.blaze3d.platform.InputConstants.MOD_ALT : com.mojang.blaze3d.platform.InputConstants.MOD_CONTROL;
            if (d.clickToCopy && button == 0 && (modifiers & mod) != 0) {
                copy(ChatText.plain(line.parent()), mx, my);
                return true;
            }
            if (d.messageMenu && button == 1) {
                openMenu(line.parent(), (int) mx, (int) my);
                return true;
            }
            if (d.textSelection && button == 0) {
                selA = selB = line;
                Chars c = chars(line.content());
                selACh = selBCh = c.indexAt(geo.lx(mx) - geo.textX(line.content()));
                selecting = true;
                selectionMoved = false;
                pressX = mx;
                pressY = my;
            }
        } else {
            selA = selB = null;
        }
        return false;
    }

    private static void startDrag(int mode, double mx, double my, Geo geo) {
        dragMode = mode;
        dragStartX = mx;
        dragStartY = my;
        dragOrigX = ChatSettings.d.offsetX;
        dragOrigY = ChatSettings.d.offsetY;
        dragOrigW = Math.round((geo.w + 12) * geo.s);
        dragOrigH = geo.bottom() - geo.top();
    }

    public static boolean mouseDragged(double mx, double my) {
        ChatSettings.Data d = ChatSettings.d;
        if (barPressed && dragMode == 0) {
            if (Math.abs(mx - dragStartX) + Math.abs(my - dragStartY) < 3) return true;
            dragMode = 1;
        }
        switch (dragMode) {
            case 1 -> {
                d.offsetX = dragOrigX + (int) Math.round(mx - dragStartX);
                d.offsetY = dragOrigY + (int) Math.round(my - dragStartY);
                return true;
            }
            case 2 -> {
                Options o = MC.options;
                double s = o.chatScale().get();
                int newW = (int) Math.round(dragOrigW + (mx - dragStartX));
                int newH = (int) Math.round(dragOrigH - (my - dragStartY));
                // the width is not limited to the vanilla maximum of 320 px
                double wPx = newW - 12 * s;
                d.mainWidth = (int) de.example.riftkingextras.compat.Maths.clamp(Math.round(wPx), 40, Math.max(40, MC.getWindow().getGuiScaledWidth()));
                double hPx = newH / Math.max(0.01, s);
                o.chatHeightFocused().set(de.example.riftkingextras.compat.Maths.clamp((hPx - 20) / 160.0, 0.0, 1.0));
                MC.gui.hud.getChat().rescaleChat();
                return true;
            }
            case 3 -> {
                dragTab.windowX = dragOrigX + (int) Math.round(mx - dragStartX);
                dragTab.windowY = dragOrigY + (int) Math.round(my - dragStartY);
                return true;
            }
            case 4 -> {
                dragTab.windowWidth = Math.max(80, dragOrigW + (int) Math.round(mx - dragStartX));
                dragTab.windowLines = Math.max(2, Math.min(60, dragOrigH + (int) Math.round((my - dragStartY) / Math.max(1f, SplitWindows.rowHeight()))));
                return true;
            }
            default -> {
            }
        }
        if (selecting && ChatSettings.d.textSelection) {
            if (Math.abs(mx - pressX) + Math.abs(my - pressY) > 2) selectionMoved = true;
            Geo geo = geo();
            int li = geo.lineAt(Math.max(geo.left() + 1, Math.min(mx, geo.right() - 1)), my);
            if (li >= 0) {
                GuiMessage.Line line = geo.lines.get(li);
                selB = line;
                selBCh = chars(line.content()).indexAt(geo.lx(mx) - geo.textX(line.content()));
            }
            return selectionMoved;
        }
        return false;
    }

    public static boolean mouseReleased(double mx, double my) {
        if (barPressed) {
            barPressed = false;
            Hit h = barPress;
            barPress = null;
            if (dragMode == 0) {
                if (h != null) h.action.run();
                return true;
            }
        }
        if (dragMode != 0) {
            if (dragMode == 2) MC.options.save();
            dragMode = 0;
            ChatSettings.save();
            return true;
        }
        if (selecting) {
            selecting = false;
            if (selectionMoved) {
                String text = selectedText(geo());
                if (!text.isEmpty()) copy(text, mx, my);
                return true;
            }
            selA = selB = null;
        }
        return false;
    }

    /** ChatScreen.keyPressed, before vanilla. Returns true when RKE used the key. */
    public static boolean keyPressed(ChatScreen screen, int key, int modifiers) {
        boolean ctrl = (modifiers & 2) != 0;
        if (key == InputConstants.KEY_ESCAPE) {
            if (menuMsg != null) {
                menuMsg = null;
                return true;
            }
            if (searchBox != null && searchBox.isVisible()) {
                searchBox.setValue("");
                searchBox.setVisible(false);
                screen.setFocused(null);
                return true;
            }
        }
        if (ctrl && key == InputConstants.KEY_F && ChatSettings.d.search) {
            toggleSearch(screen);
            return true;
        }
        if (ctrl && key == InputConstants.KEY_C && selA != null && selB != null) {
            String text = selectedText(geo());
            if (!text.isEmpty()) {
                copy(text, pressX, pressY);
                return true;
            }
        }
        if (searchBox != null && searchBox.isVisible() && searchBox.isFocused()) {
            if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER || key == InputConstants.KEY_UP || key == InputConstants.KEY_DOWN) {
                screen.setFocused(null);
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ HUD (chat closed)

    /** The tab bar while the chat is closed (window look: show tabs). */
    public static void renderHud(GuiGraphicsExtractor g) {
        ChatSettings.Data d = ChatSettings.d;
        if (MC.gui.screen() instanceof ChatScreen) return;
        if (d.splitChat) SplitWindows.renderHud(g, MC.font);
        if (!d.showTabs || !d.splitChat) return;
        Geo geo;
        try {
            geo = geo();
        } catch (Throwable t) {
            return;
        }
        int barY2 = Math.round(geo.sy(geo.bottomY - Math.min(geo.visible, geo.linesPerPage) * geo.lineH)) - 1;
        int barY1 = barY2 - 12;
        int x = geo.left() + 2;
        Font font = MC.font;
        String[] names = new String[d.tabs.size() + 1];
        names[0] = "All";
        for (int i = 0; i < d.tabs.size(); i++) names[i + 1] = d.tabs.get(i).name;
        for (int i = 0; i < names.length; i++) {
            boolean active = d.activeTab == i - 1;
            int unread = i == 0 ? 0 : d.tabs.get(i - 1).unread;
            String label = unread > 0 ? names[i] + " " + unread : names[i];
            int w = smallWidth(font, label) + 6;
            boolean ment = i > 0 && d.tabs.get(i - 1).mentioned && blinkOn();
            g.fill(x, barY1 + 1, x + w, barY1 + 11, active ? de.example.riftkingextras.Theme.tint(0x80B060FF) : ment ? 0xD0E0A020 : 0x600E0E14);
            smallText(g, font, label, x + 3, barY1 + 3.5f, active ? 0xFFFFFFFF : de.example.riftkingextras.Theme.tint(0xB0C9B4F0));
            x += w + 1;
        }
    }

    public static Identifier hudId() {
        return Identifier.fromNamespaceAndPath("riftkingextras", "chat_extras");
    }
}
