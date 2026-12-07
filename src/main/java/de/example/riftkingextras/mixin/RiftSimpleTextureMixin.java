package de.example.riftkingextras.mixin;

import de.example.riftkingextras.RiftTextures;
import net.minecraft.client.renderer.texture.ReloadableTexture;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Rift textures for single textures (mobs, armor, inventories, environment ...). */
@Mixin(SimpleTexture.class)
public abstract class RiftSimpleTextureMixin {
    @Inject(method = "loadContents", at = @At("RETURN"), require = 0)
    private void riftkingextras$rift(ResourceManager manager, CallbackInfoReturnable<TextureContents> cir) {
        try {
            TextureContents contents = cir.getReturnValue();
            if (contents == null || !RiftTextures.active()) return;
            if (RiftTextures.skip(((ReloadableTexture) (Object) this).resourceId())) return;
            RiftTextures.recolor(contents.image());
        } catch (Throwable ignored) {
        }
    }
}
