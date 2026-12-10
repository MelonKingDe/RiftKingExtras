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
    static final String[] INV = {"Inventory", "Armor", "Equipment", "Ender Chest", "Backpacks", "Wardrobe", "Vault", "Accessory Bag",
            "Fishing Bag", "Quiver", "Potion Bag", "Sacks"};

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
    static final String[][] SKILLS = {{"FARMING", "Farming", "60"}, {"MINING", "Mining", "60"}, {"COMBAT", "Combat", "60"},
            {"FORAGING", "Foraging", "54"}, {"FISHING", "Fishing", "50"}, {"ENCHANTING", "Enchanting", "60"}, {"ALCHEMY", "Alchemy", "50"},
            {"TAMING", "Taming", "60"}, {"CARPENTRY", "Carpentry", "50"}, {"RUNECRAFTING", "Runecrafting", "25"}, {"SOCIAL", "Social", "25"}};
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

    @Override
    protected void init() {
        int[] f = frame();
        search = new EditBox(this.font, f[0] + f[2] - 118, f[1] + 7, 108, 14, Component.literal("Search player"));
        search.setHint(Component.literal("Search player..."));
        search.setMaxLength(16);
        addRenderableWidget(search);
        filter = new EditBox(this.font, f[0] + f[2] - 118, f[1] + 7, 108, 14, Component.literal("Filter items"));
        filter.setHint(Component.literal("Filter items..."));
        filter.visible = false;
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

    private int[] frame() {
        int pw = Math.min(this.width - 16, 620), ph = Math.min(this.height - 16, 390);
        return new int[]{(this.width - pw) / 2, (this.height - ph) / 2, pw, ph};
    }

    /** Running layout inside the content area. */
    private final class Ctx {
        final GuiGraphicsExtractor g;
        final int x, w, mx, my, top, bottom;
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
            if (visible(12)) {
                g.text(font, t, x, y, Theme.accent(), false);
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
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        super.extractBackground(g, mx, my, delta);
        tooltip = null;
        clicks.clear();
        clickAreas.clear();
        int[] f = frame();
        int px = f[0], py = f[1], pw = f[2], ph = f[3];
        int accent = Theme.accent();
        Font font = this.font;
        ClientSettingsScreen.fillRound(g, px, py, px + pw, py + ph, 8, 0xD805080A);
        ClientSettingsScreen.outlineRound(g, px, py, px + pw, py + ph, 8, 0x40FFFFFF);
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(px + 10, py + 9);
        pose.scale(1.3f, 1.3f);
        g.text(font, name, 0, 0, 0xFFFFFFFF, true);
        pose.popMatrix();
        boolean inv = tab == 1;
        if (search != null) search.visible = !inv;
        if (filter != null) filter.visible = inv;
        // sidebar
        int sx = px + 6, sy = py + 30;
        for (int i = 0; i < TABS.length; i++) {
            int ty = sy + i * 15;
            boolean sel = i == tab, hv = mx >= sx && mx < sx + 82 && my >= ty && my < ty + 14;
            if (sel || hv) ClientSettingsScreen.fillRound(g, sx, ty, sx + 82, ty + 13, 4, sel ? RkeColors.withAlpha(accent, 0x60) : 0x18FFFFFF);
            g.text(font, TABS[i], sx + 6, ty + 3, sel ? 0xFFFFFFFF : 0xFFB8C0C6, false);
        }
        // recent searches under the tabs
        int ry = sy + TABS.length * 15 + 6;
        if (ry + 20 < py + ph) {
            g.text(font, "Recent", sx + 2, ry, TrackerHud.MUTED, false);
            ry += 11;
            for (String h : FunConfig.c.pvHistory) {
                if (ry + 10 > py + ph - 4) break;
                if (h.equalsIgnoreCase(name)) continue;
                boolean hv = mx >= sx && mx < sx + 82 && my >= ry - 1 && my < ry + 9;
                g.text(font, font.plainSubstrByWidth(h, 80), sx + 4, ry, hv ? 0xFFFFFFFF : 0xFF8A949B, false);
                final String target = h;
                clickAreas.add(new int[]{sx, ry - 1, 82, 10});
                clicks.add(() -> this.minecraft.gui.setScreen(new ProfileViewerScreen(parent, target, tab)));
                ry += 10;
            }
        }
        g.fill(px + 92, py + 28, px + 93, py + ph - 6, 0x20FFFFFF);
        if (!status.isEmpty()) {
            g.text(font, status, px + 100, py + 40, 0xFF8A949B, false);
            return;
        }
        // profile chips
        List<JsonObject> ps = profiles;
        int tx = px + 14 + Math.round(font.width(name) * 1.3f) + 10;
        for (int i = 0; i < ps.size(); i++) {
            JsonObject p = ps.get(i);
            String cute = p.has("cute_name") ? p.get("cute_name").getAsString() : "Profile " + (i + 1);
            String mode = str(p, "game_mode");
            if (!mode.isEmpty()) cute += mode.equals("ironman") ? " ♲" : mode.equals("bingo") ? " Ⓑ" : mode.equals("island") ? " ☀" : "";
            int w = font.width(cute) + 10;
            if (tx + w > px + pw - 124) break;
            ClientSettingsScreen.fillRound(g, tx, py + 8, tx + w, py + 21, 4, i == selected ? RkeColors.withAlpha(accent, 0x70) : 0x20FFFFFF);
            g.text(font, cute, tx + 5, py + 11, i == selected ? 0xFFFFFFFF : 0xFFB8C0C6, false);
            final int idx = i;
            clickAreas.add(new int[]{tx, py + 8, w, 13});
            clicks.add(() -> selected = idx);
            tx += w + 4;
        }
        if (me() == null) {
            g.text(font, "No data for this profile.", px + 100, py + 40, 0xFF8A949B, false);
            return;
        }
        // content
        int cx = px + 100, top = py + 30, bottom = py + ph - 6, cw = pw - 108;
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
            int by = top + (int) ((bottom - top - bh) * (scroll[tab] / (double) maxScroll));
            g.fill(px + pw - 5, by, px + pw - 3, by + bh, 0x60FFFFFF);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float d) {
        super.extractRenderState(g, mx, my, d);
        if (tooltip != null) g.setComponentTooltipForNextFrame(this.font, tooltip, tipX, tipY);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll[tab] = Math.max(0, scroll[tab] - (int) Math.round(dy * 24));
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        int[] f = frame();
        int sx = f[0] + 6, sy = f[1] + 30;
        for (int i = 0; i < TABS.length; i++) {
            int ty = sy + i * 15;
            if (event.x() >= sx && event.x() < sx + 82 && event.y() >= ty && event.y() < ty + 14) {
                tab = i;
                return true;
            }
        }
        for (int i = 0; i < clickAreas.size(); i++) {
            int[] a = clickAreas.get(i);
            if (event.x() >= a[0] && event.x() < a[0] + a[2] && event.y() >= a[1] && event.y() < a[1] + a[3]) {
                clicks.get(i).run();
                return true;
            }
        }
        return false;
    }

    // ================================================================== pages

    private double skillAverage(JsonObject me) {
        JsonObject xp = obj(me, "player_data", "experience");
        double avg = 0;
        int n = 0;
        for (String[] s : SKILLS) {
            if (s[0].equals("CARPENTRY") || s[0].equals("RUNECRAFTING") || s[0].equals("SOCIAL")) continue;
            avg += Math.floor(level(num(xp, "SKILL_" + s[0]), SKILL_XP, Integer.parseInt(s[2])));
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

    private void overview(Ctx c) {
        JsonObject profile = profile(), me = me();
        double sbLevel = num(obj(me, "leveling"), "experience") / 100.0;
        JsonObject cur = obj(me, "currencies");
        c.head("PROFILE");
        c.row("SkyBlock level", String.format(Locale.ROOT, "%.0f", Math.floor(sbLevel)), TrackerHud.GOLD);
        String mode = str(profile, "game_mode");
        c.row("Game mode", mode.isEmpty() ? "Classic" : title(mode));
        double firstJoin = num(obj(me, "profile"), "first_join");
        if (firstJoin > 0) c.row("First joined", DateTimeFormatter.ofPattern("dd MMM yyyy").format(Instant.ofEpochMilli((long) firstJoin).atZone(ZoneId.systemDefault())));
        c.row("Purse", TrackerHud.fmt(Math.round(num(cur, "coin_purse"))), TrackerHud.GOLD);
        double bank = num(obj(profile, "banking"), "balance");
        c.row("Bank", bank > 0 ? TrackerHud.fmt(Math.round(bank)) : "API off", TrackerHud.GOLD);
        c.row("Motes", TrackerHud.fmt(Math.round(num(cur, "motes_purse"))), 0xFFD58CFF);
        c.row("Fairy Souls", String.valueOf((long) num(obj(me, "fairy_soul"), "total_collected")));
        c.row("Magical Power", String.valueOf((long) num(obj(me, "accessory_bag_storage"), "highest_magical_power")), 0xFF55FFFF);
        c.row("Skill average", String.format(Locale.ROOT, "%.2f", skillAverage(me)));
        double cata = level(num(obj(me, "dungeons", "dungeon_types", "catacombs"), "experience"), CATA_XP, 50);
        c.row("Catacombs", String.format(Locale.ROOT, "%.2f", cata));
        int slayerTotal = 0;
        for (String[] s : SLAYERS) slayerTotal += slayerLevel(num(obj(me, "slayer", "slayer_bosses", s[0]), "xp"), slayerTable(s[0]));
        c.row("Slayer levels (total)", String.valueOf(slayerTotal));
        c.row("Senither weight (approx.)", String.format(Locale.ROOT, "%,.0f", Weight.senither(me)), 0xFF55FFFF);
        String pet = "";
        for (JsonElement e : arr(obj(me, "pets_data"), "pets")) {
            JsonObject p = e.getAsJsonObject();
            if (p.has("active") && p.get("active").getAsBoolean()) pet = title(str(p, "tier")) + " " + title(str(p, "type"));
        }
        c.row("Active pet", pet.isEmpty() ? "-" : pet);
        // co-op
        JsonObject members = obj(profile, "members");
        if (members != null && members.size() > 1) {
            c.head("CO-OP MEMBERS (" + members.size() + ")");
            for (String m : members.keySet()) {
                if (m.equals(uuid)) continue;
                String n = nameOf(m);
                boolean left = obj(members, m, "profile") != null && obj(members, m, "profile").has("deletion_notice");
                c.link(n + (left ? " (left)" : ""), () -> this.minecraft.gui.setScreen(new ProfileViewerScreen(parent, n, tab)));
            }
        }
        // networth
        int idx = Math.min(selected, profiles.size() - 1);
        if (worthAsked.add(idx)) {
            JsonObject p = profile;
            Thread t = new Thread(() -> {
                try {
                    worth.put(idx, Networth.compute(me, p));
                    Thread.sleep(4000);
                    worth.put(idx, Networth.compute(me, p));
                } catch (Exception ignored) {
                }
            }, "MelonClient networth");
            t.setDaemon(true);
            t.start();
        }
        c.head("NETWORTH");
        Map<String, Double> nw = worth.get(idx);
        if (nw == null) c.text("Counting...", TrackerHud.MUTED);
        else {
            double sum = 0;
            for (double v : nw.values()) sum += v;
            c.row("Total (approx.)", TrackerHud.fmt(Math.round(sum)), TrackerHud.GOLD);
            double liquid = num(cur, "coin_purse") + bank;
            c.row("Without purse and bank", TrackerHud.fmt(Math.round(sum - liquid)), TrackerHud.LIGHT);
            for (Map.Entry<String, Double> e : nw.entrySet()) if (e.getValue() > 0) c.row("  " + e.getKey(), TrackerHud.fmt(Math.round(e.getValue())), TrackerHud.LIGHT);
        }
        c.text("Click a tab on the left for more. /pv <name> <page> opens a page directly.", TrackerHud.MUTED);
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

    private void inventory(Ctx c) {
        JsonObject inv = obj(me(), "inventory");
        if (inv == null) {
            c.text("Inventory API is off for this player.", TrackerHud.MUTED);
            return;
        }
        String q = filter == null ? "" : filter.getValue().trim().toLowerCase(Locale.ROOT);
        // sub tabs
        int x = c.x;
        int y = c.y;
        for (int i = 0; i < INV.length; i++) {
            int w = font.width(INV[i]) + 8;
            if (x + w > c.x + c.w) {
                x = c.x;
                y += 14;
            }
            boolean sel = i == invTab;
            ClientSettingsScreen.fillRound(c.g, x, y, x + w, y + 12, 3, sel ? RkeColors.withAlpha(Theme.accent(), 0x70) : 0x20FFFFFF);
            c.g.text(font, INV[i], x + 4, y + 2, sel ? 0xFFFFFFFF : 0xFFB8C0C6, false);
            final int idx = i;
            clickAreas.add(new int[]{x, y, w, 12});
            clicks.add(() -> invTab = idx);
            x += w + 3;
        }
        c.y = y + 18;
        JsonObject bags = obj(inv, "bag_contents");
        switch (invTab) {
            case 0 -> {
                List<PvItems.Item> all = items("inv", data(inv, "inv_contents"));
                if (all.size() >= 36) {
                    List<PvItems.Item> grid = new ArrayList<>(all.subList(9, 36));
                    c.grid(grid, 9, q);
                    c.y += 2;
                    c.grid(new ArrayList<>(all.subList(0, 9)), 9, q);
                } else c.grid(all, 9, q);
            }
            case 1 -> {
                List<PvItems.Item> a = new ArrayList<>(items("armor", data(inv, "inv_armor")));
                java.util.Collections.reverse(a);
                c.grid(a, 1, q);
            }
            case 2 -> c.grid(items("equip", data(inv, "equipment_contents")), 1, q);
            case 3 -> {
                List<PvItems.Item> ec = items("ender", data(inv, "ender_chest_contents"));
                for (int p = 0; p * 45 < ec.size(); p++) {
                    c.head("PAGE " + (p + 1));
                    c.grid(ec.subList(p * 45, Math.min(ec.size(), p * 45 + 45)), 9, q);
                }
            }
            case 4 -> {
                JsonObject bp = obj(inv, "backpack_contents");
                if (bp == null || bp.isEmpty()) c.text("No backpacks.", TrackerHud.MUTED);
                else {
                    List<String> keys = new ArrayList<>(bp.keySet());
                    keys.sort(Comparator.comparingInt(Integer::parseInt));
                    for (String k : keys) {
                        c.head("BACKPACK " + (Integer.parseInt(k) + 1));
                        c.grid(items("bp" + k, data(bp, k)), 9, q);
                    }
                }
            }
            case 5 -> {
                List<PvItems.Item> w = items("wardrobe", data(inv, "wardrobe_contents"));
                for (int p = 0; p * 36 < w.size(); p++) {
                    c.head("PAGE " + (p + 1));
                    c.grid(w.subList(p * 36, Math.min(w.size(), p * 36 + 36)), 9, q);
                }
            }
            case 6 -> c.grid(items("vault", data(inv, "personal_vault_contents")), 9, q);
            case 7 -> c.grid(items("talis", data(bags, "talisman_bag")), 9, q);
            case 8 -> c.grid(items("fish", data(bags, "fishing_bag")), 9, q);
            case 9 -> c.grid(items("quiver", data(bags, "quiver")), 9, q);
            case 10 -> c.grid(items("potion", data(bags, "potion_bag")), 9, q);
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
        if (invTab < 11) {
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

    static double petLevel(String tier, double exp, String type) {
        int offset = switch (tier) {
            case "UNCOMMON" -> 6;
            case "RARE" -> 11;
            case "EPIC" -> 16;
            case "LEGENDARY", "MYTHIC" -> 20;
            default -> 0;
        };
        int max = type.equals("GOLDEN_DRAGON") ? 200 : 100;
        int lvl = 1;
        double rest = exp;
        for (int i = offset; i < PET_XP.length && lvl < max; i++) {
            if (rest < PET_XP[i]) return lvl + rest / PET_XP[i];
            rest -= PET_XP[i];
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
                TrackerHud.right(c.g, font, right, c.x + c.w - 2, c.y, lv >= 100 ? TrackerHud.GOLD : TrackerHud.LIGHT);
            }
            c.y += 11;
        }
    }

    // ---------------------------------------------------------------- skills, slayers, dungeons

    private void skills(Ctx c) {
        JsonObject xp = obj(me(), "player_data", "experience");
        c.head("SKILLS  (average " + String.format(Locale.ROOT, "%.2f", skillAverage(me())) + ")");
        if (xp == null) c.text("Skills API is off for this player.", TrackerHud.MUTED);
        for (String[] s : SKILLS) {
            double total = num(xp, "SKILL_" + s[0]);
            int cap = Integer.parseInt(s[2]);
            double lv = level(total, SKILL_XP, cap);
            String right;
            if (lv >= cap) right = TrackerHud.fmt(Math.round(total)) + " XP";
            else {
                double next = xpFor((int) lv + 1, SKILL_XP) - total;
                right = big(next) + " to " + ((int) lv + 1) + ",  " + big(xpFor(cap, SKILL_XP) - total) + " to " + cap;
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

    private void collections(Ctx c) {
        JsonObject col = obj(me(), "collection");
        if (col == null) {
            c.text("Collections API is off for this player.", TrackerHud.MUTED);
            return;
        }
        Object res = fetch("collections", () -> Stalker.get("https://api.hypixel.net/v2/resources/skyblock/collections", false));
        if (!(res instanceof JsonObject r)) {
            c.text(res == null ? "Loading..." : res.toString(), TrackerHud.MUTED);
            return;
        }
        JsonObject cats = obj(r, "collections");
        int maxed = 0, totalItems = 0;
        for (String cat : cats.keySet()) {
            JsonObject items = obj(cats, cat, "items");
            if (items == null) continue;
            c.head(title(str(obj(cats, cat), "name")));
            for (String id : items.keySet()) {
                JsonObject info = obj(items, id);
                double have = num(col, id);
                int maxTiers = (int) num(info, "maxTiers");
                int tier = 0;
                double nextReq = 0;
                for (JsonElement t : arr(info, "tiers")) {
                    double req = num(t.getAsJsonObject(), "amountRequired");
                    if (have >= req) tier = (int) num(t.getAsJsonObject(), "tier");
                    else if (nextReq == 0) nextReq = req;
                }
                totalItems++;
                if (tier >= maxTiers && maxTiers > 0) maxed++;
                String right = TrackerHud.fmt(Math.round(have)) + (nextReq > 0 ? " / " + big(nextReq) : "");
                c.row(str(info, "name") + "  " + tier + "/" + maxTiers, right, tier >= maxTiers ? TrackerHud.GOLD : TrackerHud.LIGHT);
            }
        }
        c.head("SUMMARY");
        c.row("Maxed collections", maxed + " / " + totalItems, TrackerHud.GOLD);
    }

    private void minions(Ctx c) {
        Map<String, Integer> best = new java.util.TreeMap<>();
        int crafted = 0;
        JsonObject members = obj(profile(), "members");
        for (String m : members.keySet()) {
            for (JsonElement e : arr(obj(members, m, "player_data"), "crafted_generators")) {
                String s = e.getAsString();
                int us = s.lastIndexOf('_');
                if (us < 0) continue;
                try {
                    String type = s.substring(0, us);
                    int tier = Integer.parseInt(s.substring(us + 1));
                    crafted++;
                    best.merge(type, tier, Math::max);
                } catch (NumberFormatException ignored) {
                }
            }
        }
        int slots = 5;
        for (int i = 0; i < MINION_SLOTS.length; i++) if (crafted >= MINION_SLOTS[i]) slots = 5 + i;
        int nextAt = 0;
        for (int t : MINION_SLOTS) if (t > crafted) {
            nextAt = t;
            break;
        }
        c.head("MINIONS (whole co-op)");
        c.row("Unique minion tiers crafted", String.valueOf(crafted), TrackerHud.GOLD);
        c.row("Minion slots (from crafting)", slots + (nextAt > 0 ? "  -  " + (nextAt - crafted) + " more for the next" : ""));
        c.row("Minion types", String.valueOf(best.size()));
        for (Map.Entry<String, Integer> e : best.entrySet())
            c.row(title(e.getKey()), "Tier " + e.getValue(), e.getValue() >= 11 ? TrackerHud.GOLD : TrackerHud.LIGHT);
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
        double xp = num(core, "experience");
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
        JsonObject kills = obj(b, "kills");
        if (kills == null) {
            c.text("No bestiary data.", TrackerHud.MUTED);
            return;
        }
        List<Map.Entry<String, Double>> list = new ArrayList<>();
        double total = 0;
        for (Map.Entry<String, JsonElement> e : kills.entrySet()) {
            if (!e.getValue().isJsonPrimitive()) continue;
            double n = e.getValue().getAsDouble();
            total += n;
            list.add(Map.entry(e.getKey(), n));
        }
        list.sort((a, x) -> Double.compare(x.getValue(), a.getValue()));
        c.head("BESTIARY");
        c.row("Total kills", TrackerHud.fmt(Math.round(total)), TrackerHud.GOLD);
        c.row("Different mobs", String.valueOf(list.size()));
        c.row("Milestone", String.valueOf((long) num(obj(b, "milestone"), "last_claimed_milestone")));
        String q = "";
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

    private void rankings(Ctx c) {
        Object w = fetch("eliteweight:" + uuid, () -> PvApi.eliteWeight(uuid));
        c.head("FARMING WEIGHT (Elite)");
        if (w instanceof JsonObject o) {
            JsonObject sel = null;
            for (JsonElement e : arr(o, "profiles")) {
                JsonObject p = e.getAsJsonObject();
                if (str(p, "profileId").replace("-", "").equals(pid().replace("-", ""))) sel = p;
            }
            if (sel == null && arr(o, "profiles").size() > 0) sel = arr(o, "profiles").get(0).getAsJsonObject();
            if (sel != null) {
                c.row("Total weight", String.format(Locale.ROOT, "%,.2f", num(sel, "totalWeight")), TrackerHud.GOLD);
                JsonObject crops = obj(sel, "cropWeight");
                if (crops != null) for (Map.Entry<String, JsonElement> e : crops.entrySet())
                    c.row("  " + e.getKey(), String.format(Locale.ROOT, "%,.2f", e.getValue().getAsDouble()), TrackerHud.LIGHT);
            } else c.text("Elite has no weight for this player yet.", TrackerHud.MUTED);
        } else c.text(w == null ? "Loading..." : w.toString(), TrackerHud.MUTED);
        c.head("LEADERBOARD RANKS (Elite)");
        Object ranks = fetch("eliteranks:" + uuid, () -> PvApi.eliteRanks(uuid, name));
        if (ranks instanceof List<?> l) {
            if (l.isEmpty()) c.text("Not on any of the big leaderboards.", TrackerHud.MUTED);
            for (Object o : l) {
                String[] s = (String[]) o;
                c.row(s[0], "#" + s[1] + "   (" + s[2] + ")", Integer.parseInt(s[1]) <= 100 ? TrackerHud.GOLD : 0xFFFFFFFF);
            }
        } else c.text(ranks == null ? "Loading the ranks (this takes a moment)..." : ranks.toString(), TrackerHud.MUTED);
    }
}
