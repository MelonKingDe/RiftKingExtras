package de.example.riftkingextras.mixin;

import de.example.riftkingextras.RiftTextures;
import net.minecraft.client.resources.LegacyStuffWrapper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Rift colors for the grass and foliage color maps (all grass and leaves in the world). */
@Mixin(LegacyStuffWrapper.class)
public abstract class RiftColormapMixin {
    @Inject(method = "getPixels", at = @At("RETURN"), require = 0)
    private static void riftkingextras$rift(ResourceManager manager, Identifier id, CallbackInfoReturnable<int[]> cir) {
        try {
            if (RiftTextures.active() && id != null && id.getPath().contains("colormap")) RiftTextures.recolor(cir.getReturnValue());
        } catch (Throwable ignored) {
        }
    }
}
