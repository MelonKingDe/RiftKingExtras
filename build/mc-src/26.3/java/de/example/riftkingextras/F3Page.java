package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

import java.util.List;

/** Settings of the better F3 screen: general options and the modules (order, side, colors, lines). */
public class F3Page extends ClientPage {
    private static final int[] COLORS = {0xFFFFFFFF, 0xFFA0A0A0, 0xFFB060FF, 0xFF82AAFF, 0xFF89DDFF, 0xFF7FDBCA,
            0xFFC3E88D, 0xFFFFCB6B, 0xFFF78C6C, 0xFFFF5370, 0xFFC792EA};
    private static final int[] SPEEDS = {50, 75, 100, 150, 200, 300};
    private static final int[] SCALES = {60, 70, 80, 90, 100, 110, 125, 150};
    private static final int[] BACKGROUNDS = {0x00000000, 0x6F505050, 0x90000000, 0xC0101016, 0x6F5A2D8C};
    private static final String[] BACKGROUND_NAMES = {"None", "Grey (vanilla)", "Dark", "RiftKing", "Purple"};

    private String expanded = null; // the module whose lines are shown

    public F3Page(Screen parent) {
        super(parent, "Better F3");
    }

    private static int index(int[] values, int value) {
        for (int i = 0; i < values.length; i++) if (values[i] == value) return i;
        return 0;
    }

    private int toggleRow(GuiGraphicsExtractor g, int x0, int x1, int y, String text, String key, boolean on, Runnable flip) {
        card(g, x0, x1, y, 22);
        label(g, text, x0 + 8, y + 7, 0xFFFFFFFF);
        switchAt(g, key, x1 - 8 - 24, y + 5, on, () -> {
            flip.run();
            F3Config.save();
        });
        return 25;
    }

    private int swatches(GuiGraphicsExtractor g, int x, int y, int current, java.util.function.IntConsumer set) {
        for (int c : COLORS) {
            final int color = c;
            TrackerHud.rrect(g, x, y, x + 10, y + 10, color);
            if (color == current) TrackerHud.border(g, x - 1, y - 1, x + 11, y + 11, 0xFFFFFFFF);
            hit(x, y, 10, 10, () -> {
                set.accept(color);
                F3Config.save();
            });
            x += 13;
        }
        return x;
    }

    @Override
    protected int drawRows(GuiGraphicsExtractor g, int x0, int x1, int y, int mouseX, int mouseY) {
        int start = y;

        y += heading(g, "General", x0, y);
        y += toggleRow(g, x0, x1, y, "Use the better F3 screen", "f3on", F3Config.enabled, () -> F3Config.enabled = !F3Config.enabled);
        y += toggleRow(g, x0, x1, y, "Open F3 when joining a world", "f3auto", F3Config.autoF3, () -> F3Config.autoF3 = !F3Config.autoF3);
        y += toggleRow(g, x0, x1, y, "Text shadow", "f3shadow", F3Config.shadow, () -> F3Config.shadow = !F3Config.shadow);
        y += toggleRow(g, x0, x1, y, "Empty line after every module", "f3space", F3Config.spaceEveryModule,
                () -> F3Config.spaceEveryModule = !F3Config.spaceEveryModule);
        y += toggleRow(g, x0, x1, y, "Slide animation", "f3anim", F3Config.animations, () -> F3Config.animations = !F3Config.animations);
        y += toggleRow(g, x0, x1, y, "Hide the sidebar while F3 is open", "f3sb", F3Config.hideSidebar, () -> F3Config.hideSidebar = !F3Config.hideSidebar);
        y += toggleRow(g, x0, x1, y, "Hide the boss bar while F3 is open", "f3boss", F3Config.hideBossbar, () -> F3Config.hideBossbar = !F3Config.hideBossbar);

        card(g, x0, x1, y, 22);
        label(g, "Animation speed", x0 + 8, y + 7, 0xFFFFFFFF);
        int si = index(SPEEDS, F3Config.animationSpeed);
        selectorRight(g, x1 - 6, y + 3, 100, SPEEDS[si] + " %", mouseX, mouseY, true, () -> {
            F3Config.animationSpeed = SPEEDS[(si - 1 + SPEEDS.length) % SPEEDS.length];
            F3Config.save();
        }, () -> {
            F3Config.animationSpeed = SPEEDS[(si + 1) % SPEEDS.length];
            F3Config.save();
        });
        y += 25;
        card(g, x0, x1, y, 22);
        label(g, "Text size", x0 + 8, y + 7, 0xFFFFFFFF);
        int fi = index(SCALES, F3Config.fontScale);
        selectorRight(g, x1 - 6, y + 3, 100, SCALES[fi] + " %", mouseX, mouseY, true, () -> {
            F3Config.fontScale = SCALES[(fi - 1 + SCALES.length) % SCALES.length];
            F3Config.save();
        }, () -> {
            F3Config.fontScale = SCALES[(fi + 1) % SCALES.length];
            F3Config.save();
        });
        y += 25;
        card(g, x0, x1, y, 22);
        label(g, "Background", x0 + 8, y + 7, 0xFFFFFFFF);
        int bi = index(BACKGROUNDS, F3Config.backgroundColor);
        selectorRight(g, x1 - 6, y + 3, 120, BACKGROUND_NAMES[bi], mouseX, mouseY, true, () -> {
            F3Config.backgroundColor = BACKGROUNDS[(bi - 1 + BACKGROUNDS.length) % BACKGROUNDS.length];
            F3Config.save();
        }, () -> {
            F3Config.backgroundColor = BACKGROUNDS[(bi + 1) % BACKGROUNDS.length];
            F3Config.save();
        });
        y += 30;

        // modules
        y += heading(g, "Modules (top to bottom)", x0, y);
        card(g, x0, x1, y, 22);
        button(g, x0 + 6, y + 3, 100, "Add empty line", mouseX, mouseY, true, () -> {
            F3Config.modules.add(new F3Config.Module("space", 0, 0xFFFFFFFF));
            F3Config.save();
            ok("Empty line added at the bottom of the left side.");
        });
        buttonRight(g, x1 - 6, y + 3, "Reset modules", mouseX, mouseY, () -> {
            F3Config.resetModules();
            F3Config.save();
            ok("Modules reset.");
        });
        y += 27;

        List<F3Config.Module> list = F3Config.modules;
        for (int i = 0; i < list.size(); i++) {
            final int index = i;
            F3Config.Module m = list.get(i);
            boolean space = m.id.equals("space");
            card(g, x0, x1, y, 22);
            TrackerHud.rect(g, x0, y + 3, x0 + 3, y + 19, m.enabled ? m.nameColor : 0xFF3A3A44);
            button(g, x0 + 6, y + 3, 16, "^", mouseX, mouseY, i > 0, () -> move(index, -1));
            button(g, x0 + 24, y + 3, 16, "v", mouseX, mouseY, i < list.size() - 1, () -> move(index, 1));
            String title = F3Modules.TITLES.getOrDefault(m.id, m.id);
            label(g, ellipsize(title, 110), x0 + 46, y + 7, m.enabled ? 0xFFFFFFFF : TrackerHud.MUTED);

            int right = x1 - 8;
            switchAt(g, "mod" + i + m.id, right - 24, y + 5, m.enabled, () -> {
                m.enabled = !m.enabled;
                F3Config.save();
            });
            right -= 24 + 6;
            right = selectorRight(g, right, y + 3, 60, m.side == 0 ? "Left" : "Right", mouseX, mouseY, true, () -> {
                m.side = 1 - m.side;
                F3Config.save();
            }, () -> {
                m.side = 1 - m.side;
                F3Config.save();
            }) - 4;
            if (space) {
                buttonRight(g, right, y + 3, "Remove", mouseX, mouseY, () -> {
                    F3Config.modules.remove(m);
                    F3Config.save();
                });
            } else {
                boolean open = m.id.equals(expanded);
                buttonRight(g, right, y + 3, open ? "Close" : "Edit", mouseX, mouseY, () -> expanded = open ? null : m.id);
            }
            y += 25;

            // the opened module: colors and lines
            if (!space && m.id.equals(expanded)) {
                card(g, x0 + 12, x1, y, 20);
                label(g, "Name color", x0 + 20, y + 6, TrackerHud.MUTED);
                swatches(g, x0 + 100, y + 5, m.nameColor, c -> m.nameColor = c);
                y += 23;
                card(g, x0 + 12, x1, y, 20);
                label(g, "Value color", x0 + 20, y + 6, TrackerHud.MUTED);
                swatches(g, x0 + 100, y + 5, m.valueColor, c -> m.valueColor = c);
                y += 23;
                for (String key : F3Modules.LINE_KEYS.getOrDefault(m.id, new String[0])) {
                    card(g, x0 + 12, x1, y, 20);
                    boolean on = !m.hiddenLines.contains(key);
                    label(g, "Line: " + key, x0 + 20, y + 6, on ? 0xFFFFFFFF : TrackerHud.MUTED);
                    switchAt(g, "line" + m.id + key, x1 - 8 - 24, y + 4, on, () -> {
                        if (!m.hiddenLines.remove(key)) m.hiddenLines.add(key);
                        F3Config.save();
                    });
                    y += 23;
                }
                y += 4;
            }
        }
        return y - start;
    }

    private static void move(int index, int delta) {
        List<F3Config.Module> list = F3Config.modules;
        int target = index + delta;
        if (target < 0 || target >= list.size()) return;
        F3Config.Module a = list.get(index);
        list.set(index, list.get(target));
        list.set(target, a);
        F3Config.save();
    }

    @Override
    protected void saveFields() {
        F3Config.save();
    }
}
