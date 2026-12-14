package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Dungeon score estimate: skill, explore, time and bonus from the sidebar and the tab list (cleared rooms, secrets,
 * crypts, deaths, puzzles, mimic), with an alert at 270 (S) and 300 (S+). Also solves Trivia: wrong answers are greyed
 * out in chat.
 */
public final class DungeonScore {
    private DungeonScore() {}

    // floor: secrets percentage needed, time limit in seconds
    private static final Map<String, int[]> FLOORS = Map.ofEntries(
            Map.entry("E", new int[]{30, 1200}), Map.entry("F1", new int[]{30, 600}), Map.entry("F2", new int[]{40, 600}),
            Map.entry("F3", new int[]{50, 600}), Map.entry("F4", new int[]{60, 720}), Map.entry("F5", new int[]{70, 600}),
            Map.entry("F6", new int[]{85, 720}), Map.entry("F7", new int[]{100, 840}), Map.entry("M1", new int[]{100, 480}),
            Map.entry("M2", new int[]{100, 480}), Map.entry("M3", new int[]{100, 480}), Map.entry("M4", new int[]{100, 480}),
            Map.entry("M5", new int[]{100, 480}), Map.entry("M6", new int[]{100, 600}), Map.entry("M7", new int[]{100, 840}));
    private static final Pattern FLOOR = Pattern.compile("The Catacombs \\(([EFM]\\d?)\\)");
    private static final Pattern TIME = Pattern.compile("Time Elapsed: (?:(\\d+)h )?(?:(\\d+)m )?(\\d+)s");
    private static final Pattern CLEARED = Pattern.compile("Cleared: (\\d+)%");
    private static final Pattern SECRETS = Pattern.compile("Secrets Found: ([\\d.]+)%");
    private static final Pattern CRYPTS = Pattern.compile("Crypts: (\\d+)");
    private static final Pattern ROOMS = Pattern.compile("Completed Rooms: (\\d+)");
    private static final Pattern DEATHS = Pattern.compile("(?:Team )?Deaths: \\(?(\\d+)\\)?");
    private static final Pattern PUZZLE = Pattern.compile("^.+?: \\[(.)\\]");
    private static final Pattern MIMIC = Pattern.compile(".*?(?:Mimic dead!?|Mimic Killed!)$");

    private static String floor = "";
    private static int time, cleared, crypts, rooms, deaths, puzzlesOpen;
    private static double secrets;
    private static boolean mimic, bloodDone, inBoss;
    private static int skill, explore, timeScore, bonus, total;
    private static boolean said270, said300;
    private static int ticks = 0;

    static String floor() {
        return floor;
    }

    static boolean inDungeon() {
        return !floor.isEmpty();
    }

    static void tick(Minecraft mc) {
        if (!MiscConfig.dungeons || mc.player == null || ++ticks % 10 != 0) return;
        String newFloor = "";
        time = 0;
        cleared = 0;
        try {
            ScoreboardReader.Board b = ScoreboardReader.read(mc);
            if (b != null) for (Component l : b.lines()) {
                String s = ScoreboardModel.plain(l).trim();
                Matcher m = FLOOR.matcher(s);
                if (m.find()) newFloor = m.group(1);
                m = TIME.matcher(s);
                if (m.find()) time = (m.group(1) == null ? 0 : Integer.parseInt(m.group(1)) * 3600) + (m.group(2) == null ? 0 : Integer.parseInt(m.group(2)) * 60) + Integer.parseInt(m.group(3));
                m = CLEARED.matcher(s);
                if (m.find()) cleared = Integer.parseInt(m.group(1));
            }
        } catch (RuntimeException ignored) {
        }
        if (!newFloor.equals(floor)) {
            mimic = bloodDone = inBoss = said270 = said300 = false;
        }
        floor = newFloor;
        if (floor.isEmpty()) return;
        secrets = 0;
        crypts = rooms = deaths = puzzlesOpen = 0;
        try {
            boolean puzzles = false;
            for (PlayerInfo pi : mc.getConnection().getListedOnlinePlayers()) {
                Component dn = pi.getTabListDisplayName();
                if (dn == null) continue;
                String s = dn.getString().trim();
                Matcher m;
                if ((m = SECRETS.matcher(s)).find()) secrets = Double.parseDouble(m.group(1));
                if ((m = CRYPTS.matcher(s)).find()) crypts = Integer.parseInt(m.group(1));
                if ((m = ROOMS.matcher(s)).find()) rooms = Integer.parseInt(m.group(1));
                if ((m = DEATHS.matcher(s)).find()) deaths = Integer.parseInt(m.group(1));
                if (s.startsWith("Puzzles:")) {
                    puzzles = true;
                    continue;
                }
                if (puzzles) {
                    m = PUZZLE.matcher(s);
                    if (m.find()) {
                        if (!m.group(1).equals("✔")) puzzlesOpen++;
                    } else puzzles = false;
                }
            }
        } catch (RuntimeException ignored) {
        }
        compute();
        if (MiscConfig.dungeonScoreAlerts) {
            if (total >= 270 && !said270) {
                said270 = true;
                Titles.show("score", "270 SCORE (S)", 0xFFFFAA00, 2500, true);
            }
            if (total >= 300 && !said300) {
                said300 = true;
                Titles.show("score", "300 SCORE (S+)", 0xFF55FF55, 3000, true);
            }
        }
    }

    private static void compute() {
        int[] req = FLOORS.getOrDefault(floor, new int[]{100, 600});
        int totalRooms = cleared > 0 ? (int) Math.round(rooms / (cleared / 100.0)) : 0;
        int extra = !bloodDone ? (floor.equals("E") ? 1 : 2) : (!inBoss && !floor.equals("E") ? 1 : 0);
        int done = rooms + extra;
        int roomSkill = totalRooms > 0 ? Math.max(0, Math.min(80, (int) (80.0 * done / totalRooms))) : 0;
        skill = 20 + Math.max(0, Math.min(80, roomSkill - puzzlesOpen * 10 - deaths * 2));
        int roomExplore = totalRooms > 0 ? Math.max(0, Math.min(60, (int) (60.0 * done / totalRooms))) : 0;
        int secretScore = Math.max(0, Math.min(40, (int) (40 * Math.min(req[0], secrets) / req[0])));
        explore = roomExplore + secretScore;
        timeScore = 100;
        if (time > req[1]) {
            double past = (time - req[1]) * 100.0 / req[1];
            if (past < 20) timeScore = 100 - (int) past / 2;
            else if (past < 40) timeScore = 100 - (int) (10 + (past - 20) / 4);
            else if (past < 50) timeScore = 100 - (int) (15 + (past - 40) / 5);
            else if (past < 60) timeScore = 100 - (int) (17 + (past - 50) / 6);
            else timeScore = Math.max(0, 100 - (int) (18 + 2.0 / 3.0 + (past - 60) / 7));
        }
        boolean mimicFloor = floor.matches("[FM][67]");
        bonus = Math.min(5, crypts) + (mimicFloor && mimic ? 2 : 0);
        total = skill + explore + timeScore + bonus;
        if (floor.equals("E")) total = Math.round(skill * 0.7f) + Math.round(explore * 0.7f) + Math.round(timeScore * 0.7f) + Math.round(bonus * 0.7f);
    }

    // ------------------------------------------------------------------ chat: mimic, blood, boss, trivia

    private static List<String> trivia = List.of();
    private static final Map<String, List<String>> TRIVIA = Map.ofEntries(
            Map.entry("What is the status of The Watcher?", List.of("Stalker")),
            Map.entry("What is the status of Bonzo?", List.of("New Necromancer")),
            Map.entry("What is the status of Scarf?", List.of("Apprentice Necromancer")),
            Map.entry("What is the status of The Professor?", List.of("Professor")),
            Map.entry("What is the status of Thorn?", List.of("Shaman Necromancer")),
            Map.entry("What is the status of Livid?", List.of("Master Necromancer")),
            Map.entry("What is the status of Sadan?", List.of("Necromancer Lord")),
            Map.entry("What is the status of Maxor?", List.of("The Wither Lords")),
            Map.entry("What is the status of Goldor?", List.of("The Wither Lords")),
            Map.entry("What is the status of Storm?", List.of("The Wither Lords")),
            Map.entry("What is the status of Necron?", List.of("The Wither Lords")),
            Map.entry("What is the status of Maxor, Storm, Goldor, and Necron?", List.of("The Wither Lords")),
            Map.entry("Which brother is on the Spider's Den?", List.of("Rick")),
            Map.entry("What is the name of Rick's brother?", List.of("Pat")),
            Map.entry("glass?", List.of("Wool Weaver")),
            Map.entry("What is the name of the person that upgrades pets?", List.of("Kat")),
            Map.entry("What is the name of the lady of the Nether?", List.of("Elle")),
            Map.entry("Which villager in the Village gives you a Rogue Sword?", List.of("Jamie")),
            Map.entry("How many unique minions are there?", List.of("68 Minions")),
            Map.entry("Which of these enemies does not spawn in the Spider's Den?", List.of("Zombie Spider", "Cave Spider", "Wither Skeleton", "Dashing Spooder", "Broodfather", "Night Spider")),
            Map.entry("Which of these monsters only spawns at night?", List.of("Zombie Villager", "Ghast")),
            Map.entry("Which of these is not a dragon in The End?", List.of("Zoomer Dragon", "Weak Dragon", "Stonk Dragon", "Holy Dragon", "Boomer Dragon", "Booger Dragon", "Older Dragon", "Elder Dragon", "Stable Dragon", "Professor Dragon")));
    private static final Map<String, String> FAIRY_Q = Map.ofEntries(
            Map.entry("Spider's Den", "combat_1"), Map.entry("The End", "combat_3"), Map.entry("The Farming Islands", "farming_1"),
            Map.entry("Crimson Isle", "crimson_isle"), Map.entry("The Park", "foraging_1"), Map.entry("Jerry's Workshop", "winter"),
            Map.entry("Hub", "hub"), Map.entry("Deep Caverns", "mining_2"), Map.entry("Gold Mine", "mining_1"), Map.entry("Dungeon Hub", "dungeon_hub"));
    private static final Pattern TRIVIA_OPTION = Pattern.compile("^ +([ⓐⓑⓒ]) (.+)$");

    static void onChat(String raw) {
        if (!MiscConfig.dungeons || raw == null) return;
        String t = raw.replaceAll("§.", "").trim();
        if (MIMIC.matcher(t).matches()) mimic = true;
        if (t.startsWith("[BOSS] The Watcher: You have proven yourself")) bloodDone = true;
        else if (t.startsWith("[BOSS] ") && !t.startsWith("[BOSS] The Watcher")) inBoss = true;
    }

    /** ALLOW_GAME for Trivia: false hides a wrong answer (a grey copy is put in its place). */
    static boolean allowTrivia(Component message, boolean overlay) {
        if (overlay || !MiscConfig.dungeons || floor.isEmpty()) return true;
        String full = message.getString().replaceAll("§.", "");
        String q = full.trim();
        List<String> sol = TRIVIA.get(q);
        if (sol == null && q.startsWith("How many") && q.contains("Fairy Souls")) {
            String loc = null;
            for (Map.Entry<String, String> e : FAIRY_Q.entrySet()) if (q.contains(e.getKey())) loc = e.getValue();
            String ans = FairySouls.countText(q.startsWith("How many total") ? null : loc);
            if (ans != null) sol = List.of(ans);
        }
        if (sol != null) {
            trivia = sol;
            return true;
        }
        Matcher m = TRIVIA_OPTION.matcher(full);
        if (m.matches() && !trivia.isEmpty()) {
            if (!trivia.contains(m.group(2).trim())) {
                ChatOut.send(Component.literal("     §8" + m.group(1) + " " + m.group(2)));
                return false;
            }
            ChatOut.send(Component.literal("§a[Melon] §7Trivia answer: §a" + m.group(1) + " " + m.group(2)));
        }
        if (q.startsWith("[STATUE] Oruo the Omniscient:")) trivia = List.of();
        return true;
    }

    // ------------------------------------------------------------------ HUD

    static final int W = 130;

    private static List<String[]> rows() {
        List<String[]> r = new ArrayList<>();
        r.add(new String[]{"Score", total + (total >= 300 ? " (S+)" : total >= 270 ? " (S)" : total >= 230 ? " (A)" : "")});
        r.add(new String[]{"Skill", String.valueOf(skill)});
        r.add(new String[]{"Explore", String.valueOf(explore)});
        r.add(new String[]{"Time", String.valueOf(timeScore)});
        r.add(new String[]{"Bonus", String.valueOf(bonus)});
        r.add(new String[]{"Secrets", String.format(java.util.Locale.ROOT, "%.1f%%", secrets)});
        r.add(new String[]{"Crypts", crypts + " / 5"});
        if (deaths > 0) r.add(new String[]{"Deaths", String.valueOf(deaths)});
        if (puzzlesOpen > 0) r.add(new String[]{"Puzzles open", String.valueOf(puzzlesOpen)});
        return r;
    }

    static int height() {
        return TrackerHud.HEADER_H + rows().size() * 11 + 5;
    }

    static int scaledWidth() {
        return (int) Math.ceil(W * MiscConfig.dscoreScale);
    }

    static int scaledHeight() {
        return (int) Math.ceil(height() * MiscConfig.dscoreScale);
    }

    static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (!MiscConfig.dungeons || !MiscConfig.dungeonScoreHud || mc.player == null || floor.isEmpty()) return;
        if (HudEditScreen.previewing(mc, HudKind.DSCORE)) return;
        int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();
        draw(g, HudKind.DSCORE.clampX(sw, MiscConfig.dscoreX), HudKind.DSCORE.clampY(sh, MiscConfig.dscoreY));
    }

    static void draw(GuiGraphicsExtractor g, int x, int y) {
        Font font = Minecraft.getInstance().font;
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(MiscConfig.dscoreScale, MiscConfig.dscoreScale);
        int h = height();
        TrackerHud.rrect(g, 0, 0, W, h, 0xCC0E0E14);
        TrackerHud.border(g, 0, 0, W, h, 0x33FFFFFF);
        GlowBorder.decorate(g, 0, 0, W, h, "dscore");
        g.text(font, "DUNGEON " + (floor.isEmpty() ? "" : floor), 8, 4, Theme.accent(), false);
        TrackerHud.rect(g, 6, TrackerHud.HEADER_H - 2, W - 6, TrackerHud.HEADER_H - 1, 0x22FFFFFF);
        int ry = TrackerHud.HEADER_H + 2;
        for (String[] r : rows()) {
            g.text(font, r[0], 8, ry, TrackerHud.LIGHT, false);
            int c = r[0].equals("Score") ? (total >= 300 ? TrackerHud.GREEN : total >= 270 ? TrackerHud.GOLD : 0xFFFFFFFF) : 0xFFFFFFFF;
            TrackerHud.right(g, font, r[1], W - 8, ry, c);
            ry += 11;
        }
        pose.popMatrix();
    }
}
