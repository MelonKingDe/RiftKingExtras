package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** The players to compare with (up to 6), each with his own collection, in the client style. */
public class PlayersPage extends ClientPage {
    private static final Pattern VALID_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
    private static String newSlug = "";

    public PlayersPage(Screen parent) {
        super(parent, "Players");
    }

    private static String collectionName(String slug) {
        TrackedCollection c = CollectionTracker.bySlug(slug);
        return c == null ? "-" : c.name;
    }

    /** The collection before or after the given one in the tracked list (wraps around). */
    private static String step(String current, int delta) {
        List<TrackedCollection> list = new ArrayList<>(RkeConfig.collections);
        if (list.isEmpty()) return "";
        int index = 0;
        for (int i = 0; i < list.size(); i++) if (list.get(i).slug.equals(current)) index = i;
        return list.get(((index + delta) % list.size() + list.size()) % list.size()).slug;
    }

    @Override
    protected void build() {
        field("name", "Player name", "", 16);
        if (CollectionTracker.bySlug(newSlug) == null && !RkeConfig.collections.isEmpty()) {
            newSlug = RkeConfig.collections.get(0).slug;
        }
    }

    @Override
    protected void onEnter() {
        add();
    }

    private void add() {
        String name = text("name");
        if (RkeConfig.collections.isEmpty()) {
            error("Track a collection first.");
        } else if (!VALID_NAME.matcher(name).matches()) {
            error("Invalid name (letters, digits or _).");
        } else if (TrackedPlayers.contains(name)) {
            error(name + " is already tracked.");
        } else if (RkeConfig.players.size() >= RkeConfig.MAX_PLAYERS) {
            error("Maximum of " + RkeConfig.MAX_PLAYERS + " players.");
        } else {
            TrackedPlayers.add(name, newSlug);
            setText("name", "");
            ok(name + " added.");
        }
    }

    @Override
    protected int drawRows(GuiGraphicsExtractor g, int x0, int x1, int y, int mouseX, int mouseY) {
        int start = y;
        boolean several = RkeConfig.collections.size() > 1;

        y += heading(g, "Add a player", x0, y);
        card(g, x0, x1, y, 46);
        fieldAt("name", x0 + 6, y + 4, x1 - x0 - 6 - 6 - 60);
        button(g, x1 - 6 - 54, y + 4, 54, "Add", mouseX, mouseY, RkeConfig.players.size() < RkeConfig.MAX_PLAYERS, this::add);
        label(g, "Collection", x0 + 8, y + 30, TrackerHud.MUTED);
        selectorRight(g, x1 - 6, y + 26, 150, collectionName(newSlug), mouseX, mouseY, several,
                () -> newSlug = step(newSlug, -1), () -> newSlug = step(newSlug, 1));
        y += 52;

        List<RkeConfig.PlayerEntry> entries = new ArrayList<>(RkeConfig.players);
        y += heading(g, "Tracked (" + entries.size() + " / " + RkeConfig.MAX_PLAYERS + ")", x0, y);
        if (entries.isEmpty()) {
            card(g, x0, x1, y, 24);
            label(g, "No players yet.", x0 + 8, y + 8, TrackerHud.MUTED);
            y += 28;
        }
        List<TrackedPlayers.Info> infos = TrackedPlayers.infos();
        for (RkeConfig.PlayerEntry entry : entries) {
            String name = entry.name;
            String slug = TrackedPlayers.slugOf(entry);
            TrackedPlayers.Info info = null;
            for (TrackedPlayers.Info i : infos) if (i.name.equalsIgnoreCase(name)) info = i;

            card(g, x0, x1, y, 24);
            label(g, name, x0 + 8, y + 8, 0xFFFFFFFF);
            int removeX = buttonRight(g, x1 - 6, y + 4, "Remove", mouseX, mouseY, () -> {
                TrackedPlayers.remove(name);
                ok(name + " removed.");
            });
            int selX = selectorRight(g, removeX - 4, y + 4, 130, collectionName(slug), mouseX, mouseY, several,
                    () -> TrackedPlayers.setCollection(name, step(slug, -1)),
                    () -> TrackedPlayers.setCollection(name, step(slug, 1)));
            String status = info == null ? "" : info.amount >= 0 ? "ok" : info.status;
            int sx = x0 + 8 + this.font.width(name) + 8;
            if (sx + 20 < selX - 4) label(g, ellipsize(status, selX - 4 - sx), sx, y + 8,
                    "ok".equals(status) ? TrackerHud.GREEN : TrackerHud.MUTED);
            y += 28;
        }
        return y - start;
    }

    @Override
    protected void saveFields() {
        RkeConfig.save();
    }
}
