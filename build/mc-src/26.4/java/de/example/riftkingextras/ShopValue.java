package de.example.riftkingextras;

import de.example.riftkingextras.mixin.AbstractContainerScreenAccessor;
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

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Shop helpers: in shops that sell for Bits or Copper every item shows how many coins you get per Bit / Copper (the
 * best one is highlighted), and in Sacks the value of everything stored.
 */
public final class ShopValue {
    private ShopValue() {}

    private static final Pattern COST = Pattern.compile("^([\\d,]+) (Bits|Copper)$");
    private static final Pattern STORED = Pattern.compile("Stored: ([\\d,]+)/");

    static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof AbstractContainerScreen<?> cs)) return;
            String title = screen.getTitle().getString();
            ScreenEvents.afterExtract(screen).register((scr, g) -> { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
                if (!MiscConfig.shopValue || !SkyBlockState.onSkyBlock) return;
                try {
                    if (title.contains("Sack")) sacks(cs, g);
                    else currency(cs, g);
                } catch (RuntimeException ignored) {
                }
            });
        });
    }

    private static void currency(AbstractContainerScreen<?> cs, GuiGraphicsExtractor g) {
        AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) cs;
        int l = acc.riftkingextras$leftPos(), t = acc.riftkingextras$topPos();
        Font font = Minecraft.getInstance().font;
        int chest = cs.getMenu().slots.size() - 36;
        double best = 0;
        Slot bestSlot = null;
        double[] per = new double[chest];
        for (int i = 0; i < chest; i++) {
            Slot s = cs.getMenu().slots.get(i);
            ItemStack st = s.getItem();
            ItemLore lore = st.get(DataComponents.LORE);
            if (lore == null) continue;
            long cost = -1;
            for (Component c : lore.lines()) {
                Matcher m = COST.matcher(c.getString().trim());
                if (m.matches()) cost = Long.parseLong(m.group(1).replace(",", ""));
            }
            if (cost <= 0) continue;
            double v = ItemPrices.value(st);
            if (v <= 0) v = DropPrices.price(st.getHoverName().getString());
            if (v <= 0) continue;
            per[i] = v * st.getCount() / cost;
            if (per[i] > best) {
                best = per[i];
                bestSlot = s;
            }
        }
        for (int i = 0; i < chest; i++) {
            if (per[i] <= 0) continue;
            Slot s = cs.getMenu().slots.get(i);
            String txt = per[i] >= 1000 ? String.format(Locale.ROOT, "%.1fk", per[i] / 1000) : String.format(Locale.ROOT, "%.0f", per[i]);
            var pose = g.pose();
            pose.pushMatrix();
            pose.translate(l + s.x, t + s.y);
            pose.scale(0.55f, 0.55f);
            g.text(font, txt, 0, 0, s == bestSlot ? 0xFF55FF55 : 0xFFFFD24A, true);
            pose.popMatrix();
        }
        if (bestSlot != null) TrackerHud.border(g, l + bestSlot.x - 1, t + bestSlot.y - 1, l + bestSlot.x + 17, t + bestSlot.y + 17, 0xFF55FF55);
    }

    private static void sacks(AbstractContainerScreen<?> cs, GuiGraphicsExtractor g) {
        AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) cs;
        int l = acc.riftkingextras$leftPos(), t = acc.riftkingextras$topPos();
        int chest = cs.getMenu().slots.size() - 36;
        double total = 0;
        for (int i = 0; i < chest; i++) {
            ItemStack st = cs.getMenu().slots.get(i).getItem();
            ItemLore lore = st.get(DataComponents.LORE);
            if (lore == null) continue;
            for (Component c : lore.lines()) {
                Matcher m = STORED.matcher(c.getString());
                if (m.find()) {
                    long n = Long.parseLong(m.group(1).replace(",", ""));
                    double v = DropPrices.price(st.getHoverName().getString());
                    if (v > 0) total += v * n;
                }
            }
        }
        if (total > 0) {
            Font font = Minecraft.getInstance().font;
            String txt = "Sack value: " + TrackerHud.fmt(Math.round(total)) + " coins";
            g.text(font, txt, l + acc.riftkingextras$imageWidth() - font.width(txt), Math.max(2, t - 13), TrackerHud.GOLD, true);
        }
    }
}
