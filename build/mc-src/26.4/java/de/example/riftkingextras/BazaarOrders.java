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
import net.minecraft.world.item.component.ItemLore;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Your Bazaar orders: filled orders are green ("claim!"), outbid buy orders and undercut sell offers are red, the
 * others are marked as still on top.
 */
public final class BazaarOrders {
    private BazaarOrders() {}

    private static final Pattern PRICE = Pattern.compile("Price per unit: ([\\d,.]+) coins");
    private static final Pattern FILLED = Pattern.compile("Filled: ([\\d,]+)/([\\d,]+)");

    static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof AbstractContainerScreen<?> cs)) return;
            String title = screen.getTitle().getString();
            if (title.contains("Manage Auctions") || title.contains("Your Bids") || title.contains("Co-op Auctions")) {
                ScreenEvents.afterExtract(screen).register((scr, g) -> { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
                    if (!MiscConfig.bazaarOrders) return;
                    try {
                        auctions(cs, g);
                    } catch (RuntimeException ignored) {
                    }
                });
                return;
            }
            if (!title.contains("Bazaar Orders")) return;
            ScreenEvents.afterExtract(screen).register((scr, g) -> { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
                if (!MiscConfig.bazaarOrders) return;
                try {
                    draw(cs, g);
                } catch (RuntimeException ignored) {
                }
            });
        });
    }

    /** Your auctions and bids: sold / won ones green ("claim"), expired ones red. */
    private static void auctions(AbstractContainerScreen<?> cs, GuiGraphicsExtractor g) {
        AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) cs;
        int l = acc.riftkingextras$leftPos(), t = acc.riftkingextras$topPos();
        Font font = Minecraft.getInstance().font;
        int chest = cs.getMenu().slots.size() - 36;
        for (int i = 0; i < chest; i++) {
            Slot s = cs.getMenu().slots.get(i);
            ItemLore lore = s.getItem().get(DataComponents.LORE);
            if (lore == null) continue;
            String tag = null;
            int color = 0;
            for (Component c : lore.lines()) {
                String line = c.getString();
                if (line.contains("Status: Sold") || line.contains("Status: Ended") && line.contains("won") || line.contains("Did you win") || line.contains("You won")) {
                    tag = "claim";
                    color = 0xFF55FF55;
                } else if (line.contains("Status: Expired") || line.contains("Expired!")) {
                    tag = "expired";
                    color = 0xFFFF5555;
                } else if (line.contains("Outbid") || line.contains("outbid")) {
                    tag = "outbid";
                    color = 0xFFFF5555;
                }
            }
            if (tag == null) continue;
            int x = l + s.x, y = t + s.y;
            g.fill(x, y, x + 16, y + 16, (color & 0xFFFFFF) | 0x50000000);
            var pose = g.pose();
            pose.pushMatrix();
            pose.translate(x + 8 - font.width(tag) * 0.25f, y + 11);
            pose.scale(0.5f, 0.5f);
            g.text(font, tag, 0, 0, color, true);
            pose.popMatrix();
        }
    }

    private static void draw(AbstractContainerScreen<?> cs, GuiGraphicsExtractor g) {
        AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) cs;
        int l = acc.riftkingextras$leftPos(), t = acc.riftkingextras$topPos();
        Font font = Minecraft.getInstance().font;
        int chest = cs.getMenu().slots.size() - 36;
        for (int i = 0; i < chest; i++) {
            Slot s = cs.getMenu().slots.get(i);
            String name = s.getItem().getHoverName().getString();
            boolean buy = name.startsWith("BUY "), sell = name.startsWith("SELL ");
            if (!buy && !sell) continue;
            String item = name.substring(buy ? 4 : 5).trim();
            ItemLore lore = s.getItem().get(DataComponents.LORE);
            if (lore == null) continue;
            double price = -1;
            boolean full = false;
            for (Component c : lore.lines()) {
                String line = c.getString();
                Matcher m = PRICE.matcher(line);
                if (m.find()) price = Double.parseDouble(m.group(1).replace(",", ""));
                Matcher f = FILLED.matcher(line);
                if (f.find() && f.group(1).equals(f.group(2))) full = true;
                if (line.contains("100%")) full = true;
            }
            int x = l + s.x, y = t + s.y;
            String tag;
            int color;
            if (full) {
                tag = "claim";
                color = 0xFF55FF55;
            } else {
                String id = DropPrices.id(item);
                // Hypixel's sellPrice is the best buy order, buyPrice the best sell offer
                double best = buy ? DropPrices.bazaarSell(id) : DropPrices.bazaarBuyById(id);
                if (price <= 0 || best <= 0) continue;
                boolean beaten = buy ? best > price + 0.05 : best < price - 0.05;
                tag = beaten ? (buy ? "outbid" : "undercut") : "top";
                color = beaten ? 0xFFFF5555 : 0xFF55FFFF;
            }
            g.fill(x, y, x + 16, y + 16, (color & 0xFFFFFF) | 0x50000000);
            var pose = g.pose();
            pose.pushMatrix();
            pose.translate(x + 8 - font.width(tag) * 0.25f, y + 11);
            pose.scale(0.5f, 0.5f);
            g.text(font, tag, 0, 0, color, true);
            pose.popMatrix();
        }
    }
}
