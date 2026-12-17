package de.example.riftkingextras.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.example.riftkingextras.Viewmodel;
import net.minecraft.client.player.AbstractClientPlayer;
//#if MC >= 26.3
//$ import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
//$ import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
//$ import net.minecraft.client.renderer.state.level.PlayerRenderState;
//#else
import net.minecraft.client.renderer.ItemInHandRenderer;
//#endif
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Moves, turns and scales the held item in first person (same injection point as Skysoft on 26.2). */
//#if MC >= 26.3
//$ @Mixin(FirstPersonHandsAndItemsRenderer.class)
//$ public class ItemInHandRendererMixin {
//$     @org.spongepowered.asm.mixin.Unique
//$     private boolean riftkingextras$pushed;
//$
//$     /** 26.3+: the item and the hand are drawn in submitArmWithItem; move, turn and scale both there. */
//$     @Inject(method = "submitArmWithItem", at = @At("HEAD"), require = 0)
//$     private void riftkingextras$start(PlayerRenderState player, FirstPersonHandsAndItemsRenderState state, float frameInterp,
//$                                       float xRot, InteractionHand hand, float attack, ItemStack stack, float inverseArmHeight,
//$                                       PoseStack pose, SubmitNodeCollector collector, int light, CallbackInfo ci) {
//$         riftkingextras$pushed = false;
//$         try {
//$             net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
//$             if (mc.player == null) return;
//$             boolean rightMain = mc.player.getMainArm() == HumanoidArm.RIGHT;
//$             boolean left = (hand == InteractionHand.MAIN_HAND) != rightMain;
//$             pose.pushPose();
//$             riftkingextras$pushed = true;
//$             if (stack.isEmpty()) {
//$                 if (hand == InteractionHand.MAIN_HAND) Viewmodel.applyHand(pose, left);
//$             } else {
//$                 Viewmodel.apply(mc.player, stack, pose, left);
//$             }
//$         } catch (RuntimeException ignored) {
//$         }
//$     }
//$
//$     @Inject(method = "submitArmWithItem", at = @At("RETURN"), require = 0)
//$     private void riftkingextras$end(PlayerRenderState player, FirstPersonHandsAndItemsRenderState state, float frameInterp,
//$                                     float xRot, InteractionHand hand, float attack, ItemStack stack, float inverseArmHeight,
//$                                     PoseStack pose, SubmitNodeCollector collector, int light, CallbackInfo ci) {
//$         if (riftkingextras$pushed) {
//$             riftkingextras$pushed = false;
//$             pose.popPose();
//$         }
//$     }
//$ }
//#else
@Mixin(ItemInHandRenderer.class)
public class ItemInHandRendererMixin {
    @Inject(method = "renderItem", at = @At("HEAD"))
    private void riftkingextras$transform(LivingEntity entity, ItemStack stack, ItemDisplayContext context, PoseStack pose,
                                          SubmitNodeCollector collector, int light, CallbackInfo ci) {
        if (context != ItemDisplayContext.FIRST_PERSON_RIGHT_HAND && context != ItemDisplayContext.FIRST_PERSON_LEFT_HAND) return;
        try {
            Viewmodel.apply(entity, stack, pose, context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND);
        } catch (RuntimeException ignored) {
            // never break the hand rendering
        }
    }

    @Inject(method = "tick", at = @At("TAIL"), require = 0)
    private void riftkingextras$noEquip(CallbackInfo ci) {
        Viewmodel.afterRendererTick(this);
    }

    @org.spongepowered.asm.mixin.Unique
    private boolean riftkingextras$handPushed;

    /** The empty hand: same offset, size and rotation as an item (option "Apply to hand"). */
    @Inject(method = "submitArmWithItem", at = @At("HEAD"), require = 0)
    private void riftkingextras$handStart(AbstractClientPlayer player, float frameInterp, float xRot, InteractionHand hand,
                                          float attack, ItemStack stack, float inverseArmHeight, PoseStack pose,
                                          SubmitNodeCollector collector, int light, CallbackInfo ci) {
        riftkingextras$handPushed = false;
        if (!stack.isEmpty() || hand != InteractionHand.MAIN_HAND) return;
        try {
            pose.pushPose();
            riftkingextras$handPushed = true;
            Viewmodel.applyHand(pose, player.getMainArm() == HumanoidArm.LEFT);
        } catch (RuntimeException ignored) {
        }
    }

    @Inject(method = "submitArmWithItem", at = @At("RETURN"), require = 0)
    private void riftkingextras$handEnd(AbstractClientPlayer player, float frameInterp, float xRot, InteractionHand hand,
                                        float attack, ItemStack stack, float inverseArmHeight, PoseStack pose,
                                        SubmitNodeCollector collector, int light, CallbackInfo ci) {
        if (riftkingextras$handPushed) {
            riftkingextras$handPushed = false;
            pose.popPose();
        }
    }
}
//#endif
