package de.example.riftkingextras.mixin;

import de.example.riftkingextras.MiscFeatures;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No crop rotation: crops without the position based offset and model rotation (same methods as Skysoft on 26.x). */
@Mixin(BlockBehaviour.BlockStateBase.class)
public class BlockStateCropMixin {
    @Inject(method = "getSeed", at = @At("RETURN"), cancellable = true, require = 0)
    private void riftkingextras$seed(CallbackInfoReturnable<Long> cir) {
        long changed = MiscFeatures.cropSeed((BlockState) (Object) this, cir.getReturnValueJ());
        if (changed != cir.getReturnValueJ()) cir.setReturnValue(changed);
    }

    @Inject(method = "getOffset", at = @At("RETURN"), cancellable = true, require = 0)
    private void riftkingextras$offset(CallbackInfoReturnable<Vec3> cir) {
        Vec3 changed = MiscFeatures.cropOffset((BlockState) (Object) this, cir.getReturnValue());
        if (changed != cir.getReturnValue()) cir.setReturnValue(changed);
    }
}
