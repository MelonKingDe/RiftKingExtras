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
    private static volatile long itemsLoaded = 0, bazaarLoaded = 0;
    private static volatile boolean loading = false;

    /** Loads the lists in the background when they are old (items every 6 h, Bazaar every 20 min). */
    static void refresh() {
        if (!MiscConfig.dropsPrices || loading) return;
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

    private static void loadItems() throws Exception {
        JsonObject root = get("https://api.hypixel.net/v2/resources/skyblock/items");
        Map<String, String> ids = new HashMap<>();
        Map<String, Double> sell = new HashMap<>();
        for (JsonElement e : root.getAsJsonArray("items")) {
            JsonObject o = e.getAsJsonObject();
            if (!o.has("id") || !o.has("name")) continue;
            String id = o.get("id").getAsString();
            ids.put(key(o.get("name").getAsString()), id);
            if (o.has("npc_sell_price")) sell.put(id, o.get("npc_sell_price").getAsDouble());
        }
        nameToId = ids;
        npc = sell;
        itemsLoaded = System.currentTimeMillis();
    }

    private static void loadBazaar() throws Exception {
        JsonObject root = get("https://api.hypixel.net/v2/skyblock/bazaar");
        Map<String, Double> p = new HashMap<>();
        for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("products").entrySet()) {
            JsonObject q = e.getValue().getAsJsonObject().getAsJsonObject("quick_status");
            if (q != null && q.has("sellPrice")) p.put(e.getKey(), q.get("sellPrice").getAsDouble());
        }
        bazaar = p;
        bazaarLoaded = System.currentTimeMillis();
    }

    private static String key(String name) {
        return name.replaceAll("§.", "").trim().toLowerCase(Locale.ROOT);
    }

    /** The price of one item with this display name, or -1 when unknown. Bazaar first, then the NPC price. */
    public static double price(String name) {
        String id = nameToId.get(key(name));
        if (id == null) {
            // enchanted books and the like: "Ultimate Wise V" -> try the id from the name
            id = key(name).toUpperCase(Locale.ROOT).replace(' ', '_');
        }
        Double b = bazaar.get(id);
        if (b != null && b > 0) return b;
        Double n = npc.get(id);
        return n != null && n > 0 ? n : -1;
    }
}
