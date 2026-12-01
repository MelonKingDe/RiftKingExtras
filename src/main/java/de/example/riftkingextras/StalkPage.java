package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

import java.util.ArrayList;
import java.util.regex.Pattern;

/** Settings of the stalking HUD in the client style: API key, players, interval, chat messages. */
public class StalkPage extends ClientPage {
    private static final Pattern VALID_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
    private static final int[] INTERVALS = {30, 60, 120, 300};

    public StalkPage(Screen parent) {
        super(parent, "Stalking");
    }

    @Override
    protected void build() {
        field("key", "Hypixel API key", StalkConfig.apiKey, 64);
        field("name", "Player name", "", 16);
    }

    @Override
    protected void onEnter() {
        if (!text("name").isEmpty()) add();
        else saveKey();
    }

    private void saveKey() {
        StalkConfig.apiKey = text("key");
        StalkConfig.save();
        Stalker.refreshNow();
        ok(StalkConfig.apiKey.isEmpty() ? "API key removed." : "API key saved. Checking...");
    }

    private void add() {
        String name = text("name");
        if (!VALID_NAME.matcher(name).matches()) {
            error("Invalid name (letters, digits or _).");
            return;
        }
        for (String n : StalkConfig.names) {
            if (n.equalsIgnoreCase(name)) {
                error(name + " is already in the list.");
                return;
            }
        }
        if (StalkConfig.names.size() >= StalkConfig.MAX_NAMES) {
            error("Maximum of " + StalkConfig.MAX_NAMES + " players.");
            return;
        }
        StalkConfig.names.add(name);
        StalkConfig.save();
        setText("name", "");
        Stalker.refreshNow();
        ok(name + " added.");
    }

    private static int intervalIndex() {
        for (int i = 0; i < INTERVALS.length; i++) if (INTERVALS[i] == StalkConfig.intervalSeconds) return i;
        return 1;
    }

    @Override
    protected int drawRows(GuiGraphicsExtractor g, int x0, int x1, int y, int mouseX, int mouseY) {
        int start = y;

        card(g, x0, x1, y, 24);
        label(g, "Stalking HUD", x0 + 8, y + 8, 0xFFFFFFFF);
        switchAt(g, "stalk", x1 - 8 - 24, y + 6, StalkConfig.enabled, () -> {
            StalkConfig.enabled = !StalkConfig.enabled;
            StalkConfig.save();
            if (StalkConfig.enabled) Stalker.refreshNow();
        });
        y += 28;
        card(g, x0, x1, y, 24);
        label(g, "Chat message when something changes", x0 + 8, y + 8, 0xFFFFFFFF);
        switchAt(g, "stalkchat", x1 - 8 - 24, y + 6, StalkConfig.chatOnChange, () -> {
            StalkConfig.chatOnChange = !StalkConfig.chatOnChange;
            StalkConfig.save();
        });
        y += 28;
        card(g, x0, x1, y, 24);
        label(g, "Check every", x0 + 8, y + 8, 0xFFFFFFFF);
        int index = intervalIndex();
        selectorRight(g, x1 - 6, y + 4, 90, INTERVALS[index] + " s", mouseX, mouseY, true, () -> {
            StalkConfig.intervalSeconds = INTERVALS[(index - 1 + INTERVALS.length) % INTERVALS.length];
            StalkConfig.save();
        }, () -> {
            StalkConfig.intervalSeconds = INTERVALS[(index + 1) % INTERVALS.length];
            StalkConfig.save();
        });
        y += 28;
        card(g, x0, x1, y, 24);
        button(g, x0 + 6, y + 4, 90, "Update now", mouseX, mouseY, true, () -> {
            Stalker.refreshNow();
            ok("Checking...");
        });
        buttonRight(g, x1 - 6, y + 4, "Move HUD", mouseX, mouseY,
                () -> this.minecraft.gui.setScreen(new HudEditScreen(this, HudKind.STALK)));
        y += 30;

        // API key
        y += heading(g, "Hypixel API key (developer.hypixel.net)", x0, y);
        card(g, x0, x1, y, 24);
        int saveX = buttonRight(g, x1 - 6, y + 4, "Save", mouseX, mouseY, this::saveKey);
        fieldAt("key", x0 + 6, y + 4, saveX - 6 - (x0 + 6));
        y += 28;
        String problem = Stalker.keyProblem();
        if (!problem.isEmpty()) {
            label(g, problem, x0 + 4, y + 1, TrackerHud.RED);
            y += 12;
        }
        y += 4;

        // players
        y += heading(g, "Players (" + StalkConfig.names.size() + " / " + StalkConfig.MAX_NAMES + ")", x0, y);
        card(g, x0, x1, y, 24);
        fieldAt("name", x0 + 6, y + 4, x1 - x0 - 6 - 6 - 60);
        button(g, x1 - 6 - 54, y + 4, 54, "Add", mouseX, mouseY, StalkConfig.names.size() < StalkConfig.MAX_NAMES, this::add);
        y += 28;
        for (String name : new ArrayList<>(StalkConfig.names)) {
            Stalker.Info info = null;
            for (Stalker.Info i : Stalker.infos()) if (i.name.equalsIgnoreCase(name)) info = i;
            card(g, x0, x1, y, 24);
            int color = info == null ? TrackerHud.MUTED : switch (info.state) {
                case ONLINE -> TrackerHud.GREEN;
                case OFFLINE -> TrackerHud.RED;
                default -> TrackerHud.MUTED;
            };
            TrackerHud.rrect(g, x0 + 8, y + 9, x0 + 13, y + 14, color);
            label(g, name, x0 + 18, y + 8, 0xFFFFFFFF);
            int removeX = buttonRight(g, x1 - 6, y + 4, "Remove", mouseX, mouseY, () -> {
                StalkConfig.names.removeIf(n -> n.equalsIgnoreCase(name));
                Stalker.forget(name);
                StalkConfig.save();
                ok(name + " removed.");
            });
            String where = info == null ? "" : info.state == Stalker.State.ONLINE ? info.where
                    : info.state == Stalker.State.OFFLINE ? "Offline" : info.error;
            int wx = x0 + 18 + this.font.width(name) + 8;
            label(g, ellipsize(where, removeX - 6 - wx), wx, y + 8, TrackerHud.MUTED);
            y += 28;
        }
        label(g, "Players who hid their online status in the Hypixel API always look offline.", x0 + 2, y + 2, TrackerHud.MUTED);
        y += 14;
        return y - start;
    }

    @Override
    protected void saveFields() {
        StalkConfig.apiKey = text("key");
        StalkConfig.save();
    }
}
