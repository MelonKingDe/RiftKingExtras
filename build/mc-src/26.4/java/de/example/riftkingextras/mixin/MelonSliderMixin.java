package de.example.riftkingextras.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import de.example.riftkingextras.MelonScreens;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Sliders (options screens) in the melon look: dark track with a green outline and a green handle. */
@Mixin(AbstractSliderButton.class)
public abstract class MelonSliderMixin {
    @Shadow protected double value;

    @Redirect(method = "extractWidgetRenderState", require = 0, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIIII)V"))
    private void riftkingextras$track(GuiGraphicsExtractor g, net.minecraft.client.gui.GuiPipeline pipeline, Identifier sprite, int x, int y, int w, int h, int color) {
        if (MelonScreens.buttons()) MelonScreens.sliderTrack((AbstractWidget) (Object) this, g, value);
        else g.blitSprite(pipeline, sprite, x, y, w, h, color);
    }

    @Redirect(method = "extractWidgetRenderState", require = 0, at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIIII)V"))
    private void riftkingextras$handle(GuiGraphicsExtractor g, net.minecraft.client.gui.GuiPipeline pipeline, Identifier sprite, int x, int y, int w, int h, int color) {
        if (MelonScreens.buttons()) MelonScreens.sliderHandle((AbstractWidget) (Object) this, g, x, y, w, h);
        else g.blitSprite(pipeline, sprite, x, y, w, h, color);
    }
}
