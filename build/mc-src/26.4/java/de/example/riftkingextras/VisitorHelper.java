package de.example.riftkingextras;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Garden visitors: next to a visitor's menu a panel lists what they want, what it costs to buy on the Bazaar, the
 * rewards and the coins per copper, so you see at once whether the offer is worth it.
 */
public final class VisitorHelper {
    private VisitorHelper() {}

    private static final Pattern AMOUNT = Pattern.compile("^(.+?)\\s+x([\\d,]+)$");
    private static final Pattern COPPER = Pattern.compile("\\+([\\d,]+) Copper");

    static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof AbstractContainerScreen<?> cs)) return;
            ScreenEvents.afterExtract(screen).register((scr, g) -> { int mx = g.mouseX(); int my = g.mouseY(); float delta = g.partialTicks();
                try {
                    if (MiscConfig.gardenVisitors && SkyBlockState.inGarden) draw(cs, g);
                } catch (RuntimeException ignored) {
                }
            });
        });
    }

    private record Need(String name, long amount, double unit) {}

    private static void draw(AbstractContainerScreen<?> cs, GuiGraphicsExtractor g) {
        ItemStack offer = null;
        for (Slot s : cs.getMenu().slots) {
            ItemStack st = s.getItem();
            if (!st.isEmpty() && st.getHoverName().getString().contains("Accept Offer")) {
                offer = st;
                break;
            }
        }
        if (offer == null) return;
        ItemLore lore = offer.get(DataComponents.LORE);
        if (lore == null) return;
        List<Need> needs = new ArrayList<>();
        List<String> rewards = new ArrayList<>();
        long copper = 0;
        int mode = 0; // 1 items, 2 rewards
        for (Component c : lore.lines()) {
            String s = ScoreboardModel.plain(c).trim();
            if (s.isEmpty()) {
                if (mode != 0) mode = mode == 1 ? 0 : 0;
                continue;
            }
            if (s.startsWith("Items Required")) {
                mode = 1;
                continue;
            }
            if (s.startsWith("Rewards")) {
                mode = 2;
                continue;
            }
            if (mode == 1) {
                Matcher m = AMOUNT.matcher(s);
                String name = s;
                long amount = 1;
                if (m.matches()) {
                    name = m.group(1).trim();
                    amount = Long.parseLong(m.group(2).replace(",", ""));
                }
                needs.add(new Need(name, amount, DropPrices.buyPrice(name)));
            } else if (mode == 2) {
                rewards.add(s);
                Matcher m = COPPER.matcher(s);
                if (m.find()) copper = Long.parseLong(m.group(1).replace(",", ""));
            }
        }
        if (needs.isEmpty()) return;

        Font font = Minecraft.getInstance().font;
        int w = 160;
        int lines = 2 + needs.size() + 1 + rewards.size() + (copper > 0 ? 1 : 0);
        int h = 8 + lines * 11;
        int x = 6, y = Math.max(6, (g.guiHeight() - h) / 2);
        TrackerHud.rrect(g, x, y, x + w, y + h, 0xE00E0E14);
        TrackerHud.border(g, x, y, x + w, y + h, Theme.accent());
        int ty = y + 5;
        g.text(font, "VISITOR", x + 7, ty, Theme.accent(), false);
        ty += 13;
        double total = 0;
        boolean missing = false;
        for (Need n : needs) {
            String name = font.plainSubstrByWidth(n.name() + " x" + TrackerHud.fmt(n.amount()), w - 60);
            g.text(font, name, x + 7, ty, 0xFFFFFFFF, false);
            String cost;
            if (n.unit() > 0) {
                double c = n.unit() * n.amount();
                total += c;
                cost = TrackerHud.fmt(Math.round(c));
            } else {
                cost = "?";
                missing = true;
            }
            TrackerHud.right(g, font, cost, x + w - 7, ty, TrackerHud.GOLD);
            ty += 11;
        }
        TrackerHud.rect(g, x + 6, ty - 1, x + w - 6, ty, 0x22FFFFFF);
        g.text(font, "Cost", x + 7, ty + 1, TrackerHud.LIGHT, false);
        TrackerHud.right(g, font, (missing ? "> " : "") + TrackerHud.fmt(Math.round(total)) + " coins", x + w - 7, ty + 1, TrackerHud.GOLD);
        ty += 13;
        for (String r : rewards) {
            g.text(font, font.plainSubstrByWidth(r, w - 14), x + 7, ty, 0xFF9AE6B4, false);
            ty += 11;
        }
        if (copper > 0) {
            String cpc = TrackerHud.fmt(Math.round(total / copper)) + " coins / copper";
            g.text(font, cpc, x + 7, ty, TrackerHud.LIGHT, false);
        }
    }
}
