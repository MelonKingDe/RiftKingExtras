package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;

/** MelonClient capes for your own player (client-side: only you see them). Needs "Cape" on in the skin settings. */
public final class Capes {
    private Capes() {}

    static final String[] NAMES = {"Off", "Melon", "Rift", "Midnight", "MelonClient", "Galaxy", "Sunset", "Ocean", "Fire", "Checker", "Rainbow", "Cherry", "Lava", "Ice", "Pumpkin"};
    private static final String[] FILES = {"", "melon", "rift", "midnight", "classic", "galaxy", "sunset", "ocean", "fire", "checker", "rainbow", "cherry", "lava", "ice", "pumpkin"};
    private static final ClientAsset.Texture[] TEX = new ClientAsset.Texture[FILES.length];

    private static ClientAsset.Texture texture(int i) {
        if (TEX[i] == null) TEX[i] = new ClientAsset.ResourceTexture(Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "cape/" + FILES[i]),
                Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "textures/cape/" + FILES[i] + ".png"));
        return TEX[i];
    }

    public static PlayerSkin apply(AbstractClientPlayer player, PlayerSkin skin) {
        int c = MiscConfig.cape;
        if (c <= 0 || c >= FILES.length || skin == null || player != Minecraft.getInstance().player) return null;
        if (skin.cape() != null && !MiscConfig.capeOverride) return null; // keep a real cape unless asked
        ClientAsset.Texture t = texture(c);
        return new PlayerSkin(skin.body(), t, skin.elytra() != null ? skin.elytra() : t, skin.model(), skin.secure());
    }
}
