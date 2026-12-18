package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Settings of the collection race in the client style. */
public class RacePage extends ClientPage {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    public RacePage(Screen parent) {
        super(parent, "Collection Race");
    }

    @Override
    protected void build() {
        field("collection", "e.g. Timite", RaceConfig.collection, 40);
        field("rival", "player, top or #2 (several: a, #3)", RaceConfig.rival, 80);
        field("deadline", "dd.MM.yyyy", RaceConfig.SHOWN.format(RaceConfig.deadlineDate()), 10);
    }

    @Override
    protected void onEnter() {
        apply();
    }

    /** Stores the fields; returns false (with a message) if the date is wrong. */
    private boolean store() {
        String collection = text("collection");
        if (!collection.isEmpty()) RaceConfig.collection = collection;
        RaceConfig.rival = text("rival").isEmpty() ? "top" : text("rival");
        LocalDate date = RaceConfig.parseTyped(text("deadline"));
        if (date == null) {
            error("Wrong date: use dd.MM.yyyy");
            RaceConfig.save();
            return false;
        }
        RaceConfig.deadline = date.toString();
        RaceConfig.save();
        return true;
    }

    private void apply() {
        if (store()) {
            CollectionApi.raceRefreshNow();
            ok("Saved. Updating...");
        }
    }

    @Override
    protected int drawRows(GuiGraphicsExtractor g, int x0, int x1, int y, int mouseX, int mouseY) {
        int start = y;
        int fieldW = Math.min(200, (x1 - x0) / 2);

        card(g, x0, x1, y, 24);
        label(g, "Collection race HUD", x0 + 8, y + 8, 0xFFFFFFFF);
        switchAt(g, "race", x1 - 8 - 24, y + 6, RaceConfig.enabled, () -> {
            RaceConfig.enabled = !RaceConfig.enabled;
            RaceConfig.save();
            if (RaceConfig.enabled) CollectionApi.raceRefreshNow();
        });
        y += 30;

        y += heading(g, "The race", x0, y);
        String[][] rows = {{"collection", "Collection"}, {"rival", "Rival"}, {"deadline", "Goal date"}};
        for (String[] row : rows) {
            card(g, x0, x1, y, 24);
            label(g, row[1], x0 + 8, y + 8, 0xFFFFFFFF);
            fieldAt(row[0], x1 - 6 - fieldW, y + 4, fieldW);
            y += 28;
        }
        card(g, x0, x1, y, 24);
        button(g, x0 + 6, y + 4, 150, "Apply and update now", mouseX, mouseY, true, this::apply);
        buttonRight(g, x1 - 6, y + 4, "Move HUD", mouseX, mouseY, () -> {
            store();
            this.minecraft.gui.setScreen(new HudEditScreen(this, HudKind.RACE));
        });
        y += 30;

        // what the last update found
        y += heading(g, "Last update", x0, y);
        CollectionRace.View view = CollectionRace.view();
        card(g, x0, x1, y, 24);
        String status;
        int color = TrackerHud.MUTED;
        if (view == null) {
            status = RaceConfig.enabled ? "Waiting for the first update..." : "Switch the HUD on to start.";
        } else if (view.error() != null) {
            status = "Error: " + view.error();
            color = TrackerHud.RED;
        } else {
            String time = java.time.Instant.ofEpochMilli(view.updatedMs()).atZone(java.time.ZoneId.systemDefault()).format(TIME);
            status = view.title() + " against " + view.rivalName() + "  -  " + time;
            color = TrackerHud.GREEN;
        }
        label(g, ellipsize(status, x1 - x0 - 16), x0 + 8, y + 8, color);
        y += 28;
        return y - start;
    }

    @Override
    protected void saveFields() {
        store();
    }
}
