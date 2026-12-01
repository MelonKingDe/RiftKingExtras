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
import org.lwjgl.glfw.GLFW;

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
            double[] x = new double[1], y = new double[1];
            GLFW.glfwGetCursorPos(mc.getWindow().handle(), x, y);
            cursorX = x[0];
            cursorY = y[0];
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
            GLFW.glfwSetCursorPos(mc.getWindow().handle(), cursorX, cursorY);
            setMouseField(mc, "xpos", cursorX);
            setMouseField(mc, "ypos", cursorY);
            containerOpen = true; // only once
        }

        if (screen instanceof TitleScreen || screen instanceof PauseScreen) {
            List<AbstractWidget> buttons = Screens.getButtons(screen);
            boolean seenNew = false;
            for (AbstractWidget w : new ArrayList<>(buttons)) {
                String name = w.getMessage().getString().trim();
                if (name.isEmpty() || name.length() > 40) continue;
                if (!MiscConfig.seenButtons.contains(name) && MiscConfig.seenButtons.size() < 80) {
                    MiscConfig.seenButtons.add(name);
                    seenNew = true;
                }
                if (MiscConfig.hideButtons && MiscConfig.hiddenButtons.contains(name)) {
                    w.visible = false;
                    w.active = false;
                }
            }
            if (seenNew) MiscConfig.save();
        }

        if (screen instanceof TitleScreen && MiscConfig.joinHypixelButton) addJoinHypixel(mc, screen);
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
        List<AbstractWidget> buttons = Screens.getButtons(screen);
        AbstractWidget multiplayer = null;
        for (AbstractWidget w : buttons) {
            if (w.getMessage().getString().trim().equalsIgnoreCase("Multiplayer")) multiplayer = w;
        }
        Button join;
        if (multiplayer != null && multiplayer.visible) {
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
                mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.0f, volume));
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
