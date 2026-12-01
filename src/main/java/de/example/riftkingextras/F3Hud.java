package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2fStack;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * The better F3 screen (like the BetterF3 mod): modules with colored names and values on the left and right, a
 * background behind each line, text shadow, font size, and a slide animation when F3 opens and closes.
 */
public final class F3Hud {
    private static float progress = 0f;     // 0 = hidden, 1 = fully in
    private static long lastFrame = 0;
    private static boolean wasVisible = false;

    private F3Hud() {}

    /** True while the F3 screen is open (read from the game, by name if needed). */
    private static Field entriesField = null;
    private static Method visibleMethod = null;

    /** The game's list of F3 entries (Minecraft.debugEntries), found by name. */
    private static Object entries(Minecraft mc) {
        try {
            if (entriesField == null) {
                entriesField = Minecraft.class.getDeclaredField("debugEntries");
                entriesField.setAccessible(true);
            }
            return entriesField.get(mc);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    static boolean overlayVisible(Minecraft mc) {
        Object entries = entries(mc);
        if (entries == null) return false;
        try {
            if (visibleMethod == null) visibleMethod = entries.getClass().getMethod("isOverlayVisible");
            return (Boolean) visibleMethod.invoke(entries);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    /** F3 is open and our screen is used: the sidebar and the boss bar may hide. */
    static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        return F3Config.enabled && mc.player != null && (overlayVisible(mc) || progress > 0.01f);
    }

    static boolean hideSidebarNow() {
        return F3Config.hideSidebar && active();
    }

    static boolean hideBossbarNow() {
        return F3Config.hideBossbar && active();
    }

    /**
     * Called instead of the vanilla F3 text. Returns true if this screen drew (then the vanilla one is skipped),
     * false to let the vanilla F3 screen draw (our screen is off, or a chart is open).
     */
    public static boolean render(GuiGraphicsExtractor g, Object vanillaOverlay) {
        Minecraft mc = Minecraft.getInstance();
        if (!F3Config.enabled || mc.player == null) return false;
        boolean visible = overlayVisible(mc);
        if (visible && chartsOpen(vanillaOverlay)) return false; // the charts are drawn by the vanilla screen

        long now = System.nanoTime();
        float dt = lastFrame == 0 ? 0 : Math.min(0.1f, (now - lastFrame) / 1_000_000_000f);
        lastFrame = now;
        if (visible && !wasVisible && F3Config.animations) progress = Math.min(progress, 0.0f);
        wasVisible = visible;
        float target = visible ? 1f : 0f;
        if (!F3Config.animations) {
            progress = target;
        } else {
            float speed = 7f * F3Config.animationSpeed / 100f;
            progress += (target - progress) * (float) (1 - Math.exp(-dt * speed));
            if (Math.abs(target - progress) < 0.004f) progress = target;
        }
        if (progress <= 0.001f) return visible; // fully hidden (still skip vanilla while F3 is "open")

        draw(g, mc);
        return true;
    }

    private static Field[] chartFields = null;

    private static boolean chartsOpen(Object overlay) {
        if (overlay == null) return false;
        try {
            if (chartFields == null) {
                List<Field> found = new ArrayList<>();
                for (String name : new String[]{"renderFpsCharts", "renderProfilerChart", "renderNetworkCharts"}) {
                    try {
                        Field f = overlay.getClass().getDeclaredField(name);
                        f.setAccessible(true);
                        found.add(f);
                    } catch (NoSuchFieldException ignored) {
                        // this version has no such chart
                    }
                }
                chartFields = found.toArray(new Field[0]);
            }
            for (Field f : chartFields) if (f.getBoolean(overlay)) return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
        return false;
    }

    // ------------------------------------------------------------------ drawing

    private record Row(String name, String value, int nameColor, int valueColor) {}

    private static List<Row> column(int side) {
        List<Row> rows = new ArrayList<>();
        List<F3Config.Module> list = F3Config.modules;
        for (int i = 0; i < list.size(); i++) {
            F3Config.Module m = list.get(i);
            if (!m.enabled || m.side != side) continue;
            if (m.id.equals("space")) {
                rows.add(null);
                continue;
            }
            List<F3Modules.Line> lines = F3Modules.lines(m.id);
            boolean any = false;
            for (F3Modules.Line line : lines) {
                if (line.value() == null || m.hiddenLines.contains(line.key())) continue;
                rows.add(new Row(line.name(), line.value(), m.nameColor, m.valueColor));
                any = true;
            }
            if (any && F3Config.spaceEveryModule) rows.add(null);
        }
        while (!rows.isEmpty() && rows.get(rows.size() - 1) == null) rows.remove(rows.size() - 1);
        return rows;
    }

    private static void draw(GuiGraphicsExtractor g, Minecraft mc) {
        Font font = mc.font;
        float scale = F3Config.fontScale / 100f;
        int screenW = (int) (mc.getWindow().getGuiScaledWidth() / scale);
        float eased = 1f - (1f - progress) * (1f - progress) * (1f - progress);

        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.scale(scale, scale);
        for (int side = 0; side < 2; side++) {
            List<Row> rows = column(side);
            int widest = 0;
            for (Row r : rows) if (r != null) widest = Math.max(widest, font.width(r.name() + ": " + r.value()));
            float slide = (1f - eased) * (widest + 8) * (side == 0 ? -1 : 1);
            pose.pushMatrix();
            pose.translate(slide, 0);
            int y = 2;
            for (Row r : rows) {
                if (r == null) {
                    y += font.lineHeight;
                    continue;
                }
                String name = r.name() + ": ";
                int w = font.width(name) + font.width(r.value());
                int x = side == 0 ? 2 : screenW - 2 - w;
                if (F3Config.backgroundColor >>> 24 != 0) {
                    TrackerHud.rect(g, x - 1, y - 1, x + w + 1, y + font.lineHeight - 1, F3Config.backgroundColor);
                }
                g.text(font, name, x, y, r.nameColor(), F3Config.shadow);
                g.text(font, r.value(), x + font.width(name), y, r.valueColor(), F3Config.shadow);
                y += font.lineHeight;
            }
            pose.popMatrix();
        }
        pose.popMatrix();
    }

    // ------------------------------------------------------------------ auto F3

    private static Object lastLevel = null;

    /** Opens F3 when you join a world (if wanted). */
    static void tick(Minecraft mc) {
        if (mc.level == lastLevel) return;
        boolean joined = lastLevel == null && mc.level != null;
        lastLevel = mc.level;
        if (!joined || !F3Config.enabled || !F3Config.autoF3 || overlayVisible(mc)) return;
        try {
            Object entries = entries(mc);
            if (entries == null) return;
            Field f = entries.getClass().getDeclaredField("isOverlayVisible");
            f.setAccessible(true);
            f.setBoolean(entries, true);
            Method rebuild = entries.getClass().getMethod("rebuildCurrentList");
            rebuild.invoke(entries);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // F3 stays closed
        }
    }
}
