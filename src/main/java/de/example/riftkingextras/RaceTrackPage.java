package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

/** Add or change an extra race track for the graph: a collection and one or more rivals. */
public class RaceTrackPage extends ClientPage {
    private final int index; // -1 = new

    public RaceTrackPage(Screen parent, int index) {
        super(parent, index < 0 ? "New race track" : "Race track");
        this.index = index;
    }

    private RaceConfig.Track track() {
        return index >= 0 && index < RaceConfig.tracks.size() ? RaceConfig.tracks.get(index) : null;
    }

    @Override
    protected void build() {
        RaceConfig.Track t = track();
        field("collection", "e.g. Wilted Berberis", t == null ? "" : t.collection, 40);
        field("rivals", "e.g. #2, #3 or Dinofeet_", t == null ? "#2" : t.rivals, 120);
    }

    @Override
    protected void onEnter() {
        save();
    }

    private void save() {
        String collection = text("collection").trim(), rivals = text("rivals").trim();
        if (collection.isEmpty()) {
            error("Type a collection.");
            return;
        }
        if (rivals.isEmpty()) rivals = "top";
        RaceConfig.Track t = track();
        if (t == null) RaceConfig.tracks.add(new RaceConfig.Track(collection, rivals));
        else {
            t.collection = collection;
            t.rivals = rivals;
        }
        RaceConfig.save();
        CollectionApi.raceRefreshNow();
        this.minecraft.gui.setScreen(parent);
    }

    @Override
    protected int drawRows(GuiGraphicsExtractor g, int x0, int x1, int y, int mouseX, int mouseY) {
        int start = y;
        int fieldW = Math.min(220, (x1 - x0) * 3 / 5);
        y += heading(g, "Track", x0, y);
        String[][] rows = {{"collection", "Collection"}, {"rivals", "Rivals"}};
        for (String[] row : rows) {
            card(g, x0, x1, y, 24);
            label(g, row[1], x0 + 8, y + 8, 0xFFFFFFFF);
            fieldAt(row[0], x1 - 6 - fieldW, y + 4, fieldW);
            y += 28;
        }
        label(g, "Rivals: player names, top (the number 1) or a rank like #2.", x0 + 2, y + 2, TrackerHud.MUTED);
        label(g, "Several with commas: #2, #3. The history starts with the next update.", x0 + 2, y + 12, TrackerHud.MUTED);
        y += 28;
        card(g, x0, x1, y, 24);
        button(g, x0 + 6, y + 4, 90, "Save", mouseX, mouseY, true, this::save);
        if (track() != null) {
            buttonRight(g, x1 - 6, y + 4, "Delete track", mouseX, mouseY, () -> {
                RaceConfig.tracks.remove(index);
                RaceConfig.save();
                this.minecraft.gui.setScreen(parent);
            });
        }
        y += 30;
        return y - start;
    }
}
