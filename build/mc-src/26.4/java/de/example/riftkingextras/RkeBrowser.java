package de.example.riftkingextras;

import de.example.riftkingextras.doomscroll.DoomscrollingClient;
import de.example.riftkingextras.doomscroll.browser.ShortsBrowserController;
import de.example.riftkingextras.doomscroll.platform.McPlatform;
import de.example.riftkingextras.doomscroll.platform.VideoTexture;
import de.example.riftkingextras.doomscroll.web.WebEngine;
import de.example.riftkingextras.doomscroll.web.WebPage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Browser mode: a normal 16:9 browser (1280 x 720) in the same background browser that Doomscroll uses. It shows as a
 * window in the HUD (movable in the GUI editor) and opens big and usable with the browser key. The mode switch puts
 * either Doomscroll (portrait) or the browser (16:9) on the screen.
 */
public final class RkeBrowser {
    public static final int PAGE_W = 1280, PAGE_H = 720;
    static final int HEADER = 13;

    private static WebPage page;
    private static VideoTexture texture;
    private static boolean wasBrowserMode = false;

    private RkeBrowser() {}

    static ShortsBrowserController shorts() {
        try {
            return DoomscrollingClient.controller();
        } catch (Throwable e) {
            return null;
        }
    }

    static WebEngine engine() {
        ShortsBrowserController c = shorts();
        return c == null ? null : c.engine();
    }

    /** The page, created on first use (and the background browser started if needed). */
    static WebPage page() {
        if (page == null) {
            WebEngine engine = engine();
            if (engine == null) return null;
            startEngine();
            String home = MiscConfig.browserLastUrl == null || MiscConfig.browserLastUrl.isBlank() ? MiscConfig.browserHome : MiscConfig.browserLastUrl;
            page = engine.createPage(new WebPage.Options("rke-browser", PAGE_W, PAGE_H, 1.0, WebPage.Format.JPEG, 82, null, home));
            page.setFrameRate(30);
            page.onNavigated(url -> {
                if (url != null && url.startsWith("http")) MiscConfig.browserLastUrl = url;
            });
        }
        return page;
    }

    static void startEngine() {
        WebEngine engine = engine();
        ShortsBrowserController c = shorts();
        if (engine == null || c == null) return;
        WebEngine.Status s = engine.status();
        if (s == WebEngine.Status.STOPPED || s == WebEngine.Status.FAILED) c.startBrowser();
    }

    static String status() {
        WebEngine engine = engine();
        if (engine == null) return "Browser not available";
        return switch (engine.status()) {
            case READY -> page != null && page.loading() ? "Loading..." : "";
            case INSTALLING -> "Downloading Chrome for Testing... " + Math.round(engine.installProgress() * 100) + "%";
            case NO_BROWSER -> "No Chromium browser found (Chrome, Edge, Brave, Opera ...)";
            case STARTING -> "Starting the browser...";
            case FAILED -> "Browser failed: " + engine.statusDetail();
            default -> engine.statusDetail();
        };
    }

    static boolean needsInstall() {
        WebEngine engine = engine();
        return engine != null && engine.status() == WebEngine.Status.NO_BROWSER;
    }

    static void install() {
        WebEngine engine = engine();
        if (engine != null) engine.installBrowser();
    }

    // ------------------------------------------------------------------ navigation

    /** Opens what was typed: a web address, or a Google search for anything else. */
    static void open(String input) {
        String s = input == null ? "" : input.trim();
        if (s.isEmpty()) return;
        String url;
        String lower = s.toLowerCase(Locale.ROOT);
        if (lower.startsWith("http://") || lower.startsWith("https://")) url = s;
        else if (!s.contains(" ") && s.contains(".")) url = "https://" + s;
        else url = "https://www.google.com/search?q=" + URLEncoder.encode(s, StandardCharsets.UTF_8);
        WebPage p = page();
        if (p != null) p.navigate(url);
    }

    static void back() {
        WebPage p = page();
        if (p != null) p.eval("history.back()");
    }

    static void forward() {
        WebPage p = page();
        if (p != null) p.eval("history.forward()");
    }

    static void reload() {
        WebPage p = page();
        if (p != null) p.reload();
    }

    static void home() {
        open(MiscConfig.browserHome);
    }

    static String url() {
        return page == null ? "" : page.url();
    }

    // ------------------------------------------------------------------ mode

    /** Doomscroll (false) or browser (true): only one of the two is on the screen. */
    public static void setMode(boolean browser) {
        MiscConfig.browserMode = browser;
        MiscConfig.save();
        apply();
    }

    private static void apply() {
        ShortsBrowserController c = shorts();
        boolean browser = MiscConfig.browserMode;
        if (c != null) {
            boolean shortsVisible = c.config().hudVisible;
            if (browser && shortsVisible) c.toggleHudVisible();
            if (!browser && wasBrowserMode && !shortsVisible) c.toggleHudVisible();
        }
        wasBrowserMode = browser;
    }

    private static net.minecraft.client.KeyMapping openKey;

    static void registerKey(net.minecraft.client.KeyMapping.Category category) {
        openKey = net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.registerKeyMapping(new net.minecraft.client.KeyMapping(
                "key.riftkingextras.browser", de.example.riftkingextras.compat.Input.KEYBOARD,
                com.mojang.blaze3d.platform.InputConstants.KEY_B, category));
    }

    /** Pauses all video and audio of the browser page (RKE off switch). */
    static void pauseMedia() {
        WebPage p = page;
        if (p != null) p.eval("document.querySelectorAll('video,audio').forEach(function(m){try{m.pause()}catch(e){}})");
    }

    static void tick(Minecraft mc) {
        if (!MiscConfig.doomscrollEnabled) return;
        if (openKey != null) {
            while (openKey.consumeClick()) {
                if (mc.gui.screen() == null) mc.gui.setScreen(new RkeBrowserScreen(null));
            }
        }
        if (MiscConfig.browserMode != wasBrowserMode) apply();
        if (page == null) return;
        boolean screenOpen = mc.gui.screen() instanceof RkeBrowserScreen;
        boolean hud = MiscConfig.browserMode && MiscConfig.browserHud && mc.player != null;
        page.setActive(screenOpen || hud);
    }

    // ------------------------------------------------------------------ drawing

    /** Draws the current page into the rectangle; returns false if there is no picture yet. */
    static boolean drawPage(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        WebPage p = page;
        if (p == null) return false;
        if (texture == null) texture = McPlatform.get().createVideoTexture("rke_browser");
        texture.update(p.frames());
        if (!texture.ready() || !(texture.id() instanceof Identifier id)) return false;
        g.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, id, x, y, 0f, 0f, w, h, w, h);
        return true;
    }

    // HUD window (also used by the GUI editor)
    static int hudWidth() {
        return Math.max(120, MiscConfig.browserHudWidth);
    }

    static int hudHeight() {
        return hudWidth() * 9 / 16 + HEADER + 2;
    }

    static boolean hudShown() {
        return MiscConfig.browserMode && MiscConfig.browserHud;
    }

    static void drawWindow(GuiGraphicsExtractor g, int x, int y) {
        Font font = Minecraft.getInstance().font;
        int w = hudWidth(), vh = w * 9 / 16, h = hudHeight();
        TrackerHud.rrect(g, x, y, x + w, y + h, 0xE00E0A16);
        TrackerHud.border(g, x, y, x + w, y + h, Theme.tint(0x66B060FF));
        GlowBorder.decorate(g, x, y, w, h, "browser");
        Logo.crystal(g, x + 3, y + 2, 9);
        String title = host(url());
        g.text(font, Component.literal(title.isEmpty() ? "Browser" : title), x + 14, y + 3, Theme.tint(0xFFD9C8FF), false);
        if (page != null && page.loading()) {
            float k = (System.currentTimeMillis() % 1200) / 1200f;
            int bx = x + 1 + Math.round((w - 30) * k);
            TrackerHud.rect(g, bx, y + HEADER - 1, bx + 28, y + HEADER, Theme.tint(0xFFB060FF));
        }
        page();
        if (!drawPage(g, x + 1, y + HEADER + 1, w - 2, vh)) {
            TrackerHud.rect(g, x + 1, y + HEADER + 1, x + w - 1, y + HEADER + 1 + vh, 0xFF08060E);
            String st = status();
            if (!st.isEmpty()) g.text(font, st, x + 6, y + HEADER + vh / 2 - 4, 0xFF9AA0AA, false);
        }
    }

    static void renderHud(GuiGraphicsExtractor g) {
        if (!MiscConfig.doomscrollEnabled) return;
        Minecraft mc = Minecraft.getInstance();
        if (!hudShown() || mc.player == null || mc.gui.screen() instanceof RkeBrowserScreen
                || mc.gui.screen() instanceof GuiEditorScreen) return;
        int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();
        int x = Math.max(0, Math.min(sw - hudWidth(), MiscConfig.browserHudX));
        int y = Math.max(0, Math.min(sh - hudHeight(), MiscConfig.browserHudY));
        drawWindow(g, x, y);
    }

    static String host(String url) {
        if (url == null) return "";
        String s = url.replaceFirst("^https?://", "");
        int i = s.indexOf('/');
        return i > 0 ? s.substring(0, i) : s;
    }
}
