package de.example.riftkingextras;

import com.google.gson.JsonObject;

/** Senither weight (approximation of the well-known public formula): skills, slayers and dungeons. */
final class Weight {
    private Weight() {}

    private static final Object[][] SKILLS = {{"MINING", 1.18207448, 259634.0}, {"FORAGING", 1.232826, 259634.0}, {"ENCHANTING", 0.96976583, 882758.0},
            {"FARMING", 1.217848139, 220689.0}, {"COMBAT", 1.15797687, 275862.0}, {"FISHING", 1.406418, 88274.0}, {"ALCHEMY", 1.0, 1103448.0},
            {"TAMING", 1.14744, 441379.0}};
    private static final Object[][] SLAYERS = {{"zombie", 2208.0, 0.15}, {"spider", 2118.0, 0.08}, {"wolf", 1962.0, 0.015}, {"enderman", 1430.0, 0.017}};
    private static final double SKILL_MAX_XP = 55_172_425, CATA_MAX_XP = 569_809_640;

    static double senither(JsonObject me) {
        double total = 0;
        JsonObject xp = ProfileViewerScreen.obj(me, "player_data", "experience");
        for (Object[] s : SKILLS) {
            double x = ProfileViewerScreen.num(xp, "SKILL_" + s[0]);
            double lv = Math.min(50, ProfileViewerScreen.level(x, ProfileViewerScreen.SKILL_XP, 50));
            double exp = (double) s[1], div = (double) s[2];
            total += Math.pow(lv * 10, 0.5 + exp + lv / 100) / 1250;
            if (x > SKILL_MAX_XP) total += Math.pow((x - SKILL_MAX_XP) / div, 0.968);
        }
        JsonObject bosses = ProfileViewerScreen.obj(me, "slayer", "slayer_bosses");
        for (Object[] s : SLAYERS) {
            double x = ProfileViewerScreen.num(ProfileViewerScreen.obj(bosses, (String) s[0]), "xp");
            double div = (double) s[1], mod = (double) s[2];
            if (x <= 1_000_000) total += x / div;
            else {
                total += 1_000_000 / div;
                double rest = x - 1_000_000, m = mod;
                while (rest > 0) {
                    double step = Math.min(1_000_000, rest);
                    total += Math.pow(step / (div * (1.5 + m)), 0.942);
                    rest -= step;
                    m += mod;
                }
            }
        }
        JsonObject d = ProfileViewerScreen.obj(me, "dungeons");
        double cx = ProfileViewerScreen.num(ProfileViewerScreen.obj(d, "dungeon_types", "catacombs"), "experience");
        total += dungeon(cx, 0.0002149604615);
        for (String c : new String[]{"healer", "mage", "berserk", "archer", "tank"})
            total += dungeon(ProfileViewerScreen.num(ProfileViewerScreen.obj(d, "player_classes", c), "experience"), 0.0000045254834);
        return total;
    }

    private static double dungeon(double xp, double mult) {
        double lv = ProfileViewerScreen.level(xp, ProfileViewerScreen.CATA_XP, 50);
        double base = Math.pow(lv, 4.5) * mult;
        if (xp <= CATA_MAX_XP) return base;
        double split = CATA_MAX_XP / (Math.pow(50, 4.5) * mult) / 4;
        return base + Math.pow((xp - CATA_MAX_XP) / split, 0.968);
    }
}
