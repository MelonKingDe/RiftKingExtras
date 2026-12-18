package de.example.riftkingextras.dyes

import de.example.riftkingextras.dyes.events.MiningEventHandler
import de.example.riftkingextras.dyes.config.ConfigManager
import de.example.riftkingextras.dyes.events.*
import de.example.riftkingextras.dyes.events.commands.DyesCommand
import de.example.riftkingextras.dyes.events.dyes.*
import de.example.riftkingextras.dyes.features.dye.CustomDyeMessage
import de.example.riftkingextras.dyes.features.dye.DyeAnimation
import de.example.riftkingextras.dyes.features.dye.DyeMenuHighlight
import de.example.riftkingextras.dyes.features.dye.DyeRotationStats
import de.example.riftkingextras.dyes.features.dye.DynamicStats
import de.example.riftkingextras.dyes.features.dye.FakeDyeDrop
import de.example.riftkingextras.dyes.features.dye.DyePartyCommands
import de.example.riftkingextras.dyes.features.qol.HellwispTimer
import de.example.riftkingextras.dyes.features.qol.OfflineVisitorTimer
import de.example.riftkingextras.dyes.features.qol.PuddleJumperTimer
import de.example.riftkingextras.dyes.features.qol.RunicMobHelper
import de.example.riftkingextras.dyes.gui.overlay.AnnouncementOverlay
import de.example.riftkingextras.dyes.gui.overlay.Overlay
import de.example.riftkingextras.dyes.settings.Settings
import de.example.riftkingextras.dyes.settings.categories.Debug
import de.example.riftkingextras.dyes.settings.categories.DebugCategories
import de.example.riftkingextras.dyes.utils.ChatUtils
import de.example.riftkingextras.dyes.utils.KeyBindUtils
import de.example.riftkingextras.dyes.utils.PlayerRankUtils
import de.example.riftkingextras.dyes.utils.SkyblockUtils
import de.example.riftkingextras.dyes.utils.SoundUtils
import de.example.riftkingextras.dyes.utils.render.ItemStackRenderer
import com.teamresourceful.resourcefulconfig.api.loader.Configurator
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.Minecraft
import net.minecraft.resources.Identifier
import org.slf4j.LoggerFactory

class DyeAddons : ClientModInitializer {
	companion object {
		internal const val MOD_ID = "dyeaddons"
		internal const val MOD_NAME = "Dye Addons"

		internal val logger = LoggerFactory.getLogger(MOD_ID)

		lateinit var version: String
		val rawVersion: String
            get() = version.replace(Regex("""\+[\d+.]+"""), "")

		fun debug(message: String, category: DebugCategories = DebugCategories.OTHER) {
			if (Debug.debugMessages.contains(DebugCategories.ALL) || Debug.debugMessages.contains(category)) {
				logger.info(message)
				if (Debug.debugMessagesInChat) {
					ChatUtils.addDebugChatMessage(message, category)
				}
			}
		}

		@JvmField
		val mc: Minecraft = Minecraft.getInstance()

		@JvmStatic
		lateinit var INSTANCE: DyeAddons
			private set
	}

	val configurator = Configurator("dyeaddons")

	val settings = Settings.register(configurator)

	init {
		INSTANCE = this
	}

	override fun onInitializeClient() {
		version = getModVersion()

		ConfigManager.init()
		EventBus.init()
		DyesCommand.init()

		// Utils
		SkyblockUtils.init()
		KeyBindUtils.init()
		PlayerRankUtils.init()
		SoundUtils.init()
		ChatUtils.init()

		// Event Handlers
		DyeEventHandler.init()
		MiscStatisticsHandler.init()
		MiningEventHandler.init()
		PacketHandler.init()
		EntityDeathHandler.init()
		KillEventHandler.init()
		RngMeterHandler.init()
		KismetHandler.init()
		PartyCommandHandler.init()

		// Dye Trackers
		AquamarineTracker.init()
		ArchfiendTracker.init()
		BoneTracker.init()
		BrickRedTracker.init()
		ByzantiumTracker.init()
		CarmineTracker.init()
		CeladonTracker.init()
		CelesteTracker.init()
		ChocolateTracker.init()
		CopperTracker.init()
		CyclamenTracker.init()
		DarkPurpleTracker.init()
		DungTracker.init()
		EmeraldTracker.init()
		FlameTracker.init()
		FrostbittenTracker.init()
		FossilTracker.init()
		HollyTracker.init()
		IcebergTracker.init()
		JadeTracker.init()
		LividTracker.init()
		MangoTracker.init()
		MatchaTracker.init()
		MidnightTracker.init()
		MochaTracker.init()
		MythologicalTracker.init()
		NadeshikoTracker.init()
		NecronTracker.init()
		NyanzaTracker.init()
		PeltTracker.init()
		PearlescentTracker.init()
		PeriwinkleTracker.init()
		PureBlackTracker.init()
		PureWhiteTracker.init()
		SangriaTracker.init()
		SecretTracker.init()
		TentacleTracker.init()
		TreasureTracker.init()
		WildStrawberryTracker.init()

		// Features
		CustomDyeMessage.init()
		DyeRotationStats.init()
		PuddleJumperTimer.init()
		AnnouncementOverlay.init()
		OfflineVisitorTimer.init()
		FakeDyeDrop.init()
		RunicMobHelper.init()
		HellwispTimer.init()
		DynamicStats.init()
		DyeMenuHighlight.init()
		DyePartyCommands.init()

		// Rendering
		HudElementRegistry.attachElementBefore(
			de.example.riftkingextras.RiftKingExtrasClient.HUD_ANCHOR,
			Identifier.fromNamespaceAndPath(MOD_ID, "before_chat"),
			net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement { g, t ->
				if (!de.example.riftkingextras.RiftKingExtrasClient.tabCoversHuds()) Overlay.extractRenderState(g, t)
			}
		)
		Overlay.refreshOverlays()
		HudElementRegistry.attachElementBefore(
			de.example.riftkingextras.RiftKingExtrasClient.HUD_ANCHOR,
			Identifier.fromNamespaceAndPath(MOD_ID, "dye_animation"),
			DyeAnimation
		)
		PictureInPictureRendererRegistry.register {
			ItemStackRenderer()
		}

		logger.info("$MOD_NAME initialized!")
	}

	private fun getModVersion(): String {
		return FabricLoader.getInstance().getModContainer("riftkingextras")
			.map { it.metadata.version.friendlyString }
			.orElse("unspecified") ?: ""
	}
}
