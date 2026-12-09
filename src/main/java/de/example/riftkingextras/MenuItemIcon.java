package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The SkyBlock Menu item (the nether star in hotbar slot 9) is drawn as the white MelonClient logo. */
public final class MenuItemIcon {
    private MenuItemIcon() {}

    private static final Identifier MELON = Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "textures/gui/melon.png");

    public static boolean isMenuItem(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.is(Items.NETHER_STAR) || !MiscConfig.melonMenuItem) return false;
        // by name (also in the Rift, where the SkyBlock detection can lag behind) ...
        String name = stack.getHoverName().getString();
        if (name.contains("SkyBlock Menu") || name.contains("Skyblock Menu")) return true;
        // ... or simply the nether star in hotbar slot 9 while on SkyBlock or in the Rift
        if (!SkyBlockState.onSkyBlock && !SkyBlockState.inRift) return false;
        var player = net.minecraft.client.Minecraft.getInstance().player;
        return player != null && player.getInventory().getItem(8) == stack;
    }

    /** Draws the logo over the 16 x 16 item square. Returns true when it did. */
    public static boolean draw(GuiGraphicsExtractor g, ItemStack stack, int x, int y) {
        if (!isMenuItem(stack)) return false;
        try {
            g.blit(RenderPipelines.GUI_TEXTURED, MELON, x + 1, y + 1, 0f, 0f, 14, 14, 128, 128, 128, 128);
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }
}
