package de.example.riftkingextras;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Settings of the stalking HUD, stored in config/riftkingextras-stalk.json (the Hypixel API key too). */
public final class StalkConfig {
    public static final int MAX_NAMES = 5;

    public static volatile boolean enabled = false;
    public static volatile String apiKey = "";
    public static final List<String> names = new CopyOnWriteArrayList<>();
    public static volatile boolean chatOnChange = true; // a chat line when someone comes online, goes offline or changes island
    public static volatile int intervalSeconds = 60;
    public static volatile boolean syncWithApp = true; // share checks with the Companion app (ntfy.sh)

    public static int x = -1, y = 260;
    public static volatile float scale = 1.0f;

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("riftkingextras-stalk.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static class Data {
        boolean enabled = false, chatOnChange = true, syncWithApp = true;
        String apiKey = "";
        List<String> names = new ArrayList<>();
        int intervalSeconds = 60, x = -1, y = 260;
        float scale = 1.0f;
    }

    private StalkConfig() {}

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                Data d = GSON.fromJson(Files.readString(FILE), Data.class);
                if (d != null) {
                    enabled = d.enabled;
                    chatOnChange = d.chatOnChange;
                    syncWithApp = d.syncWithApp;
                    if (d.apiKey != null) apiKey = d.apiKey.trim();
                    names.clear();
                    if (d.names != null) {
                        for (String n : d.names) if (n != null && !n.isBlank() && names.size() < MAX_NAMES) names.add(n.trim());
                    }
                    intervalSeconds = Math.max(30, Math.min(600, d.intervalSeconds));
                    x = d.x; y = d.y;
                    if (d.scale >= 0.25f && d.scale <= 2.0f) scale = d.scale;
                }
            }
        } catch (Exception ignored) {}
    }

    public static synchronized void save() {
        try {
            Data d = new Data();
            d.enabled = enabled; d.chatOnChange = chatOnChange; d.syncWithApp = syncWithApp; d.apiKey = apiKey; d.names = new ArrayList<>(names);
            d.intervalSeconds = intervalSeconds; d.x = x; d.y = y; d.scale = scale;
            Files.writeString(FILE, GSON.toJson(d));
        } catch (Exception ignored) {}
    }
}
