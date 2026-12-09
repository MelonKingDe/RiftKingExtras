package de.example.riftkingextras;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Your own waypoints: /mc wp add <name> puts one where you stand (per island), /mc wp list, /mc wp remove <name>,
 * /mc wp clear. They show as beams in the world, and the nearest one with its distance and direction under the
 * crosshair. Coordinates in chat from other players ("x: 1, y: 2, z: 3") get a click to add them.
 */
public final class Waypoints {
    private Waypoints() {}

    public static final class Wp {
        public String name;
        public String island;
        public int x, y, z;
        public int color;
    }

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("riftkingextras-waypoints.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static List<Wp> list;
    private static String island = "";
    private static int ticks = 0;
    private static final int[] COLORS = {0xFF2BD67B, 0xFFFF5A6E, 0xFF55C8FF, 0xFFFFD24A, 0xFFB060FF, 0xFFFF9A3C};

    static List<Wp> all() {
        if (list == null) {
            try {
                if (Files.exists(FILE)) list = GSON.fromJson(Files.readString(FILE, StandardCharsets.UTF_8), new TypeToken<List<Wp>>() {}.getType());
            } catch (Exception ignored) {
            }
            if (list == null) list = new ArrayList<>();
        }
        return list;
    }

    private static void save() {
        try {
            Files.writeString(FILE, GSON.toJson(all()), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    static void init() {
        WorldDraw.register(f -> {
            if (!MiscConfig.waypoints) return;
            for (Wp w : all()) {
                if (!w.island.equals(island)) continue;
                f.block(w.x, w.y, w.z, (w.color & 0xFFFFFF) | 0x50000000, true);
                f.beam(w.x, w.y, w.z, w.color);
            }
        });
    }

    static void tick(Minecraft mc) {
        if (mc.player == null || ++ticks % 40 != 0) return;
        String found = SkyBlockState.onSkyBlock ? "skyblock" : "world";
        try {
            for (PlayerInfo pi : mc.getConnection().getListedOnlinePlayers()) {
                Component dn = pi.getTabListDisplayName();
                if (dn == null) continue;
                String s = dn.getString().trim();
                if (s.startsWith("Area: ") || s.startsWith("Dungeon: ")) {
                    found = s.substring(s.indexOf(':') + 1).trim();
                    break;
                }
            }
        } catch (RuntimeException ignored) {
        }
        island = found;
    }

    static String add(String name, int x, int y, int z) {
        all().removeIf(w -> w.name.equalsIgnoreCase(name) && w.island.equals(island));
        Wp w = new Wp();
        w.name = name;
        w.island = island;
        w.x = x;
        w.y = y;
        w.z = z;
        w.color = COLORS[all().size() % COLORS.length];
        all().add(w);
        save();
        Achievements.count(a -> a.waypointsAdded++);
        return "Waypoint §f" + name + "§7 added on " + island + " at " + x + ", " + y + ", " + z + ".";
    }

    static String addHere(String name) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return "Not in a world.";
        return add(name, mc.player.getBlockX(), mc.player.getBlockY() - 1, mc.player.getBlockZ());
    }

    static String remove(String name) {
        boolean r = all().removeIf(w -> w.name.equalsIgnoreCase(name) && w.island.equals(island));
        save();
        return r ? "Waypoint removed." : "No waypoint called " + name + " here.";
    }

    static String clear() {
        all().removeIf(w -> w.island.equals(island));
        save();
        return "All waypoints on " + island + " removed.";
    }

    static List<String> describe() {
        List<String> out = new ArrayList<>();
        for (Wp w : all()) out.add((w.island.equals(island) ? "§a" : "§8") + w.name + " §7(" + w.island + ") " + w.x + ", " + w.y + ", " + w.z);
        if (out.isEmpty()) out.add("§7No waypoints yet. /mc wp add <name>");
        return out;
    }

    /** "Bank 34m" under the crosshair, with an arrow pointing where to go. */
    static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (!MiscConfig.waypoints || !MiscConfig.waypointHint || mc.player == null || mc.gui.screen() != null) return;
        Wp best = null;
        double bd = Double.MAX_VALUE;
        for (Wp w : all()) {
            if (!w.island.equals(island)) continue;
            double d = mc.player.position().distanceToSqr(w.x + 0.5, w.y + 0.5, w.z + 0.5);
            if (d < bd) {
                bd = d;
                best = w;
            }
        }
        if (best == null) return;
        double dist = Math.sqrt(bd);
        double dx = best.x + 0.5 - mc.player.getX(), dz = best.z + 0.5 - mc.player.getZ();
        double angle = Math.toDegrees(Math.atan2(-dx, dz)) - mc.player.getYRot();
        angle = ((angle % 360) + 540) % 360 - 180;
        String arrow = Math.abs(angle) < 22.5 ? "↑" : Math.abs(angle) > 157.5 ? "↓" : angle > 0 ? (angle < 67.5 ? "↗" : angle < 112.5 ? "→" : "↘") : (angle > -67.5 ? "↖" : angle > -112.5 ? "←" : "↙");
        Font font = mc.font;
        String text = arrow + " " + best.name + " " + String.format(Locale.ROOT, "%.0fm", dist);
        g.text(font, text, g.guiWidth() / 2 - font.width(text) / 2, g.guiHeight() / 2 + 14, best.color, true);
    }

    /** On death: a "Last death" waypoint where you died, so you find your way back. */
    static void onDeath() {
        if (!MiscConfig.waypoints || !MiscConfig.deathWaypoint) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        int x = mc.player.getBlockX(), y = mc.player.getBlockY(), z = mc.player.getBlockZ();
        all().removeIf(w -> w.name.equals("Last death") && w.island.equals(island));
        Wp w = new Wp();
        w.name = "Last death";
        w.island = island;
        w.x = x;
        w.y = y;
        w.z = z;
        w.color = 0xFFFF5555;
        all().add(w);
        save();
    }

    private static final java.util.regex.Pattern COORDS = java.util.regex.Pattern.compile("x: ?(-?\\d+),? y: ?(-?\\d+),? z: ?(-?\\d+)");

    /** Coordinates someone posted: a clickable line to add them as a waypoint. */
    static void onChat(String raw) {
        if (!MiscConfig.waypoints || raw == null) return;
        String t = raw.replaceAll("§.", "");
        String trimmed = t.trim();
        if (trimmed.startsWith("\u2620 You ") || trimmed.startsWith("You died")) onDeath();
        if (t.startsWith("[Melon]")) return;
        java.util.regex.Matcher m = COORDS.matcher(t);
        if (!m.find()) return;
        String cmd = "/mc wp at " + m.group(1) + " " + m.group(2) + " " + m.group(3);
        ChatOut.send(Component.literal("§a[Melon] §7Coordinates in chat: ")
                .append(Component.literal("§a[Add waypoint]").withStyle(st -> st.withClickEvent(new net.minecraft.network.chat.ClickEvent.RunCommand(cmd)))));
    }
}
