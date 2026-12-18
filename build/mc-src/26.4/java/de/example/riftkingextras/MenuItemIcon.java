package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The SkyBlock Menu item (the nether star in hotbar slot 9) is drawn as the white MelonClient logo. */
public final class MenuItemIcon {
    private MenuItemIcon() {}

    private static final Identifier MELON = Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "textures/gui/melon.png");

    public static boolean isMenuItem(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !MiscConfig.melonMenuItem) return false;
        // by SkyBlock id or name, whatever base item the server uses (in the Rift it is not always a nether star) ...
        String id = MotesPrices.skyBlockId(stack);
        if ("SKYBLOCK_MENU".equals(id)) return true;
        String name = stack.getHoverName().getString();
        if (name.contains("SkyBlock Menu") || name.contains("Skyblock Menu")) return true;
        if (!stack.is(Items.NETHER_STAR)) return false;
        // ... or simply the nether star in hotbar slot 9 while on SkyBlock or in the Rift
        if (!SkyBlockState.onSkyBlock && !SkyBlockState.inRift) return false;
        var player = net.minecraft.client.Minecraft.getInstance().player;
        return player != null && player.getInventory().getItem(8) == stack;
    }

    /** Draws the logo over the 16 x 16 item square. Returns true when it did. */
    public static boolean draw(GuiGraphicsExtractor g, ItemStack stack, int x, int y) {
        if (!isMenuItem(stack)) return false;
        try {
            g.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, MELON, x + 1, y + 1, 0f, 0f, 14, 14, 128, 128, 128, 128);
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }
}
