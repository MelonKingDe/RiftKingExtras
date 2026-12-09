package de.example.riftkingextras.mixin;

import de.example.riftkingextras.FarmingHud;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Garden mouse lock: the camera does not turn while you farm. */
@Mixin(Entity.class)
public abstract class MouseLockMixin {
    @Inject(method = "turn", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$lock(double yRot, double xRot, CallbackInfo ci) {
        if ((Object) this == Minecraft.getInstance().player && FarmingHud.mouseLocked()) ci.cancel();
    }
}
