package de.example.riftkingextras.mixin;

import de.example.riftkingextras.Zoom;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Zoom: the field of view divided by the zoom factor. */
@Mixin(Camera.class)
public abstract class ZoomMixin {
    @Inject(method = "calculateFov(F)F", at = @At("RETURN"), cancellable = true, require = 0)
    private void riftkingextras$zoom(float partialTick, CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(Zoom.fov(cir.getReturnValueF()));
    }
}
