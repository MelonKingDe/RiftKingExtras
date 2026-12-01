package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** The RiftKingExtras logo (crystal + RKE) shown in the settings and the main menu. */
final class Logo {
    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "textures/gui/logo.png");
    private static final int TEX_W = 354;
    private static final int TEX_H = 170;

    private static final Identifier CRYSTAL =
            Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "textures/gui/crystal.png");

    private Logo() {}

    /** The small crystal in front of "RIFTKING EXTRAS" in the HUD headers; returns the x where the text starts. */
    static int crystal(GuiGraphicsExtractor graphics, int x, int y, int height) {
        int width = Math.round(height * 64f / 80f);
        try {
            graphics.blit(RenderPipelines.GUI_TEXTURED, CRYSTAL, x, y, 0f, 0f, width, height, 64, 80, 64, 80);
        } catch (RuntimeException ignored) {
            // no icon then
        }
        return x + width + 3;
    }

    /** Draws the logo centered on cx; returns the y coordinate below it. */
    static int draw(GuiGraphicsExtractor graphics, int cx, int top, int height) {
        int width = Math.round(height * (float) TEX_W / TEX_H);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, cx - width / 2, top, 0f, 0f, width, height,
                TEX_W, TEX_H, TEX_W, TEX_H);
        return top + height;
    }
}
