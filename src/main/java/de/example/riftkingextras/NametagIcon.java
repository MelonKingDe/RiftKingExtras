package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.objects.AtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

/**
 * The MelonClient melon (or the RKE crystal in the Rift theme) in front of the nametag of players that use the mod
 * (you yourself and everyone in users.txt). The icon is a sprite inside the name text itself, so it moves exactly
 * with the nametag in every direction.
 */
public final class NametagIcon {
    private static final Identifier GUI_ATLAS = Identifier.withDefaultNamespace("gui");
    private static final Identifier MELON = Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "nametag_melon");
    private static final Identifier CRYSTAL = Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "nametag_crystal");

    private NametagIcon() {}

    /** The display name with the icon in front, or null when this player gets none. */
    public static Component decorate(Player player, Component name) {
        if (!MiscConfig.nametagIcon || name == null || !player.level().isClientSide()) return null;
        Minecraft mc = Minecraft.getInstance();
        boolean self = mc.player != null && player.getUUID().equals(mc.player.getUUID());
        if (!self && !RkeUsers.isUser(player.getName().getString())) return null;
        MutableComponent icon = Component.object(new AtlasSprite(GUI_ATLAS, Theme.melon() ? MELON : CRYSTAL)).withStyle(net.minecraft.ChatFormatting.WHITE);
        return Component.empty().append(icon).append(Component.literal(" ")).append(name);
    }
}
