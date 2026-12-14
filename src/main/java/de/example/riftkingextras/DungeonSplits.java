package de.example.riftkingextras;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Dungeon splits: from chat, the times of blood door open, watcher done, boss entered and the end of the run, in a
 * small HUD; the fastest run per floor is saved and a new personal best is celebrated.
 */
public final class DungeonSplits {
    private DungeonSplits() {}

    private static long start, blood, watcher, boss, end;
    private static String floor = "";

    static void init() {
        ClientReceiveMessageEvents.GAME.register((m, overlay) -> {
            if (overlay) return;
            try {
                chat(ScoreboardModel.plain(m).trim());
            } catch (RuntimeException ignored) {
            }
        });
    }

    private static void reset() {
        start = blood = watcher = boss = end = 0;
    }

    private static void chat(String s) {
        long now = System.currentTimeMillis();
        if (s.startsWith("[NPC] Mort: Here, I found this map")) {
            reset();
            start = now;
            floor = DungeonScore.floor();
            return;
        }
        if (start == 0 || end != 0) return;
        if (blood == 0 && s.contains("The BLOOD DOOR has been opened")) blood = now;
        else if (watcher == 0 && s.startsWith("[BOSS] The Watcher: You have proven yourself")) watcher = now;
        else if (boss == 0 && s.startsWith("[BOSS] ") && !s.startsWith("[BOSS] The Watcher")) boss = now;
        else if (s.contains("EXTRA STATS")) {
            end = now;
            if (floor.isEmpty()) floor = DungeonScore.floor();
            long run = end - start;
            if (!floor.isEmpty() && FunConfig.c.dungeonSplits) {
                Long pb = FunConfig.c.dungeonPbs.get(floor);
                if (pb == null || run < pb) {
                    FunConfig.c.dungeonPbs.put(floor, run);
                    FunConfig.save();
                    if (pb != null) {
                        Titles.show("dpb", "New personal best on " + floor + ": " + SkyTimers.fmt(run), 0xFF55FF55, 4000, true);
                        ChatOut.send(Component.literal("\u00a7a[Melon] \u00a77New " + floor + " personal best: \u00a7f" + SkyTimers.fmt(run)
                                + " \u00a77(was " + SkyTimers.fmt(pb) + ")"));
                    }
                }
            }
        }
    }

    static void render(GuiGraphicsExtractor g, Minecraft mc, int[] used) {
        if (!FunConfig.c.dungeonSplits || start == 0) return;
        long now = System.currentTimeMillis();
        if (end != 0 && now - end > 60_000) return; // the result stays a minute
        if (end == 0 && !DungeonScore.inDungeon() && now - start > 20_000) return;
        List<String> lines = new ArrayList<>();
        lines.add("\u00a7cDungeon " + (floor.isEmpty() ? "" : floor));
        lines.add(split("Blood open", blood));
        lines.add(split("Watcher done", watcher));
        lines.add(split("Boss", boss));
        long run = (end == 0 ? now : end) - start;
        Long pb = FunConfig.c.dungeonPbs.get(floor);
        lines.add("\u00a7fRun: \u00a7e" + SkyTimers.fmt(run) + (pb == null ? "" : " \u00a77(PB " + SkyTimers.fmt(pb) + ")"));
        int w = 0;
        for (String l : lines) w = Math.max(w, mc.font.width(l));
        int h = lines.size() * 10 + 6;
        int corner = Math.max(0, Math.min(3, FunConfig.c.qTimersCorner));
        int[] p = FunHud.corner(g, corner, w + 8, h, used[corner]);
        ClientSettingsScreen.fillRound(g, p[0], p[1], p[0] + w + 8, p[1] + h, 3, 0x90101519);
        for (int i = 0; i < lines.size(); i++) g.text(mc.font, lines.get(i), p[0] + 4, p[1] + 4 + i * 10, 0xFFFFFFFF, true);
        used[corner] += h + 4;
    }

    private static String split(String label, long at) {
        return "\u00a77" + label + ": " + (at == 0 ? "\u00a78-" : "\u00a7f" + SkyTimers.fmt(at - start));
    }
}
