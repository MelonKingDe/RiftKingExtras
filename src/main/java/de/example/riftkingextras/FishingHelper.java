package de.example.riftkingextras;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.FishingHook;
import org.joml.Matrix3x2fStack;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Fishing: "REEL IN!" with a sound when the bobber shows !!!, a timer since the cast, and a sea creature tracker
 * (catches this session, per hour, the last ones, an alert for legendary and mythic ones and how many catches since
 * your last one of each). Catch messages: Skyblocker's open data (LGPL-3.0).
 */
public final class FishingHelper {
    private FishingHelper() {}

    private record Creature(String name, String message, String rarity) {}

    public static final class Since {
        public Map<String, Integer> sinceRare = new HashMap<>(); // catches since the last one of each rare creature
        public Map<String, Long> lastRare = new HashMap<>();
        public int total = 0;
    }

    private static final List<Creature> CREATURES = new ArrayList<>();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("riftkingextras-fishing.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Since since;
    private static boolean loaded = false;
    private static final Map<String, Integer> SESSION = new LinkedHashMap<>();
    private static int sessionTotal = 0;
    private static long sessionStart = 0, castAt = 0;
    private static boolean bite = false;
    private static String lastCatch = "";

    private static void load() {
        if (loaded) return;
        loaded = true;
        try {
            var res = Minecraft.getInstance().getResourceManager().getResource(Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "fishing/sea_creatures.json"));
            if (res.isPresent()) try (Reader r = new InputStreamReader(res.get().open(), StandardCharsets.UTF_8)) {
                for (JsonElement e : JsonParser.parseReader(r).getAsJsonArray()) {
                    JsonArray a = e.getAsJsonArray();
                    CREATURES.add(new Creature(a.get(0).getAsString(), a.get(1).getAsString(), a.get(2).getAsString()));
                }
            }
        } catch (Exception e) {
            System.err.println("[MelonClient] sea creatures: " + e);
        }
        try {
            if (Files.exists(FILE)) since = GSON.fromJson(Files.readString(FILE, StandardCharsets.UTF_8), Since.class);
        } catch (Exception ignored) {
        }
        if (since == null) since = new Since();
        if (since.sinceRare == null) since.sinceRare = new HashMap<>();
        if (since.lastRare == null) since.lastRare = new HashMap<>();
    }

    private static void save() {
        try {
            Files.writeString(FILE, GSON.toJson(since), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    static int sessionCount() {
        return sessionTotal;
    }

    private static boolean rare(String rarity) {
        return rarity.equals("LEGENDARY") || rarity.equals("MYTHIC");
    }

    static void onChat(String raw) {
        if (!MiscConfig.fishing || raw == null || !SkyBlockState.onSkyBlock) return;
        load();
        String t = raw.replaceAll("§.", "").trim();
        boolean dbl = t.startsWith("It's a Double Hook!");
        for (Creature c : CREATURES) {
            if (!t.contains(c.message())) continue;
            if (sessionStart == 0) sessionStart = System.currentTimeMillis();
            int n = dbl ? 2 : 1;
            SESSION.merge(c.name(), n, Integer::sum);
            sessionTotal += n;
            lastCatch = c.name();
            since.total += n;
            for (Creature r : CREATURES) if (rare(r.rarity())) since.sinceRare.merge(r.name(), n, Integer::sum);
            if (rare(c.rarity())) {
                int was = since.sinceRare.getOrDefault(c.name(), 0) - n;
                since.sinceRare.put(c.name(), 0);
                since.lastRare.put(c.name(), System.currentTimeMillis());
                Achievements.count(a -> a.rareSeaCreatures++);
                if (MiscConfig.fishingAlerts) {
                    Titles.show("sc", c.name().toUpperCase(Locale.ROOT) + "!", c.rarity().equals("MYTHIC") ? 0xFFFF55FF : 0xFFFFAA00, 3500, true);
                    ChatOut.send(Component.literal("§a[Melon] §7" + c.name() + " after §f" + Math.max(0, was) + "§7 catches."));
                }
            }
            save();
            break;
        }
    }

    static void tick(Minecraft mc) {
        if (!MiscConfig.fishing || mc.player == null || mc.level == null) return;
        FishingHook hook = mc.player.fishing;
        if (hook == null) {
            castAt = 0;
            bite = false;
            return;
        }
        if (castAt == 0) castAt = System.currentTimeMillis();
        boolean now = false;
        for (ArmorStand a : mc.level.getEntitiesOfClass(ArmorStand.class, hook.getBoundingBox().inflate(1.5, 3, 1.5), ArmorStand::hasCustomName)) {
            if (a.getName().getString().contains("!!!")) now = true;
        }
        if (now && !bite && MiscConfig.fishingReel) Titles.show("reel", "REEL IN!", 0xFFFF5555, 900, true);
        bite = now;
    }

    // ------------------------------------------------------------------ HUD

    static final int W = 160;

    private static List<String[]> rows() {
        List<String[]> r = new ArrayList<>();
        if (castAt > 0) r.add(new String[]{"Bobber", String.format(Locale.ROOT, "%.1fs", (System.currentTimeMillis() - castAt) / 1000.0)});
        r.add(new String[]{"Sea creatures", String.valueOf(sessionTotal)});
        if (sessionTotal > 0) {
            long span = Math.max(60_000, System.currentTimeMillis() - sessionStart);
            r.add(new String[]{"Per hour", String.format(Locale.ROOT, "%.0f", sessionTotal * 3_600_000.0 / span)});
            r.add(new String[]{"Last", lastCatch});
        }
        load();
        // the rare ones you have met, with catches since the last
        for (Map.Entry<String, Long> e : since.lastRare.entrySet()) {
            r.add(new String[]{e.getKey(), since.sinceRare.getOrDefault(e.getKey(), 0) + " since"});
            if (r.size() > 9) break;
        }
        return r;
    }

    static int height() {
        return TrackerHud.HEADER_H + rows().size() * 11 + 5;
    }

    static int scaledWidth() {
        return (int) Math.ceil(W * MiscConfig.fishingScale);
    }

    static int scaledHeight() {
        return (int) Math.ceil(height() * MiscConfig.fishingScale);
    }

    static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (!MiscConfig.fishing || !MiscConfig.fishingHud || mc.player == null) return;
        if (HudEditScreen.previewing(mc, HudKind.FISHING)) return;
        boolean rod = mc.player.getMainHandItem().getHoverName().getString().toLowerCase(Locale.ROOT).contains("rod") || mc.player.fishing != null;
        if (!rod) return;
        int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();
        draw(g, HudKind.FISHING.clampX(sw, MiscConfig.fishingX), HudKind.FISHING.clampY(sh, MiscConfig.fishingY));
    }

    static void draw(GuiGraphicsExtractor g, int x, int y) {
        Font font = Minecraft.getInstance().font;
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(MiscConfig.fishingScale, MiscConfig.fishingScale);
        int h = height();
        TrackerHud.rrect(g, 0, 0, W, h, 0xCC0E0E14);
        TrackerHud.border(g, 0, 0, W, h, 0x33FFFFFF);
        GlowBorder.decorate(g, 0, 0, W, h, "fishing");
        g.text(font, "FISHING", 8, 4, Theme.accent(), false);
        TrackerHud.rect(g, 6, TrackerHud.HEADER_H - 2, W - 6, TrackerHud.HEADER_H - 1, 0x22FFFFFF);
        int ry = TrackerHud.HEADER_H + 2;
        for (String[] r : rows()) {
            String label = font.plainSubstrByWidth(r[0], W - 16 - font.width(r[1]) - 6);
            g.text(font, label, 8, ry, TrackerHud.LIGHT, false);
            TrackerHud.right(g, font, r[1], W - 8, ry, 0xFFFFFFFF);
            ry += 11;
        }
        pose.popMatrix();
    }
}
