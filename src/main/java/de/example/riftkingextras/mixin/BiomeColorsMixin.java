package de.example.riftkingextras.mixin;

import de.example.riftkingextras.RiftVisuals;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Purple water in the Rift. */
@Mixin(BiomeColors.class)
public abstract class BiomeColorsMixin {
    @Inject(method = "getAverageWaterColor", at = @At("RETURN"), cancellable = true, require = 0)
    private static void riftkingextras$riftWater(BlockAndTintGetter level, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        try {
            int vanilla = cir.getReturnValueI();
            int color = RiftVisuals.waterColor(vanilla);
            if (color != vanilla) cir.setReturnValue(color);
        } catch (RuntimeException ignored) {
        }
    }
}
