package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Garden alerts (a new visitor, a pest has appeared and in which plot) and a window title that shows where you are
 * ("MelonClient - The Rift: Wizard Tower").
 */
public final class GardenAlerts {
    private GardenAlerts() {}

    private static final Pattern VISITOR = Pattern.compile("^(.+) has arrived on your Garden!$");
    private static final Pattern PEST = Pattern.compile("^ൠ (?:A Pest|\\d+ Pests) (?:has|have) appeared in (?:the )?(Plot - .+?)!?$");
    private static final Pattern PEST2 = Pattern.compile("^(?:GROSS|EWW|YUCK)! (?:A Pest|\\d+ Pests) (?:has|have) appeared in (Plot - .+?)!?$");

    static void onChat(String raw) {
        if (raw == null || !MiscConfig.gardenAlerts) return;
        String t = raw.replaceAll("§.", "").trim();
        Matcher v = VISITOR.matcher(t);
        if (v.matches()) Titles.show("visitor", "Visitor: " + v.group(1), 0xFF55FF55, 2500, true);
        Matcher p = PEST.matcher(t);
        if (!p.matches()) p = PEST2.matcher(t);
        if (p.matches()) Titles.show("pest", "PEST in " + p.group(1), 0xFFFF5555, 3000, true);
        else if (t.contains("Pest") && t.contains("appeared")) Titles.show("pest", "PEST!", 0xFFFF5555, 3000, true);
    }

    private static int ticks = 0;
    private static String lastTitle = "";

    static void tick(Minecraft mc) {
        if (!MiscConfig.windowTitle || ++ticks % 40 != 0) return;
        String title = "MelonClient";
        if (mc.player != null && SkyBlockState.onSkyBlock) {
            String where = "SkyBlock";
            try {
                ScoreboardReader.Board b = ScoreboardReader.read(mc);
                if (b != null) for (Component l : b.lines()) {
                    String s = ScoreboardModel.plain(l).trim();
                    if (s.startsWith("⏣") || s.startsWith("ф")) {
                        where = s.substring(1).trim();
                        break;
                    }
                }
            } catch (RuntimeException ignored) {
            }
            title += " - " + (SkyBlockState.inRift ? "The Rift: " : "") + where;
        } else if (mc.getConnection() != null) title += " - Multiplayer";
        if (!title.equals(lastTitle) || ticks % 400 == 0) {
            lastTitle = title;
            try {
                mc.getWindow().setTitle(title);
            } catch (RuntimeException ignored) {
            }
        }
    }
}
