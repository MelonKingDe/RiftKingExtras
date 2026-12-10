package de.example.riftkingextras;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** Extra lookups for the profile viewer: the accessory list (Hypixel items) and Elite weight and ranks. */
final class PvApi {
    private PvApi() {}

    record Acc(String id, String name, String tier) {}

    private static volatile List<Acc> accCache = null;
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    /** Every accessory in the game (Hypixel item list, category ACCESSORY). */
    static Object accessories() throws Exception {
        if (accCache != null) return accCache;
        JsonObject root = Stalker.get("https://api.hypixel.net/v2/resources/skyblock/items", false);
        List<Acc> out = new ArrayList<>();
        for (JsonElement e : root.getAsJsonArray("items")) {
            JsonObject o = e.getAsJsonObject();
            if (!o.has("category") || !o.get("category").getAsString().equals("ACCESSORY")) continue;
            String id = o.get("id").getAsString();
            String name = o.has("name") ? o.get("name").getAsString().replaceAll("§.", "") : id;
            String tier = o.has("tier") ? o.get("tier").getAsString() : "COMMON";
            out.add(new Acc(id, name, tier));
        }
        accCache = out;
        return out;
    }

    private static JsonElement elite(String path) throws Exception {
        String base = RkeConfig.apiBase.trim();
        while (base.endsWith("/")) base = base.substring(0, base.length() - 1);
        HttpResponse<String> res = HTTP.send(HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json").header("User-Agent", "MelonClient (Fabric client mod)").GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (res.statusCode() != 200) throw new RuntimeException("Elite: HTTP " + res.statusCode());
        return JsonParser.parseString(res.body());
    }

    static Object eliteWeight(String uuid) throws Exception {
        return elite("/weight/" + uuid.replace("-", "")).getAsJsonObject();
    }

    /** Rank on the bigger all-time Elite leaderboards: {title, rank, amount}. */
    static Object eliteRanks(String uuid, String name) throws Exception {
        UUID id = UUID.fromString(uuid.replaceFirst("(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5"));
        List<String[]> out = new ArrayList<>();
        int asked = 0;
        for (EliteDirectory.Board b : EliteDirectory.boards()) {
            String interval = b.interval() == null ? "" : b.interval().toLowerCase(Locale.ROOT);
            if (!interval.isEmpty() && !interval.equals("current") && !interval.equals("alltime")) continue;
            if (asked++ >= 14) break;
            try {
                EliteDirectory.Entry e = EliteDirectory.rankOf(b.id(), id, name);
                if (e.rank() > 0) out.add(new String[]{b.title() == null ? b.id() : b.title(), String.valueOf(e.rank()), String.format(Locale.ROOT, "%,.0f", e.amount())});
            } catch (Exception ignored) {
                // not on this board
            }
        }
        out.sort((a, c) -> Integer.compare(Integer.parseInt(a[1]), Integer.parseInt(c[1])));
        return out;
    }
}
