package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.resources.Identifier;

/** The RiftKingExtras logo: the white melon slice. */
final class Logo {
    private static final Identifier MELON =
            Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "textures/gui/melon.png");

    private Logo() {}

    /** The melon logo, size x size pixels at x, y. */
    static void melon(GuiGraphicsExtractor graphics, int x, int y, int size) {
        try {
            graphics.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, MELON, x, y, 0f, 0f, size, size, 128, 128, 128, 128);
        } catch (RuntimeException ignored) {
            // no logo then
        }
    }

    /** The small logo in front of "MELON CLIENT" in the HUD headers; returns the x where the text starts. */
    static int crystal(GuiGraphicsExtractor graphics, int x, int y, int height) {
        melon(graphics, x, y, height);
        return x + height + 3;
    }

    /** The melon with "MELON CLIENT" below, centered on cx, height pixels tall; returns the y below it. */
    static int draw(GuiGraphicsExtractor graphics, int cx, int top, int height) {
        int size = Math.round(height * 0.66f);
        melon(graphics, cx - size / 2, top, size);
        var font = net.minecraft.client.Minecraft.getInstance().font;
        String name = "MELON CLIENT";
        float scale = Math.max(0.6f, height / 60f);
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(cx - font.width(name) * scale / 2f, top + size + 4);
        pose.scale(scale, scale);
        graphics.text(font, name, 0, 0, 0xFFFFFFFF, true);
        pose.popMatrix();
        return top + height;
    }
}
