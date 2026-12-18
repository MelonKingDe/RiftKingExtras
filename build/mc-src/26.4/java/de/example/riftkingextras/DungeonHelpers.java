package de.example.riftkingextras;

import de.example.riftkingextras.mixin.AbstractContainerScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Dungeon helpers: the F7 terminals solved (click in order, starts with, select all colour, correct all panes, change
 * all to same colour), the Three Weirdos riddle (the right one is marked), the Fire Freeze timer for the Professor and
 * the profit of every reward chest (contents minus cost) in the chest and in Croesus.
 */
public final class DungeonHelpers {
    private DungeonHelpers() {}

    private static final Pattern WEIRDOS = Pattern.compile("^\\[NPC\\] ([A-Z][a-z]+): (?:The reward is(?: not in my chest!|n't in any of our chests\\.)|My chest (?:doesn't have the reward\\. We are all telling the truth\\.|has the reward and I'm telling the truth!)|At least one of them is lying, and the reward is not in [A-Z][a-z]+'s chest!|Both of them are telling the truth\\. Also, [A-Z][a-z]+ has the reward in their chest!)$");
    private static final Pattern STARTS = Pattern.compile("^What starts with: '([A-Z])'\\?$");
    private static final Pattern SELECT = Pattern.compile("^Select all the ([A-Z ]+) items!$");
    private static final Pattern COINS = Pattern.compile("([\\d,]+) Coins");
    private static final String[] SAME_ORDER = {"red", "orange", "yellow", "green", "blue"};
    private static final Map<String, String> SPECIAL_COLORS = Map.of("bone_meal", "white", "lapis_lazuli", "blue", "cocoa_beans", "brown", "ink_sac", "black");

    private static String weirdo = null;
    private static double[] weirdoPos = null;
    private static long weirdoUntil = 0, fireFreezeAt = 0;

    static void init() {
        WorldDraw.register(f -> {
            if (weirdoPos != null && System.currentTimeMillis() < weirdoUntil) {
                f.box(weirdoPos[0] - 0.5, weirdoPos[1], weirdoPos[2] - 0.5, weirdoPos[0] + 0.5, weirdoPos[1] + 2, weirdoPos[2] + 0.5, 0x6033FF66, true);
            }
        });
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof AbstractContainerScreen<?> cs)) return;
            String title = screen.getTitle().getString();
            ScreenEvents.afterExtract(screen).register((scr, g) -> { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
                if (!MiscConfig.dungeons) return;
                try {
                    terminals(cs, title, g);
                    chestProfit(cs, g);
                } catch (RuntimeException ignored) {
                }
            });
        });
    }

    static void onChat(String raw) {
        if (!MiscConfig.dungeons || raw == null) return;
        String t = raw.replaceAll("§.", "").trim();
        Matcher m = WEIRDOS.matcher(t);
        if (m.matches()) {
            weirdo = m.group(1);
            weirdoUntil = System.currentTimeMillis() + 60_000;
            weirdoPos = null;
            ChatOut.send(Component.literal("§a[Melon] §7Open the chest of §f" + weirdo + "§7."));
        }
        if (t.equals("[BOSS] The Professor: Oh? You found my Guardians' one weakness?")) fireFreezeAt = System.currentTimeMillis() + 5_000;
    }

    static void tick(Minecraft mc) {
        if (!MiscConfig.dungeons || mc.player == null || mc.level == null) return;
        if (weirdo != null && System.currentTimeMillis() < weirdoUntil && weirdoPos == null) {
            for (ArmorStand a : mc.level.getEntitiesOfClass(ArmorStand.class, mc.player.getBoundingBox().inflate(25), ArmorStand::hasCustomName)) {
                if (a.getName().getString().equals(weirdo)) {
                    weirdoPos = new double[]{a.getX(), a.getY(), a.getZ()};
                    break;
                }
            }
        }
        if (fireFreezeAt > 0) {
            long left = fireFreezeAt - System.currentTimeMillis();
            if (left > 0) Titles.show("freeze", String.format(Locale.ROOT, "Fire Freeze in %.1fs", left / 1000.0), 0xFF55FFFF, 200, false);
            else {
                Titles.show("freeze", "FIRE FREEZE NOW!", 0xFF55FF55, 1500, true);
                fireFreezeAt = 0;
            }
        }
    }

    // ------------------------------------------------------------------ terminals

    private static String path(ItemStack st) {
        return BuiltInRegistries.ITEM.getKey(st.getItem()).getPath();
    }

    private static String colorOf(ItemStack st) {
        String p = path(st);
        String special = SPECIAL_COLORS.get(p);
        if (special != null) return special;
        for (String suffix : new String[]{"_stained_glass_pane", "_stained_glass", "_wool", "_dye", "_concrete_powder", "_concrete", "_terracotta", "_carpet", "_banner"}) {
            if (p.endsWith(suffix)) return p.substring(0, p.length() - suffix.length());
        }
        return "";
    }

    private static void mark(GuiGraphicsExtractor g, int l, int t, Slot s, int color) {
        g.fill(l + s.x, t + s.y, l + s.x + 16, t + s.y + 16, color);
    }

    private static void terminals(AbstractContainerScreen<?> cs, String title, GuiGraphicsExtractor g) {
        if (!MiscConfig.dungeonTerminals) return;
        AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) cs;
        int l = acc.riftkingextras$leftPos(), t = acc.riftkingextras$topPos();
        List<Slot> slots = cs.getMenu().slots;
        int chest = slots.size() - 36;
        if (chest <= 0) return;
        int rows = chest / 9;
        List<Slot> inner = new ArrayList<>();
        for (int i = 0; i < chest; i++) {
            int r = i / 9, c = i % 9;
            if (r > 0 && r < rows - 1 && c > 0 && c < 8) inner.add(slots.get(i));
        }
        Font font = Minecraft.getInstance().font;
        if (title.equals("Click in order!")) {
            List<Slot> red = new ArrayList<>();
            for (Slot s : inner) if (path(s.getItem()).equals("red_stained_glass_pane")) red.add(s);
            red.sort(Comparator.comparingInt(s -> s.getItem().getCount()));
            for (int i = 0; i < Math.min(3, red.size()); i++) mark(g, l, t, red.get(i), new int[]{0xE033E07A, 0x9033A0E0, 0x603360E0}[i]);
            return;
        }
        Matcher sw = STARTS.matcher(title);
        if (sw.matches()) {
            for (Slot s : inner) {
                ItemStack st = s.getItem();
                if (!st.isEmpty() && !st.hasFoil() && st.getHoverName().getString().startsWith(sw.group(1))) mark(g, l, t, s, 0xA033E07A);
            }
            return;
        }
        Matcher sel = SELECT.matcher(title);
        if (sel.matches()) {
            String want = sel.group(1).trim().toLowerCase(Locale.ROOT).replace(' ', '_').replace("silver", "light_gray");
            for (Slot s : inner) {
                ItemStack st = s.getItem();
                if (!st.isEmpty() && !st.hasFoil() && colorOf(st).equals(want)) mark(g, l, t, s, 0xA033E07A);
            }
            return;
        }
        if (title.equals("Correct all the panes!")) {
            for (Slot s : inner) if (path(s.getItem()).equals("red_stained_glass_pane")) mark(g, l, t, s, 0xA033E07A);
            return;
        }
        if (title.equals("Change all to same color!")) {
            List<Slot> panes = new ArrayList<>();
            List<Integer> idx = new ArrayList<>();
            for (Slot s : inner) {
                String c = colorOf(s.getItem());
                for (int k = 0; k < SAME_ORDER.length; k++) if (SAME_ORDER[k].equals(c)) {
                    panes.add(s);
                    idx.add(k);
                }
            }
            if (panes.isEmpty()) return;
            int bestTarget = 0, bestSum = Integer.MAX_VALUE;
            for (int target = 0; target < 5; target++) {
                int sum = 0;
                for (int c : idx) {
                    int fwd = (target - c + 5) % 5;
                    sum += Math.min(fwd, 5 - fwd);
                }
                if (sum < bestSum) {
                    bestSum = sum;
                    bestTarget = target;
                }
            }
            for (int i = 0; i < panes.size(); i++) {
                int fwd = (bestTarget - idx.get(i) + 5) % 5;
                if (fwd == 0) continue;
                // left click goes forward, right click back: show the shorter way (negative = right clicks)
                int clicks = fwd <= 2 ? fwd : fwd - 5;
                Slot s = panes.get(i);
                String n = String.valueOf(clicks);
                g.text(font, n, l + s.x + 9 - font.width(n) / 2, t + s.y + 4, clicks > 0 ? 0xFF55FF55 : 0xFFFF5555, true);
            }
        }
    }

    // ------------------------------------------------------------------ chest profit

    private static String shortNum(double v) {
        double a = Math.abs(v);
        String s = a >= 1e6 ? String.format(Locale.ROOT, "%.1fM", a / 1e6) : a >= 1e3 ? String.format(Locale.ROOT, "%.0fk", a / 1e3) : String.format(Locale.ROOT, "%.0f", a);
        return (v < 0 ? "-" : "") + s;
    }

    private static void chestProfit(AbstractContainerScreen<?> cs, GuiGraphicsExtractor g) {
        if (!MiscConfig.dungeonChestProfit) return;
        AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) cs;
        int l = acc.riftkingextras$leftPos(), t = acc.riftkingextras$topPos();
        Font font = Minecraft.getInstance().font;
        List<Slot> slots = cs.getMenu().slots;
        int chest = slots.size() - 36;
        // Croesus and reward chests: every item whose lore lists "Contents" and a "Cost"
        for (int i = 0; i < chest; i++) {
            Slot s = slots.get(i);
            ItemLore lore = s.getItem().get(DataComponents.LORE);
            if (lore == null) continue;
            List<String> lines = new ArrayList<>();
            for (Component c : lore.lines()) lines.add(ScoreboardModel.plain(c).trim());
            int ci = lines.indexOf("Contents"), co = lines.indexOf("Cost");
            if (co < 0) continue;
            double cost = 0;
            if (co + 1 < lines.size()) {
                Matcher m = COINS.matcher(lines.get(co + 1));
                if (m.find()) cost = Long.parseLong(m.group(1).replace(",", ""));
            }
            double value = 0;
            if (ci >= 0) {
                for (int k = ci + 1; k < lines.size() && !lines.get(k).isEmpty() && !lines.get(k).equals("Cost"); k++) {
                    String name = lines.get(k);
                    int count = 1;
                    Matcher x = Pattern.compile("^(.+?) x(\\d+)$").matcher(name);
                    if (x.matches()) {
                        name = x.group(1);
                        count = Integer.parseInt(x.group(2));
                    }
                    double p = DropPrices.price(name);
                    if (p > 0) value += p * count;
                }
            } else {
                // inside the reward chest: the items in the chest themselves
                for (int k = 0; k < chest; k++) {
                    if (k == i) continue;
                    ItemStack st = slots.get(k).getItem();
                    if (st.isEmpty() || path(st).contains("glass_pane")) continue;
                    double v = ItemPrices.value(st);
                    if (v > 0) value += v * st.getCount();
                }
                String txt = "Profit: " + (value - cost >= 0 ? "+" : "") + TrackerHud.fmt(Math.round(value - cost)) + " coins";
                g.text(font, txt, l + acc.riftkingextras$imageWidth() - font.width(txt), Math.max(2, t - 13), value - cost >= 0 ? TrackerHud.GREEN : TrackerHud.RED, true);
                continue;
            }
            double profit = value - cost;
            String p = (profit >= 0 ? "+" : "") + shortNum(profit);
            var pose = g.pose();
            pose.pushMatrix();
            pose.translate(l + s.x, t + s.y + 10);
            pose.scale(0.6f, 0.6f);
            g.text(font, p, 0, 0, profit >= 0 ? 0xFF55FF55 : 0xFFFF5555, true);
            pose.popMatrix();
        }
    }
}
