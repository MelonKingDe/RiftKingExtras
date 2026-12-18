package de.example.riftkingextras;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Shares Hypixel checks with the MelonClient Companion app so both do not ask the API for the same thing.
 * Both sides post their results to a private ntfy.sh topic whose name is a hash of the Hypixel API key (the key
 * itself is never sent). The mod posts the tracked players and "I am online" every 5 minutes or on a change; before a
 * round of checks it takes fresh results from the app instead of calling Hypixel.
 */
final class SyncRelay {
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "melonclient-sync");
        t.setDaemon(true);
        return t;
    });
    private static final long HEARTBEAT_MS = 5 * 60_000L;

    private static long lastTickMs = 0, lastPublishMs = 0, selfSinceMs = 0;
    private static String lastSignature = "";
    private static boolean wasOnHypixel = false;
    private static volatile JsonObject appCache = null;
    private static volatile long appFetchedMs = 0;

    private SyncRelay() {}

    static boolean active() {
        return StalkConfig.syncWithApp && !StalkConfig.apiKey.isBlank();
    }

    /** ntfy topic for this API key: same on PC and phone, says nothing about the key. */
    static String topic() {
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest(("melonclient-sync:" + StalkConfig.apiKey.trim()).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder("melon-");
            for (int i = 0; i < 16; i++) sb.append(String.format("%02x", h[i]));
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private static boolean onHypixel(Minecraft mc) {
        ServerData s = mc.getCurrentServer();
        return mc.player != null && s != null && s.ip != null && s.ip.toLowerCase(Locale.ROOT).contains("hypixel");
    }

    private static String where() {
        if (!SkyBlockState.onSkyBlock) return "Hypixel";
        if (SkyBlockState.inGarden) return "SkyBlock - Garden";
        if (SkyBlockState.inRift) return "SkyBlock - The Rift";
        return "SkyBlock";
    }

    /** Every client tick: posts the own state and the tracked players when something changed, or every 5 minutes. */
    static void tick(Minecraft mc) {
        if (!active()) return;
        long now = System.currentTimeMillis();
        if (now - lastTickMs < 1000) return;
        lastTickMs = now;
        boolean on = onHypixel(mc);
        if (on && selfSinceMs == 0) selfSinceMs = now;
        if (!on && !wasOnHypixel) return;

        JsonObject msg = new JsonObject();
        msg.addProperty("src", "pc");
        msg.addProperty("t", now);
        JsonObject self = new JsonObject();
        self.addProperty("online", on);
        if (on) {
            self.addProperty("since", selfSinceMs);
            self.addProperty("where", where());
        }
        msg.add("self", self);
        JsonObject players = new JsonObject();
        for (Stalker.Info info : Stalker.infos()) {
            if (info.state != Stalker.State.ONLINE && info.state != Stalker.State.OFFLINE) continue;
            if (now - info.checkedMs > HEARTBEAT_MS) continue;  // only fresh results
            JsonObject p = new JsonObject();
            p.addProperty("online", info.state == Stalker.State.ONLINE);
            p.addProperty("where", info.where);
            p.addProperty("checked", info.checkedMs);
            players.add(info.name.toLowerCase(Locale.ROOT), p);
        }
        msg.add("players", players);

        String sig = on + "|" + (on ? where() : "") + "|" + players.entrySet().stream()
                .map(e -> e.getKey() + "=" + e.getValue().getAsJsonObject().get("online").getAsBoolean() + "@" + e.getValue().getAsJsonObject().get("where").getAsString())
                .sorted().reduce("", String::concat);
        boolean left = !on && wasOnHypixel;
        wasOnHypixel = on;
        if (!on) selfSinceMs = 0;
        if (!left && sig.equals(lastSignature) && now - lastPublishMs < HEARTBEAT_MS) return;
        lastSignature = sig;
        lastPublishMs = now;
        String body = msg.toString();
        String t = topic();
        EXEC.execute(() -> {
            try {
                HTTP.send(HttpRequest.newBuilder(URI.create("https://ntfy.sh/" + t))
                        .timeout(Duration.ofSeconds(10)).POST(HttpRequest.BodyPublishers.ofString(body)).build(),
                        HttpResponse.BodyHandlers.discarding());
            } catch (Exception ignored) {
            }
        });
    }

    /**
     * The newest results posted by the app, if not older than maxAgeMs (else null). Asked at most every 3 minutes;
     * called from the stalk thread.
     */
    static JsonObject fromApp(long maxAgeMs) {
        if (!active()) return null;
        long now = System.currentTimeMillis();
        if (now - appFetchedMs > 3 * 60_000L) {
            appFetchedMs = now;
            try {
                HttpResponse<String> res = HTTP.send(HttpRequest.newBuilder(URI.create("https://ntfy.sh/" + topic() + "/json?poll=1&since=20m"))
                        .timeout(Duration.ofSeconds(10)).GET().build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                JsonObject best = null;
                for (String line : res.body().split("\n")) {
                    if (line.isBlank()) continue;
                    JsonObject ev = JsonParser.parseString(line).getAsJsonObject();
                    if (!ev.has("event") || !"message".equals(ev.get("event").getAsString()) || !ev.has("message")) continue;
                    try {
                        JsonObject m = JsonParser.parseString(ev.get("message").getAsString()).getAsJsonObject();
                        if (!m.has("src") || !"app".equals(m.get("src").getAsString())) continue;
                        if (best == null || m.get("t").getAsLong() > best.get("t").getAsLong()) best = m;
                    } catch (Exception ignored) {
                    }
                }
                appCache = best;
            } catch (Exception e) {
                appCache = null;
            }
        }
        JsonObject a = appCache;
        if (a == null || now - a.get("t").getAsLong() > maxAgeMs) return null;
        return a;
    }
}
