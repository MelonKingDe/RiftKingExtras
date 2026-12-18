package de.example.riftkingextras.mixin;

import de.example.riftkingextras.RiftTextures;
//#if MC < 26.4
//$ import net.minecraft.client.renderer.texture.ReloadableTexture;
//$ import net.minecraft.client.renderer.texture.SimpleTexture;
//#endif
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Rift textures for single textures (mobs, armor, inventories, environment ...). */
//#if MC >= 26.4
@Mixin(net.minecraft.client.renderer.texture.TextureProvider2d.class)
public abstract class RiftSimpleTextureMixin {
    @Inject(method = "prepareState(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/texture/TextureContents;",
            at = @At("RETURN"), require = 0)
    private void riftkingextras$rift(ResourceManager manager, net.minecraft.resources.Identifier id, CallbackInfoReturnable<TextureContents> cir) {
        try {
            TextureContents contents = cir.getReturnValue();
            if (contents == null || !RiftTextures.active()) return;
            if (RiftTextures.skip(id)) return;
            RiftTextures.recolor(contents.image());
        } catch (Throwable ignored) {
        }
    }
}
//#else
//$ @Mixin(SimpleTexture.class)
//$ public abstract class RiftSimpleTextureMixin {
    //$ @Inject(method = "loadContents", at = @At("RETURN"), require = 0)
    //$ private void riftkingextras$rift(ResourceManager manager, CallbackInfoReturnable<TextureContents> cir) {
        //$ try {
            //$ TextureContents contents = cir.getReturnValue();
            //$ if (contents == null || !RiftTextures.active()) return;
            //$ if (RiftTextures.skip(((ReloadableTexture) (Object) this).resourceId())) return;
            //$ RiftTextures.recolor(contents.image());
        //$ } catch (Throwable ignored) {
        //$ }
    //$ }
//$ }
//#endif
