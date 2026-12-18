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
    static final Map<String, JsonObject> RECIPES = new ConcurrentHashMap<>();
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

    private static final Map<String, String> LEGACY = Map.ofEntries(
            Map.entry("SKULL_ITEM", "player_head"), Map.entry("INK_SACK", "ink_sac"), Map.entry("LEASH", "lead"),
            Map.entry("RAW_FISH", "cod"), Map.entry("SULPHUR", "gunpowder"), Map.entry("NETHER_STALK", "nether_wart"),
            Map.entry("SEEDS", "wheat_seeds"), Map.entry("LOG", "oak_log"), Map.entry("WOOD", "oak_planks"),
            Map.entry("EXP_BOTTLE", "experience_bottle"), Map.entry("FIREWORK", "firework_rocket"), Map.entry("SNOW_BALL", "snowball"),
            Map.entry("CARROT_ITEM", "carrot"), Map.entry("POTATO_ITEM", "potato"), Map.entry("WATCH", "clock"),
            Map.entry("BOOK_AND_QUILL", "writable_book"), Map.entry("EYE_OF_ENDER", "ender_eye"), Map.entry("RED_ROSE", "poppy"),
            Map.entry("YELLOW_FLOWER", "dandelion"), Map.entry("SUGAR_CANE", "sugar_cane"), Map.entry("MELON", "melon_slice"),
            Map.entry("STAINED_GLASS_PANE", "white_stained_glass_pane"), Map.entry("STAINED_GLASS", "white_stained_glass"),
            Map.entry("WOOL", "white_wool"), Map.entry("CARPET", "white_carpet"), Map.entry("STAINED_CLAY", "white_terracotta"),
            Map.entry("HARD_CLAY", "terracotta"), Map.entry("NETHER_BRICK_ITEM", "nether_brick"), Map.entry("QUARTZ", "quartz"),
            Map.entry("ENDER_STONE", "end_stone"), Map.entry("MYCEL", "mycelium"), Map.entry("RAW_CHICKEN", "chicken"),
            Map.entry("PORK", "porkchop"), Map.entry("MUTTON", "mutton"), Map.entry("CLAY_BALL", "clay_ball"),
            Map.entry("FISHING_ROD", "fishing_rod"), Map.entry("SKULL", "player_head"), Map.entry("MONSTER_EGG", "egg"));

    static ItemStack icon(String material) {
        if (material == null) return new ItemStack(Items.PAPER);
        String legacy = LEGACY.get(material);
        Item it = legacy == null ? null : BuiltInRegistries.ITEM.getOptional(Identifier.withDefaultNamespace(legacy)).orElse(Items.PAPER);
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

    static void requestRecipe(String id) {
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

    // ------------------------------------------------------------------ 7-day price history (Coflnet)

    private static final Map<String, double[]> HISTORY = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> HISTORY_ASKED = new ConcurrentHashMap<>();

    private static void requestHistory(String id) {
        if (!MiscConfig.dropsCoflnet || HISTORY_ASKED.putIfAbsent(id, true) != null) return;
        Thread t = new Thread(() -> {
            try {
                HttpResponse<String> res = HTTP.send(HttpRequest.newBuilder(URI.create("https://sky.coflnet.com/api/item/price/" + id + "/history/week"))
                        .timeout(Duration.ofSeconds(15)).GET().build(), HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() != 200) return;
                var arr = JsonParser.parseString(res.body()).getAsJsonArray();
                List<double[]> pts = new ArrayList<>();
                for (var e : arr) {
                    var o = e.getAsJsonObject();
                    if (!o.has("avg") || !o.has("time")) continue;
                    pts.add(new double[]{java.time.Instant.parse(o.get("time").getAsString().endsWith("Z") ? o.get("time").getAsString() : o.get("time").getAsString() + "Z").toEpochMilli(), o.get("avg").getAsDouble()});
                }
                pts.sort(java.util.Comparator.comparingDouble(p -> p[0]));
                double[] v = new double[pts.size()];
                for (int i = 0; i < v.length; i++) v[i] = pts.get(i)[1];
                if (v.length > 1) HISTORY.put(id, v);
            } catch (Exception ignored) {
            }
        }, "MelonClient price history");
        t.setDaemon(true);
        t.start();
    }

    /** A small line graph of the last week's average price. */
    private void drawHistory(GuiGraphicsExtractor g, String id, int x, int y, int w, int h, int accent) {
        requestHistory(id);
        double[] v = HISTORY.get(id);
        if (v == null) return;
        double min = Double.MAX_VALUE, max = 0;
        for (double d : v) {
            min = Math.min(min, d);
            max = Math.max(max, d);
        }
        if (max <= 0) return;
        double range = Math.max(1, max - min);
        g.fill(x, y, x + w, y + h, 0x18FFFFFF);
        int px = -1, py = -1;
        for (int i = 0; i < v.length; i++) {
            int cx = x + (int) Math.round(i * (w - 1) / (double) (v.length - 1));
            int cy = y + h - 2 - (int) Math.round((v[i] - min) / range * (h - 4));
            if (px >= 0) {
                int steps = Math.max(Math.abs(cx - px), Math.abs(cy - py));
                for (int s = 0; s <= steps; s++) {
                    int lx = px + (cx - px) * s / Math.max(1, steps), ly = py + (cy - py) * s / Math.max(1, steps);
                    g.fill(lx, ly, lx + 1, ly + 1, accent);
                }
            }
            px = cx;
            py = cy;
        }
        double change = (v[v.length - 1] - v[0]) / v[0] * 100;
        String label = String.format(Locale.ROOT, "7 days: %s%.1f%%", change >= 0 ? "+" : "", change);
        g.text(this.font, label, x + w - this.font.width(label), y - 10, change >= 0 ? TrackerHud.GREEN : TrackerHud.RED, false);
        g.text(this.font, "low " + TrackerHud.fmt(Math.round(min)) + "  high " + TrackerHud.fmt(Math.round(max)), x, y + h + 2, 0xFF8A949B, false);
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
    public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float delta = g.partialTicks();
        super.extractBackground(g);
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
            g.item(ItemListOverlay.icon(it), cx + 1, cy + 1);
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
        g.item(ItemListOverlay.icon(it), dx + 8, top + 8);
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
        if (!DropPrices.onBazaar(it.id())) {
            drawHistory(g, it.id(), dx + 8, ly + 10, dw - 16, 28, accent);
            ly += 52;
        }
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
            g.item(ing == null ? icon(ingId) : ItemListOverlay.icon(ing), gx + 1, gy + 1);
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
