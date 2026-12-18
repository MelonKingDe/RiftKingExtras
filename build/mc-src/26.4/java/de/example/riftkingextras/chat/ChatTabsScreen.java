package de.example.riftkingextras.chat;

import de.example.riftkingextras.RkeStyle;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Editor for the chat tabs (with their rules) and the highlight rules, in the RKE style. */
public class ChatTabsScreen extends Screen {
    private static final int[] COLORS = {0xFFD54F, 0xFF6B6B, 0x6FD3FF, 0x7CFF8A, 0xC08CFF, 0xFFA94D, -1};
    private static final String[][] TYPES = {
            {"EVERYTHING", "Everything", "Your whole chat, every message"},
            {"MY_NAME", "My name", "When someone writes your name"},
            {"PLAYER", "A player", "Everything a player writes"},
            {"WORD", "A word", "Messages with a word you pick"},
            {"STARTS_WITH", "Starts with", "Messages that start with what you type"},
            {"REGEX", "Something else", "Build your own rule (regular expression)"}};

    private final Screen parent;
    /** -1 = highlights, otherwise the index of the tab being edited. */
    private int selected;
    private EditBox nameBox, valueBox, sendBox;
    private String pickType = null;   // rule picker: chosen type waiting for a value
    private boolean picking = false;
    private boolean lookMode = false;  // the window look of the selected window instead of its rules
    private float scroll = 0;

    private record Hit(int x, int y, int w, int h, Runnable action) {}

    private final List<Hit> hits = new ArrayList<>();

    public ChatTabsScreen(Screen parent) {
        this(parent, false);
    }

    public ChatTabsScreen(Screen parent, boolean highlights) {
        super(Component.literal("Chat tabs"));
        this.parent = parent;
        this.selected = highlights || ChatSettings.d.tabs.isEmpty() ? -1 : Math.max(0, ChatSettings.d.activeTab);
    }

    private int px, py, pw, ph;

    @Override
    protected void init() {
        pw = Math.min(460, this.width - 20);
        ph = Math.min(300, this.height - 20);
        px = (this.width - pw) / 2;
        py = (this.height - ph) / 2;
        int half = (pw - 150) / 2 - 3;
        nameBox = new EditBox(this.font, px + 140, py + 30, half, 14, Component.literal("Name"));
        nameBox.setMaxLength(24);
        nameBox.setResponder(v -> {
            ChatSettings.Tab t = tab();
            if (t != null && !v.isBlank()) t.name = v;
        });
        addRenderableWidget(nameBox);
        sendBox = new EditBox(this.font, px + 140 + half + 6, py + 30, half, 14, Component.literal("Send as"));
        sendBox.setMaxLength(24);
        sendBox.setHint(Component.literal("e.g. /pc (empty = normal)"));
        sendBox.setResponder(v -> {
            ChatSettings.Tab t = tab();
            if (t != null) t.sendCommand = v.trim();
        });
        addRenderableWidget(sendBox);
        valueBox = new EditBox(this.font, px + 20, py + 60, pw - 40, 14, Component.literal("Value"));
        valueBox.setMaxLength(200);
        addRenderableWidget(valueBox);
        sync();
    }

    private ChatSettings.Tab tab() {
        List<ChatSettings.Tab> tabs = ChatSettings.d.tabs;
        return selected >= 0 && selected < tabs.size() ? tabs.get(selected) : null;
    }

    private void sync() {
        ChatSettings.Tab t = tab();
        nameBox.setVisible(t != null && !picking && !lookMode);
        if (t != null) nameBox.setValue(t.name);
        sendBox.setVisible(t != null && !picking && !lookMode);
        if (t != null) sendBox.setValue(t.sendCommand == null ? "" : t.sendCommand);
        valueBox.setVisible(picking && pickType != null);
    }

    private void save() {
        ChatSettings.save();
        ChatCore.clearHighlightCache();
        ChatCore.rebuildAll();
        ChatCore.refresh();
    }

    @Override
    public void onClose() {
        save();
        this.minecraft.gui.setScreen(parent);
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float partial = g.partialTicks();
        hits.clear();
        g.fill(0, 0, this.width, this.height, 0x90000000);
        RkeStyle.panel(g, px, py, px + pw, py + ph);
        String title = picking ? "Add a rule" : selected == -2 ? "Main chat window" : selected < 0 ? "Highlights" : lookMode ? "Window look: " + (tab() == null ? "" : tab().name) : "Chat tab";
        g.text(this.font, title, px + 10, py + 9, 0xFFFFFFFF, false);
        button(g, px + pw - 18, py + 6, 12, 12, "x", mx, my, this::onClose);
        g.fill(px + 8, py + 21, px + pw - 8, py + 22, de.example.riftkingextras.Theme.tint(0x55B060FF));

        if (picking) {
            drawPicker(g, mx, my);
        } else {
            drawSidebar(g, mx, my);
            if (selected == -2) drawLook(g, mx, my, ChatSettings.d.main, true);
            else if (selected < 0) drawHighlights(g, mx, my);
            else if (lookMode && tab() != null) drawLook(g, mx, my, tab().look, false);
            else drawTab(g, mx, my);
        }
        super.extractRenderState(g);
    }

    private void drawSidebar(GuiGraphicsExtractor g, int mx, int my) {
        int x = px + 8, y = py + 28, w = 122;
        List<ChatSettings.Tab> tabs = ChatSettings.d.tabs;
        for (int i = 0; i < tabs.size(); i++) {
            int idx = i;
            row(g, x, y, w, 14, tabs.get(i).name + (tabs.get(i).ownWindow ? "  [window]" : ""), selected == i, mx, my, () -> {
                selected = idx;
                lookMode = false;
                sync();
            });
            y += 16;
        }
        row(g, x, y, w, 14, "+ New tab", false, mx, my, () -> {
            ChatSettings.d.tabs.add(new ChatSettings.Tab("Tab " + (ChatSettings.d.tabs.size() + 1)));
            selected = ChatSettings.d.tabs.size() - 1;
            sync();
        });
        y += 22;
        row(g, x, y, w, 14, "Highlights", selected == -1, mx, my, () -> {
            selected = -1;
            sync();
        });
        y += 16;
        row(g, x, y, w, 14, "Main chat window", selected == -2, mx, my, () -> {
            selected = -2;
            sync();
        });
    }

    private void drawTab(GuiGraphicsExtractor g, int mx, int my) {
        ChatSettings.Tab t = tab();
        if (t == null) return;
        int x = px + 140, w = pw - 150;
        g.text(this.font, "NAME", x, py + 22 + 0, 0xFF9C8FB8, false);
        g.text(this.font, "SEND MESSAGES WITH", x + (pw - 150) / 2 + 3, py + 22, 0xFF9C8FB8, false);
        int y = py + 50;
        toggleRow(g, x, y, w, "Own window", "Also show this tab in its own chat window", t.ownWindow, mx, my, () -> t.ownWindow = !t.ownWindow);
        y += 24;
        toggleRow(g, x, y, w, "Hide from main chat", "Only in this tab (and its window), not in All", t.hideFromMain, mx, my, () -> t.hideFromMain = !t.hideFromMain);
        y += 24;
        if (t.ownWindow) {
            button(g, x, y, 90, 12, "Window look...", mx, my, () -> {
                lookMode = true;
                sync();
            });
            y += 16;
        } else {
            y += 4;
        }
        g.text(this.font, "THIS TAB SHOWS", x, y + 2, 0xFF9C8FB8, false);
        button(g, x + w - 120, y, 18, 12, "^", mx, my, () -> move(-1));
        button(g, x + w - 100, y, 18, 12, "v", mx, my, () -> move(1));
        button(g, x + w - 80, y, 38, 12, "+ Add", mx, my, () -> {
            picking = true;
            pickType = null;
            sync();
        });
        button(g, x + w - 40, y, 40, 12, "Delete", mx, my, () -> {
            ChatSettings.d.tabs.remove(t);
            if (ChatSettings.d.activeTab >= ChatSettings.d.tabs.size()) ChatSettings.d.activeTab = -1;
            selected = Math.min(selected, ChatSettings.d.tabs.size() - 1);
            sync();
        });
        y += 16;
        int maxY = py + ph - 8;
        for (ChatSettings.Rule r : new ArrayList<>(t.rules)) {
            if (y + 20 > maxY) break;
            ruleRow(g, x, y, w, r, mx, my, () -> t.rules.remove(r), null);
            y += 22;
        }
        if (t.rules.isEmpty()) g.text(this.font, "No rules yet: this tab shows nothing. Add one with + Add.", x, y + 4, 0xFF9C8FB8, false);
    }

    private void drawLook(GuiGraphicsExtractor g, int mx, int my, ChatSettings.Look look, boolean main) {
        int x = px + 140, w = pw - 150, y = py + 28;
        if (!main) {
            button(g, x, y, 60, 12, "< Rules", mx, my, () -> {
                lookMode = false;
                sync();
            });
            y += 16;
        }
        stepRow(g, x, y, w, "Background", look.background + " %", mx, my,
                () -> look.background = Math.max(0, look.background - 10), () -> look.background = Math.min(100, look.background + 10));
        y += 22;
        stepRow(g, x, y, w, "Rounded corners", look.roundedCorners + " px", mx, my,
                () -> look.roundedCorners = Math.max(0, look.roundedCorners - 1), () -> look.roundedCorners = Math.min(4, look.roundedCorners + 1));
        y += 22;
        y = lookToggle(g, x, y, w, "Show window", look.showWindow, mx, my, () -> look.showWindow = !look.showWindow);
        y = lookToggle(g, x, y, w, "Melon style", look.rkeStyle, mx, my, () -> look.rkeStyle = !look.rkeStyle);
        y = lookToggle(g, x, y, w, "Lock window", look.lockWindow, mx, my, () -> look.lockWindow = !look.lockWindow);
        y = lookToggle(g, x, y, w, "Align text right", look.alignRight, mx, my, () -> look.alignRight = !look.alignRight);
        y = lookToggle(g, x, y, w, "Use font shadow", look.fontShadow, mx, my, () -> look.fontShadow = !look.fontShadow);
        y = lookToggle(g, x, y, w, "New messages on top", look.newestOnTop, mx, my, () -> look.newestOnTop = !look.newestOnTop);
        if (!main && tab() != null) {
            ChatSettings.Tab t = tab();
            y = lookToggle(g, x, y, w, "Show name bar (without it: drag the window itself)", t.showTitle, mx, my, () -> t.showTitle = !t.showTitle);
        }
        if (main) {
            lookToggle(g, x, y, w, "Show tabs while the chat is closed", ChatSettings.d.showTabs, mx, my, () -> ChatSettings.d.showTabs = !ChatSettings.d.showTabs);
        }
    }

    private int lookToggle(GuiGraphicsExtractor g, int x, int y, int w, String label, boolean on, int mx, int my, Runnable action) {
        RkeStyle.card(g, x, y, x + w, y + 18, false);
        g.text(this.font, label, x + 5, y + 5, 0xFFFFFFFF, false);
        toggle(g, x + w - 26, y + 4, on, mx, my, action);
        hits.add(new Hit(x, y, w - 30, 18, action));
        return y + 20;
    }

    private void stepRow(GuiGraphicsExtractor g, int x, int y, int w, String label, String value, int mx, int my, Runnable minus, Runnable plus) {
        RkeStyle.card(g, x, y, x + w, y + 20, false);
        g.text(this.font, label, x + 5, y + 6, 0xFFFFFFFF, false);
        button(g, x + w - 76, y + 4, 14, 12, "-", mx, my, minus);
        g.text(this.font, value, x + w - 56 + (36 - this.font.width(value)) / 2, y + 6, 0xFFE0D6F5, false);
        button(g, x + w - 18, y + 4, 14, 12, "+", mx, my, plus);
    }

    private void move(int dir) {
        List<ChatSettings.Tab> tabs = ChatSettings.d.tabs;
        int to = selected + dir;
        if (selected < 0 || to < 0 || to >= tabs.size()) return;
        ChatSettings.Tab t = tabs.remove(selected);
        tabs.add(to, t);
        if (ChatSettings.d.activeTab == selected) ChatSettings.d.activeTab = to;
        selected = to;
    }

    private void drawHighlights(GuiGraphicsExtractor g, int mx, int my) {
        int x = px + 140, w = pw - 150, y = py + 28;
        g.text(this.font, "Color, sound or hide messages that match a rule.", x, y + 2, 0xFF9C8FB8, false);
        button(g, x + w - 38, y, 38, 12, "+ Add", mx, my, () -> {
            picking = true;
            pickType = null;
            sync();
        });
        y += 18;
        int maxY = py + ph - 8;
        for (ChatSettings.Highlight h : new ArrayList<>(ChatSettings.d.highlightRules)) {
            if (y + 20 > maxY) break;
            ruleRow(g, x, y, w, h.rule, mx, my, () -> ChatSettings.d.highlightRules.remove(h), h);
            y += 22;
        }
    }

    private void ruleRow(GuiGraphicsExtractor g, int x, int y, int w, ChatSettings.Rule r, int mx, int my, Runnable delete, ChatSettings.Highlight h) {
        RkeStyle.card(g, x, y, x + w, y + 20, false);
        String title = ChatText.typeName(r.type);
        String desc = ChatText.describe(r);
        if (h != null) desc += h.hide ? "  - hidden" : "";
        g.text(this.font, title, x + 5, y + 2, r.enabled ? 0xFFFFFFFF : 0xFF777777, false);
        g.text(this.font, this.font.plainSubstrByWidth(desc, w - 150), x + 5, y + 11, 0xFF9C8FB8, false);
        int bx = x + w - 16;
        button(g, bx, y + 4, 12, 12, "x", mx, my, delete);
        bx -= 26;
        toggle(g, bx, y + 5, r.enabled, mx, my, () -> r.enabled = !r.enabled);
        if (h != null) {
            bx -= 34;
            button(g, bx, y + 4, 30, 12, h.hide ? "Hide" : "Show", mx, my, () -> h.hide = !h.hide);
            bx -= 36;
            button(g, bx, y + 4, 32, 12, h.sound ? "Ding" : "Mute", mx, my, () -> h.sound = !h.sound);
            bx -= 16;
            int c = h.color;
            g.fill(bx, y + 4, bx + 12, y + 16, 0xFF000000 | (c < 0 ? 0x333333 : c));
            if (c < 0) g.text(this.font, "-", bx + 4, y + 6, 0xFFFFFFFF, false);
            hits.add(new Hit(bx, y + 4, 12, 12, () -> h.color = nextColor(h.color)));
        }
    }

    private static int nextColor(int c) {
        for (int i = 0; i < COLORS.length; i++) if (COLORS[i] == c) return COLORS[(i + 1) % COLORS.length];
        return COLORS[0];
    }

    private void drawPicker(GuiGraphicsExtractor g, int mx, int my) {
        int x = px + 12, w = pw - 24, y = py + 28;
        String target = selected == -1 ? "Highlights" : tab() == null ? "" : tab().name;
        button(g, x, y, 60, 12, "< " + (target.length() > 8 ? target.substring(0, 8) : target), mx, my, () -> {
            picking = false;
            sync();
        });
        y += 16;
        if (pickType == null) {
            g.text(this.font, selected == -1 ? "Which messages should be highlighted?" : "What else should " + target + " show?", x, y, 0xFFFFFFFF, false);
            y += 12;
            for (String[] t : TYPES) {
                int yy = y;
                boolean hov = mx >= x && mx < x + w && my >= yy && my < yy + 22;
                RkeStyle.card(g, x, yy, x + w, yy + 22, hov);
                g.text(this.font, t[1], x + 8, yy + 3, 0xFFFFFFFF, false);
                g.text(this.font, t[2], x + 8, yy + 12, 0xFF9C8FB8, false);
                hits.add(new Hit(x, yy, w, 22, () -> {
                    if (t[0].equals("EVERYTHING") || t[0].equals("MY_NAME")) addRule(new ChatSettings.Rule(t[0], ""));
                    else {
                        pickType = t[0];
                        valueBox.setValue("");
                        sync();
                        setFocused(valueBox);
                    }
                }));
                y += 25;
            }
        } else {
            String hint = switch (pickType) {
                case "PLAYER" -> "Player name:";
                case "STARTS_WITH" -> "The message starts with:";
                case "REGEX" -> "Regular expression (e.g. ^\\[NPC\\] or Rare Drop):";
                default -> "Word or text:";
            };
            g.text(this.font, hint, x + 8, y + 2, 0xFFFFFFFF, false);
            valueBox.setX(x + 8);
            valueBox.setY(y + 14);
            valueBox.setWidth(w - 16);
            button(g, x + w - 50, y + 34, 42, 14, "Add", mx, my, this::confirmValue);
        }
    }

    private void confirmValue() {
        String v = valueBox.getValue().trim();
        if (v.isEmpty() || pickType == null) return;
        addRule(new ChatSettings.Rule(pickType, v));
    }

    private void addRule(ChatSettings.Rule r) {
        if (selected == -1) {
            ChatSettings.d.highlightRules.add(new ChatSettings.Highlight(r, COLORS[0], false, false));
        } else if (tab() != null) {
            tab().rules.add(r);
        }
        picking = false;
        pickType = null;
        sync();
        setFocused(null);
    }

    // ------------------------------------------------------------------ small widgets

    private void row(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, boolean active, int mx, int my, Runnable action) {
        boolean hov = mx >= x && mx < x + w && my >= y && my < y + h;
        RkeStyle.card(g, x, y, x + w, y + h, hov || active);
        g.text(this.font, this.font.plainSubstrByWidth(label, w - 8), x + 4, y + 3, active ? 0xFFFFFFFF : 0xFFE0D6F5, false);
        hits.add(new Hit(x, y, w, h, action));
    }

    private void button(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, int mx, int my, Runnable action) {
        boolean hov = mx >= x && mx < x + w && my >= y && my < y + h;
        RkeStyle.button(g, x, y, x + w, y + h);
        if (hov) g.fill(x + 1, y + 1, x + w - 1, y + h - 1, de.example.riftkingextras.Theme.tint(0x40B060FF));
        g.text(this.font, label, x + (w - this.font.width(label)) / 2, y + (h - 8) / 2, hov ? 0xFFFFFFFF : 0xFFE0D6F5, false);
        hits.add(new Hit(x, y, w, h, action));
    }

    private void toggle(GuiGraphicsExtractor g, int x, int y, boolean on, int mx, int my, Runnable action) {
        g.fill(x, y, x + 20, y + 10, on ? 0xFF6A3FA0 : 0xFF3A3A44);
        g.fill(on ? x + 11 : x + 1, y + 1, on ? x + 19 : x + 9, y + 9, 0xFFFFFFFF);
        hits.add(new Hit(x, y, 20, 10, action));
    }

    private void toggleRow(GuiGraphicsExtractor g, int x, int y, int w, String label, String desc, boolean on, int mx, int my, Runnable action) {
        RkeStyle.card(g, x, y, x + w, y + 21, false);
        g.text(this.font, label, x + 5, y + 2, 0xFFFFFFFF, false);
        g.text(this.font, this.font.plainSubstrByWidth(desc, w - 40), x + 5, y + 11, 0xFF9C8FB8, false);
        toggle(g, x + w - 26, y + 5, on, mx, my, action);
        hits.add(new Hit(x, y, w - 30, 21, action));
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        for (Hit h : new ArrayList<>(hits)) {
            if (event.x() >= h.x && event.x() < h.x + h.w && event.y() >= h.y && event.y() < h.y + h.h) {
                h.action.run();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (picking && pickType != null && (event.key() == 257 || event.key() == 335)) {
            confirmValue();
            return true;
        }
        if (event.key() == 256 && picking) {
            picking = false;
            pickType = null;
            sync();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
