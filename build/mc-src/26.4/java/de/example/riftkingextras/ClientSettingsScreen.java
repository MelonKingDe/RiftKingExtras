package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * The settings screen in the style of a client (Lunar, NoRisk): a sidebar with categories, a grid of module cards with
 * animated switches, and a settings page for every module with switches, selectors, color swatches and buttons.
 * Open with /mc or the key (default: H).
 */
public class ClientSettingsScreen extends Screen {
    // glass look: see-through dark panels, outlined pill cards, melon green for everything that is on
    private static final int ACCENT = 0xFF2BD67B;
    private static final int PANEL = 0x9A05080A, RAIL = 0xB8030506;
    private static final int CARD = 0x14FFFFFF, CARD_HOVER = 0x24FFFFFF, CARD_ON = 0x222BD67B;
    private static final int OUTLINE = 0xB0C8CDD2, OUTLINE_HOVER = 0xFFFFFFFF;
    private static final int OFF_TRACK = 0xFF3A3F44;
    private static final int BTN = 0x30FFFFFF, BTN_HOVER = 0x502BD67B, BTN_BORDER = 0x90C8CDD2;
    private static final int RAIL_W = 44, GAP = 6;
    private static final int SIDEBAR_W = RAIL_W + GAP; // where the main panel starts
    private static final String[] CATEGORIES = {"HUDs", "Inventory", "Tools", "Visuals", "Chat", "Fixes"};
    private static final String[] CATEGORY_ICONS = {"COL", "STO", "CFT", "SKL", "CHT", "QST"};

    private static int lastCategory = 0;
    private String hoverText = null, railTip = null, railTipKey = null;
    private int railTipX, railTipY;
    private long railTipSince = 0;
    private static String lastSearch = "";

    // ------------------------------------------------------------------ model

    private abstract static class Opt {
        final String label;

        Opt(String label) {
            this.label = label;
        }
    }

    private static final class ToggleOpt extends Opt {
        final BooleanSupplier get;
        final Consumer<Boolean> set;

        ToggleOpt(String label, BooleanSupplier get, Consumer<Boolean> set) {
            super(label);
            this.get = get;
            this.set = set;
        }
    }

    private static final class CycleOpt extends Opt {
        final Supplier<String> value;
        final Runnable prev, next;

        CycleOpt(String label, Supplier<String> value, Runnable prev, Runnable next) {
            super(label);
            this.value = value;
            this.prev = prev;
            this.next = next;
        }
    }

    private static final class ActionOpt extends Opt {
        final String button;
        final Runnable run;

        ActionOpt(String label, String button, Runnable run) {
            super(label);
            this.button = button;
            this.run = run;
        }
    }

    private static final class SwatchOpt extends Opt {
        final int[] colors;
        final IntSupplier current;
        final IntConsumer set;

        SwatchOpt(String label, int[] colors, IntSupplier current, IntConsumer set) {
            super(label);
            this.colors = colors;
            this.current = current;
            this.set = set;
        }
    }

    private static final class SliderOpt extends Opt {
        final int min, max;
        final IntSupplier get;
        final IntConsumer set;
        final String suffix;
        final int decimals; // the value is shown divided by 10^decimals

        SliderOpt(String label, int min, int max, IntSupplier get, IntConsumer set, String suffix) {
            this(label, min, max, get, set, suffix, 0);
        }

        SliderOpt(String label, int min, int max, IntSupplier get, IntConsumer set, String suffix, int decimals) {
            super(label);
            this.min = min;
            this.max = max;
            this.get = get;
            this.set = set;
            this.suffix = suffix;
            this.decimals = decimals;
        }

        String shown(int value) {
            if (decimals == 0) return value + suffix;
            return String.format(java.util.Locale.US, "%." + decimals + "f", value / Math.pow(10, decimals)) + suffix;
        }
    }

    private static final class Module {
        final String id, name, description;
        final int category;
        final BooleanSupplier enabled;       // null = no switch
        final Consumer<Boolean> setEnabled;
        final List<Opt> options = new ArrayList<>();

        Module(String id, int category, String name, String description, BooleanSupplier enabled, Consumer<Boolean> setEnabled) {
            this.id = id;
            this.category = category;
            this.name = name;
            this.description = description;
            this.enabled = enabled;
            this.setEnabled = setEnabled;
        }

        Module with(Opt... opts) {
            options.addAll(List.of(opts));
            return this;
        }
    }

    // ------------------------------------------------------------------ state

    private final Screen parent;
    private final List<Module> modules = new ArrayList<>();
    private int category = lastCategory;
    private Module open = null;
    private float scroll = 0;
    private float contentHeight = 0;
    private EditBox search;

    private final Map<String, Float> anim = new HashMap<>();
    private long lastFrame = 0;
    private float dt = 0;

    /** A clickable area of the last frame. */
    private record Hit(int x, int y, int w, int h, boolean scrolling, Runnable onClick) {}

    private final List<Hit> hits = new ArrayList<>();

    /** The track of a slider in the last frame. */
    private record SliderArea(int x, int y, int w, SliderOpt opt) {}

    private final List<SliderArea> sliders = new ArrayList<>();
    private SliderOpt dragging = null;
    private int dragX = 0, dragW = 1;
    private int viewTop, viewBottom;

    public ClientSettingsScreen(Screen parent) {
        this(parent, null);
    }

    /** Opens the screen with the settings page of one module already open (e.g. "glow"). */
    public ClientSettingsScreen(Screen parent, String moduleId) {
        super(Component.literal("MelonClient"));
        this.parent = parent;
        introStart = MiscConfig.settingsIntro ? System.currentTimeMillis() : 0;
        buildModules();
        if (moduleId != null) {
            for (Module m : modules) {
                if (m.id.equals(moduleId)) {
                    open = m;
                    category = m.category;
                }
            }
        }
    }

    // ------------------------------------------------------------------ the modules

    private static void saveAll() {
        RkeConfig.save();
        ScoreboardConfig.save();
        MusicConfig.save();
        RaceConfig.save();
        StalkConfig.save();
        KeybindConfig.save();
        ViewmodelConfig.save();
        MiscConfig.save();
        F3Config.save();
        InvButtonsConfig.save();
        de.example.riftkingextras.chat.ChatSettings.save();
        de.example.riftkingextras.chat.ChatCore.rebuildAll();
    }

    private static int indexOf(int[] values, int value) {
        for (int i = 0; i < values.length; i++) if (values[i] == value) return i;
        return 0;
    }

    static int[] range(int n) {
        int[] r = new int[n];
        for (int i = 0; i < n; i++) r[i] = i;
        return r;
    }

    private static CycleOpt intCycle(String label, int[] values, IntSupplier current, IntConsumer set, IntFunction<String> name) {
        return new CycleOpt(label, () -> name.apply(current.getAsInt()),
                () -> set.accept(values[(indexOf(values, current.getAsInt()) - 1 + values.length) % values.length]),
                () -> set.accept(values[(indexOf(values, current.getAsInt()) + 1) % values.length]));
    }

    private static ToggleOpt toggle(String label, BooleanSupplier get, Consumer<Boolean> set) {
        return new ToggleOpt(label, get, set);
    }

    private ActionOpt move(HudKind kind) {
        return new ActionOpt("Position and size", "Move HUD", () -> this.minecraft.gui.setScreen(new HudEditScreen(this, kind)));
    }

    private ActionOpt openScreen(String label, String button, java.util.function.Function<Screen, Screen> factory) {
        return new ActionOpt(label, button, () -> this.minecraft.gui.setScreen(factory.apply(this)));
    }

    private void buildModules() {
        int[] alignments = {0, 1, 2};
        String[] alignNames = {"Left", "Center", "Right"};

        // ---- HUDs ----
        modules.add(new Module("tracker", 0, "Collection Tracker", "Your collections with rate, timers and a player table.",
                () -> RkeConfig.showTracker, v -> RkeConfig.showTracker = v).with(
                toggle("Uptime / downtime timers", () -> RkeConfig.showTimers, v -> RkeConfig.showTimers = v),
                move(HudKind.TRACKER),
                openScreen("Tracked collections", "Collections...", CollectionsPage::new),
                openScreen("Players to compare with", "Players...", PlayersPage::new)));

        modules.add(new Module("timewarp", 0, "Minion Time Warp", "The 48 hour cooldown of the Enchanted Clock.",
                () -> RkeConfig.showTimewarp, v -> RkeConfig.showTimewarp = v).with(
                move(HudKind.TIMEWARP),
                new ActionOpt("Start the countdown by hand", "Start", TimewarpTracker::start),
                new ActionOpt("Clear the countdown", "Reset", TimewarpTracker::reset)));

        modules.add(new Module("racegraph", 0, "Race Graph", "The race history graph as a HUD: you (green) and your rivals over time, with the forecast. Pages and rivals: History... in Collection Race.",
                () -> RaceConfig.graphHud, v -> { RaceConfig.graphHud = v; RaceConfig.save(); if (v) CollectionApi.raceRefreshNow(); }).with(
                move(HudKind.RACE_GRAPH),
                intCycle("Time range", new int[]{0, 1, 2, 3}, () -> RaceConfig.graphRange, v -> { RaceConfig.graphRange = v; RaceConfig.save(); }, v -> v == 0 ? "1 hour" : v == 1 ? "24 hours" : v == 2 ? "7 days" : "30 days"),
                intCycle("Page", new int[]{-1, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9}, () -> RaceConfig.graphPage, v -> { RaceConfig.graphPage = v; RaceConfig.save(); }, v -> v < 0 ? "Same as the graph screen" : "Page " + (v + 1)),
                intCycle("Flip through all pages", new int[]{0, 5, 10, 20, 30, 60}, () -> RaceConfig.graphCycle, v -> { RaceConfig.graphCycle = v; RaceConfig.save(); }, v -> v == 0 ? "Off" : "Every " + v + " s"),
                openScreen("The graph, big, with pages and rivals", "History...", RaceGraphScreen::new)));
        modules.add(new Module("theme", 3, "Theme", "The look of all HUDs, menus and the brand: Melon (green glass), Rift (the purple RiftKingExtras look) or Rind (quiet: gray surfaces and thin lines, no glow, the green only as a small mark on what is selected).",
                null, null).with(
                intCycle("Theme", new int[]{0, 1, 2}, () -> MiscConfig.theme, v -> { MiscConfig.theme = v; MiscConfig.save(); }, v -> Theme.NAMES[v]),
                toggle("Chroma accent (the accent colour slowly cycles through the rainbow)", () -> MiscConfig.chromaAccent, v -> { MiscConfig.chromaAccent = v; MiscConfig.save(); }),
                toggle("Server list, connecting and loading screens in the melon look", () -> MiscConfig.melonScreens, v -> { MiscConfig.melonScreens = v; MiscConfig.save(); }),
                toggle("MelonClient logo instead of the SkyBlock Menu star (hotbar slot 9)", () -> MiscConfig.melonMenuItem, v -> { MiscConfig.melonMenuItem = v; MiscConfig.save(); }),
                toggle("All buttons and sliders in the game in the melon look", () -> MiscConfig.melonButtons, v -> { MiscConfig.melonButtons = v; MiscConfig.save(); }),
                toggle("MelonClient logo as the window and taskbar icon (off: after a restart)", () -> MiscConfig.windowIcon, v -> { MiscConfig.windowIcon = v; MiscConfig.save(); if (v) WindowIcon.apply(net.minecraft.client.Minecraft.getInstance()); })));
        modules.add(new Module("mining", 0, "Mining", "A Mining HUD with your commissions (from the tab list), powder gained this session and per hour and the Glacite cold. Fetchur's and the Puzzler's riddles solved, corpses in Glacite Mineshafts highlighted by type, completed commissions highlighted in the Commissions menu and a frost overlay that grows with the cold.",
                () -> MiscConfig.miningHelpers, v -> { MiscConfig.miningHelpers = v; MiscConfig.save(); }).with(
                toggle("HUD", () -> MiscConfig.miningHud, v -> { MiscConfig.miningHud = v; MiscConfig.save(); }),
                toggle("Corpse finder (Glacite Mineshafts)", () -> MiscConfig.miningCorpses, v -> { MiscConfig.miningCorpses = v; MiscConfig.save(); }),
                toggle("Frost overlay", () -> MiscConfig.miningFrost, v -> { MiscConfig.miningFrost = v; MiscConfig.save(); }),
                move(HudKind.MINING)));
        modules.add(new Module("fishing", 0, "Fishing", "REEL IN! with a sound when the bobber shows !!!, a timer since the cast, and a sea creature tracker: catches this session and per hour, alerts for legendary and mythic creatures and how many catches since the last one of each. Also a Special Zealot alert in the End.",
                () -> MiscConfig.fishing, v -> { MiscConfig.fishing = v; MiscConfig.save(); }).with(
                toggle("HUD (while holding a rod)", () -> MiscConfig.fishingHud, v -> { MiscConfig.fishingHud = v; MiscConfig.save(); }),
                toggle("REEL IN! alert", () -> MiscConfig.fishingReel, v -> { MiscConfig.fishingReel = v; MiscConfig.save(); }),
                toggle("Rare sea creature alerts", () -> MiscConfig.fishingAlerts, v -> { MiscConfig.fishingAlerts = v; MiscConfig.save(); }),
                toggle("Special Zealot alert", () -> MiscConfig.zealotAlert, v -> { MiscConfig.zealotAlert = v; MiscConfig.save(); }),
                move(HudKind.FISHING)));
        modules.add(new Module("crimson", 2, "Kuudra and Dojo", "Kuudra: waypoints for supplies and fuel cells, the ballista build spots, a DANGER warning when the floor under you is about to break and a warning if you start DPS without Toxic Arrow Poison. Dojo: in Discipline the sword the zombie you look at wants, in Force the zombies that take points away are marked red.",
                () -> MiscConfig.crimson, v -> { MiscConfig.crimson = v; MiscConfig.save(); }).with(
                toggle("Kuudra waypoints", () -> MiscConfig.kuudraWaypoints, v -> { MiscConfig.kuudraWaypoints = v; MiscConfig.save(); }),
                toggle("Kuudra danger warning", () -> MiscConfig.kuudraDanger, v -> { MiscConfig.kuudraDanger = v; MiscConfig.save(); }),
                toggle("Toxic Arrow Poison warning", () -> MiscConfig.kuudraArrowPoison, v -> { MiscConfig.kuudraArrowPoison = v; MiscConfig.save(); }),
                toggle("Dojo helpers", () -> MiscConfig.dojoHelpers, v -> { MiscConfig.dojoHelpers = v; MiscConfig.save(); })));
        modules.add(new Module("dungeons", 2, "Dungeon helpers", "F7 terminals solved (click in order, starts with, select all colour, correct all panes, change all to same colour), the Three Weirdos riddle (the right one is marked), a Fire Freeze timer for the Professor and the profit of every reward chest (in the chest and in Croesus), a live score estimate with alerts at 270 and 300 and the Trivia answers (wrong ones greyed out).",
                () -> MiscConfig.dungeons, v -> { MiscConfig.dungeons = v; MiscConfig.save(); }).with(
                toggle("Terminal solvers", () -> MiscConfig.dungeonTerminals, v -> { MiscConfig.dungeonTerminals = v; MiscConfig.save(); }),
                toggle("Box around starred mobs", () -> MiscConfig.starredMobs, v -> { MiscConfig.starredMobs = v; MiscConfig.save(); }),
                toggle("Chest profit", () -> MiscConfig.dungeonChestProfit, v -> { MiscConfig.dungeonChestProfit = v; MiscConfig.save(); }),
                toggle("Party Finder: fill state and colours", () -> MiscConfig.partyFinder, v -> { MiscConfig.partyFinder = v; MiscConfig.save(); }),
                intCycle("Your class (Party Finder)", new int[]{0, 1, 2, 3, 4, 5}, () -> MiscConfig.partyFinderClass, v -> { MiscConfig.partyFinderClass = v; MiscConfig.save(); }, v -> PartyFinderHelper.CLASSES[v]),
                toggle("Score HUD (skill, explore, time, bonus)", () -> MiscConfig.dungeonScoreHud, v -> { MiscConfig.dungeonScoreHud = v; MiscConfig.save(); }),
                toggle("Alerts at 270 and 300 score", () -> MiscConfig.dungeonScoreAlerts, v -> { MiscConfig.dungeonScoreAlerts = v; MiscConfig.save(); }),
                move(HudKind.DSCORE),
                toggle("Dungeon map HUD", () -> MiscConfig.dungeonMap, v -> { MiscConfig.dungeonMap = v; MiscConfig.save(); }),
                move(HudKind.DMAP)));
        modules.add(new Module("experiments", 2, "Experiment solvers", "At the Experimentation Table: Ultrasequencer shows the numbers and marks the next one, Chronomatron marks the next colour of the order, Superpairs keeps every revealed item visible on its slot and marks pairs.",
                () -> MiscConfig.experiments, v -> { MiscConfig.experiments = v; MiscConfig.save(); }));
        modules.add(new Module("slayer", 0, "Slayer", "A HUD with your quest, progress, fight timer, kills this session, best and average time, bosses per hour and XP to the next level. Alerts when the boss or a mini-boss spawns, your kill time in chat, the Bloodfiend's stake, Twinclaws and Mania, and the Voidgloom's beacons highlighted.",
                () -> MiscConfig.slayer, v -> { MiscConfig.slayer = v; MiscConfig.save(); }).with(
                toggle("HUD", () -> MiscConfig.slayerHud, v -> { MiscConfig.slayerHud = v; MiscConfig.save(); }),
                toggle("Boss and mini-boss alerts", () -> MiscConfig.slayerAlerts, v -> { MiscConfig.slayerAlerts = v; MiscConfig.save(); }),
                toggle("Kill time in chat", () -> MiscConfig.slayerTimeChat, v -> { MiscConfig.slayerTimeChat = v; MiscConfig.save(); }),
                toggle("Bloodfiend: stake, Twinclaws, Mania", () -> MiscConfig.slayerVampire, v -> { MiscConfig.slayerVampire = v; MiscConfig.save(); }),
                toggle("Box around your slayer boss", () -> MiscConfig.slayerBossBox, v -> { MiscConfig.slayerBossBox = v; MiscConfig.save(); }),
                toggle("Voidgloom: highlight beacons", () -> MiscConfig.slayerBeacons, v -> { MiscConfig.slayerBeacons = v; MiscConfig.save(); }),
                move(HudKind.SLAYER)));
        modules.add(new Module("itemprices", 1, "Item prices and search", "Prices in every tooltip (Bazaar buy and sell, lowest BIN from Coflnet, NPC price, also for the whole stack), the value of everything in a chest above it, a search box over every menu that dims what does not match, and a warning when your quiver runs low.", null, null).with(
                toggle("Item details: obtained date, HPB, recomb, stars, museum (ID with F3+H)", () -> MiscConfig.itemDetails, v -> { MiscConfig.itemDetails = v; MiscConfig.save(); }),
                toggle("Prices in tooltips", () -> MiscConfig.itemPrices, v -> { MiscConfig.itemPrices = v; MiscConfig.save(); }),
                toggle("Coins per Bit / Copper in shops, sack value", () -> MiscConfig.shopValue, v -> { MiscConfig.shopValue = v; MiscConfig.save(); }),
                toggle("Bazaar orders and your auctions: filled, sold, outbid, expired", () -> MiscConfig.bazaarOrders, v -> { MiscConfig.bazaarOrders = v; MiscConfig.save(); }),
                toggle("Bazaar flip margin", () -> MiscConfig.itemPricesFlip, v -> { MiscConfig.itemPricesFlip = v; MiscConfig.save(); }),
                toggle("Also the NPC price", () -> MiscConfig.itemPricesNpc, v -> { MiscConfig.itemPricesNpc = v; MiscConfig.save(); }),
                toggle("Chest value", () -> MiscConfig.chestValue, v -> { MiscConfig.chestValue = v; MiscConfig.save(); }),
                toggle("Search box in menus", () -> MiscConfig.invSearch, v -> { MiscConfig.invSearch = v; MiscConfig.save(); }),
                toggle("Quiver warning", () -> MiscConfig.quiverWarning, v -> { MiscConfig.quiverWarning = v; MiscConfig.save(); })));
        modules.add(new Module("farming", 0, "Farming HUD", "In the Garden: blocks per second, crops per hour from your tool's counter, Farming XP per hour, the Jacob's Contest and pests from the sidebar.",
                () -> MiscConfig.farmHud, v -> { MiscConfig.farmHud = v; MiscConfig.save(); }).with(
                toggle("Only while farming", () -> MiscConfig.farmHudOnlyFarming, v -> { MiscConfig.farmHudOnlyFarming = v; MiscConfig.save(); }),
                move(HudKind.FARMING)));
        modules.add(new Module("garden", 2, "Garden helpers", "Mouse lock while you hold a farming tool in the Garden (not in the barn), and a panel next to every visitor with what they want, what it costs on the Bazaar, the rewards and the coins per copper.", null, null).with(
                toggle("Lock the mouse while farming", () -> MiscConfig.gardenMouseLock, v -> { MiscConfig.gardenMouseLock = v; MiscConfig.save(); }),
                toggle("Only while standing on the ground", () -> MiscConfig.gardenMouseLockGround, v -> { MiscConfig.gardenMouseLockGround = v; MiscConfig.save(); }),
                toggle("Alerts: new visitor, pest appeared (with plot)", () -> MiscConfig.gardenAlerts, v -> { MiscConfig.gardenAlerts = v; MiscConfig.save(); }),
                toggle("Visitor helper", () -> MiscConfig.gardenVisitors, v -> { MiscConfig.gardenVisitors = v; MiscConfig.save(); })));
        modules.add(new Module("fairysouls", 2, "Fairy Souls", "Waypoints for every Fairy Soul you have not found yet on the island you are on (positions from the public NotEnoughUpdates repository). Found ones disappear by themselves. /mc fairy shows your count, /mc fairy reset starts over.",
                () -> MiscConfig.fairySouls, v -> { MiscConfig.fairySouls = v; MiscConfig.save(); }));
        modules.add(new Module("profileviewer", 2, "Profile viewer", "/mc pv [player] shows a SkyBlock profile from the Hypixel API (your API key from Stalking): SkyBlock level, skills and skill average, slayers, Catacombs and class levels, purse, bank, motes, Fairy and Enigma Souls and the active pet. Click a profile name at the top to switch.", null, null).with(
                openScreen("Your own profile", "Open", p -> new ProfileViewerScreen(p, net.minecraft.client.Minecraft.getInstance().getUser().getName()))));
        modules.add(new Module("itemlist", 2, "Item list and recipes", "Every SkyBlock item, searchable, with Bazaar, lowest BIN and NPC prices. Click one for its crafting recipe (from the public NotEnoughUpdates repository), what the ingredients cost and the craft profit. /mc items [search], quick checks: /mc price <item>, /mc held (copies the id) and /mc networth (what your inventory is worth). Price alerts: /mc alert <price> <item> tells you when it gets that cheap, /mc alert lists them.", null, null).with(
                openScreen("All items", "Open item list", ItemListScreen::new)));
        modules.add(new Module("tabhud", 0, "Tab HUD", "On SkyBlock the tab list (hold Tab) shows Hypixel's widgets - Info, Skills, Stats, Commissions, Pets ... - as separate cards in the MelonClient look, arranged in columns.",
                () -> MiscConfig.tabHud, v -> { MiscConfig.tabHud = v; MiscConfig.save(); }).with(
                toggle("Leave out the player list", () -> MiscConfig.tabHudHidePlayers, v -> { MiscConfig.tabHudHidePlayers = v; MiscConfig.save(); }),
                toggle("Hide MelonClient HUDs while Tab is held (any tab list, also FishMod's)", () -> MiscConfig.hideHudsOnTab, v -> { MiscConfig.hideHudsOnTab = v; MiscConfig.save(); })));
        modules.add(new Module("crosshairstyle", 3, "Crosshair style", "Your own crosshair: cross, dot, circle, plus with a gap or a tiny melon, in white or the MelonClient colour.", null, null).with(
                intCycle("Style", range(Extras.CROSSHAIRS.length), () -> MiscConfig.crosshairStyle, v -> { MiscConfig.crosshairStyle = v; MiscConfig.save(); }, v -> Extras.CROSSHAIRS[v]),
                toggle("In the MelonClient colour", () -> MiscConfig.crosshairAccent, v -> { MiscConfig.crosshairAccent = v; MiscConfig.save(); })));
        modules.add(new Module("lowhealth", 3, "Low health vignette", "The screen edges glow red and pulse when your health drops below a third.",
                () -> MiscConfig.lowHealthVignette, v -> { MiscConfig.lowHealthVignette = v; MiscConfig.save(); }));
        modules.add(new Module("chatemotes", 3, "Chat emotes", "Codes in chat turn into symbols: :heart: :star: :yes: :no: :sun: :music: :coffee: :sword: :flower: :snowman: :shrug: :tableflip: :unflip: :yay: :magic: :lenny: and more. Only on your screen.",
                () -> MiscConfig.chatEmotes, v -> { MiscConfig.chatEmotes = v; MiscConfig.save(); }));
        modules.add(new Module("mention", 3, "Name ping", "A soft ping and a yellow arrow in front of the line when someone writes your name in chat.",
                () -> MiscConfig.mentionPing, v -> { MiscConfig.mentionPing = v; MiscConfig.save(); }));
        modules.add(new Module("confetti", 3, "Level-up confetti", "Confetti flies in from both sides when a skill, your SkyBlock level or a slayer levels up. Try it: /mc confetti",
                () -> MiscConfig.levelConfetti, v -> { MiscConfig.levelConfetti = v; MiscConfig.save(); }));
        modules.add(new Module("confettistyle", 3, "Celebration style", "What flies over your screen on a level-up (and /mc confetti): classic confetti, raining melon slices, or both. /mc melonrain for just the melons.", null, null).with(
                intCycle("Style", new int[]{0, 1, 2}, () -> MiscConfig.confettiStyle, v -> { MiscConfig.confettiStyle = v; MiscConfig.save(); }, v -> Extras.CONFETTI_STYLES[v])));
        modules.add(new Module("quickwarp", 2, "Quick warp wheel", "Press G (changeable under Controls) on SkyBlock for a wheel with your island, Hub, Garden, Dungeon Hub, Crimson Isle, Dwarven Mines, Crystal Hollows, Park, End, Spider's Den, Barn and Museum - click one (or let go of the key over it) and you warp there.",
                () -> MiscConfig.quickWarp, v -> { MiscConfig.quickWarp = v; MiscConfig.save(); }));
        modules.add(new Module("waypoints", 2, "Waypoints", "Your own waypoints per island: /mc wp add <name> where you stand, /mc wp list, /mc wp remove <name>, /mc wp clear. Shown as beams; the nearest one with distance and direction under the crosshair. Coordinates someone posts in chat get an [Add waypoint] button.",
                () -> MiscConfig.waypoints, v -> { MiscConfig.waypoints = v; MiscConfig.save(); }).with(
                toggle("\"Last death\" waypoint where you died", () -> MiscConfig.deathWaypoint, v -> { MiscConfig.deathWaypoint = v; MiscConfig.save(); }),
                toggle("Nearest waypoint under the crosshair", () -> MiscConfig.waypointHint, v -> { MiscConfig.waypointHint = v; MiscConfig.save(); })));
        modules.add(new Module("infobar", 0, "Info HUD", "Your active pet, the Booster Cookie time left and your active effects, with a warning when the cookie runs out.",
                () -> MiscConfig.infoBar, v -> { MiscConfig.infoBar = v; MiscConfig.save(); }).with(
                toggle("Warn when the Booster Cookie runs out", () -> MiscConfig.cookieWarning, v -> { MiscConfig.cookieWarning = v; MiscConfig.save(); }),
                move(HudKind.INFO)));
        modules.add(new Module("rename", 1, "Rename items", "Give your SkyBlock items your own names, only you see them: hold the item and type /mc rename <name> (colour codes with &, e.g. &6&lExcalibur), /mc rename reset for the real name.",
                () -> MiscConfig.itemRename, v -> { MiscConfig.itemRename = v; MiscConfig.save(); }));
        modules.add(new Module("weather", 3, "Weather", "Decide the weather you see: what the server sends, always clear, always rain (snow in cold places) or a thunderstorm. Only changes what you see.", null, null).with(
                intCycle("Weather", new int[]{0, 1, 2, 3}, () -> MiscConfig.weather, v -> { MiscConfig.weather = v; MiscConfig.save(); }, v -> new String[]{"Server", "Clear", "Rain", "Thunder"}[v])));
        modules.add(new Module("trail", 3, "Particle trail", "A trail behind you while you walk: 16 classic particle trails and 76 HD ones made of little pictures (stars, hearts, gems, leaves, notes and more). Only you see it.", null, null).with(
                openScreen("Wardrobe", "Open wardrobe", p -> WardrobeScreen.tab(p, 8)),
                intCycle("Trail", range(Trails.NAMES.length), () -> MiscConfig.trail, v -> { MiscConfig.trail = v; MiscConfig.save(); }, v -> Trails.NAMES[v])));
        modules.add(new Module("screenfilter", 3, "Screen filter", "Tints the whole screen: warm, cool, sepia, night, retro green, candy or noir. Nice for screenshots.", null, null).with(
                intCycle("Filter", range(FunHud.FILTERS.length), () -> FunConfig.c.screenFilter, v -> { FunConfig.c.screenFilter = v; FunConfig.save(); }, v -> FunHud.FILTERS[v])));
        modules.add(new Module("letterbox", 3, "Cinematic bars", "Black bars at the top and bottom like in a movie, always or only in third person (F5).", null, null).with(
                intCycle("Bars", new int[]{0, 1, 2, 3}, () -> FunConfig.c.letterbox, v -> { FunConfig.c.letterbox = v; FunConfig.save(); }, v -> FunHud.BARS[v])));
        modules.add(new Module("clock", 3, "Analog clock", "A little analog clock with your real time in a corner of the screen.",
                () -> FunConfig.c.clock, v -> { FunConfig.c.clock = v; FunConfig.save(); }).with(
                toggle("Digital time below", () -> FunConfig.c.clockDigital, v -> { FunConfig.c.clockDigital = v; FunConfig.save(); }),
                intCycle("Corner", new int[]{0, 1, 2, 3}, () -> FunConfig.c.clockCorner, v -> { FunConfig.c.clockCorner = v; FunConfig.save(); }, v -> FunHud.CORNERS[v])));
        modules.add(new Module("keystrokes", 3, "Keystrokes", "Shows W A S D, jump and both mouse buttons lighting up when you press them, with clicks per second.",
                () -> FunConfig.c.keystrokes, v -> { FunConfig.c.keystrokes = v; FunConfig.save(); }).with(
                intCycle("Corner", new int[]{0, 1, 2, 3}, () -> FunConfig.c.keysCorner, v -> { FunConfig.c.keysCorner = v; FunConfig.save(); }, v -> FunHud.CORNERS[v])));
        modules.add(new Module("speedometer", 3, "Speedometer", "Your speed in blocks per second with a small bar.",
                () -> FunConfig.c.speedometer, v -> { FunConfig.c.speedometer = v; FunConfig.save(); }).with(
                intCycle("Corner", new int[]{0, 1, 2, 3}, () -> FunConfig.c.speedCorner, v -> { FunConfig.c.speedCorner = v; FunConfig.save(); }, v -> FunHud.CORNERS[v])));
        modules.add(new Module("compass", 3, "Compass bar", "A compass strip at the top of the screen (N, NE, E ...) with your heading in degrees.",
                () -> FunConfig.c.compass, v -> { FunConfig.c.compass = v; FunConfig.save(); }));
        modules.add(new Module("hats", 3, "Hats", "A hat on your own head in third person (F5): 19 classic ones plus 75 HD ones (halos, crowns, wreaths, ears and horns). Open the wardrobe to see them all. Only you see it.", null, null).with(
                openScreen("Wardrobe", "Open wardrobe", p -> WardrobeScreen.tab(p, 3)),
                intCycle("Hat", range(Wearables.HATS.length), () -> FunConfig.c.hat, v -> { FunConfig.c.hat = v; FunConfig.save(); }, v -> Wearables.HATS[v])));
        modules.add(new Module("aura", 3, "Aura", "A glowing ring that circles around your feet: 13 classic ones plus 105 HD ones (magic circles, flame rings, frost, galaxies, vortexes and more). Open the wardrobe to see them all. Only you see it.", null, null).with(
                openScreen("Wardrobe", "Open wardrobe", p -> WardrobeScreen.tab(p, 2)),
                intCycle("Aura", range(Wearables.AURAS.length), () -> FunConfig.c.aura, v -> { FunConfig.c.aura = v; FunConfig.save(); }, v -> Wearables.AURAS[v])));
        modules.add(new Module("orbit", 3, "Orbiting buddies", "Three little things circle around your head (third person): 9 classic ones plus 76 HD ones (stars, hearts, crystals, planets and more).", null, null).with(
                openScreen("Wardrobe", "Open wardrobe", p -> WardrobeScreen.tab(p, 4)),
                intCycle("Orbit", range(Wearables.ORBITS.length), () -> FunConfig.c.orbit, v -> { FunConfig.c.orbit = v; FunConfig.save(); }, v -> Wearables.ORBITS[v])));
        modules.add(new Module("footprints", 3, "Footprints", "You leave footprints on the ground that slowly fade away.",
                () -> FunConfig.c.footprints, v -> { FunConfig.c.footprints = v; FunConfig.save(); }).with(
                intCycle("Style", range(Wearables.PRINTS.length), () -> FunConfig.c.footprintColor, v -> { FunConfig.c.footprintColor = v; FunConfig.save(); }, v -> Wearables.PRINTS[v]),
                openScreen("Wardrobe", "Open wardrobe", p -> WardrobeScreen.tab(p, 6))));
        modules.add(new Module("seasonal", 3, "Seasonal effects", "Autumn leaves in October and November, bats around Halloween, hearts on Valentine's Day and sparkles at New Year (the snow in December has its own switch).",
                () -> FunConfig.c.seasonal, v -> { FunConfig.c.seasonal = v; FunConfig.save(); }));
        modules.add(new Module("typingsounds", 3, "Typing sounds", "Soft keyboard clicks while you type in chat.",
                () -> FunConfig.c.typingSounds, v -> { FunConfig.c.typingSounds = v; FunConfig.save(); }).with(
                intCycle("Sound", new int[]{0, 1, 2, 3}, () -> FunConfig.c.typingStyle, v -> { FunConfig.c.typingStyle = v; FunConfig.save(); }, v -> new String[]{"Soft", "Typewriter", "Bubbles", "Piano"}[v])));
        modules.add(new Module("dropflash", 3, "Rare drop flash", "The screen flashes gold for a moment on a crazy rare drop.",
                () -> FunConfig.c.dropFlash, v -> { FunConfig.c.dropFlash = v; FunConfig.save(); }));
        modules.add(new Module("killstreak", 3, "Kill streaks", "DOUBLE KILL! TRIPLE KILL! RAMPAGE! when you kill mobs quickly one after another (needs Kill effects on).",
                () -> FunConfig.c.killStreaks, v -> { FunConfig.c.killStreaks = v; FunConfig.save(); }));
        modules.add(new Module("touchgrass", 3, "Touch grass reminder", "Reminds you to take a break after playing for a while, with a little message from your companion.", null, null).with(
                intCycle("Every", new int[]{0, 1, 2, 3, 4}, () -> FunConfig.c.touchGrassHours, v -> { FunConfig.c.touchGrassHours = v; FunConfig.save(); }, v -> v == 0 ? "Off" : v + " h")));
        modules.add(new Module("birthday", 3, "Birthday mode", "Set your birthday with /mc birthday DD.MM – on that day you get a party when you join: confetti, melon rain and a cheering companion. /mc streak shows your days-in-a-row.",
                () -> FunConfig.c.birthday != null && !FunConfig.c.birthday.isEmpty(), v -> { if (!v) { FunConfig.c.birthday = ""; FunConfig.save(); } else ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77Type /mc birthday DD.MM")); }));
        modules.add(new Module("arcade", 3, "Arcade", "All MelonClient mini-games with your best scores: Melon Catcher, Melon Snake, 2048, Minesweeper, Tic-Tac-Toe, reaction test, Memory and Melon Clicker. Open it with /mc arcade (switch this on to open it now).",
                () -> false, v -> { if (v) net.minecraft.client.Minecraft.getInstance().execute(() -> net.minecraft.client.Minecraft.getInstance().gui.setScreen(new Arcade.Menu(net.minecraft.client.Minecraft.getInstance().gui.screen()))); }));
        modules.add(new Module("partytimer", 3, "Party timer", "While your stopwatch (/mc stopwatch) or countdown (/mc countdown) runs, MelonClient writes the time into party chat every few minutes. Also: /mc partytimer <minutes>.", null, null).with(
                intCycle("Every", new int[]{0, 1, 2, 3, 5, 10, 15, 20, 30, 60}, () -> FunConfig.c.partyTimerMinutes, v -> { FunConfig.c.partyTimerMinutes = v; FunConfig.save(); }, v -> v == 0 ? "Off" : v + " min")));
        modules.add(new Module("wings", 3, "Wings", "Flapping wings on your back in third person: 8 classic ones plus 108 HD ones (feathers, dragons, butterflies, crystals, neon and more). Open the wardrobe to see them all. Only you see them.", null, null).with(
                openScreen("Wardrobe", "Open wardrobe", p -> WardrobeScreen.tab(p, 1)),
                intCycle("Wings", range(Wearables.WINGS.length), () -> FunConfig.c.wings, v -> { FunConfig.c.wings = v; FunConfig.save(); }, v -> Wearables.WINGS[v])));
        modules.add(new Module("skytimers", 0, "Timers and trackers", "Open /mc dashboard for everything on one page. Forge: open The Forge once and a HUD counts down every slot; you get a title and a sound when an item is ready, even if you are somewhere else. Hoppity's Hunt: the HUD shows which chocolate eggs are up and when the next of each kind comes (read from chat). Chocolate Factory: \"Affordable in ...\" on everything that costs chocolate, and the upgrade with the most chocolate per second for its price gets a green frame. Dungeon splits: blood open, watcher done, boss and the whole run, with your best time per floor; Kuudra splits: supplies, build and the whole run per tier. Purse graph: your purse over the last hour with coins per hour. Kill counter: mobs you killed by type with kills per hour (/mc kills reset). Shown in the corner of the mask timers.", null, null).with(
                toggle("Forge HUD", () -> FunConfig.c.forgeHud, v -> { FunConfig.c.forgeHud = v; FunConfig.save(); }),
                toggle("Forge ready alert", () -> FunConfig.c.forgeNotify, v -> { FunConfig.c.forgeNotify = v; FunConfig.save(); }),
                toggle("Hoppity eggs HUD", () -> FunConfig.c.hoppityHud, v -> { FunConfig.c.hoppityHud = v; FunConfig.save(); }),
                toggle("Purse graph", () -> FunConfig.c.purseGraph, v -> { FunConfig.c.purseGraph = v; FunConfig.save(); }),
                toggle("Kill counter", () -> FunConfig.c.killCounter, v -> { FunConfig.c.killCounter = v; FunConfig.save(); }),
                toggle("Dungeon and Kuudra splits", () -> FunConfig.c.dungeonSplits, v -> { FunConfig.c.dungeonSplits = v; FunConfig.save(); }),
                toggle("Chocolate Factory helper", () -> FunConfig.c.chocolateHelper, v -> { FunConfig.c.chocolateHelper = v; FunConfig.save(); }),
                intCycle("Corner", new int[]{0, 1, 2, 3}, () -> FunConfig.c.qTimersCorner, v -> { FunConfig.c.qTimersCorner = v; FunConfig.save(); }, v -> FunHud.CORNERS[v])));
        modules.add(new Module("valuable", 1, "Valuable items", "In chests and menus, items worth at least the set amount (Bazaar, lowest BIN or NPC price) get a gold frame, ten times that a pink one, and their value written small in the corner.", () -> FunConfig.c.valueHighlight, v -> { FunConfig.c.valueHighlight = v; FunConfig.save(); }).with(
                intCycle("At least", range(ValueHighlight.THRESHOLDS.length), () -> FunConfig.c.valueThreshold, v -> { FunConfig.c.valueThreshold = v; FunConfig.save(); }, v -> ProfileViewerScreen.big(ValueHighlight.THRESHOLDS[v]) + " coins"),
                toggle("Value in the corner", () -> FunConfig.c.valueLabels, v -> { FunConfig.c.valueLabels = v; FunConfig.save(); })));
        modules.add(new Module("alerts", 0, "Market alerts and drop log", "A big title and a sound when a Bazaar buy order or sell offer is filled or someone buys your auction. Rare drops (RARE DROP!, PET DROP!, CRAZY RARE DROP! ...) are written into a log: /mc droplog shows the latest. /mc deaths counts your deaths this session. In the Community Shop and SkyMart tooltips show the coins per bit or copper, and /mc note <text> while holding an item puts your own note into its tooltip.", null, null).with(
                toggle("Bazaar and auction alerts", () -> FunConfig.c.marketAlerts, v -> { FunConfig.c.marketAlerts = v; FunConfig.save(); }),
                toggle("Drop log", () -> FunConfig.c.dropLog, v -> { FunConfig.c.dropLog = v; FunConfig.save(); }),
                toggle("Coins per bit / copper", () -> FunConfig.c.itemAge, v -> { FunConfig.c.itemAge = v; FunConfig.save(); }),
                toggle("Item notes (/mc note)", () -> FunConfig.c.itemNotesOn, v -> { FunConfig.c.itemNotesOn = v; FunConfig.save(); })));
        modules.add(new Module("backitem", 3, "Back item", "An HD item on your back in third person: swords, katanas, greatswords, bows, shields, staffs, scythes, guitars, backpacks, jetpacks, spears and axes. Only you see it.", null, null).with(
                openScreen("Wardrobe", "Open wardrobe", p -> WardrobeScreen.tab(p, 10)),
                intCycle("Item", range(Wearables.BACKS.length), () -> FunConfig.c.back, v -> { FunConfig.c.back = v; FunConfig.save(); }, v -> Wearables.BACKS[v])));
        modules.add(new Module("overhead", 3, "Above head", "Something floats above your head in third person: rain, snow and thunder clouds that really rain or snow, a little sun, a moon with stars, a rainbow, a love cloud or a thought bubble. Only you see it.", null, null).with(
                openScreen("Wardrobe", "Open wardrobe", p -> WardrobeScreen.tab(p, 11)),
                intCycle("Style", range(Wearables.OVERHEADS.length), () -> FunConfig.c.overhead, v -> { FunConfig.c.overhead = v; FunConfig.save(); }, v -> Wearables.OVERHEADS[v])));
        modules.add(new Module("pet", 3, "Pet", "A little HD buddy floats next to your shoulder and follows you around: ghosts, slimes, cats, bunnies, dragons, owls, bees, saucers, a melon and many more. Only you see it.", null, null).with(
                openScreen("Wardrobe", "Open wardrobe", p -> WardrobeScreen.tab(p, 9)),
                intCycle("Pet", range(Wearables.PETS.length), () -> FunConfig.c.pet, v -> { FunConfig.c.pet = v; FunConfig.save(); }, v -> Wearables.PETS[v])));
        modules.add(new Module("balloon", 3, "Balloon", "A balloon on a string floats next to you: 8 classic ones plus 52 HD ones.", null, null).with(
                openScreen("Wardrobe", "Open wardrobe", p -> WardrobeScreen.tab(p, 5)),
                intCycle("Balloon", range(Wearables.BALLOONS.length), () -> FunConfig.c.balloon, v -> { FunConfig.c.balloon = v; FunConfig.save(); }, v -> Wearables.BALLOONS[v])));
        modules.add(new Module("coordshud", 3, "Coordinates", "Your X / Y / Z, which way you face and the biome.",
                () -> FunConfig.c.coordsHud, v -> { FunConfig.c.coordsHud = v; FunConfig.save(); }).with(
                intCycle("Corner", new int[]{0, 1, 2, 3}, () -> FunConfig.c.coordsCorner, v -> { FunConfig.c.coordsCorner = v; FunConfig.save(); }, v -> FunHud.CORNERS[v])));
        modules.add(new Module("ramhud", 3, "Memory usage", "How much RAM Minecraft uses right now, with a bar.",
                () -> FunConfig.c.ramHud, v -> { FunConfig.c.ramHud = v; FunConfig.save(); }).with(
                intCycle("Corner", new int[]{0, 1, 2, 3}, () -> FunConfig.c.ramCorner, v -> { FunConfig.c.ramCorner = v; FunConfig.save(); }, v -> FunHud.CORNERS[v])));
        modules.add(new Module("activityhud", 3, "Activity counters", "Distance walked, jumps, kills, blocks broken and deaths this session.",
                () -> FunConfig.c.activityHud, v -> { FunConfig.c.activityHud = v; FunConfig.save(); }).with(
                intCycle("Corner", new int[]{0, 1, 2, 3}, () -> FunConfig.c.activityCorner, v -> { FunConfig.c.activityCorner = v; FunConfig.save(); }, v -> FunHud.CORNERS[v])));
        modules.add(new Module("todohud", 3, "To-do list", "Shows your to-do list on screen (/mc todo add <text>, /mc todo done <number>). Notes: /mc note.",
                () -> FunConfig.c.todoHud, v -> { FunConfig.c.todoHud = v; FunConfig.save(); }).with(
                intCycle("Corner", new int[]{0, 1, 2, 3}, () -> FunConfig.c.todoCorner, v -> { FunConfig.c.todoCorner = v; FunConfig.save(); }, v -> FunHud.CORNERS[v])));
        modules.add(new Module("hotbarnumbers", 3, "Hotbar numbers", "Small numbers 1-9 on your hotbar slots.",
                () -> FunConfig.c.hotbarNumbers, v -> { FunConfig.c.hotbarNumbers = v; FunConfig.save(); }));
        modules.add(new Module("heldcount", 3, "Held item total", "Next to the hotbar: how many of the held item you have in your whole inventory.",
                () -> FunConfig.c.heldCount, v -> { FunConfig.c.heldCount = v; FunConfig.save(); }));
        modules.add(new Module("invfull", 3, "Inventory full warning", "A blinking warning above the hotbar when your inventory has no free slot.",
                () -> FunConfig.c.invFull, v -> { FunConfig.c.invFull = v; FunConfig.save(); }));
        modules.add(new Module("shutter", 3, "Screenshot shutter", "A camera flash and shutter sound when you take a screenshot (F2).",
                () -> FunConfig.c.shutter, v -> { FunConfig.c.shutter = v; FunConfig.save(); }));
        modules.add(new Module("heartbeat", 3, "Heartbeat", "A heartbeat sound when your health is below 25 %.",
                () -> FunConfig.c.heartbeat, v -> { FunConfig.c.heartbeat = v; FunConfig.save(); }));
        modules.add(new Module("accentpreset", 3, "Accent color", "Pick an accent color for all MelonClient menus and HUDs: Melon, Ocean, Sunset, Rose, Gold, Mint, Lavender, Ice or Blood (\"Theme\" uses the theme's own color; Chroma accent wins over this).", null, null).with(
                intCycle("Color", range(FunExtras.PRESETS.length), () -> FunConfig.c.accentPreset, v -> { FunConfig.c.accentPreset = v; FunConfig.save(); }, v -> FunExtras.PRESETS[v])));
        modules.add(new Module("matrix", 3, "Matrix rain", "Green falling characters over your screen, like in the movie.",
                () -> FunConfig.c.matrix, v -> { FunConfig.c.matrix = v; FunConfig.save(); }));
        modules.add(new Module("fireflies", 3, "Fireflies", "Glowing fireflies drift over your screen – in the evening and at night (real time) or always. /mc disco and /mc fireworks for more party.", null, null).with(
                intCycle("Fireflies", new int[]{0, 1, 2}, () -> FunConfig.c.fireflies, v -> { FunConfig.c.fireflies = v; FunConfig.save(); }, v -> new String[]{"Off", "At night", "Always"}[v])));
        modules.add(new Module("deathquotes", 3, "Death quotes", "A funny line on your screen when you die (\"Skill issue?\", \"It was lag. Definitely lag.\" ...).",
                () -> FunConfig.c.deathQuotes, v -> { FunConfig.c.deathQuotes = v; FunConfig.save(); }));
        modules.add(new Module("achfireworks", 3, "Achievement fireworks", "A fireworks show on your screen when you unlock a MelonClient achievement.",
                () -> FunConfig.c.achievementFireworks, v -> { FunConfig.c.achievementFireworks = v; FunConfig.save(); }));
        modules.add(new Module("greeting", 3, "Daily greeting", "Good morning / afternoon / evening the first time you join each day, with a word from your companion.",
                () -> FunConfig.c.greeting, v -> { FunConfig.c.greeting = v; FunConfig.save(); }));
        modules.add(new Module("landing", 3, "Landing puff", "A puff of dust when you land after a big fall.",
                () -> FunConfig.c.landing, v -> { FunConfig.c.landing = v; FunConfig.save(); }));
        modules.add(new Module("speedlines", 3, "Speed lines", "Anime speed lines at the screen edges while you sprint.",
                () -> FunConfig.c.speedLines, v -> { FunConfig.c.speedLines = v; FunConfig.save(); }));
        modules.add(new Module("hitflash", 3, "Hit flash", "The screen edges flash red when you get hit.",
                () -> FunConfig.c.hitFlash, v -> { FunConfig.c.hitFlash = v; FunConfig.save(); }));
        modules.add(new Module("raritybars", 3, "Hotbar rarity bars", "A thin bar in the item's rarity color under every hotbar slot.",
                () -> FunConfig.c.rarityBars, v -> { FunConfig.c.rarityBars = v; FunConfig.save(); }));
        modules.add(new Module("rainbowselector", 3, "Rainbow hotbar selector", "A rainbow frame around your selected hotbar slot.",
                () -> FunConfig.c.rainbowSelector, v -> { FunConfig.c.rainbowSelector = v; FunConfig.save(); }));
        modules.add(new Module("fpshud", 3, "FPS counter", "Frames per second, green / yellow / red.",
                () -> FunConfig.c.fpsHud, v -> { FunConfig.c.fpsHud = v; FunConfig.save(); }).with(
                intCycle("Corner", new int[]{0, 1, 2, 3}, () -> FunConfig.c.fpsCorner, v -> { FunConfig.c.fpsCorner = v; FunConfig.save(); }, v -> FunHud.CORNERS[v])));
        modules.add(new Module("armorhud", 3, "Armor HUD", "Your helmet, chestplate, leggings, boots and held item as icons.",
                () -> FunConfig.c.armorHud, v -> { FunConfig.c.armorHud = v; FunConfig.save(); }).with(
                intCycle("Corner", new int[]{0, 1, 2, 3}, () -> FunConfig.c.armorCorner, v -> { FunConfig.c.armorCorner = v; FunConfig.save(); }, v -> FunHud.CORNERS[v])));
        modules.add(new Module("effectshud", 3, "Effects HUD", "Active potion effects with level and time left.",
                () -> FunConfig.c.effectsHud, v -> { FunConfig.c.effectsHud = v; FunConfig.save(); }).with(
                intCycle("Corner", new int[]{0, 1, 2, 3}, () -> FunConfig.c.effectsCorner, v -> { FunConfig.c.effectsCorner = v; FunConfig.save(); }, v -> FunHud.CORNERS[v])));
        modules.add(new Module("mobshud", 3, "Mob counter", "How many mobs are within 16 blocks of you.",
                () -> FunConfig.c.mobsHud, v -> { FunConfig.c.mobsHud = v; FunConfig.save(); }).with(
                intCycle("Corner", new int[]{0, 1, 2, 3}, () -> FunConfig.c.radarCorner, v -> { FunConfig.c.radarCorner = v; FunConfig.save(); }, v -> FunHud.CORNERS[v])));
        modules.add(new Module("playershud", 3, "Nearby players", "Real players near you (NPCs are left out) with their distance.",
                () -> FunConfig.c.playersHud, v -> { FunConfig.c.playersHud = v; FunConfig.save(); }).with(
                intCycle("Corner", new int[]{0, 1, 2, 3}, () -> FunConfig.c.radarCorner, v -> { FunConfig.c.radarCorner = v; FunConfig.save(); }, v -> FunHud.CORNERS[v])));
        modules.add(new Module("clicksparkles", 3, "Click sparkles", "Little sparkles where you click in menus.",
                () -> FunConfig.c.clickSparkles, v -> { FunConfig.c.clickSparkles = v; FunConfig.save(); }));
        modules.add(new Module("cursortrail", 3, "Cursor trail", "A rainbow trail behind your mouse in menus.",
                () -> FunConfig.c.cursorTrail, v -> { FunConfig.c.cursorTrail = v; FunConfig.save(); }));
        modules.add(new Module("screenrain", 3, "Rain on screen", "Raindrops run down your screen when it rains where you stand.",
                () -> FunConfig.c.screenRain, v -> { FunConfig.c.screenRain = v; FunConfig.save(); }));
        modules.add(new Module("screenbubbles", 3, "Underwater bubbles", "Bubbles rise over your screen while you are under water.",
                () -> FunConfig.c.screenBubbles, v -> { FunConfig.c.screenBubbles = v; FunConfig.save(); }));
        modules.add(new Module("shootingstars", 3, "Shooting stars", "Shooting stars fly across the top of your screen late in the evening (real time).",
                () -> FunConfig.c.shootingStars, v -> { FunConfig.c.shootingStars = v; FunConfig.save(); }));
        modules.add(new Module("aurora", 3, "Aurora", "Northern lights shimmer at the top of your screen at night (real time).",
                () -> FunConfig.c.aurora, v -> { FunConfig.c.aurora = v; FunConfig.save(); }));
        modules.add(new Module("screensaver", 3, "AFK screensaver", "After 2 minutes without moving, a bouncing MelonClient logo appears until you move again.",
                () -> FunConfig.c.screensaver, v -> { FunConfig.c.screensaver = v; FunConfig.save(); }));
        modules.add(new Module("spotlight", 3, "Spotlight", "A soft beam of light shines down on you from above (third person).",
                () -> FunConfig.c.spotlight, v -> { FunConfig.c.spotlight = v; FunConfig.save(); }));
        modules.add(new Module("splash", 3, "Title splash", "A yellow splash text next to the MelonClient logo on the title screen.",
                () -> FunConfig.c.splash, v -> { FunConfig.c.splash = v; FunConfig.save(); }));
        modules.add(new Module("hydration", 3, "Water reminder", "Reminds you to drink some water.", null, null).with(
                intCycle("Every", new int[]{0, 30, 45, 60, 90}, () -> FunConfig.c.hydration, v -> { FunConfig.c.hydration = v; FunConfig.save(); }, v -> v == 0 ? "Off" : v + " min")));
        modules.add(new Module("posture", 3, "Posture reminder", "Reminds you to sit up straight.", null, null).with(
                intCycle("Every", new int[]{0, 20, 30, 45, 60}, () -> FunConfig.c.posture, v -> { FunConfig.c.posture = v; FunConfig.save(); }, v -> v == 0 ? "Off" : v + " min")));
        modules.add(new Module("playgoal", 3, "Daily play goal", "Set how long you want to play today; a thin bar at the top fills up and you get a message when you reach it.", null, null).with(
                intCycle("Goal", new int[]{0, 30, 60, 90, 120, 180, 240}, () -> FunConfig.c.playGoal, v -> { FunConfig.c.playGoal = v; FunConfig.save(); }, v -> v == 0 ? "Off" : v + " min")));
        modules.add(new Module("pvlinks", 3, "Profile viewer links", "A green [PV] after party joins, Party Finder joins and friend list lines - click it to open the profile viewer (/pv). Press O while looking at a player to open theirs.",
                () -> FunConfig.c.pvLinks, v -> { FunConfig.c.pvLinks = v; FunConfig.save(); }));
        modules.add(new Module("qol_general", 5, "Quality of life", "Fullbright, auto sprint, no front camera (F5 skips it), hotbar scroll lock (no jump from the last to the first slot), hidden damage numbers, \"Runs: /command\" in the hover text of clickable chat, arrow keys for Next / Previous Page in SkyBlock menus, 1-9 to pick a set in the Wardrobe, a recipe key (set it under Controls) and your active pet marked in the Pets menu.", null, null).with(
                toggle("Fullbright", () -> FunConfig.c.qFullbright, v -> { FunConfig.c.qFullbright = v; FunConfig.save(); }),
                toggle("Auto sprint", () -> FunConfig.c.qAutoSprint, v -> { FunConfig.c.qAutoSprint = v; FunConfig.save(); }),
                toggle("No front camera", () -> FunConfig.c.qNoFront, v -> { FunConfig.c.qNoFront = v; FunConfig.save(); }),
                toggle("Hotbar scroll lock", () -> FunConfig.c.qScrollLock, v -> { FunConfig.c.qScrollLock = v; FunConfig.save(); }),
                toggle("Hide damage numbers", () -> FunConfig.c.qNoDamage, v -> { FunConfig.c.qNoDamage = v; FunConfig.save(); }),
                toggle("Command tooltips in chat", () -> FunConfig.c.qCmdTooltip, v -> { FunConfig.c.qCmdTooltip = v; FunConfig.save(); }),
                toggle("Arrow keys turn pages", () -> FunConfig.c.qGuiKeys, v -> { FunConfig.c.qGuiKeys = v; FunConfig.save(); }),
                toggle("Wardrobe number keys", () -> FunConfig.c.qWardrobeKeys, v -> { FunConfig.c.qWardrobeKeys = v; FunConfig.save(); }),
                toggle("Recipe lookup key", () -> FunConfig.c.qRecipeKey, v -> { FunConfig.c.qRecipeKey = v; FunConfig.save(); }),
                toggle("Active pet highlight", () -> FunConfig.c.qPetHighlight, v -> { FunConfig.c.qPetHighlight = v; FunConfig.save(); })));
        modules.add(new Module("qol_chat", 4, "Chat rules, shortcuts and block list", "Chat rules: /mc chatrule add <hide|title|sound|highlight> <text>, /mc chatrule list / remove <n>. Command shortcuts: /mc shortcut add <alias> <command> (then /alias runs the command). Block list: /mc block add <player> hides that player's chat messages, client-side only.", null, null).with(
                toggle("Chat rules", () -> FunConfig.c.qChatRules, v -> { FunConfig.c.qChatRules = v; FunConfig.save(); }),
                toggle("Command shortcuts", () -> FunConfig.c.qShortcuts, v -> { FunConfig.c.qShortcuts = v; FunConfig.save(); }),
                toggle("Block list", () -> FunConfig.c.qBlockList, v -> { FunConfig.c.qBlockList = v; FunConfig.save(); })));
        modules.add(new Module("qol_protect", 1, "Item protection", "Press the protect key (set it under Controls) while hovering an item or holding it: protected items can't be dropped, sold to an NPC or salvaged by accident. They get a small orange mark in inventories.",
                () -> FunConfig.c.qProtect, v -> { FunConfig.c.qProtect = v; FunConfig.save(); }));
        modules.add(new Module("qol_sounds", 5, "Sound blocker", "Blocks sounds you don't want: /mc sound add <part of the sound id> (e.g. explode, enderman, anvil), /mc sound list / remove. /mc sound recent shows the last sounds that played, to find their ids.",
                () -> FunConfig.c.qSoundBlock, v -> { FunConfig.c.qSoundBlock = v; FunConfig.save(); }));
        modules.add(new Module("qol_dungeons", 2, "More dungeon helpers", "Alerts when a Wither or Blood key drops or is picked up, a chime for every secret, chests close with your movement keys, minibosses, secret bats and the Spirit Bow highlighted, and a warning when two players picked the same class.", null, null).with(
                toggle("Key alerts", () -> FunConfig.c.qKeyAlert, v -> { FunConfig.c.qKeyAlert = v; FunConfig.save(); }),
                toggle("Secret chime", () -> FunConfig.c.qSecretChime, v -> { FunConfig.c.qSecretChime = v; FunConfig.save(); }),
                toggle("Quick close chests", () -> FunConfig.c.qQuickClose, v -> { FunConfig.c.qQuickClose = v; FunConfig.save(); }),
                toggle("Miniboss highlight", () -> FunConfig.c.qDungeonMini, v -> { FunConfig.c.qDungeonMini = v; FunConfig.save(); }),
                toggle("Secret bat highlight", () -> FunConfig.c.qSecretBats, v -> { FunConfig.c.qSecretBats = v; FunConfig.save(); }),
                toggle("Spirit Bow highlight", () -> FunConfig.c.qSpiritBow, v -> { FunConfig.c.qSpiritBow = v; FunConfig.save(); }),
                toggle("Duplicate class alert", () -> FunConfig.c.qDupeClass, v -> { FunConfig.c.qDupeClass = v; FunConfig.save(); })));
        modules.add(new Module("qol_timers", 0, "Mask and perk timers", "Cooldowns of Bonzo's Mask, Spirit Mask and the Phoenix pet after they saved you, the Fresh Tools perk in Kuudra, and the shards you caught this session (/mc shards).", null, null).with(
                toggle("Mask and pet timers", () -> FunConfig.c.qMaskTimers, v -> { FunConfig.c.qMaskTimers = v; FunConfig.save(); }),
                toggle("Fresh Tools timer", () -> FunConfig.c.qFreshTimer, v -> { FunConfig.c.qFreshTimer = v; FunConfig.save(); }),
                toggle("Shard tracker", () -> FunConfig.c.qShards, v -> { FunConfig.c.qShards = v; FunConfig.save(); }),
                intCycle("Corner", new int[]{0, 1, 2, 3}, () -> FunConfig.c.qTimersCorner, v -> { FunConfig.c.qTimersCorner = v; FunConfig.save(); }, v -> new String[]{"Top left", "Top right", "Bottom left", "Bottom right"}[v])));
        modules.add(new Module("qol_combat", 2, "Slayer, Kuudra, fishing and hunting", "Kuudra's hitbox, how long your slayer boss took to spawn, Blaze fire pillar seconds and hits, the attunement spam hidden, slayer minibosses and Blood Ichor chalices highlighted, rare sea creatures highlighted, Cinderbats and Invisibugs highlighted, a double right click needed to open the Huntaxe, and the borders of the Garden plot you stand in.", null, null).with(
                toggle("Kuudra hitbox", () -> FunConfig.c.qKuudraBox, v -> { FunConfig.c.qKuudraBox = v; FunConfig.save(); }),
                toggle("Slayer spawn timer", () -> FunConfig.c.qSpawnTimer, v -> { FunConfig.c.qSpawnTimer = v; FunConfig.save(); }),
                toggle("Fire pillar alert", () -> FunConfig.c.qPillar, v -> { FunConfig.c.qPillar = v; FunConfig.save(); }),
                toggle("Hide attunement spam", () -> FunConfig.c.qAttune, v -> { FunConfig.c.qAttune = v; FunConfig.save(); }),
                toggle("Slayer miniboss highlight", () -> FunConfig.c.qSlayerMini, v -> { FunConfig.c.qSlayerMini = v; FunConfig.save(); }),
                toggle("Chalice highlight", () -> FunConfig.c.qChalice, v -> { FunConfig.c.qChalice = v; FunConfig.save(); }),
                toggle("Rare sea creature highlight", () -> FunConfig.c.qRareSea, v -> { FunConfig.c.qRareSea = v; FunConfig.save(); }),
                toggle("Cinderbat / Invisibug highlight", () -> FunConfig.c.qHuntHighlight, v -> { FunConfig.c.qHuntHighlight = v; FunConfig.save(); }),
                toggle("Huntaxe lock", () -> FunConfig.c.qHuntaxeLock, v -> { FunConfig.c.qHuntaxeLock = v; FunConfig.save(); }),
                toggle("Garden plot borders", () -> FunConfig.c.qPlotBorders, v -> { FunConfig.c.qPlotBorders = v; FunConfig.save(); })));
        modules.add(new Module("itemlistoverlay", 3, "Item list in inventories", "Every SkyBlock item on the right side of open inventories with a search bar at the bottom. Hover for prices, click for recipe and price history, scroll for more pages. Tab jumps into the search bar, right click clears it.",
                () -> FunConfig.c.itemList, v -> { FunConfig.c.itemList = v; FunConfig.save(); }).with(
                toggle("Tab focuses the search", () -> FunConfig.c.itemListTab, v -> { FunConfig.c.itemListTab = v; FunConfig.save(); }),
                toggle("Slot backgrounds", () -> FunConfig.c.itemListSlots, v -> { FunConfig.c.itemListSlots = v; FunConfig.save(); }),
                intCycle("Width", new int[]{0, 3, 4, 5, 6, 7, 8, 9, 10, 12, 14, 16}, () -> FunConfig.c.itemListCols, v -> { FunConfig.c.itemListCols = v; FunConfig.save(); }, v -> v == 0 ? "All free space" : v + " columns")));
        modules.add(new Module("killfx", 3, "Kill effects", "A burst and a sound when a mob you hit dies: 12 classic particle bursts and 76 HD ones where little pictures (stars, hearts, gems, coins, planets and more) fly out with a flash. Only you see it.", null, null).with(
                openScreen("Wardrobe", "Open wardrobe", p -> WardrobeScreen.tab(p, 7)),
                intCycle("Effect", range(KillEffects.NAMES.length), () -> MiscConfig.killEffect, v -> { MiscConfig.killEffect = v; MiscConfig.save(); }, v -> KillEffects.NAMES[v]),
                toggle("Sound", () -> MiscConfig.killEffectSound, v -> { MiscConfig.killEffectSound = v; MiscConfig.save(); })));
        modules.add(new Module("cape", 3, "Cape", "A MelonClient cape on your player: 14 classic ones and 250 high resolution ones (also on your elytra). Open the wardrobe (or /mc capes) to see them all. Only you see it (client-side). The \"Cape\" skin part has to be on (Options, Skin Customization).", null, null).with(
                openScreen("Wardrobe", "Open wardrobe", p -> WardrobeScreen.tab(p, 0)),
                intCycle("Cape", range(Capes.NAMES.length), () -> MiscConfig.cape, v -> { MiscConfig.cape = v; MiscConfig.save(); }, v -> Capes.NAMES[v]),
                toggle("Also over a real cape", () -> MiscConfig.capeOverride, v -> { MiscConfig.capeOverride = v; MiscConfig.save(); }),
                toggle("Outfit of the day", () -> FunConfig.c.dailyOutfit, v -> { FunConfig.c.dailyOutfit = v; FunConfig.save(); }),
                toggle("Other players' cosmetics", () -> FunConfig.c.showOthersCosmetics, v -> { FunConfig.c.showOthersCosmetics = v; FunConfig.save(); })));
        modules.add(new Module("itemglow", 3, "Glowing drops", "Items lying on the ground glow in their rarity colour; epic and better ones also get a small beam, so you never miss a drop.",
                () -> MiscConfig.itemGlow, v -> { MiscConfig.itemGlow = v; MiscConfig.save(); }));
        modules.add(new Module("snow", 3, "Snowfall", "Gentle snow falls over the screen - automatically in December, always, or never.", null, null).with(
                intCycle("Snow", new int[]{0, 1, 2}, () -> MiscConfig.snow, v -> { MiscConfig.snow = v; MiscConfig.save(); }, v -> v == 0 ? "Off" : v == 1 ? "In December" : "Always")));
        modules.add(new Module("windowtitle", 3, "Window title", "The game window's title shows where you are: MelonClient - The Rift: Wizard Tower.",
                () -> MiscConfig.windowTitle, v -> { MiscConfig.windowTitle = v; MiscConfig.save(); }));
        modules.add(new Module("abilityready", 3, "Ability ready", "A short popup when an ability is available again (\"Mining Speed Boost is now available!\").",
                () -> MiscConfig.abilityReady, v -> { MiscConfig.abilityReady = v; MiscConfig.save(); }));
        modules.add(new Module("hitmarker", 3, "Hit marker", "A small X flashes around the crosshair when you hit something, like in shooters. Optionally with a soft tick.",
                () -> MiscConfig.hitMarker, v -> { MiscConfig.hitMarker = v; MiscConfig.save(); }).with(
                toggle("Sound", () -> MiscConfig.hitMarkerSound, v -> { MiscConfig.hitMarkerSound = v; MiscConfig.save(); }),
                intCycle("Color", new int[]{0, 1, 2, 3}, () -> FunConfig.c.hitColor, v -> { FunConfig.c.hitColor = v; FunConfig.save(); }, v -> new String[]{"White", "Accent", "Red", "Rainbow"}[v]),
                intCycle("Which sound", range(FunExtras.HIT_SOUNDS.length), () -> FunConfig.c.hitSound, v -> { FunConfig.c.hitSound = v; FunConfig.save(); FunExtras.hitSound(); }, v -> FunExtras.HIT_SOUNDS[v])));
        modules.add(new Module("freelook", 3, "Freelook", "Hold Left Alt (changeable under Controls) to look around your character in third person while you keep walking straight; let go and the camera snaps back. Not on Hypixel: freelook is not allowed there, so it stays off on that server.",
                () -> MiscConfig.freelook, v -> { MiscConfig.freelook = v; MiscConfig.save(); }));
        modules.add(new Module("zoom", 3, "Zoom", "Hold C (changeable under Controls) to zoom in like OptiFine; scroll while zooming to zoom further in or out. The mouse turns slower while zoomed.",
                () -> MiscConfig.zoom, v -> { MiscConfig.zoom = v; MiscConfig.save(); }).with(
                toggle("Smooth", () -> MiscConfig.zoomSmooth, v -> { MiscConfig.zoomSmooth = v; MiscConfig.save(); })));
        modules.add(new Module("slotlock", 1, "Slot lock", "Press K (changeable under Controls) to lock or unlock the selected hotbar slot. A locked slot cannot be dropped with Q and shows a little padlock - no more accidentally dropped weapons.", null, null).with(
                new ActionOpt("Locked slots", "Unlock all", () -> { MiscConfig.lockedSlots = 0; MiscConfig.save(); })));
        modules.add(new Module("gallery", 2, "Screenshot gallery", "Your newest screenshots as thumbnails; click one to view it big, arrow keys to flip through, Delete removes it, a button opens the folder. /mc screenshots", null, null).with(
                openScreen("Screenshots", "Open gallery", ScreenshotGallery::new)));
        modules.add(new Module("calendar", 2, "SkyBlock calendar", "Today's SkyBlock date and time and countdowns to the next events: Spooky Festival, Traveling Zoo, Season of Jerry, New Year, Cult of the Fallen Star, Dark Auction, Jacob's Contest, mayor election. /mc calendar. Optional reminder 5 minutes before the big festivals.", null, null).with(
                toggle("Remind me 5 minutes before festivals", () -> MiscConfig.festivalReminders, v -> { MiscConfig.festivalReminders = v; MiscConfig.save(); }),
                openScreen("Calendar", "Open", SkyCalendar.CalendarScreen::new)));
        modules.add(new Module("backup", 2, "Backup", "Saves all MelonClient settings and data (HUD positions, achievements, drops, waypoints ...) as a zip in config/MelonClient-backups and opens the folder. To restore, unzip into your config folder. /mc backup", null, null).with(
                new ActionOpt("Settings and data", "Back up now", () -> ChatOut.send(net.minecraft.network.chat.Component.literal("\u00A7a[Melon] \u00A77" + Extras.backup())))));
        modules.add(new Module("changelog", 2, "What's new", "Everything that changed in the latest MelonClient versions. /mc changelog - after an update a chat line points here once.", null, null).with(
                openScreen("Changelog", "Open", ChangelogScreen::new)));
        modules.add(new Module("fortune", 2, "Daily fortune", "Once a day when you join SkyBlock the melon tells you your fortune for the day (and your companion says hi).",
                () -> MiscConfig.dailyFortune, v -> { MiscConfig.dailyFortune = v; MiscConfig.save(); }));
        modules.add(new Module("melongame", 2, "Melon Catcher", "A small arcade game: catch falling melons with the basket, golden ones are worth 5, rotten ones cost a life, it gets faster and faster. Highscore saved. /mc game. Bonus: ask the magic melon with /mc 8ball <question>.", null, null).with(
                openScreen("Play", "Play", MelonGameScreen::new)));
        modules.add(new Module("session", 2, "Session overview", "/mc session: this session at a glance - time on SkyBlock, coins and motes gained, coins per hour, rare drops, sea creatures, slayer bosses and achievements.", null, null).with(
                openScreen("This session", "Open", SessionStats.SessionScreen::new)));
        modules.add(new Module("healthbars", 3, "Health bars", "A health bar over every SkyBlock mob whose name shows its health: green, then yellow, then red.",
                () -> MiscConfig.healthBars, v -> { MiscConfig.healthBars = v; MiscConfig.save(); }));
        modules.add(new Module("pickups", 0, "Item pickups", "A small list next to the crosshair of what just came into or left your inventory (+64 Enchanted Hay Bale), fading out after a few seconds.",
                () -> MiscConfig.itemPickups, v -> { MiscConfig.itemPickups = v; MiscConfig.save(); }));
        modules.add(new Module("compactdamage", 3, "Compact damage", "Damage numbers over mobs in short form (1,234,567 becomes 1.23M); crits keep their stars with a gold-to-red fade.",
                () -> MiscConfig.compactDamage, v -> { MiscConfig.compactDamage = v; MiscConfig.save(); }));
        modules.add(new Module("rifthelpers", 2, "Rift helpers", "Enigma Soul waypoints (found ones disappear, /mc enigma), beams on the Effigies you still have to break in Stillgore Ch\u00E2teau, the parkour paths in the Mirrorverse and a big HEAL NOW warning when your health is low in the Ch\u00E2teau.", null, null).with(
                toggle("Warn at 2 minutes and 30 seconds of Rift time", () -> MiscConfig.riftTimeWarning, v -> { MiscConfig.riftTimeWarning = v; MiscConfig.save(); }),
                toggle("Enigma Soul waypoints", () -> MiscConfig.riftEnigma, v -> { MiscConfig.riftEnigma = v; MiscConfig.save(); }),
                toggle("Also show found souls (red)", () -> MiscConfig.riftEnigmaShowFound, v -> { MiscConfig.riftEnigmaShowFound = v; MiscConfig.save(); }),
                toggle("Effigy waypoints", () -> MiscConfig.riftEffigies, v -> { MiscConfig.riftEffigies = v; MiscConfig.save(); }),
                toggle("Mirrorverse paths", () -> MiscConfig.riftMirrorverse, v -> { MiscConfig.riftMirrorverse = v; MiscConfig.save(); }),
                toggle("Heal warning in the Ch\u00E2teau", () -> MiscConfig.riftHealWarning, v -> { MiscConfig.riftHealWarning = v; MiscConfig.save(); }),
                intCycle("Warn at", new int[]{2, 3, 4, 5, 6, 8, 10}, () -> MiscConfig.riftHealHearts, v -> { MiscConfig.riftHealHearts = v; MiscConfig.save(); }, v -> v + " hearts")));
        modules.add(new Module("drops", 2, "Drop reveals", "A rare drop gets a little show before you see it: the message is held back, a crate falls in, shakes and bursts, then the item appears big in its rarity colour with its price and how many you have had. You keep playing meanwhile. Hold Backspace to skip (changeable under Controls). Your drop book: /mc drops, a preview: /mc drops test.",
                () -> MiscConfig.drops, v -> { MiscConfig.drops = v; MiscConfig.save(); }).with(
                toggle("Own cutscene per source (slayers, mining, fishing, Diana, Garden, Rift ...)", () -> MiscConfig.dropsPerSource, v -> { MiscConfig.dropsPerSource = v; MiscConfig.save(); }),
                intCycle("Size", new int[]{70, 85, 100, 125, 150}, () -> MiscConfig.dropsSize, v -> { MiscConfig.dropsSize = v; MiscConfig.save(); }, v -> v + "%"),
                toggle("Short build-up", () -> MiscConfig.dropsShort, v -> { MiscConfig.dropsShort = v; MiscConfig.save(); }),
                toggle("Hold other chat while it plays (put back afterwards)", () -> MiscConfig.dropsHoldChat, v -> { MiscConfig.dropsHoldChat = v; MiscConfig.save(); }),
                toggle("Live prices (Hypixel Bazaar and NPC prices)", () -> MiscConfig.dropsPrices, v -> { MiscConfig.dropsPrices = v; MiscConfig.save(); }),
                toggle("Auction House prices (lowest BIN from Coflnet)", () -> MiscConfig.dropsCoflnet, v -> { MiscConfig.dropsCoflnet = v; MiscConfig.save(); }),
                intCycle("Only for drops worth at least", new int[]{0, 10_000, 50_000, 100_000, 500_000, 1_000_000, 5_000_000}, () -> MiscConfig.dropsMinPrice, v -> { MiscConfig.dropsMinPrice = v; MiscConfig.save(); }, v -> v == 0 ? "Every drop" : TrackerHud.fmt(v) + " coins"),
                toggle("Calm (no shaking or flashing)", () -> MiscConfig.dropsCalm, v -> { MiscConfig.dropsCalm = v; MiscConfig.save(); }),
                toggle("Show the skip hint", () -> MiscConfig.dropsShowHint, v -> { MiscConfig.dropsShowHint = v; MiscConfig.save(); }),
                intCycle("Volume", new int[]{0, 25, 50, 75, 100, 125, 150}, () -> MiscConfig.dropsVolume, v -> { MiscConfig.dropsVolume = v; MiscConfig.save(); }, v -> v + "%"),
                new ActionOpt("Preview", "Play a test drop", () -> { this.minecraft.gui.setScreen(null); Drops.test(DropScenes.Scene.values()[new java.util.Random().nextInt(DropScenes.Scene.values().length)]); }),
                openScreen("Your drops", "Drop book...", DropsScreen::new)));
        modules.add(new Module("achievements", 2, "Achievements", "MelonClient achievements about play time and the Rift: hours played, sessions, days in a row, time in the Rift, motes, punchcards and a few secret ones. A popup with a sound when you unlock one. All of them: /mc achievements.",
                () -> MiscConfig.achievements, v -> { MiscConfig.achievements = v; MiscConfig.save(); }).with(
                toggle("Popup and sound when you unlock one", () -> MiscConfig.achievementPopups, v -> { MiscConfig.achievementPopups = v; MiscConfig.save(); }),
                openScreen("All achievements and your progress", "Trophies...", AchievementsScreen::new)));
        modules.add(new Module("companion", 0, "Companion", "A little pixel buddy on your HUD. It celebrates rare drops, cheers on level ups, gets scared when you are hit, sleeps when you are AFK and loves pats (tap sneak twice).",
                () -> MiscConfig.petEnabled, v -> { MiscConfig.petEnabled = v; MiscConfig.save(); }).with(
                move(HudKind.PET),
                intCycle("Look", range(Companion.SKINS.length), () -> MiscConfig.petSkin, v -> { MiscConfig.petSkin = v; MiscConfig.save(); }, v -> Companion.SKINS[v]),
                intCycle("Accessory", range(Companion.ACCESSORIES.length), () -> FunConfig.c.petAccessory, v -> { FunConfig.c.petAccessory = v; FunConfig.save(); }, v -> Companion.ACCESSORIES[v]),
                toggle("Show name (/mc pet name <name>)", () -> FunConfig.c.petNameTag, v -> { FunConfig.c.petNameTag = v; FunConfig.save(); }),
                toggle("Speech bubbles", () -> MiscConfig.petBubbles, v -> { MiscConfig.petBubbles = v; MiscConfig.save(); }),
                new ActionOpt("Give it a pat", "Pat", Companion::pet)));
        modules.add(new Module("social", 0, "Social XP", "Coop Social XP, the gain since start and the time played.",
                () -> RkeConfig.showSocial, v -> RkeConfig.showSocial = v).with(move(HudKind.SOCIAL)));

        modules.add(new Module("race", 0, "Collection Race", "You against a rival in one collection, with a goal date.",
                () -> RaceConfig.enabled, v -> {
            RaceConfig.enabled = v;
            if (v) CollectionApi.raceRefreshNow();
        }).with(
                move(HudKind.RACE),
                openScreen("Collection, rival and goal date", "Race settings...", RacePage::new),
                new ActionOpt("Ask Elite again", "Update now", CollectionApi::raceRefreshNow),
                openScreen("You and the rival over time, as a graph", "History...", RaceGraphScreen::new),
                toggle("Rival forecast (when you overtake, from the speed of the last 7 days)", () -> RaceConfig.forecast, v -> { RaceConfig.forecast = v; RaceConfig.save(); })));

        modules.add(new Module("stalk", 0, "Stalking", "Shows if players are online and on which island. Needs a Hypixel API key.",
                () -> StalkConfig.enabled, v -> {
            StalkConfig.enabled = v;
            if (v) Stalker.refreshNow();
        }).with(
                openScreen("Players and API key", "Stalking settings...", StalkPage::new),
                toggle("Chat message when something changes", () -> StalkConfig.chatOnChange, v -> StalkConfig.chatOnChange = v),
                toggle("Share checks with the Companion app (fewer API calls)", () -> StalkConfig.syncWithApp, v -> StalkConfig.syncWithApp = v),
                move(HudKind.STALK),
                new ActionOpt("Check all players now", "Update now", Stalker::refreshNow)));

        modules.add(new Module("music", 0, "Music", "What is playing, with synced lyrics. Works with free Spotify.",
                () -> MusicConfig.enabled, v -> {
            MusicConfig.enabled = v;
            MusicManager.applyEnabled();
        }).with(
                toggle("Lyrics", () -> MusicConfig.showLyrics, v -> MusicConfig.showLyrics = v),
                toggle("Cover art", () -> MusicConfig.showArt, v -> MusicConfig.showArt = v),
                toggle("Colors from the cover", () -> MusicConfig.accentFromCover, v -> MusicConfig.accentFromCover = v),
                toggle("Profanity filter", () -> MusicConfig.profanityFilter, v -> MusicConfig.profanityFilter = v),
                intCycle("Lyric lines", new int[]{3, 5, 7}, () -> MusicConfig.lyricLines, v -> MusicConfig.lyricLines = v, v -> String.valueOf(v)),
                intCycle("Lyrics timing", new int[]{-500, -300, -100, 0, 100, 300, 500}, () -> MusicConfig.lyricOffsetMs,
                        v -> MusicConfig.lyricOffsetMs = v, v -> (v > 0 ? "+" : "") + v + " ms"),
                move(HudKind.MUSIC),
                new ActionOpt("Previous song", "|<", () -> MusicManager.send("previous")),
                new ActionOpt("Play or pause", "Play / pause", () -> MusicManager.send("playpause")),
                new ActionOpt("Next song", ">|", () -> MusicManager.send("next"))));

        modules.add(new Module("scoreboard", 0, "Scoreboard", "The SkyBlock sidebar with your lines, order and look.",
                () -> ScoreboardConfig.enabled, v -> ScoreboardConfig.enabled = v).with(
                toggle("Hide the vanilla scoreboard", () -> ScoreboardConfig.hideVanilla, v -> ScoreboardConfig.hideVanilla = v),
                toggle("Also outside SkyBlock", () -> ScoreboardConfig.outsideSkyBlock, v -> ScoreboardConfig.outsideSkyBlock = v),
                toggle("Hide while Tab is held", () -> ScoreboardConfig.hideWhenTab, v -> ScoreboardConfig.hideWhenTab = v),
                toggle("Hide while chat is open", () -> ScoreboardConfig.hideWhenChat, v -> ScoreboardConfig.hideWhenChat = v),
                toggle("Hide with F3", () -> ScoreboardConfig.hideWhenF3, v -> ScoreboardConfig.hideWhenF3 = v),
                toggle("Text shadow", () -> ScoreboardConfig.textShadow, v -> ScoreboardConfig.textShadow = v),
                toggle("MelonClient as the title (off: the Hypixel title or your own)", () -> ScoreboardConfig.melonTitle, v -> { ScoreboardConfig.melonTitle = v; ScoreboardConfig.save(); }),
                toggle("Show logo in front of the title", () -> ScoreboardConfig.showLogo, v -> ScoreboardConfig.showLogo = v),
                toggle("Pixel frame with the MelonClient logo (the frame logo is the title)", () -> ScoreboardConfig.frame, v -> { ScoreboardConfig.frame = v; ScoreboardConfig.save(); }),
                intCycle("Numbers", new int[]{0, 1, 2}, () -> ScoreboardConfig.numberFormat, v -> ScoreboardConfig.numberFormat = v,
                        v -> new String[]{"As on Hypixel", "Short", "Long"}[v]),
                intCycle("Text align", alignments, () -> ScoreboardConfig.textAlign, v -> ScoreboardConfig.textAlign = v, v -> alignNames[v]),
                intCycle("Title align", alignments, () -> ScoreboardConfig.titleAlign, v -> ScoreboardConfig.titleAlign = v, v -> alignNames[v]),
                new SliderOpt("Line spacing", 0, 6, () -> ScoreboardConfig.lineSpacing, v -> ScoreboardConfig.lineSpacing = v, " px"),
                toggle("Hide separators at the top and bottom", () -> ScoreboardConfig.hideEdgeSeparators, v -> ScoreboardConfig.hideEdgeSeparators = v),
                toggle("Condense double separators", () -> ScoreboardConfig.condenseSeparators, v -> ScoreboardConfig.condenseSeparators = v),
                toggle("24-hour real time", () -> ScoreboardConfig.time24h, v -> ScoreboardConfig.time24h = v),
                move(HudKind.SCOREBOARD),
                openScreen("Which lines, in which order", "Lines...", ScoreboardLinesPage::new),
                openScreen("Title, footer and accent color", "Texts...", ScoreboardTextPage::new)));

        modules.add(new Module("invhud", 0, "Inventory HUD", "Health, mana, equipment, armor, inventory and hotbar.",
                () -> RkeConfig.invEnabled, v -> RkeConfig.invEnabled = v).with(
                toggle("Only on SkyBlock", () -> RkeConfig.invOnlySkyBlock, v -> RkeConfig.invOnlySkyBlock = v),
                toggle("Hide the vanilla hotbar", () -> RkeConfig.hideHotbar, v -> RkeConfig.hideHotbar = v),
                toggle("Hide hearts, xp bar, action bar", () -> RkeConfig.hideVanillaBars, v -> RkeConfig.hideVanillaBars = v),
                toggle("Rarity frames", () -> RkeConfig.rarityBorders, v -> RkeConfig.rarityBorders = v),
                toggle("Ability cooldown timers", () -> RkeConfig.abilityTimers, v -> RkeConfig.abilityTimers = v),
                toggle("Weird(er) Tuba: green R when ready, 20s countdown when Howl used mana", () -> RkeConfig.tubaTimer, v -> RkeConfig.tubaTimer = v),
                move(HudKind.INVENTORY)));

        // ---- Inventory ----
        modules.add(new Module("invscreen", 1, "Inventory screen", "The inventory (key E) with equipment and menu buttons, with the big MelonClient logo above it.",
                () -> RkeConfig.customInventory, v -> RkeConfig.customInventory = v).with(
                toggle("Big MelonClient logo above the inventory", () -> MiscConfig.invLogo, v -> { MiscConfig.invLogo = v; MiscConfig.save(); }),
                toggle("Title bar (MELON CLIENT and INVENTORY)", () -> MiscConfig.invTitle, v -> { MiscConfig.invTitle = v; MiscConfig.save(); }),
                toggle("Co-op mode: \"x Partner\" after the logo (name: /mc coop <name>)", () -> MiscConfig.coopMode, v -> { MiscConfig.coopMode = v; MiscConfig.save(); })));
        modules.add(new Module("invbuttons", 1, "Inventory buttons", "Buttons around the inventory that run a command. Edit them with the + in the corner of the inventory.",
                () -> InvButtonsConfig.enabled, v -> InvButtonsConfig.enabled = v).with(
                new ActionOpt("Open the inventory in edit mode", "Edit buttons", () -> {
                    if (this.minecraft.player != null) {
                        InvButtons.editMode = true;
                        this.minecraft.gui.setScreen(new RiftInventoryScreen(this.minecraft.player));
                    }
                }),
                new ActionOpt("Delete all inventory buttons", "Delete all", () -> {
                    InvButtonsConfig.buttons.clear();
                    InvButtonsConfig.save();
                })));
        modules.add(new Module("menus", 1, "Menus", "SkyBlock menu, sacks, skills and all chest menus in this style.",
                () -> RkeConfig.customMenus, v -> RkeConfig.customMenus = v));
        modules.add(new Module("storage", 1, "Storage overlay", "All ender chest pages and backpacks in one scrollable screen.",
                () -> RkeConfig.storageOverlay, v -> RkeConfig.storageOverlay = v).with(
                intCycle("GUI size while open", new int[]{0, 1, 2, 3, 4}, () -> RkeConfig.storageGuiScale,
                        v -> RkeConfig.storageGuiScale = v, v -> v == 0 ? "Like the game" : "Scale " + v),
                new ActionOpt("Look at the saved pages anywhere", "Open", () -> {
                    var me = this.minecraft.player;
                    if (me != null) this.minecraft.gui.setScreen(new StorageScreen(me.inventoryMenu, me.getInventory(), Component.literal("Storage")));
                })));

        // ---- Tools ----
        modules.add(new Module("wrapped", 2, "Melon Wrapped", "Your year in SkyBlock as a story (like Spotify Wrapped): playtime, favorite places and warps, collections, music, drops. Ready from 31.12., or look at your year so far at any time. All data stays on your computer.",
                () -> MiscConfig.wrappedCollect, v -> MiscConfig.wrappedCollect = v).with(
                openScreen("Your year so far", "Open", WrappedScreen::new)));
        modules.add(new Module("motes", 2, "Motes prices", "The Motes Grubber price in the item tooltip (per item and for the stack). Prices from the Hypixel item list, refreshed every 6 hours.",
                () -> MiscConfig.motesTooltip, v -> MiscConfig.motesTooltip = v).with(
                new SliderOpt("McGrubber Burgers eaten (+5 % each)", 0, 5, () -> MiscConfig.motesBurgers, v -> MiscConfig.motesBurgers = v, "")));
        modules.add(new Module("updater", 2, "Auto updater", "Looks for a new MelonClient release on GitHub when the game starts. With automatic install the new version is downloaded and active after the next restart.",
                () -> MiscConfig.updateCheck, v -> MiscConfig.updateCheck = v).with(
                toggle("Install updates automatically", () -> MiscConfig.updateInstall, v -> MiscConfig.updateInstall = v),
                new ActionOpt("Check now (and install)", "Check", () -> AutoUpdater.check(true))));
        modules.add(new Module("timestamps", 4, "Timestamps", "The time in front of every chat message, in grey.", null, null).with(
                intCycle("Timestamps", new int[]{0, 1, 2, 3}, () -> MiscConfig.chatTimestamps, v -> { MiscConfig.chatTimestamps = v; MiscConfig.save(); }, v -> v == 0 ? "Off" : v == 1 ? "14:05" : v == 2 ? "14:05:09" : "2:05 PM")));
        modules.add(new Module("chatfilters", 4, "Spam filters and reminders", "Hides SkyBlock chat spam you pick (ability cooldowns, hits of Implosion and friends, Autopet, heals, teleport pads ...), reminds you a minute before the Dark Auction and every Jacob's Contest, and /mc coords sends your position to the chat.", null, null).with(
                toggle("Hide: Ability cooldowns", ChatFilters.Filter.COOLDOWN::on, ChatFilters.Filter.COOLDOWN::set),
                toggle("Hide: Implosion, Molten Wave, Spirit Sceptre hits", ChatFilters.Filter.HITS::on, ChatFilters.Filter.HITS::set),
                toggle("Hide: Autopet", ChatFilters.Filter.AUTOPET::on, ChatFilters.Filter.AUTOPET::set),
                toggle("Hide: Heal messages", ChatFilters.Filter.HEAL::on, ChatFilters.Filter.HEAL::set),
                toggle("Hide: Teleport pads", ChatFilters.Filter.TELEPORT::on, ChatFilters.Filter.TELEPORT::set),
                toggle("Hide: Blocks in the way", ChatFilters.Filter.BLOCKS::on, ChatFilters.Filter.BLOCKS::set),
                toggle("Hide: Combo messages", ChatFilters.Filter.COMBO::on, ChatFilters.Filter.COMBO::set),
                toggle("Hide: Show-off messages", ChatFilters.Filter.SHOWOFF::on, ChatFilters.Filter.SHOWOFF::set),
                toggle("Hide: Not enough mana", ChatFilters.Filter.MANA::on, ChatFilters.Filter.MANA::set),
                toggle("Dark Auction reminder", () -> MiscConfig.remindDarkAuction, v -> { MiscConfig.remindDarkAuction = v; MiscConfig.save(); }),
                toggle("Jacob's Contest reminder", () -> MiscConfig.remindJacob, v -> { MiscConfig.remindJacob = v; MiscConfig.save(); })));
        modules.add(new Module("chat_split", 4, "Split Chat", "Extra chat windows and tabs for different messages. Tabs sit above the chat (All, Party, Guild ...), each with its own rules. A tab can also get its own window. Click + in the tab bar or the button below to edit them.",
                () -> de.example.riftkingextras.chat.ChatSettings.d.splitChat, v -> { de.example.riftkingextras.chat.ChatSettings.d.splitChat = v; de.example.riftkingextras.chat.ChatSettings.save(); de.example.riftkingextras.chat.ChatCore.refresh(); }).with(
                openScreen("Tabs, their rules and windows", "Edit tabs...", p -> new de.example.riftkingextras.chat.ChatTabsScreen(p, false))));
        modules.add(new Module("chat_heads", 4, "Chat Heads", "Player heads next to their messages.",
                () -> de.example.riftkingextras.chat.ChatSettings.d.chatHeads, v -> { de.example.riftkingextras.chat.ChatSettings.d.chatHeads = v; de.example.riftkingextras.chat.ChatSettings.save(); de.example.riftkingextras.chat.ChatCore.rebuildAll(); }));
        modules.add(new Module("chat_smooth", 4, "Smooth Chat", "New messages slide in.",
                () -> de.example.riftkingextras.chat.ChatSettings.d.smoothChat, v -> { de.example.riftkingextras.chat.ChatSettings.d.smoothChat = v; de.example.riftkingextras.chat.ChatSettings.save(); }));
        modules.add(new Module("chat_look", 4, "Window look", "Look of the main chat window. Each tab window has its own look: Chat tabs editor, tab, Window look. Move the main window by dragging the tab bar (also over the tabs), resize it with the corner above the top right (in the open chat).", null, null).with(
                new SliderOpt("Background", 0, 100, () -> de.example.riftkingextras.chat.ChatSettings.d.main.background, v -> { de.example.riftkingextras.chat.ChatSettings.d.main.background = v; de.example.riftkingextras.chat.ChatSettings.save(); }, " %"),
                new SliderOpt("Rounded corners", 0, 4, () -> de.example.riftkingextras.chat.ChatSettings.d.main.roundedCorners, v -> { de.example.riftkingextras.chat.ChatSettings.d.main.roundedCorners = v; de.example.riftkingextras.chat.ChatSettings.save(); }, " px"),
                toggle("Melon style (dark window with accent border)", () -> de.example.riftkingextras.chat.ChatSettings.d.main.rkeStyle, v -> { de.example.riftkingextras.chat.ChatSettings.d.main.rkeStyle = v; de.example.riftkingextras.chat.ChatSettings.save(); }),
                toggle("New messages on top (instead of the bottom)", () -> de.example.riftkingextras.chat.ChatSettings.d.main.newestOnTop, v -> { de.example.riftkingextras.chat.ChatSettings.d.main.newestOnTop = v; de.example.riftkingextras.chat.ChatSettings.save(); }),
                toggle("Show window (background)", () -> de.example.riftkingextras.chat.ChatSettings.d.main.showWindow, v -> { de.example.riftkingextras.chat.ChatSettings.d.main.showWindow = v; de.example.riftkingextras.chat.ChatSettings.save(); }),
                toggle("Show tabs while the chat is closed", () -> de.example.riftkingextras.chat.ChatSettings.d.showTabs, v -> { de.example.riftkingextras.chat.ChatSettings.d.showTabs = v; de.example.riftkingextras.chat.ChatSettings.save(); }),
                toggle("Lock window (no moving or resizing)", () -> de.example.riftkingextras.chat.ChatSettings.d.main.lockWindow, v -> { de.example.riftkingextras.chat.ChatSettings.d.main.lockWindow = v; de.example.riftkingextras.chat.ChatSettings.save(); }),
                toggle("Align text right", () -> de.example.riftkingextras.chat.ChatSettings.d.main.alignRight, v -> { de.example.riftkingextras.chat.ChatSettings.d.main.alignRight = v; de.example.riftkingextras.chat.ChatSettings.save(); }),
                toggle("Use font shadow", () -> de.example.riftkingextras.chat.ChatSettings.d.main.fontShadow, v -> { de.example.riftkingextras.chat.ChatSettings.d.main.fontShadow = v; de.example.riftkingextras.chat.ChatSettings.save(); }),
                new ActionOpt("Window position and width", "Reset", () -> { de.example.riftkingextras.chat.ChatSettings.d.offsetX = 0; de.example.riftkingextras.chat.ChatSettings.d.offsetY = 0; de.example.riftkingextras.chat.ChatSettings.d.mainWidth = 0; de.example.riftkingextras.chat.ChatSettings.save(); try { net.minecraft.client.Minecraft.getInstance().gui.hud.getChat().rescaleChat(); } catch (Throwable ignored) {} })));
        modules.add(new Module("chat_highlights", 4, "Highlights", "Color, sound or hide messages that match your rules. By default your name is highlighted with a sound.",
                () -> de.example.riftkingextras.chat.ChatSettings.d.highlights, v -> { de.example.riftkingextras.chat.ChatSettings.d.highlights = v; de.example.riftkingextras.chat.ChatSettings.save(); de.example.riftkingextras.chat.ChatCore.clearHighlightCache(); }).with(
                openScreen("Highlight rules", "Edit rules...", p -> new de.example.riftkingextras.chat.ChatTabsScreen(p, true))));
        modules.add(new Module("chat_stack", 4, "Stack Duplicates", "Repeated messages show up once with a counter (x2, x3 ...).",
                () -> de.example.riftkingextras.chat.ChatSettings.d.stackDuplicates, v -> { de.example.riftkingextras.chat.ChatSettings.d.stackDuplicates = v; de.example.riftkingextras.chat.ChatSettings.save(); }));
        modules.add(new Module("chat_history", 4, "Longer History", "Keep more messages to scroll back to (vanilla: 100).",
                () -> de.example.riftkingextras.chat.ChatSettings.d.longerHistory, v -> { de.example.riftkingextras.chat.ChatSettings.d.longerHistory = v; de.example.riftkingextras.chat.ChatSettings.save(); }).with(
                intCycle("Messages kept", new int[]{250, 500, 1000, 2500, 5000, 10000}, () -> de.example.riftkingextras.chat.ChatSettings.d.historySize, v -> { de.example.riftkingextras.chat.ChatSettings.d.historySize = v; de.example.riftkingextras.chat.ChatSettings.save(); }, v -> String.valueOf(v))));
        modules.add(new Module("chat_keep", 4, "Keep When Leaving", "Your chat stays when you leave a world or server.",
                () -> de.example.riftkingextras.chat.ChatSettings.d.keepWhenLeaving, v -> { de.example.riftkingextras.chat.ChatSettings.d.keepWhenLeaving = v; de.example.riftkingextras.chat.ChatSettings.save(); }));
        modules.add(new Module("chat_search", 4, "Search", "Find any message in your chat: the magnifier in the tab bar or Ctrl+F in the open chat.",
                () -> de.example.riftkingextras.chat.ChatSettings.d.search, v -> { de.example.riftkingextras.chat.ChatSettings.d.search = v; de.example.riftkingextras.chat.ChatSettings.save(); de.example.riftkingextras.chat.ChatCore.refresh(); }));
        modules.add(new Module("chat_copy", 4, "Click To Copy", "Hold a key and click a message to copy it.",
                () -> de.example.riftkingextras.chat.ChatSettings.d.clickToCopy, v -> { de.example.riftkingextras.chat.ChatSettings.d.clickToCopy = v; de.example.riftkingextras.chat.ChatSettings.save(); }).with(
                intCycle("Key", new int[]{0, 1}, () -> de.example.riftkingextras.chat.ChatSettings.d.copyModifier, v -> { de.example.riftkingextras.chat.ChatSettings.d.copyModifier = v; de.example.riftkingextras.chat.ChatSettings.save(); }, v -> v == 1 ? "Alt" : "Ctrl")));
        modules.add(new Module("chat_select", 4, "Text Selection", "Drag over messages to select and copy text (copied when you let go, or with Ctrl+C).",
                () -> de.example.riftkingextras.chat.ChatSettings.d.textSelection, v -> { de.example.riftkingextras.chat.ChatSettings.d.textSelection = v; de.example.riftkingextras.chat.ChatSettings.save(); }));
        modules.add(new Module("chat_menu", 4, "Message Menu", "Hover a message and click the dots (or right-click it) for quick actions: copy, message, highlight or hide the player, delete.",
                () -> de.example.riftkingextras.chat.ChatSettings.d.messageMenu, v -> { de.example.riftkingextras.chat.ChatSettings.d.messageMenu = v; de.example.riftkingextras.chat.ChatSettings.save(); }));
        modules.add(new Module("chat_bottom", 4, "Chat at the bottom", "While the chat is closed (new messages, peeking) the newest message sits at the very bottom left. When you open the chat (T) the messages slide back up above the input line.",
                () -> de.example.riftkingextras.chat.ChatSettings.d.bottomWhenClosed, v -> { de.example.riftkingextras.chat.ChatSettings.d.bottomWhenClosed = v; de.example.riftkingextras.chat.ChatSettings.save(); }).with(
                intCycle("Gap to the screen edge", new int[]{0, 1, 2, 3, 4, 6, 8, 10, 12, 16, 20}, () -> de.example.riftkingextras.chat.ChatSettings.d.bottomGap, v -> { de.example.riftkingextras.chat.ChatSettings.d.bottomGap = v; de.example.riftkingextras.chat.ChatSettings.save(); }, v -> v + " px")));
        modules.add(new Module("chat_peek", 4, "Peek Chat", "Hold a key to see the full chat while playing. Key: Z (change it in Controls, MelonClient Chat).",
                () -> de.example.riftkingextras.chat.ChatSettings.d.peekChat, v -> { de.example.riftkingextras.chat.ChatSettings.d.peekChat = v; de.example.riftkingextras.chat.ChatSettings.save(); }));
        modules.add(new Module("rkelook", 3, "Melon Look", "Minecraft in the MelonClient style. Every part has its own switch: the screen filter (Off, Soft or Strong, with outlines), Melon hotbar, hearts, XP bar, crosshair and block cracks, Rift textures, pixel font, glowing particles, camera feel and UI sounds.",
                null, null).with(
                intCycle("Screen filter", new int[]{0, 1, 2}, () -> !MiscConfig.lookFilter ? 0 : MiscConfig.lookStrong ? 2 : 1,
                        v -> { MiscConfig.lookFilter = v > 0; if (v > 0) MiscConfig.lookStrong = v == 2; MiscConfig.save(); },
                        v -> v == 0 ? "Off" : v == 1 ? "Soft" : "Strong"),
                toggle("Outlines around blocks and mobs (with the screen filter)", () -> MiscConfig.lookOutline, v -> { MiscConfig.lookOutline = v; MiscConfig.save(); }),
                toggle("Melon hotbar, hearts, XP bar, crosshair and block cracks (reloads the textures)", RkeLook::uiPackOn, RkeLook::setUiPack),
                toggle("Rift textures: everything recolored like the Rift (reloads the textures)", () -> MiscConfig.lookTextures, RiftTextures::set),
                toggle("Melon pixel font for all text (reloads the textures)", RkeLook::fontPackOn, RkeLook::setFontPack),
                toggle("Grey text shadow under dark text (instead of black)", () -> MiscConfig.softShadows, v -> { MiscConfig.softShadows = v; MiscConfig.save(); }),
                toggle("Hoppers, droppers, shulker boxes and vanilla chests as a Melon panel", () -> MiscConfig.lookChests, v -> { MiscConfig.lookChests = v; MiscConfig.save(); }),
                toggle("Glowing particles", () -> MiscConfig.lookParticles, v -> { MiscConfig.lookParticles = v; MiscConfig.save(); }),
                toggle("Violet hit flash on mobs (after a restart)", () -> MiscConfig.lookHitColor, v -> { MiscConfig.lookHitColor = v; MiscConfig.save(); }),
                toggle("Camera leans when you strafe", () -> MiscConfig.camLean, v -> { MiscConfig.camLean = v; MiscConfig.save(); }),
                toggle("Camera shakes when you get hit", () -> MiscConfig.camShake, v -> { MiscConfig.camShake = v; MiscConfig.save(); }),
                toggle("Amethyst chime instead of the button click", () -> MiscConfig.uiSounds, v -> { MiscConfig.uiSounds = v; MiscConfig.save(); })));
        modules.add(new Module("stylizedchat", 4, "Stylized chat", "Party, Guild, Officer, Co-op, Friend and NPC prefixes become small colored badges, and player names become a badge in the color of their rank: no rank gray, VIP/VIP+ green, MVP/MVP+ blue, MVP++ gold, YouTube and staff red.",
                () -> MiscConfig.stylizedChat, v -> { MiscConfig.stylizedChat = v; MiscConfig.save(); }).with(
                toggle("Chat prefixes (Party, Guild, Co-op, NPC ...)", () -> MiscConfig.stylizedChatPrefixes, v -> { MiscConfig.stylizedChatPrefixes = v; MiscConfig.save(); }),
                toggle("Player names in rank color", () -> MiscConfig.stylizedChatNames, v -> { MiscConfig.stylizedChatNames = v; MiscConfig.save(); }),
                toggle("Hide the rank, only show the stylized name", () -> MiscConfig.stylizedChatHideRank, v -> { MiscConfig.stylizedChatHideRank = v; MiscConfig.save(); }),
                toggle("Hide guild ranks after the name (e.g. [C], [FISH])", () -> MiscConfig.stylizedChatHideGuildRank, v -> { MiscConfig.stylizedChatHideGuildRank = v; MiscConfig.save(); }),
                toggle("Hide emblems (symbols between SkyBlock level and name, also Ironman)", () -> MiscConfig.stylizedChatHideEmblems, v -> { MiscConfig.stylizedChatHideEmblems = v; MiscConfig.save(); }),
                toggle("Align names after the SkyBlock level ([5] like [305])", () -> MiscConfig.stylizedChatAlignLevels, v -> { MiscConfig.stylizedChatAlignLevels = v; MiscConfig.save(); }),
                toggle("White text for players without rank (instead of gray)", () -> MiscConfig.stylizedChatWhiteText, v -> { MiscConfig.stylizedChatWhiteText = v; MiscConfig.save(); })));
        modules.add(new Module("blendframes", 3, "Blend Frames", "Smoother motion: a blended frame is shown after every real frame (2x) or every other one (1.5x). Helps when your FPS is below the monitor's refresh rate. It does not add real FPS. F8 toggles it (rebindable). Based on Blend Frames by Brunu (MIT).",
                () -> de.example.riftkingextras.blendframes.BlendConfig.mode != de.example.riftkingextras.blendframes.BlendMode.OFF,
                v -> { de.example.riftkingextras.blendframes.BlendConfig.mode = v ? de.example.riftkingextras.blendframes.BlendMode.X2 : de.example.riftkingextras.blendframes.BlendMode.OFF; de.example.riftkingextras.blendframes.BlendConfig.save(); }).with(
                intCycle("Frames", new int[]{1, 2}, () -> de.example.riftkingextras.blendframes.BlendConfig.mode == de.example.riftkingextras.blendframes.BlendMode.X1_5 ? 1 : 2,
                        v -> { if (de.example.riftkingextras.blendframes.BlendConfig.mode != de.example.riftkingextras.blendframes.BlendMode.OFF) { de.example.riftkingextras.blendframes.BlendConfig.mode = v == 1 ? de.example.riftkingextras.blendframes.BlendMode.X1_5 : de.example.riftkingextras.blendframes.BlendMode.X2; de.example.riftkingextras.blendframes.BlendConfig.save(); } },
                        v -> v == 1 ? "1.5x" : "2x"),
                toggle("Only when needed (FPS below refresh rate)", () -> de.example.riftkingextras.blendframes.BlendConfig.auto, v -> { de.example.riftkingextras.blendframes.BlendConfig.auto = v; de.example.riftkingextras.blendframes.BlendConfig.save(); }),
                toggle("Camera reprojection (no double image when turning)", () -> de.example.riftkingextras.blendframes.BlendConfig.reprojection, v -> { de.example.riftkingextras.blendframes.BlendConfig.reprojection = v; de.example.riftkingextras.blendframes.BlendConfig.save(); })));
        modules.add(new Module("doomscroll", 2, "Doomscroll and browser", "YouTube Shorts, Reels and TikTok in portrait (Doomscroll), or a normal 16:9 browser in the HUD. The mode decides which one is on the screen. Doomscroll: ] editor, \\ show/hide. Browser: B (rebindable), /mc browser. Switched off: nothing is shown or played, and its keys do nothing.",
                () -> MiscConfig.doomscrollEnabled, v -> {
                    MiscConfig.doomscrollEnabled = v;
                    MiscConfig.save();
                    if (!v) {
                        try { de.example.riftkingextras.doomscroll.DoomscrollingClient.controller().hideAndPause(); } catch (Throwable ignored) {}
                        try { RkeBrowser.pauseMedia(); } catch (Throwable ignored) {}
                    }
                }).with(
                intCycle("Mode", new int[]{0, 1}, () -> MiscConfig.browserMode ? 1 : 0, v -> RkeBrowser.setMode(v == 1), i -> i == 1 ? "Browser (16:9)" : "Doomscroll (portrait)"),
                openScreen("Shorts editor: platform, position, size, sign in", "Doomscroll...", de.example.riftkingextras.doomscroll.DoomscrollingClient::createScreen),
                openScreen("The browser, big and usable", "Browser...", RkeBrowserScreen::new),
                toggle("Browser window in the HUD (browser mode)", () -> MiscConfig.browserHud, v -> MiscConfig.browserHud = v),
                new SliderOpt("Browser window width", 120, 800, () -> MiscConfig.browserHudWidth, v -> MiscConfig.browserHudWidth = v, " px")));
        modules.add(new Module("dyes", 2, "Dyes", "Dye tracking from DyeAddons: drops, progress, rotation, calculators, guides and statistics for every dye. Also /dyeaddons.", null, null).with(
                openScreen("Your dyes with progress, guide, calculator and statistics", "Dye menu", de.example.riftkingextras.dyes.RkeDyes::menu),
                openScreen("All dye settings (overlays, messages, sounds, QoL timers)", "Settings", de.example.riftkingextras.dyes.RkeDyes::settings),
                new ActionOpt("Position of the dye overlays", "Move overlays",
                        () -> this.minecraft.gui.setScreen(de.example.riftkingextras.dyes.RkeDyes.moveOverlays()))));
        modules.add(new Module("keybinds", 2, "Command Keybinds", "Press a key to run commands like /wardrobe or /warp garden.",
                () -> KeybindConfig.enabled, v -> KeybindConfig.enabled = v).with(
                openScreen("Your keybinds (" + KeybindConfig.binds.size() + ")", "Edit keybinds...", KeybindsPage::new),
                toggle("Allow all binds while a menu is open", () -> KeybindConfig.allowAllInGui, v -> KeybindConfig.allowAllInGui = v)));

        modules.add(new Module("rejoin", 2, "Auto Rejoin", "Back to SkyBlock after a kick to lobby or Limbo, reconnect after a disconnect. A grey area of the Hypixel rules.",
                () -> RkeConfig.rejoinEnabled, v -> RkeConfig.rejoinEnabled = v).with(
                intCycle("After rejoining, go to", new int[]{0, 1, 2}, () -> RkeConfig.rejoinDestination,
                        v -> RkeConfig.rejoinDestination = v, v -> new String[]{"Stay in the hub", "Garden", "Your island"}[v]),
                toggle("Auto reconnect when kicked from the server", () -> RkeConfig.rejoinReconnect, v -> RkeConfig.rejoinReconnect = v),
                toggle("Sound when back on SkyBlock", () -> RkeConfig.rejoinSound, v -> RkeConfig.rejoinSound = v),
                new SliderOpt("Lobby delay (from Limbo, before /play skyblock)", 1, 30, () -> RkeConfig.rejoinLobbyDelay,
                        v -> RkeConfig.rejoinLobbyDelay = v, " s"),
                new SliderOpt("SkyBlock rejoin delay (after the kick)", 1, 60, () -> RkeConfig.rejoinSkyblockDelay,
                        v -> RkeConfig.rejoinSkyblockDelay = v, " s"),
                new SliderOpt("Island / Garden warp delay", 1, 30, () -> RkeConfig.rejoinWarpDelay,
                        v -> RkeConfig.rejoinWarpDelay = v, " s"),
                new SliderOpt("Reconnect delay (after a disconnect)", 5, 120, () -> RkeConfig.rejoinReconnectDelay,
                        v -> RkeConfig.rejoinReconnectDelay = v, " s")));

        modules.add(new Module("elite", 2, "Elite data", "Collections, rank, Social XP and the race are updated every 5 minutes.", null, null).with(
                new ActionOpt("Update everything now", "Sync now", CollectionApi::syncNow),
                new ActionOpt("Clear the session gain and all timers", "Reset session", CollectionTracker::resetSession)));

        // ---- Fixes ----
        modules.add(new Module("cursor", 5, "Keep cursor position", "Keep the mouse where it was when Minecraft briefly closes and reopens an inventory.",
                () -> MiscConfig.keepCursor, v -> MiscConfig.keepCursor = v).with(
                new SliderOpt("Duration", 1, 5, () -> MiscConfig.cursorSeconds, v -> MiscConfig.cursorSeconds = v, " s")));
        modules.add(new Module("vanillaui", 5, "Vanilla interface", "Hide the recipe book, Shortbow cooldowns and status effects.", null, null).with(
                toggle("Hide the recipe book (inventory, on SkyBlock)", () -> MiscConfig.hideRecipeBook, v -> MiscConfig.hideRecipeBook = v),
                toggle("Hide Shortbow cooldowns", () -> MiscConfig.hideShortbowCooldown, v -> MiscConfig.hideShortbowCooldown = v),
                toggle("Hide status effects (top right)", () -> MiscConfig.hideStatusEffects, v -> MiscConfig.hideStatusEffects = v)));
        modules.add(new Module("menubuttons", 5, "Menu buttons", "Hide buttons of the title screen and the pause menu, and add Join Hypixel.",
                () -> MiscConfig.hideButtons, v -> MiscConfig.hideButtons = v).with(
                openScreen("Which buttons are hidden", "Buttons...", HiddenButtonsPage::new),
                toggle("\"Join Hypixel\" button on the title screen", () -> MiscConfig.joinHypixelButton, v -> MiscConfig.joinHypixelButton = v)));
        modules.add(new Module("entities", 5, "Entity fixes", "Hide dead entities, glitch mobs and bugged nameplates on SkyBlock.", null, null).with(
                toggle("Hide dead entities (death animation)", () -> MiscConfig.hideDeadEntities, v -> MiscConfig.hideDeadEntities = v),
                toggle("Hide glitch mobs (mob player models without nameplate)", () -> MiscConfig.hideGlitchMobs, v -> MiscConfig.hideGlitchMobs = v),
                toggle("Hide bugged nameplates (no mob under them)", () -> MiscConfig.hideBuggedNameplates, v -> MiscConfig.hideBuggedNameplates = v)));
        modules.add(new Module("crops", 5, "No crop rotation", "Draw crops without the random offset and rotation based on their position.",
                () -> MiscConfig.noCropRotation, v -> MiscConfig.noCropRotation = v).with(
                intCycle("Location", new int[]{0, 1}, () -> MiscConfig.cropLocation, v -> MiscConfig.cropLocation = v,
                        v -> v == 0 ? "Only in the Garden" : "Everywhere")));
        modules.add(new Module("deathsound", 5, "Death sound", "Play a sound when you die on SkyBlock.",
                () -> MiscConfig.deathSound, v -> MiscConfig.deathSound = v).with(
                intCycle("Sound", new int[]{0, 1, 2, 3}, () -> MiscConfig.deathSoundType, v -> MiscConfig.deathSoundType = v,
                        v -> new String[]{"Anvil", "Wither", "Ghast", "Blaze"}[v]),
                new SliderOpt("Volume", 0, 100, () -> MiscConfig.deathVolume, v -> MiscConfig.deathVolume = v, ""),
                new ActionOpt("Hear it", "Test", () -> MiscFeatures.playDeathSound(this.minecraft))));
        modules.add(new Module("serverpacks", 5, "Keep server resource packs", "No loading screen when a server sends a pack you already have loaded; the SkyBlock pack stays loaded between servers.",
                () -> MiscConfig.keepServerPacks, v -> MiscConfig.keepServerPacks = v).with(
                toggle("Accept server resource packs automatically (Proceed)", () -> MiscConfig.autoAcceptPacks, v -> { MiscConfig.autoAcceptPacks = v; MiscConfig.save(); })));
        modules.add(new Module("noloading", 5, "No loading screen", "No \"Loading terrain\" screen when you join a server or warp: you see the world right away while it loads (singleplayer keeps the normal screen).",
                () -> MiscConfig.noLoadingScreen, v -> MiscConfig.noLoadingScreen = v));
        modules.add(new Module("solidtooltips", 5, "Solid tooltips", "Item tooltips get a fully opaque background instead of the slightly see-through one.",
                () -> MiscConfig.solidTooltips, v -> MiscConfig.solidTooltips = v));
        modules.add(new Module("crosshair", 5, "Centered crosshair", "Fix the vanilla crosshair being slightly off-center.",
                () -> MiscConfig.centeredCrosshair, v -> MiscConfig.centeredCrosshair = v));

        // ---- Visuals ----
        modules.add(new Module("mainmenu", 3, "Main menu", "Replace the Minecraft main menu with a menu in the style of an own client.",
                () -> MiscConfig.customTitleScreen, v -> MiscConfig.customTitleScreen = v));

        modules.add(new Module("betterf3", 3, "Better F3", "A clearer, colored F3 screen with modules you can order, color and switch off (like BetterF3).",
                () -> F3Config.enabled, v -> F3Config.enabled = v).with(
                openScreen("Modules, colors, lines, animation", "F3 settings...", F3Page::new),
                toggle("Open F3 when joining a world", () -> F3Config.autoF3, v -> F3Config.autoF3 = v),
                toggle("Text shadow", () -> F3Config.shadow, v -> F3Config.shadow = v),
                toggle("Slide animation", () -> F3Config.animations, v -> F3Config.animations = v)));

        modules.add(new Module("hudstyle", 3, "HUD style", "The look of all MelonClient HUDs: Original, Void (deep space with twinkling stars and a light running around the border), Rift Tear (a pulsing glowing crack with glitches) or Aurora (flowing northern lights).",
                null, null).with(
                intCycle("Style", java.util.stream.IntStream.range(0, HudStyle.NAMES.length).toArray(), () -> MiscConfig.hudStyle, v -> MiscConfig.hudStyle = v, i -> HudStyle.NAMES[Math.max(0, Math.min(HudStyle.NAMES.length - 1, i))]),
                toggle("Also on menus, storage and settings", () -> MiscConfig.hudStyleMenus, v -> MiscConfig.hudStyleMenus = v)));
        modules.add(new Module("blockoutline", 3, "Block outline", "The outline of the block you look at in the MelonClient colors: accent color, softly pulsing, with a glow behind it.",
                () -> MiscConfig.outlineEnabled, v -> MiscConfig.outlineEnabled = v).with(
                new SliderOpt("Thickness", 1, 5, () -> MiscConfig.outlineThickness, v -> MiscConfig.outlineThickness = v, ""),
                toggle("Pulse", () -> MiscConfig.outlinePulse, v -> MiscConfig.outlinePulse = v),
                toggle("Glow", () -> MiscConfig.outlineGlow, v -> MiscConfig.outlineGlow = v)));
        modules.add(new Module("riftwater", 3, "Purple water in the Rift", "Water in the Rift turns purple, to fit the rift sky.",
                () -> MiscConfig.riftWater, v -> MiscConfig.riftWater = v));
        modules.add(new Module("riftlight", 3, "Rift light", "In the Rift, torches, lamps and other light sources shine in purple instead of warm yellow. The brightness stays the same.",
                () -> MiscConfig.riftLight, v -> MiscConfig.riftLight = v));
        modules.add(new Module("watersparkle", 3, "Water reflections", "Little glints twinkle on the water surface around you, as if the sky shone in it.",
                () -> MiscConfig.waterSparkle, v -> MiscConfig.waterSparkle = v).with(
                toggle("Everywhere (not only in the Rift)", () -> MiscConfig.waterSparkleEverywhere, v -> MiscConfig.waterSparkleEverywhere = v)));
        modules.add(new Module("rkeloading", 3, "Loading screen", "The loading screen at game start (and when resources reload) in the MelonClient style: logo, pixel letters and a progress bar.",
                () -> MiscConfig.rkeLoading, v -> MiscConfig.rkeLoading = v));
        modules.add(new Module("rkedisconnect", 3, "Disconnect screen", "When you get disconnected: a MelonClient screen with the reason, the auto reconnect countdown and buttons for Rejoin, Cancel, Server list and Main menu.",
                () -> MiscConfig.rkeDisconnect, v -> MiscConfig.rkeDisconnect = v));
        modules.add(new Module("settingsintro", 3, "Settings animation", "When the settings open, the crystal pops up in the middle and flies to its place while the menu builds up. A click skips it.",
                () -> MiscConfig.settingsIntro, v -> MiscConfig.settingsIntro = v));
        modules.add(new Module("riftwallpaper", 3, "Rift wallpaper", "A live wallpaper in the main menu in the style of the Rift: a swirling vortex with an eye, blocks being pulled in, upside-down islands, a wizard tower, lightning and glitches. Off = the normal panorama.",
                () -> MiscConfig.riftWallpaper, v -> MiscConfig.riftWallpaper = v).with(
                toggle("Lightning", () -> MiscConfig.wallpaperLightning, v -> MiscConfig.wallpaperLightning = v),
                toggle("Glitches", () -> MiscConfig.wallpaperGlitch, v -> MiscConfig.wallpaperGlitch = v)));
        modules.add(new Module("fourthwall", 3, "Fourth wall", "Now and then (at most every 25 minutes) the mod talks to you in the chat: about how long you've been playing, the time, your deaths, or just about being a mod.",
                () -> MiscConfig.fourthWall, v -> MiscConfig.fourthWall = v));
        modules.add(new Module("riftphone", 3, "Rift phone", "Very rarely the Rift calls you. Press Y to answer and a voice from the other side talks to you in subtitles, N to decline. Try it with /mc call.",
                () -> MiscConfig.riftPhone, v -> MiscConfig.riftPhone = v).with(
                new ActionOpt("Ring now", "Call", RiftPhone::ringNow)));
        modules.add(new Module("pausequotes", 3, "Pause menu quotes", "A random quote at the bottom of the pause menu: tips for the mod, SkyBlock fun facts and some nonsense. A new one every time you open the menu.",
                () -> MiscConfig.pauseQuotes, v -> MiscConfig.pauseQuotes = v));
        modules.add(new Module("rifttransition", 3, "Rift transition", "After every warp the screen opens like a rift: a glowing crack tears the purple open until the world is visible again.",
                () -> MiscConfig.funTransition, v -> MiscConfig.funTransition = v));
        modules.add(new Module("rifttrail", 3, "Rift trail", "Purple rift splinters follow you (and other MelonClient users). Only on your screen, nobody else sees them.",
                () -> MiscConfig.funTrail, v -> MiscConfig.funTrail = v).with(
                new SliderOpt("Density", 1, 3, () -> MiscConfig.funTrailDensity, v -> MiscConfig.funTrailDensity = v, ""),
                toggle("Also behind other MelonClient users", () -> MiscConfig.funTrailOthers, v -> MiscConfig.funTrailOthers = v)));
        modules.add(new Module("panic", 3, "Race panic mode", "When your rival in the Collection Race comes close, the race HUD turns red, shakes and plays dramatic music. Overtake him for fireworks.",
                () -> MiscConfig.funPanic, v -> MiscConfig.funPanic = v).with(
                new SliderOpt("Panic below this gap (% of the collection)", 1, 100, () -> MiscConfig.funPanicPercent, v -> MiscConfig.funPanicPercent = v, " %", 1),
                toggle("Dramatic music", () -> MiscConfig.funPanicSound, v -> MiscConfig.funPanicSound = v)));
        modules.add(new Module("headbob", 3, "Head bob", "Your character nods to the music while a song plays (see it in third person, F5).",
                () -> MiscConfig.funHeadBob, v -> MiscConfig.funHeadBob = v).with(
                new SliderOpt("Beats per minute", 60, 180, () -> MiscConfig.funBpm, v -> MiscConfig.funBpm = v, " BPM")));
        modules.add(new Module("nametagicon", 3, "Nametag icon", "The MelonClient melon left of the nametag of players that use MelonClient (you and everyone on the users list).",
                () -> MiscConfig.nametagIcon, v -> MiscConfig.nametagIcon = v));
        modules.add(new Module("riftsky", 3, "Rift sky", "An animated skybox in the RiftKing style: a slowly turning purple nebula with glowing rifts and twinkling stars.",
                () -> MiscConfig.riftSky, v -> MiscConfig.riftSky = v).with(
                new SliderOpt("Animation speed", 0, 300, () -> MiscConfig.riftSkySpeed, v -> MiscConfig.riftSkySpeed = v, " %"),
                new SliderOpt("Brightness", 20, 200, () -> MiscConfig.riftSkyBrightness, v -> MiscConfig.riftSkyBrightness = v, " %"),
                new SliderOpt("Rift glow", 0, 200, () -> MiscConfig.riftSkyCracks, v -> MiscConfig.riftSkyCracks = v, " %"),
                toggle("Darker at night", () -> MiscConfig.riftSkyFollowDay, v -> MiscConfig.riftSkyFollowDay = v),
                toggle("Purple fog (distance fog in the sky colors)", () -> MiscConfig.riftSkyFog, v -> MiscConfig.riftSkyFog = v),
                toggle("Hide sun, moon and vanilla stars", () -> MiscConfig.riftSkyHideSun, v -> MiscConfig.riftSkyHideSun = v),
                toggle("Shooting stars", () -> MiscConfig.shootingStars, v -> MiscConfig.shootingStars = v)));
        modules.add(new Module("viewmodel", 3, "Viewmodel", "Position, size, rotation and swing speed of the item in your hand.",
                () -> ViewmodelConfig.enabled, v -> ViewmodelConfig.enabled = v).with(
                toggle("No Haste (swing speed ignores Haste and Mining Fatigue)", () -> ViewmodelConfig.noHaste, v -> ViewmodelConfig.noHaste = v),
                toggle("No equip animation", () -> ViewmodelConfig.noEquip, v -> ViewmodelConfig.noEquip = v),
                toggle("Apply to hand (offset, size and rotation also for the empty hand)", () -> ViewmodelConfig.applyToHand, v -> ViewmodelConfig.applyToHand = v),
                new SliderOpt("Swing speed", 10, 300, () -> ViewmodelConfig.swingSpeed, v -> ViewmodelConfig.swingSpeed = v, " %"),
                new SliderOpt("Offset X", -200, 200, () -> ViewmodelConfig.offX, v -> ViewmodelConfig.offX = v, "", 2),
                new SliderOpt("Offset Y", -200, 200, () -> ViewmodelConfig.offY, v -> ViewmodelConfig.offY = v, "", 2),
                new SliderOpt("Offset Z", -200, 200, () -> ViewmodelConfig.offZ, v -> ViewmodelConfig.offZ = v, "", 2),
                new SliderOpt("Scale X", 10, 300, () -> ViewmodelConfig.scaleX, v -> ViewmodelConfig.scaleX = v, "", 2),
                new SliderOpt("Scale Y", 10, 300, () -> ViewmodelConfig.scaleY, v -> ViewmodelConfig.scaleY = v, "", 2),
                new SliderOpt("Scale Z", 10, 300, () -> ViewmodelConfig.scaleZ, v -> ViewmodelConfig.scaleZ = v, "", 2),
                new SliderOpt("Rotation X", -1800, 1800, () -> ViewmodelConfig.rotX, v -> ViewmodelConfig.rotX = v, "", 1),
                new SliderOpt("Rotation Y", -1800, 1800, () -> ViewmodelConfig.rotY, v -> ViewmodelConfig.rotY = v, "", 1),
                new SliderOpt("Rotation Z", -1800, 1800, () -> ViewmodelConfig.rotZ, v -> ViewmodelConfig.rotZ = v, "", 1),
                new ActionOpt("Back to the normal look", "Reset all", ViewmodelConfig::resetTransform)));

        modules.add(new Module("afkanim", 3, "AFK animation", "After a few seconds without hitting, the item in your hand gets inspected, spun or flipped.",
                () -> ViewmodelConfig.afkEnabled, v -> ViewmodelConfig.afkEnabled = v).with(
                intCycle("Animation", new int[]{0, 1, 2}, () -> ViewmodelConfig.afkStyle, v -> ViewmodelConfig.afkStyle = v,
                        v -> new String[]{"Inspect", "Spin", "Flip"}[v]),
                new SliderOpt("Start after", 2, 60, () -> ViewmodelConfig.afkSeconds, v -> ViewmodelConfig.afkSeconds = v, " s"),
                new SliderOpt("Animation speed", 25, 300, () -> ViewmodelConfig.afkSpeed, v -> ViewmodelConfig.afkSpeed = v, " %")));

        int[] presets = {0xB060FF, 0x4D7CFF, 0x2DD4BF, 0x7BD88F, 0xE8C468, 0xE0524B, 0xFF7BC8, 0xFFFFFF};
        Module glow = new Module("glow", 3, "Glow border", "A glowing light that runs along the border of every panel.",
                () -> RkeConfig.glowEnabled, v -> RkeConfig.glowEnabled = v).with(
                toggle("Soft glow outside", () -> RkeConfig.glowOuter, v -> RkeConfig.glowOuter = v),
                intCycle("Speed", new int[]{10, 6, 3}, () -> RkeConfig.glowSeconds, v -> RkeConfig.glowSeconds = v,
                        v -> v >= 10 ? "Slow" : v >= 6 ? "Normal" : "Fast"),
                new SwatchOpt("Color", presets, GlowBorder::rgb, v -> RkeConfig.glowColor = String.format("#%06X", v)),
                openScreen("Any color as #RRGGBB", "Custom color...", GlowColorPage::new));
        for (int i = 0; i < GlowBorder.FEATURES.length; i++) {
            final String feature = GlowBorder.FEATURES[i];
            glow.options.add(toggle("On: " + GlowBorder.LABELS[i], () -> !RkeConfig.glowDisabled.contains(feature), v -> {
                if (v) RkeConfig.glowDisabled.remove(feature);
                else RkeConfig.glowDisabled.add(feature);
            }));
        }
        modules.add(glow);
    }

    // ------------------------------------------------------------------ setup

    private record Frame(int px, int py, int pw, int ph) {}

    // ------------------------------------------------------------------ opening animation

    private static final long INTRO_MS = 1150;
    private long introStart = 0;

    private static float ease(float x) {
        x = Math.max(0f, Math.min(1f, x));
        return x < 0.5f ? 4 * x * x * x : 1 - (float) Math.pow(-2 * x + 2, 3) / 2;
    }

    private static float easeOut(float x) {
        x = Math.max(0f, Math.min(1f, x));
        return 1 - (float) Math.pow(1 - x, 3);
    }

    /**
     * The opening: the crystal appears big in the middle with a flash, then flies to its place in the sidebar while
     * the menu builds up piece by piece (panel, sidebar, then the content). A click or key skips it.
     */
    private void drawIntro(GuiGraphicsExtractor g) {
        if (introStart == 0) return;
        long age = System.currentTimeMillis() - introStart;
        if (age >= INTRO_MS) {
            introStart = 0;
            return;
        }
        Frame f = frame();
        int sw = this.width, sh = this.height;

        // curtains: everything first, then the sidebar, then the content area are uncovered one after another
        float all = 1f - easeOut((age - 380) / 260f);
        float side = 1f - easeOut((age - 560) / 260f);
        float content = 1f - easeOut((age - 700) / 380f);
        if (all > 0) TrackerHud.rect(g, 0, 0, sw, sh, (int) (0xF0 * all) << 24 | 0x07050C);
        if (side > 0) TrackerHud.rect(g, f.px() + 1, f.py() + 1, f.px() + RAIL_W - 1, f.py() + f.ph() - 1, (int) (0xFF * side) << 24 | (PANEL & 0xFFFFFF));
        if (content > 0) {
            // the content comes in from top to bottom
            int reveal = Math.round((f.ph() - 2) * (1f - content));
            TrackerHud.rect(g, f.px() + SIDEBAR_W + 1, f.py() + 1 + reveal, f.px() + f.pw() - 1, f.py() + f.ph() - 1, (int) (0xFF * Math.min(1f, content * 1.4f)) << 24 | (PANEL & 0xFFFFFF));
        }

        // the crystal: pop in the middle, then fly to the logo in the sidebar
        float pop = easeOut(age / 320f);
        float fly = ease((age - 330) / 520f);
        float startH = Math.min(96, sh * 0.32f) * (0.6f + 0.4f * pop), endH = 24;
        float h = startH + (endH - startH) * fly;
        float cxStart = sw / 2f, cyStart = sh / 2f;
        float cxEnd = f.px() + RAIL_W / 2f, cyEnd = f.py() + 8 + 12;
        float cx = cxStart + (cxEnd - cxStart) * fly, cy = cyStart + (cyEnd - cyStart) * fly;
        float fade = 1f - easeOut((age - 860) / 260f);

        // flash rings and sparks at the start
        if (age < 700) {
            float r = age / 700f;
            for (int ring = 0; ring < 2; ring++) {
                float rr = Math.max(0, r - ring * 0.18f);
                if (rr <= 0) continue;
                int size = Math.round(20 + rr * 140);
                int a = (int) (0xC0 * (1f - rr));
                if (a <= 0) continue;
                TrackerHud.border(g, Math.round(cxStart) - size, Math.round(cyStart) - size, Math.round(cxStart) + size, Math.round(cyStart) + size, a << 24 | 0x7CFFB4);
            }
            for (int i = 0; i < 14; i++) {
                double ang = i * Math.PI * 2 / 14 + 0.3;
                float dist = 12 + r * 120;
                int px = Math.round(cxStart + (float) Math.cos(ang) * dist), py = Math.round(cyStart + (float) Math.sin(ang) * dist);
                int a = (int) (0xFF * (1f - r));
                TrackerHud.rect(g, px - 1, py - 1, px + 2, py + 2, a << 24 | (i % 3 == 0 ? 0xFFFFFF : 0x2BD67B));
            }
        }
        if (fade > 0.02f) {
            // soft glow behind the crystal
            int glowR = Math.round(h * 0.9f);
            for (int k = 3; k >= 1; k--) {
                int rr = glowR * k / 3;
                TrackerHud.rrect(g, Math.round(cx) - rr, Math.round(cy) - rr, Math.round(cx) + rr, Math.round(cy) + rr, (int) (0x16 * fade) << 24 | 0x2BD67B);
            }
            int ih = Math.max(6, Math.round(h));
            Logo.melon(g, Math.round(cx - ih / 2f), Math.round(cy - ih / 2f), ih);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) { int mouseX = g.mouseX(); int mouseY = g.mouseY(); float delta = g.partialTicks();
        super.extractRenderState(g);
        drawIntro(g);
    }

    private Frame frame() {
        int pw = Math.min(this.width - 24, 660), ph = Math.min(this.height - 24, 390);
        return new Frame((this.width - pw) / 2, (this.height - ph) / 2, pw, ph);
    }

    @Override
    protected void init() {
        Frame f = frame();
        search = new EditBox(this.font, f.px() + f.pw() - 12 - 116, f.py() + 15, 116, 10, Component.literal("Search"));
        search.setMaxLength(24);
        search.setBordered(false);
        search.setHint(Component.literal(Theme.rind() ? "Search" : "Search..."));
        search.setValue(lastSearch);
        this.addRenderableWidget(search);
    }

    // ------------------------------------------------------------------ helpers for drawing

    private float animate(String key, float target) {
        float current = anim.getOrDefault(key, target);
        current += (target - current) * (float) (1 - Math.exp(-dt * 14));
        if (Math.abs(target - current) < 0.01f) current = target;
        anim.put(key, current);
        return current;
    }

    private void hit(int x, int y, int w, int h, boolean scrolling, Runnable onClick) {
        hits.add(new Hit(x, y, w, h, scrolling, onClick));
    }

    private void drawSwitch(GuiGraphicsExtractor g, int x, int y, float t) {
        fillRound(g, x, y, x + 24, y + 12, 6, RkeColors.opaque(OFF_TRACK, ACCENT, t));
        int knob = x + 2 + Math.round(t * 12);
        fillRound(g, knob, y + 2, knob + 8, y + 10, 4, 0xFFFFFFFF);
    }

    private void drawButton(GuiGraphicsExtractor g, int x, int y, int w, int h, String text, boolean hover) {
        int r = Math.min(6, h / 2);
        fillRound(g, x, y, x + w, y + h, r, hover ? BTN_HOVER : BTN);
        outlineRound(g, x, y, x + w, y + h, r, hover ? ACCENT : BTN_BORDER);
        g.text(this.font, text, x + (w - this.font.width(text)) / 2, y + (h - 8) / 2 + 1, hover ? 0xFFFFFFFF : 0xFFE4E8EC, false);
    }

    // ------------------------------------------------------------------ rounded shapes

    /** How far row i of a rounded corner with radius r is pulled in. */
    private static int inset(int r, int i) {
        double dy = r - i - 0.5;
        return r - (int) Math.round(Math.sqrt(Math.max(0, r * r - dy * dy)));
    }

    /** A filled rectangle with round corners of radius r. */
    static void fillRound(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int r, int color) {
        color = Theme.fill(color);
        r = Math.max(0, Math.min(r, Math.min(x1 - x0, y1 - y0) / 2));
        for (int i = 0; i < r; i++) {
            int in = inset(r, i);
            g.fill(x0 + in, y0 + i, x1 - in, y0 + i + 1, color);
            g.fill(x0 + in, y1 - 1 - i, x1 - in, y1 - i, color);
        }
        if (y1 - r > y0 + r) g.fill(x0, y0 + r, x1, y1 - r, color);
    }

    /** A 1 pixel outline with round corners of radius r. */
    static void outlineRound(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int r, int color) {
        color = Theme.line(color);
        r = Math.max(1, Math.min(r, Math.min(x1 - x0, y1 - y0) / 2));
        int r1 = r - 1;
        for (int i = 0; i < r; i++) {
            int a = inset(r, i);
            if (i == 0) {
                g.fill(x0 + a, y0, x1 - a, y0 + 1, color);
                g.fill(x0 + a, y1 - 1, x1 - a, y1, color);
                continue;
            }
            int j = i - 1;
            int b = j < r1 ? 1 + inset(r1, j) : 1;
            if (b <= a) b = a + 1;
            g.fill(x0 + a, y0 + i, x0 + b, y0 + i + 1, color);
            g.fill(x1 - b, y0 + i, x1 - a, y0 + i + 1, color);
            g.fill(x0 + a, y1 - 1 - i, x0 + b, y1 - i, color);
            g.fill(x1 - b, y1 - 1 - i, x1 - a, y1 - i, color);
        }
        if (y1 - r > y0 + r) {
            g.fill(x0, y0 + r, x0 + 1, y1 - r, color);
            g.fill(x1 - 1, y0 + r, x1, y1 - r, color);
        }
    }

    /** Two letters for a module: the first letters of its words ("Race Graph" -> RG). */
    private static String initials(String name) {
        String[] words = name.replaceAll("[^A-Za-z0-9 ]", " ").trim().split(" +");
        if (words.length == 0 || words[0].isEmpty()) return "?";
        if (words.length == 1) return words[0].substring(0, Math.min(2, words[0].length())).toUpperCase(Locale.ROOT);
        return ("" + words[0].charAt(0) + words[1].charAt(0)).toUpperCase(Locale.ROOT);
    }

    private String ellipsize(String text, int maxWidth) {
        if (this.font.width(text) <= maxWidth) return text;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            if (this.font.width(sb.toString() + text.charAt(i) + "...") > maxWidth) break;
            sb.append(text.charAt(i));
        }
        return sb + "...";
    }

    /** Splits a text into as many lines as it needs. */
    private List<String> wrapAll(String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (this.font.width(candidate) > maxWidth && line.length() > 0) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (line.length() > 0) lines.add(line.toString());
        return lines;
    }

    /** Splits a description into at most two lines. */
    private List<String> wrap(String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (this.font.width(candidate) > maxWidth && line.length() > 0) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (line.length() > 0) lines.add(line.toString());
        if (lines.size() > 2) {
            String second = lines.get(1) + " " + String.join(" ", lines.subList(2, lines.size()));
            return List.of(lines.get(0), ellipsize(second, maxWidth));
        }
        return lines;
    }

    private List<Module> visibleModules() {
        String q = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        List<Module> out = new ArrayList<>();
        for (Module m : modules) {
            if (q.isEmpty() ? m.category == category : searchRank(m, q) < 2) out.add(m);
        }
        // while searching: modules whose name matches first; then favourites first, otherwise the usual order
        java.util.Comparator<Module> order = java.util.Comparator.comparingInt(m -> FunConfig.c.favModules.contains(m.id) ? 0 : 1);
        if (!q.isEmpty()) order = java.util.Comparator.<Module>comparingInt(m -> searchRank(m, q)).thenComparing(order);
        out.sort(order);
        return out;
    }

    /** 0 = the name matches, 1 = a word of the description starts with the search, 2 = no match. */
    private static int searchRank(Module m, String q) {
        if (m.name.toLowerCase(Locale.ROOT).contains(q)) return 0;
        String d = m.description.toLowerCase(Locale.ROOT);
        for (int i = d.indexOf(q); i >= 0; i = d.indexOf(q, i + 1)) {
            if (i == 0 || !Character.isLetterOrDigit(d.charAt(i - 1))) return 1;
        }
        return 2;
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g) { int mouseX = g.mouseX(); int mouseY = g.mouseY(); float delta = g.partialTicks();
        super.extractBackground(g);
        long now = System.nanoTime();
        dt = lastFrame == 0 ? 0 : Math.min(0.25f, (now - lastFrame) / 1_000_000_000f);
        lastFrame = now;
        hits.clear();
        sliders.clear();
        lastSearch = search == null ? lastSearch : search.getValue();
        hoverText = null;
        railTip = null;

        Frame f = frame();
        // the rail on the left and the see-through main panel
        fillRound(g, f.px(), f.py(), f.px() + RAIL_W, f.py() + f.ph(), 8, RAIL);
        outlineRound(g, f.px(), f.py(), f.px() + RAIL_W, f.py() + f.ph(), 8, 0x26FFFFFF);
        int mx0 = f.px() + SIDEBAR_W;
        fillRound(g, mx0, f.py(), f.px() + f.pw(), f.py() + f.ph(), 8, PANEL);
        outlineRound(g, mx0, f.py(), f.px() + f.pw(), f.py() + f.ph(), 8, 0x26FFFFFF);

        drawSidebar(g, f, mouseX, mouseY);
        if (search != null) {
            search.setVisible(open == null);
            search.active = open == null;
            if (open == null) { // search field: magnifier and a thin line, like the rest
                int sx = search.getX() - 14, sy = search.getY() - 3;
                boolean focused = search.isFocused();
                outlineRound(g, sx - 4, sy - 2, search.getX() + search.getWidth() + 4, sy + 14, 7, focused ? ACCENT : 0x50FFFFFF);
                g.text(this.font, "\u2315", sx, sy + 2, focused ? ACCENT : 0xFFC8CDD2, false);
            }
        }
        if (open == null) drawGrid(g, f, mouseX, mouseY);
        else drawDetail(g, f, mouseX, mouseY);

        // the description of the hovered card at the bottom, the name of the hovered rail button next to it
        if (hoverText != null) {
            int maxW = f.pw() - SIDEBAR_W - 24;
            List<String> lines = wrapAll(hoverText, maxW);
            if (lines.size() <= 1) {
                g.text(this.font, hoverText, mx0 + 12, f.py() + f.ph() - 14, 0xFF9AA3AB, false);
            } else {
                // too long for one line: the whole text in a box at the bottom of the panel, nothing cut off
                int lh = 10, bh = lines.size() * lh + 8;
                int by1 = f.py() + f.ph() - 4, by0 = by1 - bh;
                fillRound(g, mx0 + 6, by0, mx0 + 18 + maxW, by1, 6, 0xF0050809);
                outlineRound(g, mx0 + 6, by0, mx0 + 18 + maxW, by1, 6, 0x50FFFFFF);
                for (int i = 0; i < lines.size(); i++) g.text(this.font, lines.get(i), mx0 + 12, by0 + 5 + i * lh, 0xFFC8CDD2, false);
            }
        }
        // the name of a rail button only after a short hover, so it does not flash over the cards while the mouse passes by
        if (railTip == null || !railTip.equals(railTipKey)) {
            railTipKey = railTip;
            railTipSince = System.currentTimeMillis();
        }
        if (railTip != null && System.currentTimeMillis() - railTipSince >= 350) {
            int tw = this.font.width(railTip) + 12;
            fillRound(g, railTipX, railTipY, railTipX + tw, railTipY + 14, 7, 0xE6050809);
            outlineRound(g, railTipX, railTipY, railTipX + tw, railTipY + 14, 7, ACCENT);
            g.text(this.font, railTip, railTipX + 6, railTipY + 3, 0xFFFFFFFF, false);
        }
    }

    private void drawSidebar(GuiGraphicsExtractor g, Frame f, int mouseX, int mouseY) {
        int x = f.px(), y = f.py();
        int cx = x + RAIL_W / 2;
        Logo.melon(g, cx - 12, y + 8, 24);

        for (int i = 0; i < CATEGORIES.length; i++) {
            int by = y + 44 + i * 26;
            boolean hover = ClientPage.inside(mouseX, mouseY, x + 7, by, RAIL_W - 14, 22);
            float t = animate("cat" + i, i == category ? 1f : hover ? 0.45f : 0f);
            if (t > 0) fillRound(g, x + 7, by, x + RAIL_W - 7, by + 22, 6, RkeColors.withAlpha(ACCENT, (int) (0x40 * t)));
            if (i == category) {
                if (Theme.rind()) Theme.markLeft(g, x + 7, by, by + 22);
                else outlineRound(g, x + 7, by, x + RAIL_W - 7, by + 22, 6, ACCENT);
            }
            ButtonIcons.draw(g, CATEGORY_ICONS[i], cx - 5, by + 6, Theme.rind() ? (i == category || hover ? Theme.TEXT : Theme.TEXT2)
                    : i == category ? ACCENT : hover ? 0xFFFFFFFF : 0xFFC8CDD2);
            if (hover) tip(CATEGORIES[i], x + RAIL_W + 4, by + 4);
            final int index = i;
            hit(x + 7, by, RAIL_W - 14, 22, false, () -> {
                category = index;
                lastCategory = index;
                open = null;
                scroll = 0;
                if (search != null) search.setValue("");
            });
        }

        // bottom: GUI editor (pencil), close (x)
        railButton(g, "\u270E", "GUI Editor", cx, y + f.ph() - 52, mouseX, mouseY, () -> this.minecraft.gui.setScreen(new GuiEditorScreen(this)));
        railButton(g, "\u2715", "Close", cx, y + f.ph() - 28, mouseX, mouseY, this::onClose);
    }

    private void railButton(GuiGraphicsExtractor g, String glyph, String name, int cx, int by, int mouseX, int mouseY, Runnable action) {
        int x0 = cx - 11, x1 = cx + 11;
        boolean hover = ClientPage.inside(mouseX, mouseY, x0, by, 22, 20);
        if (hover) fillRound(g, x0, by, x1, by + 20, 6, RkeColors.withAlpha(ACCENT, 0x40));
        g.text(this.font, glyph, cx - this.font.width(glyph) / 2, by + 6, hover ? ACCENT : 0xFFC8CDD2, false);
        if (hover) tip(name, cx + RAIL_W / 2 + 4, by + 3);
        hit(x0, by, 22, 20, false, action);
    }

    private void tip(String text, int x, int y) {
        railTip = text;
        railTipX = x;
        railTipY = y;
    }

    private void beginContent(GuiGraphicsExtractor g, Frame f) {
        viewTop = f.py() + 40;
        viewBottom = f.py() + f.ph() - 22;
        g.enableScissor(f.px() + SIDEBAR_W + 4, viewTop, f.px() + f.pw() - 4, viewBottom);
    }

    private void drawGrid(GuiGraphicsExtractor g, Frame f, int mouseX, int mouseY) {
        int cx0 = f.px() + SIDEBAR_W + 14, cx1 = f.px() + f.pw() - 16;
        boolean searching = search != null && !search.getValue().isBlank();
        String title = searching ? "Search" : CATEGORIES[category];
        Matrix3x2fStack pose = g.pose();
        if (Theme.rind()) {
            g.text(this.font, title, cx0, f.py() + 15, Theme.TEXT, false);
            g.text(this.font, "v" + RiftKingExtrasClient.version(), cx0 + this.font.width(title) + 8, f.py() + 15, Theme.TEXT3, false);
        } else {
            pose.pushMatrix();
            pose.translate(cx0, f.py() + 13);
            pose.scale(1.4f, 1.4f);
            g.text(this.font, title, 0, 0, 0xFFFFFFFF, true);
            pose.popMatrix();
            String version = "MelonClient v" + RiftKingExtrasClient.version();
            g.text(this.font, version, cx0 + Math.round(this.font.width(title) * 1.4f) + 8, f.py() + 15, 0xFF6F787F, false);
        }

        List<Module> list = visibleModules();
        int gapX = 8, gapY = 8, cardH = 84;
        int cols = Math.max(1, (cx1 - cx0 + gapX) / 112);
        int cardW = (cx1 - cx0 - (cols - 1) * gapX) / cols;
        int rows = (list.size() + cols - 1) / cols;
        contentHeight = rows * (cardH + gapY);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, contentHeight - ((f.py() + f.ph() - 22) - (f.py() + 40)))));

        beginContent(g, f);
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int x = cx0 + (i % cols) * (cardW + gapX);
            int y = viewTop + 2 - Math.round(scroll) + (i / cols) * (cardH + gapY);
            if (y + cardH < viewTop || y > viewBottom) continue;

            boolean inView = mouseY >= viewTop && mouseY < viewBottom;
            boolean hover = ClientPage.inside(mouseX, mouseY, x, y, cardW, cardH) && inView;
            boolean toggle = m.enabled != null;
            boolean on = toggle && m.enabled.getAsBoolean();
            boolean active = on || !toggle; // modules without a switch always look active
            boolean fav = FunConfig.c.favModules.contains(m.id);
            float lift = animate("card" + m.id, hover ? 1f : 0f);
            if (hover) hoverText = m.description;

            // card
            boolean rind = Theme.rind();
            fillRound(g, x, y, x + cardW, y + cardH, rind ? 6 : 5, hover ? (rind ? 0xF01C211E : 0xF0181D21) : (rind ? 0xE8151917 : 0xE8111518));
            if (rind) outlineRound(g, x, y, x + cardW, y + cardH, 6, hover ? Theme.HAIRLINE_HOVER : Theme.HAIRLINE);
            else outlineRound(g, x, y, x + cardW, y + cardH, 5, RkeColors.argb(active ? 0xFF262D32 : 0xFF1D2226, RkeColors.withAlpha(ACCENT, 0xB0), lift));

            // title and heart
            g.text(this.font, ellipsize(m.name, cardW - 24), x + 6, y + 6, rind ? (active ? Theme.TEXT : Theme.TEXT2) : active ? 0xFFFFFFFF : 0xFF7A8288, false);
            int hx = x + cardW - 13, hy = y + 5;
            boolean hoverHeart = ClientPage.inside(mouseX, mouseY, hx - 2, hy - 2, 12, 12) && inView;
            g.text(this.font, fav ? "\u2764" : "\u2661", hx, hy, rind ? (fav || hoverHeart ? Theme.TEXT2 : Theme.TEXT3) : fav ? ACCENT : hoverHeart ? 0xFFFFFFFF : 0xFF5E676E, false);

            // big icon
            int iconColor = on ? ACCENT : toggle ? (rind ? Theme.TEXT3 : 0xFF4C5459) : (rind ? Theme.TEXT : 0xFFE4E8EC);
            int ix = x + cardW / 2 - 15, iy = y + 21;
            Matrix3x2fStack p = g.pose();
            p.pushMatrix();
            p.translate(ix, iy);
            p.scale(3f, 3f);
            if (ModuleIcons.has(m.id)) {
                if (on && !rind) ModuleIcons.draw(g, m.id, 0, 0, RkeColors.withAlpha(ACCENT, 0x30)); // soft glow behind
                ModuleIcons.draw(g, m.id, 0, 0, iconColor);
            } else {
                String ini = initials(m.name);
                g.text(this.font, ini, 5 - this.font.width(ini) / 2, 1, iconColor, false);
            }
            p.popMatrix();

            // whole card: settings if it has some, otherwise switch
            hit(x, y, cardW, cardH, true, () -> {
                if (!m.options.isEmpty()) {
                    open = m;
                    scroll = 0;
                } else if (m.enabled != null) {
                    m.setEnabled.accept(!m.enabled.getAsBoolean());
                    saveAll();
                }
            });

            // bottom row: gear + Enabled / Disabled bar
            int by = y + cardH - 19, bh = 14;
            int bx0 = x + 6;
            if (!m.options.isEmpty()) {
                boolean hoverGear = ClientPage.inside(mouseX, mouseY, bx0, by, bh, bh) && inView;
                fillRound(g, bx0, by, bx0 + bh, by + bh, 2, hoverGear ? 0xFF2A3136 : 0xFF1C2125);
                g.text(this.font, "\u2699", bx0 + 3, by + 3, hoverGear ? 0xFFFFFFFF : 0xFF9AA3AB, false);
                if (hoverGear) hoverText = "Settings of " + m.name;
                hit(bx0, by, bh, bh, true, () -> {
                    open = m;
                    scroll = 0;
                });
                bx0 += bh + 4;
            }
            int bx1 = x + cardW - 6;
            boolean hoverBar = ClientPage.inside(mouseX, mouseY, bx0, by, bx1 - bx0, bh) && inView;
            String label;
            int barFill, textCol;
            if (toggle) {
                label = on ? "Enabled" : "Disabled";
                barFill = on ? (hoverBar ? RkeColors.argb(ACCENT, 0xFFFFFFFF, 0.15f) : ACCENT) : hoverBar ? 0xFF262C31 : 0xFF1A1F23;
                textCol = on ? 0xFF0B1A12 : 0xFF8A939B;
            } else {
                label = "Open";
                barFill = hoverBar ? 0xFF2A3136 : 0xFF1C2125;
                textCol = 0xFFE4E8EC;
            }
            if (rind) { // a quiet button, a small dot says on or off
                fillRound(g, bx0, by, bx1, by + bh, 4, hoverBar ? 0xFF242A27 : 0xFF1C211E);
                int tx = (bx0 + bx1) / 2 - (this.font.width(label) + (toggle ? 7 : 0)) / 2;
                if (toggle) {
                    g.fill(tx, by + 5, tx + 4, by + 9, on ? ACCENT : Theme.TEXT3);
                    tx += 7;
                }
                g.text(this.font, label, tx, by + 3, toggle ? (on ? Theme.TEXT : Theme.TEXT3) : Theme.TEXT2, false);
            } else {
                fillRound(g, bx0, by, bx1, by + bh, 2, barFill);
                g.text(this.font, label, (bx0 + bx1) / 2 - this.font.width(label) / 2, by + 3, textCol, false);
            }
            hit(bx0, by, bx1 - bx0, bh, true, () -> {
                if (m.enabled != null) {
                    m.setEnabled.accept(!m.enabled.getAsBoolean());
                    saveAll();
                } else {
                    open = m;
                    scroll = 0;
                }
            });
            // heart last, so it gets the click first
            if (hoverHeart) hoverText = fav ? "Remove from favourites" : "Add to favourites (shown first)";
            hit(hx - 2, hy - 2, 12, 12, true, () -> {
                if (!FunConfig.c.favModules.remove(m.id)) FunConfig.c.favModules.add(m.id);
                FunConfig.save();
            });
        }
        g.disableScissor();
        if (list.isEmpty()) {
            g.text(this.font, "Nothing found.", cx0, viewTop + 6, 0xFF9AA3AB, false);
        }
        drawScrollbar(g, f);
    }

    private void drawScrollbar(GuiGraphicsExtractor g, Frame f) {
        int viewH = viewBottom - viewTop;
        if (contentHeight <= viewH) return;
        int x = f.px() + f.pw() - 8;
        fillRound(g, x, viewTop, x + 3, viewBottom, 1, 0x1AFFFFFF);
        int thumb = Math.max(14, Math.round(viewH * (viewH / contentHeight)));
        int ty = viewTop + Math.round((viewH - thumb) * (scroll / (contentHeight - viewH)));
        fillRound(g, x, ty, x + 3, ty + thumb, 1, ACCENT);
    }

    private void drawDetail(GuiGraphicsExtractor g, Frame f, int mouseX, int mouseY) {
        int cx0 = f.px() + SIDEBAR_W + 12, cx1 = f.px() + f.pw() - 12;

        // back button and title
        boolean hoverBack = ClientPage.inside(mouseX, mouseY, cx0, f.py() + 12, 44, 16);
        drawButton(g, cx0, f.py() + 12, 44, 16, "< Back", hoverBack);
        hit(cx0, f.py() + 12, 44, 16, false, () -> {
            open = null;
            scroll = 0;
        });
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(cx0 + 54, f.py() + 14);
        pose.scale(1.4f, 1.4f);
        g.text(this.font, open.name, 0, 0, 0xFFFFFFFF, true);
        pose.popMatrix();
        if (open.enabled != null) {
            float t = animate("sw" + open.id, open.enabled.getAsBoolean() ? 1f : 0f);
            drawSwitch(g, cx1 - 24, f.py() + 14, t);
            final Module m = open;
            hit(cx1 - 24, f.py() + 12, 24, 16, false, () -> {
                m.setEnabled.accept(!m.enabled.getAsBoolean());
                saveAll();
            });
        }

        // options
        int rowH = 24;
        contentHeight = open.options.size() * rowH + 4;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, contentHeight - (f.py() + f.ph() - 10 - (f.py() + 44)))));
        beginContent(g, f);
        g.text(this.font, ellipsize(open.description, cx1 - cx0), cx0, viewTop - Math.round(scroll) + 2, TrackerHud.MUTED, false);
        int y0 = viewTop - Math.round(scroll) + 14;
        contentHeight += 14;
        for (int i = 0; i < open.options.size(); i++) {
            Opt opt = open.options.get(i);
            int y = y0 + i * rowH;
            if (y + rowH < viewTop || y > viewBottom) continue;
            fillRound(g, cx0, y, cx1, y + rowH - 3, 6, CARD);
            outlineRound(g, cx0, y, cx1, y + rowH - 3, 6, 0x40FFFFFF);
            int labelW = opt instanceof SliderOpt ? (cx1 - cx0) - 200 : (cx1 - cx0) / 2 - 8;
            g.text(this.font, ellipsize(opt.label, Math.max(40, labelW)), cx0 + 8, y + 7, 0xFFFFFFFF, false);
            drawOption(g, opt, cx1, y, mouseX, mouseY);
        }
        g.disableScissor();
        drawScrollbar(g, f);
    }

    /** The control of one option, aligned to the right edge. */
    private void drawOption(GuiGraphicsExtractor g, Opt opt, int right, int y, int mouseX, int mouseY) {
        boolean visible = mouseY >= viewTop && mouseY < viewBottom;
        if (opt instanceof ToggleOpt t) {
            float a = animate("opt" + open.id + t.label, t.get.getAsBoolean() ? 1f : 0f);
            drawSwitch(g, right - 8 - 24, y + 4, a);
            hit(right - 8 - 24, y + 2, 24, 16, true, () -> {
                t.set.accept(!t.get.getAsBoolean());
                saveAll();
            });
        } else if (opt instanceof CycleOpt c) {
            int w = 110, x = right - 8 - w;
            String value = ellipsize(c.value.get(), w - 24);
            boolean hover = ClientPage.inside(mouseX, mouseY, x, y + 2, w, 16) && visible;
            TrackerHud.rrect(g, x, y + 2, x + w, y + 18, hover ? BTN_HOVER : BTN);
            TrackerHud.border(g, x, y + 2, x + w, y + 18, hover ? ACCENT : BTN_BORDER);
            g.text(this.font, "<", x + 5, y + 6, Theme.tint(0xFFC9B4F0), false);
            g.text(this.font, ">", x + w - 5 - this.font.width(">"), y + 6, Theme.tint(0xFFC9B4F0), false);
            g.text(this.font, value, x + (w - this.font.width(value)) / 2, y + 6, 0xFFFFFFFF, false);
            hit(x, y + 2, w / 2, 16, true, () -> {
                c.prev.run();
                saveAll();
            });
            hit(x + w / 2, y + 2, w - w / 2, 16, true, () -> {
                c.next.run();
                saveAll();
            });
        } else if (opt instanceof ActionOpt a) {
            int w = Math.max(60, this.font.width(a.button) + 16), x = right - 8 - w;
            drawButton(g, x, y + 2, w, 16, a.button, ClientPage.inside(mouseX, mouseY, x, y + 2, w, 16) && visible);
            hit(x, y + 2, w, 16, true, a.run);
        } else if (opt instanceof SliderOpt sl) {
            int value = sl.get.getAsInt();
            int boxW = 46, boxX = right - 8 - boxW;
            int trackW = 120;
            int trackX = boxX - 10 - trackW, trackY = y + 9;
            float t = (value - sl.min) / (float) Math.max(1, sl.max - sl.min);
            int knobX = trackX + Math.round(t * trackW);
            TrackerHud.rrect(g, trackX, trackY - 1, trackX + trackW, trackY + 2, OFF_TRACK);
            TrackerHud.rrect(g, trackX, trackY - 1, knobX, trackY + 2, ACCENT);
            boolean hoverKnob = ClientPage.inside(mouseX, mouseY, knobX - 5, y + 3, 10, 12) && visible;
            TrackerHud.rrect(g, knobX - 4, trackY - 4, knobX + 4, trackY + 5, dragging == sl || hoverKnob ? 0xFFFFFFFF : 0xFFE6E6EE);
            sliders.add(new SliderArea(trackX, y, trackW, sl));

            // value box: click the left half for -1, the right half for +1
            boolean hoverBox = ClientPage.inside(mouseX, mouseY, boxX, y + 2, boxW, 16) && visible;
            TrackerHud.rrect(g, boxX, y + 2, boxX + boxW, y + 18, hoverBox ? BTN_HOVER : BTN);
            TrackerHud.border(g, boxX, y + 2, boxX + boxW, y + 18, hoverBox ? ACCENT : BTN_BORDER);
            String text = sl.shown(value);
            g.text(this.font, text, boxX + (boxW - this.font.width(text)) / 2, y + 6, 0xFFFFFFFF, false);
            if (hoverBox) {
                g.text(this.font, "-", boxX + 3, y + 6, Theme.tint(0xFFC9B4F0), false);
                g.text(this.font, "+", boxX + boxW - 3 - this.font.width("+"), y + 6, Theme.tint(0xFFC9B4F0), false);
            }
            hit(boxX, y + 2, boxW / 2, 16, true, () -> {
                sl.set.accept(Math.max(sl.min, sl.get.getAsInt() - 1));
                saveAll();
            });
            hit(boxX + boxW / 2, y + 2, boxW - boxW / 2, 16, true, () -> {
                sl.set.accept(Math.min(sl.max, sl.get.getAsInt() + 1));
                saveAll();
            });
        } else if (opt instanceof SwatchOpt s) {
            int x = right - 8 - s.colors.length * 15;
            int current = s.current.getAsInt();
            for (int i = 0; i < s.colors.length; i++) {
                int sx = x + i * 15;
                final int color = s.colors[i];
                TrackerHud.rrect(g, sx, y + 4, sx + 12, y + 16, 0xFF000000 | color);
                if (color == current) TrackerHud.border(g, sx - 1, y + 3, sx + 13, y + 17, 0xFFFFFFFF);
                hit(sx, y + 4, 12, 12, true, () -> {
                    s.set.accept(color);
                    saveAll();
                });
            }
        }
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (introStart != 0) { // a click skips the opening animation
            introStart = 0;
            return true;
        }
        if (super.mouseClicked(event, doubleClick)) return true; // the search box
        if (event.button() != 0) return false;
        if (event.y() >= viewTop && event.y() < viewBottom) {
            for (SliderArea a : sliders) {
                if (event.x() >= a.x() - 5 && event.x() <= a.x() + a.w() + 5 && event.y() >= a.y() + 2 && event.y() < a.y() + 18) {
                    dragging = a.opt();
                    dragX = a.x();
                    dragW = a.w();
                    slideTo(event.x());
                    return true;
                }
            }
        }
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (!ClientPage.inside(event.x(), event.y(), h.x(), h.y(), h.w(), h.h())) continue;
            if (h.scrolling() && (event.y() < viewTop || event.y() >= viewBottom)) continue;
            h.onClick().run();
            return true;
        }
        return false;
    }

    private void slideTo(double mouseX) {
        if (dragging == null) return;
        float t = (float) Math.max(0, Math.min(1, (mouseX - dragX) / Math.max(1, dragW)));
        dragging.set.accept(dragging.min + Math.round(t * (dragging.max - dragging.min)));
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (dragging != null) {
            slideTo(event.x());
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging != null) {
            dragging = null;
            saveAll();
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        Frame f = frame();
        int viewH = f.py() + f.ph() - 10 - (f.py() + 44);
        if (ClientPage.inside(mouseX, mouseY, f.px() + SIDEBAR_W, f.py(), f.pw() - SIDEBAR_W, f.ph())) {
            scroll = (float) Math.max(0, Math.min(Math.max(0, contentHeight - viewH), scroll - scrollY * 20));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (introStart != 0 && event.key() != 256) introStart = 0;
        if (event.key() == 256 && open != null) { // Escape goes back from a module to the grid first
            open = null;
            scroll = 0;
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void removed() {
        saveAll();
    }

    @Override
    public void onClose() {
        lastSearch = ""; // the next time the settings open, the search starts empty
        this.minecraft.gui.setScreen(this.parent);
    }
}
