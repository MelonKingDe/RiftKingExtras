package de.example.riftkingextras;

import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.PackRepository;

/**
 * RKE Look: Minecraft in the RiftKingExtras style. A screen filter (violet grading, vignette, optional outlines at the
 * edges of blocks and mobs) on the world, and a built-in resource pack for the hotbar, hearts, XP bar and crosshair.
 */
public final class RkeLook {
    private RkeLook() {}

    private static boolean failed = false;

    /** Registers the built-in "Melon Look" resource pack (on by default, switchable here or in the pack screen). */
    static void init() {
        try {
            FabricLoader.getInstance().getModContainer(RiftKingExtrasClient.MOD_ID).ifPresent(mod ->
                    ResourceManagerHelper.registerBuiltinResourcePack(Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "rke_look"),
                            mod, Component.literal("Melon Look"), ResourcePackActivationType.DEFAULT_ENABLED));
            FabricLoader.getInstance().getModContainer(RiftKingExtrasClient.MOD_ID).ifPresent(mod ->
                    ResourceManagerHelper.registerBuiltinResourcePack(Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "rke_font"),
                            mod, Component.literal("Melon Font"), ResourcePackActivationType.NORMAL));
        } catch (Throwable t) {
            System.err.println("[RiftKingExtras] RKE Look pack: " + t);
        }
    }

    /** After the world was drawn, before the HUD: the screen filter. */
    public static void apply(Minecraft mc, com.mojang.blaze3d.pipeline.RenderTarget target, GraphicsResourceAllocator pool) {
        if (!MiscConfig.lookFilter || failed || mc.level == null) return;
        try {
            String name = "rke_look_" + (MiscConfig.lookStrong ? "strong" : "soft") + (MiscConfig.lookOutline ? "_outline" : "");
            PostChain chain = mc.getShaderManager().getPostChain(Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, name), LevelTargetBundle.MAIN_TARGETS);
            if (chain != null) chain.process(target, pool);
        } catch (Throwable t) {
            failed = true; // a graphics driver that cannot run it: switch the filter off instead of failing every frame
            System.err.println("[RiftKingExtras] RKE Look filter disabled: " + t);
        }
    }

    private static String packId(PackRepository repo) {
        return packId(repo, "rke_look");
    }

    private static String packId(PackRepository repo, String suffix) {
        for (String id : repo.getAvailableIds()) if (id.endsWith(suffix)) return id;
        return null;
    }

    public static boolean uiPackOn() {
        return packOn("rke_look");
    }

    public static boolean fontPackOn() {
        return packOn("rke_font");
    }

    /** Switches the RKE pixel font on or off (reloads the resources). */
    public static void setFontPack(boolean on) {
        setPack("rke_font", on);
    }

    private static boolean packOn(String suffix) {
        try {
            PackRepository repo = Minecraft.getInstance().getResourcePackRepository();
            String id = packId(repo, suffix);
            return id != null && repo.getSelectedIds().contains(id);
        } catch (Throwable t) {
            return false;
        }
    }

    /** Switches the hotbar / hearts pack on or off (reloads the resources). */
    public static void setUiPack(boolean on) {
        setPack("rke_look", on);
    }

    private static void setPack(String suffix, boolean on) {
        try {
            Minecraft mc = Minecraft.getInstance();
            PackRepository repo = mc.getResourcePackRepository();
            String id = packId(repo, suffix);
            if (id == null || repo.getSelectedIds().contains(id) == on) return;
            if (on) repo.addPack(id);
            else repo.removePack(id);
            mc.options.updateResourcePacks(repo);
        } catch (Throwable t) {
            System.err.println("[RiftKingExtras] RKE Look pack switch: " + t);
        }
    }
}
