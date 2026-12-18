package de.example.riftkingextras;

import de.example.riftkingextras.mixin.AbstractContainerScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Mining helpers: a Mining HUD (commissions from the tab list, powder gained per hour, Glacite cold), the Fetchur and
 * Puzzler riddles solved, corpses in Glacite Mineshafts highlighted by type, completed commissions highlighted in the
 * Commissions menu and a frost overlay that grows with the cold.
 */
public final class MiningHelpers {
    private MiningHelpers() {}

    private static final Pattern POWDER = Pattern.compile("\\+([\\d,]+) (Mithril|Gemstone|Glacite) Powder");
    private static final Pattern FETCHUR = Pattern.compile("^\\[NPC\\] Fetchur: (?:its|theyre) ([a-zA-Z, \\-]*)$");
    private static final Pattern PUZZLER = Pattern.compile("^\\[NPC\\] Puzzler: ([▲▶◀▼]{10})$");
    private static final Pattern COLD = Pattern.compile("Cold: -?(\\d+)");
    private static final Map<String, String> FETCHUR_ANSWERS = Map.ofEntries(
            Map.entry("yellow and see through", "Yellow Stained Glass"),
            Map.entry("circular and sometimes moves", "Compass"),
            Map.entry("expensive minerals", "Mithril"),
            Map.entry("useful during celebrations", "Firework Rocket"),
            Map.entry("hot and gives energy", "Cheap / Decent / Black Coffee"),
            Map.entry("tall and can be opened", "Any Wooden Door / Iron Door"),
            Map.entry("brown and fluffy", "Rabbit's Foot"),
            Map.entry("explosive but more than usual", "Superboom TNT"),
            Map.entry("wearable and grows", "Pumpkin"),
            Map.entry("shiny and makes sparks", "Flint and Steel"),
            Map.entry("green and some dudes trade stuff for it", "Emerald"),
            Map.entry("red and soft", "Red Wool"));
    private static final Map<String, Integer> CORPSES = Map.of(
            "LAPIS_ARMOR_HELMET", 0xFF5555FF, "ARMOR_OF_YOG_HELMET", 0xFFFFAA00, "MINERAL_HELMET", 0xFFAAAAAA, "VANGUARD_HELMET", 0xFF55FFFF);
    private static final Map<String, String> CORPSE_NAMES = Map.of(
            "LAPIS_ARMOR_HELMET", "Lapis", "ARMOR_OF_YOG_HELMET", "Umber", "MINERAL_HELMET", "Tungsten", "VANGUARD_HELMET", "Vanguard");

    private static final Map<String, Long> POWDER_SESSION = new LinkedHashMap<>();
    private static long powderStart = 0;
    private static final List<String> COMMISSIONS = new ArrayList<>();
    private static int cold = 0;
    private static String area = "";
    private static int[] puzzler = null;
    private static long puzzlerUntil = 0;
    private static final List<double[]> CORPSE_POS = new ArrayList<>(); // x, y, z, color
    private static final java.util.Set<Integer> ANNOUNCED = new java.util.HashSet<>();
    private static int ticks = 0;
    private static final java.util.Set<String> DONE_SEEN = new java.util.HashSet<>();
    private static boolean commissionsInit = false;

    static void init() {
        WorldDraw.register(f -> {
            if (puzzler != null && System.currentTimeMillis() < puzzlerUntil) {
                f.block(puzzler[0], puzzler[1], puzzler[2], 0x8033FF66, true);
                f.beam(puzzler[0], puzzler[1], puzzler[2], 0xFF33FF66);
            }
            if (MiscConfig.miningCorpses) for (double[] c : CORPSE_POS) {
                int col = (int) (long) c[3];
                f.box(c[0] - 0.4, c[1], c[2] - 0.4, c[0] + 0.4, c[1] + 2, c[2] + 0.4, (col & 0xFFFFFF) | 0x60000000, true);
                f.beam((int) Math.floor(c[0]), (int) Math.floor(c[1]) + 1, (int) Math.floor(c[2]), col);
            }
        });
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof AbstractContainerScreen<?> cs) || !screen.getTitle().getString().contains("Commissions")) return;
            ScreenEvents.afterExtract(screen).register((scr, g) -> { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
                if (!MiscConfig.miningHelpers) return;
                AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) cs;
                for (Slot s : cs.getMenu().slots) {
                    ItemLore lore = s.getItem().get(DataComponents.LORE);
                    if (lore == null) continue;
                    for (Component c : lore.lines()) {
                        if (c.getString().contains("COMPLETED")) {
                            int x = acc.riftkingextras$leftPos() + s.x, y = acc.riftkingextras$topPos() + s.y;
                            g.fill(x, y, x + 16, y + 16, 0x6033E07A);
                            TrackerHud.border(g, x - 1, y - 1, x + 17, y + 17, 0xFF33E07A);
                            break;
                        }
                    }
                }
            });
        });
    }

    static void onChat(String raw) {
        if (!MiscConfig.miningHelpers || raw == null) return;
        String t = raw.replaceAll("§.", "").trim();
        Matcher m = POWDER.matcher(t);
        while (m.find()) {
            if (powderStart == 0) powderStart = System.currentTimeMillis();
            POWDER_SESSION.merge(m.group(2), Long.parseLong(m.group(1).replace(",", "")), Long::sum);
        }
        Matcher f = FETCHUR.matcher(t);
        if (f.matches()) {
            String answer = FETCHUR_ANSWERS.getOrDefault(f.group(1).trim(), f.group(1));
            ChatOut.send(Component.literal("§a[Melon] §eFetchur wants: §f" + answer));
        }
        Matcher p = PUZZLER.matcher(t);
        if (p.matches()) {
            int x = 181, z = 135;
            for (char c : p.group(1).toCharArray()) {
                if (c == '▲') z++;
                else if (c == '▼') z--;
                else if (c == '◀') x++;
                else if (c == '▶') x--;
            }
            puzzler = new int[]{x, 195, z};
            puzzlerUntil = System.currentTimeMillis() + 90_000;
            ChatOut.send(Component.literal("§a[Melon] §7Puzzler: the block is marked green."));
        }
    }

    static void tick(Minecraft mc) {
        if (!MiscConfig.miningHelpers || mc.player == null || ++ticks % 10 != 0) return;
        cold = 0;
        StringBuilder all = new StringBuilder();
        try {
            ScoreboardReader.Board b = ScoreboardReader.read(mc);
            if (b != null) for (Component l : b.lines()) {
                String s = ScoreboardModel.plain(l);
                all.append(s.toLowerCase(Locale.ROOT)).append('\n');
                Matcher m = COLD.matcher(s);
                if (m.find()) cold = Integer.parseInt(m.group(1));
            }
        } catch (RuntimeException ignored) {
        }
        area = all.toString();
        // commissions from the tab list
        COMMISSIONS.clear();
        try {
            if (mc.getConnection() != null) {
                List<String> tab = new ArrayList<>();
                for (PlayerInfo pi : mc.getConnection().getListedOnlinePlayers()) {
                    Component dn = pi.getTabListDisplayName();
                    if (dn != null) tab.add(dn.getString().trim());
                }
                for (int i = 0; i < tab.size(); i++) {
                    if (tab.get(i).startsWith("Commissions")) {
                        for (int j = i + 1; j < tab.size() && j < i + 6; j++) {
                            String c = tab.get(j);
                            if (c.isEmpty() || !c.contains(":")) break;
                            COMMISSIONS.add(c);
                        }
                        break;
                    }
                }
            }
        } catch (RuntimeException ignored) {
        }
        // a commission just got done: tell once
        for (String c : COMMISSIONS) {
            if (c.endsWith("DONE") && DONE_SEEN.add(c)) {
                if (MiscConfig.miningHelpers && commissionsInit) Titles.show("comm", "Commission done!", 0xFF55FF55, 2500, true);
            }
        }
        DONE_SEEN.removeIf(c -> !COMMISSIONS.contains(c));
        commissionsInit = true;
        // corpses in Glacite Mineshafts
        CORPSE_POS.clear();
        if (MiscConfig.miningCorpses && area.contains("mineshaft") && mc.level != null) {
            for (ArmorStand a : mc.level.getEntitiesOfClass(ArmorStand.class, mc.player.getBoundingBox().inflate(80), x -> true)) {
                ItemStack head = a.getItemBySlot(EquipmentSlot.HEAD);
                String id = head.isEmpty() ? null : MotesPrices.skyBlockId(head);
                Integer col = id == null ? null : CORPSES.get(id);
                if (col == null) continue;
                CORPSE_POS.add(new double[]{a.getX(), a.getY(), a.getZ(), col});
                if (ANNOUNCED.add(a.getId())) ChatOut.send(Component.literal("§a[Melon] §7" + CORPSE_NAMES.get(id) + " corpse found nearby."));
            }
        } else ANNOUNCED.clear();
    }

    private static boolean inMiningArea() {
        return area.contains("dwarven") || area.contains("mines") || area.contains("crystal") || area.contains("glacite") || area.contains("mineshaft")
                || area.contains("royal") || area.contains("forge") || area.contains("cliffside") || area.contains("goblin") || area.contains("jungle")
                || area.contains("precursor") || area.contains("magma fields") || area.contains("lava springs") || area.contains("rampart");
    }

    // ------------------------------------------------------------------ frost overlay

    static void renderFrost(GuiGraphicsExtractor g) {
        if (!MiscConfig.miningHelpers || !MiscConfig.miningFrost || cold <= 0) return;
        float k = Math.min(1f, cold / 100f);
        int w = g.guiWidth(), h = g.guiHeight();
        int depth = (int) (20 + k * 60);
        for (int i = 0; i < depth; i += 2) {
            int a = (int) ((1 - i / (float) depth) * k * 150);
            int c = (a << 24) | 0xB8E6FF;
            g.fill(0, i, w, i + 2, c);
            g.fill(0, h - i - 2, w, h - i, c);
            g.fill(i, 0, i + 2, h, c);
            g.fill(w - i - 2, 0, w - i, h, c);
        }
    }

    // ------------------------------------------------------------------ Mining HUD

    static final int W = 170;

    private static List<String[]> rows() {
        List<String[]> r = new ArrayList<>();
        for (String c : COMMISSIONS) {
            int i = c.lastIndexOf(':');
            r.add(new String[]{c.substring(0, i).trim(), c.substring(i + 1).trim()});
        }
        long span = Math.max(60_000, System.currentTimeMillis() - powderStart);
        for (Map.Entry<String, Long> e : POWDER_SESSION.entrySet()) {
            r.add(new String[]{e.getKey() + " powder", TrackerHud.fmt(e.getValue()) + "  (" + TrackerHud.fmt(Math.round(e.getValue() * 3_600_000.0 / span)) + "/h)"});
        }
        if (cold > 0) r.add(new String[]{"Cold", "-" + cold + "❄"});
        return r;
    }

    static int height() {
        return TrackerHud.HEADER_H + Math.max(1, rows().size()) * 11 + 5;
    }

    static int scaledWidth() {
        return (int) Math.ceil(W * MiscConfig.miningScale);
    }

    static int scaledHeight() {
        return (int) Math.ceil(height() * MiscConfig.miningScale);
    }

    static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (!MiscConfig.miningHelpers || !MiscConfig.miningHud || mc.player == null || !inMiningArea()) return;
        if (HudEditScreen.previewing(mc, HudKind.MINING)) return;
        int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();
        draw(g, HudKind.MINING.clampX(sw, MiscConfig.miningX), HudKind.MINING.clampY(sh, MiscConfig.miningY));
    }

    static void draw(GuiGraphicsExtractor g, int x, int y) {
        Font font = Minecraft.getInstance().font;
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(MiscConfig.miningScale, MiscConfig.miningScale);
        int h = height();
        TrackerHud.rrect(g, 0, 0, W, h, 0xCC0E0E14);
        TrackerHud.border(g, 0, 0, W, h, 0x33FFFFFF);
        GlowBorder.decorate(g, 0, 0, W, h, "mining");
        g.text(font, "MINING", 8, 4, Theme.accent(), false);
        TrackerHud.rect(g, 6, TrackerHud.HEADER_H - 2, W - 6, TrackerHud.HEADER_H - 1, 0x22FFFFFF);
        int ry = TrackerHud.HEADER_H + 2;
        List<String[]> rows = rows();
        if (rows.isEmpty()) g.text(font, "No commissions or powder yet.", 8, ry, TrackerHud.MUTED, false);
        for (String[] r : rows) {
            boolean done = r[1].equalsIgnoreCase("DONE");
            String label = font.plainSubstrByWidth(r[0], W - 16 - font.width(r[1]) - 6);
            g.text(font, label, 8, ry, TrackerHud.LIGHT, false);
            TrackerHud.right(g, font, r[1], W - 8, ry, done ? TrackerHud.GREEN : 0xFFFFFFFF);
            ry += 11;
        }
        pose.popMatrix();
    }
}
