package de.example.riftkingextras;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Motes prices in the item tooltip: what an item sells for at the Motes Grubber in the Rift (from the Hypixel items
 * resource, field motes_sell_price; no API key needed). Shows the price per item and for the whole stack, optionally
 * with the McGrubber Burger bonus (+5 % each).
 */
final class MotesPrices {
    private static final String URL = "https://api.hypixel.net/v2/resources/skyblock/items";
    private static final long REFRESH_MS = 6 * 60 * 60 * 1000L;
    private static volatile Map<String, Double> prices = Map.of();
    private static volatile long lastLoad = 0;
    private static volatile boolean loading = false;

    private MotesPrices() {}

    static void init() {
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            try {
                add(stack, lines);
            } catch (RuntimeException ignored) {
            }
        });
    }

    private static void add(ItemStack stack, List<Component> lines) {
        if (!MiscConfig.motesTooltip || stack.isEmpty()) return;
        refreshIfDue();
        String id = skyBlockId(stack);
        if (id == null) return;
        Double base = prices.get(id);
        if (base == null || base <= 0) return;
        double each = base * (1 + 0.05 * MiscConfig.motesBurgers);
        int count = stack.getCount();
        String text = "Motes: " + format(each);
        if (count > 1) text += "  (" + count + "x: " + format(each * count) + ")";
        lines.add(Component.literal(text).withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    private static String format(double v) {
        return v >= 100 || v == Math.floor(v) ? String.format(java.util.Locale.ROOT, "%,.0f", v) : String.format(java.util.Locale.ROOT, "%,.1f", v);
    }

    /** The SkyBlock item id from the custom data ("id"), or null. */
    static String skyBlockId(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        String id = data.copyTag().getStringOr("id", "");
        return id.isEmpty() ? null : id;
    }

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    private static void refreshIfDue() {
        long now = System.currentTimeMillis();
        if (loading || now - lastLoad < REFRESH_MS) return;
        loading = true;
        lastLoad = now;
        Thread t = new Thread(() -> {
            try {
                HttpClient http = HTTP;
                HttpRequest req = HttpRequest.newBuilder(URI.create(URL)).timeout(Duration.ofSeconds(30)).GET().build();
                HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() != 200) throw new IllegalStateException("HTTP " + res.statusCode());
                JsonObject root = JsonParser.parseString(res.body()).getAsJsonObject();
                Map<String, Double> out = new HashMap<>();
                for (JsonElement e : root.getAsJsonArray("items")) {
                    JsonObject o = e.getAsJsonObject();
                    if (o.has("motes_sell_price") && o.has("id")) {
                        out.put(o.get("id").getAsString(), o.get("motes_sell_price").getAsDouble());
                    }
                }
                prices = out;
            } catch (Exception e) {
                lastLoad = now - REFRESH_MS + 60_000; // try again in a minute
            } finally {
                loading = false;
            }
        }, "RKE motes prices");
        t.setDaemon(true);
        t.start();
    }
}
