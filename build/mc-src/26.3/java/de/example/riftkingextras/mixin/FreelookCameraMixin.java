package de.example.riftkingextras.mixin;

import de.example.riftkingextras.Freelook;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Freelook: the camera's rotation gets the freelook offset. */
@Mixin(Camera.class)
public abstract class FreelookCameraMixin {
    @ModifyVariable(method = "setRotation(FF)V", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private float riftkingextras$yaw(float v) {
        return Freelook.yaw(v);
    }

    @ModifyVariable(method = "setRotation(FF)V", at = @At("HEAD"), argsOnly = true, ordinal = 1, require = 0)
    private float riftkingextras$pitch(float v) {
        return Freelook.pitch(v);
    }
}
