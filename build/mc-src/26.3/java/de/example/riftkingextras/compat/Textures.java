package de.example.riftkingextras.compat;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Textures made in code (capes, cosmetics, screenshots, music cover ...) for every Minecraft version.
 * Up to 26.3 they are DynamicTextures; 26.4 replaced the texture classes with texture providers.
 */
public final class Textures {
    private Textures() {}

    //#if MC >= 26.4
    //$ /** 26.4: the image stays alive until the texture is released (the provider may read it again on reload). */
    //$ private static final Map<Identifier, NativeImage> IMAGES = new HashMap<>();
    //#endif

    /** Registers (or replaces) a texture with this picture. The texture owns the image afterwards. */
    public static void register(Identifier id, NativeImage image, Supplier<String> label) {
        Minecraft mc = Minecraft.getInstance();
        //#if MC >= 26.4
        //$ release(id);
        //$ var resources = net.minecraft.client.renderer.texture.TextureResources.from2dImage(label, image);
        //$ mc.getTextureManager().registerProvider(id, new net.minecraft.client.renderer.texture.ExternalTextureProvider(resources));
        //$ IMAGES.put(id, image);
        //#else
        mc.getTextureManager().register(id, new net.minecraft.client.renderer.texture.DynamicTexture(label, image));
        //#endif
    }

    public static void release(Identifier id) {
        Minecraft.getInstance().getTextureManager().release(id);
        //#if MC >= 26.4
        //$ NativeImage old = IMAGES.remove(id);
        //$ if (old != null) old.close();
        //#endif
    }

    /** A texture whose pixels change now and then (e.g. the dungeon map): change pixels(), then call upload(). */
    public static final class Mutable {
        private final Identifier id;
        private final Supplier<String> label;
        private final NativeImage pixels;
        //#if MC < 26.4
        private final net.minecraft.client.renderer.texture.DynamicTexture texture;
        //#endif

        public Mutable(Identifier id, int width, int height, Supplier<String> label) {
            this.id = id;
            this.label = label;
            //#if MC >= 26.4
            //$ this.pixels = new NativeImage(width, height, true);
            //$ upload();
            //#else
            this.texture = new net.minecraft.client.renderer.texture.DynamicTexture(label, width, height, true);
            this.pixels = texture.getPixels();
            Minecraft.getInstance().getTextureManager().register(id, texture);
            //#endif
        }

        public NativeImage pixels() {
            return pixels;
        }

        public void upload() {
            //#if MC >= 26.4
            //$ // 26.4 has no simple pixel update: register a fresh copy (only done when the picture changed)
            //$ NativeImage copy = new NativeImage(pixels.getWidth(), pixels.getHeight(), true);
            //$ copy.copyFrom(pixels);
            //$ register(id, copy, label);
            //#else
            texture.upload();
            //#endif
        }
    }
}
