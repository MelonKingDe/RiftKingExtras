package de.example.riftkingextras.mixin;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import de.example.riftkingextras.MiscFeatures;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Moves the crosshair to the exact middle of the window (same call as Skysoft on 26.2). */
@Mixin(Hud.class)
public class HudCrosshairMixin {
    @Redirect(method = "extractCrosshair", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V",
            ordinal = 0), require = 0)
    private void riftkingextras$center(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int w, int h) {
        float[] offset = {0, 0};
        try {
            offset = MiscFeatures.crosshairOffset(x, y, w, h);
        } catch (RuntimeException ignored) {
            // draw it where vanilla wants it
        }
        if (offset[0] == 0 && offset[1] == 0) {
            graphics.blitSprite(pipeline, sprite, x, y, w, h);
            return;
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(offset[0], offset[1]);
        graphics.blitSprite(pipeline, sprite, x, y, w, h);
        graphics.pose().popMatrix();
    }
}
