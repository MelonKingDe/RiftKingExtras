package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Base of the settings sub pages in the client style: one panel with a back button, a title, an optional message line
 * and scrolling rows. A page draws its rows in drawRows with the helpers here (cards, switches, buttons, selectors, text
 * fields); clicks go to the areas registered while drawing.
 */
abstract class ClientPage extends Screen {
    static final int ACCENT = 0xFFB060FF;
    static final int PANEL = 0xF00E0E14;
    static final int CARD = 0xB0181820;
    static final int OFF_TRACK = 0xFF3A3A44;
    static final int BTN = 0xFF2A2533, BTN_HOVER = 0xFF3A3150, BTN_BORDER = 0xFF5B4B7A;

    protected final Screen parent;
    private final List<Hit> hits = new ArrayList<>();
    private final Map<String, Float> anim = new HashMap<>();
    private final Map<String, EditBox> fields = new HashMap<>();
    private float scroll = 0;
    private float contentHeight = 0;
    private int viewTop, viewBottom;
    private float dt = 0;
    private long lastFrame = 0;

    /** A short line under the title: a result (green) or an error (red). */
    protected String message = "";
    protected int messageColor = TrackerHud.GREEN;

    private record Hit(int x, int y, int w, int h, boolean scrolling, Runnable onClick) {}

    protected ClientPage(Screen parent, String title) {
        super(Component.literal(title));
        this.parent = parent;
    }

    /** Draws the rows from y downwards between x0 and x1; returns the height used. */
    protected abstract int drawRows(GuiGraphicsExtractor g, int x0, int x1, int y, int mouseX, int mouseY);

    /** Creates the text fields of the page (called on open and on resize). */
    protected void build() {}

    /** Stores what was typed (called when the page closes). */
    protected void saveFields() {}

    protected void ok(String text) {
        message = text;
        messageColor = TrackerHud.GREEN;
    }

    protected void error(String text) {
        message = text;
        messageColor = TrackerHud.RED;
    }

    // ------------------------------------------------------------------ frame

    protected int panelW() { return Math.min(this.width - 24, 460); }
    protected int panelH() { return Math.min(this.height - 24, 380); }
    protected int panelX() { return (this.width - panelW()) / 2; }
    protected int panelY() { return (this.height - panelH()) / 2; }

    @Override
    protected void init() {
        Map<String, String> typed = new HashMap<>();
        for (var e : fields.entrySet()) typed.put(e.getKey(), e.getValue().getValue()); // keep text on resize
        fields.clear();
        build();
        for (var e : typed.entrySet()) setText(e.getKey(), e.getValue());
    }

    /** A text field; it is shown where the page calls fieldAt. */
    protected EditBox field(String id, String hint, String value, int maxLength) {
        EditBox box = new EditBox(this.font, 0, 0, 100, 16, Component.literal(hint));
        box.setMaxLength(maxLength);
        box.setHint(Component.literal(hint));
        box.setValue(value);
        box.visible = false;
        box.active = false;
        this.addRenderableWidget(box);
        fields.put(id, box);
        return box;
    }

    protected String text(String id) {
        EditBox box = fields.get(id);
        return box == null ? "" : box.getValue().trim();
    }

    protected void setText(String id, String value) {
        EditBox box = fields.get(id);
        if (box != null) box.setValue(value);
    }

    /** Places a text field at (x, y) with width w; it is hidden when it is scrolled out of the view. */
    protected void fieldAt(String id, int x, int y, int w) {
        EditBox box = fields.get(id);
        if (box == null) return;
        boolean visible = y >= viewTop && y + 16 <= viewBottom;
        box.setX(x);
        box.setY(y);
        box.setWidth(w);
        box.visible = visible;
        box.active = visible;
    }

    // ------------------------------------------------------------------ drawing helpers

    protected float animate(String key, float target) {
        float current = anim.getOrDefault(key, target);
        current += (target - current) * (float) (1 - Math.exp(-dt * 14));
        if (Math.abs(target - current) < 0.01f) current = target;
        anim.put(key, current);
        return current;
    }

    protected static int lerpColor(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    protected static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    protected boolean inView(double my) {
        return my >= viewTop && my < viewBottom;
    }

    protected void hit(int x, int y, int w, int h, Runnable onClick) {
        hits.add(new Hit(x, y, w, h, true, onClick));
    }

    /** A dark card behind a row. */
    protected void card(GuiGraphicsExtractor g, int x0, int x1, int y, int h) {
        TrackerHud.rrect(g, x0, y, x1, y + h, CARD);
    }

    /** A small grey heading above a group of rows. */
    protected int heading(GuiGraphicsExtractor g, String text, int x, int y) {
        g.text(this.font, text.toUpperCase(java.util.Locale.ROOT), x + 2, y + 4, TrackerHud.MUTED, false);
        return 16;
    }

    protected void label(GuiGraphicsExtractor g, String text, int x, int y, int color) {
        g.text(this.font, text, x, y, color, false);
    }

    protected String ellipsize(String text, int maxWidth) {
        if (this.font.width(text) <= maxWidth) return text;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            if (this.font.width(sb.toString() + text.charAt(i) + "...") > maxWidth) break;
            sb.append(text.charAt(i));
        }
        return sb + "...";
    }

    /** An animated switch with its click area. */
    protected void switchAt(GuiGraphicsExtractor g, String key, int x, int y, boolean on, Runnable toggle) {
        float t = animate(key, on ? 1f : 0f);
        TrackerHud.rrect(g, x, y, x + 24, y + 12, lerpColor(OFF_TRACK, ACCENT, t));
        int knob = x + 2 + Math.round(t * 12);
        TrackerHud.rrect(g, knob, y + 2, knob + 8, y + 10, 0xFFFFFFFF);
        hit(x - 2, y - 2, 28, 16, toggle);
    }

    protected void drawButton(GuiGraphicsExtractor g, int x, int y, int w, int h, String text, boolean hover, boolean enabled) {
        int bg = !enabled ? 0xFF1E1C24 : hover ? BTN_HOVER : BTN;
        int border = !enabled ? 0xFF33303C : hover ? ACCENT : BTN_BORDER;
        int color = !enabled ? 0xFF6B7078 : hover ? 0xFFFFFFFF : 0xFFD9C8FF;
        TrackerHud.rrect(g, x, y, x + w, y + h, bg);
        TrackerHud.border(g, x, y, x + w, y + h, border);
        g.text(this.font, text, x + (w - this.font.width(text)) / 2, y + (h - 8) / 2 + 1, color, false);
    }

    /** A button at (x, y) with width w. */
    protected void button(GuiGraphicsExtractor g, int x, int y, int w, String text, int mouseX, int mouseY, boolean enabled, Runnable run) {
        drawButton(g, x, y, w, 16, text, enabled && inside(mouseX, mouseY, x, y, w, 16) && inView(mouseY), enabled);
        if (enabled) hit(x, y, w, 16, run);
    }

    /** A button as wide as its text, ending at the right edge; returns its left edge. */
    protected int buttonRight(GuiGraphicsExtractor g, int right, int y, String text, int mouseX, int mouseY, Runnable run) {
        int w = Math.max(54, this.font.width(text) + 16);
        button(g, right - w, y, w, text, mouseX, mouseY, true, run);
        return right - w;
    }

    /** A selector: the left half goes back, the right half forward. Returns its left edge. */
    protected int selectorRight(GuiGraphicsExtractor g, int right, int y, int w, String value, int mouseX, int mouseY,
                                boolean enabled, Runnable prev, Runnable next) {
        int x = right - w;
        boolean hover = enabled && inside(mouseX, mouseY, x, y, w, 16) && inView(mouseY);
        TrackerHud.rrect(g, x, y, x + w, y + 16, !enabled ? 0xFF1E1C24 : hover ? BTN_HOVER : BTN);
        TrackerHud.border(g, x, y, x + w, y + 16, !enabled ? 0xFF33303C : hover ? ACCENT : BTN_BORDER);
        if (enabled) {
            g.text(this.font, "<", x + 5, y + 4, 0xFFC9B4F0, false);
            g.text(this.font, ">", x + w - 5 - this.font.width(">"), y + 4, 0xFFC9B4F0, false);
        }
        String shown = ellipsize(value, w - 24);
        g.text(this.font, shown, x + (w - this.font.width(shown)) / 2, y + 4, enabled ? 0xFFFFFFFF : 0xFF9AA0A6, false);
        if (enabled) {
            hit(x, y, w / 2, 16, prev);
            hit(x + w / 2, y, w - w / 2, 16, next);
        }
        return x;
    }

    // ------------------------------------------------------------------ frame drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractBackground(g, mouseX, mouseY, delta);
        long now = System.nanoTime();
        dt = lastFrame == 0 ? 0 : Math.min(0.25f, (now - lastFrame) / 1_000_000_000f);
        lastFrame = now;
        hits.clear();
        for (EditBox box : fields.values()) { // shown again by fieldAt where the page places them
            box.visible = false;
            box.active = false;
        }

        int px = panelX(), py = panelY(), pw = panelW(), ph = panelH();
        TrackerHud.rrect(g, px, py, px + pw, py + ph, PANEL);
        TrackerHud.border(g, px, py, px + pw, py + ph, 0x55FFFFFF);
        GlowBorder.decorate(g, px, py, pw, ph, "settings");

        // header: back button and title
        drawButton(g, px + 10, py + 10, 44, 16, "< Back", inside(mouseX, mouseY, px + 10, py + 10, 44, 16), true);
        hits.add(new Hit(px + 10, py + 10, 44, 16, false, this::onClose));
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(px + 64, py + 12);
        pose.scale(1.4f, 1.4f);
        g.text(this.font, this.title, 0, 0, 0xFFFFFFFF, true);
        pose.popMatrix();
        TrackerHud.rect(g, px + 8, py + 32, px + pw - 8, py + 33, 0x22FFFFFF);

        int top = py + 38;
        if (!message.isEmpty()) {
            g.text(this.font, ellipsize(message, pw - 24), px + 12, top + 2, messageColor, false);
            top += 14;
        }

        viewTop = top;
        viewBottom = py + ph - 10;
        g.enableScissor(px + 4, viewTop, px + pw - 4, viewBottom);
        int used = drawRows(g, px + 10, px + pw - 16, viewTop - Math.round(scroll), mouseX, mouseY);
        g.disableScissor();
        contentHeight = used;
        int viewH = viewBottom - viewTop;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, contentHeight - viewH)));

        if (contentHeight > viewH) {
            int x = px + pw - 10;
            TrackerHud.rrect(g, x, viewTop, x + 3, viewBottom, 0x22FFFFFF);
            int thumb = Math.max(14, Math.round(viewH * (viewH / contentHeight)));
            int ty = viewTop + Math.round((viewH - thumb) * (scroll / (contentHeight - viewH)));
            TrackerHud.rrect(g, x, ty, x + 3, ty + thumb, 0xAAC9B4F0);
        }
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true; // the text fields
        if (event.button() != 0) return false;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (!inside(event.x(), event.y(), h.x(), h.y(), h.w(), h.h())) continue;
            if (h.scrolling() && !inView(event.y())) continue;
            h.onClick().run();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll = (float) Math.max(0, Math.min(Math.max(0, contentHeight - (viewBottom - viewTop)), scroll - scrollY * 20));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        // Enter in a text field runs the page's main action
        if ((event.key() == 257 || event.key() == 335) && getFocused() instanceof EditBox) {
            onEnter();
            return true;
        }
        return super.keyPressed(event);
    }

    /** What Enter does in a text field (e.g. "Add"). */
    protected void onEnter() {}

    @Override
    public void removed() {
        saveFields();
    }

    @Override
    public void onClose() {
        saveFields();
        this.minecraft.gui.setScreen(this.parent);
    }
}
