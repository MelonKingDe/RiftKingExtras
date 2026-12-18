package de.example.riftkingextras.mixin;

import de.example.riftkingextras.MiscConfig;
import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Particles glow (full brightness), also in caves and at night. */
@Mixin(Particle.class)
public abstract class ParticleGlowMixin {
    @Inject(method = "getLightCoords", at = @At("RETURN"), cancellable = true, require = 0)
    private void riftkingextras$glow(float partial, CallbackInfoReturnable<Integer> cir) {
        if (MiscConfig.lookParticles) cir.setReturnValue(0xF000F0);
    }
}
