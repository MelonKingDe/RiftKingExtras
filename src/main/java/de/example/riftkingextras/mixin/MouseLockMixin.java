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
    @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "turn", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private double riftkingextras$zoomTurnY(double v) {
        return (Object) this == Minecraft.getInstance().player ? de.example.riftkingextras.Zoom.turn(v) : v;
    }

    @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "turn", at = @At("HEAD"), argsOnly = true, ordinal = 1, require = 0)
    private double riftkingextras$zoomTurnX(double v) {
        return (Object) this == Minecraft.getInstance().player ? de.example.riftkingextras.Zoom.turn(v) : v;
    }

    @Inject(method = "turn", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$lock(double yRot, double xRot, CallbackInfo ci) {
        if ((Object) this != Minecraft.getInstance().player) return;
        if (de.example.riftkingextras.Freelook.active()) {
            de.example.riftkingextras.Freelook.turn(yRot, xRot);
            ci.cancel();
            return;
        }
        if (FarmingHud.mouseLocked()) ci.cancel();
    }
}
