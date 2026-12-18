package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** /mc stats: your session and records on one page: playtime, coins, kills, deaths, rare drops, best runs, forge. */
public class StatsScreen extends Screen {
    private final Screen parent;

    public StatsScreen(Screen parent) {
        super(Component.literal("Stats"));
        this.parent = parent;
    }

    private record Card(String title, int color, List<String> lines) {}

    private List<Card> cards() {
        List<Card> out = new ArrayList<>();
        long play = SessionStats.playMs();
        long coins = SessionStats.coins();
        double hours = Math.max(1 / 60.0, play / 3_600_000.0);
        out.add(new Card("Session", 0xFF2BD67B, List.of(
                "Playtime: " + SkyTimers.fmt(play),
                "Coins: " + (coins >= 0 ? "+" : "") + ProfileViewerScreen.big(coins),
                "Coins per hour: " + ProfileViewerScreen.big(coins / hours),
                "Deaths: " + MarketAlerts.deaths())));
        List<String> k = new ArrayList<>();
        k.add("Total: " + CoinGraph.total() + (CoinGraph.total() > 0 ? "  (" + Math.round(CoinGraph.total() / hours) + "/h)" : ""));
        List<Map.Entry<String, Integer>> top = new ArrayList<>(CoinGraph.kills().entrySet());
        top.sort((a, b) -> b.getValue() - a.getValue());
        for (int i = 0; i < Math.min(4, top.size()); i++) k.add(top.get(i).getKey() + ": " + top.get(i).getValue());
        if (!FunConfig.c.killCounter) k.add("(turn on the kill counter)");
        out.add(new Card("Kills", 0xFFFF5555, k));
        List<String> d = new ArrayList<>();
        for (int i = 0; i < Math.min(5, FunConfig.c.drops.size()); i++) {
            String[] p = FunConfig.c.drops.get(i).split("\\|", 3);
            if (p.length == 3) d.add(p[0] + "  " + p[2]);
        }
        if (d.isEmpty()) d.add("No rare drops logged yet");
        out.add(new Card("Latest rare drops", 0xFFC08AFF, d));
        List<String> pb = new ArrayList<>();
        List<Map.Entry<String, Long>> runs = new ArrayList<>(FunConfig.c.dungeonPbs.entrySet());
        runs.sort(Map.Entry.comparingByKey());
        for (Map.Entry<String, Long> e : runs) pb.add(e.getKey() + ": " + SkyTimers.fmt(e.getValue()));
        if (pb.isEmpty()) pb.add("No runs timed yet");
        out.add(new Card("Best runs", 0xFFFFAA00, pb));
        List<String> f = new ArrayList<>();
        long now = System.currentTimeMillis();
        for (String e : FunConfig.c.forgeTimers) {
            String[] p = e.split("\\|");
            if (p.length < 2) continue;
            long left;
            try {
                left = Long.parseLong(p[1]) - now;
            } catch (NumberFormatException ex) {
                continue;
            }
            f.add(p[0] + ": " + (left <= 0 ? "Ready" : SkyTimers.fmt(left)));
        }
        if (f.isEmpty()) f.add("Open The Forge once");
        out.add(new Card("Forge", 0xFF55C8FF, f));
        return out;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float delta = g.partialTicks();
        super.extractBackground(g);
        List<Card> cards = cards();
        int cols = this.width > 520 ? 3 : 2;
        int cw = Math.min(170, (this.width - 40 - (cols - 1) * 10) / cols);
        int x0 = (this.width - (cols * cw + (cols - 1) * 10)) / 2, y0 = 34;
        String title = "MelonClient stats";
        g.text(this.font, title, this.width / 2 - this.font.width(title) / 2, 14, 0xFFFFFFFF, true);
        int[] colY = new int[cols];
        for (int i = 0; i < cards.size(); i++) {
            Card c = cards.get(i);
            int col = 0;
            for (int j = 1; j < cols; j++) if (colY[j] < colY[col]) col = j;
            int x = x0 + col * (cw + 10), y = y0 + colY[col];
            int h = 22 + c.lines.size() * 11;
            ClientSettingsScreen.fillRound(g, x, y, x + cw, y + h, 6, 0xE0101418);
            ClientSettingsScreen.outlineRound(g, x, y, x + cw, y + h, 6, 0x30FFFFFF);
            g.fill(x + 8, y + 7, x + 11, y + 15, c.color);
            g.text(this.font, c.title, x + 15, y + 7, 0xFFFFFFFF, false);
            for (int l = 0; l < c.lines.size(); l++)
                g.text(this.font, this.font.plainSubstrByWidth(c.lines.get(l), cw - 16), x + 8, y + 22 + l * 11, 0xFFB8C0C6, false);
            colY[col] += h + 10;
        }
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }
}
