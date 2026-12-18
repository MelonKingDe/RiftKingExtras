package de.example.riftkingextras;

import de.example.riftkingextras.doomscroll.web.WebPage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * The browser, big and usable: an address bar with back, forward, reload and home, the page in 16:9 below it. Mouse
 * and keyboard go to the page (click into the address bar to type an address). Esc closes it.
 */
public class RkeBrowserScreen extends Screen {
    private record Btn(String label, int x, int y, int w, int h, Runnable action, boolean active) {}

    private final Screen parent;
    private EditBox address;
    private final List<Btn> buttons = new ArrayList<>();
    private int vx, vy, vw, vh;      // the page area on the screen
    private boolean pageFocus = true;
    private String shownUrl = "";

    public RkeBrowserScreen(Screen parent) {
        super(Component.literal("Browser"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        RkeBrowser.page();
        int pw = Math.min(this.width - 20, (int) ((this.height - 46) * 16f / 9f));
        vw = pw;
        vh = pw * 9 / 16;
        vx = (this.width - vw) / 2;
        vy = (this.height - vh) / 2 + 12;
        int barY = vy - 22;
        int left = vx + 4 * 20 + 6, right = vx + vw - 112;
        address = new EditBox(this.font, left, barY + 2, Math.max(60, right - left), 16, Component.literal("Address"));
        address.setMaxLength(2048);
        address.setValue(RkeBrowser.url());
        shownUrl = RkeBrowser.url();
        address.setHint(Component.literal("Search or type a web address"));
        this.addRenderableWidget(address);
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g) { int mouseX = g.mouseX(); int mouseY = g.mouseY(); float delta = g.partialTicks();
        TrackerHud.rect(g, 0, 0, this.width, this.height, 0xB0060409);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) { int mouseX = g.mouseX(); int mouseY = g.mouseY(); float delta = g.partialTicks();
        // the address follows the page while you are not typing in it
        String now = RkeBrowser.url();
        if (!address.isFocused() && !now.equals(shownUrl)) {
            address.setValue(now);
            shownUrl = now;
        }
        int barY = vy - 22;
        TrackerHud.rrect(g, vx - 3, barY - 3, vx + vw + 3, vy + vh + 3, 0xF00E0A16);
        TrackerHud.border(g, vx - 3, barY - 3, vx + vw + 3, vy + vh + 3, Theme.tint(0x88B060FF));
        GlowBorder.decorate(g, vx - 3, barY - 3, vw + 6, vh + 25, "browser");

        buttons.clear();
        int bx = vx;
        buttons.add(new Btn("←", bx, barY + 1, 18, 18, RkeBrowser::back, false));
        buttons.add(new Btn("→", bx + 20, barY + 1, 18, 18, RkeBrowser::forward, false));
        buttons.add(new Btn("⟳", bx + 40, barY + 1, 18, 18, RkeBrowser::reload, false));
        buttons.add(new Btn("⌂", bx + 60, barY + 1, 18, 18, RkeBrowser::home, false));
        int rx = vx + vw - 108;
        buttons.add(new Btn(MiscConfig.browserHud ? "HUD: on" : "HUD: off", rx, barY + 1, 52, 18, () -> {
            MiscConfig.browserHud = !MiscConfig.browserHud;
            MiscConfig.save();
        }, MiscConfig.browserHud));
        buttons.add(new Btn("Shorts", rx + 56, barY + 1, 52, 18, () -> {
            RkeBrowser.setMode(false);
            this.minecraft.gui.setScreen(this.parent);
        }, false));
        for (Btn b : buttons) {
            boolean hover = mouseX >= b.x() && mouseX < b.x() + b.w() && mouseY >= b.y() && mouseY < b.y() + b.h();
            TrackerHud.rrect(g, b.x(), b.y(), b.x() + b.w(), b.y() + b.h(), b.active() ? 0x806A2AB0 : hover ? Theme.tint(0x40B060FF) : 0x20FFFFFF);
            TrackerHud.border(g, b.x(), b.y(), b.x() + b.w(), b.y() + b.h(), hover ? Theme.tint(0xFFB060FF) : Theme.tint(0x44B060FF));
            g.text(this.font, b.label(), b.x() + (b.w() - this.font.width(b.label())) / 2, b.y() + 5, 0xFFFFFFFF, false);
        }

        // the page
        if (!RkeBrowser.drawPage(g, vx, vy, vw, vh)) {
            TrackerHud.rect(g, vx, vy, vx + vw, vy + vh, 0xFF08060E);
            String st = RkeBrowser.status();
            if (st.isEmpty()) st = "Loading...";
            g.text(this.font, st, vx + (vw - this.font.width(st)) / 2, vy + vh / 2 - 10, Theme.tint(0xFFC9B4F0), false);
            if (RkeBrowser.needsInstall()) {
                String lbl = "Download Chrome for Testing";
                int w = this.font.width(lbl) + 16, x = vx + (vw - w) / 2, y = vy + vh / 2 + 4;
                boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + 18;
                TrackerHud.rrect(g, x, y, x + w, y + 18, hover ? 0xFF8A40E0 : 0xFF6A2AB0);
                g.text(this.font, lbl, x + 8, y + 5, 0xFFFFFFFF, false);
                buttons.add(new Btn(lbl, x, y, w, 18, RkeBrowser::install, true));
            }
        }
        WebPage page = RkeBrowser.page();
        if (page != null && page.loading()) {
            float k = (System.currentTimeMillis() % 1200) / 1200f;
            int lx = vx + Math.round((vw - 60) * k);
            TrackerHud.rect(g, lx, vy - 2, lx + 60, vy, Theme.tint(0xFFB060FF));
        }
        String hint = "Esc: close  •  Click the address bar to type an address";
        g.text(this.font, hint, (this.width - this.font.width(hint)) / 2, vy + vh + 6, 0x88FFFFFF, false);
        super.extractRenderState(g);
    }

    // ------------------------------------------------------------------ input

    private boolean inPage(double mx, double my) {
        return mx >= vx && mx < vx + vw && my >= vy && my < vy + vh;
    }

    private double px(double mx) {
        return (mx - vx) * RkeBrowser.PAGE_W / (double) vw;
    }

    private double py(double my) {
        return (my - vy) * RkeBrowser.PAGE_H / (double) vh;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (Btn b : new ArrayList<>(buttons)) {
            if (event.x() >= b.x() && event.x() < b.x() + b.w() && event.y() >= b.y() && event.y() < b.y() + b.h()) {
                b.action().run();
                return true;
            }
        }
        if (inPage(event.x(), event.y())) {
            address.setFocused(false);
            this.setFocused(null);
            pageFocus = true;
            WebPage p = RkeBrowser.page();
            if (p != null) {
                p.mouseMove(px(event.x()), py(event.y()));
                p.mouseDown(px(event.x()), py(event.y()), event.button());
            }
            return true;
        }
        boolean r = super.mouseClicked(event, doubleClick);
        pageFocus = !address.isFocused();
        return r;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        WebPage p = RkeBrowser.page();
        if (p != null && pageFocus) p.mouseUp(px(event.x()), py(event.y()), event.button());
        return super.mouseReleased(event);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        WebPage p = RkeBrowser.page();
        if (p != null && inPage(mouseX, mouseY)) p.mouseMove(px(mouseX), py(mouseY));
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        WebPage p = RkeBrowser.page();
        if (p != null && pageFocus) {
            p.mouseMove(px(event.x()), py(event.y()));
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        WebPage p = RkeBrowser.page();
        if (p != null && inPage(mouseX, mouseY)) {
            p.wheel(px(mouseX), py(mouseY), -scrollX * 100, -scrollY * 100);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private static int modifiers(KeyEvent e) {
        int m = e.modifiers(), out = 0;
        if ((m & 4) != 0) out |= 1;  // Alt
        if ((m & 2) != 0) out |= 2;  // Ctrl
        if ((m & 8) != 0) out |= 4;  // Super
        if ((m & 1) != 0) out |= 8;  // Shift
        return out;
    }

    private static void press(WebPage p, String key, String code, int vk, int mods, String text) {
        p.key(text != null ? "keyDown" : "rawKeyDown", key, code, vk, mods, text);
        p.key("keyUp", key, code, vk, mods, null);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (key == 256) { // Esc
            onClose();
            return true;
        }
        if (address.isFocused()) {
            if (key == 257 || key == 335) { // Enter: open
                RkeBrowser.open(address.getValue());
                address.setFocused(false);
                this.setFocused(null);
                pageFocus = true;
                return true;
            }
            return super.keyPressed(event);
        }
        WebPage p = RkeBrowser.page();
        if (p == null) return super.keyPressed(event);
        int mods = modifiers(event);
        boolean ctrl = (mods & 2) != 0;
        switch (key) {
            case 257, 335 -> press(p, "Enter", "Enter", 13, mods, "\r");
            case 259 -> press(p, "Backspace", "Backspace", 8, mods, null);
            case 258 -> press(p, "Tab", "Tab", 9, mods, null);
            case 261 -> press(p, "Delete", "Delete", 46, mods, null);
            case 262 -> press(p, "ArrowRight", "ArrowRight", 39, mods, null);
            case 263 -> press(p, "ArrowLeft", "ArrowLeft", 37, mods, null);
            case 264 -> press(p, "ArrowDown", "ArrowDown", 40, mods, null);
            case 265 -> press(p, "ArrowUp", "ArrowUp", 38, mods, null);
            case 266 -> press(p, "PageUp", "PageUp", 33, mods, null);
            case 267 -> press(p, "PageDown", "PageDown", 34, mods, null);
            case 268 -> press(p, "Home", "Home", 36, mods, null);
            case 269 -> press(p, "End", "End", 35, mods, null);
            case 32 -> press(p, " ", "Space", 32, mods, " ");
            default -> {
                if (ctrl && key == 86) { // Ctrl+V: paste
                    p.insertText(this.minecraft.keyboardHandler.getClipboard());
                } else if (ctrl && key >= 65 && key <= 90) { // Ctrl+A, C, X, Z ...
                    String letter = String.valueOf((char) (key + 32));
                    press(p, letter, "Key" + (char) key, key, mods, null);
                } else {
                    return super.keyPressed(event);
                }
            }
        }
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (address.isFocused()) return super.charTyped(event);
        int cp = event.codepoint();
        if (cp == 32) return true; // space goes as a key (play/pause on video sites)
        WebPage p = RkeBrowser.page();
        if (p != null && cp >= 32) {
            p.insertText(new String(Character.toChars(cp)));
            return true;
        }
        return super.charTyped(event);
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
