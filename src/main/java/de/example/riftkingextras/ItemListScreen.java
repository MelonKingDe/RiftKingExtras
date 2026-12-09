package de.example.riftkingextras;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Item list (like NEU's): every SkyBlock item, searchable, with its prices; click one for its crafting recipe (from the
 * public NotEnoughUpdates repository) and what the ingredients cost together. /mc items [search]
 */
public class ItemListScreen extends Screen {
    private final Screen parent;
    private final String startQuery;
    private EditBox search;
    private List<DropPrices.ItemInfo> shown = new ArrayList<>();
    private String lastQuery = null;
    private float scroll = 0;
    private DropPrices.ItemInfo selected;
    private static final Map<String, JsonObject> RECIPES = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> ASKED = new ConcurrentHashMap<>();
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private static final int CELL = 18;

    public ItemListScreen(Screen parent) {
        this(parent, "");
    }

    public ItemListScreen(Screen parent, String query) {
        super(Component.literal("Items"));
        this.parent = parent;
        this.startQuery = query;
    }

    @Override
    protected void init() {
        int[] f = frame();
        search = new EditBox(this.font, f[0] + 10, f[1] + 8, Math.min(200, f[2] / 2 - 20), 14, Component.literal("Search"));
        search.setHint(Component.literal("Search items..."));
        search.setValue(lastQuery == null ? startQuery : search.getValue());
        this.addRenderableWidget(search);
        this.setInitialFocus(search);
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }

    private int[] frame() {
        int pw = Math.min(this.width - 20, 560), ph = Math.min(this.height - 20, 360);
        return new int[]{(this.width - pw) / 2, (this.height - ph) / 2, pw, ph};
    }

    // ------------------------------------------------------------------ icons for the legacy material names

    private static final Map<String, Item> LEGACY = Map.ofEntries(
            Map.entry("SKULL_ITEM", Items.PLAYER_HEAD), Map.entry("INK_SACK", Items.INK_SAC), Map.entry("LEASH", Items.LEAD),
            Map.entry("RAW_FISH", Items.COD), Map.entry("SULPHUR", Items.GUNPOWDER), Map.entry("NETHER_STALK", Items.NETHER_WART),
            Map.entry("SEEDS", Items.WHEAT_SEEDS), Map.entry("LOG", Items.OAK_LOG), Map.entry("WOOD", Items.OAK_PLANKS),
            Map.entry("EXP_BOTTLE", Items.EXPERIENCE_BOTTLE), Map.entry("FIREWORK", Items.FIREWORK_ROCKET), Map.entry("SNOW_BALL", Items.SNOWBALL),
            Map.entry("CARROT_ITEM", Items.CARROT), Map.entry("POTATO_ITEM", Items.POTATO), Map.entry("WATCH", Items.CLOCK),
            Map.entry("BOOK_AND_QUILL", Items.WRITABLE_BOOK), Map.entry("EYE_OF_ENDER", Items.ENDER_EYE), Map.entry("RED_ROSE", Items.POPPY),
            Map.entry("YELLOW_FLOWER", Items.DANDELION), Map.entry("SUGAR_CANE", Items.SUGAR_CANE), Map.entry("MELON", Items.MELON_SLICE),
            Map.entry("STAINED_GLASS_PANE", Items.WHITE_STAINED_GLASS_PANE), Map.entry("STAINED_GLASS", Items.WHITE_STAINED_GLASS),
            Map.entry("WOOL", Items.WHITE_WOOL), Map.entry("CARPET", Items.WHITE_CARPET), Map.entry("STAINED_CLAY", Items.WHITE_TERRACOTTA),
            Map.entry("HARD_CLAY", Items.TERRACOTTA), Map.entry("NETHER_BRICK_ITEM", Items.NETHER_BRICK), Map.entry("QUARTZ", Items.QUARTZ),
            Map.entry("ENDER_STONE", Items.END_STONE), Map.entry("MYCEL", Items.MYCELIUM), Map.entry("RAW_CHICKEN", Items.CHICKEN),
            Map.entry("PORK", Items.PORKCHOP), Map.entry("MUTTON", Items.MUTTON), Map.entry("CLAY_BALL", Items.CLAY_BALL),
            Map.entry("FISHING_ROD", Items.FISHING_ROD), Map.entry("SKULL", Items.PLAYER_HEAD), Map.entry("MONSTER_EGG", Items.EGG));

    static ItemStack icon(String material) {
        if (material == null) return new ItemStack(Items.PAPER);
        Item it = LEGACY.get(material);
        if (it == null) {
            String m = material.toLowerCase(Locale.ROOT).replace("wood_", "wooden_").replace("gold_", "golden_");
            if (m.equals("golden_ingot")) m = "gold_ingot";
            if (m.equals("golden_nugget")) m = "gold_nugget";
            if (m.equals("golden_block")) m = "gold_block";
            if (m.equals("golden_ore")) m = "gold_ore";
            it = BuiltInRegistries.ITEM.getOptional(Identifier.withDefaultNamespace(m)).orElse(Items.PAPER);
        }
        return new ItemStack(it);
    }

    private static int tierColor(String tier) {
        return switch (tier) {
            case "UNCOMMON" -> 0xFF55FF55;
            case "RARE" -> 0xFF5555FF;
            case "EPIC" -> 0xFFAA00AA;
            case "LEGENDARY" -> 0xFFFFAA00;
            case "MYTHIC" -> 0xFFFF55FF;
            case "DIVINE" -> 0xFF55FFFF;
            case "SPECIAL", "VERY_SPECIAL" -> 0xFFFF5555;
            default -> 0xFFFFFFFF;
        };
    }

    // ------------------------------------------------------------------ recipes from the NEU repository

    private static void requestRecipe(String id) {
        if (ASKED.putIfAbsent(id, true) != null) return;
        Thread t = new Thread(() -> {
            try {
                String url = "https://raw.githubusercontent.com/NotEnoughUpdates/NotEnoughUpdates-REPO/master/items/" + id.replace(":", "-") + ".json";
                HttpResponse<String> res = HTTP.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15)).GET().build(), HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() == 200) RECIPES.put(id, JsonParser.parseString(res.body()).getAsJsonObject());
            } catch (Exception ignored) {
            }
        }, "MelonClient recipe");
        t.setDaemon(true);
        t.start();
    }

    private static DropPrices.ItemInfo info(String id) {
        for (DropPrices.ItemInfo i : DropPrices.items()) if (i.id().equals(id)) return i;
        return null;
    }

    private static double price(String id) {
        double v = DropPrices.bazaarBuyById(id);
        if (v > 0) return v;
        v = DropPrices.bin(id);
        if (v > 0) return v;
        return DropPrices.npc(id);
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        super.extractBackground(g, mx, my, delta);
        int[] f = frame();
        int px = f[0], py = f[1], pw = f[2], ph = f[3];
        int accent = Theme.accent();
        ClientSettingsScreen.fillRound(g, px, py, px + pw, py + ph, 8, 0xD005080A);
        ClientSettingsScreen.outlineRound(g, px, py, px + pw, py + ph, 8, 0x40FFFFFF);

        String q = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        if (!q.equals(lastQuery)) {
            lastQuery = q;
            scroll = 0;
            shown = new ArrayList<>();
            for (DropPrices.ItemInfo i : DropPrices.items()) if (q.isEmpty() || i.name().toLowerCase(Locale.ROOT).contains(q) || i.id().toLowerCase(Locale.ROOT).contains(q)) shown.add(i);
        }
        int listW = pw / 2 - 10;
        int cols = Math.max(1, (listW - 10) / CELL);
        int top = py + 28, bottom = py + ph - 8;
        String count = DropPrices.items().isEmpty() ? "loading..." : shown.size() + " items";
        g.text(this.font, count, px + 10 + Math.min(200, pw / 2 - 20) + 8, py + 11, 0xFF8A949B, false);
        g.enableScissor(px + 6, top, px + 6 + listW, bottom);
        DropPrices.ItemInfo hover = null;
        for (int i = 0; i < shown.size(); i++) {
            int cx = px + 10 + (i % cols) * CELL, cy = top + (i / cols) * CELL - Math.round(scroll);
            if (cy + CELL < top || cy > bottom) continue;
            DropPrices.ItemInfo it = shown.get(i);
            boolean over = mx >= cx && mx < cx + CELL && my >= cy && my < cy + CELL && my >= top && my < bottom;
            if (over) hover = it;
            g.fill(cx, cy, cx + CELL - 1, cy + CELL - 1, it == selected ? RkeColors.withAlpha(accent, 0x60) : over ? 0x30FFFFFF : 0x14FFFFFF);
            g.fill(cx, cy + CELL - 2, cx + CELL - 1, cy + CELL - 1, tierColor(it.tier()));
            g.item(icon(it.material()), cx + 1, cy + 1);
        }
        g.disableScissor();
        int rows = (shown.size() + cols - 1) / cols;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, rows * CELL - (bottom - top))));

        // the detail panel
        int dx = px + pw / 2 + 4, dw = pw / 2 - 14;
        ClientSettingsScreen.fillRound(g, dx, top, dx + dw, bottom, 6, 0x18FFFFFF);
        DropPrices.ItemInfo it = selected != null ? selected : hover;
        if (it == null) {
            g.text(this.font, "Click an item for its recipe.", dx + 8, top + 8, 0xFF8A949B, false);
            return;
        }
        g.item(icon(it.material()), dx + 8, top + 8);
        g.text(this.font, this.font.plainSubstrByWidth(it.name(), dw - 40), dx + 30, top + 8, tierColor(it.tier()), true);
        g.text(this.font, it.id(), dx + 30, top + 18, 0xFF6B7078, false);
        int ly = top + 34;
        double bb = DropPrices.bazaarBuyById(it.id()), bs = DropPrices.bazaarSell(it.id()), bin = DropPrices.onBazaar(it.id()) ? -1 : DropPrices.bin(it.id()), npc = DropPrices.npc(it.id());
        if (bb > 0) { g.text(this.font, "Bazaar buy: " + TrackerHud.fmt(Math.round(bb)), dx + 8, ly, TrackerHud.GOLD, false); ly += 10; }
        if (bs > 0) { g.text(this.font, "Bazaar sell: " + TrackerHud.fmt(Math.round(bs)), dx + 8, ly, TrackerHud.GOLD, false); ly += 10; }
        if (bin > 0) { g.text(this.font, "Lowest BIN: " + TrackerHud.fmt(Math.round(bin)), dx + 8, ly, TrackerHud.GOLD, false); ly += 10; }
        if (npc > 0) { g.text(this.font, "NPC sell: " + TrackerHud.fmt(Math.round(npc)), dx + 8, ly, 0xFFFFFF55, false); ly += 10; }
        ly += 6;
        if (it != selected) return;
        requestRecipe(it.id());
        JsonObject neu = RECIPES.get(it.id());
        if (neu == null) {
            g.text(this.font, ASKED.containsKey(it.id()) ? "Loading recipe..." : "", dx + 8, ly, 0xFF8A949B, false);
            return;
        }
        JsonObject recipe = neu.has("recipe") && neu.get("recipe").isJsonObject() ? neu.getAsJsonObject("recipe") : null;
        if (recipe == null) {
            g.text(this.font, "No crafting recipe.", dx + 8, ly, 0xFF8A949B, false);
            return;
        }
        g.text(this.font, "CRAFTING", dx + 8, ly, accent, false);
        ly += 12;
        String[] keys = {"A1", "A2", "A3", "B1", "B2", "B3", "C1", "C2", "C3"};
        double cost = 0;
        boolean unknown = false;
        DropPrices.ItemInfo hoverIng = null;
        String hoverAmount = "";
        for (int k = 0; k < 9; k++) {
            int gx = dx + 8 + (k % 3) * 20, gy = ly + (k / 3) * 20;
            g.fill(gx, gy, gx + 18, gy + 18, 0x30FFFFFF);
            String v = recipe.has(keys[k]) ? recipe.get(keys[k]).getAsString() : "";
            if (v.isEmpty()) continue;
            String[] parts = v.split(":");
            String ingId = parts[0];
            int n = parts.length > 1 ? Integer.parseInt(parts[parts.length - 1]) : 1;
            DropPrices.ItemInfo ing = info(ingId);
            g.item(icon(ing == null ? ingId : ing.material()), gx + 1, gy + 1);
            if (n > 1) g.text(this.font, String.valueOf(n), gx + 17 - this.font.width(String.valueOf(n)), gy + 10, 0xFFFFFFFF, true);
            if (mx >= gx && mx < gx + 18 && my >= gy && my < gy + 18) {
                hoverIng = ing;
                hoverAmount = n + "x ";
            }
            double p = price(ingId);
            if (p > 0) cost += p * n;
            else unknown = true;
        }
        int cy = ly + 64;
        g.text(this.font, "Ingredients: " + (unknown ? "> " : "") + TrackerHud.fmt(Math.round(cost)) + " coins", dx + 8, cy, TrackerHud.GOLD, false);
        double sell = bs > 0 ? bs : bin;
        if (sell > 0) {
            double profit = sell - cost;
            g.text(this.font, "Craft profit: " + (profit >= 0 ? "+" : "") + TrackerHud.fmt(Math.round(profit)), dx + 8, cy + 10, profit >= 0 ? TrackerHud.GREEN : TrackerHud.RED, false);
        }
        if (hoverIng != null) g.text(this.font, hoverAmount + hoverIng.name(), dx + 72, ly + 2, tierColor(hoverIng.tier()), true);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int[] f = frame();
        int px = f[0], py = f[1], pw = f[2], ph = f[3];
        int listW = pw / 2 - 10, cols = Math.max(1, (listW - 10) / CELL);
        int top = py + 28, bottom = py + ph - 8;
        double mx = event.x(), my = event.y();
        if (mx >= px + 10 && mx < px + 10 + cols * CELL && my >= top && my < bottom) {
            int col = (int) ((mx - px - 10) / CELL), row = (int) ((my - top + scroll) / CELL);
            int i = row * cols + col;
            if (i >= 0 && i < shown.size()) {
                selected = shown.get(i);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll -= (float) dy * 24;
        return true;
    }
}
