package de.example.riftkingextras.mixin;

import de.example.riftkingextras.QolPack;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sound blocker: sounds on the block list never start. */
@Mixin(SoundManager.class)
public class SoundBlockMixin {
    @Inject(method = "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)Lnet/minecraft/client/sounds/SoundEngine$PlayResult;", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$block(SoundInstance sound, CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
        try {
            if (QolPack.blockSound(String.valueOf(sound.getIdentifier()))) cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
        } catch (Throwable ignored) {
        }
    }
}
