package de.example.riftkingextras.mixin;

import de.example.riftkingextras.ActionBarHook;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every action bar text, whichever packet brought it (26.x: Hud.setOverlayMessage, not seen by Fabric's message event). */
@Mixin(targets = "net.minecraft.client.gui.Hud")
public class HudOverlayMessageMixin {
    @Inject(method = "setOverlayMessage", at = @At("HEAD"), require = 0)
    private void riftkingextras$actionBar(Component message, boolean animate, CallbackInfo ci) {
        ActionBarHook.seen(message);
    }
}
