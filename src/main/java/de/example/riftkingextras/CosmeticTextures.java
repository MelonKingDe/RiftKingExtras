package de.example.riftkingextras;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The pictures of the HD cosmetics: painted by {@link CosmeticArt} on a background thread when first needed. */
final class CosmeticTextures {
    private CosmeticTextures() {}

    private static final Map<String, Long> READY = new LinkedHashMap<>(16, 0.75f, true); // key -> last use
    private static final Map<String, Boolean> WORKING = new ConcurrentHashMap<>();
    private static final int KEEP = 20;

    private static String key(CosmeticArt.Design d) {
        return d.kind().name().toLowerCase(java.util.Locale.ROOT) + "/" + Integer.toHexString(d.name().hashCode());
    }

    static Identifier id(CosmeticArt.Design d) {
        return Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "textures/cosmetic/" + key(d) + ".png");
    }

    /** The texture if it is painted, otherwise null (and the painting is started). Call on the render thread. */
    static Identifier get(CosmeticArt.Design d) {
        String k = key(d);
        if (READY.containsKey(k)) {
            READY.put(k, System.currentTimeMillis());
            return id(d);
        }
        if (WORKING.putIfAbsent(k, true) == null) {
            Thread t = new Thread(() -> {
                try {
                    int w = CosmeticArt.width(d), h = CosmeticArt.height(d);
                    int[] px = CosmeticArt.image(d);
                    Minecraft.getInstance().execute(() -> upload(d, k, px, w, h));
                } catch (Throwable e) {
                    org.slf4j.LoggerFactory.getLogger("MelonClient").warn("[MelonClient] Could not paint {}", d.name(), e);
                    WORKING.remove(k);
                }
            }, "MelonClient cosmetic painter");
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            t.start();
        }
        return null;
    }

    private static void upload(CosmeticArt.Design d, String k, int[] px, int w, int h) {
        try {
            NativeImage img = new NativeImage(w, h, false);
            for (int y = 0; y < h; y++)
                for (int x = 0; x < w; x++) img.setPixel(x, y, px[y * w + x]);
            Minecraft.getInstance().getTextureManager().register(id(d), new DynamicTexture(() -> "MelonClient " + d.name(), img));
            READY.put(k, System.currentTimeMillis());
            long now = System.currentTimeMillis();
            Iterator<Map.Entry<String, Long>> it = READY.entrySet().iterator();
            while (READY.size() > KEEP && it.hasNext()) { // forget pictures not used for a while
                Map.Entry<String, Long> e = it.next();
                if (now - e.getValue() < 5000) break;
                it.remove();
                Minecraft.getInstance().getTextureManager().release(Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "textures/cosmetic/" + e.getKey() + ".png"));
            }
        } catch (Throwable e) {
            org.slf4j.LoggerFactory.getLogger("MelonClient").warn("[MelonClient] Could not upload {}", d.name(), e);
        } finally {
            WORKING.remove(k);
        }
    }
}
