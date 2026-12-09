package de.example.riftkingextras.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.example.riftkingextras.MiscConfig;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Held item position and size in first person (purely visual). */
@Mixin(ItemInHandRenderer.class)
public abstract class ViewModelMixin {
    @Inject(method = "submitArmWithItem", at = @At("HEAD"), require = 0)
    private void riftkingextras$offset(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand, float swing, ItemStack stack,
                                       float equip, PoseStack pose, SubmitNodeCollector nodes, int light, CallbackInfo ci) {
        pose.pushPose();
        float side = hand == InteractionHand.MAIN_HAND ? 1 : -1;
        if (MiscConfig.viewX != 0 || MiscConfig.viewY != 0 || MiscConfig.viewZ != 0)
            pose.translate(side * MiscConfig.viewX / 10f, MiscConfig.viewY / 10f, MiscConfig.viewZ / 10f);
    }

    @Inject(method = "submitArmWithItem", at = @At("RETURN"), require = 0)
    private void riftkingextras$offsetEnd(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand, float swing, ItemStack stack,
                                          float equip, PoseStack pose, SubmitNodeCollector nodes, int light, CallbackInfo ci) {
        pose.popPose();
    }

    @Inject(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"), require = 0)
    private void riftkingextras$scale(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand, float swing, ItemStack stack,
                                      float equip, PoseStack pose, SubmitNodeCollector nodes, int light, CallbackInfo ci) {
        if (MiscConfig.viewScale != 100 && MiscConfig.viewScale > 0) {
            float s = MiscConfig.viewScale / 100f;
            pose.scale(s, s, s);
        }
    }
}
