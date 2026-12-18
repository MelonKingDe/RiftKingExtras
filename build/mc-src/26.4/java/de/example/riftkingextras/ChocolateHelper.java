package de.example.riftkingextras;

import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Chocolate Factory: reads your chocolate and chocolate per second from the menu, adds "Affordable in ..." to
 * everything that costs chocolate, and outlines the upgrade with the most chocolate per second for its price.
 * It only reads the menu; you still click yourself.
 */
public final class ChocolateHelper {
    private ChocolateHelper() {}

    private static final Pattern AMOUNT = Pattern.compile("^([\\d,]+(?:\\.\\d+)?)\\s+Chocolate$");
    private static final Pattern PER_SEC = Pattern.compile("([\\d,]+(?:\\.\\d+)?)\\s+Chocolate per second");
    private static final Pattern GAIN = Pattern.compile("\\+([\\d,]+(?:\\.\\d+)?)\\s+Chocolate per second");
    private static final Pattern COST = Pattern.compile("^([\\d,]+)\\s+Chocolate$");

    private static double chocolate = -1, perSecond = -1;
    private static long readAt = 0;
    private static int bestSlot = -1;

    static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof AbstractContainerScreen<?> cs)) return;
            if (!screen.getTitle().getString().contains("Chocolate Factory")) return;
            ScreenEvents.afterExtract(screen).register((scr, g) -> { int mx = g.mouseX(); int my = g.mouseY(); float delta = g.partialTicks();
                if (!FunConfig.c.chocolateHelper) return;
                try {
                    if (System.currentTimeMillis() - readAt > 500) read(cs);
                    outline(cs, g);
                } catch (RuntimeException ignored) {
                }
            });
        });
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            try {
                tooltip(stack, lines);
            } catch (RuntimeException ignored) {
            }
        });
    }

    private static double num(String s) {
        try {
            return Double.parseDouble(s.replace(",", ""));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static void read(AbstractContainerScreen<?> cs) {
        readAt = System.currentTimeMillis();
        double best = Double.MAX_VALUE;
        bestSlot = -1;
        for (Slot s : cs.getMenu().slots) {
            ItemStack st = s.getItem();
            if (st.isEmpty()) continue;
            String name = ScoreboardModel.plain(st.getHoverName()).trim();
            Matcher m = AMOUNT.matcher(name);
            if (m.matches()) chocolate = num(m.group(1));
            ItemLore lore = st.get(DataComponents.LORE);
            if (lore == null) continue;
            double cost = -1, gain = -1;
            boolean costNext = false;
            for (Component c : lore.lines()) {
                String line = ScoreboardModel.plain(c).trim();
                Matcher g = GAIN.matcher(line);
                if (g.find()) gain = num(g.group(1));
                else if (m.matches()) {
                    Matcher p = PER_SEC.matcher(line);
                    if (p.find()) perSecond = num(p.group(1));
                }
                if (line.startsWith("Cost")) {
                    costNext = true;
                    continue;
                }
                if (costNext) {
                    Matcher k = COST.matcher(line);
                    if (k.matches()) cost = num(k.group(1));
                    costNext = false;
                }
            }
            if (cost > 0 && gain > 0 && cost / gain < best) {
                best = cost / gain;
                bestSlot = s.index;
            }
        }
    }

    private static void outline(AbstractContainerScreen<?> cs, GuiGraphicsExtractor g) {
        if (bestSlot < 0 || bestSlot >= cs.getMenu().slots.size()) return;
        Slot s = cs.getMenu().slots.get(bestSlot);
        de.example.riftkingextras.mixin.AbstractContainerScreenAccessor a = (de.example.riftkingextras.mixin.AbstractContainerScreenAccessor) cs;
        int x = a.riftkingextras$leftPos() + s.x, y = a.riftkingextras$topPos() + s.y;
        int c = 0xFF55FF55;
        g.fill(x - 1, y - 1, x + 17, y, c);
        g.fill(x - 1, y + 16, x + 17, y + 17, c);
        g.fill(x - 1, y, x, y + 16, c);
        g.fill(x + 16, y, x + 17, y + 16, c);
    }

    private static void tooltip(ItemStack stack, List<Component> lines) {
        if (!FunConfig.c.chocolateHelper || perSecond <= 0 || chocolate < 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.gui.screen() instanceof AbstractContainerScreen<?> cs) || !cs.getTitle().getString().contains("Chocolate Factory")) return;
        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore == null) return;
        boolean costNext = false;
        double cost = -1, gain = -1;
        for (Component c : lore.lines()) {
            String line = ScoreboardModel.plain(c).trim();
            Matcher g = GAIN.matcher(line);
            if (g.find()) gain = num(g.group(1));
            if (line.startsWith("Cost")) {
                costNext = true;
                continue;
            }
            if (costNext) {
                Matcher k = COST.matcher(line);
                if (k.matches()) cost = num(k.group(1));
                costNext = false;
            }
        }
        if (cost <= 0) return;
        double need = cost - chocolate;
        String when = need <= 0 ? "Affordable now" : "Affordable in " + SkyTimers.fmt((long) (need / perSecond * 1000));
        lines.add(Component.literal(when).withStyle(need <= 0 ? ChatFormatting.GREEN : ChatFormatting.GOLD));
        if (gain > 0) lines.add(Component.literal(String.format(Locale.ROOT, "%,.0f chocolate per +1/s", cost / gain)).withStyle(ChatFormatting.GRAY));
    }
}
