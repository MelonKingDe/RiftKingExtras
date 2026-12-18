package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Two small HUDs:
 * - Purse graph: your purse over the last hour as a line, with what you made and the coins per hour.
 * - Kill counter: mobs you killed this session by type, with kills per hour.
 */
public final class CoinGraph {
    private CoinGraph() {}

    private static final int SAMPLES = 120; // one every 30 s: one hour
    private static final long[] PURSE = new long[SAMPLES];
    private static int count = 0, head = 0;
    private static long lastSample = 0;

    private static final Map<String, Integer> KILLS = new LinkedHashMap<>();
    private static int total = 0;
    private static long firstKill = 0;

    static void kill(String type) {
        KILLS.merge(type, 1, Integer::sum);
        total++;
        if (firstKill == 0) firstKill = System.currentTimeMillis();
    }

    static int total() {
        return total;
    }

    static Map<String, Integer> kills() {
        return KILLS;
    }

    static void reset() {
        KILLS.clear();
        total = 0;
        firstKill = 0;
        count = 0;
    }

    private static void sample() {
        long now = System.currentTimeMillis();
        if (now - lastSample < 30_000) return;
        long p = SessionStats.purse();
        if (p < 0) return;
        lastSample = now;
        PURSE[head] = p;
        head = (head + 1) % SAMPLES;
        count = Math.min(SAMPLES, count + 1);
    }

    static void render(GuiGraphicsExtractor g, Minecraft mc, int[] used) {
        if (!SkyBlockState.onSkyBlock) return;
        int corner = Math.max(0, Math.min(3, FunConfig.c.qTimersCorner));
        if (FunConfig.c.purseGraph) {
            sample();
            if (count >= 2) {
                int w = 120, h = 46;
                int[] p = FunHud.corner(g, corner, w, h, used[corner]);
                ClientSettingsScreen.fillRound(g, p[0], p[1], p[0] + w, p[1] + h, 3, 0x90101519);
                long min = Long.MAX_VALUE, max = Long.MIN_VALUE;
                for (int i = 0; i < count; i++) {
                    long v = PURSE[(head - count + i + SAMPLES) % SAMPLES];
                    min = Math.min(min, v);
                    max = Math.max(max, v);
                }
                long first = PURSE[(head - count + SAMPLES) % SAMPLES], last = PURSE[(head - 1 + SAMPLES) % SAMPLES];
                long gain = last - first;
                double hours = (count - 1) * 30 / 3600.0;
                String top = "\u00a76Purse \u00a7" + (gain >= 0 ? "a+" : "c") + ProfileViewerScreen.big(gain) + (hours > 0.05 ? " \u00a77(" + ProfileViewerScreen.big(gain / hours) + "/h)" : "");
                g.text(mc.font, top, p[0] + 4, p[1] + 4, 0xFFFFFFFF, true);
                int gx = p[0] + 4, gy = p[1] + 16, gw = w - 8, gh = h - 20;
                g.fill(gx, gy + gh, gx + gw, gy + gh + 1, 0x40FFFFFF);
                long span = Math.max(1, max - min);
                int lineColor = gain >= 0 ? 0xFF55FF55 : 0xFFFF5555;
                int prevX = -1, prevY = -1;
                for (int i = 0; i < count; i++) {
                    long v = PURSE[(head - count + i + SAMPLES) % SAMPLES];
                    int x = gx + (int) Math.round(i * (gw - 1) / (double) (SAMPLES - 1));
                    int y = gy + gh - 1 - (int) Math.round((v - min) * (gh - 1) / (double) span);
                    if (prevX >= 0) { // a simple line: fill the columns between the points
                        for (int xx = prevX; xx <= x; xx++) {
                            int yy = prevY + (x == prevX ? 0 : (y - prevY) * (xx - prevX) / (x - prevX));
                            g.fill(xx, Math.min(yy, prevY == yy ? yy : yy), xx + 1, yy + 1, lineColor);
                            g.fill(xx, yy + 1, xx + 1, gy + gh, (lineColor & 0x00FFFFFF) | 0x22000000);
                        }
                    }
                    prevX = x;
                    prevY = y;
                }
                used[corner] += h + 4;
            }
        }
        if (FunConfig.c.killCounter && total > 0) {
            List<String> lines = new ArrayList<>();
            double hours = Math.max(1 / 60.0, (System.currentTimeMillis() - firstKill) / 3_600_000.0);
            lines.add("\u00a7cKills \u00a7f" + total + " \u00a77(" + Math.round(total / hours) + "/h)");
            List<Map.Entry<String, Integer>> top = new ArrayList<>(KILLS.entrySet());
            top.sort((a, b) -> b.getValue() - a.getValue());
            for (int i = 0; i < Math.min(5, top.size()); i++) lines.add("\u00a77" + top.get(i).getKey() + ": \u00a7f" + top.get(i).getValue());
            int w = 0;
            for (String l : lines) w = Math.max(w, mc.font.width(l));
            int h = lines.size() * 10 + 6;
            int[] p = FunHud.corner(g, corner, w + 8, h, used[corner]);
            ClientSettingsScreen.fillRound(g, p[0], p[1], p[0] + w + 8, p[1] + h, 3, 0x90101519);
            for (int i = 0; i < lines.size(); i++) g.text(mc.font, lines.get(i), p[0] + 4, p[1] + 4 + i * 10, 0xFFFFFFFF, true);
            used[corner] += h + 4;
        }
    }
}
