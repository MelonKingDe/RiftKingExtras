package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.ArrayList;
import java.util.List;

/** The command keybinds in the client style: add, edit, set the key, switch on/off, delete. */
public class KeybindsPage extends ClientPage {
    private static final String[] MODIFIERS = {"No modifier", "Shift", "Ctrl", "Alt"};

    private KeybindConfig.Bind capture = null;    // the bind that waits for a key
    private KeybindConfig.Bind editing = null;    // the bind whose command is in the field
    private boolean confirmReset = false;

    public KeybindsPage(Screen parent) {
        super(parent, "Command Keybinds");
    }

    @Override
    protected void build() {
        field("command", "Command(s), e.g. wardrobe  or  warp garden; pets", "", 120);
    }

    @Override
    protected void onEnter() {
        addOrSave();
    }

    private void addOrSave() {
        String command = text("command");
        while (command.startsWith("/")) command = command.substring(1).trim();
        if (command.isEmpty()) {
            error("Type a command first.");
            return;
        }
        if (editing != null) {
            editing.command = command;
            ok("Saved: " + command);
            editing = null;
        } else {
            if (KeybindConfig.binds.size() >= KeybindConfig.MAX_BINDS) {
                error("Maximum of " + KeybindConfig.MAX_BINDS + " keybinds.");
                return;
            }
            KeybindConfig.Bind bind = new KeybindConfig.Bind(command);
            KeybindConfig.binds.add(bind);
            startCapture(bind);
            ok("Added. Now press the key for /" + command + "  (Esc = no key)");
        }
        setText("command", "");
        KeybindConfig.save();
    }

    private void startCapture(KeybindConfig.Bind bind) {
        capture = bind;
        CommandKeybinds.capturing = true;
        if (getFocused() != null) setFocused(null);
    }

    private void endCapture() {
        capture = null;
        CommandKeybinds.capturing = false;
        KeybindConfig.save();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (capture != null) {
            int key = event.key();
            if (key == 256) { // Escape: no key
                capture.key = KeybindConfig.NONE;
            } else if (key == 340 || key == 344 || key == 341 || key == 345 || key == 342 || key == 346) {
                return true; // a modifier alone is no key: wait for the real one
            } else {
                capture.key = key;
            }
            ok("/" + capture.command + "  ->  " + CommandKeybinds.keyName(capture.key, capture.modifier));
            endCapture();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (capture != null && event.button() >= 2) { // middle and side buttons can be keys too
            capture.key = CommandKeybinds.MOUSE_OFFSET + event.button();
            ok("/" + capture.command + "  ->  " + CommandKeybinds.keyName(capture.key, capture.modifier));
            endCapture();
            return true;
        }
        if (capture != null && event.button() == 0) {
            endCapture(); // a click somewhere else stops waiting
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    protected int drawRows(GuiGraphicsExtractor g, int x0, int x1, int y, int mouseX, int mouseY) {
        int start = y;

        // global switches
        card(g, x0, x1, y, 24);
        label(g, "Command keybinds", x0 + 8, y + 8, 0xFFFFFFFF);
        switchAt(g, "kbOn", x1 - 8 - 24, y + 6, KeybindConfig.enabled, () -> {
            KeybindConfig.enabled = !KeybindConfig.enabled;
            KeybindConfig.save();
        });
        y += 28;
        card(g, x0, x1, y, 24);
        label(g, "Allow all binds while a menu is open", x0 + 8, y + 8, 0xFFFFFFFF);
        switchAt(g, "kbGui", x1 - 8 - 24, y + 6, KeybindConfig.allowAllInGui, () -> {
            KeybindConfig.allowAllInGui = !KeybindConfig.allowAllInGui;
            KeybindConfig.save();
        });
        y += 30;

        // add / edit
        y += heading(g, editing != null ? "Edit the command" : "Add a keybind", x0, y);
        card(g, x0, x1, y, 24);
        String action = editing != null ? "Save" : "Add";
        int actionX = buttonRight(g, x1 - 6, y + 4, action, mouseX, mouseY, this::addOrSave);
        if (editing != null) {
            actionX = buttonRight(g, actionX - 4, y + 4, "Cancel", mouseX, mouseY, () -> {
                editing = null;
                setText("command", "");
            });
        }
        fieldAt("command", x0 + 6, y + 4, actionX - 6 - (x0 + 6));
        y += 28;
        label(g, "Several commands: separate them with ;   The / is optional.", x0 + 2, y + 1, TrackerHud.MUTED);
        y += 14;

        // the binds
        List<KeybindConfig.Bind> list = new ArrayList<>(KeybindConfig.binds);
        y += heading(g, "Keybinds (" + list.size() + ")", x0, y);
        if (list.isEmpty()) {
            card(g, x0, x1, y, 24);
            label(g, "No keybinds yet.", x0 + 8, y + 8, TrackerHud.MUTED);
            y += 28;
        }
        for (int i = 0; i < list.size(); i++) {
            KeybindConfig.Bind bind = list.get(i);
            boolean waiting = capture == bind;
            card(g, x0, x1, y, 46);
            TrackerHud.rect(g, x0, y + 3, x0 + 3, y + 43, bind.enabled ? Theme.tint(ACCENT) : 0xFF3A3A44);

            // line 1: command, edit, delete
            int deleteX = buttonRight(g, x1 - 6, y + 4, "Delete", mouseX, mouseY, () -> {
                KeybindConfig.binds.remove(bind);
                if (editing == bind) editing = null;
                if (capture == bind) endCapture();
                KeybindConfig.save();
                ok("Deleted /" + bind.command);
            });
            int editX = buttonRight(g, deleteX - 4, y + 4, "Edit", mouseX, mouseY, () -> {
                editing = bind;
                setText("command", bind.command);
            });
            label(g, ellipsize("/" + bind.command, editX - 8 - (x0 + 10)), x0 + 10, y + 8,
                    bind.enabled ? 0xFFFFFFFF : TrackerHud.MUTED);

            // line 2: key, modifier, in menus, on/off
            int ly = y + 25;
            String keyText = waiting ? "> press a key <" : CommandKeybinds.keyName(bind.key, 0);
            int keyW = Math.max(70, this.font.width(keyText) + 16);
            drawButton(g, x0 + 10, ly, keyW, 16, keyText, waiting || (inside(mouseX, mouseY, x0 + 10, ly, keyW, 16) && inView(mouseY)), true);
            hit(x0 + 10, ly, keyW, 16, () -> startCapture(bind));

            int modX = x0 + 10 + keyW + 6;
            final int mod = bind.modifier;
            selectorRight(g, modX + 90, ly, 90, MODIFIERS[mod], mouseX, mouseY, true, () -> {
                bind.modifier = (mod + 3) % 4;
                KeybindConfig.save();
            }, () -> {
                bind.modifier = (mod + 1) % 4;
                KeybindConfig.save();
            });

            switchAt(g, "on" + System.identityHashCode(bind), x1 - 8 - 24, ly + 2, bind.enabled, () -> {
                bind.enabled = !bind.enabled;
                KeybindConfig.save();
            });
            int guiSwitchX = x1 - 8 - 24 - 10 - 24;
            switchAt(g, "gui" + System.identityHashCode(bind), guiSwitchX, ly + 2, bind.inGui || KeybindConfig.allowAllInGui, () -> {
                bind.inGui = !bind.inGui;
                KeybindConfig.save();
            });
            String guiLabel = "In menus";
            int guiLabelX = guiSwitchX - 6 - this.font.width(guiLabel);
            if (guiLabelX > modX + 96) label(g, guiLabel, guiLabelX, ly + 4, TrackerHud.MUTED);
            y += 50;
        }

        // reset
        y += 4;
        card(g, x0, x1, y, 24);
        label(g, "Delete all keybinds", x0 + 8, y + 8, TrackerHud.MUTED);
        buttonRight(g, x1 - 6, y + 4, confirmReset ? "Click again to delete all" : "Reset", mouseX, mouseY, () -> {
            if (!confirmReset) {
                confirmReset = true;
                return;
            }
            confirmReset = false;
            KeybindConfig.binds.clear();
            editing = null;
            KeybindConfig.save();
            ok("All keybinds deleted.");
        });
        y += 28;
        return y - start;
    }

    @Override
    protected void saveFields() {
        if (capture != null) endCapture();
        KeybindConfig.save();
    }
}
