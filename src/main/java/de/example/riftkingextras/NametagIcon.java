package de.example.riftkingextras;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The MelonClient melon (or the RKE crystal in the Rift theme) left of the nametag of players that use the mod (you yourself and everyone in users.txt). Drawn in
 * the same place and the same way as the vanilla nametag (billboard, see-through unless sneaking).
 */
public final class NametagIcon {
    private static final Identifier CRYSTAL = Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "textures/gui/crystal.png");
    private static final Identifier MELON = Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "textures/gui/nametag_melon.png");
    private static final float ICON_H = 9f, GAP = 1f;

    private NametagIcon() {}

    public static void submit(EntityRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!MiscConfig.nametagIcon || !(state instanceof AvatarRenderState avatar)) return;
        Component tag = state.nameTag;
        Vec3 attachment = state.nameTagAttachment;
        if (tag == null || attachment == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity entity = mc.level.getEntity(avatar.id);
        if (!(entity instanceof Player player)) return;
        boolean self = mc.player != null && player.getId() == mc.player.getId();
        if (!self && !RkeUsers.isUser(player.getName().getString())) return;

        boolean melon = Theme.melon();
        Identifier tex = melon ? MELON : CRYSTAL;
        float ICON_W = melon ? ICON_H : ICON_H * 64f / 80f;
        float half = mc.font.width(tag) / 2f;
        float x1 = -half - GAP, x0 = x1 - ICON_W;
        // a line below the name (SkyBlock: health or rift time) pushes the name up by 9 * 1.15 font pixels
        float lift = avatar.scoreText != null ? -9f * 1.15f : 0f;
        float y0 = -0.5f + lift, y1 = y0 + ICON_H;
        int light = state.lightCoords;
        RenderType type = state.isDiscrete ? RenderTypes.text(tex) : RenderTypes.textSeeThrough(tex);

        pose.pushPose();
        pose.translate(attachment.x, attachment.y + 0.5, attachment.z);
        pose.mulPose(camera.orientation);
        pose.scale(0.025F, -0.025F, 0.025F);
        collector.submitCustomGeometry(pose, type, (p, consumer) -> {
            consumer.addVertex(p, x0, y0, 0f).setColor(-1).setUv(0f, 0f).setLight(light);
            consumer.addVertex(p, x0, y1, 0f).setColor(-1).setUv(0f, 1f).setLight(light);
            consumer.addVertex(p, x1, y1, 0f).setColor(-1).setUv(1f, 1f).setLight(light);
            consumer.addVertex(p, x1, y0, 0f).setColor(-1).setUv(1f, 0f).setLight(light);
        });
        pose.popPose();
    }
}
