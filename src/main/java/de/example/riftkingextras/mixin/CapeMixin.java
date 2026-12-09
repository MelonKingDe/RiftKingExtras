package de.example.riftkingextras.mixin;

import de.example.riftkingextras.Capes;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Your MelonClient cape (only you see it). */
@Mixin(AbstractClientPlayer.class)
public abstract class CapeMixin {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true, require = 0)
    private void riftkingextras$cape(CallbackInfoReturnable<PlayerSkin> cir) {
        PlayerSkin s = Capes.apply((AbstractClientPlayer) (Object) this, cir.getReturnValue());
        if (s != null) cir.setReturnValue(s);
    }
}
