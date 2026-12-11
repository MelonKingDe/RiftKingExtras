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
    private static final Identifier MELON = Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "textures/gui/melon.png");
    private static final float ICON_H = 9f, GAP = 1f;

    private NametagIcon() {}

    /** name -> last time the icon was drawn on a text display nametag of that player. */
    private static final java.util.Map<String, Long> ON_DISPLAY = new java.util.concurrent.ConcurrentHashMap<>();

    private static String plain(net.minecraft.util.FormattedCharSequence seq) {
        StringBuilder sb = new StringBuilder();
        seq.accept((i, style, cp) -> {
            sb.appendCodePoint(cp);
            return true;
        });
        return sb.toString();
    }

    /**
     * Text display nametags (Hypixel): the icon goes left of the line with the name of a MelonClient user, in the text
     * display's own coordinates, so it moves exactly like the text. Called at the end of the text display rendering.
     */
    public static void submitText(net.minecraft.client.renderer.entity.state.TextDisplayEntityRenderState state, PoseStack pose,
                                  SubmitNodeCollector collector, int light) {
        if (!MiscConfig.nametagIcon || state.cachedInfo == null || state.textRenderState == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        String me = mc.player.getName().getString();
        var lines = state.cachedInfo.lines();
        if (lines.isEmpty() || lines.size() > 4) return;
        int width = state.cachedInfo.width();
        for (int i = 0; i < lines.size(); i++) {
            String text = plain(lines.get(i).contents());
            String who = null;
            for (String w : text.split("[^A-Za-z0-9_]+")) {
                if (w.length() < 3 || w.length() > 16) continue;
                if (w.equalsIgnoreCase(me) || RkeUsers.isUser(w)) {
                    who = w;
                    break;
                }
            }
            if (who == null) continue;
            ON_DISPLAY.put(who.toLowerCase(java.util.Locale.ROOT), System.currentTimeMillis());
            boolean melon = Theme.melon();
            Identifier tex = melon ? MELON : CRYSTAL;
            float iconW = melon ? ICON_H : ICON_H * 64f / 80f;
            int lw = lines.get(i).width();
            byte flags = state.textRenderState.flags();
            net.minecraft.world.entity.Display.TextDisplay.Align align = net.minecraft.world.entity.Display.TextDisplay.getAlign(flags);
            float lineX = align == net.minecraft.world.entity.Display.TextDisplay.Align.LEFT ? 0
                    : align == net.minecraft.world.entity.Display.TextDisplay.Align.RIGHT ? width - lw : width / 2f - lw / 2f;
            float x1 = lineX - GAP, x0 = x1 - iconW;
            float y0 = i * 10f - 0.5f, y1 = y0 + ICON_H;
            boolean seeThrough = (flags & 2) != 0;
            RenderType type = seeThrough ? RenderTypes.textSeeThrough(tex) : RenderTypes.text(tex);
            collector.submitCustomGeometry(pose, type, (p, consumer) -> {
                consumer.addVertex(p, x0, y0, 0.01f).setColor(-1).setUv(0f, 0f).setLight(light);
                consumer.addVertex(p, x0, y1, 0.01f).setColor(-1).setUv(0f, 1f).setLight(light);
                consumer.addVertex(p, x1, y1, 0.01f).setColor(-1).setUv(1f, 1f).setLight(light);
                consumer.addVertex(p, x1, y0, 0.01f).setColor(-1).setUv(1f, 0f).setLight(light);
                // back side too (the text display may be seen from behind)
                consumer.addVertex(p, x1, y0, 0.01f).setColor(-1).setUv(1f, 0f).setLight(light);
                consumer.addVertex(p, x1, y1, 0.01f).setColor(-1).setUv(1f, 1f).setLight(light);
                consumer.addVertex(p, x0, y1, 0.01f).setColor(-1).setUv(0f, 1f).setLight(light);
                consumer.addVertex(p, x0, y0, 0.01f).setColor(-1).setUv(0f, 0f).setLight(light);
            });
            return;
        }
    }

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
        // Hypixel shows nametags as text displays: the icon is drawn there, not here
        Long shown = ON_DISPLAY.get(player.getName().getString().toLowerCase(java.util.Locale.ROOT));
        if (shown != null && System.currentTimeMillis() - shown < 500) return;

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
