package de.example.riftkingextras.mixin;

import de.example.riftkingextras.SlotLock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

/** Locked hotbar slots cannot be dropped with Q. */
//#if MC >= 26.3
//$ @Mixin(net.minecraft.client.multiplayer.MultiPlayerGameMode.class)
//$ public abstract class SlotLockMixin {
//$     @Inject(method = "dropItem", at = @At("HEAD"), cancellable = true, require = 0)
//$     private void riftkingextras$lock(net.minecraft.client.player.LocalPlayer player, boolean all,
//$                                      org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
//$         if (SlotLock.blockDrop()) ci.cancel();
//$     }
//$ }
//#else
@Mixin(net.minecraft.client.player.LocalPlayer.class)
public abstract class SlotLockMixin {
    @Inject(method = "drop(Z)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$lock(boolean all, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        if (SlotLock.blockDrop()) cir.setReturnValue(false);
    }
}
//#endif
