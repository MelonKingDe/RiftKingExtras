package de.example.riftkingextras;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2fStack;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Profile viewer (/pv [name] [page] or /mc pv): every part of a SkyBlock profile from the Hypixel API (your own key) in
 * 20 tabs - overview with networth and weight, all inventories with tooltips and values, accessories with missing ones,
 * pets, skills, slayers, dungeons, collections, minions, garden, mining, fishing, Crimson Isle, Rift, museum, bestiary,
 * chocolate factory, bingo, auctions and Elite rankings. Switch profiles at the top, search another player at the top
 * right, click co-op members to open them.
 */
public class ProfileViewerScreen extends Screen {
    static final String[] TABS = {"Overview", "Inventory", "Accessories", "Pets", "Skills", "Slayers", "Dungeons", "Collections", "Minions",
            "Garden", "Mining", "Fishing", "Crimson Isle", "Rift", "Museum", "Bestiary", "Chocolate", "Bingo", "Auctions", "Rankings"};
    static final String[] INV = {"Inventory", "Storage", "Wardrobe", "Equipment Wardrobe", "Vault", "Accessory Bag", "Fishing Bag",
            "Quiver", "Potion Bag", "Sacks"};

    static final net.minecraft.world.item.Item[] TAB_ICONS = {Items.PAPER, Items.CHEST, Items.EMERALD, Items.BONE, Items.EXPERIENCE_BOTTLE,
            Items.ROTTEN_FLESH, Items.WITHER_SKELETON_SKULL, Items.PAINTING, Items.COBBLESTONE, Items.WHEAT, Items.IRON_PICKAXE,
            Items.FISHING_ROD, Items.NETHER_WART_BLOCK, Items.ENDER_EYE, Items.GOLD_BLOCK, Items.SPIDER_EYE, Items.COCOA_BEANS,
            Items.TARGET, Items.GOLD_INGOT, Items.GOLDEN_HOE};
    static final net.minecraft.world.item.Item[] INV_ICONS = {Items.CHEST, Items.ENDER_CHEST, Items.LEATHER_CHESTPLATE, Items.LEAD,
            Items.BARREL, Items.EMERALD, Items.FISHING_ROD, Items.ARROW, Items.POTION, Items.LEATHER};
    private static final Map<net.minecraft.world.item.Item, ItemStack> STACKS = new HashMap<>();
    private boolean profilesOpen = false, linksOpen = false;
    private ItemStack headStack = null;

    private final Screen parent;
    private final String name;
    private volatile String status = "Loading...";
    private volatile List<JsonObject> profiles = List.of();
    private volatile String uuid = null;
    private int selected = 0, tab = 0, invTab = 0;
    private final int[] scroll = new int[TABS.length];
    private final int[] contentH = new int[TABS.length];
    private final Map<String, Object> extra = new ConcurrentHashMap<>();
    private final Map<Integer, Map<String, Double>> worth = new ConcurrentHashMap<>();
    private final java.util.Set<Integer> worthAsked = ConcurrentHashMap.newKeySet();
    private EditBox search, filter;
    private List<Component> tooltip = null;
    private int tipX, tipY;
    private final List<Runnable> clicks = new ArrayList<>();
    private final List<int[]> clickAreas = new ArrayList<>();

    // ------------------------------------------------------------------ tables (public SkyBlock numbers)

    static final long[] SKILL_XP = {50, 125, 200, 300, 500, 750, 1000, 1500, 2000, 3500, 5000, 7500, 10000, 15000, 20000, 30000, 50000, 75000,
            100000, 200000, 300000, 400000, 500000, 600000, 700000, 800000, 900000, 1000000, 1100000, 1200000, 1300000, 1400000, 1500000, 1600000,
            1700000, 1800000, 1900000, 2000000, 2100000, 2200000, 2300000, 2400000, 2500000, 2600000, 2750000, 2900000, 3100000, 3400000, 3700000,
            4000000, 4300000, 4600000, 4900000, 5200000, 5500000, 5800000, 6100000, 6400000, 6700000, 7000000};
    static final long[] CATA_XP = {50, 75, 110, 160, 230, 330, 470, 670, 950, 1340, 1890, 2665, 3760, 5260, 7380, 10300, 14400, 20000, 27600,
            38000, 52500, 71500, 97000, 132000, 180000, 243000, 328000, 445000, 600000, 800000, 1065000, 1410000, 1900000, 2500000, 3300000, 4300000,
            5600000, 7200000, 9200000, 12000000, 15000000, 19000000, 24000000, 30000000, 38000000, 48000000, 60000000, 75000000, 93000000, 116250000};
    /** {api key, name, base cap}; farming, foraging and taming caps grow (see skillCap). */
    static final String[][] SKILLS = {{"FARMING", "Farming", "50"}, {"MINING", "Mining", "60"}, {"COMBAT", "Combat", "60"},
            {"FORAGING", "Foraging", "50"}, {"FISHING", "Fishing", "50"}, {"ENCHANTING", "Enchanting", "60"}, {"ALCHEMY", "Alchemy", "50"},
            {"TAMING", "Taming", "50"}, {"CARPENTRY", "Carpentry", "50"}, {"HUNTING", "Hunting", "50"}, {"RUNECRAFTING", "Runecrafting", "25"},
            {"SOCIAL", "Social", "25"}};
    static final long[] RUNE_XP = {50, 100, 125, 160, 200, 250, 315, 400, 500, 625, 785, 1000, 1250, 1600, 2000, 2465, 3125, 4000, 5000,
            6200, 7800, 9800, 12200, 15300, 19050};
    static final long[] SOCIAL_XP = {50, 100, 150, 250, 500, 750, 1000, 1250, 1500, 2000, 2500, 3000, 3750, 4500, 6000, 8000, 10000,
            12500, 15000, 20000, 25000, 30000, 35000, 40000, 50000};

    static long[] skillTable(String key) {
        return key.equals("RUNECRAFTING") ? RUNE_XP : key.equals("SOCIAL") ? SOCIAL_XP : SKILL_XP;
    }

    /** The level cap this player has right now (farming: Jacob perks, foraging: extra cap, taming: George sacrifices). */
    static int skillCap(String key, int base, JsonObject me) {
        switch (key) {
            case "FARMING" -> {
                JsonObject perks = obj(me, "jacobs_contest", "perks");
                return base + (int) num(perks, "farming_level_cap");
            }
            case "FORAGING" -> {
                return base + (int) Math.min(7, num(obj(me, "player_data", "experience"), "SKILL_FORAGING_extra_level_cap"));
            }
            case "TAMING" -> {
                return Math.min(60, base + arr(obj(me, "pets_data", "pet_care"), "pet_types_sacrificed").size());
            }
            default -> {
                return base;
            }
        }
    }

    /** Skill XP; social XP is shared, so it is the sum over every co-op member. */
    static double skillXp(String key, JsonObject me, JsonObject profile) {
        if (key.equals("SOCIAL") && obj(profile, "members") != null) {
            double sum = 0;
            for (Map.Entry<String, JsonElement> e : obj(profile, "members").entrySet())
                if (e.getValue().isJsonObject()) sum += num(obj(e.getValue().getAsJsonObject(), "player_data", "experience"), "SKILL_SOCIAL");
            return sum;
        }
        return num(obj(me, "player_data", "experience"), "SKILL_" + key);
    }

    /**
     * Uncapped (overflow) skill level like the in-game Skills menu: the normal table up to 60, after that every
     * level costs 600k more than the one before (starting at 7.6M), and that step doubles every 10 levels.
     * Returns {level with fraction, xp into the next level, xp the next level needs}.
     */
    static double[] overflowLevel(double xp) {
        return overflowLevel(xp, SKILL_XP);
    }

    /** Runecrafting and Social: past the end of their table every level costs as much as the last one. */
    static double[] overflowLevel(double xp, long[] table) {
        double rest = Math.max(0, xp);
        int lvl = 0;
        while (lvl < table.length && rest >= table[lvl]) {
            rest -= table[lvl];
            lvl++;
        }
        if (lvl < table.length) return new double[]{lvl + rest / table[lvl], rest, table[lvl]};
        if (table != SKILL_XP) {
            double step = table[table.length - 1];
            int extra = (int) Math.min(10000, Math.floor(rest / step));
            rest -= extra * step;
            return new double[]{lvl + extra + rest / step, rest, step};
        }
        long slope = 600_000L;
        double need = 7_000_000L + slope;
        while (rest >= need && lvl < 1000) {
            rest -= need;
            lvl++;
            need += slope;
            if (lvl % 10 == 0) slope *= 2;
        }
        return new double[]{lvl + rest / need, rest, need};
    }

    /** HOTM XP: the new API keeps it in skill_tree.experience.mining, older profiles in mining_core.experience. */
    static double hotmXp(JsonObject me) {
        JsonObject tree = obj(me, "skill_tree", "experience");
        if (tree != null && tree.has("mining")) return num(tree, "mining");
        return num(obj(me, "mining_core"), "experience");
    }
    static final String[][] SLAYERS = {{"zombie", "Revenant Horror"}, {"spider", "Tarantula Broodfather"}, {"wolf", "Sven Packmaster"},
            {"enderman", "Voidgloom Seraph"}, {"blaze", "Inferno Demonlord"}, {"vampire", "Riftstalker Bloodfiend"}};
    static final long[] SLAYER_ZOMBIE = {5, 15, 200, 1000, 5000, 20000, 100000, 400000, 1000000};
    static final long[] SLAYER_SPIDER = {5, 25, 200, 1000, 5000, 20000, 100000, 400000, 1000000};
    static final long[] SLAYER_OTHER = {10, 30, 250, 1500, 5000, 20000, 100000, 400000, 1000000};
    static final long[] SLAYER_VAMPIRE = {20, 75, 240, 840, 2400};
    static final long[] PET_XP = {100, 110, 120, 130, 145, 160, 175, 190, 210, 230, 250, 275, 300, 330, 360, 400, 440, 490, 540, 600, 660, 730, 800,
            880, 960, 1050, 1150, 1260, 1380, 1510, 1650, 1800, 1960, 2130, 2310, 2500, 2700, 2920, 3160, 3420, 3700, 4000, 4350, 4750, 5200, 5700,
            6300, 7000, 7800, 8700, 9700, 10800, 12000, 13300, 14700, 16200, 17800, 19500, 21300, 23200, 25200, 27400, 29800, 32400, 35200, 38200,
            41400, 44800, 48400, 52200, 56200, 60400, 64800, 69400, 74200, 79200, 84700, 90700, 97200, 104200, 111700, 119700, 128200, 137200,
            146700, 156700, 167700, 179700, 192700, 206700, 221700, 237700, 254700, 272700, 291700, 311700, 333700, 357700, 383700, 411700, 441700,
            476700, 516700, 561700, 611700, 666700, 726700, 791700, 861700, 936700, 1016700, 1101700, 1191700, 1286700, 1386700, 1496700, 1616700,
            1746700, 1886700};
    static final long[] HOTM_XP = {0, 3000, 12000, 37000, 97000, 197000, 347000, 557000, 847000, 1247000};
    static final long[] GARDEN_XP = {0, 70, 140, 280, 520, 1120, 2620, 4620, 7120, 10120, 20120, 30120, 40120, 50120, 60120};
    static final int[] MINION_SLOTS = {0, 5, 15, 30, 50, 75, 100, 125, 150, 175, 200, 225, 250, 275, 300, 350, 400, 450, 500, 550, 600, 650};

    public ProfileViewerScreen(Screen parent, String name) {
        this(parent, name, 0);
    }

    public ProfileViewerScreen(Screen parent, String name, int tab) {
        super(Component.literal("Profile"));
        this.parent = parent;
        this.name = name;
        this.tab = Math.max(0, Math.min(TABS.length - 1, tab));
        remember(name);
        load();
    }

    static int tabIndex(String page) {
        if (page == null) return 0;
        String p = page.toLowerCase(Locale.ROOT).replace(" ", "");
        for (int i = 0; i < TABS.length; i++) if (TABS[i].toLowerCase(Locale.ROOT).replace(" ", "").startsWith(p)) return i;
        return switch (p) {
            case "inv", "items" -> 1;
            case "talis", "acc", "mp" -> 2;
            case "cata", "dung" -> 6;
            case "hotm" -> 10;
            case "trophy" -> 11;
            case "kuudra", "nether" -> 12;
            case "cf", "rabbits", "easter" -> 16;
            case "ah" -> 18;
            case "elite", "lb", "weight" -> 19;
            default -> 0;
        };
    }

    private static void remember(String n) {
        List<String> h = FunConfig.c.pvHistory;
        h.removeIf(x -> x.equalsIgnoreCase(n));
        h.add(0, n);
        while (h.size() > 10) h.remove(h.size() - 1);
        FunConfig.save();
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
                if (root.has("profiles") && root.get("profiles").isJsonArray())
                    for (JsonElement e : root.getAsJsonArray("profiles")) list.add(e.getAsJsonObject());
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

    /** Loads something once in the background; null while loading, a String on error. */
    private Object fetch(String key, Callable<Object> job) {
        Object v = extra.get(key);
        if (v != null) return v == LOADING ? null : v;
        extra.put(key, LOADING);
        Thread t = new Thread(() -> {
            try {
                Object r = job.call();
                extra.put(key, r == null ? "Nothing found." : r);
            } catch (Exception e) {
                extra.put(key, "Could not load: " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
            }
        }, "MelonClient pv " + key);
        t.setDaemon(true);
        t.start();
        return null;
    }

    private static final Object LOADING = new Object();
    private String preloadedFor = null;

    /** Starts every background load of every tab at once (like BetterPV), so tabs are ready when opened. */
    private void preload() {
        String pid = pid();
        JsonObject me = me(), profile = profile();
        if (me == null || pid.isEmpty()) return;
        startNetworth(me, profile, Math.min(selected, profiles.size() - 1));
        head();
        fetch("accessories", PvApi::accessories);
        fetch("collections", () -> Stalker.get("https://api.hypixel.net/v2/resources/skyblock/collections", false));
        fetch("garden:" + pid, () -> Stalker.get("https://api.hypixel.net/v2/skyblock/garden?profile=" + pid, true));
        fetch("museum:" + pid, () -> Stalker.get("https://api.hypixel.net/v2/skyblock/museum?profile=" + pid, true));
        fetch("bingo:" + uuid, () -> Stalker.get("https://api.hypixel.net/v2/skyblock/bingo?uuid=" + uuid, true));
        fetch("auctions:" + uuid, () -> Stalker.get("https://api.hypixel.net/v2/skyblock/auction?player=" + uuid, true));
        fetch("eliteweight:" + uuid, () -> PvApi.eliteWeight(uuid));
        fetch("eliteranks:" + uuid + ":" + pid, () -> PvApi.eliteProfileRanks(uuid, pid));
        JsonObject members = obj(profile, "members");
        if (members != null) for (String m : members.keySet()) if (!m.equals(uuid)) nameOf(m);
    }

    @Override
    protected void init() {
        int[] f = frame();
        int x1 = f[0] + f[2], y1 = f[1] + f[3] - 18;
        search = new EditBox(this.font, x1 - 120, y1 + 3, 120, 14, Component.literal("Search player"));
        search.setHint(Component.literal("Search player..."));
        search.setMaxLength(16);
        addRenderableWidget(search);
        filter = new EditBox(this.font, x1 - 246, y1 + 3, 120, 14, Component.literal("Filter items"));
        filter.setHint(Component.literal("Filter items..."));
        filter.setVisible(false);
        addRenderableWidget(filter);
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if ((event.key() == 257 || event.key() == 335) && search != null && search.isFocused() && !search.getValue().isBlank()) {
            this.minecraft.gui.setScreen(new ProfileViewerScreen(parent, search.getValue().trim(), tab));
            return true;
        }
        return super.keyPressed(event);
    }

    // ------------------------------------------------------------------ json helpers

    static JsonObject obj(JsonObject o, String... path) {
        JsonObject cur = o;
        for (String p : path) {
            if (cur == null || !cur.has(p) || !cur.get(p).isJsonObject()) return null;
            cur = cur.getAsJsonObject(p);
        }
        return cur;
    }

    static double num(JsonObject o, String key) {
        return o != null && o.has(key) && o.get(key).isJsonPrimitive() && o.get(key).getAsJsonPrimitive().isNumber() ? o.get(key).getAsDouble() : 0;
    }

    static String str(JsonObject o, String key) {
        return o != null && o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsString() : "";
    }

    static JsonArray arr(JsonObject o, String key) {
        return o != null && o.has(key) && o.get(key).isJsonArray() ? o.getAsJsonArray(key) : new JsonArray();
    }

    static double level(double xp, long[] table, int cap) {
        int lvl = 0;
        double rest = xp;
        while (lvl < Math.min(cap, table.length) && rest >= table[lvl]) {
            rest -= table[lvl];
            lvl++;
        }
        if (lvl >= Math.min(cap, table.length)) return lvl;
        return lvl + rest / table[lvl];
    }

    static double xpFor(int lvl, long[] table) {
        double s = 0;
        for (int i = 0; i < Math.min(lvl, table.length); i++) s += table[i];
        return s;
    }

    static int slayerLevel(double xp, long[] cumulative) {
        int l = 0;
        while (l < cumulative.length && xp >= cumulative[l]) l++;
        return l;
    }

    static long[] slayerTable(String boss) {
        return switch (boss) {
            case "zombie" -> SLAYER_ZOMBIE;
            case "spider" -> SLAYER_SPIDER;
            case "vampire" -> SLAYER_VAMPIRE;
            default -> SLAYER_OTHER;
        };
    }

    static String title(String s) {
        String[] w = s.toLowerCase(Locale.ROOT).replace('_', ' ').split(" ");
        StringBuilder sb = new StringBuilder();
        for (String x : w) if (!x.isEmpty()) sb.append(sb.length() > 0 ? " " : "").append(Character.toUpperCase(x.charAt(0))).append(x.substring(1));
        return sb.toString();
    }

    static String time(double ms) {
        long s = Math.round(ms / 1000);
        return s <= 0 ? "-" : String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
    }

    static String big(double v) {
        return v >= 1e9 ? String.format(Locale.ROOT, "%.2fB", v / 1e9) : v >= 1e6 ? String.format(Locale.ROOT, "%.1fM", v / 1e6)
                : v >= 1e4 ? String.format(Locale.ROOT, "%.1fk", v / 1e3) : TrackerHud.fmt(Math.round(v));
    }

    private JsonObject profile() {
        List<JsonObject> ps = profiles;
        return ps.isEmpty() ? null : ps.get(Math.min(selected, ps.size() - 1));
    }

    private JsonObject me() {
        return obj(profile(), "members", uuid);
    }

    private String pid() {
        return str(profile(), "profile_id");
    }

    // ------------------------------------------------------------------ layout

    private boolean resizing = false;

    private int[] frame() {
        int pw = FunConfig.c.pvW > 0 ? FunConfig.c.pvW : 620, ph = FunConfig.c.pvH > 0 ? FunConfig.c.pvH : 400;
        pw = Math.max(Math.min(420, this.width - 8), Math.min(this.width - 8, pw));
        ph = Math.max(Math.min(260, this.height - 8), Math.min(this.height - 8, ph));
        return new int[]{(this.width - pw) / 2, (this.height - ph) / 2, pw, ph};
    }

    /** {x0, y0, x1, y1} of the main panel. */
    private int[] panel() {
        int[] f = frame();
        return new int[]{f[0] + 24, f[1] + 22, f[0] + f[2], f[1] + f[3] - 18};
    }

    private static ItemStack stack(net.minecraft.world.item.Item item) {
        return STACKS.computeIfAbsent(item, ItemStack::new);
    }

    private void tip(String... lines) {
        List<Component> l = new ArrayList<>();
        for (String x : lines) l.add(Component.literal(x));
        tooltip = l;
    }

    private void click(int x, int y, int w, int h, Runnable r) {
        clickAreas.add(new int[]{x, y, w, h});
        clicks.add(r);
    }

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** A dark rounded inner panel like the boxes on the overview page. */
    static void box(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1) {
        ClientSettingsScreen.fillRound(g, x0, y0, x1, y1, 4, 0x70000000);
        ClientSettingsScreen.outlineRound(g, x0, y0, x1, y1, 4, 0x28FFFFFF);
    }

    private com.mojang.authlib.GameProfile gameProfile(String[] tex) {
        java.util.UUID id = java.util.UUID.fromString(uuid.replaceFirst("(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5"));
        com.mojang.authlib.properties.Property prop = tex.length > 1 && !tex[1].isEmpty()
                ? new com.mojang.authlib.properties.Property("textures", tex[0], tex[1]) : new com.mojang.authlib.properties.Property("textures", tex[0]);
        return new com.mojang.authlib.GameProfile(id, name, new com.mojang.authlib.properties.PropertyMap(
                com.google.common.collect.ImmutableMultimap.of("textures", prop)));
    }

    private net.minecraft.client.entity.ClientMannequin model;
    private String modelKey = "", modelError = null;

    /** A mannequin with the player's skin, wearing the armour from the API (null while loading). */
    private net.minecraft.client.entity.ClientMannequin model(List<PvItems.Item> armorBootsFirst) {
        if (uuid == null || this.minecraft.level == null) return null;
        Object v = extra.get("skin:" + uuid);
        if (!(v instanceof String[] tex)) {
            head(); // starts the skin lookup
            return null;
        }
        if (model == null) {
            if (modelError != null) return null; // failed before, show the head instead of retrying every frame
            try {
                com.mojang.authlib.GameProfile gp = gameProfile(tex);
                net.minecraft.world.item.component.ResolvableProfile rp = net.minecraft.world.item.component.ResolvableProfile.createResolved(gp);
                java.util.function.Supplier<net.minecraft.client.renderer.PlayerSkinRenderCache.RenderInfo> look =
                        this.minecraft.playerSkinRenderCache().createLookup(rp);
                model = new net.minecraft.client.entity.ClientMannequin(this.minecraft.level, this.minecraft.playerSkinRenderCache()) {
                    {
                        setId(-4242);
                        try {
                            setComponent(net.minecraft.core.component.DataComponents.PROFILE, rp);
                        } catch (Throwable ignored) {
                        }
                    }

                    @Override
                    public net.minecraft.world.entity.player.PlayerSkin getSkin() {
                        try {
                            net.minecraft.client.renderer.PlayerSkinRenderCache.RenderInfo info = look.get();
                            if (info != null) return info.playerSkin();
                        } catch (Throwable ignored) {
                        }
                        return net.minecraft.client.resources.DefaultPlayerSkin.get(getUUID());
                    }

                    @Override
                    public boolean isSpectator() {
                        return false;
                    }

                    @Override
                    public boolean shouldShowName() {
                        return false;
                    }
                };
            } catch (Throwable e) {
                modelError = e.getClass().getSimpleName() + ": " + e.getMessage();
                org.slf4j.LoggerFactory.getLogger("MelonClient").warn("[MelonClient] profile viewer model failed", e);
                return null;
            }
        }
        String key = pid() + armorBootsFirst.size();
        if (!key.equals(modelKey)) {
            modelKey = key;
            net.minecraft.world.entity.EquipmentSlot[] slots = {net.minecraft.world.entity.EquipmentSlot.FEET, net.minecraft.world.entity.EquipmentSlot.LEGS,
                    net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.HEAD};
            for (int i = 0; i < slots.length; i++) {
                PvItems.Item it = i < armorBootsFirst.size() ? armorBootsFirst.get(i) : null;
                model.setItemSlot(slots[i], it == null ? ItemStack.EMPTY : it.stack().copy());
            }
        }
        return model;
    }

    /** name -> ItemStack (done), String[] texture (loaded), Boolean (loading or failed). Kept between screens. */
    private static final Map<String, Object> HEADS = new ConcurrentHashMap<>();

    /** Head with the real skin of any player name, loaded once in the background. */
    static ItemStack headOf(String player) {
        String k = player.toLowerCase(Locale.ROOT);
        Object v = HEADS.get(k);
        if (v instanceof ItemStack st) return st;
        if (v instanceof String[] tex) {
            ItemStack st = new ItemStack(Items.PLAYER_HEAD);
            try {
                java.util.UUID id = java.util.UUID.fromString(tex[0].replaceFirst("(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5"));
                com.mojang.authlib.properties.Property prop = tex[2].isEmpty() ? new com.mojang.authlib.properties.Property("textures", tex[1])
                        : new com.mojang.authlib.properties.Property("textures", tex[1], tex[2]);
                st.set(net.minecraft.core.component.DataComponents.PROFILE, net.minecraft.world.item.component.ResolvableProfile.createResolved(
                        new com.mojang.authlib.GameProfile(id, player, new com.mojang.authlib.properties.PropertyMap(
                                com.google.common.collect.ImmutableMultimap.of("textures", prop)))));
            } catch (RuntimeException ignored) {
            }
            HEADS.put(k, st);
            return st;
        }
        if (v == null) {
            HEADS.put(k, Boolean.TRUE);
            Thread t = new Thread(() -> {
                try {
                    String id = Stalker.uuidOf(player);
                    JsonObject o = Stalker.get("https://sessionserver.mojang.com/session/minecraft/profile/" + id + "?unsigned=false", false);
                    for (JsonElement e : arr(o, "properties")) {
                        JsonObject p = e.getAsJsonObject();
                        if (str(p, "name").equals("textures")) HEADS.put(k, new String[]{id, str(p, "value"), str(p, "signature")});
                    }
                } catch (Exception ignored) {
                }
            }, "MelonClient head " + player);
            t.setDaemon(true);
            t.start();
        }
        return stack(Items.PLAYER_HEAD);
    }

    /** The player's own head with their skin (loaded once from Mojang). */
    private ItemStack head() {
        if (headStack != null) return headStack;
        if (uuid == null) return stack(Items.PLAYER_HEAD);
        Object v = fetch("skin:" + uuid, () -> {
            JsonObject o = Stalker.get("https://sessionserver.mojang.com/session/minecraft/profile/" + uuid + "?unsigned=false", false);
            for (JsonElement e : arr(o, "properties")) {
                JsonObject p = e.getAsJsonObject();
                if (str(p, "name").equals("textures")) return new String[]{str(p, "value"), str(p, "signature")};
            }
            return null;
        });
        if (v instanceof String[] tex) {
            try {
                ItemStack st = new ItemStack(Items.PLAYER_HEAD);
                st.set(net.minecraft.core.component.DataComponents.PROFILE, net.minecraft.world.item.component.ResolvableProfile.createResolved(gameProfile(tex)));
                headStack = st;
            } catch (RuntimeException e) {
                headStack = stack(Items.PLAYER_HEAD);
            }
            return headStack;
        }
        return stack(Items.PLAYER_HEAD);
    }

    /** Running layout inside the content area. */
    private final class Ctx {
        final GuiGraphicsExtractor g;
        int x;
        final int w, mx, my, top, bottom;
        int y;

        Ctx(GuiGraphicsExtractor g, int x, int y, int w, int mx, int my, int top, int bottom) {
            this.g = g;
            this.x = x;
            this.y = y;
            this.w = w;
            this.mx = mx;
            this.my = my;
            this.top = top;
            this.bottom = bottom;
        }

        boolean visible(int h) {
            return y + h >= top && y <= bottom;
        }

        void head(String t) {
            y += 4;
            t = Theme.label(t);
            if (visible(12)) {
                g.text(font, t, x, y, Theme.rind() ? Theme.TEXT2 : Theme.accent(), false);
                g.fill(x + font.width(t) + 5, y + 4, x + w, y + 5, 0x30FFFFFF);
            }
            y += 14;
        }

        void row(String label, String value, int color) {
            if (visible(10)) {
                g.text(font, label, x + 4, y, TrackerHud.LIGHT, false);
                TrackerHud.right(g, font, font.plainSubstrByWidth(value, w - 16 - font.width(label)), x + w - 2, y, color);
            }
            y += 11;
        }

        void row(String label, String value) {
            row(label, value, 0xFFFFFFFF);
        }

        void text(String s, int color) {
            if (visible(10)) g.text(font, font.plainSubstrByWidth(s, w - 4), x + 4, y, color, false);
            y += 11;
        }

        void bar(String label, double lv, int cap, String right) {
            if (visible(14)) {
                g.text(font, label, x + 4, y, TrackerHud.LIGHT, false);
                String l = (lv >= cap ? String.valueOf(cap) : String.format(Locale.ROOT, "%.2f", lv)) + (right.isEmpty() ? "" : "  " + right);
                TrackerHud.right(g, font, l, x + w - 2, y, lv >= cap ? TrackerHud.GOLD : 0xFFFFFFFF);
                int bx = x + 4, bw = w - 6;
                g.fill(bx, y + 9, bx + bw, y + 11, 0x30FFFFFF);
                g.fill(bx, y + 9, bx + (int) Math.round(bw * Math.min(1, lv / cap)), y + 11, lv >= cap ? TrackerHud.GOLD : Theme.accent());
            }
            y += 15;
        }

        /** Label, right text and a thin bar filled by frac (0..1). */
        void progress(String label, double frac, String right, boolean done) {
            if (visible(14)) {
                g.text(font, label, x + 4, y, TrackerHud.LIGHT, false);
                TrackerHud.right(g, font, right, x + w - 2, y, done ? TrackerHud.GOLD : 0xFFFFFFFF);
                int bx = x + 4, bw = w - 6;
                g.fill(bx, y + 9, bx + bw, y + 11, 0x30FFFFFF);
                g.fill(bx, y + 9, bx + (int) Math.round(bw * Math.max(0, Math.min(1, frac))), y + 11, done ? TrackerHud.GOLD : Theme.accent());
            }
            y += 15;
        }

        /** A grid of item slots with tooltips (null = empty slot). Returns nothing, moves y. */
        void grid(List<PvItems.Item> items, int cols, String filterText) {
            int s = 18;
            for (int i = 0; i < items.size(); i++) {
                int cx = x + (i % cols) * s, cy = y + (i / cols) * s;
                if (cy + s < top || cy > bottom) continue;
                g.fill(cx, cy, cx + s - 1, cy + s - 1, 0x30000000);
                g.fill(cx, cy, cx + s - 1, cy + 1, 0x18FFFFFF);
                PvItems.Item it = items.get(i);
                if (it == null) continue;
                boolean match = filterText.isEmpty() || it.plainName().toLowerCase(Locale.ROOT).contains(filterText);
                g.item(it.stack(), cx + 1, cy + 1);
                if (it.count() > 1) {
                    String c = String.valueOf(it.count());
                    g.text(font, c, cx + 17 - font.width(c), cy + 9, 0xFFFFFFFF, true);
                }
                if (!match) g.fill(cx, cy, cx + s - 1, cy + s - 1, 0xC0101010);
                else if (!filterText.isEmpty()) TrackerHud.border(g, cx, cy, cx + s - 1, cy + s - 1, Theme.accent());
                if (mx >= cx && mx < cx + s && my >= cy && my < cy + s && my >= top && my <= bottom) {
                    g.fill(cx, cy, cx + s - 1, cy + s - 1, 0x40FFFFFF);
                    tooltip = it.tooltip();
                    tipX = mx;
                    tipY = my;
                }
            }
            y += ((items.size() + cols - 1) / cols) * s + 4;
        }

        void icon(ItemStack st) {
            if (visible(16)) g.item(st, x + 4, y - 4);
        }

        void link(String label, Runnable action) {
            if (visible(10)) {
                int w2 = font.width(label);
                boolean hv = mx >= x + 4 && mx < x + 4 + w2 && my >= y - 1 && my < y + 9;
                g.text(font, label, x + 4, y, hv ? 0xFFFFFFFF : Theme.accent(), false);
                g.fill(x + 4, y + 9, x + 4 + w2, y + 10, hv ? 0xFFFFFFFF : RkeColors.withAlpha(Theme.accent(), 0x80));
                clickAreas.add(new int[]{x + 4, y - 1, w2, 10});
                clicks.add(action);
            }
            y += 11;
        }
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float delta = g.partialTicks();
        super.extractBackground(g);
        tooltip = null;
        clicks.clear();
        clickAreas.clear();
        if (resizing) {
            FunConfig.c.pvW = Math.max(420, 2 * mx - this.width);
            FunConfig.c.pvH = Math.max(260, 2 * (my + 18) - this.height);
        }
        int[] f = frame(), pn = panel();
        int px = f[0], py = f[1], pw = f[2];
        if (search != null) {
            search.setX(pn[2] - 120);
            search.setY(pn[3] + 3);
        }
        if (filter != null) {
            filter.setX(pn[2] - 246);
            filter.setY(pn[3] + 3);
        }
        int x0 = pn[0], y0 = pn[1], x1 = pn[2], y1 = pn[3];
        int accent = Theme.accent();
        Font font = this.font;
        final int bg = 0xE80A0F12;
        // ---- top tab strip (icons)
        int step = Math.min(22, (x1 - x0) / (TABS.length - 1));
        int shownTab = tab == 8 ? 7 : tab; // minions live under collections
        for (int i = 0, pos = 0; i < TABS.length; i++) {
            if (i == 8) continue;
            int tx = x0 + pos * step, sz = step - 2;
            pos++;
            boolean sel = i == shownTab, hv = in(mx, my, tx, py, sz, 22);
            if (sel) {
                ClientSettingsScreen.fillRound(g, tx, py, tx + sz, y0 + 4, 3, bg);
                ClientSettingsScreen.outlineRound(g, tx, py, tx + sz, y0 + 4, 3, RkeColors.withAlpha(accent, 0xC0));
                if (Theme.rind()) Theme.markTop(g, tx, tx + sz, py);
            } else {
                ClientSettingsScreen.fillRound(g, tx, py + 2, tx + sz, y0 - 1, 3, hv ? 0xD0202A30 : 0xC0101519);
                ClientSettingsScreen.outlineRound(g, tx, py + 2, tx + sz, y0 - 1, 3, hv ? RkeColors.withAlpha(accent, 0x80) : 0x30FFFFFF);
            }
            g.item(stack(TAB_ICONS[i]), tx + sz / 2 - 8, py + (sel ? 3 : 4));
            if (hv) tip((sel ? "§a" : "§f") + TABS[i]);
            final int idx = i;
            click(tx, py, sz, 22, () -> {
                tab = idx;
                profilesOpen = linksOpen = false;
            });
        }
        // ---- main panel
        ClientSettingsScreen.fillRound(g, x0, y0, x1, y1, 6, bg);
        ClientSettingsScreen.outlineRound(g, x0, y0, x1, y1, 6, RkeColors.withAlpha(accent, 0xA0));
        // join the selected tab into the panel
        int stx = x0 + (shownTab > 8 ? shownTab - 1 : shownTab) * step;
        g.fill(stx + 1, y0 - 1, stx + step - 3, y0 + 2, bg);
        // ---- left column: inventory sub pages or recent players
        boolean inv = tab == 1;
        int ly = y0 + 4;
        if (tab == 7 || tab == 8) {
            String[] names = {"Collections", "Minions"};
            net.minecraft.world.item.Item[] icons = {Items.PAINTING, Items.HOPPER};
            for (int i = 0; i < 2; i++, ly += 22) {
                boolean sel = tab == 7 + i, hv = in(mx, my, px, ly, 21, 21);
                ClientSettingsScreen.fillRound(g, px, ly, sel ? x0 + 2 : px + 21, ly + 21, 3, sel ? bg : hv ? 0xD0202A30 : 0xC0101519);
                ClientSettingsScreen.outlineRound(g, px, ly, px + 21, ly + 21, 3, sel ? RkeColors.withAlpha(accent, 0xC0) : 0x30FFFFFF);
                g.item(stack(icons[i]), px + 3, ly + 3);
                if (sel && Theme.rind()) Theme.markLeft(g, px, ly, ly + 21);
                if (hv) tip(names[i]);
                final int idx = 7 + i;
                click(px, ly, 21, 21, () -> tab = idx);
            }
        } else if (inv) {
            for (int i = 0; i < INV.length && ly + 20 <= y1; i++, ly += 22) {
                boolean sel = i == invTab, hv = in(mx, my, px, ly, 21, 21);
                ClientSettingsScreen.fillRound(g, px, ly, sel ? x0 + 2 : px + 21, ly + 21, 3, sel ? bg : hv ? 0xD0202A30 : 0xC0101519);
                ClientSettingsScreen.outlineRound(g, px, ly, px + 21, ly + 21, 3, sel ? RkeColors.withAlpha(accent, 0xC0) : 0x30FFFFFF);
                g.item(stack(INV_ICONS[i]), px + 3, ly + 3);
                if (sel && Theme.rind()) Theme.markLeft(g, px, ly, ly + 21);
                if (hv) tip(INV[i]);
                final int idx = i;
                click(px, ly, 21, 21, () -> invTab = idx);
            }
        } else {
            for (String h : FunConfig.c.pvHistory) {
                if (ly + 20 > y1) break;
                if (h.equalsIgnoreCase(name)) continue;
                boolean hv = in(mx, my, px, ly, 21, 21);
                ClientSettingsScreen.fillRound(g, px, ly, px + 21, ly + 21, 3, hv ? 0xD0202A30 : 0xC0101519);
                ClientSettingsScreen.outlineRound(g, px, ly, px + 21, ly + 21, 3, hv ? RkeColors.withAlpha(accent, 0x80) : 0x30FFFFFF);
                g.item(headOf(h), px + 3, ly + 3);
                if (hv) tip("\u00a7f" + h, "\u00a77Recent search, click to open");
                final String target = h;
                click(px, ly, 21, 21, () -> this.minecraft.gui.setScreen(new ProfileViewerScreen(parent, target, tab)));
                ly += 22;
            }
        }
        if (search != null) search.setVisible(true);
        if (filter != null) filter.setVisible(inv);
        // ---- bottom bar
        int by = y1 + 6;
        List<JsonObject> ps = profiles;
        JsonObject prof = profile();
        String cute = prof == null ? "-" : prof.has("cute_name") ? prof.get("cute_name").getAsString() : "Profile";
        String pl = "Profile: " + cute + " \u25bc";
        boolean phv = in(mx, my, x0, by - 2, font.width(pl), 12);
        g.text(font, pl, x0 + 2, by, phv || profilesOpen ? 0xFFFFFFFF : 0xFFB8C0C6, false);
        click(x0, by - 2, font.width(pl) + 4, 12, () -> {
            profilesOpen = !profilesOpen;
            linksOpen = false;
        });
        int lx = x0 + font.width(pl) + 16;
        String ll = "Links \u25bc";
        boolean lhv = in(mx, my, lx, by - 2, font.width(ll), 12);
        g.text(font, ll, lx, by, lhv || linksOpen ? 0xFFFFFFFF : 0xFFB8C0C6, false);
        click(lx, by - 2, font.width(ll) + 4, 12, () -> {
            linksOpen = !linksOpen;
            profilesOpen = false;
        });
        String title = name + (prof == null ? "" : "  \u00b7  " + cute);
        int midL = lx + font.width(ll) + 10, midR = x1 - (inv ? 250 : 124);
        if (midR - midL > font.width(title)) g.text(font, title, (midL + midR) / 2 - font.width(title) / 2, by, Theme.rind() ? Theme.TEXT2 : accent, false);
        // ---- content
        int cx = x0 + 8, top = y0 + 8, bottom = y1 - 6, cw = x1 - x0 - 16;
        if (!status.isEmpty()) {
            g.text(font, status, cx + 4, top + 6, 0xFF8A949B, false);
        } else if (me() == null) {
            g.text(font, "No data for this profile.", cx + 4, top + 6, 0xFF8A949B, false);
        } else {
            if (!pid().equals(preloadedFor)) {
                preloadedFor = pid();
                try {
                    preload();
                } catch (RuntimeException ignored) {
                }
            }
            g.enableScissor(cx - 2, top, cx + cw + 2, bottom);
            Ctx c = new Ctx(g, cx, top - scroll[tab], cw, mx, my, top, bottom);
            try {
                switch (tab) {
                    case 0 -> overview(c);
                    case 1 -> inventory(c);
                    case 2 -> accessories(c);
                    case 3 -> pets(c);
                    case 4 -> skills(c);
                    case 5 -> slayers(c);
                    case 6 -> dungeons(c);
                    case 7 -> collections(c);
                    case 8 -> minions(c);
                    case 9 -> garden(c);
                    case 10 -> mining(c);
                    case 11 -> fishing(c);
                    case 12 -> crimson(c);
                    case 13 -> rift(c);
                    case 14 -> museum(c);
                    case 15 -> bestiary(c);
                    case 16 -> chocolate(c);
                    case 17 -> bingo(c);
                    case 18 -> auctions(c);
                    default -> rankings(c);
                }
            } catch (RuntimeException e) {
                c.text("Could not show this page: " + e.getMessage(), 0xFFFF5A6E);
            }
            g.disableScissor();
            contentH[tab] = c.y + scroll[tab] - top;
            int maxScroll = Math.max(0, contentH[tab] - (bottom - top));
            if (scroll[tab] > maxScroll) scroll[tab] = maxScroll;
            if (maxScroll > 0) {
                int bh = Math.max(20, (bottom - top) * (bottom - top) / Math.max(1, contentH[tab]));
                int sy = top + (int) ((bottom - top - bh) * (scroll[tab] / (double) maxScroll));
                ClientSettingsScreen.fillRound(g, x1 - 5, sy, x1 - 2, sy + bh, 1, RkeColors.withAlpha(accent, 0x90));
            }
        }
        // ---- resize handle (bottom right corner of the panel)
        boolean rh = resizing || in(mx, my, x1 - 10, y1 - 10, 10, 10);
        for (int k = 0; k < 3; k++) g.fill(x1 - 4 - k * 3, y1 - 3 - (2 - k) * 0, x1 - 2 - k * 3, y1 - 1, rh ? accent : 0x60FFFFFF);
        g.fill(x1 - 3, y1 - 10, x1 - 1, y1 - 2, rh ? accent : 0x60FFFFFF);
        g.fill(x1 - 10, y1 - 3, x1 - 2, y1 - 1, rh ? accent : 0x60FFFFFF);
        if (rh && !resizing) tip("\u00a7fDrag to resize", "\u00a77Right click: default size");
        // ---- dropdowns (opening upwards, drawn last so they sit on top)
        if (profilesOpen && !ps.isEmpty()) {
            int w = 0;
            String[] labels = new String[ps.size()];
            for (int i = 0; i < ps.size(); i++) {
                JsonObject p = ps.get(i);
                String n = p.has("cute_name") ? p.get("cute_name").getAsString() : "Profile " + (i + 1);
                String mode = str(p, "game_mode");
                if (!mode.isEmpty()) n += mode.equals("ironman") ? " \u2672" : mode.equals("bingo") ? " \u24b7" : mode.equals("island") ? " \u2600" : "";
                if (p.has("selected") && p.get("selected").getAsBoolean()) n += "  \u00a78(active)";
                labels[i] = n;
                w = Math.max(w, font.width(n) + 14);
            }
            int dh = ps.size() * 13 + 4, dy = by - 6 - dh;
            ClientSettingsScreen.fillRound(g, x0, dy, x0 + w, by - 4, 4, 0xF0101519);
            ClientSettingsScreen.outlineRound(g, x0, dy, x0 + w, by - 4, 4, RkeColors.withAlpha(accent, 0xB0));
            for (int i = 0; i < labels.length; i++) {
                int ry = dy + 2 + i * 13;
                boolean hv = in(mx, my, x0, ry, w, 13);
                if (hv || i == selected) g.fill(x0 + 2, ry, x0 + w - 2, ry + 13, i == selected ? RkeColors.withAlpha(accent, 0x50) : 0x20FFFFFF);
                g.text(font, labels[i], x0 + 7, ry + 3, 0xFFFFFFFF, false);
                final int idx = i;
                click(x0, ry, w, 13, () -> {
                    selected = idx;
                    profilesOpen = false;
                });
            }
        }
        if (linksOpen) {
            String[][] links = {{"SkyCrypt", "https://sky.shiiyu.moe/stats/" + name + (prof == null ? "" : "/" + cute)},
                    {"Plancke", "https://plancke.io/hypixel/player/stats/" + name},
                    {"Elite Bot", "https://elitebot.dev/@" + name},
                    {"NameMC", "https://namemc.com/profile/" + name}};
            int w = 90, dh = links.length * 13 + 4, dy = by - 6 - dh;
            ClientSettingsScreen.fillRound(g, lx - 4, dy, lx - 4 + w, by - 4, 4, 0xF0101519);
            ClientSettingsScreen.outlineRound(g, lx - 4, dy, lx - 4 + w, by - 4, 4, RkeColors.withAlpha(accent, 0xB0));
            for (int i = 0; i < links.length; i++) {
                int ry = dy + 2 + i * 13;
                boolean hv = in(mx, my, lx - 4, ry, w, 13);
                if (hv) g.fill(lx - 2, ry, lx - 6 + w, ry + 13, 0x20FFFFFF);
                g.text(font, links[i][0], lx + 3, ry + 3, hv ? accent : 0xFFFFFFFF, false);
                final String url = links[i][1];
                click(lx - 4, ry, w, 13, () -> {
                    linksOpen = false;
                    try {
                        de.example.riftkingextras.compat.Input.openUri(url.replace(" ", "%20"));
                    } catch (RuntimeException ignored) {
                    }
                });
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
        super.extractRenderState(g);
        if (tooltip != null) g.setComponentTooltipForNextFrame(this.font, tooltip, tipX == 0 && tipY == 0 ? mx : tipX, tipX == 0 && tipY == 0 ? my : tipY);
        tipX = tipY = 0;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        if (tab == 0) return true;
        scroll[tab] = Math.max(0, scroll[tab] - (int) Math.round(dy * 24));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (resizing) {
            resizing = false;
            FunConfig.save();
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int[] pn0 = panel();
        if (event.x() >= pn0[2] - 10 && event.x() < pn0[2] && event.y() >= pn0[3] - 10 && event.y() < pn0[3]) {
            if (event.button() == 1) {
                FunConfig.c.pvW = FunConfig.c.pvH = 0;
                FunConfig.save();
            } else resizing = true;
            return true;
        }
        if (super.mouseClicked(event, doubleClick)) return true;
        boolean wasOpen = profilesOpen || linksOpen;
        for (int i = clickAreas.size() - 1; i >= 0; i--) { // last drawn (dropdowns) first
            int[] a = clickAreas.get(i);
            if (event.x() >= a[0] && event.x() < a[0] + a[2] && event.y() >= a[1] && event.y() < a[1] + a[3]) {
                clicks.get(i).run();
                return true;
            }
        }
        if (wasOpen) {
            profilesOpen = linksOpen = false;
            return true;
        }
        return false;
    }

    // ================================================================== pages

    /** Like skillAverage, but maxed skills count with their overflow level. */
    private double overflowAverage(JsonObject me) {
        double avg = 0;
        int n = 0;
        for (String[] s : SKILLS) {
            if (s[0].equals("RUNECRAFTING") || s[0].equals("SOCIAL")) continue;
            double xp = skillXp(s[0], me, profile());
            int cap = skillCap(s[0], Integer.parseInt(s[2]), me);
            double lv = level(xp, SKILL_XP, cap);
            avg += lv >= cap ? Math.max(cap, overflowLevel(xp)[0]) : lv;
            n++;
        }
        return avg / Math.max(1, n);
    }

    private double skillAverage(JsonObject me) {
        JsonObject xp = obj(me, "player_data", "experience");
        double avg = 0;
        int n = 0;
        for (String[] s : SKILLS) {
            if (s[0].equals("RUNECRAFTING") || s[0].equals("SOCIAL")) continue;
            avg += level(skillXp(s[0], me, profile()), SKILL_XP, skillCap(s[0], Integer.parseInt(s[2]), me));
            n++;
        }
        return avg / Math.max(1, n);
    }

    private String nameOf(String memberUuid) {
        Object v = fetch("name:" + memberUuid, () -> {
            JsonObject o = Stalker.get("https://sessionserver.mojang.com/session/minecraft/profile/" + memberUuid, false);
            return str(o, "name");
        });
        return v instanceof String s && !s.startsWith("Could not") ? s : memberUuid.substring(0, 8);
    }

    static final String[][] SLAYER_SHORT = {{"zombie", "Revenant", "FF55FF55"}, {"spider", "Tarantula", "FFFF5555"}, {"wolf", "Sven", "FF55FFFF"},
            {"enderman", "Enderman", "FFC77DFF"}, {"blaze", "Blaze", "FFFFAA00"}, {"vampire", "Vampire", "FFFF55FF"}};

    private void startNetworth(JsonObject me, JsonObject p, int idx) {
        if (!worthAsked.add(idx)) return;
        Thread t = new Thread(() -> {
            try {
                worth.put(idx, Networth.compute(me, p, null));
                JsonObject museum = null;
                try {
                    JsonObject m = Stalker.get("https://api.hypixel.net/v2/skyblock/museum?profile=" + str(p, "profile_id"), true);
                    museum = obj(m, "members", uuid);
                } catch (Exception ignored) {
                }
                worth.put(idx, Networth.compute(me, p, museum));
            } catch (Exception ignored) {
            }
        }, "MelonClient networth");
        t.setDaemon(true);
        t.start();
    }

    /** "Label: value" centred, label in green like the classic profile viewers, value in gold. */
    /** Left and right edge for the stat rows of the Rind look (set by the overview). */
    private int statL, statR;

    private int stat(GuiGraphicsExtractor g, int cx, int y, String label, String value, int mx, int my, String... tipLines) {
        if (Theme.rind()) { // label left, value right; the networth is the big figure of the page
            if (label.equals("Networth")) {
                g.text(font, label, statL, y, Theme.TEXT2, false);
                g.pose().pushMatrix();
                g.pose().translate(statL, y + 11);
                g.pose().scale(2f, 2f);
                g.text(font, value, 0, 0, Theme.TEXT, false);
                g.pose().popMatrix();
                if (tipLines.length > 0 && in(mx, my, statL, y - 1, statR - statL, 28)) tip(tipLines);
                return y + 32;
            }
            g.text(font, label, statL, y, Theme.TEXT2, false);
            TrackerHud.right(g, font, font.plainSubstrByWidth(value, Math.max(10, statR - statL - font.width(label) - 6)), statR, y, Theme.TEXT);
            if (tipLines.length > 0 && in(mx, my, statL, y - 1, statR - statL, 10)) tip(tipLines);
            return y + 12;
        }
        String l = label + ": ";
        int w = font.width(l) + font.width(value);
        int x = cx - w / 2;
        g.text(font, l, x, y, 0xFF7CE38B, true);
        g.text(font, value, x + font.width(l), y, TrackerHud.GOLD, true);
        if (tipLines.length > 0 && in(mx, my, x, y - 1, w, 10)) tip(tipLines);
        return y + 12;
    }

    /** One skill or slayer cell: name left, level right, progress bar underneath. */
    private void barCell(GuiGraphicsExtractor g, int x, int y, int w, String label, int labelColor, String right, double frac, boolean maxed,
                         int mx, int my, String... tipLines) {
        boolean rind = Theme.rind();
        g.text(font, label, x, y, rind && labelColor == 0xFFFFFFFF ? Theme.TEXT : labelColor, !rind);
        TrackerHud.right(g, font, right, x + w, y, maxed ? TrackerHud.GOLD : rind ? Theme.TEXT2 : 0xFFE0E0E0);
        int by = y + 11;
        if (rind) { // a thin bar on a hairline track
            g.fill(x, by + 1, x + w, by + 3, Theme.HAIRLINE);
            int fw = (int) Math.round(w * Math.max(0, Math.min(1, frac)));
            if (fw > 0) g.fill(x, by + 1, x + fw, by + 3, maxed ? TrackerHud.GOLD : Theme.accent());
            if (tipLines.length > 0 && in(mx, my, x, y - 1, w, 18)) tip(tipLines);
            return;
        }
        ClientSettingsScreen.fillRound(g, x, by, x + w, by + 5, 2, 0x50FFFFFF);
        int fw = (int) Math.round(w * Math.max(0, Math.min(1, frac)));
        if (fw >= 3) ClientSettingsScreen.fillRound(g, x, by, x + fw, by + 5, 2, maxed ? TrackerHud.GOLD : Theme.accent());
        if (tipLines.length > 0 && in(mx, my, x, y - 1, w, 18)) tip(tipLines);
    }

    private void overview(Ctx c) {
        GuiGraphicsExtractor g = c.g;
        JsonObject profile = profile(), me = me();
        JsonObject cur = obj(me, "currencies");
        int mx = c.mx, my = c.my;
        int X = c.x, T = c.top, W = c.w, H = c.bottom - c.top;
        int gap = 6;
        int lw = Math.max(120, W * 27 / 100), mw = Math.max(110, W * 24 / 100), rw = W - lw - mw - gap * 2;
        int lx0 = X, mx0 = X + lw + gap, rx0 = mx0 + mw + gap;
        c.y = T + H; // this page never scrolls

        // ============ left: money, weight, player
        box(g, lx0, T, lx0 + lw, T + H);
        int lc = lx0 + lw / 2, y = T + (Theme.rind() ? 8 : 6);
        statL = lx0 + 8;
        statR = lx0 + lw - 8;
        int idx = Math.min(selected, profiles.size() - 1);
        startNetworth(me, profile, idx);
        Map<String, Double> nw = worth.get(idx);
        double purse = num(cur, "coin_purse"), bank = num(obj(profile, "banking"), "balance");
        if (nw == null) y = stat(g, lc, y, "Networth", "...", mx, my);
        else {
            double sum = 0;
            List<String> lines = new ArrayList<>();
            lines.add("§6Networth (approx.)");
            for (Map.Entry<String, Double> e : nw.entrySet()) {
                sum += e.getValue();
                if (e.getValue() > 0) lines.add("§7" + e.getKey() + ": §6" + big(e.getValue()));
            }
            lines.add("§8Without purse and bank: " + big(sum - purse - bank));
            y = stat(g, lc, y, "Networth", big(sum), mx, my, lines.toArray(new String[0]));
        }
        y = stat(g, lc, y, "Weight", String.format(Locale.ROOT, "%,.1f", Weight.senither(me)), mx, my,
                "§bSenither weight", "§8An approximation, the Rankings tab has Elite farming weight");
        double sa = skillAverage(me), oa = overflowAverage(me);
        y = stat(g, lc, y, Theme.rind() ? "Skill avg" : "Skill Avg", String.format(Locale.ROOT, oa > sa + 0.005 ? "%.2f (%.2f)" : "%.2f", sa, oa), mx, my,
                "\u00a7fSkill average: \u00a76" + String.format(Locale.ROOT, "%.2f", sa),
                "\u00a7fWith overflow levels: \u00a76" + String.format(Locale.ROOT, "%.2f", oa),
                "\u00a78All skills except Runecrafting and Social, with progress");
        y = stat(g, lc, y, "Coins", big(purse) + " / " + (bank > 0 ? big(bank) : "off"), mx, my,
                "§7Purse: §6" + TrackerHud.fmt(Math.round(purse)), "§7Bank: §6" + (bank > 0 ? TrackerHud.fmt(Math.round(bank)) : "API off"));
        y += 4;
        String mode = str(profile, "game_mode");
        String shown = name + (mode.equals("ironman") ? " ♲" : mode.equals("bingo") ? " Ⓑ" : mode.equals("island") ? " ☀" : "");
        if (Theme.rind()) g.text(font, shown, statL, y, Theme.TEXT, false);
        else g.text(font, shown, lc - font.width(shown) / 2, y, Theme.accent(), true);
        y += 13;
        // player box: head, armour, equipment
        int pbTop = y, pbBot = T + H - 22;
        box(g, lx0 + 8, pbTop, lx0 + lw - 8, pbBot);
        JsonObject inv = obj(me, "inventory");
        List<PvItems.Item> armorRaw = inv == null ? List.of() : items("armor", data(inv, "inv_armor"));
        List<PvItems.Item> armor = new ArrayList<>(armorRaw);
        java.util.Collections.reverse(armor); // helmet first
        List<PvItems.Item> equip = inv == null ? List.of() : items("equip", data(inv, "equipment_contents"));
        int bx0 = lx0 + 8, bx1 = lx0 + lw - 8;
        // armour slots down the left side, equipment down the right side
        for (int i = 0; i < 4; i++) {
            int sy = pbTop + 6 + i * 20;
            if (sy + 18 > pbBot) break;
            PvItems.Item a = i < armor.size() ? armor.get(i) : null;
            g.fill(bx0 + 4, sy, bx0 + 22, sy + 18, 0x40000000);
            if (a != null) {
                g.item(a.stack(), bx0 + 5, sy + 1);
                if (in(mx, my, bx0 + 4, sy, 18, 18)) tooltip = a.tooltip();
            }
            PvItems.Item e = i < equip.size() ? equip.get(i) : null;
            g.fill(bx1 - 22, sy, bx1 - 4, sy + 18, 0x40000000);
            if (e != null) {
                g.item(e.stack(), bx1 - 21, sy + 1);
                if (in(mx, my, bx1 - 22, sy, 18, 18)) tooltip = e.tooltip();
            }
        }
        net.minecraft.client.entity.ClientMannequin body = model(armorRaw);
        int ex0 = bx0 + 24, ex1 = bx1 - 24, ey0 = pbTop + 4, ey1 = pbBot - 4;
        if (body != null && ex1 - ex0 > 20 && ey1 - ey0 > 40) {
            int size = Math.max(20, Math.min((ey1 - ey0) * 30 / 75, (ex1 - ex0) * 30 / 34));
            g.pose().pushMatrix();
            g.pose().identity();
            g.enableScissor(ex0, ey0, ex1, ey1);
            try {
                //#if MC >= 26.4
                net.minecraft.client.gui.screens.social.EntityPortraitWidget.extractEntityInInventoryFollowsMouse(g, ex0, ey0, ex1, ey1, size, 0.0625f, body);
                //#else
                //$ net.minecraft.client.gui.screens.inventory.InventoryScreen.extractEntityInInventoryFollowsMouse(g, ex0, ey0, ex1, ey1, size, 0.0625f, mx, my, body);
                //#endif
            } catch (Throwable e) {
                modelError = e.getClass().getSimpleName() + ": " + e.getMessage();
                org.slf4j.LoggerFactory.getLogger("MelonClient").warn("[MelonClient] profile viewer model failed", e);
                model = null;
            } finally {
                g.disableScissor();
                g.pose().popMatrix();
            }
        } else {
            Matrix3x2fStack pose = g.pose();
            pose.pushMatrix();
            pose.translate((ex0 + ex1) / 2f - 24, (ey0 + ey1) / 2f - 24);
            pose.scale(3f, 3f);
            g.item(head(), 0, 0);
            pose.popMatrix();
            if (modelError != null) {
                String er = font.plainSubstrByWidth(modelError, ex1 - ex0);
                g.text(font, er, (ex0 + ex1) / 2 - font.width(er) / 2, ey1 - 12, 0xFFFF5A6E, false);
                if (in(mx, my, ex0, ey1 - 12, ex1 - ex0, 10)) tip("\u00a7cModel error", "\u00a77" + modelError);
            }
        }
        // bottom of the left box: game mode and first join
        double firstJoin = num(obj(me, "profile"), "first_join");
        String sub = (mode.isEmpty() ? "Classic" : title(mode)) + (firstJoin > 0 ? "  ·  since " + DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)
                .format(Instant.ofEpochMilli((long) firstJoin).atZone(ZoneId.systemDefault())) : "");
        sub = font.plainSubstrByWidth(sub, lw - 10);
        g.text(font, sub, lc - font.width(sub) / 2, T + H - 14, TrackerHud.MUTED, false);

        // ============ middle: SkyBlock level and quick facts
        box(g, mx0, T, mx0 + mw, T + H);
        int mc = mx0 + mw / 2;
        y = T + 8;
        double sbXp = num(obj(me, "leveling"), "experience");
        String lvl = "SB Level: " + (long) Math.floor(sbXp / 100);
        g.text(font, lvl, mc - font.width(lvl) / 2, y, Theme.accent(), true);
        y += 13;
        int bw = mw - 30;
        String prog = (long) (sbXp % 100) + "/100";
        g.text(font, prog, mc - font.width(prog) / 2, y, 0xFFE0E0E0, true);
        y += 11;
        ClientSettingsScreen.fillRound(g, mc - bw / 2, y, mc + bw / 2, y + 5, 2, 0x50FFFFFF);
        int fw = (int) Math.round(bw * (sbXp % 100) / 100.0);
        if (fw >= 3) ClientSettingsScreen.fillRound(g, mc - bw / 2, y, mc - bw / 2 + fw, y + 5, 2, Theme.accent());
        y += 14;
        g.fill(mx0 + 8, y, mx0 + mw - 8, y + 1, 0x25FFFFFF);
        y += 6;
        double cata = level(num(obj(me, "dungeons", "dungeon_types", "catacombs"), "experience"), CATA_XP, 50);
        int slayerTotal = 0;
        for (String[] s : SLAYERS) slayerTotal += slayerLevel(num(obj(me, "slayer", "slayer_bosses", s[0]), "xp"), slayerTable(s[0]));
        String pet = "";
        for (JsonElement e : arr(obj(me, "pets_data"), "pets")) {
            JsonObject p = e.getAsJsonObject();
            if (p.has("active") && p.get("active").getAsBoolean()) pet = title(str(p, "type"));
        }
        String[][] facts = {
                {"Fairy Souls", String.valueOf((long) num(obj(me, "fairy_soul"), "total_collected"))},
                {"Magical Power", String.valueOf((long) num(obj(me, "accessory_bag_storage"), "highest_magical_power"))},
                {"Catacombs", String.format(Locale.ROOT, "%.2f", cata)},
                {"Slayer levels", String.valueOf(slayerTotal)},
                {"Motes", big(num(cur, "motes_purse"))},
                {"Pet", pet.isEmpty() ? "-" : pet}};
        for (String[] fct : facts) {
            if (y + 10 > T + H - 4) break;
            g.text(font, fct[0], mx0 + 8, y, TrackerHud.LIGHT, false);
            TrackerHud.right(g, font, font.plainSubstrByWidth(fct[1], mw - 20 - font.width(fct[0])), mx0 + mw - 8, y, 0xFFFFFFFF);
            y += 12;
        }
        JsonObject members = obj(profile, "members");
        if (members != null && members.size() > 1 && y + 24 < T + H) {
            List<String> current = new ArrayList<>(), former = new ArrayList<>();
            for (String m : members.keySet()) {
                if (m.equals(uuid)) continue;
                JsonObject mp = obj(members, m, "profile");
                if (mp != null && mp.has("deletion_notice")) former.add(m);
                else current.add(m);
            }
            y += 4;
            g.text(font, "Co-op (" + (current.size() + 1) + ")", mx0 + 8, y, Theme.accent(), false);
            y += 12;
            for (String m : current) {
                if (y + 10 > T + H - 4) break;
                String nm = nameOf(m);
                boolean hv = in(mx, my, mx0 + 10, y - 1, font.width(nm), 10);
                g.text(font, nm, mx0 + 10, y, hv ? 0xFFFFFFFF : 0xFFB8C0C6, false);
                if (hv) tip("\u00a77Click to open " + nm);
                click(mx0 + 10, y - 1, font.width(nm), 10, () -> this.minecraft.gui.setScreen(new ProfileViewerScreen(parent, nm, tab)));
                y += 11;
            }
            if (!former.isEmpty() && y + 10 <= T + H - 4) {
                String lab = "+" + former.size() + " ex member" + (former.size() == 1 ? "" : "s");
                boolean hv = in(mx, my, mx0 + 10, y - 1, font.width(lab), 10);
                g.text(font, lab, mx0 + 10, y, hv ? 0xFFFFFFFF : TrackerHud.MUTED, false);
                if (hv) {
                    List<String> lines = new ArrayList<>();
                    lines.add("\u00a77Left the co-op:");
                    for (String m : former) lines.add("\u00a78- \u00a7f" + nameOf(m));
                    tip(lines.toArray(new String[0]));
                }
                y += 11;
            }
        }

        // ============ right: skills and slayers
        box(g, rx0, T, rx0 + rw, T + H);
        int colW = (rw - 24) / 2;
        int rowH = Math.max(17, Math.min(24, (H - 14 - 21) / ((SKILLS.length + 1) / 2 + 4)));
        int c1 = rx0 + 8, c2 = rx0 + 16 + colW;
        y = T + 7;
        JsonObject xp = obj(me, "player_data", "experience");
        if (xp == null) {
            g.text(font, "Skills API is off.", c1, y, TrackerHud.MUTED, false);
            y += 22;
        } else {
            for (int i = 0; i < SKILLS.length; i++) {
                String[] s = SKILLS[i];
                double total = skillXp(s[0], me, profile);
                int cap = skillCap(s[0], Integer.parseInt(s[2]), me);
                long[] tbl = skillTable(s[0]);
                double lv = level(total, tbl, cap);
                boolean maxed = lv >= cap;
                String next = maxed ? "§6Maxed" : "§7" + big(xpFor((int) lv + 1, tbl) - total) + " XP to " + ((int) lv + 1);
                double[] of = overflowLevel(total, tbl);
                if (maxed && of != null && (int) of[0] > cap) {
                    int ol = (int) of[0];
                    barCell(g, i % 2 == 0 ? c1 : c2, y, colW, s[1], 0xFFFFFFFF, ol + "", of[1] / of[2], true, mx, my,
                            "\u00a7f" + s[1] + " " + cap + " \u00a76(overflow " + String.format(Locale.ROOT, "%.2f", of[0]) + ")",
                            "\u00a77Total XP: \u00a7e" + TrackerHud.fmt(Math.round(total)),
                            "\u00a77Overflow XP: \u00a76" + big(total - xpFor(cap, tbl)),
                            "\u00a77" + big(of[1]) + " / " + big(of[2]) + " XP to " + (ol + 1));
                } else
                barCell(g, i % 2 == 0 ? c1 : c2, y, colW, s[1], 0xFFFFFFFF, String.valueOf((int) lv), maxed ? 1 : lv - Math.floor(lv), maxed, mx, my,
                        "§f" + s[1] + " " + String.format(Locale.ROOT, "%.2f", lv), "§7Total XP: §e" + TrackerHud.fmt(Math.round(total)), next);
                if (i % 2 == 1) y += rowH;
            }
            if (SKILLS.length % 2 == 1) y += rowH;
        }
        g.fill(rx0 + 8, y, rx0 + rw - 8, y + 1, 0x25FFFFFF);
        y += 7;
        JsonObject bosses = obj(me, "slayer", "slayer_bosses");
        for (int i = 0; i < SLAYER_SHORT.length; i++) {
            String[] s = SLAYER_SHORT[i];
            JsonObject b = obj(bosses, s[0]);
            double sx = num(b, "xp");
            long[] table = slayerTable(s[0]);
            int lv = slayerLevel(sx, table);
            boolean maxed = lv >= table.length;
            double frac = maxed ? 1 : (sx - (lv == 0 ? 0 : table[lv - 1])) / (double) (table[lv] - (lv == 0 ? 0 : table[lv - 1]));
            StringBuilder kills = new StringBuilder();
            for (int t = 0; t < 5; t++) {
                double k = num(b, "boss_kills_tier_" + t);
                if (k > 0) kills.append(kills.length() > 0 ? "  " : "").append("T").append(t + 1).append(": ").append((long) k);
            }
            barCell(g, i % 2 == 0 ? c1 : c2, y, colW, s[1], (int) Long.parseLong(s[2], 16), "Lv " + lv, frac, maxed, mx, my,
                    "§f" + s[1] + " §7level " + lv, "§7XP: §e" + TrackerHud.fmt(Math.round(sx)),
                    maxed ? "§6Maxed" : "§7" + big(table[lv] - sx) + " XP to " + (lv + 1), "§8" + (kills.length() > 0 ? kills : "No kills"));
            if (i % 2 == 1) y += rowH;
        }
        if (y + 20 < T + H) {
            g.fill(rx0 + 8, y, rx0 + rw - 8, y + 1, 0x25FFFFFF);
            y += 7;
            barCell(g, c1, y, colW, "Catacombs", 0xFFE05555, String.valueOf((int) cata), cata >= 50 ? 1 : cata - Math.floor(cata), cata >= 50, mx, my,
                    "§cCatacombs " + String.format(Locale.ROOT, "%.2f", cata), "§8Dungeons tab for floors and classes");
            double hotmXp = hotmXp(me);
            int hl = 0;
            for (int i = 0; i < HOTM_XP.length; i++) if (hotmXp >= HOTM_XP[i]) hl = i + 1;
            boolean hmax = hl >= HOTM_XP.length;
            double hfrac = hmax ? 1 : (hotmXp - HOTM_XP[hl - 1]) / (double) (HOTM_XP[hl] - HOTM_XP[hl - 1]);
            barCell(g, c2, y, colW, "HOTM", 0xFF55FFFF, String.valueOf(hl), hfrac, hmax, mx, my,
                    "\u00a7bHeart of the Mountain " + hl, "\u00a78Mining tab for more");
        }
    }

    // ---------------------------------------------------------------- inventory

    private List<PvItems.Item> items(String key, String b64) {
        String k = "items:" + pid() + ":" + key;
        Object v = extra.get(k);
        if (v instanceof List<?> l) {
            @SuppressWarnings("unchecked") List<PvItems.Item> r = (List<PvItems.Item>) l;
            return r;
        }
        List<PvItems.Item> r = PvItems.decode(b64);
        extra.put(k, r);
        return r;
    }

    private String data(JsonObject parent, String key) {
        JsonObject o = obj(parent, key);
        return o == null ? null : str(o, "data");
    }

    /** Several item grids next to each other when there is room (wrapping into new rows), each with a title. */
    private void pages(Ctx c, List<String> titles, List<List<PvItems.Item>> lists, List<Integer> cols, String q) {
        int x0 = c.x, gap = 14;
        int i = 0;
        while (i < lists.size()) {
            int y0 = c.y, maxY = c.y, used = 0;
            int start = i;
            while (i < lists.size()) {
                int pw = Math.max(cols.get(i) * 18, font.width(titles.get(i)) + 2);
                if (i > start && used + pw > c.w) break;
                c.x = x0 + used;
                c.y = y0;
                if (c.visible(12)) c.g.text(font, titles.get(i), c.x, c.y + 2, Theme.accent(), false);
                c.y += 13;
                c.grid(lists.get(i), cols.get(i), q);
                maxY = Math.max(maxY, c.y);
                used += pw + gap;
                i++;
            }
            c.x = x0;
            c.y = maxY + 4;
        }
    }

    /** One item out of a loadout slot ({"type":0,"data":"..."} or a plain base64 string). */
    private PvItems.Item slotItem(JsonObject page, String slot, String key) {
        if (page == null || !page.has(slot)) return null;
        JsonElement el = page.get(slot);
        String b64 = el.isJsonObject() ? str(el.getAsJsonObject(), "data") : el.isJsonPrimitive() ? el.getAsString() : null;
        List<PvItems.Item> l = items(key, b64);
        return l.isEmpty() ? null : l.get(0);
    }

    /** Armour wardrobe or equipment wardrobe: the new loadout data, or the old wardrobe_contents. */
    private void wardrobe(Ctx c, JsonObject inv, boolean equipment, String q) {
        JsonObject layouts = obj(obj(me(), "loadout"), equipment ? "equipment" : "armor");
        String[] slots = equipment ? new String[]{"EQUIPMENT_SLOT_1", "EQUIPMENT_SLOT_2", "EQUIPMENT_SLOT_3", "EQUIPMENT_SLOT_4"}
                : new String[]{"HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS"};
        java.util.TreeMap<Integer, List<PvItems.Item>> sets = new java.util.TreeMap<>();
        int equipped = layouts != null && layouts.has("equipped_set") && layouts.get("equipped_set").isJsonPrimitive() ? layouts.get("equipped_set").getAsInt() : -1;
        if (layouts != null) {
            for (Map.Entry<String, JsonElement> e : layouts.entrySet()) {
                if (e.getKey().equals("equipped_set") || !e.getValue().isJsonObject()) continue;
                JsonObject page = e.getValue().getAsJsonObject();
                int id;
                try {
                    id = page.has("id") && page.get("id").isJsonPrimitive() ? page.get("id").getAsInt() : Integer.parseInt(e.getKey());
                } catch (RuntimeException ex) {
                    continue;
                }
                List<PvItems.Item> set = new ArrayList<>();
                boolean any = false;
                for (String sl : slots) {
                    PvItems.Item it = slotItem(page, sl, (equipment ? "ew" : "aw") + e.getKey() + sl);
                    set.add(it);
                    any |= it != null;
                }
                if (!any && id == equipped) {
                    set.clear();
                    if (equipment) {
                        List<PvItems.Item> live = items("equip", data(inv, "equipment_contents"));
                        for (int k = 0; k < 4; k++) set.add(k < live.size() ? live.get(k) : null);
                    } else {
                        List<PvItems.Item> live = new ArrayList<>(items("armor", data(inv, "inv_armor")));
                        java.util.Collections.reverse(live);
                        for (int k = 0; k < 4; k++) set.add(k < live.size() ? live.get(k) : null);
                    }
                }
                sets.put(id, set);
            }
        }
        List<String> titles = new ArrayList<>();
        List<List<PvItems.Item>> lists = new ArrayList<>();
        List<Integer> cols = new ArrayList<>();
        if (!sets.isEmpty()) {
            int maxId = sets.lastKey();
            int pagesN = Math.max(1, (maxId + 8) / 9);
            for (int p = 0; p < pagesN; p++) {
                List<PvItems.Item> grid = new ArrayList<>(java.util.Collections.nCopies(36, (PvItems.Item) null));
                boolean any = false;
                String eq = "";
                for (int col = 0; col < 9; col++) {
                    int id = p * 9 + col + 1;
                    List<PvItems.Item> set = sets.get(id);
                    if (set == null) continue;
                    if (id == equipped) eq = "  (set " + (col + 1) + " worn)";
                    for (int r = 0; r < 4; r++) {
                        grid.set(r * 9 + col, set.get(r));
                        any |= set.get(r) != null;
                    }
                }
                if (!any) continue;
                titles.add("Page " + (p + 1) + eq);
                lists.add(grid);
                cols.add(9);
            }
        } else if (!equipment) {
            List<PvItems.Item> w = items("wardrobe", data(inv, "wardrobe_contents"));
            for (int p = 0; p * 36 < w.size(); p++) {
                titles.add("Page " + (p + 1));
                lists.add(w.subList(p * 36, Math.min(w.size(), p * 36 + 36)));
                cols.add(9);
            }
        }
        if (lists.isEmpty()) c.text((equipment ? "Equipment wardrobe" : "Wardrobe") + " is empty or the API is off.", TrackerHud.MUTED);
        else pages(c, titles, lists, cols, q);
    }

    private void inventory(Ctx c) {
        JsonObject inv = obj(me(), "inventory");
        if (inv == null) {
            c.text("Inventory API is off for this player.", TrackerHud.MUTED);
            return;
        }
        String q = filter == null ? "" : filter.getValue().trim().toLowerCase(Locale.ROOT);
        c.head(INV[invTab].toUpperCase(Locale.ROOT));
        JsonObject bags = obj(inv, "bag_contents");
        switch (invTab) {
            case 0 -> {
                List<PvItems.Item> all = items("inv", data(inv, "inv_contents"));
                List<PvItems.Item> main = new ArrayList<>();
                if (all.size() >= 36) {
                    main.addAll(all.subList(9, 36));
                    main.addAll(all.subList(0, 9));
                } else main.addAll(all);
                List<PvItems.Item> armor = new ArrayList<>(items("armor", data(inv, "inv_armor")));
                java.util.Collections.reverse(armor);
                List<PvItems.Item> equip = items("equip", data(inv, "equipment_contents"));
                pages(c, List.of("Inventory", "Armor", "Equipment"), List.of(main, armor, equip), List.of(9, 1, 1), q);
            }
            case 1 -> {
                List<String> titles = new ArrayList<>();
                List<List<PvItems.Item>> lists = new ArrayList<>();
                List<Integer> cols = new ArrayList<>();
                List<PvItems.Item> ec = items("ender", data(inv, "ender_chest_contents"));
                for (int p = 0; p * 45 < ec.size(); p++) {
                    titles.add("Ender Chest " + (p + 1));
                    lists.add(ec.subList(p * 45, Math.min(ec.size(), p * 45 + 45)));
                    cols.add(9);
                }
                JsonObject bp = obj(inv, "backpack_contents");
                if (bp != null) {
                    List<String> keys = new ArrayList<>(bp.keySet());
                    keys.sort(Comparator.comparingInt(k -> {
                        try {
                            return Integer.parseInt(k);
                        } catch (NumberFormatException e) {
                            return 999;
                        }
                    }));
                    for (String k : keys) {
                        List<PvItems.Item> b = items("bp" + k, data(bp, k));
                        if (b.isEmpty()) continue;
                        titles.add("Backpack " + (k.matches("\\d+") ? Integer.parseInt(k) + 1 : k));
                        lists.add(b);
                        cols.add(9);
                    }
                }
                if (lists.isEmpty()) c.text("Storage is empty or the API is off.", TrackerHud.MUTED);
                else pages(c, titles, lists, cols, q);
            }
            case 2, 3 -> wardrobe(c, inv, invTab == 3, q);
            case 4 -> c.grid(items("vault", data(inv, "personal_vault_contents")), 9, q);
            case 5 -> c.grid(items("talis", data(bags, "talisman_bag")), 9, q);
            case 6 -> c.grid(items("fish", data(bags, "fishing_bag")), 9, q);
            case 7 -> c.grid(items("quiver", data(bags, "quiver")), 9, q);
            case 8 -> c.grid(items("potion", data(bags, "potion_bag")), 9, q);
            default -> {
                JsonObject sacks = obj(inv, "sacks_counts");
                if (sacks == null || sacks.isEmpty()) c.text("Sacks are empty or the API is off.", TrackerHud.MUTED);
                else {
                    List<Map.Entry<String, Double>> list = new ArrayList<>();
                    for (Map.Entry<String, JsonElement> e : sacks.entrySet()) {
                        double n = e.getValue().getAsDouble();
                        if (n > 0) list.add(Map.entry(e.getKey(), n));
                    }
                    list.sort((a, b) -> Double.compare(price(b.getKey()) * b.getValue(), price(a.getKey()) * a.getValue()));
                    double total = 0;
                    for (Map.Entry<String, Double> e : list) total += price(e.getKey()) * e.getValue();
                    c.row("Total value", TrackerHud.fmt(Math.round(total)), TrackerHud.GOLD);
                    for (Map.Entry<String, Double> e : list) {
                        DropPrices.ItemInfo info = PvItems.info(e.getKey());
                        String n = info == null ? title(e.getKey()) : info.name();
                        if (!q.isEmpty() && !n.toLowerCase(Locale.ROOT).contains(q)) continue;
                        c.icon(info == null ? new ItemStack(Items.PAPER) : ItemListScreen.icon(info.material()));
                        c.row("     " + n + "  x" + TrackerHud.fmt(Math.round(e.getValue())), big(price(e.getKey()) * e.getValue()), TrackerHud.GOLD);
                    }
                }
            }
        }
        // value of the shown container
        if (invTab < 9) {
            c.text("Hover an item for its tooltip and value. Type in the box at the top right to highlight items.", TrackerHud.MUTED);
        }
    }

    private static double price(String id) {
        double v = DropPrices.bazaarSell(id);
        if (v <= 0) v = DropPrices.bin(id);
        if (v <= 0) v = DropPrices.npc(id);
        return Math.max(0, v);
    }

    // ---------------------------------------------------------------- accessories

    static int mp(String rarity) {
        return switch (rarity) {
            case "COMMON", "SPECIAL" -> 3;
            case "UNCOMMON", "VERY SPECIAL", "VERY_SPECIAL" -> 5;
            case "RARE" -> 8;
            case "EPIC" -> 12;
            case "LEGENDARY" -> 16;
            case "MYTHIC" -> 22;
            default -> 0;
        };
    }

    static String rarityOf(PvItems.Item it) {
        for (int i = it.tooltip().size() - 1; i >= 0; i--) {
            String l = it.tooltip().get(i).getString().replaceAll("§.", "").trim();
            for (String r : new String[]{"VERY SPECIAL", "SPECIAL", "MYTHIC", "LEGENDARY", "EPIC", "RARE", "UNCOMMON", "COMMON"})
                if (l.startsWith(r) || l.contains(" " + r + " ") || l.startsWith("a " + r)) return r;
        }
        return "";
    }

    static String family(String id) {
        return id.replaceAll("_(TALISMAN|RING|ARTIFACT|RELIC)$", "");
    }

    static int familyRank(String id) {
        return id.endsWith("_RELIC") ? 4 : id.endsWith("_ARTIFACT") ? 3 : id.endsWith("_RING") ? 2 : 1;
    }

    private void accessories(Ctx c) {
        JsonObject inv = obj(me(), "inventory");
        List<PvItems.Item> bag = items("talis", data(obj(inv, "bag_contents"), "talisman_bag"));
        JsonObject storage = obj(me(), "accessory_bag_storage");
        c.head("ACCESSORY BAG");
        c.row("Magical Power (highest)", String.valueOf((long) num(storage, "highest_magical_power")), 0xFF55FFFF);
        c.row("Selected power", title(str(storage, "selected_power")));
        JsonObject tuning = obj(storage, "tuning", "slot_0");
        if (tuning != null && !tuning.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, JsonElement> e : tuning.entrySet())
                if (e.getValue().getAsInt() > 0) sb.append(sb.length() > 0 ? ", " : "").append(e.getValue().getAsInt()).append(" ").append(title(e.getKey()));
            c.row("Tuning", sb.length() == 0 ? "-" : sb.toString());
        }
        Map<String, Integer> byRarity = new LinkedHashMap<>();
        int count = 0, counted = 0;
        java.util.Set<String> owned = new java.util.HashSet<>();
        for (PvItems.Item it : bag) {
            if (it == null) continue;
            count++;
            owned.add(it.id());
            String r = rarityOf(it);
            byRarity.merge(r.isEmpty() ? "?" : r, 1, Integer::sum);
            counted += mp(r) * (it.id().equals("HEGEMONY_ARTIFACT") ? 2 : 1);
        }
        c.row("Accessories", String.valueOf(count));
        c.row("Magical Power from bag (counted)", String.valueOf(counted), 0xFF55FFFF);
        for (Map.Entry<String, Integer> e : byRarity.entrySet()) c.row("  " + title(e.getKey()), e.getValue() + "  (" + mp(e.getKey()) * e.getValue() + " MP)", TrackerHud.LIGHT);
        c.y += 4;
        c.grid(bag, 9, "");
        // missing accessories
        c.head("MISSING ACCESSORIES (cheapest per Magical Power first)");
        Object list = fetch("accessories", PvApi::accessories);
        if (list == null) {
            c.text("Loading the item list...", TrackerHud.MUTED);
            return;
        }
        if (list instanceof String s) {
            c.text(s, TrackerHud.MUTED);
            return;
        }
        @SuppressWarnings("unchecked") List<PvApi.Acc> all = (List<PvApi.Acc>) list;
        Map<String, Integer> famHave = new HashMap<>();
        for (String id : owned) famHave.merge(family(id), familyRank(id), Math::max);
        List<String[]> missing = new ArrayList<>();
        double totalCost = 0;
        int totalMp = 0;
        for (PvApi.Acc a : all) {
            if (owned.contains(a.id())) continue;
            Integer have = famHave.get(family(a.id()));
            if (have != null && have >= familyRank(a.id())) continue;
            double p = DropPrices.bin(a.id());
            if (p <= 0) p = DropPrices.bazaarBuyById(a.id());
            if (p <= 0) continue;
            int gain = mp(a.tier());
            if (gain <= 0) continue;
            missing.add(new String[]{a.name(), a.tier(), String.valueOf(p), String.valueOf(gain), have != null ? "upgrade" : ""});
        }
        missing.sort(Comparator.comparingDouble(s -> Double.parseDouble(s[2]) / Double.parseDouble(s[3])));
        for (String[] m : missing) {
            totalCost += Double.parseDouble(m[2]);
            totalMp += Integer.parseInt(m[3]);
        }
        c.row("Missing (with a price)", missing.size() + " for +" + totalMp + " MP, " + big(totalCost) + " coins", TrackerHud.GOLD);
        for (String[] m : missing.subList(0, Math.min(60, missing.size())))
            c.row("  " + m[0] + (m[4].isEmpty() ? "" : " (upgrade)"), "+" + m[3] + " MP  " + big(Double.parseDouble(m[2])), m[4].isEmpty() ? 0xFFFFFFFF : 0xFF7CF0B0);
        c.text("Families are guessed from the names (Talisman < Ring < Artifact < Relic).", TrackerHud.MUTED);
    }

    // ---------------------------------------------------------------- pets

    static final java.util.Set<String> LVL200_PETS = java.util.Set.of("GOLDEN_DRAGON", "ROSE_DRAGON", "JADE_DRAGON");

    static double petLevel(String tier, double exp, String type) {
        int offset = switch (tier) {
            case "UNCOMMON" -> 6;
            case "RARE" -> 11;
            case "EPIC" -> 16;
            case "LEGENDARY", "MYTHIC" -> 20;
            default -> 0;
        };
        int max = LVL200_PETS.contains(type) ? 200 : 100;
        int lvl = 1;
        double rest = exp;
        for (int i = offset; lvl < max; i++) {
            double need = i < PET_XP.length && lvl < 100 ? PET_XP[i] : 1_886_700; // levels 101-200 cost the same each
            if (lvl < 100 && i >= PET_XP.length) break;
            if (rest < need) return lvl + rest / need;
            rest -= need;
            lvl++;
        }
        return Math.min(lvl, max);
    }

    static int tierColor(String tier) {
        return switch (tier) {
            case "UNCOMMON" -> 0xFF55FF55;
            case "RARE" -> 0xFF5555FF;
            case "EPIC" -> 0xFFAA00AA;
            case "LEGENDARY" -> 0xFFFFAA00;
            case "MYTHIC" -> 0xFFFF55FF;
            case "DIVINE" -> 0xFF55FFFF;
            case "SPECIAL" -> 0xFFFF5555;
            default -> 0xFFFFFFFF;
        };
    }

    private void pets(Ctx c) {
        JsonArray pets = arr(obj(me(), "pets_data"), "pets");
        List<JsonObject> list = new ArrayList<>();
        for (JsonElement e : pets) list.add(e.getAsJsonObject());
        String[] order = {"MYTHIC", "LEGENDARY", "EPIC", "RARE", "UNCOMMON", "COMMON"};
        list.sort(Comparator.<JsonObject>comparingInt(p -> p.has("active") && p.get("active").getAsBoolean() ? 0 : 1)
                .thenComparingInt(p -> java.util.Arrays.asList(order).indexOf(str(p, "tier")))
                .thenComparingDouble(p -> -num(p, "exp")));
        c.head("PETS (" + list.size() + ")");
        double score = 0;
        java.util.Set<String> unique = new java.util.HashSet<>();
        for (JsonObject p : list) unique.add(str(p, "type"));
        c.row("Unique pets", String.valueOf(unique.size()));
        for (JsonObject p : list) {
            String tier = str(p, "tier"), type = str(p, "type");
            double lv = petLevel(tier, num(p, "exp"), type);
            boolean active = p.has("active") && p.get("active").getAsBoolean();
            String held = str(p, "heldItem");
            String right = "Lvl " + (int) lv + (held.isEmpty() ? "" : "  " + title(held.replace("PET_ITEM_", "")))
                    + (num(p, "candyUsed") > 0 ? "  candy " + (int) num(p, "candyUsed") : "");
            if (c.visible(10)) {
                c.g.text(font, (active ? "▶ " : "") + title(type), c.x + 4, c.y, tierColor(tier), false);
                TrackerHud.right(c.g, font, right, c.x + c.w - 2, c.y, lv >= (LVL200_PETS.contains(type) ? 200 : 100) ? TrackerHud.GOLD : TrackerHud.LIGHT);
            }
            c.y += 11;
        }
    }

    // ---------------------------------------------------------------- skills, slayers, dungeons

    private void skills(Ctx c) {
        JsonObject xp = obj(me(), "player_data", "experience");
        c.head("SKILLS  (average " + String.format(Locale.ROOT, "%.2f", skillAverage(me())) + ", with overflow " + String.format(Locale.ROOT, "%.2f", overflowAverage(me())) + ")");
        if (xp == null) c.text("Skills API is off for this player.", TrackerHud.MUTED);
        for (String[] s : SKILLS) {
            double total = skillXp(s[0], me(), profile());
            int cap = skillCap(s[0], Integer.parseInt(s[2]), me());
            long[] tbl = skillTable(s[0]);
            double lv = level(total, tbl, cap);
            String right;
            double[] of = overflowLevel(total, tbl);
            if (lv >= cap && of != null && (int) of[0] > cap)
                right = "overflow " + String.format(Locale.ROOT, "%.2f", of[0]) + ",  " + big(total - xpFor(cap, tbl)) + " overflow XP";
            else if (lv >= cap) right = TrackerHud.fmt(Math.round(total)) + " XP";
            else {
                double next = xpFor((int) lv + 1, tbl) - total;
                right = big(next) + " to " + ((int) lv + 1) + ",  " + big(xpFor(cap, tbl) - total) + " to " + cap;
            }
            c.bar(s[1], lv, cap, right);
        }
        c.head("XP CALCULATOR");
        c.text("Skill XP from level 0 to:  25 = " + big(xpFor(25, SKILL_XP)) + ",  50 = " + big(xpFor(50, SKILL_XP)) + ",  60 = " + big(xpFor(60, SKILL_XP)), TrackerHud.LIGHT);
    }

    private void slayers(Ctx c) {
        JsonObject bosses = obj(me(), "slayer", "slayer_bosses");
        double total = 0;
        for (String[] s : SLAYERS) total += num(obj(bosses, s[0]), "xp");
        c.head("SLAYERS  (" + TrackerHud.fmt(Math.round(total)) + " XP total)");
        for (String[] s : SLAYERS) {
            JsonObject b = obj(bosses, s[0]);
            double sx = num(b, "xp");
            long[] table = slayerTable(s[0]);
            int lv = slayerLevel(sx, table);
            String next = lv >= table.length ? "maxed" : big(table[lv] - sx) + " to " + (lv + 1);
            c.bar(s[1], lv, table.length, TrackerHud.fmt(Math.round(sx)) + " XP, " + next);
            StringBuilder kills = new StringBuilder();
            for (int t = 0; t < 5; t++) {
                double k = num(b, "boss_kills_tier_" + t);
                if (k > 0) kills.append(kills.length() > 0 ? "   " : "").append("T").append(t + 1).append(": ").append((long) k);
            }
            if (kills.length() > 0) c.text("   " + kills, TrackerHud.MUTED);
        }
    }

    private void dungeons(Ctx c) {
        JsonObject d = obj(me(), "dungeons");
        JsonObject cata = obj(d, "dungeon_types", "catacombs"), master = obj(d, "dungeon_types", "master_catacombs");
        double cx = num(cata, "experience");
        double lv = level(cx, CATA_XP, 50);
        c.head("CATACOMBS");
        c.bar("Catacombs", lv, 50, lv >= 50 ? TrackerHud.fmt(Math.round(cx)) + " XP" : big(xpFor(50, CATA_XP) - cx) + " to 50");
        c.row("Selected class", title(str(d, "selected_dungeon_class")));
        if (num(d, "secrets") > 0) c.row("Secrets found", TrackerHud.fmt(Math.round(num(d, "secrets"))));
        JsonObject classes = obj(d, "player_classes");
        double avg = 0;
        for (String k : new String[]{"healer", "mage", "berserk", "archer", "tank"}) {
            double cl = level(num(obj(classes, k), "experience"), CATA_XP, 50);
            avg += cl;
            c.bar(title(k), cl, 50, "");
        }
        c.row("Class average", String.format(Locale.ROOT, "%.2f", avg / 5));
        for (Object[] type : new Object[][]{{"FLOORS", cata, "F"}, {"MASTER MODE", master, "M"}}) {
            JsonObject t = (JsonObject) type[1];
            if (t == null) continue;
            c.head((String) type[0] + "      runs   best score   fastest   fastest S+");
            JsonObject comp = obj(t, "tier_completions"), best = obj(t, "best_score"), fast = obj(t, "fastest_time"), fastS = obj(t, "fastest_time_s_plus");
            for (int f = type[2].equals("F") ? 0 : 1; f <= 7; f++) {
                String k = String.valueOf(f);
                if (num(comp, k) <= 0) continue;
                String label = f == 0 ? "Entrance" : type[2] + "" + f;
                if (c.visible(10)) {
                    c.g.text(font, label, c.x + 4, c.y, TrackerHud.LIGHT, false);
                    c.g.text(font, TrackerHud.fmt(Math.round(num(comp, k))), c.x + 120, c.y, 0xFFFFFFFF, false);
                    c.g.text(font, String.valueOf((long) num(best, k)), c.x + 170, c.y, 0xFFFFFFFF, false);
                    c.g.text(font, time(num(fast, k)), c.x + 240, c.y, 0xFFFFFFFF, false);
                    c.g.text(font, time(num(fastS, k)), c.x + 300, c.y, TrackerHud.GOLD, false);
                }
                c.y += 11;
            }
        }
        JsonObject ess = obj(me(), "currencies", "essence");
        if (ess != null) {
            c.head("ESSENCE");
            for (Map.Entry<String, JsonElement> e : ess.entrySet())
                c.row(title(e.getKey()), TrackerHud.fmt(Math.round(num(e.getValue().getAsJsonObject(), "current"))), 0xFFD58CFF);
        }
    }

    // ---------------------------------------------------------------- collections, minions

    /** Icon for a collection id like WHEAT, LOG:2, INK_SACK:3 or MUSHROOM_COLLECTION. */
    private static ItemStack colIcon(String id) {
        String[] tries = {id, id.replace(':', '-'), id.replace("_COLLECTION", ""), id.contains(":") ? id.substring(0, id.indexOf(':')) : id};
        for (String t : tries) {
            DropPrices.ItemInfo info = PvItems.info(t);
            if (info != null) return ItemListOverlay.icon(info);
        }
        String vanilla = switch (id) {
            case "LOG" -> "oak_log";
            case "LOG:1" -> "spruce_log";
            case "LOG:2" -> "birch_log";
            case "LOG:3" -> "jungle_log";
            case "LOG_2" -> "acacia_log";
            case "LOG_2:1" -> "dark_oak_log";
            case "INK_SACK:3" -> "cocoa_beans";
            case "INK_SACK:4" -> "lapis_lazuli";
            case "INK_SACK" -> "ink_sac";
            case "RAW_FISH" -> "cod";
            case "RAW_FISH:1" -> "salmon";
            case "RAW_FISH:2" -> "tropical_fish";
            case "RAW_FISH:3" -> "pufferfish";
            case "MUSHROOM_COLLECTION" -> "red_mushroom";
            case "SULPHUR" -> "gunpowder";
            case "NETHER_STALK" -> "nether_wart";
            case "POTATO_ITEM" -> "potato";
            case "CARROT_ITEM" -> "carrot";
            case "SEEDS" -> "wheat_seeds";
            default -> id.toLowerCase(Locale.ROOT).replaceAll(":.*", "");
        };
        net.minecraft.resources.Identifier key = net.minecraft.resources.Identifier.tryParse("minecraft:" + vanilla);
        if (key != null) {
            var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(key);
            if (item != null && item != Items.AIR) return stack(item);
        }
        return stack(Items.PAPER);
    }

    private static net.minecraft.world.item.Item catIcon(String cat) {
        return switch (cat) {
            case "FARMING" -> Items.GOLDEN_HOE;
            case "MINING" -> Items.STONE_PICKAXE;
            case "COMBAT" -> Items.STONE_SWORD;
            case "FORAGING" -> Items.JUNGLE_SAPLING;
            case "FISHING" -> Items.FISHING_ROD;
            case "RIFT" -> Items.MYCELIUM;
            default -> Items.BOOK;
        };
    }

    /** One cell of an icon grid with a number under it (tier); returns true when hovered. */
    private boolean cell(Ctx c, int x, int y, ItemStack icon, String num, int numColor) {
        boolean vis = y + 28 >= c.top && y <= c.bottom;
        boolean hv = vis && in(c.mx, c.my, x, y, 18, 28) && c.my >= c.top && c.my <= c.bottom;
        if (!vis) return false;
        c.g.fill(x, y, x + 18, y + 18, hv ? 0x50FFFFFF : 0x40000000);
        TrackerHud.border(c.g, x, y, x + 18, y + 18, hv ? Theme.accent() : 0x30FFFFFF);
        c.g.item(icon, x + 1, y + 1);
        c.g.text(font, num, x + 9 - font.width(num) / 2, y + 19, numColor, true);
        return hv;
    }

    /** Groups laid out as columns next to each other (wrapping), each group: header icon + grid of cells. */
    private void groups(Ctx c, List<String> names, List<ItemStack> heads, List<Integer> sizes, java.util.function.BiConsumer<Integer, int[]> drawCell) {
        int x0 = c.x, gap = 12, cw = 20, ch = 30;
        int gi = 0;
        while (gi < sizes.size()) {
            int y0 = c.y, used = 0, maxY = c.y, start = gi;
            while (gi < sizes.size()) {
                int n = sizes.get(gi);
                int cols = Math.max(2, (int) Math.ceil(n / 5.0));
                int w = cols * cw;
                if (gi > start && used + w > c.w) break;
                int gx = x0 + used;
                // header icon
                int hx = gx + w / 2 - 10, hy = y0;
                if (hy + 20 >= c.top && hy <= c.bottom) {
                    c.g.fill(hx, hy, hx + 20, hy + 20, 0x40000000);
                    TrackerHud.border(c.g, hx, hy, hx + 20, hy + 20, RkeColors.withAlpha(Theme.accent(), 0x90));
                    c.g.item(heads.get(gi), hx + 2, hy + 2);
                    if (in(c.mx, c.my, hx, hy, 20, 20) && c.my >= c.top && c.my <= c.bottom) tip("§f" + names.get(gi));
                }
                int gy = y0 + 26;
                for (int k = 0; k < n; k++) drawCell.accept(gi, new int[]{k, gx + (k % cols) * cw, gy + (k / cols) * ch});
                maxY = Math.max(maxY, gy + ((n + cols - 1) / cols) * ch);
                if (gi > start || used > 0) c.g.fill(gx - gap / 2 - 1, y0, gx - gap / 2, gy + ((n + cols - 1) / cols) * ch - 4, 0x20FFFFFF);
                used += w + gap;
                gi++;
            }
            c.y = maxY + 6;
        }
    }

    private void collections(Ctx c) {
        JsonObject members = obj(profile(), "members");
        Object res = fetch("collections", () -> Stalker.get("https://api.hypixel.net/v2/resources/skyblock/collections", false));
        if (!(res instanceof JsonObject r)) {
            c.text(res == null ? "Loading..." : res.toString(), TrackerHud.MUTED);
            return;
        }
        if (obj(me(), "collection") == null) {
            c.text("Collections API is off for this player.", TrackerHud.MUTED);
            return;
        }
        // co-op totals: collections count for the whole profile
        Map<String, Double> total = new HashMap<>();
        Map<String, List<String[]>> per = new HashMap<>();
        if (members != null) for (String m : members.keySet()) {
            JsonObject col = obj(members, m, "collection");
            if (col == null) continue;
            for (Map.Entry<String, JsonElement> e : col.entrySet()) {
                if (!e.getValue().isJsonPrimitive()) continue;
                double v = e.getValue().getAsDouble();
                if (v <= 0) continue;
                total.merge(e.getKey(), v, Double::sum);
                per.computeIfAbsent(e.getKey(), k -> new ArrayList<>()).add(new String[]{m, String.valueOf(v)});
            }
        }
        JsonObject cats = obj(r, "collections");
        List<String> names = new ArrayList<>();
        List<ItemStack> heads = new ArrayList<>();
        List<Integer> sizes = new ArrayList<>();
        List<List<String>> ids = new ArrayList<>();
        List<JsonObject> infos = new ArrayList<>();
        int maxed = 0, count = 0;
        for (String cat : cats.keySet()) {
            JsonObject items = obj(cats, cat, "items");
            if (items == null || items.isEmpty()) continue;
            names.add(title(str(obj(cats, cat), "name")));
            heads.add(stack(catIcon(cat)));
            List<String> l = new ArrayList<>(items.keySet());
            ids.add(l);
            infos.add(items);
            sizes.add(l.size());
        }
        int[] stats = new int[2];
        c.head("COLLECTIONS  (whole co-op)");
        int summaryY = c.y;
        c.y += 12;
        groups(c, names, heads, sizes, (gi, a) -> {
            String id = ids.get(gi).get(a[0]);
            JsonObject info = obj(infos.get(gi), id);
            double have = total.getOrDefault(id, 0.0);
            int maxTiers = (int) num(info, "maxTiers");
            int tier = 0;
            double nextReq = 0, prevReq = 0;
            for (JsonElement t : arr(info, "tiers")) {
                double req = num(t.getAsJsonObject(), "amountRequired");
                if (have >= req) {
                    tier = (int) num(t.getAsJsonObject(), "tier");
                    prevReq = req;
                } else if (nextReq == 0) nextReq = req;
            }
            boolean isMax = maxTiers > 0 && tier >= maxTiers;
            stats[1]++;
            if (isMax) stats[0]++;
            int color = isMax ? TrackerHud.GOLD : tier == 0 ? 0xFF808080 : 0xFFFFFFFF;
            if (cell(c, a[1], a[2], colIcon(id), String.valueOf(tier), color)) {
                List<String> lines = new ArrayList<>();
                lines.add("§f" + str(info, "name") + " " + (isMax ? "§6" : "§7") + "Tier " + tier + "/" + maxTiers);
                lines.add("§7Total: §e" + TrackerHud.fmt(Math.round(have)));
                List<String[]> who = new ArrayList<>(per.getOrDefault(id, List.of()));
                who.sort((x, y2) -> Double.compare(Double.parseDouble(y2[1]), Double.parseDouble(x[1])));
                if (!who.isEmpty()) lines.add("");
                for (String[] w : who)
                    lines.add("§7" + nameOf(w[0]) + ": §f" + TrackerHud.fmt(Math.round(Double.parseDouble(w[1])))
                            + (have > 0 && who.size() > 1 ? " §8(" + Math.round(Double.parseDouble(w[1]) * 100 / have) + "%)" : ""));
                lines.add("");
                if (isMax) lines.add("§6Maxed");
                else if (nextReq > 0) lines.add("§7Tier " + (tier + 1) + ": §e" + TrackerHud.fmt(Math.round(have)) + "§7 / §e"
                        + TrackerHud.fmt(Math.round(nextReq)) + " §8(" + Math.round(Math.max(0, have - prevReq) * 100 / Math.max(1, nextReq - prevReq)) + "%)");
                tip(lines.toArray(new String[0]));
            }
        });
        if (summaryY + 10 >= c.top && summaryY <= c.bottom)
            c.g.text(font, "Maxed: " + stats[0] + " / " + stats[1] + "   \u00b7   hover for every co-op member's amount", c.x + 4, summaryY, TrackerHud.MUTED, false);
    }

    private void minions(Ctx c) {
        Map<String, java.util.TreeSet<Integer>> crafted = new java.util.TreeMap<>();
        java.util.Set<String> unique = new java.util.HashSet<>();
        JsonObject members = obj(profile(), "members");
        if (members != null) for (String m : members.keySet()) {
            for (JsonElement e : arr(obj(members, m, "player_data"), "crafted_generators")) {
                String s2 = e.getAsString();
                int us = s2.lastIndexOf('_');
                if (us < 0) continue;
                try {
                    String type = s2.substring(0, us);
                    int tier = Integer.parseInt(s2.substring(us + 1));
                    if (unique.add(s2)) crafted.computeIfAbsent(type, k -> new java.util.TreeSet<>()).add(tier);
                } catch (NumberFormatException ignored) {
                }
            }
        }
        // every minion type and its highest tier from the item list
        Map<String, Integer> maxTier = new java.util.TreeMap<>();
        for (DropPrices.ItemInfo it : DropPrices.items()) {
            String id = it.id();
            if (!id.matches("[A-Z_]+_GENERATOR_\\d+")) continue;
            int us = id.lastIndexOf('_');
            maxTier.merge(id.substring(0, us), Integer.parseInt(id.substring(us + 1)), Math::max);
        }
        for (String t : crafted.keySet()) maxTier.putIfAbsent(t, crafted.get(t).last());
        int n = unique.size();
        int slots = 5;
        for (int i = 0; i < MINION_SLOTS.length; i++) if (n >= MINION_SLOTS[i]) slots = 5 + i;
        int nextAt = 0;
        for (int t : MINION_SLOTS) if (t > n) {
            nextAt = t;
            break;
        }
        c.head("CRAFTED MINIONS  (whole co-op)");
        c.row("Unique minion tiers crafted", String.valueOf(n), TrackerHud.GOLD);
        c.row("Minion slots (from crafting)", slots + (nextAt > 0 ? "  -  " + (nextAt - n) + " more for the next" : ""));
        List<String> types = new ArrayList<>(maxTier.keySet());
        int cols = Math.max(1, c.w / 22);
        int x0 = c.x, y0 = c.y + 4;
        for (int k = 0; k < types.size(); k++) {
            String type = types.get(k);
            java.util.TreeSet<Integer> got = crafted.getOrDefault(type, new java.util.TreeSet<>());
            int best = got.isEmpty() ? 0 : got.last(), max = maxTier.get(type);
            int x = x0 + (k % cols) * 22, y = y0 + (k / cols) * 30;
            DropPrices.ItemInfo info = PvItems.info(type + "_GENERATOR_" + Math.max(1, best));
            ItemStack icon = info != null ? ItemListOverlay.icon(info) : stack(Items.PLAYER_HEAD);
            int color = best >= max ? TrackerHud.GOLD : best == 0 ? 0xFF808080 : 0xFFFFFFFF;
            if (cell(c, x, y, icon, String.valueOf(best), color)) {
                List<String> lines = new ArrayList<>();
                lines.add("§f" + title(type) + " Minion " + (best >= max ? "§6" : "§7") + best + "/" + max);
                StringBuilder sb = new StringBuilder();
                for (int t = 1; t <= max; t++) sb.append(got.contains(t) ? "§a" : "§8").append(t).append(' ');
                lines.add(sb.toString().trim());
                if (best < max) {
                    int missing = 0;
                    for (int t = 1; t <= max; t++) if (!got.contains(t)) missing++;
                    lines.add("§7" + missing + " tier" + (missing == 1 ? "" : "s") + " not crafted");
                } else lines.add("§6All tiers crafted");
                tip(lines.toArray(new String[0]));
            }
        }
        c.y = y0 + ((types.size() + cols - 1) / cols) * 30 + 4;
    }

    // ---------------------------------------------------------------- garden, mining, fishing

    private void garden(Ctx c) {
        String pid = pid();
        Object res = fetch("garden:" + pid, () -> Stalker.get("https://api.hypixel.net/v2/skyblock/garden?profile=" + pid, true));
        if (!(res instanceof JsonObject r)) {
            c.text(res == null ? "Loading..." : res.toString(), TrackerHud.MUTED);
            return;
        }
        JsonObject g = obj(r, "garden");
        if (g == null) {
            c.text("No garden on this profile.", TrackerHud.MUTED);
            return;
        }
        double xp = num(g, "garden_experience");
        int lv = 1;
        for (int i = 0; i < GARDEN_XP.length; i++) if (xp >= GARDEN_XP[i]) lv = i + 1;
        c.head("GARDEN");
        c.row("Garden level", lv + (lv < GARDEN_XP.length ? "  (" + TrackerHud.fmt(Math.round(GARDEN_XP[lv] - xp)) + " XP to next)" : ""), TrackerHud.GOLD);
        c.row("Plots unlocked", arr(g, "unlocked_plots_ids").size() + " / 24");
        JsonObject com = obj(g, "commission_data");
        c.row("Visitors served", TrackerHud.fmt(Math.round(num(com, "total_completed"))) + "  (unique " + (long) num(com, "unique_npcs_served") + ")");
        JsonObject up = obj(g, "crop_upgrade_levels");
        if (up != null && !up.isEmpty()) {
            c.head("CROP UPGRADES");
            for (Map.Entry<String, JsonElement> e : up.entrySet()) c.row(title(e.getKey()), "Level " + e.getValue().getAsInt());
        }
        JsonObject coll = obj(g, "resources_collected");
        if (coll != null && !coll.isEmpty()) {
            c.head("CROPS COLLECTED (milestones)");
            for (Map.Entry<String, JsonElement> e : coll.entrySet()) c.row(title(e.getKey()), TrackerHud.fmt(Math.round(e.getValue().getAsDouble())));
        }
        JsonObject comp = obj(g, "composter_data", "upgrades");
        if (comp != null && !comp.isEmpty()) {
            c.head("COMPOSTER");
            for (Map.Entry<String, JsonElement> e : comp.entrySet()) c.row(title(e.getKey()), "Level " + e.getValue().getAsInt());
        }
        JsonObject copper = obj(me(), "garden_player_data");
        if (copper != null) c.row("Copper", TrackerHud.fmt(Math.round(num(copper, "copper"))), 0xFFFF8040);
    }

    private void mining(Ctx c) {
        JsonObject core = obj(me(), "mining_core");
        if (core == null) {
            c.text("No mining data.", TrackerHud.MUTED);
            return;
        }
        double xp = hotmXp(me());
        int lv = 1;
        for (int i = 0; i < HOTM_XP.length; i++) if (xp >= HOTM_XP[i]) lv = i + 1;
        c.head("HEART OF THE MOUNTAIN");
        c.row("HotM tier", lv + (lv < HOTM_XP.length ? "  (" + TrackerHud.fmt(Math.round(HOTM_XP[lv] - xp)) + " XP to next)" : ""), TrackerHud.GOLD);
        for (String p : new String[]{"mithril", "gemstone", "glacite"}) {
            double have = num(core, "powder_" + p), spent = num(core, "powder_spent_" + p);
            c.row(title(p) + " powder", TrackerHud.fmt(Math.round(have)) + " (total " + big(have + spent) + ")", p.equals("mithril") ? 0xFF55FF55 : p.equals("gemstone") ? 0xFFFF55FF : 0xFF55FFFF);
        }
        c.row("Tokens", (long) num(core, "tokens_spent") + " spent of " + (long) num(core, "tokens"));
        c.row("Selected ability", title(str(core, "selected_pickaxe_ability")));
        JsonObject nodes = obj(core, "nodes");
        if (nodes != null) {
            c.head("PERKS");
            for (Map.Entry<String, JsonElement> e : nodes.entrySet()) {
                if (!e.getValue().isJsonPrimitive() || !e.getValue().getAsJsonPrimitive().isNumber()) continue;
                c.row(title(e.getKey()), "Level " + e.getValue().getAsInt(), TrackerHud.LIGHT);
            }
        }
        JsonObject crystals = obj(core, "crystals");
        if (crystals != null) {
            c.head("CRYSTALS");
            for (Map.Entry<String, JsonElement> e : crystals.entrySet()) {
                JsonObject cr = e.getValue().getAsJsonObject();
                c.row(title(e.getKey()), title(str(cr, "state")) + "  (" + (long) num(cr, "total_found") + " found)", str(cr, "state").equals("FOUND") ? 0xFF55FF55 : TrackerHud.MUTED);
            }
        }
        JsonObject glacite = obj(me(), "glacite_player_data");
        if (glacite != null) {
            c.head("GLACITE TUNNELS");
            c.row("Fossils donated", String.valueOf(arr(glacite, "fossils_donated").size()));
            c.row("Corpses looted", TrackerHud.fmt(Math.round(num(obj(glacite, "corpses_looted"), "lapis") + num(obj(glacite, "corpses_looted"), "umber")
                    + num(obj(glacite, "corpses_looted"), "tungsten") + num(obj(glacite, "corpses_looted"), "vanguard"))));
            c.row("Mineshafts entered", TrackerHud.fmt(Math.round(num(glacite, "mineshafts_entered"))));
        }
    }

    static final String[] TROPHY = {"sulphur_skitter", "obfuscated_fish_1", "steaming_hot_flounder", "gusher", "blobfish", "obfuscated_fish_2",
            "slugfish", "flyfish", "obfuscated_fish_3", "lava_horse", "mana_ray", "volcanic_stonefish", "vanille", "skeleton_fish", "moldfin",
            "soul_fish", "karate_fish", "golden_fish"};

    private void fishing(Ctx c) {
        JsonObject tf = obj(me(), "trophy_fish");
        JsonObject xp = obj(me(), "player_data", "experience");
        c.head("FISHING");
        c.bar("Fishing", level(num(xp, "SKILL_FISHING"), SKILL_XP, 50), 50, "");
        if (tf == null) {
            c.text("No trophy fish data.", TrackerHud.MUTED);
            return;
        }
        c.row("Trophy fish caught", TrackerHud.fmt(Math.round(num(tf, "total_caught"))), TrackerHud.GOLD);
        c.row("Trophy Hunter rewards", String.valueOf(arr(tf, "rewards").size()));
        c.head("TROPHY FISH      bronze  silver  gold  diamond");
        for (String f : TROPHY) {
            if (c.visible(10)) {
                c.g.text(font, title(f), c.x + 4, c.y, TrackerHud.LIGHT, false);
                String[] tiers = {"bronze", "silver", "gold", "diamond"};
                int[] colors = {0xFFCD7F32, 0xFFC0C0C0, 0xFFFFD700, 0xFF55FFFF};
                for (int i = 0; i < 4; i++) c.g.text(font, String.valueOf((long) num(tf, f + "_" + tiers[i])), c.x + 150 + i * 50, c.y, colors[i], false);
            }
            c.y += 11;
        }
    }

    // ---------------------------------------------------------------- crimson, rift, museum, bestiary, chocolate

    private void crimson(Ctx c) {
        JsonObject n = obj(me(), "nether_island_player_data");
        if (n == null) {
            c.text("No Crimson Isle data.", TrackerHud.MUTED);
            return;
        }
        c.head("CRIMSON ISLE");
        c.row("Faction", title(str(n, "selected_faction")), 0xFFFF5555);
        c.row("Mage reputation", TrackerHud.fmt(Math.round(num(n, "mages_reputation"))), 0xFFAA55FF);
        c.row("Barbarian reputation", TrackerHud.fmt(Math.round(num(n, "barbarians_reputation"))), 0xFFFF8040);
        JsonObject k = obj(n, "kuudra_completed_tiers");
        if (k != null) {
            c.head("KUUDRA");
            for (String t : new String[]{"none", "hot", "burning", "fiery", "infernal"})
                c.row(t.equals("none") ? "Basic" : title(t), TrackerHud.fmt(Math.round(num(k, t))));
        }
        JsonObject dojo = obj(n, "dojo");
        if (dojo != null) {
            c.head("DOJO");
            long total = 0;
            for (String t : new String[]{"mob_kb", "wall_jump", "archer", "sword_swap", "snake", "lock_head", "fireball"}) {
                long p = (long) num(dojo, "dojo_points_" + t);
                total += p;
                c.row(title(t), p + " points");
            }
            c.row("Total", total + " points", TrackerHud.GOLD);
        }
        JsonObject abi = obj(n, "abiphone");
        if (abi != null) c.row("Abiphone contacts", String.valueOf(arr(abi, "active_contacts").size()));
    }

    private void rift(Ctx c) {
        JsonObject r = obj(me(), "rift");
        c.head("THE RIFT");
        c.row("Motes", TrackerHud.fmt(Math.round(num(obj(me(), "currencies"), "motes_purse"))), 0xFFD58CFF);
        c.row("Lifetime motes", TrackerHud.fmt(Math.round(num(obj(me(), "player_stats", "rift"), "lifetime_motes_earned"))), 0xFFD58CFF);
        if (r == null) return;
        c.row("Enigma Souls", arr(obj(r, "enigma"), "found_souls").size() + " / 52");
        c.row("Timecharms", arr(obj(r, "gallery"), "secured_trophies").size() + " / 8");
        c.row("Montezuma pieces (cats)", arr(obj(r, "dead_cats"), "found_cats").size() + " / 9");
        c.row("Burger level", String.valueOf((long) num(obj(r, "castle"), "grubber_stacks")));
        c.row("Rift visits", TrackerHud.fmt(Math.round(num(obj(me(), "player_stats", "rift"), "visits"))));
    }

    private void museum(Ctx c) {
        String pid = pid();
        Object res = fetch("museum:" + pid, () -> Stalker.get("https://api.hypixel.net/v2/skyblock/museum?profile=" + pid, true));
        if (!(res instanceof JsonObject r)) {
            c.text(res == null ? "Loading..." : res.toString(), TrackerHud.MUTED);
            return;
        }
        JsonObject m = obj(r, "members", uuid);
        if (m == null) {
            c.text("Museum API is off or empty.", TrackerHud.MUTED);
            return;
        }
        c.head("MUSEUM");
        c.row("Value", TrackerHud.fmt(Math.round(num(m, "value"))), TrackerHud.GOLD);
        JsonObject items = obj(m, "items");
        c.row("Items donated", String.valueOf(items == null ? 0 : items.size()));
        c.row("Special items", String.valueOf(arr(m, "special").size()));
        c.row("Appraisal used", m.has("appraisal") && m.get("appraisal").getAsBoolean() ? "Yes" : "No");
        if (items != null) {
            c.head("DONATED");
            List<String> ids = new ArrayList<>(items.keySet());
            java.util.Collections.sort(ids);
            for (String id : ids) {
                DropPrices.ItemInfo info = PvItems.info(id);
                c.text(info == null ? title(id) : info.name(), TrackerHud.LIGHT);
            }
        }
    }

    private void bestiary(Ctx c) {
        JsonObject b = obj(me(), "bestiary");
        JsonObject killsObj = obj(b, "kills");
        if (killsObj == null) {
            c.text("No bestiary data.", TrackerHud.MUTED);
            return;
        }
        Map<String, Double> kills = new HashMap<>();
        double total = 0;
        for (Map.Entry<String, JsonElement> e : killsObj.entrySet()) {
            if (!e.getValue().isJsonPrimitive() || !e.getValue().getAsJsonPrimitive().isNumber()) continue; // e.g. last_killed_mob
            double n = e.getValue().getAsDouble();
            total += n;
            kills.put(e.getKey(), n);
        }
        Object data = fetch("bestiaryjson", () -> Stalker.get(
                "https://raw.githubusercontent.com/NotEnoughUpdates/NotEnoughUpdates-REPO/master/constants/bestiary.json", false));
        c.head("BESTIARY");
        c.row("Total kills", TrackerHud.fmt(Math.round(total)), TrackerHud.GOLD);
        c.row("Milestone", String.valueOf((long) num(obj(b, "milestone"), "last_claimed_milestone")));
        if (!(data instanceof JsonObject root)) {
            c.text(data == null ? "Loading bestiary families..." : "Could not load the bestiary list, showing raw kills.", TrackerHud.MUTED);
            if (data != null) rawBestiary(c, kills);
            return;
        }
        JsonObject brackets = obj(root, "brackets");
        int allTiers = 0, allMax = 0;
        List<Object[]> islands = new ArrayList<>(); // {name, families list of Object[]{name, kills, tier, max, into, next}, tiers, max}
        for (Map.Entry<String, JsonElement> isl : root.entrySet()) {
            if (isl.getKey().equals("brackets") || !isl.getValue().isJsonObject()) continue;
            JsonObject io = isl.getValue().getAsJsonObject();
            List<JsonObject> fams = new ArrayList<>();
            if (io.has("mobs") && io.get("mobs").isJsonArray()) {
                for (JsonElement m : io.getAsJsonArray("mobs")) if (m.isJsonObject()) fams.add(m.getAsJsonObject());
            } else {
                for (Map.Entry<String, JsonElement> sub : io.entrySet())
                    if (sub.getValue().isJsonObject() && sub.getValue().getAsJsonObject().has("mobs"))
                        for (JsonElement m : sub.getValue().getAsJsonObject().getAsJsonArray("mobs")) if (m.isJsonObject()) fams.add(m.getAsJsonObject());
            }
            if (fams.isEmpty()) continue;
            List<Object[]> rows = new ArrayList<>();
            int tiers = 0, maxT = 0;
            for (JsonObject f : fams) {
                double k = 0;
                for (JsonElement id : arr(f, "mobs")) k += kills.getOrDefault(id.getAsString(), 0.0);
                JsonArray ladder = arr(brackets, String.valueOf((int) Math.max(1, num(f, "bracket"))));
                double cap = num(f, "cap");
                int tMax = 0;
                for (int t = 0; t < ladder.size(); t++) if (cap <= 0 || ladder.get(t).getAsDouble() <= cap) tMax = t + 1;
                double tk = cap > 0 ? Math.min(k, cap) : k;
                int tier = 0;
                for (int t = 0; t < tMax; t++) if (tk >= ladder.get(t).getAsDouble()) tier = t + 1; else break;
                double prev = tier > 0 ? ladder.get(tier - 1).getAsDouble() : 0;
                double next = tier < tMax ? ladder.get(tier).getAsDouble() : 0;
                rows.add(new Object[]{str(f, "name").replaceAll("\u00a7.", ""), k, tier, tMax, tk - prev, next - prev});
                tiers += tier;
                maxT += tMax;
            }
            allTiers += tiers;
            allMax += maxT;
            islands.add(new Object[]{str(io, "name").replaceAll("\u00a7.", ""), rows, tiers, maxT});
        }
        c.row("Bestiary level", String.format(Locale.ROOT, "%.1f", allTiers / 10.0) + "  (" + allTiers + " / " + allMax + " tiers)", Theme.accent());
        for (Object[] isl : islands) {
            c.head(((String) isl[0]).toUpperCase(Locale.ROOT) + "  (" + isl[2] + " / " + isl[3] + ")");
            @SuppressWarnings("unchecked") List<Object[]> rows = (List<Object[]>) isl[1];
            for (Object[] r : rows) {
                int tier = (int) r[2], tMax = (int) r[3];
                double into = (double) r[4], need = (double) r[5];
                boolean maxed = tMax > 0 && tier >= tMax;
                String right = TrackerHud.fmt(Math.round((double) r[1])) + " kills" + (maxed ? "" : "  \u00b7  " + big(into) + "/" + big(need));
                c.progress((String) r[0] + "  " + (maxed ? "\u00a76" : "\u00a77") + "Tier " + tier + "/" + tMax, maxed ? 1 : need > 0 ? into / need : 0, right, maxed);
            }
        }
    }

    private void rawBestiary(Ctx c, Map<String, Double> kills) {
        List<Map.Entry<String, Double>> list = new ArrayList<>(kills.entrySet());
        list.sort((a, x) -> Double.compare(x.getValue(), a.getValue()));
        c.head("KILLS PER MOB");
        for (Map.Entry<String, Double> e : list) {
            String k = e.getKey();
            String lvl = k.replaceAll(".*_(\\d+)$", "$1");
            String mob = title(k.replaceAll("_\\d+$", ""));
            c.row(mob + (lvl.equals(k) ? "" : "  (Lv " + lvl + ")"), TrackerHud.fmt(Math.round(e.getValue())), TrackerHud.LIGHT);
        }
    }

    private void chocolate(Ctx c) {
        JsonObject e = obj(me(), "events", "easter");
        if (e == null) {
            c.text("No Chocolate Factory yet.", TrackerHud.MUTED);
            return;
        }
        c.head("CHOCOLATE FACTORY");
        c.row("Chocolate", TrackerHud.fmt(Math.round(num(e, "chocolate"))), 0xFFC08040);
        c.row("Total chocolate", TrackerHud.fmt(Math.round(num(e, "total_chocolate"))), 0xFFC08040);
        c.row("Since prestige", TrackerHud.fmt(Math.round(num(e, "chocolate_since_prestige"))));
        c.row("Prestige level", String.valueOf((long) Math.max(1, num(e, "chocolate_level"))), TrackerHud.GOLD);
        c.row("Click upgrades", String.valueOf((long) num(e, "click_upgrades")));
        c.row("Time Tower level", String.valueOf((long) num(obj(e, "time_tower"), "level")));
        c.row("Rabbit Barn capacity", String.valueOf((long) num(e, "rabbit_barn_capacity_level")));
        JsonObject rabbits = obj(e, "rabbits");
        if (rabbits != null) {
            int unique = 0;
            long dupes = 0;
            for (Map.Entry<String, JsonElement> r : rabbits.entrySet()) {
                if (!r.getValue().isJsonPrimitive() || !r.getValue().getAsJsonPrimitive().isNumber()) continue;
                unique++;
                dupes += Math.max(0, r.getValue().getAsLong() - 1);
            }
            c.row("Rabbits found", unique + "  (" + dupes + " duplicates)");
        }
        JsonObject emp = obj(e, "employees");
        if (emp != null) {
            c.head("EMPLOYEES");
            for (Map.Entry<String, JsonElement> r : emp.entrySet()) c.row(title(r.getKey().replace("rabbit_", "")), "Level " + r.getValue().getAsInt());
        }
    }

    // ---------------------------------------------------------------- bingo, auctions, rankings

    private void bingo(Ctx c) {
        Object res = fetch("bingo:" + uuid, () -> Stalker.get("https://api.hypixel.net/v2/skyblock/bingo?uuid=" + uuid, true));
        if (!(res instanceof JsonObject r)) {
            c.text(res == null ? "Loading..." : res.toString().contains("not found") ? "Never played Bingo." : res.toString(), TrackerHud.MUTED);
            return;
        }
        JsonArray events = arr(r, "events");
        long points = 0;
        for (JsonElement e : events) points += (long) num(e.getAsJsonObject(), "points");
        c.head("BINGO");
        c.row("Events played", String.valueOf(events.size()));
        c.row("Total points", TrackerHud.fmt(points), TrackerHud.GOLD);
        for (int i = events.size() - 1; i >= 0; i--) {
            JsonObject e = events.get(i).getAsJsonObject();
            c.row("Event #" + (long) num(e, "key"), (long) num(e, "points") + " points, " + arr(e, "completed_goals").size() + " goals", TrackerHud.LIGHT);
        }
    }

    private void auctions(Ctx c) {
        Object res = fetch("auctions:" + uuid, () -> Stalker.get("https://api.hypixel.net/v2/skyblock/auction?player=" + uuid, true));
        if (!(res instanceof JsonObject r)) {
            c.text(res == null ? "Loading..." : res.toString(), TrackerHud.MUTED);
            return;
        }
        JsonArray list = arr(r, "auctions");
        long now = System.currentTimeMillis();
        int active = 0;
        double value = 0;
        List<JsonObject> show = new ArrayList<>();
        for (JsonElement e : list) {
            JsonObject a = e.getAsJsonObject();
            if (a.has("claimed") && a.get("claimed").getAsBoolean()) continue;
            show.add(a);
            if (num(a, "end") > now) active++;
            value += Math.max(num(a, "highest_bid_amount"), num(a, "starting_bid"));
        }
        c.head("AUCTIONS");
        c.row("Active", String.valueOf(active));
        c.row("Value of all listed", TrackerHud.fmt(Math.round(value)), TrackerHud.GOLD);
        for (JsonObject a : show) {
            boolean bin = a.has("bin") && a.get("bin").getAsBoolean();
            boolean ended = num(a, "end") <= now;
            double price = Math.max(num(a, "highest_bid_amount"), num(a, "starting_bid"));
            long left = (long) ((num(a, "end") - now) / 60000);
            String right = (bin ? "BIN " : "Bid ") + big(price) + (ended ? "  ended" : "  " + (left / 60) + "h " + (left % 60) + "m");
            if (c.visible(10)) {
                c.g.text(font, font.plainSubstrByWidth(str(a, "item_name"), c.w - 150), c.x + 4, c.y, tierColor(str(a, "tier")), false);
                TrackerHud.right(c.g, font, right, c.x + c.w - 2, c.y, ended ? 0xFF55FF55 : TrackerHud.LIGHT);
            }
            c.y += 11;
        }
    }

    private static int rankColor(int rank) {
        return rank == 1 ? 0xFF55FFFF : rank == 2 ? 0xFFFFAA00 : rank == 3 ? 0xFFFF55FF : rank <= 1000 ? 0xFFFFFFFF : 0xFFAAAAAA;
    }

    private void rankings(Ctx c) {
        String pid = pid();
        Object ranks = fetch("eliteranks:" + uuid + ":" + pid, () -> PvApi.eliteProfileRanks(uuid, pid));
        if (ranks instanceof List<?> l) {
            if (l.isEmpty()) {
                c.head("LEADERBOARDS");
                c.text("Not ranked on any Elite leaderboard yet.", TrackerHud.MUTED);
            } else {
                String best = ((String[]) l.get(0))[1], worst = ((String[]) l.get(l.size() - 1))[1];
                c.head("LEADERBOARDS  (" + l.size() + " placements, #" + best + " to #" + worst + ")");
                for (Object o : l) {
                    String[] r = (String[]) o;
                    int rank = Integer.parseInt(r[1]);
                    double amount = Double.parseDouble(r[2]);
                    if (c.visible(10)) {
                        String rk = "#" + TrackerHud.fmt(rank);
                        c.g.text(font, rk, c.x + 4, c.y, rankColor(rank), true);
                        String label = r[0] + (r[3].isEmpty() ? "" : "  \u00a78\u00b7 " + r[3]);
                        String val = r[4].equals("1") && Math.abs(amount) < 1000 ? String.format(Locale.ROOT, "%.2f", amount) : big(amount);
                        int lx = c.x + 4 + 52;
                        c.g.text(font, font.plainSubstrByWidth(label, c.w - 60 - font.width(val) - 10), lx, c.y, 0xFFE0E0E0, false);
                        TrackerHud.right(c.g, font, val, c.x + c.w - 2, c.y, TrackerHud.GOLD);
                        if (c.mx >= c.x && c.mx < c.x + c.w && c.my >= c.y - 1 && c.my < c.y + 10 && c.my >= c.top && c.my <= c.bottom)
                            tip("\u00a7f" + r[0], "\u00a77Rank: " + (rank <= 3 ? "\u00a7b" : "\u00a7f") + "#" + TrackerHud.fmt(rank),
                                    "\u00a77Amount: \u00a76" + (r[4].equals("1") ? String.format(Locale.ROOT, "%,.2f", amount) : TrackerHud.fmt(Math.round(amount))),
                                    r[3].isEmpty() ? "\u00a78All time" : "\u00a78" + r[3]);
                    }
                    c.y += 12;
                }
            }
        } else {
            c.head("LEADERBOARDS");
            c.text(ranks == null ? "Loading Elite rankings..." : ranks.toString(), TrackerHud.MUTED);
        }
        Object w = fetch("eliteweight:" + uuid, () -> PvApi.eliteWeight(uuid));
        c.head("FARMING WEIGHT (Elite)");
        if (w instanceof JsonObject o) {
            JsonObject sel = null;
            for (JsonElement e : arr(o, "profiles")) {
                JsonObject p = e.getAsJsonObject();
                if (str(p, "profileId").replace("-", "").equals(pid.replace("-", ""))) sel = p;
            }
            if (sel == null && arr(o, "profiles").size() > 0) sel = arr(o, "profiles").get(0).getAsJsonObject();
            if (sel != null) {
                c.row("Total weight", String.format(Locale.ROOT, "%,.2f", num(sel, "totalWeight")), TrackerHud.GOLD);
                JsonObject crops = obj(sel, "cropWeight");
                if (crops != null) for (Map.Entry<String, JsonElement> e : crops.entrySet())
                    c.row("  " + e.getKey(), String.format(Locale.ROOT, "%,.2f", e.getValue().getAsDouble()), TrackerHud.LIGHT);
            } else c.text("Elite has no weight for this player yet.", TrackerHud.MUTED);
        } else c.text(w == null ? "Loading..." : w.toString(), TrackerHud.MUTED);
        c.text("Leaderboard data from eliteskyblock.com", TrackerHud.MUTED);
    }
}
