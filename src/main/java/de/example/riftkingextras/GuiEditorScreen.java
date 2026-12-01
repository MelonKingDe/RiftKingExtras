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

    private record Entry(HudKind kind, String name, BooleanSupplier enabled) {}

    private static final List<Entry> ENTRIES = List.of(
            new Entry(HudKind.TRACKER, "Collection Tracker", () -> RkeConfig.showTracker),
            new Entry(HudKind.TIMEWARP, "Minion Time Warp", () -> RkeConfig.showTimewarp),
            new Entry(HudKind.SOCIAL, "Social XP", () -> RkeConfig.showSocial),
            new Entry(HudKind.RACE, "Collection Race", () -> RaceConfig.enabled),
            new Entry(HudKind.STALK, "Stalking", () -> StalkConfig.enabled),
            new Entry(HudKind.MUSIC, "Music", () -> MusicConfig.enabled),
            new Entry(HudKind.SCOREBOARD, "Scoreboard", () -> ScoreboardConfig.enabled),
            new Entry(HudKind.INVENTORY, "Inventory HUD", () -> RkeConfig.invEnabled));

    private final Screen parent;
    private Entry dragging = null;
    private double grabX, grabY;
    private boolean snapX = false, snapY = false;

    public GuiEditorScreen(Screen parent) {
        super(Component.literal("GUI Editor"));
        this.parent = parent;
    }

    private List<Entry> shown() {
        List<Entry> out = new ArrayList<>();
        for (Entry e : ENTRIES) {
            try {
                if (e.enabled().getAsBoolean()) out.add(e);
            } catch (RuntimeException ignored) {
            }
        }
        return out;
    }

    private int x(Entry e) {
        return e.kind().clampX(this.width, e.kind().x());
    }

    private int y(Entry e) {
        return e.kind().clampY(this.height, e.kind().y());
    }

    /** The topmost HUD under the mouse (the last drawn is on top). */
    private Entry at(double mx, double my) {
        List<Entry> list = shown();
        for (int i = list.size() - 1; i >= 0; i--) {
            Entry e = list.get(i);
            int x = x(e), y = y(e);
            if (mx >= x && mx < x + e.kind().scaledWidth() && my >= y && my < y + e.kind().scaledHeight()) return e;
        }
        return null;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        if (this.minecraft.level == null) super.extractBackground(g, mouseX, mouseY, delta);
        TrackerHud.rect(g, 0, 0, this.width, this.height, 0x50000000);
        // center lines, stronger while a HUD snaps to them
        int cx = this.width / 2, cy = this.height / 2;
        TrackerHud.rect(g, cx, 0, cx + 1, this.height, snapX && dragging != null ? 0xC0B060FF : 0x18FFFFFF);
        TrackerHud.rect(g, 0, cy, this.width, cy + 1, snapY && dragging != null ? 0xC0B060FF : 0x18FFFFFF);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        Entry hover = dragging != null ? dragging : at(mouseX, mouseY);
        List<Entry> list = shown();

        for (Entry e : list) {
            int x = x(e), y = y(e);
            try {
                e.kind().draw(g, x, y);
            } catch (RuntimeException ignored) {
                // a HUD without data still gets its frame below
            }
            int w = e.kind().scaledWidth(), h = e.kind().scaledHeight();
            boolean active = e == hover;
            if (active) TrackerHud.rect(g, x, y, x + w, y + h, 0x22B060FF);
            TrackerHud.border(g, x - 1, y - 1, x + w + 1, y + h + 1, active ? ACCENT : 0x66FFFFFF);
        }

        // name and size of the HUD under the mouse
        if (hover != null) {
            String label = hover.name() + "  " + Math.round(hover.kind().scale() * 100) + "%";
            int x = x(hover), y = y(hover);
            int lw = this.font.width(label) + 8;
            int ly = y >= 14 ? y - 13 : y + hover.kind().scaledHeight() + 2;
            int lx = Math.max(0, Math.min(x, this.width - lw));
            TrackerHud.rrect(g, lx, ly, lx + lw, ly + 12, 0xE0141018);
            TrackerHud.border(g, lx, ly, lx + lw, ly + 12, ACCENT);
            g.text(this.font, label, lx + 4, ly + 2, 0xFFFFFFFF, false);
        }

        // help at the bottom
        String help = list.isEmpty() ? "No HUD is switched on. Switch HUDs on in the settings."
                : "Drag to move  |  Mouse wheel to resize  |  Right click to reset  |  Esc to finish";
        int hw = this.font.width(help) + 12, hx = (this.width - hw) / 2, hy = this.height - 22;
        TrackerHud.rrect(g, hx, hy, hx + hw, hy + 16, 0xD0141018);
        TrackerHud.border(g, hx, hy, hx + hw, hy + 16, 0x55B060FF);
        g.text(this.font, help, hx + 6, hy + 4, 0xFFD9C8FF, false);
        String title = "GUI EDITOR";
        g.text(this.font, title, (this.width - this.font.width(title)) / 2, 6, ACCENT, true);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        Entry e = at(event.x(), event.y());
        if (e == null) return super.mouseClicked(event, doubleClick);
        if (event.button() == 1) {
            e.kind().reset();
            save();
            return true;
        }
        if (event.button() == 0) {
            dragging = e;
            grabX = event.x() - x(e);
            grabY = event.y() - y(e);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging == null) return super.mouseDragged(event, dx, dy);
        HudKind k = dragging.kind();
        int w = k.scaledWidth(), h = k.scaledHeight();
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

        k.setX(Math.max(0, Math.min(nx, this.width - w)));
        k.setY(Math.max(0, Math.min(ny, this.height - h)));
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
        Entry e = dragging != null ? dragging : at(mouseX, mouseY);
        if (e == null || scrollY == 0) return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        HudKind k = e.kind();
        int x = x(e), y = y(e);
        // keep the point under the mouse where it is while the size changes
        double fx = (mouseX - x) / Math.max(1.0, k.scaledWidth());
        double fy = (mouseY - y) / Math.max(1.0, k.scaledHeight());
        float s = Math.round((k.scale() + (scrollY > 0 ? 0.05f : -0.05f)) * 20f) / 20f;
        k.setScale(Math.max(MIN_SCALE, Math.min(MAX_SCALE, s)));
        int nx = (int) Math.round(mouseX - fx * k.scaledWidth());
        int ny = (int) Math.round(mouseY - fy * k.scaledHeight());
        k.setX(Math.max(0, Math.min(nx, this.width - k.scaledWidth())));
        k.setY(Math.max(0, Math.min(ny, this.height - k.scaledHeight())));
        save();
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static void save() {
        RkeConfig.save();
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
