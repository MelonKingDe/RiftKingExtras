package de.example.riftkingextras.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.example.riftkingextras.Viewmodel;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Moves, turns and scales the held item in first person (same injection point as Skysoft on 26.2). */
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
}
