package de.example.riftkingextras.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.example.riftkingextras.RiftVisuals;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The block outline in the RKE colors: purple, pulsing, thicker if wanted, with a soft glow behind it. */
@Mixin(LevelRenderer.class)
public abstract class BlockOutlineMixin {
    @Shadow
    private void submitHitOutline(PoseStack pose, SubmitNodeCollector collector, RenderType type,
                                  BlockOutlineRenderState state, int color, float width, boolean translucent) {}

    private static final String HIT = "Lnet/minecraft/client/renderer/LevelRenderer;submitHitOutline(Lcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/rendertype/RenderType;"
            + "Lnet/minecraft/client/renderer/state/level/BlockOutlineRenderState;IFZ)V";

    /** The glow: a thick, see-through purple outline right before the normal lines. */
    @Inject(method = "submitBlockOutline", at = @At(value = "INVOKE", target = HIT, ordinal = 1), require = 0)
    private void riftkingextras$glow(PoseStack pose, SubmitNodeCollector collector, LevelRenderState levelState, CallbackInfo ci) {
        try {
            if (!RiftVisuals.outlineOn()) return;
            int glow = RiftVisuals.glowColor();
            BlockOutlineRenderState state = levelState.blockOutlineRenderState;
            if (glow != 0 && state != null) {
                //#if MC >= 26.4
                //$ // 26.4 has no secondary outline type any more: translucent lines without depth write come closest
                //$ this.submitHitOutline(pose, collector, RenderTypes.linesTranslucentNoDepthWrite(), state, glow, 7.0f, true);
                //#else
                this.submitHitOutline(pose, collector, RenderTypes.secondaryBlockOutline(), state, glow, 7.0f, state.isTranslucent());
                //#endif
            }
        } catch (RuntimeException ignored) {
        }
    }

    @ModifyArg(method = "submitBlockOutline", at = @At(value = "INVOKE", target = HIT, ordinal = 1), index = 4, require = 0)
    private int riftkingextras$color(int color) {
        return RiftVisuals.outlineOn() ? RiftVisuals.outlineColor() : color;
    }

    @ModifyArg(method = "submitBlockOutline", at = @At(value = "INVOKE", target = HIT, ordinal = 1), index = 5, require = 0)
    private float riftkingextras$width(float width) {
        return RiftVisuals.outlineOn() ? RiftVisuals.outlineWidth(width) : width;
    }
}
