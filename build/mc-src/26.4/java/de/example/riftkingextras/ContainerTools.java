package de.example.riftkingextras;

import de.example.riftkingextras.mixin.AbstractContainerScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.Locale;

/**
 * On SkyBlock container screens: a search box that dims every slot that does not match (name or lore), and the value
 * of everything in the chest (Bazaar, lowest BIN, NPC price).
 */
public final class ContainerTools {
    private ContainerTools() {}

    private static String query = "";

    static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof AbstractContainerScreen<?> cs) || !SkyBlockState.onSkyBlock) return;
            AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) cs;
            EditBox box;
            if (MiscConfig.invSearch) {
                int bw = 90;
                int bx = acc.riftkingextras$leftPos() + acc.riftkingextras$imageWidth() - bw;
                int by = Math.max(2, acc.riftkingextras$topPos() - 16);
                box = new EditBox(client.font, bx, by, bw, 13, Component.literal("Search"));
                box.setHint(Component.literal("Search...").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
                box.setMaxLength(40);
                box.setValue(query);
                box.setResponder(v -> query = v);
                Screens.getWidgets(screen).add(box);
                // while typing, keys like E must not close the menu
                ScreenKeyboardEvents.allowKeyPress(screen).register((scr, key) -> !box.isFocused() || key.key() == 256);
            } else box = null;
            ScreenEvents.afterExtract(screen).register((scr, g) -> { int mx = g.mouseX(); int my = g.mouseY(); float delta = g.partialTicks();
                try {
                    draw(cs, acc, g);
                } catch (RuntimeException ignored) {
                }
            });
        });
    }

    private static boolean matches(ItemStack stack, String q) {
        if (stack.isEmpty()) return false;
        if (stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(q)) return true;
        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore != null) for (Component c : lore.lines()) if (c.getString().toLowerCase(Locale.ROOT).contains(q)) return true;
        return false;
    }

    private static void draw(AbstractContainerScreen<?> cs, AbstractContainerScreenAccessor acc, GuiGraphicsExtractor g) {
        int l = acc.riftkingextras$leftPos(), t = acc.riftkingextras$topPos();
        String q = query.trim().toLowerCase(Locale.ROOT);
        if (MiscConfig.invSearch && !q.isEmpty()) {
            for (Slot s : cs.getMenu().slots) {
                int x = l + s.x, y = t + s.y;
                if (matches(s.getItem(), q)) TrackerHud.border(g, x - 1, y - 1, x + 17, y + 17, Theme.accent());
                else g.fill(x, y, x + 16, y + 16, 0xC0101010);
            }
        }
        if (MiscConfig.chestValue) {
            double total = 0;
            int priced = 0;
            for (Slot s : cs.getMenu().slots) {
                if (s.container instanceof Inventory) continue;
                ItemStack st = s.getItem();
                if (st.isEmpty()) continue;
                double v = ItemPrices.value(st);
                if (v > 0) {
                    total += v * st.getCount();
                    priced++;
                }
            }
            if (priced > 0) {
                Font font = Minecraft.getInstance().font;
                String text = "Value: " + TrackerHud.fmt(Math.round(total)) + " coins";
                int y = Math.max(2, t - 13);
                g.text(font, text, l, y, TrackerHud.GOLD, true);
            }
        }
    }
}
