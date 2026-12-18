package de.example.riftkingextras;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Prices for the drop reveal: item names to SkyBlock ids (Hypixel item list), Bazaar sell prices and NPC prices.
 * Only the public Hypixel API is asked, nothing about you is sent. Items that only sell on the Auction House have no
 * price here.
 */
public final class DropPrices {
    private DropPrices() {}

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private static volatile Map<String, String> nameToId = Map.of();
    private static volatile Map<String, Double> npc = Map.of();
    private static volatile Map<String, Double> bazaar = Map.of();
    private static volatile Map<String, Double> bazaarBuy = Map.of();
    /** Items moved per week (the smaller of bought and sold), for flip lists. */
    static volatile Map<String, Double> bazaarVolume = Map.of();

    static Map<String, Double> bazaarSellMap() {
        return bazaar;
    }

    static Map<String, Double> bazaarBuyMap() {
        return bazaarBuy;
    }

    static Map<String, Double> npcMap() {
        return npc;
    }
    private static volatile long itemsLoaded = 0, bazaarLoaded = 0;
    private static volatile boolean loading = false;

    /** Loads the lists in the background when they are old (items every 6 h, Bazaar every 20 min). */
    static void refresh() {
        if (loading) return;
        long now = System.currentTimeMillis();
        boolean items = now - itemsLoaded > 6 * 3_600_000L, bz = now - bazaarLoaded > 20 * 60_000L;
        if (!items && !bz) return;
        loading = true;
        Thread t = new Thread(() -> {
            try {
                if (items) loadItems();
                if (bz) loadBazaar();
            } catch (Exception e) {
                System.err.println("[MelonClient] drop prices: " + e);
            } finally {
                loading = false;
            }
        }, "MelonClient drop prices");
        t.setDaemon(true);
        t.start();
    }

    private static JsonObject get(String url) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(20)).GET().build();
        HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
        return JsonParser.parseString(res.body()).getAsJsonObject();
    }

    /** One SkyBlock item from the Hypixel item list. */
    public record ItemInfo(String id, String name, String material, String tier, String skin) {}

    private static volatile java.util.List<ItemInfo> allItems = java.util.List.of();

    public static java.util.List<ItemInfo> items() {
        refresh();
        return allItems;
    }

    private static void loadItems() throws Exception {
        JsonObject root = get("https://api.hypixel.net/v2/resources/skyblock/items");
        Map<String, String> ids = new HashMap<>();
        Map<String, Double> sell = new HashMap<>();
        java.util.List<ItemInfo> list = new java.util.ArrayList<>();
        for (JsonElement e : root.getAsJsonArray("items")) {
            JsonObject o = e.getAsJsonObject();
            if (!o.has("id") || !o.has("name")) continue;
            String id = o.get("id").getAsString();
            list.add(new ItemInfo(id, o.get("name").getAsString().replaceAll("\u00A7.", ""), o.has("material") ? o.get("material").getAsString() : "PAPER",
                    o.has("tier") ? o.get("tier").getAsString() : "COMMON", o.has("skin") && o.get("skin").isJsonObject() && o.getAsJsonObject("skin").has("value") ? o.getAsJsonObject("skin").get("value").getAsString() : null));
            ids.put(key(o.get("name").getAsString()), id);
            if (o.has("npc_sell_price")) sell.put(id, o.get("npc_sell_price").getAsDouble());
        }
        nameToId = ids;
        npc = sell;
        list.sort(java.util.Comparator.comparing(ItemInfo::name));
        allItems = list;
        itemsLoaded = System.currentTimeMillis();
    }

    private static void loadBazaar() throws Exception {
        JsonObject root = get("https://api.hypixel.net/v2/skyblock/bazaar");
        Map<String, Double> p = new HashMap<>(), buy = new HashMap<>(), vol = new HashMap<>();
        for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("products").entrySet()) {
            JsonObject q = e.getValue().getAsJsonObject().getAsJsonObject("quick_status");
            if (q != null && q.has("sellPrice")) p.put(e.getKey(), q.get("sellPrice").getAsDouble());
            if (q != null && q.has("buyPrice")) buy.put(e.getKey(), q.get("buyPrice").getAsDouble());
            if (q != null && q.has("buyMovingWeek") && q.has("sellMovingWeek"))
                vol.put(e.getKey(), Math.min(q.get("buyMovingWeek").getAsDouble(), q.get("sellMovingWeek").getAsDouble()));
        }
        bazaarVolume = vol;
        bazaar = p;
        bazaarBuy = buy;
        bazaarLoaded = System.currentTimeMillis();
    }

    private static String key(String name) {
        return name.replaceAll("§.", "").trim().toLowerCase(Locale.ROOT);
    }

    /** The SkyBlock id for a display name (from the Hypixel item list, else guessed from the name). */
    public static String id(String name) {
        String id = nameToId.get(key(name));
        return id != null ? id : key(name).toUpperCase(Locale.ROOT).replace(' ', '_').replace("'", "");
    }

    /** The id Coflnet knows a pet by: PET_SCATHA?Rarity=LEGENDARY. */
    public static String petId(String name, int color) {
        String rarity = switch (color & 0xFFFFFF) {
            case 0xFFAA00 -> "LEGENDARY";
            case 0xAA00AA -> "EPIC";
            case 0x5555FF -> "RARE";
            case 0x55FF55 -> "UNCOMMON";
            case 0xFF55FF -> "MYTHIC";
            default -> "COMMON";
        };
        return "PET_" + key(name).replaceAll("^\\[lvl \\d+\\]\\s*", "").toUpperCase(Locale.ROOT).replace(' ', '_') + "?Rarity=" + rarity;
    }

    /** The price of one item with this display name, or -1 when unknown. Bazaar, then the lowest BIN, then NPC. */
    public static double price(String name) {
        return priceById(id(name));
    }

    public static double bazaarSell(String id) {
        Double b = bazaar.get(id);
        return b == null ? -1 : b;
    }

    public static double bazaarBuyById(String id) {
        Double b = bazaarBuy.get(id);
        return b == null ? -1 : b;
    }

    public static boolean onBazaar(String id) {
        return bazaar.containsKey(id);
    }

    /** The lowest BIN (asks Coflnet in the background when it is not known yet), or -1. */
    public static double bin(String id) {
        refresh();
        Long b = BIN.get(id);
        if (b != null && b > 0) return b;
        if (MiscConfig.dropsCoflnet && !bazaar.containsKey(id)) requestBin(id);
        return -1;
    }

    public static double npc(String id) {
        Double n = npc.get(id);
        return n == null ? -1 : n;
    }

    /** What one costs to buy instantly on the Bazaar (else the lowest BIN), or -1. */
    public static double buyPrice(String name) {
        refresh();
        String id = id(name);
        Double b = bazaarBuy.get(id);
        if (b != null && b > 0) return b;
        Long bin = BIN.get(id);
        if (bin != null && bin > 0) return bin;
        if (MiscConfig.dropsCoflnet) requestBin(id);
        return -1;
    }

    public static double priceById(String id) {
        Double b = bazaar.get(id);
        if (b != null && b > 0) return b;
        Long bin = BIN.get(id);
        if (bin != null && bin > 0) return bin;
        if (MiscConfig.dropsPrices && MiscConfig.dropsCoflnet) requestBin(id);
        Double n = npc.get(id);
        return n != null && n > 0 ? n : -1;
    }

    // ---- lowest BIN on the Auction House, from Coflnet (only the item id is sent)

    private static final Map<String, Long> BIN = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Map<String, Long> ASKED = new java.util.concurrent.ConcurrentHashMap<>();

    private static void requestBin(String id) {
        long now = System.currentTimeMillis();
        Long asked = ASKED.get(id);
        if (asked != null && now - asked < 10 * 60_000L) return;
        ASKED.put(id, now);
        if (bazaar.containsKey(id)) return;
        int q = id.indexOf('?');
        String path = q < 0 ? id + "/bin" : id.substring(0, q) + "/bin" + id.substring(q);
        Thread t = new Thread(() -> {
            try {
                JsonObject o = get("https://sky.coflnet.com/api/item/price/" + path);
                if (o.has("lowest") && !o.get("lowest").isJsonNull()) {
                    long lowest = o.get("lowest").getAsLong();
                    if (lowest > 0) BIN.put(id, lowest);
                }
            } catch (Exception e) {
                // no price then
            }
        }, "MelonClient BIN");
        t.setDaemon(true);
        t.start();
    }
}
