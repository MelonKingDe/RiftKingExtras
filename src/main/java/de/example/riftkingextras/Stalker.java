package de.example.riftkingextras;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Checks with the Hypixel API whether the players you stalk are online and where they are (game and SkyBlock island).
 * Needs your own Hypixel API key (developer.hypixel.net). A player who switched off "Online Status" in his Hypixel API
 * settings always looks offline.
 */
final class Stalker {
    enum State { UNKNOWN, ONLINE, OFFLINE, ERROR }

    /** What is known about one player. */
    static final class Info {
        final String name;
        volatile String uuid = null;
        volatile State state = State.UNKNOWN;
        volatile String where = "";      // "SkyBlock - Hub", "Bed Wars", ...
        volatile String error = "";
        volatile long sinceMs = 0;       // when the state or place last changed
        volatile long checkedMs = 0;

        Info(String name) {
            this.name = name;
        }
    }

    private static final Map<String, Info> INFO = new ConcurrentHashMap<>();
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "riftkingextras-stalk");
        t.setDaemon(true);
        return t;
    });
    private static long lastRound = 0;
    private static volatile boolean running = false;
    private static volatile String keyProblem = "";

    private Stalker() {}

    static String keyProblem() {
        return keyProblem;
    }

    /** The players in the order of the config. */
    static List<Info> infos() {
        List<Info> out = new ArrayList<>();
        for (String name : StalkConfig.names) out.add(INFO.computeIfAbsent(name.toLowerCase(Locale.ROOT), k -> new Info(name)));
        return out;
    }

    static void forget(String name) {
        INFO.remove(name.toLowerCase(Locale.ROOT));
    }

    /** Called every client tick: starts a round of checks when it is time. */
    static void tick(Minecraft mc) {
        if (!StalkConfig.enabled || mc.player == null || StalkConfig.names.isEmpty()) return;
        long now = System.currentTimeMillis();
        if (now - lastRound < StalkConfig.intervalSeconds * 1000L) return;
        refreshNow();
    }

    /** Checks all players now (in the background). */
    static void refreshNow() {
        if (running) return;
        lastRound = System.currentTimeMillis();
        running = true;
        EXEC.execute(() -> {
            try {
                // fresh results from the Companion app: no need to ask Hypixel again
                JsonObject app = SyncRelay.fromApp(StalkConfig.intervalSeconds * 1000L + 60_000L);
                for (Info info : infos()) if (!fromApp(app, info)) check(info);
            } finally {
                running = false;
            }
        });
    }

    static JsonObject get(String url, boolean withKey) throws Exception {
        HttpRequest.Builder req = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json")
                .header("User-Agent", "RiftKingExtras (Fabric client mod)")
                .GET();
        if (withKey) req.header("API-Key", StalkConfig.apiKey.trim());
        HttpResponse<String> res = HTTP.send(req.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (res.statusCode() == 403) throw new IllegalStateException("API key is invalid or expired");
        if (res.statusCode() == 429) throw new IllegalStateException("Too many requests, waiting");
        if (res.statusCode() == 204 || res.statusCode() == 404) throw new IllegalArgumentException("Player not found");
        if (res.statusCode() != 200) throw new RuntimeException("HTTP " + res.statusCode());
        return JsonParser.parseString(res.body()).getAsJsonObject();
    }

    static String uuidOf(String name) throws Exception {
        try {
            JsonObject o = get("https://api.mojang.com/users/profiles/minecraft/" + URLEncoder.encode(name, StandardCharsets.UTF_8), false);
            return o.get("id").getAsString();
        } catch (Exception e) {
            return EliteDirectory.uuidOf(name).toString().replace("-", "");
        }
    }

    private static void check(Info info) {
        if (StalkConfig.apiKey.isBlank()) {
            keyProblem = "No Hypixel API key set";
            return;
        }
        try {
            if (info.uuid == null) info.uuid = uuidOf(info.name);
            JsonObject root = get("https://api.hypixel.net/v2/status?uuid=" + info.uuid, true);
            keyProblem = "";
            JsonObject session = root.has("session") && root.get("session").isJsonObject() ? root.getAsJsonObject("session") : null;
            boolean online = session != null && session.has("online") && session.get("online").getAsBoolean();
            String where = online ? describe(str(session, "gameType"), str(session, "mode"), str(session, "map")) : "";
            update(info, online ? State.ONLINE : State.OFFLINE, where);
            info.error = "";
        } catch (IllegalStateException e) {
            keyProblem = e.getMessage();
            info.error = e.getMessage();
        } catch (Exception e) {
            info.error = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            if (info.state == State.UNKNOWN) info.state = State.ERROR;
        } finally {
            info.checkedMs = System.currentTimeMillis();
        }
    }

    /** Takes a player's state from the app's last check (true) or does nothing (false). */
    private static boolean fromApp(JsonObject app, Info info) {
        try {
            if (app == null || !app.has("players")) return false;
            JsonObject ps = app.getAsJsonObject("players");
            String k = info.name.toLowerCase(Locale.ROOT);
            if (!ps.has(k)) return false;
            JsonObject p = ps.getAsJsonObject(k);
            boolean online = p.get("online").getAsBoolean();
            update(info, online ? State.ONLINE : State.OFFLINE, online ? str(p, "where") : "");
            info.error = "";
            info.checkedMs = p.has("checked") ? p.get("checked").getAsLong() : app.get("t").getAsLong();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static String str(JsonObject o, String key) {
        return o != null && o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : "";
    }

    /** Stores the new state; a change sets the "since" time and (if wanted) writes a line into the chat. */
    private static void update(Info info, State state, String where) {
        boolean first = info.state == State.UNKNOWN || info.state == State.ERROR;
        boolean changed = info.state != state || !info.where.equals(where);
        if (!changed) return;
        if (first) {
            info.sinceMs = 0; // not known how long already
        } else {
            info.sinceMs = System.currentTimeMillis();
            if (StalkConfig.chatOnChange) {
                String text = state == State.ONLINE
                        ? (info.state == State.ONLINE ? "§d" + info.name + " §7is now in §f" + where
                        : "§d" + info.name + " §ais online §7(" + where + ")")
                        : "§d" + info.name + " §cwent offline";
                ChatOut.send(Component.literal("\u00a7a[Melon] " + text));
            }
        }
        info.state = state;
        info.where = where;
    }

    // ------------------------------------------------------------------ names of games and islands

    private static String describe(String gameType, String mode, String map) {
        if (gameType.equalsIgnoreCase("SKYBLOCK")) return "SkyBlock - " + island(mode);
        String game = game(gameType);
        if (mode.equalsIgnoreCase("LOBBY")) return game + " Lobby";
        if (!map.isEmpty()) return game + " - " + map;
        return game;
    }

    private static String island(String mode) {
        return switch (mode.toLowerCase(Locale.ROOT)) {
            case "dynamic" -> "Private Island";
            case "garden" -> "Garden";
            case "hub" -> "Hub";
            case "farming_1" -> "The Farming Islands";
            case "foraging_1" -> "The Park";
            case "foraging_2" -> "Galatea";
            case "combat_1" -> "Spider's Den";
            case "combat_3" -> "The End";
            case "crimson_isle" -> "Crimson Isle";
            case "mining_1" -> "Gold Mine";
            case "mining_2" -> "Deep Caverns";
            case "mining_3" -> "Dwarven Mines";
            case "crystal_hollows" -> "Crystal Hollows";
            case "mineshaft" -> "Glacite Mineshaft";
            case "fishing_1" -> "Backwater Bayou";
            case "winter" -> "Jerry's Workshop";
            case "dungeon_hub" -> "Dungeon Hub";
            case "dungeon" -> "Dungeons";
            case "kuudra" -> "Kuudra";
            case "rift" -> "The Rift";
            case "dark_auction" -> "Dark Auction";
            case "" -> "?";
            default -> pretty(mode);
        };
    }

    private static String game(String gameType) {
        return switch (gameType.toUpperCase(Locale.ROOT)) {
            case "BEDWARS" -> "Bed Wars";
            case "SKYWARS" -> "SkyWars";
            case "DUELS" -> "Duels";
            case "MAIN" -> "Main Lobby";
            case "HOUSING" -> "Housing";
            case "PIT" -> "The Pit";
            case "BUILD_BATTLE" -> "Build Battle";
            case "MURDER_MYSTERY" -> "Murder Mystery";
            case "ARCADE" -> "Arcade";
            case "PROTOTYPE" -> "Prototype";
            case "TNTGAMES" -> "TNT Games";
            case "UHC" -> "UHC";
            case "WOOL_GAMES" -> "Wool Games";
            case "LIMBO" -> "Limbo";
            case "" -> "Hypixel";
            default -> pretty(gameType);
        };
    }

    private static String pretty(String id) {
        StringBuilder sb = new StringBuilder();
        for (String part : id.toLowerCase(Locale.ROOT).split("_")) {
            if (part.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return sb.toString();
    }
}
