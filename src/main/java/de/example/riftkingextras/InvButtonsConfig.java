package de.example.riftkingextras;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** The inventory buttons, stored in config/riftkingextras-invbuttons.json. */
public final class InvButtonsConfig {
    /** One button: its place around the inventory, command, key, look and icon. */
    public static final class Button {
        public String slot = "";          // "top0".."top7", "bottom0".., "left0".., "right0"..
        public String command = "";
        public int key = KeybindConfig.NONE;
        public int background = 0;       // 0 = RiftKing style, 1.. = flat colors
        public String iconItem = "";     // a Minecraft item id, e.g. "minecraft:chest"
        public String iconStack = "";    // or a whole item (SkyBlock items with their own texture), encoded
        public String iconPlayer = "";   // or the head of a player (name)
        public int dx = 0, dy = 0;       // moved by hand (pixels)
        public float scale = 1.0f;

        public Button() {}

        Button(String slot) {
            this.slot = slot;
        }
    }

    public static volatile boolean enabled = true;
    public static final List<Button> buttons = new CopyOnWriteArrayList<>();

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("riftkingextras-invbuttons.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static class Data {
        boolean enabled = true;
        List<Button> buttons = new ArrayList<>();
    }

    private InvButtonsConfig() {}

    static Button at(String slot) {
        for (Button b : buttons) if (b.slot.equals(slot)) return b;
        return null;
    }

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                Data d = GSON.fromJson(Files.readString(FILE), Data.class);
                if (d != null) {
                    enabled = d.enabled;
                    buttons.clear();
                    if (d.buttons != null) {
                        for (Button b : d.buttons) {
                            if (b == null || b.slot == null || b.slot.isBlank()) continue;
                            if (b.command == null) b.command = "";
                            if (b.iconItem == null) b.iconItem = "";
                            if (b.iconStack == null) b.iconStack = "";
                            if (b.iconPlayer == null) b.iconPlayer = "";
                            b.scale = Math.max(0.5f, Math.min(2.0f, b.scale <= 0 ? 1f : b.scale));
                            buttons.add(b);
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
            d.buttons = new ArrayList<>(buttons);
            Files.writeString(FILE, GSON.toJson(d));
        } catch (Exception ignored) {}
    }
}
