package de.example.riftkingextras.mixin;

import de.example.riftkingextras.MelonScreens;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Server list, connecting and loading screens: the melon background instead of panorama and blur. */
@Mixin(Screen.class)
public abstract class MelonScreenBackgroundMixin {
    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$melonBackground(GuiGraphicsExtractor g, CallbackInfo ci) { int mouseX = g.mouseX(); int mouseY = g.mouseY(); float delta = g.partialTicks();
        try {
            if (MelonScreens.styled(this)) {
                MelonScreens.background((Screen) (Object) this, g);
                ci.cancel();
            }
        } catch (Throwable ignored) {
        }
    }
}
