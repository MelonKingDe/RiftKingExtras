package de.example.riftkingextras;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Command keybinds, stored in config/riftkingextras-keybinds.json. */
public final class KeybindConfig {
    public static final int MAX_BINDS = 30;
    public static final int NONE = -1;

    /** One keybind: the command(s) and the key (a keyboard key, or a mouse button 2-7 stored as 1000 + button). */
    public static final class Bind {
        public String command = "";
        public int key = NONE;
        public int modifier = 0;          // 0 = none, 1 = Shift, 2 = Ctrl, 3 = Alt
        public boolean enabled = true;
        public boolean inGui = false;     // also while a menu (chest, inventory) is open

        public Bind() {}

        Bind(String command) {
            this.command = command;
        }
    }

    public static volatile boolean enabled = true;
    public static volatile boolean allowAllInGui = false;
    public static final List<Bind> binds = new CopyOnWriteArrayList<>();

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("riftkingextras-keybinds.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static class Data {
        boolean enabled = true, allowAllInGui = false;
        List<Bind> binds = new ArrayList<>();
    }

    private KeybindConfig() {}

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                Data d = GSON.fromJson(Files.readString(FILE), Data.class);
                if (d != null) {
                    enabled = d.enabled;
                    allowAllInGui = d.allowAllInGui;
                    binds.clear();
                    if (d.binds != null) {
                        for (Bind b : d.binds) {
                            if (b == null || b.command == null || b.command.isBlank() || binds.size() >= MAX_BINDS) continue;
                            b.modifier = Math.max(0, Math.min(3, b.modifier));
                            binds.add(b);
                        }
                    }
                }
            }
        } catch (Exception ignored) {}
    }

    public static synchronized void save() {
        try {
            Data d = new Data();
            d.enabled = enabled;
            d.allowAllInGui = allowAllInGui;
            d.binds = new ArrayList<>(binds);
            Files.writeString(FILE, GSON.toJson(d));
        } catch (Exception ignored) {}
    }
}
