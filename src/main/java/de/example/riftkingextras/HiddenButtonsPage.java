package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

import java.util.ArrayList;
import java.util.List;

/** Which buttons of the title screen and the pause menu are hidden. */
public class HiddenButtonsPage extends ClientPage {
    public HiddenButtonsPage(Screen parent) {
        super(parent, "Hidden menu buttons");
    }

    @Override
    protected void build() {
        field("name", "Button text, e.g. Minecraft Realms", "", 40);
    }

    @Override
    protected void onEnter() {
        add();
    }

    private void add() {
        String name = text("name");
        if (name.isEmpty()) return;
        if (!MiscConfig.seenButtons.contains(name)) MiscConfig.seenButtons.add(name);
        if (!MiscConfig.hiddenButtons.contains(name)) MiscConfig.hiddenButtons.add(name);
        MiscConfig.save();
        setText("name", "");
        ok("\"" + name + "\" is hidden now.");
    }

    @Override
    protected int drawRows(GuiGraphicsExtractor g, int x0, int x1, int y, int mouseX, int mouseY) {
        int start = y;
        card(g, x0, x1, y, 24);
        label(g, "Hide the selected buttons", x0 + 8, y + 8, 0xFFFFFFFF);
        switchAt(g, "hb", x1 - 8 - 24, y + 6, MiscConfig.hideButtons, () -> {
            MiscConfig.hideButtons = !MiscConfig.hideButtons;
            MiscConfig.save();
        });
        y += 30;
        label(g, "Takes effect the next time the title screen or the pause menu opens.", x0 + 2, y, TrackerHud.MUTED);
        y += 14;

        y += heading(g, "Add a button by its text", x0, y);
        card(g, x0, x1, y, 24);
        fieldAt("name", x0 + 6, y + 4, x1 - x0 - 6 - 6 - 60);
        button(g, x1 - 6 - 54, y + 4, 54, "Add", mouseX, mouseY, true, this::add);
        y += 30;

        y += heading(g, "Buttons (switch on = hidden)", x0, y);
        List<String> names = new ArrayList<>(MiscConfig.seenButtons);
        for (String name : names) {
            card(g, x0, x1, y, 22);
            boolean hidden = MiscConfig.hiddenButtons.contains(name);
            label(g, ellipsize(name, x1 - x0 - 60), x0 + 8, y + 7, hidden ? 0xFFFFFFFF : TrackerHud.MUTED);
            switchAt(g, "btn" + name, x1 - 8 - 24, y + 5, hidden, () -> {
                if (!MiscConfig.hiddenButtons.remove(name)) MiscConfig.hiddenButtons.add(name);
                MiscConfig.save();
            });
            y += 25;
        }
        return y - start;
    }

    @Override
    protected void saveFields() {
        MiscConfig.save();
    }
}
