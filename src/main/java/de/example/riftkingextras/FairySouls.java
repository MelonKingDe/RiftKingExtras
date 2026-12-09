package de.example.riftkingextras;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Fairy Soul waypoints: the positions come from the public NotEnoughUpdates repository (downloaded once per start),
 * found souls are remembered and disappear. /mc fairy shows how many you have, /mc fairy reset starts over.
 */
public final class FairySouls {
    private FairySouls() {}

    private static final String URL = "https://raw.githubusercontent.com/NotEnoughUpdates/NotEnoughUpdates-REPO/master/constants/fairy_souls.json";
    private static final Path FOUND_FILE = FabricLoader.getInstance().getConfigDir().resolve("riftkingextras-fairysouls.txt");
    private static final Map<String, List<int[]>> SOULS = new HashMap<>();
    private static final Set<String> FOUND = new HashSet<>();
    private static volatile boolean loading = false, loaded = false;
    private static int maxSouls = 0;
    private static String island = "";
    private static int ticks = 0;
    private static final Map<String, String> AREAS = Map.ofEntries(
            Map.entry("hub", "hub"), Map.entry("the hub", "hub"), Map.entry("spider's den", "combat_1"), Map.entry("crimson isle", "crimson_isle"),
            Map.entry("the end", "combat_3"), Map.entry("the park", "foraging_1"), Map.entry("the farming islands", "farming_1"),
            Map.entry("gold mine", "mining_1"), Map.entry("deep caverns", "mining_2"), Map.entry("dwarven mines", "mining_3"),
            Map.entry("jerry's workshop", "winter"), Map.entry("dungeon hub", "dungeon_hub"), Map.entry("backwater bayou", "fishing_1"),
            Map.entry("lotus atoll", "lotus_atoll"), Map.entry("galatea", "foraging_2"));

    private static void load() {
        if (loaded || loading) return;
        loading = true;
        Thread t = new Thread(() -> {
            try {
                HttpResponse<String> res = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()
                        .send(HttpRequest.newBuilder(URI.create(URL)).timeout(Duration.ofSeconds(20)).GET().build(), HttpResponse.BodyHandlers.ofString());
                JsonObject o = JsonParser.parseString(res.body()).getAsJsonObject();
                for (Map.Entry<String, JsonElement> e : o.entrySet()) {
                    if (e.getKey().equals("Max Souls")) {
                        maxSouls = e.getValue().getAsInt();
                        continue;
                    }
                    if (!e.getValue().isJsonArray()) continue;
                    List<int[]> list = new ArrayList<>();
                    for (JsonElement c : (JsonArray) e.getValue()) {
                        String[] p = c.getAsString().split(",");
                        list.add(new int[]{Integer.parseInt(p[0].trim()), Integer.parseInt(p[1].trim()), Integer.parseInt(p[2].trim())});
                    }
                    SOULS.put(e.getKey(), list);
                }
                if (Files.exists(FOUND_FILE)) FOUND.addAll(Files.readAllLines(FOUND_FILE));
                loaded = true;
            } catch (Exception e) {
                System.err.println("[MelonClient] fairy souls: " + e);
            } finally {
                loading = false;
            }
        }, "MelonClient fairy souls");
        t.setDaemon(true);
        t.start();
    }

    private static void save() {
        try {
            Files.write(FOUND_FILE, FOUND);
        } catch (Exception ignored) {
        }
    }

    private static String key(String loc, int[] p) {
        return loc + ":" + p[0] + "," + p[1] + "," + p[2];
    }

    static void init() {
        WorldDraw.register(f -> {
            if (!MiscConfig.fairySouls || !loaded || !SkyBlockState.onSkyBlock) return;
            Vec3 cam = f.camera();
            for (Map.Entry<String, List<int[]>> e : SOULS.entrySet()) {
                if (!island.isEmpty() && !e.getKey().equals(island)) continue;
                for (int[] p : e.getValue()) {
                    if (FOUND.contains(key(e.getKey(), p))) continue;
                    double d = cam.distanceToSqr(p[0], p[1], p[2]);
                    if (island.isEmpty() && d > 64 * 64) continue;
                    f.block(p[0], p[1], p[2], 0x60FF77DD, true);
                    if (d > 12 * 12) f.beam(p[0], p[1], p[2], 0xFFFF77DD);
                }
            }
        });
    }

    static void tick(Minecraft mc) {
        if (!MiscConfig.fairySouls || mc.player == null || !SkyBlockState.onSkyBlock || ++ticks % 40 != 0) return;
        load();
        String found = "";
        try {
            for (PlayerInfo pi : mc.getConnection().getListedOnlinePlayers()) {
                Component dn = pi.getTabListDisplayName();
                if (dn == null) continue;
                String s = dn.getString().trim();
                if (s.startsWith("Area: ") || s.startsWith("Dungeon: ")) {
                    found = AREAS.getOrDefault(s.substring(s.indexOf(':') + 1).trim().toLowerCase(Locale.ROOT), "");
                    break;
                }
            }
        } catch (RuntimeException ignored) {
        }
        island = found;
    }

    static void onChat(String raw) {
        if (!MiscConfig.fairySouls || raw == null || !loaded) return;
        String t = raw.replaceAll("§.", "").trim();
        if (!t.startsWith("SOUL! You found a Fairy Soul!") && !t.equals("You have already found that Fairy Soul!")) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        String bestKey = null;
        double best = 10 * 10;
        for (Map.Entry<String, List<int[]>> e : SOULS.entrySet()) {
            if (!island.isEmpty() && !e.getKey().equals(island)) continue;
            for (int[] p : e.getValue()) {
                double d = mc.player.position().distanceToSqr(p[0] + 0.5, p[1] + 0.5, p[2] + 0.5);
                if (d < best) {
                    best = d;
                    bestKey = key(e.getKey(), p);
                }
            }
        }
        if (bestKey != null && FOUND.add(bestKey)) save();
    }

    static int found() {
        return FOUND.size();
    }

    static int max() {
        return maxSouls;
    }

    static void reset() {
        FOUND.clear();
        save();
    }

    /** "N Fairy Souls" for a location key (or all), for the Trivia answers. */
    static String countText(String location) {
        if (!loaded) return null;
        int n = location == null ? maxSouls : SOULS.getOrDefault(location, List.of()).size();
        return n + " Fairy Souls";
    }
}
