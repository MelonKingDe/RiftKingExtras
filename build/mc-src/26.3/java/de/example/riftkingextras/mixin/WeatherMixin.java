package de.example.riftkingextras.mixin;

import de.example.riftkingextras.MiscConfig;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Client-side weather: clear, rain or thunder no matter what the server says (only what you see). */
@Mixin(Level.class)
public abstract class WeatherMixin {
    @Inject(method = "getRainLevel", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$rain(float partial, CallbackInfoReturnable<Float> cir) {
        int w = MiscConfig.weather;
        if (w > 0 && (Object) this instanceof ClientLevel) cir.setReturnValue(w == 1 ? 0f : 1f);
    }

    @Inject(method = "getThunderLevel", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$thunder(float partial, CallbackInfoReturnable<Float> cir) {
        int w = MiscConfig.weather;
        if (w > 0 && (Object) this instanceof ClientLevel) cir.setReturnValue(w == 3 ? 1f : 0f);
    }
}
