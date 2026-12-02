package de.example.riftkingextras.doomscroll;

import de.example.riftkingextras.doomscroll.browser.ShortsBrowserController;
import de.example.riftkingextras.doomscroll.config.DoomscrollingConfig;
import de.example.riftkingextras.doomscroll.platform.McPlatform;
import de.example.riftkingextras.doomscroll.ui.LunarHudRenderer;
import de.example.riftkingextras.doomscroll.ui.PrivateMode;
import de.example.riftkingextras.doomscroll.web.WebEngine;
import de.example.riftkingextras.doomscroll.web.WebEngineOptions;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

import java.nio.file.Path;
import java.util.List;

public final class DoomscrollingClient implements ClientModInitializer {

	public static final String MOD_ID = "doomscrolling";

	private static ShortsBrowserController controller;
	private static LunarHudRenderer hudRenderer;

	@Override
	public void onInitializeClient() {
		PrivateMode.prepare();
		Path configPath = FabricLoader.getInstance().getConfigDir().resolve("doomscrolling.json");
		DoomscrollingConfig config = DoomscrollingConfig.load(configPath);
		WebEngine engine = new WebEngine(new WebEngineOptions(WebEngineOptions.defaultDataDir(), config.browserPath, List.of()));
		controller = new ShortsBrowserController(config, engine);
		hudRenderer = new LunarHudRenderer(controller);

		McPlatform.get().registerClientHooks(controller, hudRenderer, () ->
				McPlatform.get().setScreen(Minecraft.getInstance(), createScreen(null))
		);
	}

	/** The shorts controller (for the RiftKingExtras settings and the browser mode). */
	public static ShortsBrowserController controller() {
		return controller;
	}

	public static LunarHudRenderer hud() {
		return hudRenderer;
	}

	public static Screen createScreen(Screen parent) {
		return McPlatform.get().createOverlayScreen(parent, controller, hudRenderer);
	}
}
