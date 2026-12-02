package de.example.riftkingextras;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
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
 * The main menu in the style of an own client: the panorama behind a dark veil with drifting purple particles, a
 * sidebar with the logo and big menu buttons (Join Hypixel first), a profile card and a status bar. The other screens
 * (worlds, servers, options, language ...) are opened by class name, so a moved class in a version cannot break the build.
 */
public class RkeTitleScreen extends Screen {
    private static final int ACCENT = 0xFFB060FF;
    private static final int PANEL = 0xD00E0E14;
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
        super(Component.literal("RiftKingExtras"));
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

    private static int mix(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        int al = Math.round(((a >>> 24) & 255) * (1 - t) + ((b >>> 24) & 255) * t);
        return (al << 24) | (r << 16) | (g << 8) | bl;
    }

    /** A big menu button with an icon, a label and a sliding accent bar. */
    private void menuButton(GuiGraphicsExtractor g, String key, int x, int y, int w, int h, String icon, String label,
                            boolean primary, int mouseX, int mouseY, float dt, Runnable run) {
        boolean over = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
        float t = animate(key, over, dt);
        int bg = primary ? mix(0xC05A2D8C, 0xE07A3DB8, t) : mix(0x80181820, 0xC02A2533, t);
        TrackerHud.rrect(g, x, y, x + w, y + h, bg);
        TrackerHud.border(g, x, y, x + w, y + h, primary ? mix(0xFF8F5AD0, 0xFFD9C8FF, t) : mix(0x33FFFFFF, ACCENT, t));
        int bar = Math.round(3 + t * 3);
        TrackerHud.rect(g, x, y + 3, x + bar, y + h - 3, primary ? 0xFFFFFFFF : mix(0x00B060FF, ACCENT, Math.max(0.3f, t)));
        int slide = Math.round(t * 4);
        if (icon != null) ButtonIcons.draw(g, icon, x + 12 + slide, y + (h - 10) / 2, primary || over ? 0xFFFFFFFF : 0xFFC9B4F0);
        g.text(this.font, label, x + (icon != null ? 28 : 12) + slide, y + (h - 8) / 2, primary || over ? 0xFFFFFFFF : 0xFFE6E6EE, true);
        hits.add(new Hit(x, y, w, h, run));
    }

    /** A small square icon button with a text tooltip. */
    private void smallButton(GuiGraphicsExtractor g, String key, int x, int y, String text, String tip,
                             int mouseX, int mouseY, float dt, Runnable run) {
        int w = Math.max(20, this.font.width(text) + 10);
        boolean over = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + 18;
        float t = animate(key, over, dt);
        TrackerHud.rrect(g, x, y, x + w, y + 18, mix(0x80181820, 0xC02A2533, t));
        TrackerHud.border(g, x, y, x + w, y + 18, mix(0x33FFFFFF, ACCENT, t));
        g.text(this.font, text, x + (w - this.font.width(text)) / 2, y + 5, over ? 0xFFFFFFFF : 0xFFC9B4F0, false);
        if (over && tip != null) {
            int tw = this.font.width(tip) + 8;
            TrackerHud.rrect(g, x, y - 14, x + tw, y - 2, 0xE00E0E14);
            g.text(this.font, tip, x + 4, y - 12, 0xFFFFFFFF, false);
        }
        hits.add(new Hit(x, y, w, 18, run));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        boolean wallpaper = MiscConfig.riftWallpaper;
        if (wallpaper) {
            try {
                RiftWallpaper.draw(g, this.width, this.height);
            } catch (RuntimeException e) {
                super.extractBackground(g, mouseX, mouseY, delta);
            }
        } else {
            super.extractBackground(g, mouseX, mouseY, delta); // the panorama
        }
        long now = System.nanoTime();
        float dt = lastFrame == 0 ? 0 : Math.min(0.1f, (now - lastFrame) / 1_000_000_000f);
        lastFrame = now;
        hits.clear();
        int w = this.width, h = this.height;
        float fade = Math.min(1f, (System.currentTimeMillis() - opened) / 600f);

        // dark veil, stronger on the left where the menu is: a smooth gradient in thin strips (no visible steps)
        for (int x = 0; x < w; x += 2) {
            float t = (float) x / Math.max(1, w);
            t = t * t * (3f - 2f * t); // ease, so the change is soft over the whole width
            int alpha;
            if (wallpaper) {
                // the live wallpaper stays bright: only the menu side gets dark
                float k = Math.min(1f, (float) x / Math.max(1, w * 0.42f));
                alpha = (int) (0xF0 * (1f - k * k * (3f - 2f * k)) * fade);
                if (alpha <= 0) continue;
            } else {
                alpha = Math.max(0x40, (int) ((0xEE - t * (0xEE - 0xA8)) * fade));
            }
            TrackerHud.rect(g, x, 0, Math.min(w, x + 2), h, alpha << 24 | 0x08080D);
        }

        // drifting particles
        for (float[] p : particles) {
            p[1] -= p[2] * dt;
            if (p[1] < -0.02f) {
                p[1] = 1.02f;
                p[0] = (float) Math.random();
            }
            int px = (int) (p[0] * w), py = (int) (p[1] * h), s = (int) p[3];
            int a = (int) (0x90 * fade * (0.4f + 0.6f * p[1]));
            TrackerHud.rect(g, px, py, px + s, py + s, (a << 24) | 0xB060FF);
        }

        // ---- sidebar ----
        int sideW = Math.min(230, Math.max(180, w / 3));
        int sx = (int) (-sideW * (1 - fade) * (1 - fade));
        TrackerHud.rect(g, sx, 0, sx + sideW, h, (int) (0xB0 * fade) << 24 | 0x0E0E14);
        TrackerHud.rect(g, sx + sideW - 1, 0, sx + sideW, h, TrackerHud.withAlpha(ACCENT, (int) (0x99 * fade)));
        GlowBorder.decorate(g, sx - 4, -4, sideW + 4, h + 8, "settings");

        int y = Math.max(14, h / 2 - 150);
        y = Logo.draw(g, sx + sideW / 2, y, 72) + 8; // the logo already says RiftKing Extras
        Matrix3x2fStack pose = g.pose();
        String sub = "RiftKingExtras v" + RiftKingExtrasClient.version();
        g.text(this.font, sub, sx + (sideW - this.font.width(sub)) / 2, y, TrackerHud.MUTED, false);
        String update = AutoUpdater.banner();
        if (update != null) {
            y += 11;
            g.text(this.font, update, sx + (sideW - this.font.width(update)) / 2, y, 0xFFC890FF, false);
        }
        y += 18;

        int bx = sx + 14, bwid = sideW - 28, bh = 24, step = 28;
        menuButton(g, "hypixel", bx, y, bwid, bh, "WRP", "Join Hypixel", true, mouseX, mouseY, dt,
                () -> ServerJoin.joinHypixel(this.minecraft, this));
        y += step + 4;
        menuButton(g, "single", bx, y, bwid, bh, "SKL", "Singleplayer", false, mouseX, mouseY, dt, this::singleplayer);
        y += step;
        menuButton(g, "multi", bx, y, bwid, bh, "STO", "Multiplayer", false, mouseX, mouseY, dt, this::multiplayer);
        y += step;
        menuButton(g, "options", bx, y, bwid, bh, "CFT", "Options", false, mouseX, mouseY, dt, this::options);
        y += step;
        menuButton(g, "rke", bx, y, bwid, bh, "COL", "RiftKingExtras", false, mouseX, mouseY, dt,
                () -> this.minecraft.gui.setScreen(new ClientSettingsScreen(this)));
        y += step;
        if (modMenuPresent()) {
            menuButton(g, "mods", bx, y, bwid, bh, "PET", "Mods", false, mouseX, mouseY, dt, this::mods);
            y += step;
        }
        menuButton(g, "quit", bx, y, bwid, bh, null, "Quit Game", false, mouseX, mouseY, dt, () -> this.minecraft.stop());
        y += step + 6;

        int smallX = bx;
        smallButton(g, "lang", smallX, y, "Aa", "Language", mouseX, mouseY, dt, this::language);
        smallX += 26;
        smallButton(g, "access", smallX, y, "A11y", "Accessibility", mouseX, mouseY, dt, this::accessibility);
        smallX += this.font.width("A11y") + 16;
        smallButton(g, "vanilla", smallX, y, "Vanilla menu", null, mouseX, mouseY, dt, this::vanilla);

        // ---- profile card (top right) ----
        String name = this.minecraft.getUser().getName();
        int cw = Math.max(150, this.font.width(name) + 70), cx = w - cw - 12, cy = 12;
        TrackerHud.rrect(g, cx, cy, cx + cw, cy + 40, PANEL);
        TrackerHud.border(g, cx, cy, cx + cw, cy + 40, 0x55FFFFFF);
        TrackerHud.rrect(g, cx + 7, cy + 7, cx + 33, cy + 33, ACCENT);
        if (!drawFace(g, cx + 8, cy + 8, 24)) {
            String initial = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
            pose.pushMatrix();
            pose.translate(cx + 20 - this.font.width(initial), cy + 12);
            pose.scale(2f, 2f);
            g.text(this.font, initial, 0, 0, 0xFFFFFFFF, true);
            pose.popMatrix();
        }
        g.text(this.font, name, cx + 40, cy + 10, 0xFFFFFFFF, true);
        g.text(this.font, "Ready to play", cx + 40, cy + 23, TrackerHud.GREEN, false);

        // ---- status bar (bottom) ----
        int barY = h - 16;
        TrackerHud.rect(g, sx + sideW, barY, w, h, 0xA00E0E14);
        String left = "Minecraft " + gameVersion() + "  |  " + FabricLoader.getInstance().getAllMods().size() + " mods loaded";
        g.text(this.font, left, sx + sideW + 8, barY + 4, TrackerHud.MUTED, false);
        String right = LocalTime.now().format(CLOCK) + "  |  Copyright Mojang AB. Do not distribute!";
        if (sx + sideW + 8 + this.font.width(left) + 16 > w - 8 - this.font.width(right)) right = LocalTime.now().format(CLOCK);
        g.text(this.font, right, w - 8 - this.font.width(right), barY + 4, TrackerHud.MUTED, false);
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
            g.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 8f, 8f, size, size, 8, 8, 64, 64);   // face
            g.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 40f, 8f, size, size, 8, 8, 64, 64);  // hat layer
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
