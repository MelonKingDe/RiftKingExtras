package de.example.riftkingextras.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import de.example.riftkingextras.MiscConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Solid tooltips: the tooltip background is drawn with the opaque pipeline (same spot as Skysoft on 26.2). */
@Mixin(TooltipRenderUtil.class)
public class TooltipRenderUtilMixin {
    @Redirect(method = "extractTooltipBackground", require = 0, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private static void riftkingextras$solidBackground(GuiGraphicsExtractor g, net.minecraft.client.gui.GuiPipeline pipeline, Identifier sprite,
                                                        int x, int y, int w, int h) {
        g.blitSprite(MiscConfig.solidTooltips ? net.minecraft.client.gui.GuiPipeline.OPAQUE_TEXTURED_BACKGROUND : pipeline, sprite, x, y, w, h);
    }
}
