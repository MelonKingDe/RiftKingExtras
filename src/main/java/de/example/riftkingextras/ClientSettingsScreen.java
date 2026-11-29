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
 * Open with /rke or the key (default: H).
 */
public class ClientSettingsScreen extends Screen {
    private static final int ACCENT = 0xFFB060FF;
    private static final int PANEL = 0xF00E0E14;
    private static final int CARD = 0xB0181820;
    private static final int OFF_TRACK = 0xFF3A3A44;
    private static final int BTN = 0xFF2A2533, BTN_HOVER = 0xFF3A3150, BTN_BORDER = 0xFF5B4B7A;
    private static final int SIDEBAR_W = 128;
    private static final String[] CATEGORIES = {"HUDs", "Inventory", "Tools", "Visuals"};
    private static final String[] CATEGORY_ICONS = {"COL", "STO", "CFT", "SKL"};

    private static int lastCategory = 0;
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
    private int viewTop, viewBottom;

    public ClientSettingsScreen(Screen parent) {
        super(Component.literal("RiftKingExtras"));
        this.parent = parent;
        buildModules();
    }

    // ------------------------------------------------------------------ the modules

    private static void saveAll() {
        RkeConfig.save();
        ScoreboardConfig.save();
        MusicConfig.save();
        RaceConfig.save();
    }

    private static int indexOf(int[] values, int value) {
        for (int i = 0; i < values.length; i++) if (values[i] == value) return i;
        return 0;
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
                openScreen("Tracked collections", "Collections...", CollectionsScreen::new),
                openScreen("Players to compare with", "Players...", TrackedPlayersScreen::new)));

        modules.add(new Module("timewarp", 0, "Minion Time Warp", "The 48 hour cooldown of the Enchanted Clock.",
                () -> RkeConfig.showTimewarp, v -> RkeConfig.showTimewarp = v).with(
                move(HudKind.TIMEWARP),
                new ActionOpt("Start the countdown by hand", "Start", TimewarpTracker::start),
                new ActionOpt("Clear the countdown", "Reset", TimewarpTracker::reset)));

        modules.add(new Module("social", 0, "Social XP", "Coop Social XP, the gain since start and the time played.",
                () -> RkeConfig.showSocial, v -> RkeConfig.showSocial = v).with(move(HudKind.SOCIAL)));

        modules.add(new Module("race", 0, "Collection Race", "You against a rival in one collection, with a goal date.",
                () -> RaceConfig.enabled, v -> {
            RaceConfig.enabled = v;
            if (v) CollectionApi.raceRefreshNow();
        }).with(
                move(HudKind.RACE),
                openScreen("Collection, rival and goal date", "Race settings...", RaceScreen::new),
                new ActionOpt("Ask Elite again", "Update now", CollectionApi::raceRefreshNow)));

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
                intCycle("Numbers", new int[]{0, 1, 2}, () -> ScoreboardConfig.numberFormat, v -> ScoreboardConfig.numberFormat = v,
                        v -> new String[]{"As on Hypixel", "Short", "Long"}[v]),
                intCycle("Text align", alignments, () -> ScoreboardConfig.textAlign, v -> ScoreboardConfig.textAlign = v, v -> alignNames[v]),
                move(HudKind.SCOREBOARD),
                new ActionOpt("Which lines, in which order", "Lines...", () -> this.minecraft.gui.setScreen(new ScoreboardLinesScreen(this, 0))),
                openScreen("Title, footer and accent color", "Texts...", ScoreboardTextScreen::new)));

        modules.add(new Module("invhud", 0, "Inventory HUD", "Health, mana, equipment, armor, inventory and hotbar.",
                () -> RkeConfig.invEnabled, v -> RkeConfig.invEnabled = v).with(
                toggle("Only on SkyBlock", () -> RkeConfig.invOnlySkyBlock, v -> RkeConfig.invOnlySkyBlock = v),
                toggle("Hide the vanilla hotbar", () -> RkeConfig.hideHotbar, v -> RkeConfig.hideHotbar = v),
                toggle("Hide hearts, xp bar, action bar", () -> RkeConfig.hideVanillaBars, v -> RkeConfig.hideVanillaBars = v),
                toggle("Rarity frames", () -> RkeConfig.rarityBorders, v -> RkeConfig.rarityBorders = v),
                toggle("Ability cooldown timers", () -> RkeConfig.abilityTimers, v -> RkeConfig.abilityTimers = v),
                move(HudKind.INVENTORY)));

        // ---- Inventory ----
        modules.add(new Module("invscreen", 1, "Inventory screen", "The inventory (key E) with equipment and menu buttons.",
                () -> RkeConfig.customInventory, v -> RkeConfig.customInventory = v));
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
        modules.add(new Module("mushroom", 2, "Mushroom helper", "Clicks once when the mushroom you look at turns red. A macro: it can get you banned on Hypixel.",
                () -> RkeConfig.mushroomEnabled, v -> RkeConfig.mushroomEnabled = v));
        modules.add(new Module("elite", 2, "Elite data", "Collections, rank, Social XP and the race are updated every 5 minutes.", null, null).with(
                new ActionOpt("Update everything now", "Sync now", CollectionApi::syncNow),
                new ActionOpt("Clear the session gain and all timers", "Reset session", CollectionTracker::resetSession)));

        // ---- Visuals ----
        int[] presets = {0xB060FF, 0x4D7CFF, 0x2DD4BF, 0x7BD88F, 0xE8C468, 0xE0524B, 0xFF7BC8, 0xFFFFFF};
        Module glow = new Module("glow", 3, "Glow border", "A glowing light that runs along the border of every panel.",
                () -> RkeConfig.glowEnabled, v -> RkeConfig.glowEnabled = v).with(
                toggle("Soft glow outside", () -> RkeConfig.glowOuter, v -> RkeConfig.glowOuter = v),
                intCycle("Speed", new int[]{10, 6, 3}, () -> RkeConfig.glowSeconds, v -> RkeConfig.glowSeconds = v,
                        v -> v >= 10 ? "Slow" : v >= 6 ? "Normal" : "Fast"),
                new SwatchOpt("Color", presets, GlowBorder::rgb, v -> RkeConfig.glowColor = String.format("#%06X", v)),
                openScreen("Any color as #RRGGBB", "Custom color...", GlowScreen::new));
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

    private Frame frame() {
        int pw = Math.min(this.width - 24, 620), ph = Math.min(this.height - 24, 380);
        return new Frame((this.width - pw) / 2, (this.height - ph) / 2, pw, ph);
    }

    @Override
    protected void init() {
        Frame f = frame();
        search = new EditBox(this.font, f.px() + f.pw() - 10 - 130, f.py() + 12, 130, 16, Component.literal("Search"));
        search.setMaxLength(24);
        search.setHint(Component.literal("Search modules..."));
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

    private static int lerpColor(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    private void hit(int x, int y, int w, int h, boolean scrolling, Runnable onClick) {
        hits.add(new Hit(x, y, w, h, scrolling, onClick));
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void drawSwitch(GuiGraphicsExtractor g, int x, int y, float t) {
        TrackerHud.rrect(g, x, y, x + 24, y + 12, lerpColor(OFF_TRACK, ACCENT, t));
        int knob = x + 2 + Math.round(t * 12);
        TrackerHud.rrect(g, knob, y + 2, knob + 8, y + 10, 0xFFFFFFFF);
    }

    private void drawButton(GuiGraphicsExtractor g, int x, int y, int w, int h, String text, boolean hover) {
        TrackerHud.rrect(g, x, y, x + w, y + h, hover ? BTN_HOVER : BTN);
        TrackerHud.border(g, x, y, x + w, y + h, hover ? ACCENT : BTN_BORDER);
        g.text(this.font, text, x + (w - this.font.width(text)) / 2, y + (h - 8) / 2 + 1, hover ? 0xFFFFFFFF : 0xFFD9C8FF, false);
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
            if (q.isEmpty() ? m.category == category : (m.name + " " + m.description).toLowerCase(Locale.ROOT).contains(q)) out.add(m);
        }
        return out;
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractBackground(g, mouseX, mouseY, delta);
        long now = System.nanoTime();
        dt = lastFrame == 0 ? 0 : Math.min(0.25f, (now - lastFrame) / 1_000_000_000f);
        lastFrame = now;
        hits.clear();
        lastSearch = search == null ? lastSearch : search.getValue();

        Frame f = frame();
        TrackerHud.rrect(g, f.px(), f.py(), f.px() + f.pw(), f.py() + f.ph(), PANEL);
        TrackerHud.border(g, f.px(), f.py(), f.px() + f.pw(), f.py() + f.ph(), 0x55FFFFFF);
        GlowBorder.decorate(g, f.px(), f.py(), f.pw(), f.ph(), "settings");

        drawSidebar(g, f, mouseX, mouseY);
        if (search != null) {
            search.visible = open == null;
            search.active = open == null;
        }
        if (open == null) drawGrid(g, f, mouseX, mouseY);
        else drawDetail(g, f, mouseX, mouseY);
    }

    private void drawSidebar(GuiGraphicsExtractor g, Frame f, int mouseX, int mouseY) {
        int x = f.px(), y = f.py();
        TrackerHud.rect(g, x + SIDEBAR_W, y + 8, x + SIDEBAR_W + 1, y + f.ph() - 8, 0x22FFFFFF);

        Logo.draw(g, x + SIDEBAR_W / 2, y + 8, 32);
        String version = "v" + RiftKingExtrasClient.version();
        g.text(this.font, version, x + (SIDEBAR_W - this.font.width(version)) / 2, y + 44, TrackerHud.MUTED, false);

        for (int i = 0; i < CATEGORIES.length; i++) {
            int cy = y + 62 + i * 24;
            boolean selected = open == null && (search == null || search.getValue().isBlank()) ? i == category : i == category && open != null;
            boolean hover = inside(mouseX, mouseY, x + 6, cy, SIDEBAR_W - 12, 20);
            float t = animate("cat" + i, i == category ? 1f : hover ? 0.4f : 0f);
            if (t > 0) TrackerHud.rrect(g, x + 6, cy, x + SIDEBAR_W - 6, cy + 20, TrackerHud.withAlpha(ACCENT, (int) (0x38 * t)));
            if (i == category) TrackerHud.rect(g, x + 6, cy + 2, x + 9, cy + 18, ACCENT);
            ButtonIcons.draw(g, CATEGORY_ICONS[i], x + 15, cy + 5, i == category ? 0xFFFFFFFF : 0xFFC9B4F0);
            g.text(this.font, CATEGORIES[i], x + 32, cy + 6, i == category ? 0xFFFFFFFF : 0xFFC9B4F0, false);
            final int index = i;
            hit(x + 6, cy, SIDEBAR_W - 12, 20, false, () -> {
                category = index;
                lastCategory = index;
                open = null;
                scroll = 0;
                if (search != null) search.setValue("");
            });
        }

        int by = y + f.ph() - 26;
        boolean hover = inside(mouseX, mouseY, x + 10, by, SIDEBAR_W - 20, 16);
        drawButton(g, x + 10, by, SIDEBAR_W - 20, 16, "Done", hover);
        hit(x + 10, by, SIDEBAR_W - 20, 16, false, this::onClose);
    }

    private void beginContent(GuiGraphicsExtractor g, Frame f) {
        viewTop = f.py() + 44;
        viewBottom = f.py() + f.ph() - 10;
        g.enableScissor(f.px() + SIDEBAR_W + 4, viewTop, f.px() + f.pw() - 4, viewBottom);
    }

    private void drawGrid(GuiGraphicsExtractor g, Frame f, int mouseX, int mouseY) {
        int cx0 = f.px() + SIDEBAR_W + 12, cx1 = f.px() + f.pw() - 12;
        boolean searching = search != null && !search.getValue().isBlank();
        String title = searching ? "Search" : CATEGORIES[category];
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(cx0, f.py() + 13);
        pose.scale(1.4f, 1.4f);
        g.text(this.font, title, 0, 0, 0xFFFFFFFF, true);
        pose.popMatrix();

        List<Module> list = visibleModules();
        int cols = Math.max(1, Math.min(3, (cx1 - cx0 + 8) / 172));
        int cardW = (cx1 - cx0 - (cols - 1) * 8) / cols, cardH = 60;
        int rows = (list.size() + cols - 1) / cols;
        contentHeight = rows * (cardH + 8);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, contentHeight - (f.py() + f.ph() - 10 - (f.py() + 44)))));

        beginContent(g, f);
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int x = cx0 + (i % cols) * (cardW + 8);
            int y = viewTop - Math.round(scroll) + (i / cols) * (cardH + 8);
            if (y + cardH < viewTop || y > viewBottom) continue;

            boolean hover = inside(mouseX, mouseY, x, y, cardW, cardH) && mouseY >= viewTop && mouseY < viewBottom;
            float lift = animate("card" + m.id, hover ? 1f : 0f);
            TrackerHud.rrect(g, x, y, x + cardW, y + cardH, CARD);
            TrackerHud.border(g, x, y, x + cardW, y + cardH, lerpColor(0xFF2A2A33, ACCENT, lift));

            g.text(this.font, ellipsize(m.name, cardW - 50), x + 8, y + 8, 0xFFFFFFFF, true);
            List<String> lines = wrap(m.description, cardW - 16);
            for (int l = 0; l < lines.size(); l++) g.text(this.font, lines.get(l), x + 8, y + 22 + l * 10, TrackerHud.MUTED, false);

            if (m.enabled != null) {
                float t = animate("sw" + m.id, m.enabled.getAsBoolean() ? 1f : 0f);
                drawSwitch(g, x + cardW - 8 - 24, y + 7, t);
                hit(x + cardW - 8 - 24, y + 5, 24, 16, true, () -> {
                    m.setEnabled.accept(!m.enabled.getAsBoolean());
                    saveAll();
                });
            }
            if (!m.options.isEmpty()) {
                boolean hoverBtn = inside(mouseX, mouseY, x + 8, y + cardH - 17, 56, 12) && mouseY >= viewTop && mouseY < viewBottom;
                drawButton(g, x + 8, y + cardH - 17, 56, 12, "Settings", hoverBtn);
            }
            hit(x, y, cardW, cardH, true, () -> {
                if (!m.options.isEmpty()) {
                    open = m;
                    scroll = 0;
                }
            });
        }
        g.disableScissor();
        if (list.isEmpty()) {
            g.text(this.font, "Nothing found.", cx0, viewTop + 6, TrackerHud.MUTED, false);
        }
        drawScrollbar(g, f);
    }

    private void drawScrollbar(GuiGraphicsExtractor g, Frame f) {
        int viewH = viewBottom - viewTop;
        if (contentHeight <= viewH) return;
        int x = f.px() + f.pw() - 7;
        TrackerHud.rrect(g, x, viewTop, x + 3, viewBottom, 0x22FFFFFF);
        int thumb = Math.max(14, Math.round(viewH * (viewH / contentHeight)));
        int ty = viewTop + Math.round((viewH - thumb) * (scroll / (contentHeight - viewH)));
        TrackerHud.rrect(g, x, ty, x + 3, ty + thumb, 0xAAC9B4F0);
    }

    private void drawDetail(GuiGraphicsExtractor g, Frame f, int mouseX, int mouseY) {
        int cx0 = f.px() + SIDEBAR_W + 12, cx1 = f.px() + f.pw() - 12;

        // back button and title
        boolean hoverBack = inside(mouseX, mouseY, cx0, f.py() + 12, 44, 16);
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
            TrackerHud.rrect(g, cx0, y, cx1, y + rowH - 3, CARD);
            g.text(this.font, ellipsize(opt.label, (cx1 - cx0) / 2 - 8), cx0 + 8, y + 7, 0xFFFFFFFF, false);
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
            boolean hover = inside(mouseX, mouseY, x, y + 2, w, 16) && visible;
            TrackerHud.rrect(g, x, y + 2, x + w, y + 18, hover ? BTN_HOVER : BTN);
            TrackerHud.border(g, x, y + 2, x + w, y + 18, hover ? ACCENT : BTN_BORDER);
            g.text(this.font, "<", x + 5, y + 6, 0xFFC9B4F0, false);
            g.text(this.font, ">", x + w - 5 - this.font.width(">"), y + 6, 0xFFC9B4F0, false);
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
            drawButton(g, x, y + 2, w, 16, a.button, inside(mouseX, mouseY, x, y + 2, w, 16) && visible);
            hit(x, y + 2, w, 16, true, a.run);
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
        if (super.mouseClicked(event, doubleClick)) return true; // the search box
        if (event.button() != 0) return false;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (!inside(event.x(), event.y(), h.x(), h.y(), h.w(), h.h())) continue;
            if (h.scrolling() && (event.y() < viewTop || event.y() >= viewBottom)) continue;
            h.onClick().run();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        Frame f = frame();
        int viewH = f.py() + f.ph() - 10 - (f.py() + 44);
        if (inside(mouseX, mouseY, f.px() + SIDEBAR_W, f.py(), f.pw() - SIDEBAR_W, f.ph())) {
            scroll = (float) Math.max(0, Math.min(Math.max(0, contentHeight - viewH), scroll - scrollY * 20));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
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
        this.minecraft.gui.setScreen(this.parent);
    }
}
