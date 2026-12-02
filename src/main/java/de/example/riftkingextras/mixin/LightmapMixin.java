package de.example.riftkingextras.mixin;

import de.example.riftkingextras.RiftVisuals;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Rift light: the block light tint of the lightmap turns purple in the Rift. */
@Mixin(Lightmap.class)
public abstract class LightmapMixin {
    @Inject(method = "render", at = @At("HEAD"), require = 0)
    private void riftkingextras$riftLight(LightmapRenderState state, CallbackInfo ci) {
        try {
            RiftVisuals.lightmap(state);
        } catch (RuntimeException ignored) {
        }
    }
}
