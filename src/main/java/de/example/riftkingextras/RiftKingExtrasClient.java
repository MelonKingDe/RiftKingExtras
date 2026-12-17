package de.example.riftkingextras;

import com.mojang.blaze3d.platform.InputConstants;
import de.example.riftkingextras.mixin.AbstractContainerScreenAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

public class RiftKingExtrasClient implements ClientModInitializer {
    /** All HUDs hang in before this vanilla element (early, like SkyHanni's): under scoreboard, chat and tab list. */
    public static final Identifier HUD_ANCHOR = VanillaHudElements.SLEEP;

    public static final String MOD_ID = "riftkingextras";

    /** The version from gradle.properties (mod_version), e.g. "1.0.0" (without the "+26.2" of the jar). */
    public static String version() {
        String v = FabricLoader.getInstance().getModContainer(MOD_ID)
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");
        int plus = v.indexOf('+');
        return plus > 0 ? v.substring(0, plus) : v;
    }

    @Override
    public void onInitializeClient() {
        RkeConfig.load();
        ScoreboardConfig.load();
        StatsTracker.init();
        MusicConfig.load();
        SocialXp.init();
        RaceConfig.load();
        StalkConfig.load();
        KeybindConfig.load();
        ViewmodelConfig.load();
        MiscConfig.load();
        FunConfig.load();
        F3Config.load();
        InvButtonsConfig.load();
        MiscFeatures.init();
        MotesPrices.init();
        AutoUpdater.init();

        // After all HUDs (MelonClient, SkyHanni, ...) a new layer begins: scoreboard, chat and the tab list, whoever
        // draws them, lie completely over the HUDs (boxes and text).
        HudElementRegistry.attachElementAfter(HUD_ANCHOR, Identifier.fromNamespaceAndPath(MOD_ID, "hud_layer_end"),
                (graphics, tracker) -> graphics.nextStratum());

        HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT, de.example.riftkingextras.chat.ChatUi.hudId(),
                (graphics, tracker) -> safe("hud_keep", () -> de.example.riftkingextras.chat.ChatUi.renderHud(graphics)));

        HudElementRegistry.attachElementBefore(HUD_ANCHOR,
                Identifier.fromNamespaceAndPath(MOD_ID, "tracker"),
                (graphics, tracker) -> safe("hud", () -> TrackerHud.render(graphics)));

        // Second, separate HUD: Minion Time Warp cooldown
        HudElementRegistry.attachElementBefore(HUD_ANCHOR,
                Identifier.fromNamespaceAndPath(MOD_ID, "timewarp"),
                (graphics, tracker) -> safe("hud", () -> TimewarpHud.render(graphics)));

        // Scoreboard HUD, and hiding the vanilla sidebar while it is shown
        HudElementRegistry.attachElementBefore(HUD_ANCHOR,
                Identifier.fromNamespaceAndPath(MOD_ID, "scoreboard"),
                (graphics, tracker) -> safe("hud", () -> ScoreboardHud.render(graphics)));
        if (ScoreboardConfig.hideVanilla) { // set "hideVanilla": false in the scoreboard config to skip this
            hookVanillaSidebar();
        } else {
            ScoreboardHud.setHookInfo("off (hideVanilla is false in the config)");
        }

        // Fourth HUD: bars, equipment, armor, inventory and hotbar
        HudElementRegistry.attachElementBefore(HUD_ANCHOR,
                Identifier.fromNamespaceAndPath(MOD_ID, "inventory"),
                (graphics, tracker) -> safe("hud_keep", () -> InventoryHud.render(graphics)));
        InventoryHud.setHookInfo("hotbar: " + hookVanilla(n -> n.equals("HOTBAR"), InventoryHud::hidesHotbar)
                + " | hearts, xp, action bar: " + hookVanilla(
                n -> n.equals("HEALTH_BAR") || n.equals("ARMOR_BAR") || n.equals("FOOD_BAR") || n.equals("MOUNT_HEALTH")
                        || n.equals("INFO_BAR") || n.equals("EXPERIENCE_LEVEL") || n.equals("OVERLAY_MESSAGE"),
                InventoryHud::hidesStatusBars));
        hookVanilla(n -> n.contains("EFFECT"), () -> MiscConfig.hideStatusEffects);
        hookVanilla(n -> n.contains("BOSS"), F3Hud::hideBossbarNow);

        // Commands you type (auto rejoin: leaving SkyBlock on purpose)
        ClientSendMessageEvents.COMMAND.register(AutoRejoin::onCommand);
        ClientSendMessageEvents.COMMAND.register(Wrapped::onCommand);

        // Auto rejoin countdown
        HudElementRegistry.attachElementBefore(HUD_ANCHOR,
                Identifier.fromNamespaceAndPath(MOD_ID, "rejoin"),
                (graphics, tracker) -> safe("hud", () -> AutoRejoin.render(graphics)));

        // Rift transition after a warp (on top of everything else in the HUD)
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "rift_transition"),
                (graphics, tracker) -> safe("hud", () -> FunFeatures.renderTransition(graphics)));
        // Browser window: a HUD like the others, so under the tab list
        HudElementRegistry.attachElementBefore(HUD_ANCHOR,
                Identifier.fromNamespaceAndPath(MOD_ID, "browser"), (graphics, tracker) -> {
                    try {
                        RkeBrowser.renderHud(graphics);
                    } catch (RuntimeException ignored) {
                    }
                });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "rift_phone"), (graphics, tracker) -> safe("hud", () -> {
            FourthWall.frame();
            RiftPhone.render(graphics);
        }));

        // Stalking HUD
        HudElementRegistry.attachElementBefore(HUD_ANCHOR,
                Identifier.fromNamespaceAndPath(MOD_ID, "stalk"),
                (graphics, tracker) -> safe("hud", () -> StalkHud.render(graphics)));

        // Collection race HUD
        HudElementRegistry.attachElementBefore(HUD_ANCHOR,
                Identifier.fromNamespaceAndPath(MOD_ID, "race"),
                (graphics, tracker) -> safe("hud", () -> RaceHud.render(graphics)));

        // Race graph HUD
        HudElementRegistry.attachElementBefore(HUD_ANCHOR,
                Identifier.fromNamespaceAndPath(MOD_ID, "race_graph"),
                (graphics, tracker) -> safe("hud", () -> RaceGraphHud.render(graphics)));

        // Drop reveals (drawn over everything else of the HUD)
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "drops"),
                (graphics, tracker) -> safe("hud", () -> Drops.render(graphics)));

        // Mining: frost overlay (under everything) and the mining HUD
        HudElementRegistry.attachElementBefore(HUD_ANCHOR, Identifier.fromNamespaceAndPath(MOD_ID, "frost"),
                (graphics, tracker) -> safe("hud", () -> MiningHelpers.renderFrost(graphics)));
        HudElementRegistry.attachElementBefore(HUD_ANCHOR, Identifier.fromNamespaceAndPath(MOD_ID, "mining"),
                (graphics, tracker) -> safe("hud", () -> MiningHelpers.render(graphics)));

        // Custom crosshair styles
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (graphics, tracker) -> {
            boolean ours = false;
            try {
                ours = Extras.customCrosshair();
                if (ours) Extras.renderCrosshair(graphics);
            } catch (RuntimeException ignored) {
            }
            if (!ours) ScoreboardHud.callOriginal(original, graphics, tracker);
        });
        // Low health vignette and confetti (above the other HUD parts)
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "extras"), (graphics, tracker) -> safe("hud", () -> Extras.renderAll(graphics)));
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Identifier.fromNamespaceAndPath(MOD_ID, "slotlock"), (graphics, tracker) -> safe("hud", () -> SlotLock.render(graphics)));
        HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, Identifier.fromNamespaceAndPath(MOD_ID, "hitmarker"), (graphics, tracker) -> safe("hud", () -> HitMarker.render(graphics)));

        // Waypoint hint and the info HUD
        HudElementRegistry.attachElementBefore(HUD_ANCHOR, Identifier.fromNamespaceAndPath(MOD_ID, "waypoint_hint"),
                (graphics, tracker) -> safe("hud", () -> Waypoints.render(graphics)));
        HudElementRegistry.attachElementBefore(HUD_ANCHOR, Identifier.fromNamespaceAndPath(MOD_ID, "info"),
                (graphics, tracker) -> safe("hud", () -> InfoBar.render(graphics)));

        // Tab list as cards on SkyBlock
        HudElementRegistry.replaceElement(VanillaHudElements.PLAYER_LIST, original -> (graphics, tracker) -> {
            boolean ours = false;
            try {
                ours = TabHud.shouldReplace();
                if (ours) {
                    // a new layer: the tab list (boxes and text) lies completely over every HUD drawn before it
                    graphics.nextStratum();
                    TabHud.render(graphics);
                }
            } catch (RuntimeException ignored) {
            }
            if (!ours) {
                // the vanilla tab list over the HUDs as well (also off SkyBlock)
                if (net.minecraft.client.Minecraft.getInstance().options.keyPlayerList.isDown()) graphics.nextStratum();
                ScoreboardHud.callOriginal(original, graphics, tracker);
            }
        });

        // Item pickups under the crosshair
        HudElementRegistry.attachElementBefore(HUD_ANCHOR, Identifier.fromNamespaceAndPath(MOD_ID, "pickups"),
                (graphics, tracker) -> safe("hud", () -> ItemPickups.render(graphics)));

        // Dungeon map
        HudElementRegistry.attachElementBefore(HUD_ANCHOR, Identifier.fromNamespaceAndPath(MOD_ID, "dmap"),
                (graphics, tracker) -> safe("hud", () -> DungeonMapHud.render(graphics)));

        // Dungeon score HUD
        HudElementRegistry.attachElementBefore(HUD_ANCHOR, Identifier.fromNamespaceAndPath(MOD_ID, "dscore"),
                (graphics, tracker) -> safe("hud", () -> DungeonScore.render(graphics)));

        // Fishing HUD
        HudElementRegistry.attachElementBefore(HUD_ANCHOR, Identifier.fromNamespaceAndPath(MOD_ID, "fishing"),
                (graphics, tracker) -> safe("hud", () -> FishingHelper.render(graphics)));

        // Slayer HUD and the alert titles
        HudElementRegistry.attachElementBefore(HUD_ANCHOR, Identifier.fromNamespaceAndPath(MOD_ID, "slayer"),
                (graphics, tracker) -> safe("hud", () -> SlayerHelper.render(graphics)));
        HudElementRegistry.attachElementBefore(HUD_ANCHOR, Identifier.fromNamespaceAndPath(MOD_ID, "titles"),
                (graphics, tracker) -> safe("hud", () -> Titles.render(graphics)));

        // Quiver warning
        HudElementRegistry.attachElementBefore(HUD_ANCHOR, Identifier.fromNamespaceAndPath(MOD_ID, "quiver"),
                (graphics, tracker) -> safe("hud", () -> QuiverWarning.render(graphics)));

        // Garden farming HUD
        HudElementRegistry.attachElementBefore(HUD_ANCHOR, Identifier.fromNamespaceAndPath(MOD_ID, "farming"),
                (graphics, tracker) -> safe("hud", () -> FarmingHud.render(graphics)));

        // Rift: heal warning
        HudElementRegistry.attachElementBefore(HUD_ANCHOR, Identifier.fromNamespaceAndPath(MOD_ID, "rift_heal"),
                (graphics, tracker) -> safe("hud", () -> RiftHelpers.render(graphics)));

        // Achievement popups
        HudElementRegistry.attachElementBefore(HUD_ANCHOR,
                Identifier.fromNamespaceAndPath(MOD_ID, "achievements"),
                (graphics, tracker) -> safe("hud", () -> Achievements.render(graphics)));

        // Fun HUDs (3.65+): filter + cinematic bars under everything, clock / keystrokes / speed / compass
        HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR, Identifier.fromNamespaceAndPath(MOD_ID, "fun_back"),
                (graphics, tracker) -> safe("hud", () -> FunHud.renderBack(graphics)));
        HudElementRegistry.attachElementBefore(HUD_ANCHOR, Identifier.fromNamespaceAndPath(MOD_ID, "fun_huds"),
                (graphics, tracker) -> safe("hud", () -> FunHud.render(graphics)));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID, "fun_fx"), (graphics, tracker) -> {
            safe("hud", () -> FunEffects.renderSeason(graphics));
            safe("hud", () -> FunEffects.renderFlash(graphics));
            safe("hud", () -> FunCommands.render(graphics));
            safe("hud", () -> FunExtras.render(graphics));
        });

        // Companion
        HudElementRegistry.attachElementBefore(HUD_ANCHOR,
                Identifier.fromNamespaceAndPath(MOD_ID, "companion"),
                (graphics, tracker) -> safe("hud", () -> Companion.render(graphics)));

        // Social XP HUD
        HudElementRegistry.attachElementBefore(HUD_ANCHOR,
                Identifier.fromNamespaceAndPath(MOD_ID, "social"),
                (graphics, tracker) -> safe("hud", () -> SocialHud.render(graphics)));

        // Fifth HUD: music (now playing + synced lyrics)
        HudElementRegistry.attachElementBefore(HUD_ANCHOR,
                Identifier.fromNamespaceAndPath(MOD_ID, "music"),
                (graphics, tracker) -> safe("hud", () -> MusicHud.render(graphics)));

        // Game messages: action bar (overlay) feeds the stats bars, normal chat feeds the Time Warp countdown
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay) {
                StatsTracker.onActionBar(ScoreboardModel.plain(message));
                FarmingHud.onActionBar(ScoreboardModel.plain(message));
            }
            else onChatMessage(message);
        });
        // drop reveals hold a rare drop message (and the chat during the reveal) back; the trackers still see it at once
        Drops.setHandlers(m -> safe("chat", () -> onChatMessage(m)));
        // chat timestamps
        ChatFun.init();
        ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) -> {
            if (overlay || MiscConfig.chatTimestamps == 0) return message;
            try {
                java.time.LocalTime now = java.time.LocalTime.now();
                String pattern = MiscConfig.chatTimestamps == 1 ? "HH:mm" : MiscConfig.chatTimestamps == 2 ? "HH:mm:ss" : "h:mm a";
                String ts = now.format(java.time.format.DateTimeFormatter.ofPattern(pattern, java.util.Locale.ROOT));
                return net.minecraft.network.chat.Component.literal("[" + ts + "] ").withStyle(net.minecraft.ChatFormatting.DARK_GRAY).append(message);
            } catch (RuntimeException e) {
                return message;
            }
        });
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            try {
                if (!ChatFilters.allow(message, overlay)) return false;
                if (!DungeonScore.allowTrivia(message, overlay)) return false;
                return Drops.allowChat(message, overlay);
            } catch (Throwable t) {
                return true;
            }
        });

        // Key to open the settings (default: H, changeable under Options > Controls)
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(MOD_ID, "main"));
        RkeLook.init();
        de.example.riftkingextras.chat.ChatUi.init(KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "chat")));
        Drops.init(category);
        SlotLock.init(category);
        Zoom.init(category);
        Freelook.init(category);
        QuickWarpScreen.init(category);
        PvLinks.init(category);
        QolPack.init(category);
        TubaTimer.register();
        ActionBarReader.register();
        hideHudsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.riftkingextras.hide_huds", de.example.riftkingextras.compat.Input.KEYBOARD, InputConstants.KEY_F7, category));
        MobHighlight.init();
        WorldDraw.init();
        RiftHelpers.init();
        VisitorHelper.init();
        ItemPrices.init();
        ContainerTools.init();
        ItemListOverlay.init();
        ItemTextures.init();
        SlayerHelper.init();
        MiningHelpers.init();
        ExperimentSolvers.init();
        DungeonHelpers.init();
        FairySouls.init();
        HealthBars.init();
        CrimsonHelpers.init();
        PartyFinderHelper.init();
        Waypoints.init();
        HitMarker.init();
        WorldCosmetics.init();
        KillEffects.init();
        Wearables.init();
        Trails.init();
        SkyTimers.init();
        ChocolateHelper.init();
        MarketAlerts.init();
        ItemExtras.init();
        DungeonSplits.init();
        KuudraSplits.init();
        ValueHighlight.init();
        FunEffects.init();
        Utilities.init();
        MoreFun.init();
        BazaarOrders.init();
        ShopValue.init();
        net.fabricmc.fabric.api.event.client.player.ClientPlayerBlockBreakEvents.AFTER.register((level, player, pos, state) -> safe("farm", FarmingHud::onBlockBreak));
        KeyMapping openSettings = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.riftkingextras.open_settings", de.example.riftkingextras.compat.Input.KEYBOARD, InputConstants.KEY_H, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> safe("packaccept", () -> AutoPackAccept.tick(client)));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openSettings.consumeClick()) {
                client.gui.setScreen(new ClientSettingsScreen(client.gui.screen()));
            }
            safe("CollectionTracker", () -> CollectionTracker.tick(client));
            safe("ScoreboardHud", () -> ScoreboardHud.tick(client));
            safe("SkyBlockState", () -> SkyBlockState.tick(client));
            safe("AutoUpdater", () -> AutoUpdater.tick(client));
            safe("FunFeatures", () -> FunFeatures.tick(client));
            safe("Wrapped", () -> Wrapped.tick(client));
            safe("RiftVisuals", () -> RiftVisuals.tick(client));
            safe("FourthWall", () -> FourthWall.tick(client));
            safe("RiftPhone", () -> RiftPhone.tick(client));
            safe("RkeBrowser", () -> RkeBrowser.tick(client));
            safe("StatsTracker", () -> StatsTracker.tick(client));
            safe("ActionBarReader", () -> ActionBarReader.tick(client));
            safe("NetStats", () -> NetStats.tick(client));
            safe("StorageCache", () -> StorageCache.tick(client)); // remembers the storage pages you open
            safe("AutoRejoin", () -> AutoRejoin.tick(client));
            safe("CommandKeybinds", () -> CommandKeybinds.tick(client));
            safe("Viewmodel", () -> Viewmodel.tick(client));
            safe("MiscFeatures", () -> MiscFeatures.tick(client));
            safe("F3Hud", () -> F3Hud.tick(client));
            safe("RkeTitleScreen", () -> RkeTitleScreen.tick(client));
            safe("Stalker", () -> Stalker.tick(client));
            safe("sync", () -> SyncRelay.tick(client));
            safe("StorageGuiScale", () -> StorageGuiScale.tick(client));
            safe("Companion", () -> Companion.tick(client));
            safe("WindowIcon", () -> WindowIcon.tick(client));
            safe("Achievements", () -> Achievements.tick(client));
            safe("Drops", () -> Drops.tick(client));
            safe("RiftHelpers", () -> RiftHelpers.tick(client));
            safe("FarmingHud", () -> FarmingHud.tick(client));
            safe("SlayerHelper", () -> SlayerHelper.tick(client));
            safe("MiningHelpers", () -> MiningHelpers.tick(client));
            safe("FishingHelper", () -> FishingHelper.tick(client));
            safe("DungeonHelpers", () -> DungeonHelpers.tick(client));
            safe("DungeonScore", () -> DungeonScore.tick(client));
            safe("FairySouls", () -> FairySouls.tick(client));
            safe("HealthBars", () -> HealthBars.tick(client));
            safe("CrimsonHelpers", () -> CrimsonHelpers.tick(client));
            safe("ItemPickups", () -> ItemPickups.tick(client));
            safe("Extras", Extras::tick);
            safe("Waypoints", () -> Waypoints.tick(client));
            safe("InfoBar", () -> InfoBar.tick(client));
            safe("SessionStats", () -> SessionStats.tick(client));
            safe("GardenAlerts", () -> GardenAlerts.tick(client));
            safe("WorldCosmetics", () -> WorldCosmetics.tick(client));
            safe("KillEffects", () -> KillEffects.tick(client));
            safe("Trails", () -> Trails.tick(client));
            safe("FunHud", () -> FunHud.tick(client));
            safe("Wearables", () -> Wearables.tick(client));
            safe("FunEffects", () -> FunEffects.tick(client));
            safe("FunCommands", FunCommands::tick);
            safe("Utilities", () -> Utilities.tick(client));
            safe("MoreFun", () -> MoreFun.tick(client));
            safe("Toolbox", () -> Toolbox.tick(client));
            safe("PvLinks", () -> PvLinks.tick(client));
            safe("SlotLock", () -> SlotLock.tick(client));
            safe("Freelook", () -> Freelook.tick(client));
            safe("Changelog", () -> ChangelogScreen.tick(client));
            safe("MobHighlight", () -> MobHighlight.tick(client));
            safe("SkyCalendar", SkyCalendar::tick);
            safe("QuickWarp", () -> QuickWarpScreen.tick(client));
            safe("PriceAlerts", PriceAlerts::tick);
            while (hideHudsKey != null && hideHudsKey.consumeClick()) {
                hudsHidden = !hudsHidden;
                if (!hudsHidden) Titles.show("huds", "MelonClient HUDs shown", 0xFF55FF55, 1200, false);
            }
            safe("ChatFilters", ChatFilters::tick);
            safe("screens", () -> replaceScreens(client));
            safe("MusicKeybinds", MusicKeybinds::tick);
            safe("InventoryHud", () -> InventoryHud.tick(client));
            safe("MushroomBreaker", () -> MushroomBreaker.tick(client));
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> Wrapped.save());
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            CollectionTracker.persist();
            MusicManager.stop(); // closes the Windows helper
            StorageGuiScale.restore(client); // the game's GUI scale must not stay changed
        });

        MusicKeybinds.register(category);
        RkeBrowser.registerKey(category);
        MusicManager.applyEnabled();
        CollectionApi.startScheduler();
        registerCommands();
    }

    private static int clickDebug(net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource source) {
        Minecraft.getInstance().keyboardHandler.setClipboard(ClickDebug.dump());
        source.sendFeedback(Component.literal("[Melon] The last clicks in menus are in your clipboard - paste them to Claude."));
        return 1;
    }

    /** Replaces vanilla screens with the RiftKingExtras ones (storage overlay, chest menus, inventory). */
    private static void replaceScreens(Minecraft client) {
        if (client.player == null) return;
        if (RkeConfig.storageOverlay && client.gui.screen() instanceof ContainerScreen storage
                && ((AbstractContainerScreenAccessor) storage).riftkingextras$getMenu() instanceof ChestMenu storageMenu) {
            String storageTitle = ScoreboardModel.plain(storage.getTitle());
            if (StorageTitles.isOverview(storageTitle) || StorageTitles.parse(storageTitle) != null) {
                client.gui.setScreen(new StorageScreen(storageMenu, client.player.getInventory(), storage.getTitle()));
            }
        }
        // chest menus (SkyBlock Menu, Skills, Sacks ...) get the same style as the inventory screen
        if (RkeConfig.customMenus && client.gui.screen() instanceof ContainerScreen chest
                && ((AbstractContainerScreenAccessor) chest).riftkingextras$getMenu() instanceof ChestMenu menu) {
            client.gui.setScreen(new RiftContainerScreen(menu, client.player.getInventory(), chest.getTitle()));
        }
        // the inventory screen (E) becomes the RiftKingExtras one
        if (RkeConfig.customInventory && client.gui.screen() instanceof InventoryScreen) {
            client.gui.setScreen(new RiftInventoryScreen(client.player));
        }
    }

    // a feature that throws must not crash the game or stop the others; each error is logged once
    private static final java.util.Set<String> FAILED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    static volatile boolean hudsHidden = false;
    private static KeyMapping hideHudsKey;

    /**
     * True while the tab list is open (Tab held, no screen) and HUDs should make room for it. The order in which mods
     * draw the tab list differs (FishMod, SkyHanni, vanilla), so the HUDs step aside instead of relying on layers.
     */
    public static boolean tabCoversHuds() {
        if (!MiscConfig.hideHudsOnTab) return false;
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        return mc.gui.screen() == null && mc.getConnection() != null && mc.options.keyPlayerList.isDown();
    }

    private static void safe(String name, Runnable task) {
        // "hud": hidden with the key and while the tab list is open; "hud_keep" (inventory HUD, chat): only with the key
        if (hudsHidden && (name.equals("hud") || name.equals("hud_keep"))) return; // all MelonClient HUDs hidden with the key
        if (name.equals("hud") && tabCoversHuds()) return;
        try {
            task.run();
        } catch (RuntimeException e) {
            if (FAILED.add(name)) System.err.println("[RiftKingExtras] " + name + " failed: " + e);
        }
    }

    /**
     * Replaces every vanilla HUD element whose constant name matches, so it is skipped while hide.getAsBoolean() is
     * true. Constants are found by name, so this works whatever the ids are in this Fabric API version.
     */
    private static String hookVanilla(java.util.function.Predicate<String> match, java.util.function.BooleanSupplier hide) {
        StringBuilder info = new StringBuilder();
        for (Field f : VanillaHudElements.class.getFields()) {
            String name = f.getName().toUpperCase(Locale.ROOT);
            if (f.getType() != Identifier.class || !match.test(name)) continue;
            try {
                Identifier id = (Identifier) f.get(null);
                HudElementRegistry.replaceElement(id, original -> (graphics, tracker) -> safe("hud", () -> {
                    if (!hide.getAsBoolean()) ScoreboardHud.callOriginal(original, graphics, tracker);
                }));
                info.append(name).append(" ok; ");
            } catch (Exception e) {
                info.append(name).append(" FAILED; ");
            }
        }
        return info.length() == 0 ? "no matching element" : info.toString().trim();
    }

    /** Finds the id of the vanilla sidebar HUD element and replaces it with one that hides itself when needed. */
    private void hookVanillaSidebar() {
        // The constant is looked up by name, so it works whatever it is called in this Fabric API version
        List<Identifier> ids = new ArrayList<>();
        for (Field f : VanillaHudElements.class.getFields()) {
            if (f.getType() == Identifier.class && f.getName().toUpperCase(Locale.ROOT).contains("SCOREBOARD")) {
                try {
                    Identifier id = (Identifier) f.get(null);
                    if (f.getName().toUpperCase(Locale.ROOT).contains("SIDEBAR")) ids.add(0, id);
                    else ids.add(id);
                } catch (IllegalAccessException ignored) {
                    // skip this field
                }
            }
        }
        ids.add(Identifier.withDefaultNamespace("scoreboard"));
        ids.add(Identifier.withDefaultNamespace("scoreboard_sidebar"));

        for (Identifier id : ids) {
            try {
                HudElementRegistry.replaceElement(id, original -> (graphics, tracker) -> safe("hud", () -> {
                    if (!ScoreboardHud.hidesVanilla()) ScoreboardHud.callOriginal(original, graphics, tracker);
                }));
                ScoreboardHud.setHookInfo("hooked " + id);
                return;
            } catch (RuntimeException e) {
                // wrong id: try the next one
            }
        }
        ScoreboardHud.setHookInfo("FAILED: no vanilla sidebar element found, the vanilla scoreboard stays visible");
    }

    private void registerCommands() {
        // /mc opens MelonClient; /mc still works (the old name)
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            for (String name : new String[]{"mc", "rke"}) {
                dispatcher.register(ClientCommands.literal(name)
                        .executes(ctx -> openScreen(ClientSettingsScreen::new))
                        .then(ClientCommands.literal("version").executes(ctx -> {
                            ctx.getSource().sendFeedback(Component.literal("MelonClient " + version()));
                            return 1;
                        }))
                        .then(ClientCommands.literal("hud")
                                .executes(ctx -> openScreen(p -> new HudEditScreen(p, HudKind.TRACKER))))
                        .then(ClientCommands.literal("collections")
                                .executes(ctx -> openScreen(CollectionsPage::new)))
                        .then(ClientCommands.literal("players")
                                .executes(ctx -> openScreen(PlayersPage::new)))
                        .then(ClientCommands.literal("scoreboard")
                                .executes(ctx -> openScreen(p -> new ClientSettingsScreen(p, "scoreboard")))
                                .then(ClientCommands.literal("status").executes(ctx -> {
                                    ctx.getSource().sendFeedback(Component.literal("Vanilla sidebar: " + ScoreboardHud.hookInfo()
                                            + " | hidden now: " + ScoreboardHud.hidesVanilla()));
                                    return 1;
                                }))
                                .then(ClientCommands.literal("dump").executes(ctx -> {
                                    var source = ctx.getSource();
                                    for (String line : ScoreboardHud.dump(Minecraft.getInstance())) {
                                        source.sendFeedback(Component.literal(line));
                                    }
                                    return 1;
                                }))
                                .then(ClientCommands.literal("hud")
                                        .executes(ctx -> openScreen(p -> new HudEditScreen(p, HudKind.SCOREBOARD)))))
                        .then(ClientCommands.literal("timewarp")
                                .then(ClientCommands.literal("hud")
                                        .executes(ctx -> openScreen(p -> new HudEditScreen(p, HudKind.TIMEWARP))))
                                .then(ClientCommands.literal("start").executes(ctx -> {
                                    TimewarpTracker.start();
                                    ctx.getSource().sendFeedback(Component.literal("Timewarp cooldown started (48 h)."));
                                    return 1;
                                }))
                                .then(ClientCommands.literal("last").executes(ctx -> {
                                    String line = TimewarpTracker.lastWarpLine();
                                    ctx.getSource().sendFeedback(Component.literal(line.isEmpty()
                                            ? "No chat line with \"warped time\" seen yet."
                                            : "Last seen: " + line));
                                    return 1;
                                }))
                                .then(ClientCommands.literal("reset").executes(ctx -> {
                                    TimewarpTracker.reset();
                                    ctx.getSource().sendFeedback(Component.literal("Timewarp cooldown cleared."));
                                    return 1;
                                })))
                        .then(ClientCommands.literal("session")
                                .then(ClientCommands.literal("reset").executes(ctx -> {
                                    CollectionTracker.resetSession();
                                    ctx.getSource().sendFeedback(Component.literal("Session gain and timers cleared."));
                                    return 1;
                                })))
                        .then(ClientCommands.literal("music")
                                .executes(ctx -> openScreen(p -> new ClientSettingsScreen(p, "music")))
                                .then(ClientCommands.literal("hud")
                                        .executes(ctx -> openScreen(p -> new HudEditScreen(p, HudKind.MUSIC))))
                                .then(ClientCommands.literal("status").executes(ctx -> {
                                    var source = ctx.getSource();
                                    source.sendFeedback(Component.literal("Source: " + MusicManager.status()));
                                    MusicState.Snapshot s = MusicState.get();
                                    source.sendFeedback(Component.literal(s.active()
                                            ? "Playing: " + s.title() + " - " + s.artist() + (s.playing() ? "" : " (paused)")
                                            : "Nothing playing"));
                                    source.sendFeedback(Component.literal("Lyrics: " + LyricsService.status()
                                            + " (" + LyricsService.lines().size() + " lines), cover: "
                                            + MusicArt.info()));
                                    return 1;
                                })))
                        .then(ClientCommands.literal("race")
                                .executes(ctx -> openScreen(RacePage::new))
                                .then(ClientCommands.literal("graph").executes(ctx -> openScreen(RaceGraphScreen::new)))
                                .then(ClientCommands.literal("refresh").executes(ctx -> {
                                    CollectionApi.raceRefreshNow();
                                    ctx.getSource().sendFeedback(Component.literal("Collection race update started."));
                                    return 1;
                                })))
                        .then(ClientCommands.literal("f3").executes(ctx -> openScreen(F3Page::new)))
                        .then(ClientCommands.literal("keybinds").executes(ctx -> openScreen(KeybindsPage::new)))
                        .then(ClientCommands.literal("browser").executes(ctx -> openScreen(RkeBrowserScreen::new)))
                        .then(ClientCommands.literal("doomscroll").executes(ctx -> openScreen(de.example.riftkingextras.doomscroll.DoomscrollingClient::createScreen)))
                        .then(ClientCommands.literal("call").executes(ctx -> { RiftPhone.ringNow(); return 1; }))
                        .then(ClientCommands.literal("chatdebug").executes(ctx -> {
                            String dump = de.example.riftkingextras.chat.ChatText.debugDump(15);
                            Minecraft.getInstance().keyboardHandler.setClipboard(dump);
                            ctx.getSource().sendFeedback(Component.literal("[Melon] The last 15 chat messages (text and tabs) are in your clipboard."));
                            return 1;
                        }))
                        .then(ClientCommands.literal("storagedebug").executes(ctx -> clickDebug(ctx.getSource())))
                        .then(ClientCommands.literal("achievements").executes(ctx -> openScreen(AchievementsScreen::new)))
                        .then(ClientCommands.literal("fairy").executes(ctx -> { ChatOut.send(Component.literal("\u00A7a[Melon] \u00A7dFairy Souls \u00A77marked as found: \u00A7f" + FairySouls.found() + (FairySouls.max() > 0 ? " / " + FairySouls.max() : ""))); return 1; })
                                .then(ClientCommands.literal("reset").executes(ctx -> { FairySouls.reset(); ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77All Fairy Souls marked as missing.")); return 1; })))
                        .then(ClientCommands.literal("items").executes(ctx -> openScreen(ItemListScreen::new))
                                .then(ClientCommands.argument("search", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                                        .executes(ctx -> { String q = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "search"); return openScreen(p -> new ItemListScreen(p, q)); })))
                        .then(ClientCommands.literal("pv").executes(ctx -> openScreen(p -> new ProfileViewerScreen(p, Minecraft.getInstance().getUser().getName())))
                                .then(ClientCommands.argument("player", com.mojang.brigadier.arguments.StringArgumentType.word())
                                        .executes(ctx -> { String n = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "player"); return openScreen(p -> new ProfileViewerScreen(p, n)); })))
                        .then(ClientCommands.literal("remind").then(ClientCommands.argument("time", com.mojang.brigadier.arguments.StringArgumentType.word())
                                .executes(ctx -> { ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77" + Extras.remind(com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "time"), ""))); return 1; })
                                .then(ClientCommands.argument("text", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                                        .executes(ctx -> { ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77" + Extras.remind(com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "time"), com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "text")))); return 1; }))))
                        .then(ClientCommands.literal("calc").then(ClientCommands.argument("expression", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                                .executes(ctx -> { ChatOut.send(Component.literal(Extras.calcText(com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "expression")))); return 1; })))
                        .then(ClientCommands.literal("confetti").executes(ctx -> { Minecraft.getInstance().execute(Extras::confetti); return 1; }))
                        .then(ClientCommands.literal("wp").executes(ctx -> { for (String l : Waypoints.describe()) ChatOut.send(Component.literal("\u00A7a[Melon] " + l)); return 1; })
                                .then(ClientCommands.literal("add").then(ClientCommands.argument("name", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                                        .executes(ctx -> { String n = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "name"); Minecraft.getInstance().execute(() -> ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77" + Waypoints.addHere(n)))); return 1; })))
                                .then(ClientCommands.literal("at").then(ClientCommands.argument("x", com.mojang.brigadier.arguments.IntegerArgumentType.integer()).then(ClientCommands.argument("y", com.mojang.brigadier.arguments.IntegerArgumentType.integer()).then(ClientCommands.argument("z", com.mojang.brigadier.arguments.IntegerArgumentType.integer())
                                        .executes(ctx -> { ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77" + Waypoints.add("Shared", com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "x"), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "y"), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "z")))); return 1; })
                                        .then(ClientCommands.argument("name", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(ctx -> { ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77" + Waypoints.add(com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "name"), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "x"), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "y"), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "z")))); return 1; }))))))
                                .then(ClientCommands.literal("remove").then(ClientCommands.argument("name", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                                        .executes(ctx -> { ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77" + Waypoints.remove(com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "name")))); return 1; })))
                                .then(ClientCommands.literal("clear").executes(ctx -> { ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77" + Waypoints.clear())); return 1; })))
                        .then(ClientCommands.literal("session").executes(ctx -> openScreen(SessionStats.SessionScreen::new)))
                        .then(ClientCommands.literal("price").then(ClientCommands.argument("item", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                                .suggests((ctx, b) -> {
                                    String rem = b.getRemaining().toLowerCase(java.util.Locale.ROOT);
                                    int n = 0;
                                    for (DropPrices.ItemInfo it : DropPrices.items()) {
                                        if (it.name().toLowerCase(java.util.Locale.ROOT).startsWith(rem)) {
                                            b.suggest(it.name());
                                            if (++n >= 40) break;
                                        }
                                    }
                                    return b.buildFuture();
                                })
                                .executes(ctx -> { WorldCosmetics.priceCheck(com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "item")); return 1; })))
                        .then(ClientCommands.literal("pet").executes(ctx -> { ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77Emotes: dance, joke, feed, pat, sleep, wake, party")); return 1; })
                                .then(ClientCommands.literal("name").executes(ctx -> { ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77" + Companion.setName(""))); return 1; })
                                        .then(ClientCommands.argument("name", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(ctx -> { String n = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "name"); Minecraft.getInstance().execute(() -> ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77" + Companion.setName(n)))); return 1; })))
                                .then(ClientCommands.argument("emote", com.mojang.brigadier.arguments.StringArgumentType.word())
                                        .suggests((c, b) -> { for (String s : new String[]{"dance", "joke", "feed", "pat", "sleep", "wake", "party", "sing", "spin", "highfive", "magic"}) b.suggest(s); return b.buildFuture(); })
                                        .executes(ctx -> { String e = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "emote").toLowerCase(java.util.Locale.ROOT); Minecraft.getInstance().execute(() -> { String r = Companion.emote(e); if (r != null) ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77" + r)); }); return 1; })))
                        .then(ClientCommands.literal("birthday").executes(ctx -> { ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77" + (FunConfig.c.birthday.isEmpty() ? "No birthday set. /mc birthday DD.MM" : "Your birthday: " + FunConfig.c.birthday))); return 1; })
                                .then(ClientCommands.argument("date", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(ctx -> { ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77" + FunEffects.setBirthday(com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "date")))); return 1; })))
                        .then(ClientCommands.literal("streak").executes(ctx -> { int n = Achievements.currentStreak(); ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77You played \u00A7f" + n + " \u00A77day" + (n == 1 ? "" : "s") + " in a row" + (n >= 7 ? " \u00A7a- on fire!" : "."))); return 1; }))
                        .then(ClientCommands.literal("coin").executes(ctx -> { Minecraft.getInstance().execute(FunCommands::coin); return 1; }))
                        .then(ClientCommands.literal("dice").executes(ctx -> { Minecraft.getInstance().execute(() -> FunCommands.dice(1)); return 1; })
                                .then(ClientCommands.argument("count", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 10)).executes(ctx -> { int n = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "count"); Minecraft.getInstance().execute(() -> FunCommands.dice(n)); return 1; })))
                        .then(ClientCommands.literal("roll").executes(ctx -> { Minecraft.getInstance().execute(() -> FunCommands.roll(100)); return 1; })
                                .then(ClientCommands.argument("max", com.mojang.brigadier.arguments.IntegerArgumentType.integer(2, 1000000)).executes(ctx -> { int n = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "max"); Minecraft.getInstance().execute(() -> FunCommands.roll(n)); return 1; })))
                        .then(ClientCommands.literal("rps").executes(ctx -> { Minecraft.getInstance().execute(() -> FunCommands.rps("")); return 1; })
                                .then(ClientCommands.argument("pick", com.mojang.brigadier.arguments.StringArgumentType.word()).suggests((c, b) -> { b.suggest("rock"); b.suggest("paper"); b.suggest("scissors"); return b.buildFuture(); })
                                        .executes(ctx -> { String p = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "pick"); Minecraft.getInstance().execute(() -> FunCommands.rps(p)); return 1; })))
                        .then(ClientCommands.literal("fact").executes(ctx -> { Minecraft.getInstance().execute(FunCommands::fact); return 1; }))
                        .then(ClientCommands.literal("shout").then(ClientCommands.argument("text", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(ctx -> { String t = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "text"); Minecraft.getInstance().execute(() -> FunCommands.shout(t)); return 1; })))
                        .then(ClientCommands.literal("partytimer").executes(ctx -> { ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77Party timer: " + (FunConfig.c.partyTimerMinutes == 0 ? "off" : "every " + FunConfig.c.partyTimerMinutes + " min") + " \u00A78(/mc partytimer <minutes>, 0 = off)")); return 1; })
                                .then(ClientCommands.argument("minutes", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 120)).executes(ctx -> { ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77" + FunCommands.partyEvery(com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "minutes")))); return 1; })))
                        .then(ClientCommands.literal("note").executes(ctx -> { ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77" + ItemExtras.note(""))); return 1; })
                                .then(ClientCommands.argument("text", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                                        .executes(ctx -> { ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77" + ItemExtras.note(com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "text")))); return 1; })))
                        .then(ClientCommands.literal("flips").executes(ctx -> { Minecraft.getInstance().execute(BazaarFlips::flips); return 1; }))
                        .then(ClientCommands.literal("npcflips").executes(ctx -> { Minecraft.getInstance().execute(BazaarFlips::npcFlips); return 1; }))
                        .then(ClientCommands.literal("kills").then(ClientCommands.literal("reset").executes(ctx -> { Minecraft.getInstance().execute(CoinGraph::reset); ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77Kill counter and purse graph reset")); return 1; })))
                        .then(ClientCommands.literal("dashboard").executes(ctx -> openScreen(StatsScreen::new)))
                        .then(ClientCommands.literal("droplog").executes(ctx -> { Minecraft.getInstance().execute(MarketAlerts::showLog); return 1; }))
                        .then(ClientCommands.literal("deaths").executes(ctx -> { Minecraft.getInstance().execute(MarketAlerts::showDeaths); return 1; }))
                        .then(ClientCommands.literal("stopwatch").executes(ctx -> { Minecraft.getInstance().execute(() -> FunCommands.stopwatch("")); return 1; })
                                .then(ClientCommands.argument("action", com.mojang.brigadier.arguments.StringArgumentType.word()).suggests((c, b) -> { for (String s : new String[]{"start", "stop", "lap", "reset"}) b.suggest(s); return b.buildFuture(); })
                                        .executes(ctx -> { String a = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "action"); Minecraft.getInstance().execute(() -> FunCommands.stopwatch(a)); return 1; })))
                        .then(ClientCommands.literal("countdown").then(ClientCommands.argument("seconds", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 600)).executes(ctx -> { int n = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "seconds"); Minecraft.getInstance().execute(() -> FunCommands.countdown(n)); return 1; })))
                        .then(ClientCommands.literal("copycoords").executes(ctx -> { Minecraft.getInstance().execute(Utilities::copyCoords); return 1; }))
                        .then(ClientCommands.literal("wiki").then(ClientCommands.argument("q", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(ctx -> { String q = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "q"); Minecraft.getInstance().execute(() -> Utilities.open("https://wiki.hypixel.net/index.php?search=" + Utilities.enc(q))); return 1; })))
                        .then(ClientCommands.literal("skycrypt").then(ClientCommands.argument("name", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(ctx -> { String q = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "name"); Minecraft.getInstance().execute(() -> Utilities.open("https://sky.shiiyu.moe/stats/" + Utilities.enc(q))); return 1; })))
                        .then(ClientCommands.literal("plancke").then(ClientCommands.argument("name", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(ctx -> { String q = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "name"); Minecraft.getInstance().execute(() -> Utilities.open("https://plancke.io/hypixel/player/stats/" + Utilities.enc(q))); return 1; })))
                        .then(ClientCommands.literal("choose").then(ClientCommands.argument("options", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(ctx -> { String q = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "options"); Minecraft.getInstance().execute(() -> Utilities.choose(q)); return 1; })))
                        .then(ClientCommands.literal("teams").then(ClientCommands.argument("count", com.mojang.brigadier.arguments.IntegerArgumentType.integer(2, 10)).then(ClientCommands.argument("names", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(ctx -> { int n = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "count"); String q = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "names"); Minecraft.getInstance().execute(() -> Utilities.teams(n, q)); return 1; }))))
                        .then(ClientCommands.literal("color").then(ClientCommands.argument("hex", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(ctx -> { String q = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "hex"); Minecraft.getInstance().execute(() -> Utilities.color(q)); return 1; })))
                        .then(ClientCommands.literal("uuid").then(ClientCommands.argument("name", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(ctx -> { String q = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "name"); Minecraft.getInstance().execute(() -> Utilities.uuid(q)); return 1; })))
                        .then(ClientCommands.literal("pomodoro").executes(ctx -> { ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77" + Utilities.pomodoro(true))); return 1; }).then(ClientCommands.literal("stop").executes(ctx -> { ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77" + Utilities.pomodoro(false))); return 1; })))
                        .then(ClientCommands.literal("alarm").then(ClientCommands.argument("spec", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(ctx -> { String[] a = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "spec").split(" ", 2); ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77" + Utilities.setAlarm(a[0], a.length > 1 ? a[1] : ""))); return 1; })))
                        .then(ClientCommands.literal("goto").then(ClientCommands.literal("clear").executes(ctx -> { ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77" + Utilities.goClear())); return 1; })).then(ClientCommands.argument("x", com.mojang.brigadier.arguments.IntegerArgumentType.integer()).then(ClientCommands.argument("z", com.mojang.brigadier.arguments.IntegerArgumentType.integer()).executes(ctx -> { ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77" + Utilities.go(com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "x"), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "z")))); return 1; }))))
                        .then(ClientCommands.literal("todo").executes(ctx -> { Minecraft.getInstance().execute(() -> Utilities.todo("list", "")); return 1; }).then(ClientCommands.argument("action", com.mojang.brigadier.arguments.StringArgumentType.word()).suggests((c, b) -> { for (String s : new String[]{"add", "done", "clear", "list"}) b.suggest(s); return b.buildFuture(); }).executes(ctx -> { String a = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "action"); Minecraft.getInstance().execute(() -> Utilities.todo(a, "")); return 1; }).then(ClientCommands.argument("text", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(ctx -> { String a = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "action"), t = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "text"); Minecraft.getInstance().execute(() -> Utilities.todo(a, t)); return 1; }))))
                        .then(ClientCommands.literal("note").executes(ctx -> { Minecraft.getInstance().execute(() -> Utilities.note("list", "")); return 1; }).then(ClientCommands.argument("action", com.mojang.brigadier.arguments.StringArgumentType.word()).suggests((c, b) -> { for (String s : new String[]{"add", "remove", "clear", "list"}) b.suggest(s); return b.buildFuture(); }).executes(ctx -> { String a = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "action"); Minecraft.getInstance().execute(() -> Utilities.note(a, "")); return 1; }).then(ClientCommands.argument("text", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(ctx -> { String a = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "action"), t = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "text"); Minecraft.getInstance().execute(() -> Utilities.note(a, t)); return 1; }))))
                        .then(ClientCommands.literal("disco").executes(ctx -> { Minecraft.getInstance().execute(FunExtras::disco); return 1; }))
                        .then(ClientCommands.literal("fireworks").executes(ctx -> { Minecraft.getInstance().execute(FunExtras::fireworks); return 1; }))
                        .then(ClientCommands.literal("compliment").executes(ctx -> { Minecraft.getInstance().execute(FunExtras::compliment); return 1; }))
                        .then(ClientCommands.literal("quote").executes(ctx -> { Minecraft.getInstance().execute(FunExtras::quote); return 1; }))
                        .then(ClientCommands.literal("hug").executes(ctx -> { Minecraft.getInstance().execute(FunExtras::hug); return 1; }))
                        .then(ClientCommands.literal("ascii").executes(ctx -> { Minecraft.getInstance().execute(FunExtras::ascii); return 1; }))
                        .then(ClientCommands.literal("flip").then(ClientCommands.argument("text", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(ctx -> { String t = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "text"); Minecraft.getInstance().execute(() -> FunExtras.flip(t)); return 1; })))
                        .then(ClientCommands.literal("small").then(ClientCommands.argument("text", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(ctx -> { String t = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "text"); Minecraft.getInstance().execute(() -> FunExtras.small(t)); return 1; })))
                        .then(ClientCommands.literal("reverse").then(ClientCommands.argument("text", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(ctx -> { String t = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "text"); Minecraft.getInstance().execute(() -> FunExtras.reverse(t)); return 1; })))
                        .then(ClientCommands.literal("calcgui").executes(ctx -> openScreen(Toolbox.Calculator::new)))
                        .then(ClientCommands.literal("bubblewrap").executes(ctx -> openScreen(Toolbox.BubbleWrap::new)))
                        .then(ClientCommands.literal("num").then(ClientCommands.argument("value", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(ctx -> { String q = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "value"); Minecraft.getInstance().execute(() -> Toolbox.num(q)); return 1; })))
                        .then(ClientCommands.literal("cph").then(ClientCommands.argument("coins", com.mojang.brigadier.arguments.StringArgumentType.word()).then(ClientCommands.argument("minutes", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 100000)).executes(ctx -> { String c = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "coins"); int m = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "minutes"); Minecraft.getInstance().execute(() -> Toolbox.cph(c, m)); return 1; }))))
                        .then(ClientCommands.literal("timeuntil").then(ClientCommands.argument("time", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(ctx -> { String q = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "time"); Minecraft.getInstance().execute(() -> Toolbox.timeUntil(q)); return 1; })))
                        .then(ClientCommands.literal("time").then(ClientCommands.argument("zone", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(ctx -> { String q = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "zone"); Minecraft.getInstance().execute(() -> Toolbox.time(q)); return 1; })))
                        .then(ClientCommands.literal("bookmark").executes(ctx -> { Minecraft.getInstance().execute(() -> Toolbox.bookmark("list", "")); return 1; }).then(ClientCommands.argument("action", com.mojang.brigadier.arguments.StringArgumentType.word()).suggests((c, b) -> { for (String s : new String[]{"add", "go", "remove", "list"}) b.suggest(s); return b.buildFuture(); }).executes(ctx -> { String a = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "action"); Minecraft.getInstance().execute(() -> Toolbox.bookmark(a, "")); return 1; }).then(ClientCommands.argument("name", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(ctx -> { String a = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "action"), n = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "name"); Minecraft.getInstance().execute(() -> Toolbox.bookmark(a, n)); return 1; }))))
                        .then(ClientCommands.literal("copyname").executes(ctx -> { Minecraft.getInstance().execute(Toolbox::copyName); return 1; }))
                        .then(ClientCommands.literal("copylore").executes(ctx -> { Minecraft.getInstance().execute(Toolbox::copyLore); return 1; }))
                        .then(ClientCommands.literal("pin").then(ClientCommands.argument("text", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(ctx -> { String t = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "text"); FunConfig.c.pin = t.equalsIgnoreCase("clear") ? "" : t; FunConfig.save(); Toolbox.out(FunConfig.c.pin.isEmpty() ? "Pin removed." : "Pinned. /mc pin clear to remove."); return 1; })))
                        .then(ClientCommands.literal("randomwarp").executes(ctx -> { Minecraft.getInstance().execute(Toolbox::randomWarp); return 1; }))
                        .then(ClientCommands.literal("cookie").executes(ctx -> { Minecraft.getInstance().execute(Toolbox::cookie); return 1; }))
                        .then(ClientCommands.literal("joke").executes(ctx -> { Minecraft.getInstance().execute(Toolbox::joke); return 1; }))
                        .then(ClientCommands.literal("riddle").executes(ctx -> { Minecraft.getInstance().execute(() -> Toolbox.riddle(false)); return 1; }).then(ClientCommands.literal("answer").executes(ctx -> { Minecraft.getInstance().execute(() -> Toolbox.riddle(true)); return 1; })))
                        .then(ClientCommands.literal("love").then(ClientCommands.argument("name", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(ctx -> { String q = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "name"); Minecraft.getInstance().execute(() -> Toolbox.love(q)); return 1; })))
                        .then(ClientCommands.literal("emojis").executes(ctx -> { Minecraft.getInstance().execute(Toolbox::emojis); return 1; }))
                        .then(ClientCommands.literal("horoscope").executes(ctx -> { Minecraft.getInstance().execute(() -> Toolbox.horoscope("")); return 1; }).then(ClientCommands.argument("sign", com.mojang.brigadier.arguments.StringArgumentType.word()).executes(ctx -> { String q = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "sign"); Minecraft.getInstance().execute(() -> Toolbox.horoscope(q)); return 1; })))
                        .then(ClientCommands.literal("lottery").executes(ctx -> { Minecraft.getInstance().execute(Toolbox::lottery); return 1; }))
                        .then(ClientCommands.literal("party").executes(ctx -> { Minecraft.getInstance().execute(() -> { Extras.confetti(); Extras.melonRain(); FunExtras.fireworks(); Companion.emote("party"); }); return 1; }))
                        .then(ClientCommands.literal("melonrain").executes(ctx -> { Minecraft.getInstance().execute(Extras::melonRain); return 1; }))
                        .then(ClientCommands.literal("held").executes(ctx -> { Minecraft.getInstance().execute(WorldCosmetics::held); return 1; }))
                        .then(ClientCommands.literal("game").executes(ctx -> openScreen(MelonGameScreen::new)))
                        .then(ClientCommands.literal("snake").executes(ctx -> openScreen(MelonSnakeScreen::new)))
                        .then(ClientCommands.literal("arcade").executes(ctx -> openScreen(Arcade.Menu::new)))
                        .then(ClientCommands.literal("2048").executes(ctx -> openScreen(Arcade.G2048::new)))
                        .then(ClientCommands.literal("mines").executes(ctx -> openScreen(Arcade.Mines::new)))
                        .then(ClientCommands.literal("ttt").executes(ctx -> openScreen(Arcade.TicTacToe::new)))
                        .then(ClientCommands.literal("reaction").executes(ctx -> openScreen(Arcade.Reaction::new)))
                        .then(ClientCommands.literal("memory").executes(ctx -> openScreen(Arcade.Memory::new)))
                        .then(ClientCommands.literal("clicker").executes(ctx -> openScreen(Arcade.Clicker::new)))
                        .then(ClientCommands.literal("flappy").executes(ctx -> openScreen(Arcade2.Flappy::new)))
                        .then(ClientCommands.literal("pong").executes(ctx -> openScreen(Arcade2.Pong::new)))
                        .then(ClientCommands.literal("breakout").executes(ctx -> openScreen(Arcade2.Breakout::new)))
                        .then(ClientCommands.literal("simon").executes(ctx -> openScreen(Arcade2.Simon::new)))
                        .then(ClientCommands.literal("hangman").executes(ctx -> openScreen(Arcade2.Hangman::new)))
                        .then(ClientCommands.literal("wordle").executes(ctx -> openScreen(Arcade2.Wordle::new)))
                        .then(ClientCommands.literal("guess").executes(ctx -> openScreen(Arcade2.Guess::new)))
                        .then(ClientCommands.literal("typing").executes(ctx -> openScreen(Arcade2.Typing::new)))
                        .then(ClientCommands.literal("connect4").executes(ctx -> openScreen(Arcade2.ConnectFour::new)))
                        .then(ClientCommands.literal("lightsout").executes(ctx -> openScreen(Arcade2.LightsOut::new)))
                        .then(ClientCommands.literal("puzzle").executes(ctx -> openScreen(Arcade2.SlidePuzzle::new)))
                        .then(ClientCommands.literal("whack").executes(ctx -> openScreen(Arcade2.Whack::new)))
                        .then(ClientCommands.literal("runner").executes(ctx -> openScreen(Arcade2.Runner::new)))
                        .then(ClientCommands.literal("quiz").executes(ctx -> openScreen(Arcade2.Quiz::new)))
                        .then(ClientCommands.literal("blocks").executes(ctx -> openScreen(Arcade3.Blocks::new)))
                        .then(ClientCommands.literal("sudoku").executes(ctx -> openScreen(Arcade3.Sudoku::new)))
                        .then(ClientCommands.literal("invaders").executes(ctx -> openScreen(Arcade3.Invaders::new)))
                        .then(ClientCommands.literal("blackjack").executes(ctx -> openScreen(Arcade3.Blackjack::new)))
                        .then(ClientCommands.literal("slots").executes(ctx -> openScreen(Arcade3.Slots::new)))
                        .then(ClientCommands.literal("hilo").executes(ctx -> openScreen(Arcade3.HiLo::new)))
                        .then(ClientCommands.literal("mastermind").executes(ctx -> openScreen(Arcade3.Mastermind::new)))
                        .then(ClientCommands.literal("scramble").executes(ctx -> openScreen(Arcade3.Scramble::new)))
                        .then(ClientCommands.literal("mathsprint").executes(ctx -> openScreen(Arcade3.MathSprint::new)))
                        .then(ClientCommands.literal("tower").executes(ctx -> openScreen(Arcade3.Tower::new)))
                        .then(ClientCommands.literal("8ball").then(ClientCommands.argument("question", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                                .executes(ctx -> { ChatOut.send(Component.literal(Extras.eightBall(com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "question")))); return 1; })))
                        .then(ClientCommands.literal("screenshots").executes(ctx -> openScreen(ScreenshotGallery::new)))
                        .then(ClientCommands.literal("capes").executes(ctx -> openScreen(WardrobeScreen::new)))
                        .then(ClientCommands.literal("wardrobe").executes(ctx -> openScreen(WardrobeScreen::new)))
                        .then(ClientCommands.literal("outfit").then(ClientCommands.literal("share").executes(ctx -> { ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77" + WardrobeScreen.share())); return 1; })).then(ClientCommands.argument("number", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 5))
                                .executes(ctx -> { ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77" + WardrobeScreen.wearSlot(com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "number")))); return 1; })))
                        .then(ClientCommands.literal("changelog").executes(ctx -> openScreen(ChangelogScreen::new)))
                        .then(ClientCommands.literal("rename").then(ClientCommands.argument("name", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                                .executes(ctx -> { String n = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "name"); Minecraft.getInstance().execute(() -> ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77" + ItemRename.rename(n)))); return 1; })))
                        .then(ClientCommands.literal("calendar").executes(ctx -> openScreen(SkyCalendar.CalendarScreen::new)))
                        .then(ClientCommands.literal("networth").executes(ctx -> { Minecraft.getInstance().execute(Extras::inventoryValue); return 1; }))
                        .then(ClientCommands.literal("backup").executes(ctx -> { ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77" + Extras.backup())); return 1; }))
                        .then(ClientCommands.literal("alert").executes(ctx -> { for (String l : PriceAlerts.list()) ChatOut.send(Component.literal("\u00A7a[Melon] " + l)); return 1; })
                                .then(ClientCommands.literal("remove").then(ClientCommands.argument("number", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1))
                                        .executes(ctx -> { ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77" + PriceAlerts.remove(com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "number")))); return 1; })))
                                .then(ClientCommands.argument("price", com.mojang.brigadier.arguments.StringArgumentType.word()).then(ClientCommands.argument("item", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                                        .executes(ctx -> { ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77" + PriceAlerts.add(com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "price"), com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "item")))); return 1; }))))
                        .then(ClientCommands.literal("coords").executes(ctx -> {
                            Minecraft mc = Minecraft.getInstance();
                            mc.execute(() -> { if (mc.player != null) mc.player.connection.sendChat("x: " + mc.player.getBlockX() + ", y: " + mc.player.getBlockY() + ", z: " + mc.player.getBlockZ()); });
                            return 1;
                        }))
                        .then(ClientCommands.literal("enigma").executes(ctx -> { ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77Enigma Souls found: \u00A7f" + RiftHelpers.foundCount() + " / " + RiftHelpers.soulCount())); return 1; })
                                .then(ClientCommands.literal("found").executes(ctx -> { boolean ok = RiftHelpers.markNearest(true); ChatOut.send(Component.literal(ok ? "\u00A7a[Melon] \u00A77Nearest soul marked as found." : "\u00A7a[Melon] \u00A77No soul within 64 blocks.")); return 1; }))
                                .then(ClientCommands.literal("missing").executes(ctx -> { boolean ok = RiftHelpers.markNearest(false); ChatOut.send(Component.literal(ok ? "\u00A7a[Melon] \u00A77Nearest found soul marked as missing again." : "\u00A7a[Melon] \u00A77No found soul within 64 blocks.")); return 1; }))
                                .then(ClientCommands.literal("reset").executes(ctx -> { RiftHelpers.resetFound(); ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77All Enigma Souls marked as missing.")); return 1; })))
                        .then(ClientCommands.literal("drops").executes(ctx -> openScreen(DropsScreen::new))
                                .then(ClientCommands.literal("test").executes(ctx -> { Minecraft.getInstance().execute(() -> Drops.test(3)); return 1; })
                                        .then(ClientCommands.argument("tier", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 4))
                                                .executes(ctx -> { int t = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "tier"); Minecraft.getInstance().execute(() -> Drops.test(t)); return 1; })))
                                .then(ClientCommands.literal("stop").executes(ctx -> { Minecraft.getInstance().execute(Drops::stop); return 1; }))
                                .then(ClientCommands.literal("scene").then(ClientCommands.argument("name", com.mojang.brigadier.arguments.StringArgumentType.word())
                                        .suggests((ctx, b) -> { for (DropScenes.Scene sc : DropScenes.Scene.values()) b.suggest(sc.name().toLowerCase(java.util.Locale.ROOT)); return b.buildFuture(); })
                                        .executes(ctx -> { String n = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "name"); Minecraft.getInstance().execute(() -> Drops.test(DropScenes.byName(n))); return 1; }))))
                        .then(ClientCommands.literal("clickdebug").executes(ctx -> clickDebug(ctx.getSource())))
                        .then(ClientCommands.literal("coop")
                                .then(ClientCommands.literal("size").then(ClientCommands.argument("percent", com.mojang.brigadier.arguments.IntegerArgumentType.integer(30, 200)).executes(ctx -> {
                                    MiscConfig.coopSize = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "percent");
                                    MiscConfig.save();
                                    ctx.getSource().sendFeedback(Component.literal("[Melon] Partner logo size: " + MiscConfig.coopSize + "%"));
                                    return 1;
                                })))
                                .then(ClientCommands.literal("logos").executes(ctx -> {
                                    var list = CoopLogo.candidates();
                                    if (list.isEmpty()) ctx.getSource().sendFeedback(Component.literal("[Melon] No logo textures of other mods found."));
                                    for (var l : list) ctx.getSource().sendFeedback(Component.literal("[Melon] " + l.id() + "  (" + l.width() + "x" + l.height() + ")"));
                                    return 1;
                                }))
                                .then(ClientCommands.literal("logo").then(ClientCommands.argument("id", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(ctx -> {
                                    String id = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "id").trim();
                                    MiscConfig.coopLogo = id.equalsIgnoreCase("auto") ? "" : id;
                                    MiscConfig.coopMode = true;
                                    MiscConfig.save();
                                    CoopLogo.reset();
                                    ctx.getSource().sendFeedback(Component.literal("[Melon] Co-op logo: " + (MiscConfig.coopLogo.isEmpty() ? "automatic" : MiscConfig.coopLogo)));
                                    return 1;
                                })))
                                .then(ClientCommands.argument("name", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(ctx -> {
                            MiscConfig.coopPartner = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "name");
                            MiscConfig.coopMode = true;
                            MiscConfig.save();
                            CoopLogo.reset();
                            ctx.getSource().sendFeedback(Component.literal("[Melon] Co-op partner: " + MiscConfig.coopPartner
                                    + (CoopLogo.get() != null ? " (logo: " + CoopLogo.get().id() + ")" : " (no logo found, the name is shown)")));
                            return 1;
                        })))
                        .then(ClientCommands.literal("wrapped").executes(ctx -> openScreen(WrappedScreen::new)))
                        .then(ClientCommands.literal("dyes").executes(ctx -> openScreen(de.example.riftkingextras.dyes.RkeDyes::menu)))
                        .then(ClientCommands.literal("stalk")
                                .executes(ctx -> openScreen(StalkPage::new))
                                .then(ClientCommands.literal("refresh").executes(ctx -> {
                                    Stalker.refreshNow();
                                    ctx.getSource().sendFeedback(Component.literal("Checking the stalked players..."));
                                    return 1;
                                })))
                        .then(ClientCommands.literal("glow").executes(ctx -> openScreen(p -> new ClientSettingsScreen(p, "glow"))))
                        .then(ClientCommands.literal("profile")
                                .executes(ctx -> PerfProfiler.start(30))
                                .then(ClientCommands.argument("seconds", com.mojang.brigadier.arguments.IntegerArgumentType.integer(5, 120))
                                        .executes(ctx -> PerfProfiler.start(com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "seconds")))))
                        .then(ClientCommands.literal("storage")
                                .executes(ctx -> openScreen(p -> {
                                    LocalPlayer me = Minecraft.getInstance().player;
                                    return me == null ? null
                                            : new StorageScreen(me.inventoryMenu, me.getInventory(), Component.literal("Storage"));
                                })))
                        .then(ClientCommands.literal("inventory")
                                .executes(ctx -> openScreen(p -> new ClientSettingsScreen(p, "invhud")))
                                .then(ClientCommands.literal("hud")
                                        .executes(ctx -> openScreen(p -> new HudEditScreen(p, HudKind.INVENTORY)))))
                        .then(ClientCommands.literal("stats").executes(ctx -> {
                            var source = ctx.getSource();
                            for (String line : StatsTracker.dump(Minecraft.getInstance())) {
                                source.sendFeedback(Component.literal(line));
                            }
                            return 1;
                        }))
                        .then(ClientCommands.literal("sync").executes(ctx -> {
                            CollectionApi.syncNow();
                            ctx.getSource().sendFeedback(Component.literal("Sync with Elite started."));
                            return 1;
                        }))
                        .then(ClientCommands.literal("test").executes(ctx -> {
                            Minecraft mc = Minecraft.getInstance();
                            var source = ctx.getSource();
                            CollectionApi.test(line -> mc.execute(() -> source.sendFeedback(Component.literal(line))));
                            return 1;
                        })));
            }
        });
    }

    /** Opens a screen delayed, otherwise closing the chat overwrites it. */
    private static void onChatMessage(net.minecraft.network.chat.Component message) {
        // without our own timestamp, so the features still see the message as Hypixel sent it
        String text = message.getString().replaceFirst("^\\[\\d{1,2}:\\d{2}(?::\\d{2})?(?: [AP]M)?\\] ", "");
        TimewarpTracker.onChat(text);
        AutoRejoin.onChat(text);
        MiscFeatures.onChat(text);
        Wrapped.onChat(text);
        Companion.onChat(text);
        Achievements.onChat(text);
        RiftHelpers.onChat(text);
        QuiverWarning.onChat(text);
        SlayerHelper.onChat(text);
        MiningHelpers.onChat(text);
        FishingHelper.onChat(text);
        DungeonHelpers.onChat(text);
        DungeonScore.onChat(text);
        FairySouls.onChat(text);
        CrimsonHelpers.onChat(text);
        Extras.onChat(text);
        Waypoints.onChat(text);
        InfoBar.onChat(text);
        GardenAlerts.onChat(text);
        if (MiscConfig.zealotAlert && text.contains("A special Zealot has spawned nearby!")) Titles.show("zealot", "SPECIAL ZEALOT!", 0xFFAA00AA, 3000, true);
    }

    private static int openScreen(Function<Screen, Screen> factory) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> mc.gui.setScreen(factory.apply(null)));
        return 1;
    }
}
