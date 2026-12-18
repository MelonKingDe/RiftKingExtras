package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

import java.util.Locale;

/**
 * This session at a glance (/mc session): time on SkyBlock, coins and motes gained (from the sidebar), rare drops,
 * sea creatures, slayer bosses and achievements, with coins per hour.
 */
public final class SessionStats {
    private SessionStats() {}

    private static final long GAME_START = System.currentTimeMillis();
    private static long playMs = 0, lastTick = 0;
    private static long purseStart = -1, purseNow = -1, motesStart = -1, motesNow = -1;
    static int drops = 0, achievements = 0;
    private static int ticks = 0;

    private static long number(String s) {
        String d = s.replaceAll("\\(.*\\)", "").replaceAll("[^0-9]", "");
        return d.isEmpty() || d.length() > 15 ? -1 : Long.parseLong(d);
    }

    static void tick(Minecraft mc) {
        if (mc.player == null || ++ticks % 20 != 0) return;
        long now = System.currentTimeMillis();
        if (SkyBlockState.onSkyBlock && lastTick > 0) playMs += Math.min(5_000, now - lastTick);
        lastTick = now;
        try {
            ScoreboardReader.Board b = ScoreboardReader.read(mc);
            if (b == null) return;
            for (Component l : b.lines()) {
                String s = ScoreboardModel.plain(l).trim();
                if (s.startsWith("Purse:") || s.startsWith("Piggy:")) {
                    long v = number(s.substring(s.indexOf(':') + 1));
                    if (v >= 0) {
                        if (purseStart < 0) purseStart = v;
                        purseNow = v;
                    }
                }
                if (s.startsWith("Motes:")) {
                    long v = number(s.substring(s.indexOf(':') + 1));
                    if (v >= 0) {
                        if (motesStart < 0) motesStart = v;
                        motesNow = v;
                    }
                }
            }
        } catch (RuntimeException ignored) {
        }
    }

    static long playMs() {
        return playMs;
    }

    /** The purse as last read from the scoreboard, -1 if unknown. */
    static long purse() {
        return purseNow;
    }

    static long coins() {
        return purseStart < 0 ? 0 : purseNow - purseStart;
    }

    static long motes() {
        return motesStart < 0 ? 0 : motesNow - motesStart;
    }

    /** The /mc session screen. */
    public static class SessionScreen extends Screen {
        private final Screen parent;

        public SessionScreen(Screen parent) {
            super(Component.literal("Session"));
            this.parent = parent;
        }

        @Override
        public void onClose() {
            this.minecraft.gui.setScreen(parent);
        }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float delta = g.partialTicks();
            super.extractBackground(g);
            int pw = Math.min(this.width - 20, 360), ph = 200;
            int px = (this.width - pw) / 2, py = (this.height - ph) / 2;
            int accent = Theme.accent();
            Font font = this.font;
            ClientSettingsScreen.fillRound(g, px, py, px + pw, py + ph, 8, 0xD005080A);
            ClientSettingsScreen.outlineRound(g, px, py, px + pw, py + ph, 8, 0x40FFFFFF);
            Matrix3x2fStack pose = g.pose();
            pose.pushMatrix();
            pose.translate(px + 14, py + 12);
            pose.scale(1.5f, 1.5f);
            g.text(font, Theme.label("THIS SESSION"), 0, 0, 0xFFFFFFFF, !Theme.rind());
            pose.popMatrix();
            long total = System.currentTimeMillis() - GAME_START;
            g.text(font, "game open " + TrackerHud.fmtHms(total), px + pw - 14 - font.width("game open " + TrackerHud.fmtHms(total)), py + 15, 0xFF8A949B, false);
            double hours = Math.max(1 / 60.0, playMs / 3_600_000.0);
            String[][] tiles = {
                    {"On SkyBlock", TrackerHud.fmtHms(playMs)},
                    {"Coins", (coins() >= 0 ? "+" : "") + TrackerHud.fmt(coins())},
                    {"Coins / hour", TrackerHud.fmt(Math.round(coins() / hours))},
                    {"Motes", (motes() >= 0 ? "+" : "") + TrackerHud.fmt(motes())},
                    {"Rare drops", String.valueOf(drops)},
                    {"Sea creatures", String.valueOf(FishingHelper.sessionCount())},
                    {"Slayer bosses", String.valueOf(SlayerHelper.sessionCount())},
                    {"Achievements", String.valueOf(achievements)}};
            int tw = (pw - 36) / 2, th = 32;
            for (int i = 0; i < tiles.length; i++) {
                int tx = px + 14 + (i % 2) * (tw + 8), ty = py + 38 + (i / 2) * (th + 6);
                ClientSettingsScreen.fillRound(g, tx, ty, tx + tw, ty + th, 5, 0x18FFFFFF);
                g.text(font, tiles[i][0].toUpperCase(Locale.ROOT), tx + 7, ty + 5, accent, false);
                pose.pushMatrix();
                pose.translate(tx + 7, ty + 16);
                pose.scale(1.3f, 1.3f);
                g.text(font, tiles[i][1], 0, 0, 0xFFFFFFFF, true);
                pose.popMatrix();
            }
        }
    }
}
