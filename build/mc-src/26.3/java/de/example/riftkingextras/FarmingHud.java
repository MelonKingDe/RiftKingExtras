package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import org.joml.Matrix3x2fStack;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Garden farming HUD: blocks broken per second, crops per hour from your tool's counter, Farming XP per hour from the
 * action bar, the current Jacob's Contest and the pests from the sidebar. Also locks the mouse while you farm.
 */
public final class FarmingHud {
    private FarmingHud() {}

    static final int W = 150;
    private static final ArrayDeque<Long> BREAKS = new ArrayDeque<>();
    private static final ArrayDeque<double[]> XP = new ArrayDeque<>(); // {time, xp}
    private static final ArrayDeque<long[]> COUNTER = new ArrayDeque<>(); // {time, counter}
    private static final Pattern XP_PAT = Pattern.compile("\\+([\\d.,]+) Farming \\(");
    private static final Pattern COUNTER_PAT = Pattern.compile("^(?:Counter|Cultivating): ([\\d,]+)");
    private static long lastFarm = 0;
    private static long toolCounter = -1;
    private static String tool = "";
    private static String jacob = "", pests = "";
    private static int ticks = 0;

    private static final String[] TOOLS = {"THEORETICAL_HOE", "FUNGI_CUTTER", "CACTUS_KNIFE", "MELON_DICER", "PUMPKIN_DICER",
            "COCO_CHOPPER", "GARDENING_HOE", "GARDENING_AXE", "BINGHOE", "HOE_"};

    static boolean isFarmingTool(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        String id = MotesPrices.skyBlockId(stack);
        if (id == null) return false;
        for (String t : TOOLS) if (id.contains(t)) return true;
        return false;
    }

    static void onBlockBreak() {
        if (!SkyBlockState.inGarden) return;
        long now = System.currentTimeMillis();
        BREAKS.add(now);
        lastFarm = now;
    }

    static void onActionBar(String plain) {
        if (!SkyBlockState.inGarden || plain == null) return;
        Matcher m = XP_PAT.matcher(plain);
        if (m.find()) {
            try {
                XP.add(new double[]{System.currentTimeMillis(), Double.parseDouble(m.group(1).replace(",", ""))});
                lastFarm = System.currentTimeMillis();
            } catch (NumberFormatException ignored) {
            }
        }
    }

    static void tick(Minecraft mc) {
        long now = System.currentTimeMillis();
        while (!BREAKS.isEmpty() && now - BREAKS.peek() > 5_000) BREAKS.poll();
        while (!XP.isEmpty() && now - XP.peek()[0] > 60_000) XP.poll();
        while (!COUNTER.isEmpty() && now - COUNTER.peek()[0] > 60_000) COUNTER.poll();
        if (mc.player == null || !SkyBlockState.inGarden || ++ticks % 10 != 0) return;
        ItemStack held = mc.player.getMainHandItem();
        if (isFarmingTool(held)) {
            tool = held.getHoverName().getString();
            long c = counter(held);
            if (c >= 0) {
                if (c != toolCounter) lastFarm = now;
                toolCounter = c;
                COUNTER.add(new long[]{now, c});
            }
        }
        jacob = "";
        pests = "";
        try {
            ScoreboardReader.Board b = ScoreboardReader.read(mc);
            if (b != null) {
                List<Component> lines = b.lines();
                for (int i = 0; i < lines.size(); i++) {
                    String s = ScoreboardModel.plain(lines.get(i)).trim();
                    if (s.startsWith("Jacob's Contest") && i + 1 < lines.size()) jacob = ScoreboardModel.plain(lines.get(i + 1)).trim().replaceAll("^[^A-Za-z]+", "");
                    if (s.contains("ൠ")) pests = s.replaceAll("^[^A-Za-z0-9]+", "");
                }
            }
        } catch (RuntimeException ignored) {
        }
    }

    private static long counter(ItemStack stack) {
        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore == null) return -1;
        for (Component line : lore.lines()) {
            Matcher m = COUNTER_PAT.matcher(ScoreboardModel.plain(line).trim());
            if (m.find()) {
                try {
                    return Long.parseLong(m.group(1).replace(",", ""));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return -1;
    }

    /** True while you are farming (garden, farming tool, something happened in the last 15 s). */
    static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        return SkyBlockState.inGarden && mc.player != null && System.currentTimeMillis() - lastFarm < 15_000;
    }

    /** Mouse lock: in the Garden, outside the barn, holding a farming tool. */
    public static boolean mouseLocked() {
        if (!MiscConfig.gardenMouseLock || !SkyBlockState.inGarden) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gui.screen() != null) return false;
        double x = mc.player.getX(), z = mc.player.getZ();
        boolean barn = x <= 35.5 && x >= -32.5 && z <= -4.5 && z >= -46.5;
        if (barn) return false;
        if (MiscConfig.gardenMouseLockGround && !mc.player.onGround()) return false;
        return isFarmingTool(mc.player.getMainHandItem());
    }

    private static double bps() {
        return BREAKS.size() / 5.0;
    }

    private static long cropsPerHour() {
        if (COUNTER.size() < 2) return -1;
        long[] a = COUNTER.peekFirst(), b = COUNTER.peekLast();
        long dt = b[0] - a[0];
        if (dt < 5_000) return -1;
        return Math.round((b[1] - a[1]) * 3_600_000.0 / dt);
    }

    private static long xpPerHour() {
        if (XP.isEmpty()) return -1;
        double sum = 0;
        for (double[] e : XP) sum += e[1];
        double span = Math.max(10_000, System.currentTimeMillis() - XP.peekFirst()[0]);
        return Math.round(sum * 3_600_000.0 / span);
    }

    // ------------------------------------------------------------------ drawing

    private static List<String[]> rows() {
        List<String[]> r = new ArrayList<>();
        if (toolCounter >= 0) r.add(new String[]{"Counter", TrackerHud.fmt(toolCounter)});
        long cph = cropsPerHour();
        r.add(new String[]{"Crops / h", cph >= 0 ? TrackerHud.fmt(cph) : "-"});
        r.add(new String[]{"Blocks / s", String.format(Locale.ROOT, "%.1f", bps())});
        long xph = xpPerHour();
        r.add(new String[]{"Farming XP / h", xph >= 0 ? TrackerHud.fmt(xph) : "-"});
        if (!jacob.isEmpty()) r.add(new String[]{"Jacob", jacob});
        if (!pests.isEmpty()) r.add(new String[]{"Pests", pests});
        if (MiscConfig.gardenMouseLock) r.add(new String[]{"Mouse", mouseLocked() ? "locked" : "free"});
        return r;
    }

    static int height() {
        return TrackerHud.HEADER_H + rows().size() * 11 + 5;
    }

    static int scaledWidth() {
        return (int) Math.ceil(W * MiscConfig.farmScale);
    }

    static int scaledHeight() {
        return (int) Math.ceil(height() * MiscConfig.farmScale);
    }

    static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (!MiscConfig.farmHud || mc.player == null) return;
        if (HudEditScreen.previewing(mc, HudKind.FARMING)) return;
        if (!SkyBlockState.inGarden || (MiscConfig.farmHudOnlyFarming && !active() && !isFarmingTool(mc.player.getMainHandItem()))) return;
        int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();
        draw(g, HudKind.FARMING.clampX(sw, MiscConfig.farmX), HudKind.FARMING.clampY(sh, MiscConfig.farmY));
    }

    static void draw(GuiGraphicsExtractor g, int x, int y) {
        Font font = Minecraft.getInstance().font;
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(MiscConfig.farmScale, MiscConfig.farmScale);
        int h = height();
        TrackerHud.rrect(g, 0, 0, W, h, 0xCC0E0E14);
        TrackerHud.border(g, 0, 0, W, h, 0x33FFFFFF);
        GlowBorder.decorate(g, 0, 0, W, h, "farming");
        g.text(font, "FARMING", 8, 4, Theme.accent(), false);
        if (!tool.isEmpty()) {
            String t = font.plainSubstrByWidth(tool, W - 70);
            TrackerHud.right(g, font, t, W - 8, 4, TrackerHud.MUTED);
        }
        TrackerHud.rect(g, 6, TrackerHud.HEADER_H - 2, W - 6, TrackerHud.HEADER_H - 1, 0x22FFFFFF);
        int ry = TrackerHud.HEADER_H + 2;
        for (String[] r : rows()) {
            g.text(font, r[0], 8, ry, TrackerHud.LIGHT, false);
            TrackerHud.right(g, font, r[1], W - 8, ry, 0xFFFFFFFF);
            ry += 11;
        }
        pose.popMatrix();
    }
}
