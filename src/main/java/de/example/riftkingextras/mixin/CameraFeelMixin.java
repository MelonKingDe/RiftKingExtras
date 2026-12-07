package de.example.riftkingextras.mixin;

import de.example.riftkingextras.RkeVisuals;
import net.minecraft.client.Camera;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Camera lean when strafing and a short shake when hit. */
@Mixin(Camera.class)
public abstract class CameraFeelMixin {
    @Shadow @Final private Quaternionf rotation;

    @Inject(method = "setRotation", at = @At("TAIL"), require = 0)
    private void riftkingextras$roll(float yRot, float xRot, CallbackInfo ci) {
        try {
            float r = RkeVisuals.cameraRoll();
            if (r != 0) this.rotation.rotateZ((float) Math.toRadians(r));
        } catch (Throwable ignored) {
        }
    }
}
