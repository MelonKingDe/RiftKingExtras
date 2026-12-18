package de.example.riftkingextras;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Small fixes: keep the cursor through brief inventory closures, hide the recipe book / shortbow cooldowns / status
 * effects / menu buttons, hide dead entities, glitch mobs and bugged nameplates, no crop rotation, a death sound, a
 * centered crosshair and the "Join Hypixel" button on the title screen.
 */
public final class MiscFeatures {
    private MiscFeatures() {}

    static void init() {
        // the custom main menu replaces the vanilla one before it is drawn even once
        ScreenEvents.BEFORE_INIT.register((client, screen, width, height) -> {
            try {
                RkeTitleScreen.replace(client, screen);
                // login problems keep the vanilla screen: launchers like NoRisk put their "renew session" button there
                if (MiscConfig.rkeDisconnect && screen instanceof net.minecraft.client.gui.screens.DisconnectedScreen d && !AutoRejoin.authProblem(d)) {
                    client.gui.setScreen(new RkeDisconnectScreen(d));
                }
            } catch (RuntimeException ignored) {
                // the tick check is the fallback
            }
        });
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            try {
                afterInit(client, screen);
            } catch (RuntimeException ignored) {
                // never break a screen
            }
        });
    }

    static void tick(Minecraft mc) {
        tickCursor(mc);
        tickEntities(mc);
        tickCrops(mc);
    }

    // ------------------------------------------------------------------ screens: cursor, buttons, Join Hypixel

    private static double cursorX, cursorY;
    private static long containerSeenMs = 0, containerClosedMs = 0;
    private static boolean containerOpen = false;
    private static ClientLevel cursorLevel = null;

    private static void tickCursor(Minecraft mc) {
        boolean open = mc.gui.screen() instanceof AbstractContainerScreen<?>;
        if (open) {
            double[] pos = de.example.riftkingextras.compat.Input.cursor();
            if (pos != null) {
                cursorX = pos[0];
                cursorY = pos[1];
            }
            containerSeenMs = System.currentTimeMillis();
            cursorLevel = mc.level;
        } else if (containerOpen) {
            containerClosedMs = System.currentTimeMillis();
        }
        containerOpen = open;
    }

    private static void afterInit(Minecraft mc, Screen screen) {
        // a menu opens again shortly after one closed: put the mouse back where it was
        if (MiscConfig.keepCursor && screen instanceof AbstractContainerScreen<?> && !containerOpen && containerSeenMs > 0
                && System.currentTimeMillis() - containerClosedMs <= MiscConfig.cursorSeconds * 1000L
                && mc.level == cursorLevel && mc.isWindowActive()) {
            de.example.riftkingextras.compat.Input.setCursor(cursorX, cursorY);
            setMouseField(mc, "xpos", cursorX);
            setMouseField(mc, "ypos", cursorY);
            containerOpen = true; // only once
        }

        if (screen instanceof TitleScreen || screen instanceof PauseScreen) {
            List<AbstractWidget> buttons = Screens.getWidgets(screen);
            boolean seenNew = false, hidAny = false;
            for (AbstractWidget w : new ArrayList<>(buttons)) {
                String name = w.getMessage().getString().trim();
                if (name.isEmpty() || name.length() > 40) continue;
                if (!MiscConfig.seenButtons.contains(name) && MiscConfig.seenButtons.size() < 80) {
                    MiscConfig.seenButtons.add(name);
                    seenNew = true;
                }
                if (MiscConfig.hideButtons && MiscConfig.hiddenButtons.contains(name)) {
                    w.setVisible(false);
                    w.active = false;
                    hidAny = true;
                }
            }
            if (seenNew) MiscConfig.save();
            if (hidAny) relayout(buttons);
        }

        if (screen instanceof TitleScreen && MiscConfig.joinHypixelButton) addJoinHypixel(mc, screen);
    }

    /**
     * After buttons were hidden: rows without a visible button are taken out and the rest moves up together (the
     * spacing between the rows stays as it was), a half button that is now alone in its row gets the full width, and
     * the whole block is centered again where the old one was.
     */
    private static void relayout(List<AbstractWidget> all) {
        try {
            // the menu column: the normal (half and full width) buttons
            List<AbstractWidget> column = new ArrayList<>();
            for (AbstractWidget w : all) if (w.getWidth() >= 90 && w.getHeight() >= 16) column.add(w);
            if (column.isEmpty()) return;

            List<Integer> rows = new ArrayList<>();
            for (AbstractWidget w : column) if (!rows.contains(w.getY())) rows.add(w.getY());
            rows.sort(Integer::compare);

            int rowH = 20;
            for (AbstractWidget w : column) rowH = Math.max(rowH, w.getHeight());
            int top = rows.get(0), bottom = rows.get(rows.size() - 1) + rowH;

            // new y for every row that still has a visible button
            java.util.Map<Integer, Integer> newY = new java.util.HashMap<>();
            Integer prevOld = null, prevNew = null;
            for (int y : rows) {
                boolean alive = false;
                for (AbstractWidget w : column) if (w.getY() == y && w.isVisible()) alive = true;
                if (alive) {
                    int ny = prevNew == null ? top : prevNew + (y - prevOld);
                    newY.put(y, ny);
                    prevNew = ny;
                }
                prevOld = y; // the gap is taken from the row directly above in the old menu
            }
            if (newY.isEmpty()) return;
            int newBottom = prevNew + rowH;
            int shift = ((bottom - top) - (newBottom - top)) / 2; // center the smaller block where the old one was

            // a half button alone in its row: full width
            for (int y : newY.keySet()) {
                List<AbstractWidget> inRow = new ArrayList<>();
                for (AbstractWidget w : column) if (w.getY() == y) inRow.add(w);
                List<AbstractWidget> shown = new ArrayList<>();
                for (AbstractWidget w : inRow) if (w.isVisible()) shown.add(w);
                if (inRow.size() >= 2 && shown.size() == 1) {
                    int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
                    for (AbstractWidget w : inRow) { minX = Math.min(minX, w.getX()); maxX = Math.max(maxX, w.getX() + w.getWidth()); }
                    AbstractWidget only = shown.get(0);
                    only.setX(minX);
                    only.setWidth(maxX - minX);
                }
            }

            // move everything: column buttons by their row, small widgets (icons beside a row) with the row they sit in
            List<AbstractWidget> orphans = new ArrayList<>();
            for (AbstractWidget w : all) {
                int center = w.getY() + w.getHeight() / 2;
                Integer row = null;
                for (int y : rows) if (center >= y && center < y + rowH) row = y;
                boolean small = !column.contains(w);
                if (row == null || newY.get(row) == null) {
                    // not in a row, or its row is gone: small icons go beside the Options button (below)
                    if (small && w.isVisible()) orphans.add(w);
                    continue;
                }
                w.setY(w.getY() - row + newY.get(row) + shift);
            }

            if (!orphans.isEmpty()) {
                // the row of the Options button, else the first row that stays
                int anchorRow = newY.keySet().stream().min(Integer::compare).orElse(rows.get(0));
                for (AbstractWidget w : column) {
                    if (w.isVisible() && w.getMessage().getString().trim().toLowerCase().startsWith("options")) anchorRow = w.getY();
                }
                int ay = newY.get(anchorRow) + shift;
                // right of everything already in that row
                int x = Integer.MIN_VALUE;
                for (AbstractWidget w : all) {
                    if (!w.isVisible() || orphans.contains(w)) continue;
                    int c = w.getY() + w.getHeight() / 2;
                    if (c >= ay && c < ay + rowH) x = Math.max(x, w.getX() + w.getWidth());
                }
                x += 4;
                for (AbstractWidget w : orphans) {
                    w.setX(x);
                    w.setY(ay + (rowH - w.getHeight()) / 2);
                    x += w.getWidth() + 4;
                }
            }
        } catch (RuntimeException ignored) {
            // keep the vanilla layout
        }
    }

    private static void setMouseField(Minecraft mc, String name, double value) {
        try {
            Field f = mc.mouseHandler.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.setDouble(mc.mouseHandler, value);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // the next mouse move fixes it
        }
    }

    /** Makes the Multiplayer button half as wide and puts "Join Hypixel" beside it. */
    private static void addJoinHypixel(Minecraft mc, Screen screen) {
        List<AbstractWidget> buttons = Screens.getWidgets(screen);
        AbstractWidget multiplayer = null;
        for (AbstractWidget w : buttons) {
            if (w.getMessage().getString().trim().equalsIgnoreCase("Multiplayer")) multiplayer = w;
        }
        Button join;
        if (multiplayer != null && multiplayer.isVisible()) {
            int total = multiplayer.getWidth();
            int half = (total - 4) / 2;
            multiplayer.setWidth(half);
            join = Button.builder(Component.literal("Join Hypixel"), b -> ServerJoin.joinHypixel(mc, screen))
                    .bounds(multiplayer.getX() + half + 4, multiplayer.getY(), total - half - 4, multiplayer.getHeight()).build();
        } else {
            join = Button.builder(Component.literal("Join Hypixel"), b -> ServerJoin.joinHypixel(mc, screen))
                    .bounds(screen.width / 2 - 100, 4, 200, 20).build();
        }
        buttons.add(join);
    }

    // ------------------------------------------------------------------ items: shortbow cooldown

    public static boolean hideCooldown(ItemStack stack) {
        if (!MiscConfig.hideShortbowCooldown || !SkyBlockState.onSkyBlock || !stack.is(Items.BOW)) return false;
        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore == null) return false;
        for (Component line : lore.lines()) if (line.getString().contains("Shortbow: Instantly shoots")) return true;
        return false;
    }

    public static boolean hideRecipeBook() {
        return MiscConfig.hideRecipeBook && SkyBlockState.onSkyBlock;
    }

    // ------------------------------------------------------------------ entities

    private static volatile Set<Integer> hiddenIds = Set.of();
    private static int entityTicks = 0;

    /** Asked for every entity before it is drawn. */
    public static boolean hideEntity(Entity entity) {
        if (MiscConfig.hideDeadEntities && entity instanceof LivingEntity living && !(entity instanceof ArmorStand)
                && living.isDeadOrDying()) {
            return true;
        }
        Set<Integer> ids = hiddenIds;
        return !ids.isEmpty() && ids.contains(entity.getId());
    }

    private static boolean isNameplate(Entity e) {
        return e instanceof ArmorStand stand && stand.isInvisible() && stand.isCustomNameVisible() && stand.getCustomName() != null;
    }

    private static boolean looksLikeMobName(String name) {
        return name.contains("❤") || name.contains("[Lv") || name.contains("☠");
    }

    /** Every 5 ticks: which nameplates and player models to hide. */
    private static void tickEntities(Minecraft mc) {
        if (++entityTicks % 5 != 0) return;
        boolean any = MiscConfig.hideDeadEntities || MiscConfig.hideGlitchMobs || MiscConfig.hideBuggedNameplates;
        if (!any || mc.level == null || mc.player == null || !SkyBlockState.onSkyBlock) {
            if (!hiddenIds.isEmpty()) hiddenIds = Set.of();
            return;
        }
        Set<Integer> hide = new HashSet<>();
        try {
            for (Entity e : mc.level.entitiesForRendering()) {
                if (e.distanceToSqr(mc.player) > 64 * 64) continue;
                if (isNameplate(e)) {
                    String name = e.getCustomName().getString();
                    if (!looksLikeMobName(name)) continue;
                    // the mob under the nameplate
                    AABB below = new AABB(e.getX() - 1.2, e.getY() - 3.5, e.getZ() - 1.2, e.getX() + 1.2, e.getY() + 0.5, e.getZ() + 1.2);
                    List<Entity> mobs = mc.level.getEntities(e, below, o -> o instanceof LivingEntity && !(o instanceof ArmorStand));
                    boolean alive = false, dying = false;
                    for (Entity o : mobs) {
                        if (((LivingEntity) o).isDeadOrDying()) dying = true;
                        else alive = true;
                    }
                    if (MiscConfig.hideDeadEntities && dying && !alive) hide.add(e.getId());
                    if (MiscConfig.hideBuggedNameplates && mobs.isEmpty()) hide.add(e.getId());
                } else if (MiscConfig.hideGlitchMobs && e instanceof Player p && p != mc.player && p.getUUID().version() == 2
                        && mc.getConnection() != null && mc.getConnection().getPlayerInfo(p.getUUID()) == null && p.getVehicle() == null) {
                    // a player model of a mob (not a real player) with no nameplate above it: left behind by Hypixel
                    AABB above = new AABB(p.getX() - 1.2, p.getY(), p.getZ() - 1.2, p.getX() + 1.2, p.getY() + 3.5, p.getZ() + 1.2);
                    List<Entity> plates = mc.level.getEntities(p, above, MiscFeatures::isNameplate);
                    if (plates.isEmpty()) hide.add(p.getId());
                }
            }
        } catch (RuntimeException ignored) {
            // keep the last result
            return;
        }
        hiddenIds = hide;
    }

    // ------------------------------------------------------------------ crops

    private static volatile boolean cropsActive = false;
    private static int cropTicks = 0;

    private static boolean cropsShouldBeActive() {
        if (!MiscConfig.noCropRotation) return false;
        return MiscConfig.cropLocation == 1 || SkyBlockState.inGarden;
    }

    private static void tickCrops(Minecraft mc) {
        if (++cropTicks % 20 != 0) return;
        boolean should = cropsShouldBeActive();
        if (should == cropsActive) return;
        cropsActive = should;
        reloadChunks(mc);
    }

    /** Rebuilds the chunk models (the method is found by name). */
    private static void reloadChunks(Minecraft mc) {
        if (mc.level == null) return;
        try {
            Method m = mc.levelRenderer.getClass().getMethod("allChanged");
            m.invoke(mc.levelRenderer);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // the change shows after the chunks are loaded again (F3 + A)
        }
    }

    public static long cropSeed(BlockState state, long seed) {
        return cropsActive && state.hasOffsetFunction() ? 0L : seed;
    }

    public static Vec3 cropOffset(BlockState state, Vec3 offset) {
        return cropsActive && state.hasOffsetFunction() ? Vec3.ZERO : offset;
    }

    // ------------------------------------------------------------------ death sound

    static void onChat(String text) {
        if (!MiscConfig.deathSound || !SkyBlockState.onSkyBlock) return;
        String t = text.trim();
        if (!t.startsWith("☠ You") && !t.startsWith("☠  You")) return;
        playDeathSound(Minecraft.getInstance());
    }

    static void playDeathSound(Minecraft mc) {
        SoundEvent sound = switch (MiscConfig.deathSoundType) {
            case 1 -> SoundEvents.WITHER_DEATH;
            case 2 -> SoundEvents.GHAST_SCREAM;
            case 3 -> SoundEvents.BLAZE_DEATH;
            default -> SoundEvents.ANVIL_LAND;
        };
        float volume = MiscConfig.deathVolume / 100f;
        if (volume <= 0) return;
        mc.execute(() -> {
            try {
                mc.getSoundManager().play(de.example.riftkingextras.compat.Sounds.forUI(sound, 1.0f, volume));
            } catch (RuntimeException ignored) {
                // no sound then
            }
        });
    }

    // ------------------------------------------------------------------ crosshair

    /** How far the crosshair has to move so it sits in the exact middle of the window. */
    public static float[] crosshairOffset(int vanillaX, int vanillaY, int w, int h) {
        if (!MiscConfig.centeredCrosshair) return new float[]{0, 0};
        Minecraft mc = Minecraft.getInstance();
        double scale = mc.getWindow().getGuiScale();
        float x = (float) (mc.getWindow().getWidth() / (2.0 * scale) - w / 2.0) - vanillaX;
        float y = (float) (mc.getWindow().getHeight() / (2.0 * scale) - h / 2.0) - vanillaY;
        return new float[]{x, y};
    }

    static String lower(String s) {
        return s.toLowerCase(Locale.ROOT);
    }
}
