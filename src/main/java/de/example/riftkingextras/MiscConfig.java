package de.example.riftkingextras;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Small fixes and interface options, stored in config/riftkingextras-misc.json. */
public final class MiscConfig {
    public static volatile boolean keepCursor = true;
    public static volatile int cursorSeconds = 1;
    public static volatile boolean hideRecipeBook = true;
    public static volatile boolean hideShortbowCooldown = true;
    public static volatile boolean hideStatusEffects = false;
    public static volatile boolean hideButtons = false;
    public static final List<String> hiddenButtons = new CopyOnWriteArrayList<>();
    public static final List<String> seenButtons = new CopyOnWriteArrayList<>();
    public static volatile boolean hideDeadEntities = false;
    public static volatile boolean hideGlitchMobs = false;
    public static volatile boolean hideBuggedNameplates = false;
    public static volatile boolean noCropRotation = false;
    public static volatile int cropLocation = 0;   // 0 = only in the Garden, 1 = everywhere
    public static volatile boolean deathSound = false;
    public static volatile int deathVolume = 50;   // percent
    public static volatile int deathSoundType = 0; // 0 = Anvil, 1 = Wither, 2 = Ghast, 3 = Blaze
    public static volatile boolean centeredCrosshair = true;
    public static volatile boolean joinHypixelButton = true;
    public static volatile boolean customTitleScreen = true; // the main menu in the client style
    public static volatile boolean keepServerPacks = true; // no reload of server packs that did not change
    public static volatile boolean autoAcceptPacks = true; // server resource pack prompt: Proceed automatically
    public static volatile boolean solidTooltips = true;   // item tooltips without the see-through background
    public static volatile boolean outlineEnabled = true;  // block outline in the RKE colors
    public static volatile boolean outlinePulse = true;
    public static volatile boolean outlineGlow = true;
    public static volatile int outlineThickness = 2;       // 1..5
    public static volatile boolean riftWater = true;       // purple water in the Rift
    public static volatile boolean riftLight = true;       // purple block light in the Rift
    public static volatile boolean shootingStars = true;   // shooting stars in the rift sky
    public static volatile boolean waterSparkle = true;    // glints on the water surface
    public static volatile boolean waterSparkleEverywhere = false;
    public static volatile boolean browserMode = false;    // false = Doomscroll (portrait), true = browser (16:9)
    public static volatile boolean browserHud = true;      // show the browser as a window in the HUD
    public static volatile boolean doomscrollEnabled = true; // the whole Doomscroll / browser feature
    public static volatile boolean lookFilter = true, lookStrong = false, lookOutline = false; // RKE Look screen filter
    public static volatile boolean lookTextures = false; // Rift textures (recolored while loading)
    public static volatile int theme = 0; // 0 = Melon, 1 = Rift, 2 = Rind (quiet Melon)
    public static volatile boolean windowIcon = true; // MelonClient logo in the taskbar
    public static volatile boolean melonScreens = true; // server list and connecting screens in the melon look
    public static volatile boolean melonMenuItem = true; // MelonClient logo instead of the SkyBlock Menu nether star
    public static volatile boolean melonButtons = true; // every button and slider in the game in the melon look
    public static volatile boolean achievements = true, achievementPopups = true;
    public static volatile boolean drops = true, dropsPrices = true, dropsHoldChat = true, dropsCalm = false, dropsShort = false, dropsShowHint = true;
    public static volatile int dropsMinPrice = 0, dropsVolume = 100, dropsSize = 100;
    public static volatile boolean dropsPerSource = true, dropsCoflnet = true;
    public static volatile boolean riftEnigma = true, riftEnigmaShowFound = false, riftEffigies = true, riftMirrorverse = true, riftHealWarning = true;
    public static volatile int riftHealHearts = 5;
    public static volatile boolean farmHud = true, farmHudOnlyFarming = true, gardenMouseLock = false, gardenMouseLockGround = false, gardenVisitors = true;
    public static volatile int farmX = 8, farmY = 200;
    public static volatile float farmScale = 1.0f;
    public static volatile boolean slayer = true, slayerHud = true, slayerAlerts = true, slayerTimeChat = true, slayerVampire = true, slayerBeacons = true;
    public static volatile int slayerX = -1, slayerY = 60;
    public static volatile float slayerScale = 1.0f;
    public static volatile boolean miningHelpers = true, miningHud = true, miningCorpses = true, miningFrost = true;
    public static volatile int miningX = -1, miningY = 200;
    public static volatile float miningScale = 1.0f;
    public static volatile boolean fishing = true, fishingHud = true, fishingAlerts = true, fishingReel = true, experiments = true, zealotAlert = true;
    public static volatile int fishingX = 8, fishingY = 60;
    public static volatile float fishingScale = 1.0f;
    public static volatile boolean dungeons = true, dungeonTerminals = true, dungeonChestProfit = true, dungeonScoreHud = true, dungeonScoreAlerts = true;
    public static volatile int dscoreX = -1, dscoreY = 40, dmapX = 8, dmapY = 8;
    public static volatile boolean dungeonMap = true;
    public static volatile float dmapScale = 1.0f;
    public static volatile float dscoreScale = 1.0f;
    public static volatile int chatFilters = 307;
    public static volatile boolean remindDarkAuction = true, remindJacob = true;
    public static volatile boolean fairySouls = true, compactDamage = true, healthBars = true, itemPickups = false, tabHud = true, tabHudHidePlayers = false, hideHudsOnTab = true, softShadows = true;
    public static volatile boolean crimson = true, kuudraWaypoints = true, kuudraDanger = true, kuudraArrowPoison = true, dojoHelpers = true;
    public static volatile boolean partyFinder = true;
    public static volatile int partyFinderClass = 0;
    public static volatile int crosshairStyle = 0;
    public static volatile boolean crosshairAccent = true, lowHealthVignette = true, levelConfetti = true;
    public static volatile boolean waypoints = true, waypointHint = true, infoBar = true, cookieWarning = true;
    public static volatile int infoX = -1, infoY = 140;
    public static volatile float infoScale = 1.0f;
    public static volatile boolean itemPricesFlip = true, hitMarker = false, hitMarkerSound = false, gardenAlerts = true, windowTitle = true, itemGlow = true, riftTimeWarning = true, bazaarOrders = true;
    public static volatile int snow = 1, melonGameBest = 0, lockedSlots = 0, chatTimestamps = 0, cape = 0, killEffect = 0, confettiStyle = 0, viewX = 0, viewY = 0, viewZ = 0, viewScale = 100, trail = 0, weather = 0, snakeBest = 0;
    public static volatile boolean capeOverride = false, killEffectSound = true, chatEmotes = true, mentionPing = true;
    public static volatile boolean zoom = true, zoomSmooth = true, shopValue = true, dailyFortune = true, freelook = true, deathWaypoint = true, itemDetails = true, slayerBossBox = true, starredMobs = true, itemRename = true, festivalReminders = true, abilityReady = true, quickWarp = true, chromaAccent = false;
    public static volatile String lastFortuneDay = "", lastSeenVersion = "";
    public static volatile boolean itemPrices = true, itemPricesNpc = true, chestValue = true, invSearch = true, quiverWarning = true;
    public static volatile boolean invLogo = true, invTitle = true, coopMode = false; // inventory screen
    public static volatile String coopPartner = "", coopLogo = "";
    public static volatile int coopSize = 88; // partner logo size in percent of "same letter height"
    public static volatile boolean petEnabled = true, petBubbles = true; // companion
    public static volatile int petSkin = 0, petX = -1, petY = -1;
    public static volatile float petScale = 1.0f;
    public static volatile boolean lookChests = true, lookParticles = true, lookHitColor = true, camLean = false, camShake = false, uiSounds = true; // RKE Look extras
    public static volatile boolean stylizedChat = true;    // stylized chat badges
    public static volatile boolean stylizedChatPrefixes = true;
    public static volatile boolean stylizedChatNames = true;
    public static volatile boolean stylizedChatHideRank = false;
    public static volatile boolean stylizedChatHideGuildRank = false;
    public static volatile boolean stylizedChatHideEmblems = false;
    public static volatile boolean stylizedChatAlignLevels = true;
    public static volatile boolean stylizedChatWhiteText = true;
    public static volatile int browserHudX = 8, browserHudY = 8, browserHudWidth = 240;
    public static volatile String browserHome = "https://www.youtube.com";
    public static volatile String browserLastUrl = "";
    public static volatile boolean riftWallpaper = true;   // live wallpaper in the main menu
    public static volatile boolean wallpaperLightning = true;
    public static volatile boolean wallpaperGlitch = true;
    public static volatile boolean fourthWall = true;      // the mod talks to you now and then
    public static volatile boolean riftPhone = true;       // very rare calls from the Rift
    public static volatile boolean rkeLoading = true;      // loading screen in the RKE style
    public static volatile boolean rkeDisconnect = true;   // disconnect screen in the RKE style
    public static volatile boolean settingsIntro = true;   // opening animation of the settings
    public static volatile boolean pauseQuotes = true;     // random quote in the pause menu
    public static volatile int hudStyle = 0;               // 0 Original, 1 Void, 2 Rift Tear, 3 Aurora
    public static volatile boolean hudStyleMenus = false;  // the style also on menus, storage and settings
    public static volatile boolean wrappedCollect = true;  // collect the data for RKE Wrapped
    public static volatile boolean noLoadingScreen = true; // no "Loading terrain" screen on servers
    public static volatile boolean funTransition = true;   // rift transition after a warp
    public static volatile boolean funTrail = false;       // purple splinter trail
    public static volatile boolean funTrailOthers = true;  // also behind other RKE users
    public static volatile int funTrailDensity = 2;        // 1..3
    public static volatile boolean funPanic = true;        // race panic mode
    public static volatile boolean funPanicSound = true;
    public static volatile int funPanicPercent = 10;       // per mille of the collection: 10 = 1 %
    public static volatile boolean funHeadBob = true;      // nod to the music
    public static volatile int funBpm = 110;
    public static volatile boolean motesTooltip = true;    // motes sell price in the item tooltip
    public static volatile int motesBurgers = 0;           // McGrubber Burgers eaten (0-5, +5 % each)
    public static volatile boolean updateCheck = true;     // look for a new version on GitHub
    public static volatile boolean updateInstall = true;   // download it and swap it in at the next start
    public static volatile boolean nametagIcon = true;     // RKE icon in the nametag of mod users
    public static volatile boolean riftSky = true;         // the animated rift skybox
    public static volatile int riftSkySpeed = 100;         // percent
    public static volatile int riftSkyBrightness = 100;    // percent
    public static volatile int riftSkyCracks = 100;        // percent, how strong the glowing rifts are
    public static volatile boolean riftSkyHideSun = false; // no sun, moon and vanilla stars
    public static volatile boolean riftSkyFollowDay = true; // darker at night
    public static volatile boolean riftSkyFog = true;      // purple distance fog that fits the sky

    static final String[] DEFAULT_BUTTONS = {"Singleplayer", "Multiplayer", "Minecraft Realms", "Mods", "Options...",
            "Quit Game", "Language", "Accessibility", "Back to Game", "Advancements", "Statistics", "Give Feedback",
            "Report Bugs", "Server Links", "Player Reporting", "Open to LAN", "Friends", "Disconnect"};

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("riftkingextras-misc.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static class Data {
        boolean keepCursor = true, hideRecipeBook = true, hideShortbowCooldown = true, hideStatusEffects = false;
        boolean hideButtons = false, hideDeadEntities = false, hideGlitchMobs = false, hideBuggedNameplates = false;
        boolean noCropRotation = false, deathSound = false, centeredCrosshair = true, joinHypixelButton = true;
        boolean keepServerPacks = true, autoAcceptPacks = true, customTitleScreen = true, solidTooltips = true;
        boolean nametagIcon = true, motesTooltip = true, updateCheck = true, updateInstall = true;
        int motesBurgers = 0;
        boolean noLoadingScreen = true, wrappedCollect = true, hudStyleMenus = false;
        int hudStyle = 0;
        boolean pauseQuotes = true, settingsIntro = true, rkeLoading = true, rkeDisconnect = true;
        boolean outlineEnabled = true, outlinePulse = true, outlineGlow = true, riftWater = true;
        boolean browserMode = false, browserHud = true, doomscrollEnabled = true;
        boolean lookFilter = true, lookStrong = false, lookOutline = false, lookTextures = false;
        int theme = 0;
        boolean windowIcon = true;
        boolean melonScreens = true;
        boolean melonButtons = true;
        boolean melonMenuItem = true;
        boolean achievements = true, achievementPopups = true;
        boolean drops = true, dropsPrices = true, dropsHoldChat = true, dropsCalm = false, dropsShort = false, dropsShowHint = true;
        int dropsMinPrice = 0, dropsVolume = 100, dropsSize = 100;
        boolean dropsPerSource = true, dropsCoflnet = true;
        boolean riftEnigma = true, riftEnigmaShowFound = false, riftEffigies = true, riftMirrorverse = true, riftHealWarning = true;
        int riftHealHearts = 5;
        boolean farmHud = true, farmHudOnlyFarming = true, gardenMouseLock = false, gardenMouseLockGround = false, gardenVisitors = true;
        int farmX = 8, farmY = 200;
        float farmScale = 1.0f;
        boolean slayer = true, slayerHud = true, slayerAlerts = true, slayerTimeChat = true, slayerVampire = true, slayerBeacons = true;
        int slayerX = -1, slayerY = 60;
        float slayerScale = 1.0f;
        boolean miningHelpers = true, miningHud = true, miningCorpses = true, miningFrost = true;
        int miningX = -1, miningY = 200;
        float miningScale = 1.0f;
        boolean fishing = true, fishingHud = true, fishingAlerts = true, fishingReel = true, experiments = true, zealotAlert = true;
        int fishingX = 8, fishingY = 60;
        float fishingScale = 1.0f;
        boolean dungeons = true, dungeonTerminals = true, dungeonChestProfit = true, dungeonScoreHud = true, dungeonScoreAlerts = true;
        int dscoreX = -1, dscoreY = 40, dmapX = 8, dmapY = 8;
        boolean dungeonMap = true;
        float dmapScale = 1.0f;
        float dscoreScale = 1.0f;
        int chatFilters = 307;
        boolean remindDarkAuction = true, remindJacob = true;
        boolean fairySouls = true, compactDamage = true, healthBars = true, itemPickups = false, tabHud = true, tabHudHidePlayers = false, hideHudsOnTab = true, softShadows = true;
        boolean crimson = true, kuudraWaypoints = true, kuudraDanger = true, kuudraArrowPoison = true, dojoHelpers = true;
        boolean partyFinder = true;
        int partyFinderClass = 0;
        int crosshairStyle = 0;
        boolean crosshairAccent = true, lowHealthVignette = true, levelConfetti = true;
        boolean waypoints = true, waypointHint = true, infoBar = true, cookieWarning = true;
        int infoX = -1, infoY = 140;
        float infoScale = 1.0f;
        boolean itemPricesFlip = true, hitMarker = false, hitMarkerSound = false, gardenAlerts = true, windowTitle = true, itemGlow = true, riftTimeWarning = true, bazaarOrders = true;
        int snow = 1, melonGameBest = 0, lockedSlots = 0, chatTimestamps = 0, cape = 0, killEffect = 0, confettiStyle = 0, viewX = 0, viewY = 0, viewZ = 0, viewScale = 100, trail = 0, weather = 0, snakeBest = 0;
        boolean capeOverride = false, killEffectSound = true, chatEmotes = true, mentionPing = true;
        boolean zoom = true, zoomSmooth = true, shopValue = true, dailyFortune = true, freelook = true, deathWaypoint = true, itemDetails = true, slayerBossBox = true, starredMobs = true, itemRename = true, festivalReminders = true, abilityReady = true, quickWarp = true, chromaAccent = false;
        String lastFortuneDay = "", lastSeenVersion = "";
        boolean itemPrices = true, itemPricesNpc = true, chestValue = true, invSearch = true, quiverWarning = true;
        boolean invLogo = true, invTitle = true, coopMode = false;
        String coopPartner = "", coopLogo = "";
        int coopSize = 88;
        boolean petEnabled = true, petBubbles = true;
        int petSkin = 0, petX = -1, petY = -1;
        float petScale = 1.0f;
        boolean lookChests = true, lookParticles = true, lookHitColor = true, camLean = false, camShake = false, uiSounds = true;
        boolean stylizedChat = true, stylizedChatPrefixes = true, stylizedChatNames = true, stylizedChatHideRank = false, stylizedChatHideGuildRank = false, stylizedChatHideEmblems = false, stylizedChatAlignLevels = true, stylizedChatWhiteText = true;
        int browserHudX = 8, browserHudY = 8, browserHudWidth = 240;
        String browserHome = "https://www.youtube.com", browserLastUrl = "";
        boolean fourthWall = true, riftPhone = true, riftWallpaper = true, wallpaperLightning = true, wallpaperGlitch = true;
        boolean riftLight = true, shootingStars = true, waterSparkle = true, waterSparkleEverywhere = false;
        int outlineThickness = 2;
        boolean funTransition = true, funTrail = false, funTrailOthers = true, funPanic = true, funPanicSound = true, funHeadBob = true;
        int funTrailDensity = 2, funPanicPercent = 10, funBpm = 110;
        boolean riftSky = true, riftSkyHideSun = false, riftSkyFollowDay = true, riftSkyFog = true;
        int riftSkySpeed = 100, riftSkyBrightness = 100, riftSkyCracks = 100;
        int cursorSeconds = 1, cropLocation = 0, deathVolume = 50, deathSoundType = 0;
        List<String> hiddenButtons = new ArrayList<>(), seenButtons = new ArrayList<>();
    }

    private MiscConfig() {}

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                Data d = GSON.fromJson(Files.readString(FILE), Data.class);
                if (d != null) {
                    keepCursor = d.keepCursor; hideRecipeBook = d.hideRecipeBook; hideShortbowCooldown = d.hideShortbowCooldown;
                    hideStatusEffects = d.hideStatusEffects; hideButtons = d.hideButtons; hideDeadEntities = d.hideDeadEntities;
                    hideGlitchMobs = d.hideGlitchMobs; hideBuggedNameplates = d.hideBuggedNameplates;
                    noCropRotation = d.noCropRotation; deathSound = d.deathSound; centeredCrosshair = d.centeredCrosshair;
                    joinHypixelButton = d.joinHypixelButton; keepServerPacks = d.keepServerPacks; autoAcceptPacks = d.autoAcceptPacks; customTitleScreen = d.customTitleScreen;
                    solidTooltips = d.solidTooltips;
                    nametagIcon = d.nametagIcon; motesTooltip = d.motesTooltip; updateCheck = d.updateCheck; updateInstall = d.updateInstall;
                    motesBurgers = Math.max(0, Math.min(5, d.motesBurgers));
                    noLoadingScreen = d.noLoadingScreen; wrappedCollect = d.wrappedCollect;
                    hudStyle = Math.max(0, Math.min(HudStyle.NAMES.length - 1, d.hudStyle)); hudStyleMenus = d.hudStyleMenus; pauseQuotes = d.pauseQuotes; settingsIntro = d.settingsIntro; rkeLoading = d.rkeLoading; rkeDisconnect = d.rkeDisconnect;
                    outlineEnabled = d.outlineEnabled; outlinePulse = d.outlinePulse; outlineGlow = d.outlineGlow; riftWater = d.riftWater;
                    outlineThickness = Math.max(1, Math.min(5, d.outlineThickness));
                    fourthWall = d.fourthWall; riftPhone = d.riftPhone;
                    browserMode = d.browserMode; browserHud = d.browserHud; doomscrollEnabled = d.doomscrollEnabled;
                    lookFilter = d.lookFilter; lookStrong = d.lookStrong; lookOutline = d.lookOutline; lookTextures = d.lookTextures;
                    theme = d.theme == 1 || d.theme == 2 ? d.theme : 0;
                    windowIcon = d.windowIcon;
                    melonScreens = d.melonScreens;
                    melonButtons = d.melonButtons;
                    melonMenuItem = d.melonMenuItem;
                    achievements = d.achievements; achievementPopups = d.achievementPopups;
                    drops = d.drops; dropsPrices = d.dropsPrices; dropsHoldChat = d.dropsHoldChat; dropsCalm = d.dropsCalm;
                    dropsShort = d.dropsShort; dropsShowHint = d.dropsShowHint; dropsMinPrice = d.dropsMinPrice; dropsVolume = d.dropsVolume;
                    dropsSize = d.dropsSize; dropsPerSource = d.dropsPerSource; dropsCoflnet = d.dropsCoflnet;
                    riftEnigma = d.riftEnigma; riftEnigmaShowFound = d.riftEnigmaShowFound; riftEffigies = d.riftEffigies;
                    riftMirrorverse = d.riftMirrorverse; riftHealWarning = d.riftHealWarning; riftHealHearts = d.riftHealHearts;
                    farmHud = d.farmHud; farmHudOnlyFarming = d.farmHudOnlyFarming; gardenMouseLock = d.gardenMouseLock; gardenMouseLockGround = d.gardenMouseLockGround;
                    slayer = d.slayer; slayerHud = d.slayerHud; slayerAlerts = d.slayerAlerts; slayerTimeChat = d.slayerTimeChat; slayerVampire = d.slayerVampire;
                    slayerBeacons = d.slayerBeacons; slayerX = d.slayerX; slayerY = d.slayerY; slayerScale = d.slayerScale > 0.2f && d.slayerScale < 5f ? d.slayerScale : 1.0f;
                    miningHelpers = d.miningHelpers; miningHud = d.miningHud; miningCorpses = d.miningCorpses; miningFrost = d.miningFrost;
                    miningX = d.miningX; miningY = d.miningY; miningScale = d.miningScale > 0.2f && d.miningScale < 5f ? d.miningScale : 1.0f;
                    fishing = d.fishing; fishingHud = d.fishingHud; fishingAlerts = d.fishingAlerts; fishingReel = d.fishingReel; experiments = d.experiments; zealotAlert = d.zealotAlert;
                    fishingX = d.fishingX; fishingY = d.fishingY; fishingScale = d.fishingScale > 0.2f && d.fishingScale < 5f ? d.fishingScale : 1.0f;
                    dungeons = d.dungeons; dungeonTerminals = d.dungeonTerminals; dungeonChestProfit = d.dungeonChestProfit; dungeonScoreHud = d.dungeonScoreHud; dungeonScoreAlerts = d.dungeonScoreAlerts;
                    dscoreX = d.dscoreX; dscoreY = d.dscoreY; dmapX = d.dmapX; dmapY = d.dmapY; dungeonMap = d.dungeonMap; dmapScale = d.dmapScale > 0.2f && d.dmapScale < 5f ? d.dmapScale : 1.0f; dscoreScale = d.dscoreScale > 0.2f && d.dscoreScale < 5f ? d.dscoreScale : 1.0f;
                    chatFilters = d.chatFilters; remindDarkAuction = d.remindDarkAuction; remindJacob = d.remindJacob;
                    fairySouls = d.fairySouls; compactDamage = d.compactDamage; healthBars = d.healthBars; itemPickups = d.itemPickups; tabHud = d.tabHud; tabHudHidePlayers = d.tabHudHidePlayers; hideHudsOnTab = d.hideHudsOnTab; softShadows = d.softShadows;
                    crimson = d.crimson; kuudraWaypoints = d.kuudraWaypoints; kuudraDanger = d.kuudraDanger; kuudraArrowPoison = d.kuudraArrowPoison; dojoHelpers = d.dojoHelpers;
                    partyFinder = d.partyFinder; partyFinderClass = d.partyFinderClass;
                    crosshairStyle = d.crosshairStyle; crosshairAccent = d.crosshairAccent; lowHealthVignette = d.lowHealthVignette; levelConfetti = d.levelConfetti;
                    waypoints = d.waypoints; waypointHint = d.waypointHint; infoBar = d.infoBar; cookieWarning = d.cookieWarning;
                    infoX = d.infoX; infoY = d.infoY; infoScale = d.infoScale > 0.2f && d.infoScale < 5f ? d.infoScale : 1.0f;
                    itemPricesFlip = d.itemPricesFlip; hitMarker = d.hitMarker; hitMarkerSound = d.hitMarkerSound; gardenAlerts = d.gardenAlerts; windowTitle = d.windowTitle; itemGlow = d.itemGlow; snow = d.snow; melonGameBest = d.melonGameBest; lockedSlots = d.lockedSlots; chatTimestamps = d.chatTimestamps; cape = d.cape; capeOverride = d.capeOverride; killEffect = d.killEffect; confettiStyle = d.confettiStyle; killEffectSound = d.killEffectSound; chatEmotes = d.chatEmotes; mentionPing = d.mentionPing; viewX = d.viewX; viewY = d.viewY; viewZ = d.viewZ; trail = d.trail; weather = d.weather; snakeBest = d.snakeBest; viewScale = d.viewScale >= 30 && d.viewScale <= 200 ? d.viewScale : 100; zoom = d.zoom; zoomSmooth = d.zoomSmooth; shopValue = d.shopValue; dailyFortune = d.dailyFortune; freelook = d.freelook; deathWaypoint = d.deathWaypoint; itemDetails = d.itemDetails; slayerBossBox = d.slayerBossBox; starredMobs = d.starredMobs; itemRename = d.itemRename; festivalReminders = d.festivalReminders; abilityReady = d.abilityReady; quickWarp = d.quickWarp; chromaAccent = d.chromaAccent; lastFortuneDay = d.lastFortuneDay == null ? "" : d.lastFortuneDay; lastSeenVersion = d.lastSeenVersion == null ? "" : d.lastSeenVersion; riftTimeWarning = d.riftTimeWarning; bazaarOrders = d.bazaarOrders; itemPrices = d.itemPrices; itemPricesNpc = d.itemPricesNpc; chestValue = d.chestValue; invSearch = d.invSearch; quiverWarning = d.quiverWarning;
                    gardenVisitors = d.gardenVisitors; farmX = d.farmX; farmY = d.farmY; farmScale = d.farmScale > 0.2f && d.farmScale < 5f ? d.farmScale : 1.0f;
                    invLogo = d.invLogo; invTitle = d.invTitle; coopMode = d.coopMode; coopPartner = d.coopPartner == null ? "" : d.coopPartner; coopLogo = d.coopLogo == null ? "" : d.coopLogo; coopSize = d.coopSize >= 30 && d.coopSize <= 200 ? d.coopSize : 88;
                    petEnabled = d.petEnabled; petBubbles = d.petBubbles; petSkin = d.petSkin; petX = d.petX; petY = d.petY; petScale = d.petScale > 0.2f && d.petScale < 5f ? d.petScale : 1.0f;
                    lookChests = d.lookChests; lookParticles = d.lookParticles; lookHitColor = d.lookHitColor; camLean = d.camLean; camShake = d.camShake; uiSounds = d.uiSounds;
                    stylizedChat = d.stylizedChat; stylizedChatPrefixes = d.stylizedChatPrefixes; stylizedChatNames = d.stylizedChatNames; stylizedChatHideRank = d.stylizedChatHideRank; stylizedChatHideGuildRank = d.stylizedChatHideGuildRank; stylizedChatHideEmblems = d.stylizedChatHideEmblems; stylizedChatAlignLevels = d.stylizedChatAlignLevels; stylizedChatWhiteText = d.stylizedChatWhiteText;
                    browserHudX = d.browserHudX; browserHudY = d.browserHudY; browserHudWidth = Math.max(120, Math.min(1200, d.browserHudWidth));
                    if (d.browserHome != null && !d.browserHome.isBlank()) browserHome = d.browserHome;
                    browserLastUrl = d.browserLastUrl == null ? "" : d.browserLastUrl;
                    riftWallpaper = d.riftWallpaper; wallpaperLightning = d.wallpaperLightning; wallpaperGlitch = d.wallpaperGlitch;
                    riftLight = d.riftLight; shootingStars = d.shootingStars; waterSparkle = d.waterSparkle; waterSparkleEverywhere = d.waterSparkleEverywhere;
                    funTransition = d.funTransition; funTrail = d.funTrail; funTrailOthers = d.funTrailOthers;
                    funPanic = d.funPanic; funPanicSound = d.funPanicSound; funHeadBob = d.funHeadBob;
                    funTrailDensity = Math.max(1, Math.min(3, d.funTrailDensity));
                    funPanicPercent = Math.max(1, Math.min(100, d.funPanicPercent));
                    funBpm = Math.max(60, Math.min(180, d.funBpm));
                    riftSky = d.riftSky; riftSkyHideSun = d.riftSkyHideSun; riftSkyFollowDay = d.riftSkyFollowDay; riftSkyFog = d.riftSkyFog;
                    riftSkySpeed = Math.max(0, Math.min(300, d.riftSkySpeed));
                    riftSkyBrightness = Math.max(20, Math.min(200, d.riftSkyBrightness));
                    riftSkyCracks = Math.max(0, Math.min(200, d.riftSkyCracks));
                    cursorSeconds = Math.max(1, Math.min(5, d.cursorSeconds));
                    cropLocation = Math.max(0, Math.min(1, d.cropLocation));
                    deathVolume = Math.max(0, Math.min(100, d.deathVolume));
                    deathSoundType = Math.max(0, Math.min(3, d.deathSoundType));
                    hiddenButtons.clear();
                    if (d.hiddenButtons != null) hiddenButtons.addAll(d.hiddenButtons);
                    seenButtons.clear();
                    if (d.seenButtons != null) seenButtons.addAll(d.seenButtons);
                }
            }
        } catch (Exception ignored) {}
        for (String b : DEFAULT_BUTTONS) if (!seenButtons.contains(b)) seenButtons.add(b);
    }

    public static synchronized void save() {
        try {
            Data d = new Data();
            d.keepCursor = keepCursor; d.hideRecipeBook = hideRecipeBook; d.hideShortbowCooldown = hideShortbowCooldown;
            d.hideStatusEffects = hideStatusEffects; d.hideButtons = hideButtons; d.hideDeadEntities = hideDeadEntities;
            d.hideGlitchMobs = hideGlitchMobs; d.hideBuggedNameplates = hideBuggedNameplates;
            d.noCropRotation = noCropRotation; d.deathSound = deathSound; d.centeredCrosshair = centeredCrosshair;
            d.joinHypixelButton = joinHypixelButton; d.keepServerPacks = keepServerPacks; d.autoAcceptPacks = autoAcceptPacks; d.customTitleScreen = customTitleScreen; d.solidTooltips = solidTooltips;
            d.nametagIcon = nametagIcon; d.motesTooltip = motesTooltip; d.motesBurgers = motesBurgers;
            d.updateCheck = updateCheck; d.updateInstall = updateInstall;
            d.noLoadingScreen = noLoadingScreen; d.wrappedCollect = wrappedCollect;
            d.hudStyle = hudStyle; d.hudStyleMenus = hudStyleMenus; d.pauseQuotes = pauseQuotes; d.settingsIntro = settingsIntro; d.rkeLoading = rkeLoading; d.rkeDisconnect = rkeDisconnect;
            d.outlineEnabled = outlineEnabled; d.outlinePulse = outlinePulse; d.outlineGlow = outlineGlow; d.riftWater = riftWater; d.outlineThickness = outlineThickness;
            d.fourthWall = fourthWall; d.riftPhone = riftPhone;
            d.stylizedChat = stylizedChat; d.stylizedChatPrefixes = stylizedChatPrefixes; d.stylizedChatNames = stylizedChatNames; d.stylizedChatHideRank = stylizedChatHideRank; d.stylizedChatHideGuildRank = stylizedChatHideGuildRank; d.stylizedChatHideEmblems = stylizedChatHideEmblems; d.stylizedChatAlignLevels = stylizedChatAlignLevels; d.stylizedChatWhiteText = stylizedChatWhiteText;
            d.browserMode = browserMode; d.browserHud = browserHud; d.doomscrollEnabled = doomscrollEnabled; d.lookFilter = lookFilter; d.lookStrong = lookStrong; d.lookOutline = lookOutline; d.lookTextures = lookTextures; d.lookChests = lookChests; d.lookParticles = lookParticles; d.lookHitColor = lookHitColor; d.camLean = camLean; d.camShake = camShake; d.uiSounds = uiSounds; d.theme = theme; d.windowIcon = windowIcon; d.melonScreens = melonScreens; d.melonButtons = melonButtons; d.melonMenuItem = melonMenuItem; d.achievements = achievements; d.achievementPopups = achievementPopups;
        d.drops = drops; d.dropsPrices = dropsPrices; d.dropsHoldChat = dropsHoldChat; d.dropsCalm = dropsCalm;
        d.dropsShort = dropsShort; d.dropsShowHint = dropsShowHint; d.dropsMinPrice = dropsMinPrice; d.dropsVolume = dropsVolume;
        d.dropsSize = dropsSize; d.dropsPerSource = dropsPerSource; d.dropsCoflnet = dropsCoflnet;
        d.riftEnigma = riftEnigma; d.riftEnigmaShowFound = riftEnigmaShowFound; d.riftEffigies = riftEffigies;
        d.riftMirrorverse = riftMirrorverse; d.riftHealWarning = riftHealWarning; d.riftHealHearts = riftHealHearts;
        d.farmHud = farmHud; d.farmHudOnlyFarming = farmHudOnlyFarming; d.gardenMouseLock = gardenMouseLock; d.gardenMouseLockGround = gardenMouseLockGround;
        d.slayer = slayer; d.slayerHud = slayerHud; d.slayerAlerts = slayerAlerts; d.slayerTimeChat = slayerTimeChat; d.slayerVampire = slayerVampire;
        d.slayerBeacons = slayerBeacons; d.slayerX = slayerX; d.slayerY = slayerY; d.slayerScale = slayerScale;
        d.miningHelpers = miningHelpers; d.miningHud = miningHud; d.miningCorpses = miningCorpses; d.miningFrost = miningFrost;
        d.miningX = miningX; d.miningY = miningY; d.miningScale = miningScale;
        d.fishing = fishing; d.fishingHud = fishingHud; d.fishingAlerts = fishingAlerts; d.fishingReel = fishingReel; d.experiments = experiments; d.zealotAlert = zealotAlert;
        d.fishingX = fishingX; d.fishingY = fishingY; d.fishingScale = fishingScale;
        d.dungeons = dungeons; d.dungeonTerminals = dungeonTerminals; d.dungeonChestProfit = dungeonChestProfit; d.dungeonScoreHud = dungeonScoreHud; d.dungeonScoreAlerts = dungeonScoreAlerts;
        d.dscoreX = dscoreX; d.dscoreY = dscoreY; d.dmapX = dmapX; d.dmapY = dmapY; d.dungeonMap = dungeonMap; d.dmapScale = dmapScale; d.dscoreScale = dscoreScale;
        d.chatFilters = chatFilters; d.remindDarkAuction = remindDarkAuction; d.remindJacob = remindJacob;
        d.fairySouls = fairySouls; d.compactDamage = compactDamage; d.healthBars = healthBars; d.itemPickups = itemPickups; d.tabHud = tabHud; d.tabHudHidePlayers = tabHudHidePlayers; d.hideHudsOnTab = hideHudsOnTab; d.softShadows = softShadows;
        d.crimson = crimson; d.kuudraWaypoints = kuudraWaypoints; d.kuudraDanger = kuudraDanger; d.kuudraArrowPoison = kuudraArrowPoison; d.dojoHelpers = dojoHelpers;
        d.partyFinder = partyFinder; d.partyFinderClass = partyFinderClass;
        d.crosshairStyle = crosshairStyle; d.crosshairAccent = crosshairAccent; d.lowHealthVignette = lowHealthVignette; d.levelConfetti = levelConfetti;
        d.waypoints = waypoints; d.waypointHint = waypointHint; d.infoBar = infoBar; d.cookieWarning = cookieWarning;
        d.infoX = infoX; d.infoY = infoY; d.infoScale = infoScale;
        d.itemPricesFlip = itemPricesFlip; d.hitMarker = hitMarker; d.hitMarkerSound = hitMarkerSound; d.gardenAlerts = gardenAlerts; d.windowTitle = windowTitle; d.itemGlow = itemGlow; d.snow = snow; d.melonGameBest = melonGameBest; d.lockedSlots = lockedSlots; d.chatTimestamps = chatTimestamps; d.cape = cape; d.capeOverride = capeOverride; d.killEffect = killEffect; d.confettiStyle = confettiStyle; d.killEffectSound = killEffectSound; d.chatEmotes = chatEmotes; d.mentionPing = mentionPing; d.viewX = viewX; d.viewY = viewY; d.viewZ = viewZ; d.trail = trail; d.weather = weather; d.snakeBest = snakeBest; d.viewScale = viewScale; d.zoom = zoom; d.zoomSmooth = zoomSmooth; d.shopValue = shopValue; d.dailyFortune = dailyFortune; d.freelook = freelook; d.deathWaypoint = deathWaypoint; d.itemDetails = itemDetails; d.slayerBossBox = slayerBossBox; d.starredMobs = starredMobs; d.itemRename = itemRename; d.festivalReminders = festivalReminders; d.abilityReady = abilityReady; d.quickWarp = quickWarp; d.chromaAccent = chromaAccent; d.lastFortuneDay = lastFortuneDay; d.lastSeenVersion = lastSeenVersion; d.riftTimeWarning = riftTimeWarning; d.bazaarOrders = bazaarOrders; d.itemPrices = itemPrices; d.itemPricesNpc = itemPricesNpc; d.chestValue = chestValue; d.invSearch = invSearch; d.quiverWarning = quiverWarning;
        d.gardenVisitors = gardenVisitors; d.farmX = farmX; d.farmY = farmY; d.farmScale = farmScale; d.invLogo = invLogo; d.invTitle = invTitle; d.coopMode = coopMode; d.coopPartner = coopPartner; d.coopLogo = coopLogo; d.coopSize = coopSize; d.petEnabled = petEnabled; d.petBubbles = petBubbles; d.petSkin = petSkin; d.petX = petX; d.petY = petY; d.petScale = petScale; d.browserHudX = browserHudX; d.browserHudY = browserHudY;
            d.browserHudWidth = browserHudWidth; d.browserHome = browserHome; d.browserLastUrl = browserLastUrl;
            d.riftWallpaper = riftWallpaper; d.wallpaperLightning = wallpaperLightning; d.wallpaperGlitch = wallpaperGlitch;
            d.riftLight = riftLight; d.shootingStars = shootingStars; d.waterSparkle = waterSparkle; d.waterSparkleEverywhere = waterSparkleEverywhere;
            d.funTransition = funTransition; d.funTrail = funTrail; d.funTrailOthers = funTrailOthers; d.funTrailDensity = funTrailDensity;
            d.funPanic = funPanic; d.funPanicSound = funPanicSound; d.funPanicPercent = funPanicPercent;
            d.funHeadBob = funHeadBob; d.funBpm = funBpm;
            d.riftSky = riftSky; d.riftSkyHideSun = riftSkyHideSun; d.riftSkyFollowDay = riftSkyFollowDay; d.riftSkyFog = riftSkyFog;
            d.riftSkySpeed = riftSkySpeed; d.riftSkyBrightness = riftSkyBrightness; d.riftSkyCracks = riftSkyCracks; d.cursorSeconds = cursorSeconds; d.cropLocation = cropLocation;
            d.deathVolume = deathVolume; d.deathSoundType = deathSoundType;
            d.hiddenButtons = new ArrayList<>(hiddenButtons);
            d.seenButtons = new ArrayList<>(seenButtons);
            Files.writeString(FILE, GSON.toJson(d));
        } catch (Exception ignored) {}
    }
}
