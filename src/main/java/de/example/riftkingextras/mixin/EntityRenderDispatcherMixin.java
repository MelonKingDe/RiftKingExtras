package de.example.riftkingextras.mixin;

import de.example.riftkingextras.MiscFeatures;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hides dead entities, glitch mobs and bugged nameplates (same place as Skysoft on 26.x). */
@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {
    @Inject(method = "shouldRender", at = @At("RETURN"), cancellable = true, require = 0)
    //#if MC >= 26.3
    //$ private void riftkingextras$hide(Entity entity, Frustum frustum, double x, double y, double z, float partialTicks, CallbackInfoReturnable<Boolean> cir) {
    //#else
    private void riftkingextras$hide(Entity entity, Frustum frustum, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
    //#endif
        try {
            if (cir.getReturnValueZ() && MiscFeatures.hideEntity(entity)) cir.setReturnValue(false);
        } catch (RuntimeException ignored) {
            // draw it
        }
    }
}
