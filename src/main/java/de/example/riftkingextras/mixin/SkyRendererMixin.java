package de.example.riftkingextras.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import de.example.riftkingextras.RiftSky;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The rift sky: drawn after the vanilla sky color; sunrise and (optionally) sun, moon and stars left out. */
@Mixin(SkyRenderer.class)
public class SkyRendererMixin {
    @Shadow @Final private RenderTarget renderTarget;

    @Inject(method = "renderSkyDisc", at = @At("TAIL"), require = 0)
    private void riftkingextras$riftSky(int skyColor, CallbackInfo ci) {
        RiftSky.render(this.renderTarget, skyColor);
    }

    @Inject(method = "renderSunriseAndSunset", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$noSunrise(CallbackInfo ci) {
        if (RiftSky.hideSunrise()) ci.cancel();
    }

    @Inject(method = "renderSunMoonAndStars", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$noSunMoon(CallbackInfo ci) {
        if (RiftSky.hideSunMoonStars()) ci.cancel();
    }

    /** The black disc below the horizon would cover the lower half of the rift sky (the void). */
    @Inject(method = "renderDarkDisc", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$noDarkDisc(CallbackInfo ci) {
        if (RiftSky.hideSunrise()) ci.cancel();
    }
}
