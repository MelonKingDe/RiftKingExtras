package de.example.riftkingextras.mixin;

import de.example.riftkingextras.RkeVisuals;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Buttons chime like amethyst instead of the vanilla click. */
@Mixin(AbstractWidget.class)
public abstract class WidgetSoundMixin {
    @Inject(method = "playDownSound", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$chime(SoundManager sounds, CallbackInfo ci) {
        if (RkeVisuals.uiClick(sounds)) ci.cancel();
    }
}
