package de.example.riftkingextras;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3x2fStack;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Rift helpers: Enigma Soul waypoints (found ones are remembered), the Effigies still to break in Stillgore Château,
 * the parkour paths in the Mirrorverse, and a big HEAL warning when your health is low in the Château.
 * Waypoint positions: Skyblocker's open data (LGPL-3.0).
 */
public final class RiftHelpers {
    private RiftHelpers() {}

    private static final List<int[]> SOULS = new ArrayList<>();
    private static final List<int[]> MIRROR = new ArrayList<>();
    private static final int[][] EFFIGIES = {{150, 79, 95}, {193, 93, 119}, {235, 110, 147}, {293, 96, 134}, {262, 99, 94}, {240, 129, 118}};
    private static final List<int[]> EFFIGIES_LEFT = new ArrayList<>();
    private static final Path FOUND_FILE = FabricLoader.getInstance().getConfigDir().resolve("riftkingextras-enigma.json");
    private static final Set<String> FOUND = new HashSet<>();
    private static boolean loaded = false;
    private static String area = "";
    private static int ticks = 0;
    private static long lastHealSound = 0;
    private static boolean healNow = false;

    private static String key(int[] p) {
        return p[0] + "," + p[1] + "," + p[2];
    }

    private static void load() {
        if (loaded) return;
        loaded = true;
        try {
            var res = Minecraft.getInstance().getResourceManager().getResource(Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "rift/waypoints.json"));
            if (res.isPresent()) {
                try (Reader r = new InputStreamReader(res.get().open(), StandardCharsets.UTF_8)) {
                    JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
                    for (JsonElement e : o.getAsJsonArray("souls")) SOULS.add(pos(e.getAsJsonArray()));
                    for (var sec : o.getAsJsonObject("mirrorverse").entrySet())
                        for (JsonElement e : sec.getValue().getAsJsonArray()) MIRROR.add(pos(e.getAsJsonArray()));
                }
            }
        } catch (Exception e) {
            System.err.println("[MelonClient] rift waypoints: " + e);
        }
        try {
            if (Files.exists(FOUND_FILE)) {
                for (JsonElement e : JsonParser.parseString(Files.readString(FOUND_FILE)).getAsJsonArray()) FOUND.add(e.getAsString());
            }
        } catch (Exception e) {
            System.err.println("[MelonClient] enigma souls: " + e);
        }
    }

    private static int[] pos(JsonArray a) {
        return new int[]{a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()};
    }

    private static void saveFound() {
        try {
            JsonArray a = new JsonArray();
            for (String s : FOUND) a.add(s);
            Files.writeString(FOUND_FILE, new Gson().toJson(a));
        } catch (Exception e) {
            System.err.println("[MelonClient] enigma souls: " + e);
        }
    }

    static void init() {
        WorldDraw.register(RiftHelpers::draw);
    }

    // ------------------------------------------------------------------ tick: area, effigies, health

    static void tick(Minecraft mc) {
        if (++ticks % 10 != 0) return;
        if (!SkyBlockState.inRift || mc.player == null) {
            area = "";
            EFFIGIES_LEFT.clear();
            healNow = false;
            return;
        }
        load();
        try {
            ScoreboardReader.Board b = ScoreboardReader.read(mc);
            if (b == null) return;
            StringBuilder all = new StringBuilder();
            List<int[]> left = new ArrayList<>();
            for (Component line : b.lines()) {
                String s = ScoreboardModel.letters(line);
                all.append(s.toLowerCase(Locale.ROOT)).append('\n');
                if (s.contains("Effigies")) {
                    // one symbol per effigy: grey ones are still standing
                    List<Integer> colors = new ArrayList<>();
                    line.visitUnbounded((style, part) -> {
                        for (int i = 0; i < part.length(); i++) {
                            if (part.charAt(i) == '⧯') colors.add(style.getColor() == null ? -1 : style.getColor().getValue());
                        }
                        return Optional.empty();
                    }, Style.EMPTY);
                    int gray = TextColor.fromLegacyFormat(ChatFormatting.GRAY).getValue();
                    for (int i = 0; i < colors.size() && i < EFFIGIES.length; i++) if (colors.get(i) == gray) left.add(EFFIGIES[i]);
                }
            }
            area = all.toString();
            EFFIGIES_LEFT.clear();
            EFFIGIES_LEFT.addAll(left);
        } catch (RuntimeException ignored) {
        }
        boolean chateau = area.contains("stillgore") || area.contains("chateau") || area.contains("château");
        healNow = MiscConfig.riftHealWarning && chateau && mc.player.getHealth() <= MiscConfig.riftHealHearts * 2f;
        if (healNow && System.currentTimeMillis() - lastHealSound > 2000) {
            lastHealSound = System.currentTimeMillis();
            mc.getSoundManager().play(de.example.riftkingextras.compat.Sounds.forUI(SoundEvents.NOTE_BLOCK_PLING.value(), 0.6f, 0.9f));
        }
    }

    static void onChat(String text) {
        if (!SkyBlockState.inRift) return;
        String t = text.replaceAll("§.", "").trim();
        if (t.equals("SOUL! You unlocked an Enigma Soul!") || t.equals("You have already found that Enigma Soul!")) markNearest(true);
    }

    // ------------------------------------------------------------------ enigma souls

    private static int[] nearest(boolean wantFound) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return null;
        load();
        Vec3 p = mc.player.position();
        int[] best = null;
        double bd = Double.MAX_VALUE;
        for (int[] s : SOULS) {
            if (FOUND.contains(key(s)) == wantFound) continue;
            double d = p.distanceToSqr(s[0] + 0.5, s[1] + 0.5, s[2] + 0.5);
            if (d < bd) {
                bd = d;
                best = s;
            }
        }
        return bd < 64 * 64 ? best : null;
    }

    /** Marks the nearest soul as found (or the nearest found one as missing again). */
    static boolean markNearest(boolean found) {
        int[] s = nearest(found);
        if (s == null) return false;
        if (found) FOUND.add(key(s));
        else FOUND.remove(key(s));
        saveFound();
        return true;
    }

    static int foundCount() {
        load();
        return FOUND.size();
    }

    static int soulCount() {
        load();
        return SOULS.size();
    }

    static void resetFound() {
        FOUND.clear();
        saveFound();
    }

    // ------------------------------------------------------------------ drawing

    private static void draw(WorldDraw.Frame f) {
        if (!SkyBlockState.inRift) return;
        load();
        Vec3 cam = f.camera();
        if (MiscConfig.riftEnigma) {
            for (int[] s : SOULS) {
                boolean found = FOUND.contains(key(s));
                if (found && !MiscConfig.riftEnigmaShowFound) continue;
                int c = found ? 0x40FF4040 : 0x6033E07A;
                f.block(s[0], s[1], s[2], c, true);
                if (!found && cam.distanceToSqr(s[0], s[1], s[2]) > 16 * 16) f.beam(s[0], s[1], s[2], 0xFF33E07A);
            }
        }
        if (MiscConfig.riftEffigies) {
            for (int[] e : EFFIGIES_LEFT) {
                f.block(e[0], e[1], e[2], 0x70FF3030, true);
                f.beam(e[0], e[1], e[2], 0xFFFF3030);
            }
        }
        if (MiscConfig.riftMirrorverse && area.contains("mirrorverse")) {
            for (int[] m : MIRROR) {
                if (cam.distanceToSqr(m[0], m[1], m[2]) > 48 * 48) continue;
                f.block(m[0], m[1], m[2], 0x55FF3030, false);
            }
        }
    }

    /** The heal warning in the middle of the screen. */
    static void render(GuiGraphicsExtractor g) {
        if (!healNow) return;
        Font font = Minecraft.getInstance().font;
        String t = "HEAL NOW!";
        float pulse = 1f + 0.08f * (float) Math.sin(System.currentTimeMillis() / 120.0);
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(g.guiWidth() / 2f, g.guiHeight() / 2f - 40);
        pose.scale(2.6f * pulse, 2.6f * pulse);
        g.text(font, t, -font.width(t) / 2, -4, 0xFFFF3030, true);
        pose.popMatrix();
        String sub = "Eat a Healing Melon";
        g.text(font, sub, g.guiWidth() / 2 - font.width(sub) / 2, g.guiHeight() / 2 - 22, 0xFFFFB0B0, true);
    }
}
