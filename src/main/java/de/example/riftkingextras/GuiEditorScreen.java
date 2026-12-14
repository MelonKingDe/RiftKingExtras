package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * The GUI editor: every switched-on HUD at once. Drag a HUD with the left mouse button, turn the mouse wheel over it to
 * make it bigger or smaller, right click puts it back to its default place and size. Edges and the screen center snap.
 */
public class GuiEditorScreen extends Screen {
    private static final int ACCENT = 0xFFB060FF;
    private static final float MIN_SCALE = 0.25f, MAX_SCALE = 2.0f;
    private static final int SNAP = 5;

    /** Something on the screen that can be moved and resized: an RKE HUD or a dye overlay. */
    private interface Item {
        String name();
        int x(int screenW);
        int y(int screenH);
        int w();
        int h();
        float scale();
        void draw(GuiGraphicsExtractor g, int x, int y);
        void moveTo(int x, int y);
        void setScale(float s);
        void reset();
        boolean same(Item other);
    }

    private record Entry(HudKind kind, String name, BooleanSupplier enabled) implements Item {
        public int x(int sw) { return kind.clampX(sw, kind.x()); }
        public int y(int sh) { return kind.clampY(sh, kind.y()); }
        public int w() { return kind.scaledWidth(); }
        public int h() { return kind.scaledHeight(); }
        public float scale() { return kind.scale(); }
        public void draw(GuiGraphicsExtractor g, int x, int y) { kind.draw(g, x, y); }
        public void moveTo(int x, int y) { kind.setX(x); kind.setY(y); }
        public void setScale(float s) { kind.setScale(s); }
        public void reset() { kind.reset(); }
        public boolean same(Item o) { return o instanceof Entry e && e.kind == kind; }
    }

    private record BrowserItem() implements Item {
        public String name() { return "Browser"; }
        public int x(int sw) { return Math.max(0, Math.min(sw - w(), MiscConfig.browserHudX)); }
        public int y(int sh) { return Math.max(0, Math.min(sh - h(), MiscConfig.browserHudY)); }
        public int w() { return RkeBrowser.hudWidth(); }
        public int h() { return RkeBrowser.hudHeight(); }
        public float scale() { return MiscConfig.browserHudWidth / 240f; }
        public void draw(GuiGraphicsExtractor g, int x, int y) { RkeBrowser.drawWindow(g, x, y); }
        public void moveTo(int x, int y) { MiscConfig.browserHudX = x; MiscConfig.browserHudY = y; }
        public void setScale(float s) { MiscConfig.browserHudWidth = Math.max(120, Math.min(1200, Math.round(240 * s))); }
        public void reset() { MiscConfig.browserHudX = 8; MiscConfig.browserHudY = 8; MiscConfig.browserHudWidth = 240; }
        public boolean same(Item other) { return other instanceof BrowserItem; }
    }

    private record DyeItem(de.example.riftkingextras.dyes.gui.overlay.AbstractOverlay o) implements Item {
        public String name() { return "Dyes: " + de.example.riftkingextras.dyes.RkeDyes.name(o); }
        public int x(int sw) { return de.example.riftkingextras.dyes.RkeDyes.left(o); }
        public int y(int sh) { return de.example.riftkingextras.dyes.RkeDyes.top(o); }
        public int w() { return Math.max(8, de.example.riftkingextras.dyes.RkeDyes.width(o)); }
        public int h() { return Math.max(8, de.example.riftkingextras.dyes.RkeDyes.height(o)); }
        public float scale() { return de.example.riftkingextras.dyes.RkeDyes.scale(o); }
        public void draw(GuiGraphicsExtractor g, int x, int y) { de.example.riftkingextras.dyes.RkeDyes.draw(g, o); }
        public void moveTo(int x, int y) { de.example.riftkingextras.dyes.RkeDyes.moveTo(o, x, y); }
        public void setScale(float s) { de.example.riftkingextras.dyes.RkeDyes.setScale(o, s); }
        public void reset() { de.example.riftkingextras.dyes.RkeDyes.reset(o); }
        public boolean same(Item other) { return other instanceof DyeItem d && d.o == o; }
    }

    private static final List<Entry> ENTRIES = List.of(
            new Entry(HudKind.TRACKER, "Collection Tracker", () -> RkeConfig.showTracker),
            new Entry(HudKind.TIMEWARP, "Minion Time Warp", () -> RkeConfig.showTimewarp),
            new Entry(HudKind.SOCIAL, "Social XP", () -> RkeConfig.showSocial),
            new Entry(HudKind.RACE, "Collection Race", () -> RaceConfig.enabled),
            new Entry(HudKind.RACE_GRAPH, "Race Graph", () -> RaceConfig.graphHud),
            new Entry(HudKind.PET, "Companion", () -> MiscConfig.petEnabled),
            new Entry(HudKind.STALK, "Stalking", () -> StalkConfig.enabled),
            new Entry(HudKind.MUSIC, "Music", () -> MusicConfig.enabled),
            new Entry(HudKind.SCOREBOARD, "Scoreboard", () -> ScoreboardConfig.enabled),
            new Entry(HudKind.INVENTORY, "Inventory HUD", () -> RkeConfig.invEnabled));

    private final Screen parent;
    private Item dragging = null;
    private Item selected = null; // last clicked: the arrow keys move it
    private double grabX, grabY;
    private boolean snapX = false, snapY = false;

    public GuiEditorScreen(Screen parent) {
        super(Component.literal("GUI Editor"));
        this.parent = parent;
    }

    private List<Item> shown() {
        List<Item> out = new ArrayList<>();
        for (Entry e : ENTRIES) {
            try {
                if (e.enabled().getAsBoolean()) out.add(e);
            } catch (RuntimeException ignored) {
            }
        }
        if (RkeBrowser.hudShown()) out.add(new BrowserItem());
        try {
            for (var o : de.example.riftkingextras.dyes.RkeDyes.overlays()) out.add(new DyeItem(o));
        } catch (Throwable ignored) {
            // dye features not available
        }
        return out;
    }

    private int x(Item e) {
        return e.x(this.width);
    }

    private int y(Item e) {
        return e.y(this.height);
    }

    /** The topmost HUD under the mouse (the last drawn is on top). */
    private Item at(double mx, double my) {
        List<Item> list = shown();
        for (int i = list.size() - 1; i >= 0; i--) {
            Item e = list.get(i);
            int x = x(e), y = y(e);
            if (mx >= x && mx < x + e.w() && my >= y && my < y + e.h()) return e;
        }
        return null;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        if (this.minecraft.level == null) super.extractBackground(g, mouseX, mouseY, delta);
        TrackerHud.rect(g, 0, 0, this.width, this.height, 0x50000000);
        // center lines, stronger while a HUD snaps to them
        int cx = this.width / 2, cy = this.height / 2;
        TrackerHud.rect(g, cx, 0, cx + 1, this.height, snapX && dragging != null ? Theme.tint(0xC0B060FF) : 0x18FFFFFF);
        TrackerHud.rect(g, 0, cy, this.width, cy + 1, snapY && dragging != null ? Theme.tint(0xC0B060FF) : 0x18FFFFFF);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        Item hover = dragging != null ? dragging : at(mouseX, mouseY);
        List<Item> list = shown();

        for (Item e : list) {
            int x = x(e), y = y(e);
            try {
                e.draw(g, x, y);
            } catch (RuntimeException ignored) {
                // a HUD without data still gets its frame below
            }
            int w = e.w(), h = e.h();
            boolean active = hover != null && hover.same(e) || selected != null && selected.same(e);
            if (active) TrackerHud.rect(g, x, y, x + w, y + h, Theme.tint(0x22B060FF));
            TrackerHud.border(g, x - 1, y - 1, x + w + 1, y + h + 1, active ? Theme.tint(ACCENT) : 0x66FFFFFF);
        }

        // name and size of the HUD under the mouse
        if (hover != null) {
            String label = hover.name() + "  " + Math.round(hover.scale() * 100) + "%";
            int x = x(hover), y = y(hover);
            int lw = this.font.width(label) + 8;
            int ly = y >= 14 ? y - 13 : y + hover.h() + 2;
            int lx = Math.max(0, Math.min(x, this.width - lw));
            TrackerHud.rrect(g, lx, ly, lx + lw, ly + 12, 0xE0141018);
            TrackerHud.border(g, lx, ly, lx + lw, ly + 12, Theme.tint(ACCENT));
            g.text(this.font, label, lx + 4, ly + 2, 0xFFFFFFFF, false);
        }

        // title and help in one bar, at a place where it covers no HUD (hidden while a HUD is dragged)
        if (dragging == null) drawHelpBar(g, list);
    }

    /** The bar with the title and the controls: bottom, top or middle, whichever covers the fewest HUD pixels. */
    private void drawHelpBar(GuiGraphicsExtractor g, List<Item> list) {
        String title = "GUI EDITOR";
        String[] parts = list.isEmpty() ? new String[]{"No HUD is switched on. Switch HUDs on in the settings."}
                : new String[]{"Drag to move", "Arrow keys: 1 px (Shift: 10)", "Mouse wheel to resize", "Right click to reset", "Esc to finish"};
        String sep = "  |  ";
        int maxW = Math.max(60, this.width - 20);

        // first line the title, then the controls, as many per line as fit (nothing gets cut off)
        List<String> lines = new ArrayList<>();
        lines.add(title);
        StringBuilder line = new StringBuilder();
        for (String p : parts) {
            String candidate = line.length() == 0 ? p : line + sep + p;
            if (line.length() > 0 && this.font.width(candidate) > maxW) {
                lines.add(line.toString());
                line = new StringBuilder(p);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (line.length() > 0) lines.add(line.toString());

        int textW = 0;
        for (String l : lines) textW = Math.max(textW, this.font.width(l));
        int bw = textW + 12, bh = lines.size() * 11 + 5;
        int bx = (this.width - bw) / 2;

        int[] candidates = {this.height - bh - 6, 6, (this.height - bh) / 2};
        int by = candidates[0];
        long best = Long.MAX_VALUE;
        for (int cy : candidates) {
            long covered = 0;
            for (Item e : list) {
                int x = x(e), y = y(e);
                int ox = Math.min(bx + bw, x + e.w() + 1) - Math.max(bx, x - 1);
                int oy = Math.min(cy + bh, y + e.h() + 1) - Math.max(cy, y - 1);
                if (ox > 0 && oy > 0) covered += (long) ox * oy;
            }
            if (covered < best) {
                best = covered;
                by = cy;
            }
            if (covered == 0) break;
        }

        TrackerHud.rrect(g, bx, by, bx + bw, by + bh, 0xD0141018);
        TrackerHud.border(g, bx, by, bx + bw, by + bh, Theme.tint(0x55B060FF));
        for (int i = 0; i < lines.size(); i++) {
            String l = lines.get(i);
            int lx = (this.width - this.font.width(l)) / 2, ly = by + 4 + i * 11;
            if (i == 0) g.text(this.font, l, lx, ly, Theme.tint(ACCENT), true);
            else g.text(this.font, l, lx, ly, Theme.tint(0xFFD9C8FF), false);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        Item e = at(event.x(), event.y());
        if (e == null) return super.mouseClicked(event, doubleClick);
        if (event.button() == 1) {
            e.reset();
            save();
            return true;
        }
        if (event.button() == 0) {
            dragging = e;
            selected = e;
            grabX = event.x() - x(e);
            grabY = event.y() - y(e);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging == null) return super.mouseDragged(event, dx, dy);
        Item k = dragging;
        int w = k.w(), h = k.h();
        int nx = (int) Math.round(event.x() - grabX), ny = (int) Math.round(event.y() - grabY);

        // snap to the screen edges and the center
        snapX = false;
        snapY = false;
        int cx = this.width / 2 - w / 2, cy = this.height / 2 - h / 2;
        if (Math.abs(nx - cx) <= SNAP) { nx = cx; snapX = true; }
        if (Math.abs(ny - cy) <= SNAP) { ny = cy; snapY = true; }
        if (Math.abs(nx) <= SNAP) nx = 0;
        if (Math.abs(nx + w - this.width) <= SNAP) nx = this.width - w;
        if (Math.abs(ny) <= SNAP) ny = 0;
        if (Math.abs(ny + h - this.height) <= SNAP) ny = this.height - h;

        k.moveTo(Math.max(0, Math.min(nx, this.width - w)), Math.max(0, Math.min(ny, this.height - h)));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging != null) {
            dragging = null;
            snapX = snapY = false;
            save();
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        Item k = dragging != null ? dragging : at(mouseX, mouseY);
        if (k == null || scrollY == 0) return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        int x = x(k), y = y(k);
        // keep the point under the mouse where it is while the size changes
        double fx = (mouseX - x) / Math.max(1.0, k.w());
        double fy = (mouseY - y) / Math.max(1.0, k.h());
        float s = Math.round((k.scale() + (scrollY > 0 ? 0.05f : -0.05f)) * 20f) / 20f;
        k.setScale(Math.max(MIN_SCALE, Math.min(MAX_SCALE, s)));
        int nx = (int) Math.round(mouseX - fx * k.w());
        int ny = (int) Math.round(mouseY - fy * k.h());
        k.moveTo(Math.max(0, Math.min(nx, this.width - k.w())), Math.max(0, Math.min(ny, this.height - k.h())));
        save();
        return true;
    }

    /** Arrow keys move the selected HUD (or the one under the mouse) by 1 pixel, with Shift by 10. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        int dx = key == 262 ? 1 : key == 263 ? -1 : 0;   // right, left
        int dy = key == 264 ? 1 : key == 265 ? -1 : 0;   // down, up
        if (dx != 0 || dy != 0) {
            Item target = selected;
            if (target == null) {
                double mx = this.minecraft.mouseHandler.xpos() * this.width / Math.max(1, this.minecraft.getWindow().getScreenWidth());
                double my = this.minecraft.mouseHandler.ypos() * this.height / Math.max(1, this.minecraft.getWindow().getScreenHeight());
                target = at(mx, my);
            }
            if (target != null) {
                // the same item again (the list is built fresh every frame)
                for (Item i : shown()) if (i.same(target)) target = i;
                long win = this.minecraft.getWindow().handle();
                boolean shift = org.lwjgl.glfw.GLFW.glfwGetKey(win, org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_SHIFT) == org.lwjgl.glfw.GLFW.GLFW_PRESS
                        || org.lwjgl.glfw.GLFW.glfwGetKey(win, org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_SHIFT) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
                int step = shift ? 10 : 1;
                int nx = Math.max(0, Math.min(x(target) + dx * step, this.width - target.w()));
                int ny = Math.max(0, Math.min(y(target) + dy * step, this.height - target.h()));
                target.moveTo(nx, ny);
                selected = target;
                save();
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static void save() {
        try {
            de.example.riftkingextras.dyes.RkeDyes.save();
        } catch (Throwable ignored) {
        }
        RkeConfig.save();
        MiscConfig.save();
        ScoreboardConfig.save();
        MusicConfig.save();
        RaceConfig.save();
        StalkConfig.save();
    }

    @Override
    public void removed() {
        save();
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }
}
