package de.example.riftkingextras.mixin;

import de.example.riftkingextras.RiftSky;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Distance fog in the colors of the rift sky (same spot as Skysoft's sky color on 26.2). */
@Mixin(FogRenderer.class)
public class FogRendererMixin {
    @Inject(method = "computeFogColor", at = @At("TAIL"), require = 0)
    private void riftkingextras$fog(Camera camera, float partialTicks, ClientLevel level, int renderDistance,
                                     float darkenWorldAmount, Vector4f destination, CallbackInfo ci) {
        try {
            RiftSky.tintFog(destination);
        } catch (RuntimeException ignored) {
        }
    }
}
