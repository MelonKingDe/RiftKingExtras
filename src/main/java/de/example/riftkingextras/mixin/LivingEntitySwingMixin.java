package de.example.riftkingextras.mixin;

import de.example.riftkingextras.Viewmodel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Swing speed of the own hand (same method as Skysoft on 26.2). */
@Mixin(LivingEntity.class)
public class LivingEntitySwingMixin {
    //#if MC >= 26.3
    //$ @Inject(method = "getModifiedSwingDuration", at = @At("RETURN"), cancellable = true, require = 0)
    //#else
    @Inject(method = "getCurrentSwingDuration", at = @At("RETURN"), cancellable = true)
    //#endif
    private void riftkingextras$swingSpeed(CallbackInfoReturnable<Integer> cir) {
        try {
            int changed = Viewmodel.swingDuration((LivingEntity) (Object) this, cir.getReturnValue());
            if (changed != cir.getReturnValue()) cir.setReturnValue(changed);
        } catch (RuntimeException ignored) {
            // keep the normal swing
        }
    }
}
