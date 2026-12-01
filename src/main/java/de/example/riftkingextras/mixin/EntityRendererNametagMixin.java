package de.example.riftkingextras.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.example.riftkingextras.NametagIcon;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The RKE icon in the nametag of mod users (same hook as the NametagLines mod on 26.2). */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererNametagMixin {
    @Inject(method = "submit", at = @At("TAIL"), require = 0)
    private void riftkingextras$nametagIcon(EntityRenderState state, PoseStack pose, SubmitNodeCollector collector,
                                            CameraRenderState camera, CallbackInfo ci) {
        try {
            NametagIcon.submit(state, pose, collector, camera);
        } catch (RuntimeException ignored) {
        }
    }
}
