package de.example.riftkingextras.mixin;

import de.example.riftkingextras.MelonScreens;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Buttons on the server list and connecting screens: green outlined like the main menu. */
@Mixin(AbstractButton.class)
public abstract class MelonButtonMixin {
    @Inject(method = "extractDefaultSprite", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$melonButton(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (MelonScreens.current()) {
            MelonScreens.button((AbstractWidget) (Object) this, g);
            ci.cancel();
        }
    }
}
