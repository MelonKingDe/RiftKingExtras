package de.example.riftkingextras.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.example.riftkingextras.NametagIcon;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.TextDisplayEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The MelonClient icon on text display nametags (Hypixel), drawn in the text's own coordinates. */
@Mixin(targets = "net.minecraft.client.renderer.entity.DisplayRenderer$TextDisplayRenderer")
public class TextDisplayIconMixin {
    @Inject(method = "submitInner(Lnet/minecraft/client/renderer/entity/state/TextDisplayEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IF)V",
            at = @At("TAIL"), require = 0)
    private void riftkingextras$icon(TextDisplayEntityRenderState state, PoseStack pose, SubmitNodeCollector collector, int light, float partial, CallbackInfo ci) {
        try {
            NametagIcon.submitText(state, pose, collector, light);
        } catch (RuntimeException ignored) {
        }
    }
}
