package de.example.riftkingextras.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import de.example.riftkingextras.RiftSky;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The rift sky: drawn after the vanilla sky color; sunrise and (optionally) sun, moon and stars left out. */
@Mixin(SkyRenderer.class)
public class SkyRendererMixin {
    //#if MC < 26.4
    @Shadow @Final private RenderTarget renderTarget;
    //#endif

    @Inject(method = "renderSkyDisc", at = @At("TAIL"), require = 0)
    //#if MC >= 26.3
    //$ private void riftkingextras$riftSky(com.mojang.renderpearl.api.commands.RenderPass pass, org.joml.Vector3fc sky, CallbackInfo ci) {
    //$     int skyColor = 0xFF000000 | Math.round(sky.x() * 255) << 16 | Math.round(sky.y() * 255) << 8 | Math.round(sky.z() * 255);
    //#else
    private void riftkingextras$riftSky(int skyColor, CallbackInfo ci) {
    //#endif
        //#if MC >= 26.4
        //$ RiftSky.render(null, skyColor, pass);
        //#elif MC >= 26.3
        //$ RiftSky.render(this.renderTarget, skyColor, pass);
        //#else
        RiftSky.render(this.renderTarget, skyColor);
        //#endif
    }

    @Inject(method = "renderSunriseAndSunset", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$noSunrise(CallbackInfo ci) {
        if (RiftSky.hideSunrise()) ci.cancel();
    }

    @Inject(method = "renderSunMoonAndStars", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$noSunMoon(CallbackInfo ci) {
        if (RiftSky.hideSunMoonStars() || RiftSky.forced) ci.cancel();
    }

    /** The black disc below the horizon would cover the lower half of the rift sky (the void). */
    //#if MC >= 26.4
    //$ @Inject(method = "renderSkyOccluder", at = @At("HEAD"), cancellable = true, require = 0)
    //#else
    @Inject(method = "renderDarkDisc", at = @At("HEAD"), cancellable = true, require = 0)
    //#endif
    private void riftkingextras$noDarkDisc(CallbackInfo ci) {
        if (RiftSky.hideSunrise()) ci.cancel();
    }

    /**
     * Dimensions without the normal sky (the Rift, the End, dimensions with no sky at all) get the rift sky too: the
     * state is switched to the overworld sky, so the sky pass runs and draws the rift sky. Sun, moon and stars are left
     * out there, because their angles are not known in such a dimension.
     */
    @Inject(method = "extractRenderState", at = @At("RETURN"), require = 0)
    private void riftkingextras$everyDimension(ClientLevel level, float partialTicks, Camera camera, SkyRenderState state,
                                               CallbackInfo ci) {
        RiftSky.forced = false;
        if (!RiftSky.hideSunrise() || state.skybox == DimensionType.Skybox.OVERWORLD) return;
        state.skybox = DimensionType.Skybox.OVERWORLD;
        //#if MC >= 26.3
        //$ state.skyColor = new org.joml.Vector3f(180 / 255f, 180 / 255f, 180 / 255f);
        //#else
        state.skyColor = 0xFFB4B4B4;
        //#endif
        //#if MC >= 26.4
        //$ state.hasSkyOccluder = false;
        //#else
        state.shouldRenderDarkDisc = false;
        //#endif
        RiftSky.forced = true;
    }
}
