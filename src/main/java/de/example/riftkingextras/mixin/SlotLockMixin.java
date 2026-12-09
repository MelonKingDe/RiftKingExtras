package de.example.riftkingextras.mixin;

import de.example.riftkingextras.SlotLock;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Locked hotbar slots cannot be dropped with Q. */
@Mixin(LocalPlayer.class)
public abstract class SlotLockMixin {
    @Inject(method = "drop(Z)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$lock(boolean all, CallbackInfoReturnable<Boolean> cir) {
        if (SlotLock.blockDrop()) cir.setReturnValue(false);
    }
}
