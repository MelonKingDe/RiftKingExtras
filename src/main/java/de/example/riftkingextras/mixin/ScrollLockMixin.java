package de.example.riftkingextras.mixin;

import de.example.riftkingextras.QolPack;
import net.minecraft.client.ScrollWheelHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hotbar scroll lock: scrolling stops at the first and the last slot instead of wrapping around. */
@Mixin(ScrollWheelHandler.class)
public class ScrollLockMixin {
    @Inject(method = "getNextScrollWheelSelection", at = @At("HEAD"), cancellable = true, require = 0)
    private static void riftkingextras$lock(double delta, int current, int max, CallbackInfoReturnable<Integer> cir) {
        if (!QolPack.scrollLock()) return;
        int next = current - (int) Math.signum(delta);
        cir.setReturnValue(Math.max(0, Math.min(max - 1, next)));
    }
}
