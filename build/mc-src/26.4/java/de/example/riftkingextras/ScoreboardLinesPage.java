package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

import java.util.List;

/** The lines of the scoreboard and their order, in the client style: switch, up / down, separators. */
public class ScoreboardLinesPage extends ClientPage {
    public ScoreboardLinesPage(Screen parent) {
        super(parent, "Scoreboard lines");
    }

    private static void move(int index, int delta) {
        List<ScoreboardConfig.Entry> list = ScoreboardConfig.entries;
        int target = index + delta;
        if (target < 0 || target >= list.size()) return;
        ScoreboardConfig.Entry a = list.get(index);
        list.set(index, list.get(target));
        list.set(target, a);
        ScoreboardConfig.save();
    }

    @Override
    protected int drawRows(GuiGraphicsExtractor g, int x0, int x1, int y, int mouseX, int mouseY) {
        int start = y;
        card(g, x0, x1, y, 24);
        button(g, x0 + 6, y + 4, 110, "Add separator", mouseX, mouseY, true, () -> {
            ScoreboardConfig.entries.add(new ScoreboardConfig.Entry(SbElement.SEPARATOR, true));
            ScoreboardConfig.save();
            ok("Separator added at the bottom.");
        });
        buttonRight(g, x1 - 6, y + 4, "Reset order", mouseX, mouseY, () -> {
            ScoreboardConfig.resetEntries();
            ok("Order reset.");
        });
        y += 30;

        y += heading(g, "Top to bottom as shown", x0, y);
        List<ScoreboardConfig.Entry> list = ScoreboardConfig.entries;
        for (int i = 0; i < list.size(); i++) {
            final int index = i;
            ScoreboardConfig.Entry entry = list.get(i);
            SbElement element = entry.element();
            boolean separator = element == SbElement.SEPARATOR;
            String name = element == null ? entry.kind : element.label;

            card(g, x0, x1, y, 22);
            button(g, x0 + 4, y + 3, 16, "^", mouseX, mouseY, i > 0, () -> move(index, -1));
            button(g, x0 + 22, y + 3, 16, "v", mouseX, mouseY, i < list.size() - 1, () -> move(index, 1));
            label(g, ellipsize(name, (x1 - x0) / 2), x0 + 46, y + 7, entry.enabled ? 0xFFFFFFFF : TrackerHud.MUTED);
            int right = x1 - 8;
            if (separator) {
                right = buttonRight(g, right, y + 3, "Remove", mouseX, mouseY, () -> {
                    ScoreboardConfig.entries.remove(entry);
                    ScoreboardConfig.save();
                }) - 8;
            }
            switchAt(g, "line" + i + entry.kind, right - 24, y + 5, entry.enabled, () -> {
                entry.enabled = !entry.enabled;
                ScoreboardConfig.save();
            });
            y += 25;
        }
        return y - start;
    }

    @Override
    protected void saveFields() {
        ScoreboardConfig.save();
    }
}
