package de.example.riftkingextras;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Kuudra splits: supplies, build, fight and the whole run from Elle's chat lines, with your best time per tier. */
public final class KuudraSplits {
    private KuudraSplits() {}

    private static final Pattern TIER = Pattern.compile("Kuudra's Hollow \\(T(\\d)\\)");
    private static long start, supplies, build, end;
    private static String tier = "";

    static void init() {
        ClientReceiveMessageEvents.GAME.register((m, overlay) -> {
            if (overlay) return;
            try {
                chat(ScoreboardModel.plain(m).trim());
            } catch (RuntimeException ignored) {
            }
        });
    }

    private static String readTier() {
        try {
            ScoreboardReader.Board b = ScoreboardReader.read(Minecraft.getInstance());
            if (b != null) for (Component l : b.lines()) {
                Matcher m = TIER.matcher(ScoreboardModel.plain(l));
                if (m.find()) return "T" + m.group(1);
            }
        } catch (RuntimeException ignored) {
        }
        return "";
    }

    private static void chat(String s) {
        long now = System.currentTimeMillis();
        if (s.startsWith("[NPC] Elle: Okay adventurers, I will go and fish up Kuudra")) {
            start = now;
            supplies = build = end = 0;
            tier = readTier();
            return;
        }
        if (start == 0 || end != 0) return;
        if (supplies == 0 && s.startsWith("[NPC] Elle: OMG! Great work collecting my supplies")) supplies = now;
        else if (build == 0 && s.startsWith("[NPC] Elle: Phew! The Ballista is finally ready")) build = now;
        else if (s.contains("KUUDRA DOWN")) {
            end = now;
            long run = end - start;
            if (!tier.isEmpty() && FunConfig.c.dungeonSplits) {
                Long pb = FunConfig.c.dungeonPbs.get("Kuudra " + tier);
                if (pb == null || run < pb) {
                    FunConfig.c.dungeonPbs.put("Kuudra " + tier, run);
                    FunConfig.save();
                    if (pb != null) Titles.show("kpb", "New Kuudra " + tier + " personal best: " + SkyTimers.fmt(run), 0xFF55FF55, 4000, true);
                }
            }
        }
    }

    static void render(GuiGraphicsExtractor g, Minecraft mc, int[] used) {
        if (!FunConfig.c.dungeonSplits || start == 0) return;
        long now = System.currentTimeMillis();
        if (end != 0 && now - end > 60_000) return;
        if (end == 0 && now - start > 30 * 60_000) return;
        List<String> lines = new ArrayList<>();
        lines.add("\u00a76Kuudra " + tier);
        lines.add("\u00a77Supplies: " + (supplies == 0 ? "\u00a78-" : "\u00a7f" + SkyTimers.fmt(supplies - start)));
        lines.add("\u00a77Build: " + (build == 0 ? "\u00a78-" : "\u00a7f" + SkyTimers.fmt(build - start)));
        long run = (end == 0 ? now : end) - start;
        Long pb = FunConfig.c.dungeonPbs.get("Kuudra " + tier);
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
}
