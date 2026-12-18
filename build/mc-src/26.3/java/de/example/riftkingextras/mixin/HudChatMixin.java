package de.example.riftkingextras.mixin;

import de.example.riftkingextras.chat.ChatCore;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Marks the chat clearing that happens when you leave a world or server ("keep when leaving"). */
@Mixin(Hud.class)
public abstract class HudChatMixin {
    @Inject(method = "onDisconnected", at = @At("HEAD"), require = 0)
    private void riftkingextras$start(CallbackInfo ci) {
        ChatCore.disconnecting = true;
    }

    @Inject(method = "onDisconnected", at = @At("RETURN"), require = 0)
    private void riftkingextras$end(CallbackInfo ci) {
        ChatCore.disconnecting = false;
    }
}
