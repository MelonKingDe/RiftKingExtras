package de.example.riftkingextras;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** Settings of the cosmetic and fun features added in 3.65+ (config/riftkingextras-fun.json). */
public final class FunConfig {
    private FunConfig() {}

    public static final class D {
        // HUD overlays
        public int screenFilter = 0, letterbox = 0;
        public boolean clock = false, clockDigital = true, keystrokes = false, speedometer = false, compass = false;
        public int clockCorner = 1, keysCorner = 2, speedCorner = 3;
        // world cosmetics
        public int hat = 0, aura = 0, orbit = 0;
        public boolean footprints = false;
        // effects
        public boolean seasonal = true, typingSounds = false, dropFlash = true, killStreaks = true;
        public int touchGrassHours = 0, partyTimerMinutes = 0;
        public int wings = 0, balloon = 0, pet = 0, back = 0, overhead = 0;
        public boolean showOthersCosmetics = true;
        public boolean coordsHud = false, ramHud = false, activityHud = false, todoHud = true, hotbarNumbers = false, heldCount = false,
                invFull = false, shutter = true, heartbeat = false;
        public boolean deathQuotes = true, greeting = true, achievementFireworks = true, landing = false, speedLines = false, hitFlash = false,
                rarityBars = false, rainbowSelector = false, fpsHud = false, armorHud = false, effectsHud = false, mobsHud = false, playersHud = false,
                clickSparkles = false, cursorTrail = false;
        public int fpsCorner = 1, armorCorner = 2, effectsCorner = 1, radarCorner = 0;
        public String lastGreeting = "";
        public java.util.Map<String, int[]> bookmarks = new java.util.LinkedHashMap<>();
        public String pin = "", goalDay = "", lastLottery = "", lastBonus = "";
        public int hydration = 0, posture = 0, playGoal = 0, footprintColor = 0, hitColor = 0, typingStyle = 0, bubblesPopped = 0, clickerPrestige = 0;
        public long goalMs = 0;
        public boolean splash = true, sessionCheck = true, pvLinks = true, itemList = true, itemListTab = true, itemListSlots = true;
        public int itemListCols = 0;
        public java.util.List<String> pvHistory = new java.util.ArrayList<>();
        public java.util.List<String> favModules = new java.util.ArrayList<>();
        public java.util.List<String> wardrobeFavs = new java.util.ArrayList<>();
        public java.util.List<String> outfits = new java.util.ArrayList<>();
        public java.util.List<String> forgeTimers = new java.util.ArrayList<>();
        public boolean forgeHud = true, forgeNotify = true, hoppityHud = true, chocolateHelper = true, dailyOutfit = false, marketAlerts = true, dropLog = true, itemAge = true, itemNotesOn = true, dungeonSplits = true, valueHighlight = false, valueLabels = true, purseGraph = false, killCounter = false;
        public int valueThreshold = 2;
        public java.util.Map<String, Long> dungeonPbs = new java.util.HashMap<>();
        public java.util.Map<String, String> itemNotes = new java.util.HashMap<>();
        public java.util.List<String> drops = new java.util.ArrayList<>();
        public String dailyOutfitDay = "";
        // QoL pack
        public boolean qFullbright = false, qAutoSprint = false, qNoFront = false, qScrollLock = false, qSoundBlock = true, qBlockList = true,
                qChatRules = true, qShortcuts = true, qProtect = true, qNoDamage = false, qCmdTooltip = true, qGuiKeys = true, qWardrobeKeys = true,
                qPetHighlight = true, qKeyAlert = true, qSecretChime = false, qQuickClose = true, qDungeonMini = true, qSecretBats = true,
                qDupeClass = true, qSpiritBow = true, qMaskTimers = true, qKuudraBox = true, qFreshTimer = true, qSpawnTimer = true,
                qPillar = true, qAttune = true, qSlayerMini = true, qChalice = true, qRareSea = true, qHuntHighlight = true, qShards = true,
                qHuntaxeLock = false, qPlotBorders = false, qRecipeKey = true;
        public int qTimersCorner = 1;
        public java.util.List<String> qSounds = new java.util.ArrayList<>();
        public java.util.List<String> qBlocked = new java.util.ArrayList<>();
        public java.util.List<String> qRules = new java.util.ArrayList<>();
        public java.util.Map<String, String> qShortcutMap = new java.util.LinkedHashMap<>();
        public java.util.List<String> qProtected = new java.util.ArrayList<>();
        public int pvW = 0, pvH = 0;
        public String sessionClientId = "";
        public boolean goalDone = false, screenRain = false, screenBubbles = false, shootingStars = false, aurora = false, screensaver = false, spotlight = false;
        public int accentPreset = 0, hitSound = 0, fireflies = 0, petAccessory = 0;
        public boolean matrix = false, petNameTag = true;
        public String petName = "";
        public int coordsCorner = 0, ramCorner = 1, activityCorner = 0, todoCorner = 1;
        public java.util.List<String> todos = new java.util.ArrayList<>(), notes = new java.util.ArrayList<>();
        public String birthday = "";
        public int birthdayCelebrated = 0;
        // games
        public int best2048 = 0, bestReactionMs = 0, bestMemoryMoves = 0, minesWins = 0, tttWins = 0;
        public double clickerMelons = 0;
        public int clickerLevel = 0, clickerFarmers = 0;
        public long clickerLast = 0;
        public int chips = 100, bestTetris = 0, sudokuWins = 0, bestInvaders = 0, bjWins = 0, slotsBest = 0, hiloBest = 0, mastermindWins = 0,
                scrambleWins = 0, bestMath = 0, bestTower = 0;
        public int bestFlappy = 0, pongWins = 0, bestBreakout = 0, bestSimon = 0, hangmanWins = 0, wordleWins = 0, guessBest = 0,
                bestWpm = 0, c4Wins = 0, lightsBest = 0, puzzleBest = 0, bestWhack = 0, bestRunner = 0, quizBest = 0;
    }

    public static D c = new D();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("riftkingextras-fun.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    static void load() {
        try {
            if (Files.exists(FILE)) {
                D d = GSON.fromJson(Files.readString(FILE), D.class);
                if (d != null) c = d;
            }
        } catch (Exception ignored) {
        }
        if (c.birthday == null) c.birthday = "";
        if (c.bookmarks == null) c.bookmarks = new java.util.LinkedHashMap<>();
        if (c.pin == null) c.pin = "";
        if (c.goalDay == null) c.goalDay = "";
        if (c.lastLottery == null) c.lastLottery = "";
        if (c.lastBonus == null) c.lastBonus = "";
        if (c.lastGreeting == null) c.lastGreeting = "";
        if (c.petName == null) c.petName = "";
        if (c.pvHistory == null) c.pvHistory = new java.util.ArrayList<>();
        if (c.favModules == null) c.favModules = new java.util.ArrayList<>();
        if (c.wardrobeFavs == null) c.wardrobeFavs = new java.util.ArrayList<>();
        if (c.outfits == null) c.outfits = new java.util.ArrayList<>();
        if (c.forgeTimers == null) c.forgeTimers = new java.util.ArrayList<>();
        if (c.dailyOutfitDay == null) c.dailyOutfitDay = "";
        if (c.drops == null) c.drops = new java.util.ArrayList<>();
        if (c.itemNotes == null) c.itemNotes = new java.util.HashMap<>();
        if (c.dungeonPbs == null) c.dungeonPbs = new java.util.HashMap<>();
        if (c.qSounds == null) c.qSounds = new java.util.ArrayList<>();
        if (c.qBlocked == null) c.qBlocked = new java.util.ArrayList<>();
        if (c.qRules == null) c.qRules = new java.util.ArrayList<>();
        if (c.qShortcutMap == null) c.qShortcutMap = new java.util.LinkedHashMap<>();
        if (c.qProtected == null) c.qProtected = new java.util.ArrayList<>();
        if (c.todos == null) c.todos = new java.util.ArrayList<>();
        if (c.notes == null) c.notes = new java.util.ArrayList<>();
    }

    public static void save() {
        try {
            Files.writeString(FILE, GSON.toJson(c));
        } catch (Exception ignored) {
        }
    }
}
