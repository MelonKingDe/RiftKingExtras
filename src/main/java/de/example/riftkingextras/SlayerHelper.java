package de.example.riftkingextras;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix3x2fStack;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Slayer helpers: a HUD with the quest, the progress, the fight timer, kills this session, best and average kill time,
 * bosses per hour and XP to the next level; alerts when the boss or a mini-boss spawns; your kill time in chat (and a
 * new personal best); the Bloodfiend's stake, Twinclaws and Mania; and the Voidgloom's beacons highlighted.
 */
public final class SlayerHelper {
    private SlayerHelper() {}

    public static final class Best {
        public Map<String, Long> bestMs = new HashMap<>();
        public Map<String, Integer> kills = new HashMap<>();
    }

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("riftkingextras-slayer.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Best best;
    private static final Pattern XP_NEED = Pattern.compile("(Wolf|Zombie|Spider|Enderman|Blaze|Vampire) Slayer LVL (\\d+) - (?:Next LVL in ([\\d,]+) XP!|LVL MAXED OUT!)");

    private static String boss = "", progress = "", lastProgress = "";
    private static long spawnAt = 0, sessionStart = 0;
    private static int sessionKills = 0;
    private static long sessionMsSum = 0;
    private static String xpLine = "";
    private static int ticks = 0;
    private static final List<BlockPos> BEACONS = new ArrayList<>();

    static Best best() {
        if (best == null) {
            try {
                if (Files.exists(FILE)) best = GSON.fromJson(Files.readString(FILE, StandardCharsets.UTF_8), Best.class);
            } catch (Exception ignored) {
            }
            if (best == null) best = new Best();
            if (best.bestMs == null) best.bestMs = new HashMap<>();
            if (best.kills == null) best.kills = new HashMap<>();
        }
        return best;
    }

    private static void save() {
        try {
            Files.writeString(FILE, GSON.toJson(best()), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    static void init() {
        WorldDraw.register(f -> {
            if (!MiscConfig.slayerBeacons) return;
            for (BlockPos p : BEACONS) {
                f.block(p.getX(), p.getY(), p.getZ(), 0x80FF2020, true);
                f.beam(p.getX(), p.getY(), p.getZ(), 0xFFFF2020);
            }
        });
    }

    static int sessionCount() {
        return sessionKills;
    }

    static boolean questActive() {
        return !boss.isEmpty();
    }

    static boolean fighting() {
        return spawnAt > 0;
    }

    // ------------------------------------------------------------------ tick

    static void tick(Minecraft mc) {
        if (!MiscConfig.slayer || mc.player == null || ++ticks % 5 != 0) return;
        String newBoss = "", newProgress = "";
        try {
            ScoreboardReader.Board b = ScoreboardReader.read(mc);
            if (b != null) {
                List<Component> lines = b.lines();
                for (int i = 0; i < lines.size(); i++) {
                    if (ScoreboardModel.plain(lines.get(i)).trim().startsWith("Slayer Quest")) {
                        if (i + 1 < lines.size()) newBoss = ScoreboardModel.plain(lines.get(i + 1)).trim();
                        if (i + 2 < lines.size()) newProgress = ScoreboardModel.plain(lines.get(i + 2)).trim();
                        break;
                    }
                }
            }
        } catch (RuntimeException ignored) {
        }
        boss = newBoss;
        progress = newProgress;
        boolean slay = progress.startsWith("Slay the boss");
        if (slay && !lastProgress.startsWith("Slay the boss") && !boss.isEmpty()) {
            spawnAt = System.currentTimeMillis();
            if (MiscConfig.slayerAlerts) Titles.show("boss", "BOSS SPAWNED!", 0xFFFF5555, 2500, true);
        }
        if (boss.isEmpty()) spawnAt = 0;
        lastProgress = progress;
        if (ticks % 10 == 0) {
            vampire(mc);
            beacons(mc);
        }
    }

    private static String bossKey() {
        return boss.toLowerCase(Locale.ROOT);
    }

    static void onChat(String raw) {
        if (!MiscConfig.slayer || raw == null) return;
        String t = raw.replaceAll("§.", "").trim();
        if (t.equals("NICE! SLAYER BOSS SLAIN!") || t.equals("SLAYER QUEST COMPLETE!")) {
            if (spawnAt > 0 && !boss.isEmpty()) {
                long ms = System.currentTimeMillis() - spawnAt;
                spawnAt = 0;
                if (sessionStart == 0) sessionStart = System.currentTimeMillis() - ms;
                sessionKills++;
                Achievements.count(a -> a.slayerKills++);
                sessionMsSum += ms;
                Best b = best();
                b.kills.merge(bossKey(), 1, Integer::sum);
                Long old = b.bestMs.get(bossKey());
                boolean pb = old == null || ms < old;
                if (pb) b.bestMs.put(bossKey(), ms);
                save();
                if (MiscConfig.slayerTimeChat) {
                    String msg = "§a[Melon] §7" + boss + " killed in §f" + secs(ms)
                            + (pb ? " §b(new personal best!)" : old != null ? " §8(best " + secs(old) + ")" : "");
                    ChatOut.send(Component.literal(msg));
                }
                if (pb && old != null && MiscConfig.slayerAlerts) Titles.show("pb", "PERSONAL BEST!", 0xFF55FFFF, 2500, true);
            }
        } else if (t.startsWith("SLAYER MINI-BOSS") && MiscConfig.slayerAlerts) {
            Titles.show("mini", "MINI-BOSS!", 0xFFFFAA00, 2000, true);
        } else if (t.equals("SLAYER QUEST FAILED!") || t.equals("Your Slayer Quest has been cancelled!")) {
            spawnAt = 0;
        }
        Matcher m = XP_NEED.matcher(t);
        if (m.find()) xpLine = m.group(3) == null ? "Level " + m.group(2) + " maxed" : TrackerHud.fmt(Long.parseLong(m.group(3).replace(",", ""))) + " XP to LVL " + (Integer.parseInt(m.group(2)) + 1);
    }

    private static String secs(long ms) {
        return String.format(Locale.ROOT, "%.1fs", ms / 1000.0);
    }

    // ------------------------------------------------------------------ Bloodfiend (Rift) and Voidgloom

    private static void vampire(Minecraft mc) {
        if (!MiscConfig.slayerVampire || !SkyBlockState.inRift || !bossKey().contains("bloodfiend") || mc.level == null) return;
        AABB box = mc.player.getBoundingBox().inflate(14);
        boolean stake = false, claws = false, mania = false;
        for (Entity e : mc.level.getEntitiesOfClass(ArmorStand.class, box, a -> a.hasCustomName())) {
            String n = e.getName().getString();
            if (n.contains("҉")) stake = true; // the boss shows this when it can be staked
            if (n.contains("TWINCLAWS")) claws = true;
            if (n.contains("MANIA")) mania = true;
        }
        if (stake) Titles.show("stake", "STAKE NOW!", 0xFFFF3030, 700, true);
        if (claws) Titles.show("claws", "TWINCLAWS - ICE NOW!", 0xFF55FFFF, 700, true);
        if (mania) {
            boolean green = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(mc.player.blockPosition().below()).getBlock()).getPath().equals("green_terracotta");
            Titles.show("mania", green ? "MANIA - on green" : "MANIA - get on green!", green ? 0xFF55FF55 : 0xFFFF5555, 700, !green);
        }
    }

    private static void beacons(Minecraft mc) {
        BEACONS.clear();
        if (!MiscConfig.slayerBeacons || !bossKey().contains("voidgloom") || !fighting() || mc.level == null) return;
        BlockPos c = mc.player.blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-15, -6, -15), c.offset(15, 8, 15))) {
            if (mc.level.getBlockState(p).is(Blocks.BEACON)) BEACONS.add(p.immutable());
        }
    }

    // ------------------------------------------------------------------ HUD

    static final int W = 160;

    private static List<String[]> rows() {
        List<String[]> r = new ArrayList<>();
        r.add(new String[]{"Quest", boss.isEmpty() ? "none" : boss});
        if (!progress.isEmpty()) r.add(new String[]{"Progress", progress});
        if (spawnAt > 0) r.add(new String[]{"Fight", secs(System.currentTimeMillis() - spawnAt)});
        Long b = boss.isEmpty() ? null : best().bestMs.get(bossKey());
        if (b != null) r.add(new String[]{"Best", secs(b)});
        if (sessionKills > 0) {
            r.add(new String[]{"Kills (session)", String.valueOf(sessionKills)});
            r.add(new String[]{"Average", secs(sessionMsSum / sessionKills)});
            long span = System.currentTimeMillis() - sessionStart;
            if (span > 60_000) r.add(new String[]{"Bosses / h", String.format(Locale.ROOT, "%.1f", sessionKills * 3_600_000.0 / span)});
        }
        if (!xpLine.isEmpty()) r.add(new String[]{"XP", xpLine});
        return r;
    }

    static int height() {
        return TrackerHud.HEADER_H + rows().size() * 11 + 5;
    }

    static int scaledWidth() {
        return (int) Math.ceil(W * MiscConfig.slayerScale);
    }

    static int scaledHeight() {
        return (int) Math.ceil(height() * MiscConfig.slayerScale);
    }

    static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (!MiscConfig.slayer || !MiscConfig.slayerHud || mc.player == null || boss.isEmpty()) return;
        if (HudEditScreen.previewing(mc, HudKind.SLAYER)) return;
        int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();
        draw(g, HudKind.SLAYER.clampX(sw, MiscConfig.slayerX), HudKind.SLAYER.clampY(sh, MiscConfig.slayerY));
    }

    static void draw(GuiGraphicsExtractor g, int x, int y) {
        Font font = Minecraft.getInstance().font;
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(MiscConfig.slayerScale, MiscConfig.slayerScale);
        int h = height();
        TrackerHud.rrect(g, 0, 0, W, h, 0xCC0E0E14);
        TrackerHud.border(g, 0, 0, W, h, 0x33FFFFFF);
        GlowBorder.decorate(g, 0, 0, W, h, "slayer");
        g.text(font, "SLAYER", 8, 4, Theme.accent(), false);
        TrackerHud.rect(g, 6, TrackerHud.HEADER_H - 2, W - 6, TrackerHud.HEADER_H - 1, 0x22FFFFFF);
        int ry = TrackerHud.HEADER_H + 2;
        for (String[] r : rows()) {
            g.text(font, r[0], 8, ry, TrackerHud.LIGHT, false);
            String v = font.plainSubstrByWidth(r[1], W - 16 - font.width(r[0]) - 6);
            TrackerHud.right(g, font, v, W - 8, ry, 0xFFFFFFFF);
            ry += 11;
        }
        pose.popMatrix();
    }
}
