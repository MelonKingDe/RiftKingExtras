package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** The tracked collections (up to 7) in the client style: add by name, see the amount, remove. */
public class CollectionsPage extends ClientPage {
    private static final Pattern VALID_NAME = Pattern.compile("[A-Za-z0-9' -]{2,32}");

    public CollectionsPage(Screen parent) {
        super(parent, "Collections");
    }

    @Override
    protected void build() {
        field("name", "Collection name, e.g. Wilted Berberis", "", 32);
    }

    @Override
    protected void onEnter() {
        add();
    }

    private void add() {
        String name = text("name");
        String slug = TrackedCollection.slugify(name);
        if (!VALID_NAME.matcher(name).matches() || slug.isEmpty()) {
            error("Invalid name (letters, digits, spaces).");
            return;
        }
        for (TrackedCollection c : RkeConfig.collections) {
            if (c.slug.equals(slug)) {
                error(c.name + " is already tracked.");
                return;
            }
        }
        if (RkeConfig.collections.size() >= RkeConfig.MAX_COLLECTIONS) {
            error("Maximum of " + RkeConfig.MAX_COLLECTIONS + " collections.");
            return;
        }
        TrackedCollection c = new TrackedCollection(name);
        c.init();
        RkeConfig.collections.add(c);
        RkeConfig.save();
        CollectionApi.syncNow();
        setText("name", "");
        ok(c.name + " added.");
    }

    @Override
    protected int drawRows(GuiGraphicsExtractor g, int x0, int x1, int y, int mouseX, int mouseY) {
        int start = y;
        y += heading(g, "Add a collection (name as on the Elite leaderboard)", x0, y);
        card(g, x0, x1, y, 24);
        fieldAt("name", x0 + 6, y + 4, x1 - x0 - 6 - 6 - 60);
        button(g, x1 - 6 - 54, y + 4, 54, "Add", mouseX, mouseY,
                RkeConfig.collections.size() < RkeConfig.MAX_COLLECTIONS, this::add);
        y += 30;

        List<TrackedCollection> list = new ArrayList<>(RkeConfig.collections);
        y += heading(g, "Tracked (" + list.size() + " / " + RkeConfig.MAX_COLLECTIONS + ")", x0, y);
        NumberFormat nf = NumberFormat.getIntegerInstance(Locale.US);
        if (list.isEmpty()) {
            card(g, x0, x1, y, 24);
            label(g, "No collections yet.", x0 + 8, y + 8, TrackerHud.MUTED);
            y += 28;
        }
        for (TrackedCollection c : list) {
            card(g, x0, x1, y, 24);
            TrackerHud.rect(g, x0, y + 3, x0 + 3, y + 21, c.colorArgb());
            String name = c.itemNames.size() > 1 ? c.name + "  (" + c.itemNames.size() + " items)" : c.name;
            label(g, ellipsize(name, (x1 - x0) / 2), x0 + 10, y + 8, 0xFFFFFFFF);
            long total = c.total();
            String amount = total >= 0 ? nf.format(total) : "loading...";
            int removeX = buttonRight(g, x1 - 6, y + 4, "Remove", mouseX, mouseY, () -> {
                RkeConfig.collections.remove(c);
                RkeConfig.save();
                CollectionApi.syncPlayersNow();
                ok(c.name + " removed.");
            });
            label(g, amount, removeX - 8 - this.font.width(amount), y + 8, TrackerHud.MUTED);
            y += 28;
        }
        return y - start;
    }

    @Override
    protected void saveFields() {
        RkeConfig.save();
    }
}
