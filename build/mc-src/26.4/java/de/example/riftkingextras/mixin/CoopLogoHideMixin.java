package de.example.riftkingextras.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** In co-op mode the partner mod's own copy of its logo is not drawn (MelonClient shows it above the inventory). */
@Mixin(GuiGraphicsExtractor.class)
public abstract class CoopLogoHideMixin {
    @Inject(method = "innerBlit(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIIIFFFFI)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$hideCoopLogo(net.minecraft.client.gui.GuiPipeline pipeline, Identifier id, int x0, int x1, int y0, int y1,
                                             float u0, float u1, float v0, float v1, int color, CallbackInfo ci) {
        if (de.example.riftkingextras.CoopLogoAccess.hide(id)) ci.cancel();
    }
}
