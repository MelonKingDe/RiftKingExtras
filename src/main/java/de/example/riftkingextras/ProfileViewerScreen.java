package de.example.riftkingextras;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Profile viewer: /mc pv [name] shows a player's SkyBlock profile from the Hypixel API (your own API key, the same one
 * as for Stalking): SkyBlock level, skills, slayers, Catacombs, purse, bank, motes, Fairy and Enigma Souls and the
 * active pet. Click a profile name at the top to switch.
 */
public class ProfileViewerScreen extends Screen {
    private final Screen parent;
    private final String name;
    private volatile String status = "Loading...";
    private volatile List<JsonObject> profiles = List.of();
    private volatile String uuid = null;
    private int selected = 0;
    private final java.util.Map<Integer, java.util.Map<String, Double>> worth = new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.Set<Integer> worthAsked = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private void requestWorth(int index, JsonObject profile, JsonObject me) {
        if (!worthAsked.add(index)) return;
        Thread t = new Thread(() -> {
            try {
                worth.put(index, Networth.compute(me, profile));
                Thread.sleep(4000); // Auction House prices arrive in the background: count once more
                worth.put(index, Networth.compute(me, profile));
            } catch (Exception ignored) {
            }
        }, "MelonClient networth");
        t.setDaemon(true);
        t.start();
    }

    private static final long[] SKILL_XP = {50, 125, 200, 300, 500, 750, 1000, 1500, 2000, 3500, 5000, 7500, 10000, 15000, 20000, 30000, 50000, 75000,
            100000, 200000, 300000, 400000, 500000, 600000, 700000, 800000, 900000, 1000000, 1100000, 1200000, 1300000, 1400000, 1500000, 1600000,
            1700000, 1800000, 1900000, 2000000, 2100000, 2200000, 2300000, 2400000, 2500000, 2600000, 2750000, 2900000, 3100000, 3400000, 3700000,
            4000000, 4300000, 4600000, 4900000, 5200000, 5500000, 5800000, 6100000, 6400000, 6700000, 7000000};
    private static final long[] CATA_XP = {50, 75, 110, 160, 230, 330, 470, 670, 950, 1340, 1890, 2665, 3760, 5260, 7380, 10300, 14400, 20000, 27600,
            38000, 52500, 71500, 97000, 132000, 180000, 243000, 328000, 445000, 600000, 800000, 1065000, 1410000, 1900000, 2500000, 3300000, 4300000,
            5600000, 7200000, 9200000, 12000000, 15000000, 19000000, 24000000, 30000000, 38000000, 48000000, 60000000, 75000000, 93000000, 116250000};
    private static final String[][] SKILLS = {{"FARMING", "Farming", "60"}, {"MINING", "Mining", "60"}, {"COMBAT", "Combat", "60"},
            {"FORAGING", "Foraging", "54"}, {"FISHING", "Fishing", "50"}, {"ENCHANTING", "Enchanting", "60"}, {"ALCHEMY", "Alchemy", "50"},
            {"TAMING", "Taming", "60"}, {"CARPENTRY", "Carpentry", "50"}};
    private static final String[][] SLAYERS = {{"zombie", "Revenant"}, {"spider", "Tarantula"}, {"wolf", "Sven"}, {"enderman", "Voidgloom"},
            {"blaze", "Inferno"}, {"vampire", "Bloodfiend"}};
    private static final long[] SLAYER_ZOMBIE = {5, 15, 200, 1000, 5000, 20000, 100000, 400000, 1000000};
    private static final long[] SLAYER_SPIDER = {5, 25, 200, 1000, 5000, 20000, 100000, 400000, 1000000};
    private static final long[] SLAYER_OTHER = {10, 30, 250, 1500, 5000, 20000, 100000, 400000, 1000000};
    private static final long[] SLAYER_VAMPIRE = {20, 75, 240, 840, 2400};

    public ProfileViewerScreen(Screen parent, String name) {
        super(Component.literal("Profile"));
        this.parent = parent;
        this.name = name;
        load();
    }

    private void load() {
        if (StalkConfig.apiKey.isBlank()) {
            status = "No Hypixel API key set (Settings, Stalking).";
            return;
        }
        Thread t = new Thread(() -> {
            try {
                uuid = Stalker.uuidOf(name);
                JsonObject root = Stalker.get("https://api.hypixel.net/v2/skyblock/profiles?uuid=" + uuid, true);
                List<JsonObject> list = new ArrayList<>();
                if (root.has("profiles") && root.get("profiles").isJsonArray()) {
                    for (JsonElement e : root.getAsJsonArray("profiles")) list.add(e.getAsJsonObject());
                }
                if (list.isEmpty()) {
                    status = name + " has no SkyBlock profiles.";
                    return;
                }
                for (int i = 0; i < list.size(); i++) {
                    JsonObject p = list.get(i);
                    if (p.has("selected") && p.get("selected").getAsBoolean()) selected = i;
                }
                profiles = list;
                status = "";
                Achievements.count(a -> a.profilesViewed++);
            } catch (Exception e) {
                status = "Could not load: " + e.getMessage();
            }
        }, "MelonClient profile viewer");
        t.setDaemon(true);
        t.start();
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }

    // ------------------------------------------------------------------ helpers

    private static JsonObject obj(JsonObject o, String... path) {
        JsonObject cur = o;
        for (String p : path) {
            if (cur == null || !cur.has(p) || !cur.get(p).isJsonObject()) return null;
            cur = cur.getAsJsonObject(p);
        }
        return cur;
    }

    private static double num(JsonObject o, String key) {
        return o != null && o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsDouble() : 0;
    }

    /** Level with fraction from XP and a table of XP per level. */
    private static double level(double xp, long[] table, int cap) {
        int lvl = 0;
        double rest = xp;
        while (lvl < Math.min(cap, table.length) && rest >= table[lvl]) {
            rest -= table[lvl];
            lvl++;
        }
        if (lvl >= Math.min(cap, table.length)) return lvl;
        return lvl + rest / table[lvl];
    }

    /** Slayer level from total XP and the cumulative thresholds. */
    private static int slayerLevel(double xp, long[] cumulative) {
        int l = 0;
        while (l < cumulative.length && xp >= cumulative[l]) l++;
        return l;
    }

    // ------------------------------------------------------------------ drawing

    private int[] frame() {
        int pw = Math.min(this.width - 20, 520), ph = Math.min(this.height - 20, 420);
        return new int[]{(this.width - pw) / 2, (this.height - ph) / 2, pw, ph};
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        super.extractBackground(g, mx, my, delta);
        int[] f = frame();
        int px = f[0], py = f[1], pw = f[2], ph = f[3];
        int accent = Theme.accent();
        Font font = this.font;
        ClientSettingsScreen.fillRound(g, px, py, px + pw, py + ph, 8, 0xD005080A);
        ClientSettingsScreen.outlineRound(g, px, py, px + pw, py + ph, 8, 0x40FFFFFF);
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(px + 12, py + 10);
        pose.scale(1.4f, 1.4f);
        g.text(font, name, 0, 0, 0xFFFFFFFF, true);
        pose.popMatrix();
        if (!status.isEmpty()) {
            g.text(font, status, px + 12, py + 40, 0xFF8A949B, false);
            return;
        }
        List<JsonObject> ps = profiles;
        // profile tabs
        int tx = px + 14 + Math.round(font.width(name) * 1.4f) + 10;
        for (int i = 0; i < ps.size(); i++) {
            String cute = ps.get(i).has("cute_name") ? ps.get(i).get("cute_name").getAsString() : "Profile " + (i + 1);
            int w = font.width(cute) + 10;
            ClientSettingsScreen.fillRound(g, tx, py + 9, tx + w, py + 22, 4, i == selected ? RkeColors.withAlpha(accent, 0x70) : 0x20FFFFFF);
            g.text(font, cute, tx + 5, py + 12, i == selected ? 0xFFFFFFFF : 0xFFB8C0C6, false);
            tx += w + 4;
        }
        JsonObject profile = ps.get(Math.min(selected, ps.size() - 1));
        JsonObject me = obj(profile, "members", uuid);
        if (me == null) {
            g.text(font, "No data for this profile.", px + 12, py + 40, 0xFF8A949B, false);
            return;
        }
        double sbLevel = num(obj(me, "leveling"), "experience") / 100.0;
        JsonObject currencies = obj(me, "currencies");
        double purse = num(currencies, "coin_purse"), motes = num(currencies, "motes_purse");
        double bank = num(obj(profile, "banking"), "balance");
        double fairy = num(obj(me, "fairy_soul"), "total_collected");
        JsonObject enigma = obj(me, "rift", "enigma");
        int souls = enigma != null && enigma.has("found_souls") && enigma.get("found_souls").isJsonArray() ? enigma.getAsJsonArray("found_souls").size() : 0;
        String pet = "";
        JsonObject petsData = obj(me, "pets_data");
        if (petsData != null && petsData.has("pets") && petsData.get("pets").isJsonArray()) {
            for (JsonElement e : (JsonArray) petsData.get("pets")) {
                JsonObject p = e.getAsJsonObject();
                if (p.has("active") && p.get("active").getAsBoolean()) {
                    pet = (p.has("tier") ? p.get("tier").getAsString().charAt(0) + p.get("tier").getAsString().substring(1).toLowerCase(Locale.ROOT) + " " : "")
                            + (p.has("type") ? p.get("type").getAsString().replace('_', ' ') : "");
                }
            }
        }

        int col = (pw - 36) / 3;
        int top = py + 32;
        // column 1: skills
        int x = px + 12, y = top;
        y = card(g, x, y, col, "SKILLS", accent);
        JsonObject xp = obj(me, "player_data", "experience");
        double avg = 0;
        int counted = 0;
        for (String[] s : SKILLS) {
            double lv = level(num(xp, "SKILL_" + s[0]), SKILL_XP, Integer.parseInt(s[2]));
            if (!s[0].equals("CARPENTRY")) {
                avg += Math.floor(lv);
                counted++;
            }
            y = bar(g, x, y, col, s[1], lv, Integer.parseInt(s[2]), accent);
        }
        if (xp == null) g.text(font, "Skills API is off", x + 6, y, 0xFF8A949B, false);
        else g.text(font, String.format(Locale.ROOT, "Skill average %.1f", avg / Math.max(1, counted)), x + 6, y + 2, TrackerHud.LIGHT, false);

        // column 2: slayers and dungeons
        x = px + 18 + col;
        y = card(g, x, top, col, "SLAYERS", accent);
        JsonObject bosses = obj(me, "slayer", "slayer_bosses");
        for (String[] s : SLAYERS) {
            double sx = num(obj(bosses, s[0]), "xp");
            long[] table = switch (s[0]) {
                case "zombie" -> SLAYER_ZOMBIE;
                case "spider" -> SLAYER_SPIDER;
                case "vampire" -> SLAYER_VAMPIRE;
                default -> SLAYER_OTHER;
            };
            int lv = slayerLevel(sx, table);
            g.text(font, s[1], x + 6, y, TrackerHud.LIGHT, false);
            TrackerHud.right(g, font, "LVL " + lv + "  (" + TrackerHud.fmt(Math.round(sx)) + " XP)", x + col - 6, y, 0xFFFFFFFF);
            y += 11;
        }
        y += 6;
        y = card(g, x, y, col, "DUNGEONS", accent);
        double cataXp = num(obj(me, "dungeons", "dungeon_types", "catacombs"), "experience");
        y = bar(g, x, y, col, "Catacombs", level(cataXp, CATA_XP, 50), 50, accent);
        JsonObject classes = obj(me, "dungeons", "player_classes");
        for (String c : new String[]{"healer", "mage", "berserk", "archer", "tank"}) {
            double lv = level(num(obj(classes, c), "experience"), CATA_XP, 50);
            y = bar(g, x, y, col, c.substring(0, 1).toUpperCase(Locale.ROOT) + c.substring(1), lv, 50, accent);
        }

        // column 3: overview
        x = px + 24 + col * 2;
        y = card(g, x, top, col, "OVERVIEW", accent);
        String[][] rows = {
                {"SkyBlock level", String.format(Locale.ROOT, "%.0f", Math.floor(sbLevel))},
                {"Purse", TrackerHud.fmt(Math.round(purse))},
                {"Bank", bank > 0 ? TrackerHud.fmt(Math.round(bank)) : "-"},
                {"Motes", TrackerHud.fmt(Math.round(motes))},
                {"Fairy Souls", String.valueOf((long) fairy)},
                {"Enigma Souls", String.valueOf(souls)},
                {"Pet", pet.isEmpty() ? "-" : pet}};
        for (String[] r : rows) {
            g.text(font, r[0], x + 6, y, TrackerHud.LIGHT, false);
            TrackerHud.right(g, font, font.plainSubstrByWidth(r[1], col - 16 - font.width(r[0])), x + col - 6, y, 0xFFFFFFFF);
            y += 11;
        }
        // rough networth
        int idx = Math.min(selected, ps.size() - 1);
        requestWorth(idx, profile, me);
        y += 6;
        y = card(g, x, y, col, "NETWORTH", accent);
        java.util.Map<String, Double> nw = worth.get(idx);
        if (nw == null) {
            g.text(font, "Counting...", x + 6, y, TrackerHud.MUTED, false);
        } else {
            double sum = 0;
            for (double v : nw.values()) sum += v;
            pose.pushMatrix();
            pose.translate(x + 6, y);
            pose.scale(1.3f, 1.3f);
            g.text(font, "~" + TrackerHud.fmt(Math.round(sum)), 0, 0, TrackerHud.GOLD, true);
            pose.popMatrix();
            y += 14;
            for (java.util.Map.Entry<String, Double> e : nw.entrySet()) {
                if (e.getValue() <= 0) continue;
                g.text(font, e.getKey(), x + 6, y, TrackerHud.MUTED, false);
                TrackerHud.right(g, font, TrackerHud.fmt(Math.round(e.getValue())), x + col - 6, y, TrackerHud.LIGHT);
                y += 10;
            }
        }
    }

    private int card(GuiGraphicsExtractor g, int x, int y, int w, String title, int accent) {
        g.text(this.font, title, x + 6, y, accent, false);
        g.fill(x + 6 + this.font.width(title) + 4, y + 4, x + w - 4, y + 5, 0x30FFFFFF);
        return y + 13;
    }

    private int bar(GuiGraphicsExtractor g, int x, int y, int w, String label, double lv, int cap, int accent) {
        g.text(this.font, label, x + 6, y, TrackerHud.LIGHT, false);
        String l = lv >= cap ? String.valueOf(cap) : String.format(Locale.ROOT, "%.1f", lv);
        TrackerHud.right(g, this.font, l, x + w - 6, y, lv >= cap ? TrackerHud.GOLD : 0xFFFFFFFF);
        int bx = x + 6, bw = w - 12;
        g.fill(bx, y + 9, bx + bw, y + 10, 0x30FFFFFF);
        g.fill(bx, y + 9, bx + (int) Math.round(bw * Math.min(1, lv / cap)), y + 10, lv >= cap ? TrackerHud.GOLD : accent);
        return y + 14;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int[] f = frame();
        int tx = f[0] + 14 + Math.round(this.font.width(name) * 1.4f) + 10;
        List<JsonObject> ps = profiles;
        for (int i = 0; i < ps.size(); i++) {
            String cute = ps.get(i).has("cute_name") ? ps.get(i).get("cute_name").getAsString() : "Profile " + (i + 1);
            int w = this.font.width(cute) + 10;
            if (event.x() >= tx && event.x() < tx + w && event.y() >= f[1] + 9 && event.y() < f[1] + 22) {
                selected = i;
                return true;
            }
            tx += w + 4;
        }
        return super.mouseClicked(event, doubleClick);
    }
}
