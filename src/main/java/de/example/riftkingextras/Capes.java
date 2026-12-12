package de.example.riftkingextras;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * MelonClient capes for your own player (client-side: only you see them). Needs "Cape" on in the skin settings.
 * The first ones are small classic pictures; the 100 high resolution ones (1024x512) are painted by {@link CapeArt}
 * on a background thread the first time they are needed, so they cost no space in the jar.
 */
public final class Capes {
    private Capes() {}

    private static final String[] CLASSIC = {"Off", "Melon", "Rift", "Midnight", "MelonClient", "Galaxy", "Sunset", "Ocean", "Fire", "Checker", "Rainbow", "Cherry", "Lava", "Ice", "Pumpkin"};
    private static final String[] FILES = {"", "melon", "rift", "midnight", "classic", "galaxy", "sunset", "ocean", "fire", "checker", "rainbow", "cherry", "lava", "ice", "pumpkin"};
    /** Index of the first high resolution cape. */
    static final int HD = CLASSIC.length;
    static final int HD_SCALE = 16;
    static final String[] NAMES = names();

    private static final ClientAsset.Texture[] TEX = new ClientAsset.Texture[HD + CapeArt.ALL.length];
    private static final Map<Integer, Boolean> READY = new ConcurrentHashMap<>();
    private static final Map<Integer, Boolean> WORKING = new ConcurrentHashMap<>();
    private static final Deque<Integer> LOADED = new ArrayDeque<>();
    private static final int KEEP = 10; // painted capes kept in memory (2 MB each)

    private static String[] names() {
        String[] n = new String[CLASSIC.length + CapeArt.ALL.length];
        System.arraycopy(CLASSIC, 0, n, 0, CLASSIC.length);
        for (int i = 0; i < CapeArt.ALL.length; i++) n[CLASSIC.length + i] = CapeArt.ALL[i].name() + " (HD)";
        return n;
    }

    static boolean hd(int i) {
        return i >= HD && i < NAMES.length;
    }

    /** The texture of the classic cape i (64x32). */
    static Identifier classicTexture(int i) {
        return Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "textures/cape/" + FILES[i] + ".png");
    }

    /** The texture of the HD cape i (1024x512); only drawn once {@link #ready(int)} says so. */
    static Identifier hdTexture(int i) {
        return Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "textures/cape/hd/" + (i - HD) + ".png");
    }

    static boolean ready(int i) {
        return READY.containsKey(i);
    }

    /** Starts painting HD cape i if it is not there yet. */
    static void request(int i) {
        if (!hd(i) || READY.containsKey(i) || WORKING.putIfAbsent(i, true) != null) return;
        CapeArt.Design d = CapeArt.ALL[i - HD];
        Thread t = new Thread(() -> {
            try {
                int[] px = CapeArt.texture(d, HD_SCALE);
                Minecraft.getInstance().execute(() -> upload(i, px));
            } catch (Throwable e) {
                org.slf4j.LoggerFactory.getLogger("MelonClient").warn("[MelonClient] Could not paint cape {}", d.name(), e);
                WORKING.remove(i);
            }
        }, "MelonClient cape painter");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    private static void upload(int i, int[] px) {
        try {
            int w = 64 * HD_SCALE, h = 32 * HD_SCALE;
            NativeImage img = new NativeImage(w, h, false);
            for (int y = 0; y < h; y++)
                for (int x = 0; x < w; x++) img.setPixel(x, y, px[y * w + x]);
            Minecraft.getInstance().getTextureManager().register(hdTexture(i), new DynamicTexture(() -> "MelonClient cape " + i, img));
            READY.put(i, true);
            LOADED.remove(i);
            LOADED.addLast(i);
            while (LOADED.size() > KEEP) { // forget the oldest one, but never the cape that is worn
                Integer old = null;
                for (Integer k : LOADED) if (k != MiscConfig.cape && k != i) { old = k; break; }
                if (old == null) break;
                LOADED.remove(old);
                READY.remove(old);
                Minecraft.getInstance().getTextureManager().release(hdTexture(old));
            }
        } catch (Throwable e) {
            org.slf4j.LoggerFactory.getLogger("MelonClient").warn("[MelonClient] Could not upload cape {}", i, e);
        } finally {
            WORKING.remove(i);
        }
    }

    private static ClientAsset.Texture texture(int i) {
        if (TEX[i] == null) {
            Identifier id = Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "cape/" + (hd(i) ? "hd/" + (i - HD) : FILES[i]));
            TEX[i] = new ClientAsset.ResourceTexture(id, hd(i) ? hdTexture(i) : classicTexture(i));
        }
        return TEX[i];
    }

    public static PlayerSkin apply(AbstractClientPlayer player, PlayerSkin skin) {
        int c = MiscConfig.cape;
        if (skin == null) return null;
        if (player != Minecraft.getInstance().player) { // another MelonClient player who shared an outfit
            if (skin.cape() != null || !FunConfig.c.showOthersCosmetics) return null;
            String line = RkeUsers.outfit(player.getName().getString());
            if (line == null) return null;
            c = Wearables.parse(line)[0];
        }
        if (c <= 0 || c >= NAMES.length) return null;
        if (player == Minecraft.getInstance().player && skin.cape() != null && !MiscConfig.capeOverride) return null; // keep a real cape unless asked
        if (hd(c) && !ready(c)) { // painted in the background, worn as soon as it is done
            request(c);
            return null;
        }
        ClientAsset.Texture t = texture(c);
        return new PlayerSkin(skin.body(), t, skin.elytra() != null ? skin.elytra() : t, skin.model(), skin.secure());
    }
}
