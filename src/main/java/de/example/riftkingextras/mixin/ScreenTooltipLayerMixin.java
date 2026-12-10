package de.example.riftkingextras.mixin;

import de.example.riftkingextras.ItemListOverlay;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the item list after the screen but before its tooltips, so item lore stays on top. */
@Mixin(Screen.class)
public class ScreenTooltipLayerMixin {
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;extractDeferredElements(IIF)V"))
    private void riftkingextras$beforeTooltips(GuiGraphicsExtractor g, int mx, int my, float delta, CallbackInfo ci) {
        ItemListOverlay.beforeTooltips((Screen) (Object) this, g, mx, my);
    }
}
