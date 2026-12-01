package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2fStack;

import java.util.List;

/** The stalking HUD: one row per player with a status dot, the name, where he is and since when. */
public final class StalkHud {
    private static final int W = 200, ROW = 22;
    private static final int PURPLE = 0xFFB060FF;

    private StalkHud() {}

    private static int rows() {
        return Math.max(1, StalkConfig.names.size());
    }

    static int width() { return W; }
    static int height() { return TrackerHud.HEADER_H + rows() * ROW + 4; }
    static int scaledWidth() { return (int) Math.ceil(width() * StalkConfig.scale); }
    static int scaledHeight() { return (int) Math.ceil(height() * StalkConfig.scale); }

    static void render(GuiGraphicsExtractor graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (!StalkConfig.enabled || mc.player == null) return;
        if (mc.gui.screen() instanceof HudEditScreen e && e.kind() == HudKind.STALK) return;
        int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();
        draw(graphics, HudKind.STALK.clampX(sw, StalkConfig.x), HudKind.STALK.clampY(sh, StalkConfig.y));
    }

    static void draw(GuiGraphicsExtractor g, int x, int y) {
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(StalkConfig.scale, StalkConfig.scale);
        drawContent(g);
        pose.popMatrix();
    }

    private static String ago(long ms) {
        long min = Math.max(0, (System.currentTimeMillis() - ms) / 60000);
        if (min < 1) return "just now";
        if (min < 60) return min + "m";
        if (min < 1440) return (min / 60) + "h " + (min % 60) + "m";
        return (min / 1440) + "d";
    }

    private static void drawContent(GuiGraphicsExtractor g) {
        Font font = Minecraft.getInstance().font;
        int w = W, h = height();
        TrackerHud.rrect(g, 0, 0, w, h, 0xCC0E0E14);
        TrackerHud.border(g, 0, 0, w, h, 0x33FFFFFF);
        GlowBorder.decorate(g, 0, 0, w, h, "stalk");

        TrackerHud.brand(g, font, 8, 4);
        TrackerHud.right(g, font, "STALKING", w - 8, 4, TrackerHud.MUTED);
        TrackerHud.rect(g, 6, TrackerHud.HEADER_H - 2, w - 6, TrackerHud.HEADER_H - 1, 0x22FFFFFF);

        int cx = TrackerHud.PAD, cx2 = w - TrackerHud.PAD;
        int cy = TrackerHud.HEADER_H;
        List<Stalker.Info> infos = Stalker.infos();

        if (infos.isEmpty()) {
            boolean editor = Minecraft.getInstance().gui.screen() != null;
            g.text(font, editor ? "Player  -  SkyBlock - Hub" : "No players set (/rke stalk)", cx + 8, cy + 7, TrackerHud.MUTED, false);
            return;
        }
        String problem = Stalker.keyProblem();
        for (Stalker.Info info : infos) {
            int color = switch (info.state) {
                case ONLINE -> TrackerHud.GREEN;
                case OFFLINE -> TrackerHud.RED;
                default -> TrackerHud.MUTED;
            };
            TrackerHud.rrect(g, cx, cy, cx2, cy + ROW - 2, TrackerHud.withAlpha(color, 0x1A));
            TrackerHud.rect(g, cx, cy + 1, cx + 3, cy + ROW - 3, color);

            // status dot and name
            TrackerHud.rrect(g, cx + 8, cy + 3, cx + 13, cy + 8, color);
            g.text(font, info.name, cx + 17, cy + 2, 0xFFFFFFFF, true);

            String status;
            int statusColor = TrackerHud.LIGHT;
            if (info.state == Stalker.State.ONLINE) {
                status = info.where;
            } else if (info.state == Stalker.State.OFFLINE) {
                status = "Offline";
                statusColor = TrackerHud.MUTED;
            } else if (!problem.isEmpty()) {
                status = problem;
                statusColor = TrackerHud.RED;
            } else if (!info.error.isEmpty()) {
                status = info.error;
                statusColor = TrackerHud.RED;
            } else {
                status = "checking...";
                statusColor = TrackerHud.MUTED;
            }
            int maxW = cx2 - 5 - (cx + 8);
            String since = info.sinceMs > 0 ? ago(info.sinceMs) : "";
            if (!since.isEmpty()) {
                TrackerHud.right(g, font, since, cx2 - 5, cy + 2, TrackerHud.MUTED);
            }
            String shown = status;
            while (font.width(shown) > maxW && shown.length() > 4) shown = shown.substring(0, shown.length() - 2);
            if (!shown.equals(status)) shown = shown + ".";
            g.text(font, shown, cx + 8, cy + 11, statusColor, false);
            cy += ROW;
        }
    }
}
