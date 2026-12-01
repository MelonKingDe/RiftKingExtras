package de.example.riftkingextras.mixin;

import de.example.riftkingextras.F3Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the better F3 screen instead of the vanilla text (same method as BetterF3). */
@Mixin(DebugScreenOverlay.class)
public class DebugScreenOverlayMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$betterF3(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        try {
            if (F3Hud.render(graphics, this)) ci.cancel();
        } catch (RuntimeException ignored) {
            // the vanilla F3 screen then
        }
    }
}
