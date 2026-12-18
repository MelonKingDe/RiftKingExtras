package de.example.riftkingextras;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Settings of the better F3 screen, stored in config/riftkingextras-f3.json. */
public final class F3Config {
    /** One module (or a spacer) in the list: where it is, its colors and which lines are off. */
    public static final class Module {
        public String id = "";
        public boolean enabled = true;
        public int side = 0;               // 0 = left, 1 = right
        public int nameColor = 0xFFB060FF;
        public int valueColor = 0xFFFFFFFF;
        public List<String> hiddenLines = new ArrayList<>();

        public Module() {}

        Module(String id, int side, int nameColor) {
            this.id = id;
            this.side = side;
            this.nameColor = nameColor;
        }
    }

    public static volatile boolean enabled = true;
    public static volatile boolean autoF3 = false;        // open F3 when you join a world
    public static volatile boolean shadow = true;
    public static volatile boolean spaceEveryModule = false;
    public static volatile boolean animations = true;
    public static volatile int animationSpeed = 100;     // percent
    public static volatile int fontScale = 100;          // percent
    public static volatile int backgroundColor = 0x6F505050;
    public static volatile boolean hideSidebar = true;
    public static volatile boolean hideBossbar = true;
    public static final List<Module> modules = new CopyOnWriteArrayList<>();

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("riftkingextras-f3.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static class Data {
        boolean enabled = true, autoF3 = false, shadow = true, spaceEveryModule = false, animations = true;
        boolean hideSidebar = true, hideBossbar = true;
        int animationSpeed = 100, fontScale = 100, backgroundColor = 0x6F505050;
        List<Module> modules = new ArrayList<>();
    }

    private F3Config() {}

    /** The default list: like BetterF3, the game info on the left and the system info on the right. */
    static void resetModules() {
        modules.clear();
        modules.add(new Module("minecraft", 0, 0xFFA0A0A0));
        modules.add(new Module("fps", 0, 0xFFFFCB6B));
        modules.add(new Module("server", 0, 0xFF7FDBCA));
        modules.add(new Module("coords", 0, 0xFFFF5370));
        modules.add(new Module("chunks", 0, 0xFF82AAFF));
        modules.add(new Module("location", 0, 0xFFC3E88D));
        modules.add(new Module("entity", 0, 0xFFF78C6C));
        modules.add(new Module("skyblock", 0, 0xFFB060FF));
        modules.add(new Module("system", 1, 0xFF89DDFF));
        modules.add(new Module("misc", 1, 0xFFC792EA));
        modules.add(new Module("target", 1, 0xFFFFCB6B));
        modules.add(new Module("help", 1, 0xFF9AA0A6));
    }

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                Data d = GSON.fromJson(Files.readString(FILE), Data.class);
                if (d != null) {
                    enabled = d.enabled; autoF3 = d.autoF3; shadow = d.shadow; spaceEveryModule = d.spaceEveryModule;
                    animations = d.animations; hideSidebar = d.hideSidebar; hideBossbar = d.hideBossbar;
                    animationSpeed = Math.max(25, Math.min(400, d.animationSpeed));
                    fontScale = Math.max(50, Math.min(150, d.fontScale));
                    backgroundColor = d.backgroundColor;
                    modules.clear();
                    if (d.modules != null) {
                        for (Module m : d.modules) {
                            if (m == null || m.id == null || !F3Modules.exists(m.id)) continue;
                            if (m.hiddenLines == null) m.hiddenLines = new ArrayList<>();
                            modules.add(m);
                        }
                    }
                }
            }
        } catch (Exception ignored) {}
        if (modules.isEmpty()) resetModules();
    }

    public static synchronized void save() {
        try {
            Data d = new Data();
            d.enabled = enabled; d.autoF3 = autoF3; d.shadow = shadow; d.spaceEveryModule = spaceEveryModule;
            d.animations = animations; d.hideSidebar = hideSidebar; d.hideBossbar = hideBossbar;
            d.animationSpeed = animationSpeed; d.fontScale = fontScale; d.backgroundColor = backgroundColor;
            d.modules = new ArrayList<>(modules);
            Files.writeString(FILE, GSON.toJson(d));
        } catch (Exception ignored) {}
    }
}
