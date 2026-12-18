package de.example.riftkingextras;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import org.joml.Matrix3x2fStack;

import java.lang.reflect.Constructor;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

/**
 * The MelonClient main menu: almost black with slow green specks, the MELON CLIENT logo, outlined buttons in the
 * middle (Join Hypixel first), a row with language, options and quit, a small profile card and a status line. The other screens
 * (worlds, servers, options, language ...) are opened by class name, so a moved class in a version cannot break the build.
 */
public class RkeTitleScreen extends Screen {
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");

    /** Set when you chose "Vanilla menu": the next title screen is not replaced once. */
    static boolean showVanillaOnce = false;

    private record Hit(int x, int y, int w, int h, Runnable run) {}

    private final List<Hit> hits = new ArrayList<>();
    private final float[][] particles = new float[40][4]; // x, y, speed, size
    private long opened = 0;
    private long lastFrame = 0;
    private final java.util.Map<String, Float> hover = new java.util.HashMap<>();

    public RkeTitleScreen() {
        super(Component.literal("MelonClient"));
        Random r = new Random();
        for (float[] p : particles) {
            p[0] = r.nextFloat();
            p[1] = r.nextFloat();
            p[2] = 0.01f + r.nextFloat() * 0.03f;
            p[3] = 1 + r.nextInt(2);
        }
    }

    @Override
    protected void init() {
        if (opened == 0) opened = System.currentTimeMillis();
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    // ------------------------------------------------------------------ opening other screens

    /**
     * Creates a screen by class name. The given arguments are matched to the constructor parameters
     * in order; parameters with no matching argument (e.g. the newer {@code boolean inWorld} of the
     * options screen) are filled with defaults (false / 0 / null).
     */
    private Screen create(String[] classNames, Object... args) {
        for (String name : classNames) {
            try {
                Class<?> c = Class.forName(name);
                Constructor<?>[] ks = c.getConstructors();
                // exact match first, then the most parameters filled
                Constructor<?> best = null;
                Object[] bestArgs = null;
                int bestScore = -1;
                for (Constructor<?> k : ks) {
                    Object[] filled = fill(k.getParameterTypes(), args);
                    if (filled == null) continue;
                    int score = k.getParameterCount() == args.length ? 1000 : 100 - k.getParameterCount();
                    if (score > bestScore) { best = k; bestArgs = filled; bestScore = score; }
                }
                if (best != null) return (Screen) best.newInstance(bestArgs);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                System.err.println("[RKE] could not open " + name + ": " + e);
            }
        }
        return null;
    }

    /** Assigns every argument to the next fitting parameter; the rest get defaults. Null if an argument is left over. */
    private static Object[] fill(Class<?>[] types, Object[] args) {
        Object[] out = new Object[types.length];
        boolean[] set = new boolean[types.length];
        int p = 0;
        for (Object a : args) {
            while (p < types.length && !(a == null ? !types[p].isPrimitive() : wrap(types[p]).isInstance(a))) p++;
            if (p >= types.length) return null;
            out[p] = a;
            set[p] = true;
            p++;
        }
        for (int i = 0; i < types.length; i++) {
            if (set[i]) continue;
            Class<?> t = types[i];
            if (t == boolean.class) out[i] = false;
            else if (t == int.class) out[i] = 0;
            else if (t == float.class) out[i] = 0f;
            else if (t == double.class) out[i] = 0d;
            else if (t == long.class) out[i] = 0L;
            else if (t.isPrimitive()) return null;
            else return null; // unknown object parameter: don't guess
        }
        return out;
    }

    private static Class<?> wrap(Class<?> c) {
        if (!c.isPrimitive()) return c;
        if (c == boolean.class) return Boolean.class;
        if (c == int.class) return Integer.class;
        if (c == float.class) return Float.class;
        if (c == double.class) return Double.class;
        if (c == long.class) return Long.class;
        return c;
    }

    private void open(Screen screen) {
        if (screen != null) this.minecraft.gui.setScreen(screen);
    }

    private void singleplayer() {
        open(create(new String[]{"net.minecraft.client.gui.screens.worldselection.SelectWorldScreen"}, this));
    }

    private void multiplayer() {
        open(create(new String[]{"net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen"}, this));
    }

    private void options() {
        open(create(new String[]{"net.minecraft.client.gui.screens.options.OptionsScreen",
                "net.minecraft.client.gui.screens.OptionsScreen"}, this, this.minecraft.options));
    }

    private void language() {
        open(create(new String[]{"net.minecraft.client.gui.screens.options.LanguageSelectScreen",
                "net.minecraft.client.gui.screens.LanguageSelectScreen"}, this, this.minecraft.options, this.minecraft.getLanguageManager()));
    }

    private void accessibility() {
        open(create(new String[]{"net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen",
                "net.minecraft.client.gui.screens.AccessibilityOptionsScreen"}, this, this.minecraft.options));
    }

    private boolean modMenuPresent() {
        return FabricLoader.getInstance().isModLoaded("modmenu");
    }

    private void mods() {
        open(create(new String[]{"com.terraformersmc.modmenu.gui.ModsScreen"}, this));
    }

    private void vanilla() {
        showVanillaOnce = true;
        this.minecraft.gui.setScreen(new TitleScreen());
    }

    // ------------------------------------------------------------------ drawing

    private float animate(String key, boolean on, float dt) {
        float v = hover.getOrDefault(key, 0f);
        v += ((on ? 1f : 0f) - v) * (float) (1 - Math.exp(-dt * 14));
        hover.put(key, v);
        return v;
    }

    private static final Identifier WORDMARK = Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "textures/gui/wordmark.png");
    private static final int WM_W = 943, WM_H = 96;
    private static final int LINE = 0xFF1F9E5A, TEXT = 0xFFD8DCDF;

    /** An outlined button with a centered upper case label; it lights up green under the mouse. */
    private void menuButton(GuiGraphicsExtractor g, String key, int x, int y, int w, int h, String label, boolean primary,
                            int mouseX, int mouseY, float dt, Runnable run) {
        boolean over = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        float t = animate(key, over, dt);
        int fill = primary ? RkeColors.argb(0x40228A50, 0x702BD67B, t) : RkeColors.argb(0x70101414, 0x402BD67B, t);
        ClientSettingsScreen.fillRound(g, x, y, x + w, y + h, 4, fill);
        ClientSettingsScreen.outlineRound(g, x, y, x + w, y + h, 4, RkeColors.argb(primary ? 0xFF2BD67B : LINE, 0xFF7CFFB4, t));
        String text = label.toUpperCase(java.util.Locale.ROOT);
        g.text(this.font, text, x + (w - this.font.width(text)) / 2, y + (h - 8) / 2 + 1, over || primary ? 0xFFFFFFFF : TEXT, false);
        hits.add(new Hit(x, y, w, h, run));
    }

    /** A square outlined button with a small drawn icon (globe, cross, person) and a tooltip. */
    private void iconButton(GuiGraphicsExtractor g, String key, int x, int y, int size, String icon, String tip,
                            int mouseX, int mouseY, float dt, Runnable run) {
        boolean over = mouseX >= x && mouseX < x + size && mouseY >= y && mouseY < y + size;
        float t = animate(key, over, dt);
        ClientSettingsScreen.fillRound(g, x, y, x + size, y + size, 4, RkeColors.argb(0x70101414, 0x402BD67B, t));
        ClientSettingsScreen.outlineRound(g, x, y, x + size, y + size, 4, RkeColors.argb(LINE, 0xFF7CFFB4, t));
        int c = over ? 0xFF7CFFB4 : 0xFF2BD67B, cx = x + size / 2, cy = y + size / 2;
        switch (icon) {
            case "globe" -> {
                ClientSettingsScreen.outlineRound(g, cx - 6, cy - 6, cx + 7, cy + 7, 6, c);
                ClientSettingsScreen.outlineRound(g, cx - 3, cy - 6, cx + 4, cy + 7, 3, c);
                g.fill(cx - 6, cy, cx + 7, cy + 1, c);
                g.fill(cx, cy - 6, cx + 1, cy + 7, c);
                g.fill(cx - 5, cy - 3, cx + 6, cy - 2, c);
                g.fill(cx - 5, cy + 3, cx + 6, cy + 4, c);
            }
            case "quit" -> {
                ClientSettingsScreen.outlineRound(g, cx - 6, cy - 6, cx + 7, cy + 7, 6, c);
                for (int i = -3; i <= 3; i++) {
                    g.fill(cx + i, cy + i, cx + i + 1, cy + i + 1, c);
                    g.fill(cx + i, cy - i, cx + i + 1, cy - i + 1, c);
                }
            }
            default -> { // accessibility: a little person
                ClientSettingsScreen.fillRound(g, cx - 1, cy - 6, cx + 2, cy - 3, 1, c);
                g.fill(cx - 5, cy - 2, cx + 6, cy - 1, c);
                g.fill(cx, cy - 2, cx + 1, cy + 3, c);
                for (int i = 0; i < 4; i++) {
                    g.fill(cx - i, cy + 3 + i, cx - i + 1, cy + 4 + i, c);
                    g.fill(cx + 1 + i, cy + 3 + i, cx + 2 + i, cy + 4 + i, c);
                }
            }
        }
        if (over && tip != null) {
            int tw = this.font.width(tip) + 10;
            int tx = x + size / 2 - tw / 2;
            ClientSettingsScreen.fillRound(g, tx, y - 16, tx + tw, y - 3, 4, 0xE6050809);
            ClientSettingsScreen.outlineRound(g, tx, y - 16, tx + tw, y - 3, 4, LINE);
            g.text(this.font, tip, tx + 5, y - 13, 0xFFFFFFFF, false);
        }
        hits.add(new Hit(x, y, size, size, run));
    }

    private static final String[] SPLASHES = {"Now with 200 features!", "100% melon!", "Also try Melon Snake!", "Touch grass!", "Not a cheat client!",
            "Rift-approved!", "Ask your companion!", "/mc arcade!", "Juicy!", "Seeds not included!", "Hydrate!", "Powered by melons!",
            "RNG be with you!", "One more run!", "Jerry approves!", "Made with love!", "Moo... wait, wrong game", "Farming simulator 2026!"};
    private static final String SPLASH = SPLASHES[new java.util.Random().nextInt(SPLASHES.length)];

    @Override
    public void extractBackground(GuiGraphicsExtractor g) { int mouseX = g.mouseX(); int mouseY = g.mouseY(); float delta = g.partialTicks();
        boolean melon = Theme.melon();
        boolean wallpaper = MiscConfig.riftWallpaper && !melon; // the Rift wallpaper belongs to the Rift theme
        if (melon) {
            melonBackground(g, this.width, this.height);
        } else if (wallpaper) {
            try {
                RiftWallpaper.draw(g, this.width, this.height);
            } catch (RuntimeException e) {
                super.extractBackground(g);
            }
        } else {
            super.extractBackground(g); // the panorama, only a hint of it shows through
        }
        long now = System.nanoTime();
        float dt = lastFrame == 0 ? 0 : Math.min(0.1f, (now - lastFrame) / 1_000_000_000f);
        lastFrame = now;
        hits.clear();
        int w = this.width, h = this.height;
        float fade = Math.min(1f, (System.currentTimeMillis() - opened) / 700f);

        // dark, almost black, a little lighter in the middle and darker at the bottom (not needed on the melon background)
        if (!melon) for (int y = 0; y < h; y += 2) {
            float v = (float) y / Math.max(1, h);
            int alpha = (int) (0xE4 + 0x16 * v * v);
            TrackerHud.rect(g, 0, y, w, Math.min(h, y + 2), Math.min(0xFA, alpha) << 24 | 0x070A0B);
        }
        if (!melon) for (int k = 0; k < 3; k++) { // soft light behind the logo
            int rw = w / 4 + k * w / 10, rh = h / 7 + k * h / 16;
            ClientSettingsScreen.fillRound(g, w / 2 - rw, h / 4 - rh, w / 2 + rw, h / 4 + rh, Math.min(rw, rh), 0x06FFFFFF);
        }

        // slow green specks floating up
        for (float[] p : particles) {
            p[1] -= p[2] * dt * 0.6f;
            if (p[1] < -0.02f) {
                p[1] = 1.02f;
                p[0] = (float) Math.random();
            }
            int px = (int) (p[0] * w), py = (int) (p[1] * h), sz = (int) p[3];
            int a = (int) (0x50 * fade * (0.3f + 0.7f * p[1]));
            TrackerHud.rect(g, px, py, px + sz, py + sz, (a << 24) | 0x2BD67B);
        }

        // ---- logo ----
        float slide = (1 - fade) * (1 - fade);
        int wmW = Math.min(300, w - 40), wmH = Math.round(wmW * (float) WM_H / WM_W);
        int wmY = Math.max(12, h / 4 - wmH / 2) - Math.round(slide * 20);
        g.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, WORDMARK, (w - wmW) / 2, wmY, 0f, 0f, wmW, wmH, WM_W, WM_H, WM_W, WM_H);
        String update = AutoUpdater.banner();
        if (update != null) g.text(this.font, update, (w - this.font.width(update)) / 2, wmY + wmH + 8, 0xFF7CFFB4, false);
        else if (FunConfig.c.splash) {
            var pose = g.pose();
            pose.pushMatrix();
            pose.translate((w + wmW) / 2f - 10, wmY + wmH - 6);
            pose.rotate((float) Math.toRadians(-18));
            float sc = 1.0f + (float) Math.abs(Math.sin(System.currentTimeMillis() / 300.0)) * 0.1f;
            pose.scale(sc, sc);
            g.text(this.font, SPLASH, -this.font.width(SPLASH) / 2, -4, 0xFFFFFF55, true);
            pose.popMatrix();
        }

        // ---- buttons ----
        int bw = Math.min(200, w - 40), bh = 20, step = 25;
        int bx = (w - bw) / 2;
        int count = 4 + (modMenuPresent() ? 1 : 0);
        int y = Math.max(wmY + wmH + 26, h / 2 - (count * step) / 2 + 6) + Math.round(slide * 30);
        menuButton(g, "hypixel", bx, y, bw, bh, "Join Hypixel", true, mouseX, mouseY, dt, () -> ServerJoin.joinHypixel(this.minecraft, this));
        y += step;
        menuButton(g, "single", bx, y, bw, bh, "Singleplayer", false, mouseX, mouseY, dt, this::singleplayer);
        y += step;
        menuButton(g, "multi", bx, y, bw, bh, "Multiplayer", false, mouseX, mouseY, dt, this::multiplayer);
        y += step;
        menuButton(g, "melon", bx, y, bw, bh, "MelonClient", false, mouseX, mouseY, dt, () -> this.minecraft.gui.setScreen(new ClientSettingsScreen(this)));
        y += step;
        if (modMenuPresent()) {
            menuButton(g, "mods", bx, y, bw, bh, "Mods", false, mouseX, mouseY, dt, this::mods);
            y += step;
        }
        y += 10;
        // [globe] [ OPTIONS... ] [x], like a client launcher
        iconButton(g, "lang", bx, y, bh, "globe", "Language", mouseX, mouseY, dt, this::language);
        menuButton(g, "options", bx + bh + 4, y, bw - 2 * (bh + 4), bh, "Options...", false, mouseX, mouseY, dt, this::options);
        iconButton(g, "quit", bx + bw - bh, y, bh, "quit", "Quit game", mouseX, mouseY, dt, () -> this.minecraft.stop());
        y += step + 2;
        // small links below
        String a11y = "Accessibility", vanilla = "Vanilla menu";
        int lw = this.font.width(a11y) + 14 + this.font.width(vanilla);
        int lx = (w - lw) / 2;
        link(g, "a11y", lx, y, a11y, mouseX, mouseY, this::accessibility);
        g.text(this.font, "\u00B7", lx + this.font.width(a11y) + 5, y, 0xFF4A5258, false);
        link(g, "vanilla", lx + this.font.width(a11y) + 14, y, vanilla, mouseX, mouseY, this::vanilla);

        // ---- profile (top right) ----
        Matrix3x2fStack pose = g.pose();
        String name = this.minecraft.getUser().getName();
        int cw = this.font.width(name) + 42, cx = w - cw - 10, cy = 10;
        ClientSettingsScreen.fillRound(g, cx, cy, cx + cw, cy + 24, 6, 0x70101414);
        ClientSettingsScreen.outlineRound(g, cx, cy, cx + cw, cy + 24, 6, LINE);
        if (!drawFace(g, cx + 5, cy + 4, 16)) {
            String initial = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
            g.text(this.font, initial, cx + 10, cy + 8, 0xFF2BD67B, false);
        }
        g.text(this.font, name, cx + 26, cy + 5, 0xFFFFFFFF, false);
        pose.pushMatrix();
        pose.translate(cx + 26, cy + 15);
        pose.scale(0.75f, 0.75f);
        g.text(this.font, "Ready to play", 0, 0, 0xFF2BD67B, false);
        pose.popMatrix();

        // ---- bottom line ----
        String left = "MelonClient v" + RiftKingExtrasClient.version() + "  |  Minecraft " + gameVersion() + "  |  " + FabricLoader.getInstance().getAllMods().size() + " mods";
        g.text(this.font, left, 6, h - 12, 0xFF4F585E, false);
        String right = LocalTime.now().format(CLOCK) + "  |  Copyright Mojang AB. Do not distribute!";
        if (6 + this.font.width(left) + 16 > w - 6 - this.font.width(right)) right = LocalTime.now().format(CLOCK);
        g.text(this.font, right, w - 6 - this.font.width(right), h - 12, 0xFF4F585E, false);
    }

    private static final Identifier MELON_BG = Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "textures/gui/melon_bg.png");

    /**
     * Melon background: almost black with soft dark green smoke and a faint light behind the logo. It is one smooth,
     * finely dithered image, so there are no visible steps; it drifts very slowly.
     */
    static void melonBackground(GuiGraphicsExtractor g, int w, int h) {
        g.fill(0, 0, w, h, 0xFF07090A);
        double t = System.currentTimeMillis() / 1000.0;
        int over = Math.max(8, w / 40); // a little larger than the screen, so it can drift without showing an edge
        int dx = (int) Math.round(Math.sin(t * 0.05) * over * 0.8), dy = (int) Math.round(Math.cos(t * 0.04) * over * 0.5);
        try {
            g.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, MELON_BG, -over + dx, -over + dy, 0f, 0f,
                    w + 2 * over, h + 2 * over, 960, 540, 960, 540);
        } catch (RuntimeException ignored) {
        }
    }

    private void link(GuiGraphicsExtractor g, String key, int x, int y, String text, int mouseX, int mouseY, Runnable run) {
        int tw = this.font.width(text);
        boolean over = mouseX >= x && mouseX < x + tw && mouseY >= y - 2 && mouseY < y + 10;
        g.text(this.font, text, x, y, over ? 0xFF7CFFB4 : 0xFF6F787F, false);
        if (over) g.fill(x, y + 9, x + tw, y + 10, 0xFF7CFFB4);
        hits.add(new Hit(x, y - 2, tw, 12, run));
    }

    private Supplier<PlayerSkin> skin = null;
    private boolean faceBroken = false;

    /** Your skin face (with the hat layer); false if the skin is not available, then the initial is shown. */
    private boolean drawFace(GuiGraphicsExtractor g, int x, int y, int size) {
        if (faceBroken) return false;
        try {
            if (skin == null) skin = this.minecraft.getSkinManager().createLookup(this.minecraft.getGameProfile(), false);
            PlayerSkin current = skin.get();
            if (current == null) return false;
            Identifier texture = current.body().texturePath();
            g.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, texture, x, y, 8f, 8f, size, size, 8, 8, 64, 64);   // face
            g.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, texture, x, y, 40f, 8f, size, size, 8, 8, 64, 64);  // hat layer
            return true;
        } catch (RuntimeException | LinkageError e) {
            faceBroken = true;
            return false;
        }
    }

    private String gameVersion() {
        try {
            return this.minecraft.getLaunchedVersion();
        } catch (RuntimeException e) {
            return "";
        }
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            for (int i = hits.size() - 1; i >= 0; i--) {
                Hit h = hits.get(i);
                if (event.x() >= h.x() && event.x() < h.x() + h.w() && event.y() >= h.y() && event.y() < h.y() + h.h()) {
                    h.run().run();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    /** Called when a screen is about to be set up: the vanilla title screen is swapped before its first frame. */
    static void replace(Minecraft mc, Screen screen) {
        if (!MiscConfig.customTitleScreen || showVanillaOnce) return;
        if (screen instanceof TitleScreen && !(screen instanceof RkeTitleScreen)) mc.gui.setScreen(new RkeTitleScreen());
    }

    /** Replaces the vanilla title screen (called every tick, fallback). */
    static void tick(Minecraft mc) {
        if (!MiscConfig.customTitleScreen) return;
        if (mc.gui.screen() instanceof TitleScreen) {
            if (showVanillaOnce) return;
            mc.gui.setScreen(new RkeTitleScreen());
        } else if (!(mc.gui.screen() instanceof RkeTitleScreen) && mc.gui.screen() != null && showVanillaOnce
                && !(mc.gui.screen() instanceof TitleScreen)) {
            showVanillaOnce = false; // after leaving the vanilla menu, ours is used again
        }
    }
}
