package de.example.riftkingextras.mixin;

import de.example.riftkingextras.Zoom;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Scrolling while zoomed changes the zoom. */
@Mixin(MouseHandler.class)
public abstract class ZoomScrollMixin {
    @Inject(method = "onScroll(JDD)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$zoomScroll(long window, double dx, double dy, CallbackInfo ci) {
        if (dy != 0 && Zoom.scroll(dy)) ci.cancel();
    }
}
