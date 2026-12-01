package de.example.riftkingextras.mixin;

import de.example.riftkingextras.FunFeatures;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Head bob: your own character nods to the music (visible in third person). */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL"), require = 0)
    private void riftkingextras$headBob(LivingEntity entity, LivingEntityRenderState state, float partialTicks, CallbackInfo ci) {
        try {
            Minecraft mc = Minecraft.getInstance();
            float bob = FunFeatures.headBob(mc.player != null && entity == mc.player);
            if (bob != 0f) state.xRot = Math.max(-90f, Math.min(90f, state.xRot + bob));
        } catch (RuntimeException ignored) {
        }
    }
}
