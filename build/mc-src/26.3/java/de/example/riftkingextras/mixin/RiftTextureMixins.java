package de.example.riftkingextras.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import de.example.riftkingextras.RiftTextures;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Optional;

/** Rift textures for every atlas sprite (blocks, items, particles, GUI sprites ...). */
@Mixin(SpriteContents.class)
public abstract class RiftTextureMixins {
    @Inject(method = "<init>(Lnet/minecraft/resources/Identifier;Lnet/minecraft/client/resources/metadata/animation/FrameSize;Lcom/mojang/blaze3d/platform/NativeImage;Ljava/util/Optional;Ljava/util/List;Ljava/util/Optional;)V",
            at = @At("RETURN"), require = 0)
    private void riftkingextras$rift(Identifier name, FrameSize size, NativeImage image, Optional<AnimationMetadataSection> animation,
                                    List<MetadataSectionType.WithValue<?>> metadata, Optional<TextureMetadataSection> texture, CallbackInfo ci) {
        try {
            if (RiftTextures.active() && !RiftTextures.skip(name)) RiftTextures.recolor(image);
        } catch (Throwable ignored) {
        }
    }
}
