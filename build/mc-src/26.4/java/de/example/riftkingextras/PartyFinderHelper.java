package de.example.riftkingextras;

import de.example.riftkingextras.mixin.AbstractContainerScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;
import java.util.Locale;

/**
 * Party Finder: every party shows how full it is (3/5); parties whose requirements you do not meet are red, parties
 * where your class is still free are green.
 */
public final class PartyFinderHelper {
    private PartyFinderHelper() {}

    static final String[] CLASSES = {"Any", "Healer", "Mage", "Berserk", "Archer", "Tank"};

    static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof AbstractContainerScreen<?> cs) || !screen.getTitle().getString().contains("Party Finder")) return;
            ScreenEvents.afterExtract(screen).register((scr, g) -> { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
                if (!MiscConfig.partyFinder) return;
                try {
                    draw(cs, g);
                } catch (RuntimeException ignored) {
                }
            });
        });
    }

    private static void draw(AbstractContainerScreen<?> cs, GuiGraphicsExtractor g) {
        AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) cs;
        int l = acc.riftkingextras$leftPos(), t = acc.riftkingextras$topPos();
        Font font = Minecraft.getInstance().font;
        String mine = CLASSES[Math.max(0, Math.min(CLASSES.length - 1, MiscConfig.partyFinderClass))].toLowerCase(Locale.ROOT);
        List<Slot> slots = cs.getMenu().slots;
        int chest = slots.size() - 36;
        for (int i = 0; i < chest; i++) {
            Slot s = slots.get(i);
            ItemLore lore = s.getItem().get(DataComponents.LORE);
            if (lore == null) continue;
            boolean party = false, blocked = false, classTaken = false;
            int members = 0, total = 0;
            boolean inMembers = false;
            for (Component c : lore.lines()) {
                String text = c.getString();
                String low = text.toLowerCase(Locale.ROOT);
                if (low.contains("members:")) {
                    party = true;
                    inMembers = true;
                    continue;
                }
                if (inMembers) {
                    if (!text.startsWith(" ")) inMembers = false;
                    else {
                        total++;
                        if (!text.trim().equals("Empty")) {
                            members++;
                            if (!mine.equals("any") && low.contains(": " + mine)) classTaken = true;
                        }
                        continue;
                    }
                }
                if (!text.startsWith(" ") && !c.getSiblings().isEmpty()) {
                    TextColor col = c.getSiblings().get(0).getStyle().getColor();
                    if (col != null && col.getValue() == 0xFF5555 && (low.contains("require") || low.contains("you"))) blocked = true;
                }
            }
            if (!party) continue;
            int x = l + s.x, y = t + s.y;
            int tint = blocked ? 0x70FF3030 : (!mine.equals("any") && !classTaken) ? 0x6033E07A : 0;
            if (tint != 0) g.fill(x, y, x + 16, y + 16, tint);
            if (total > 0) {
                String n = members + "/" + total;
                var pose = g.pose();
                pose.pushMatrix();
                pose.translate(x + 17 - font.width(n) * 0.6f, y + 11);
                pose.scale(0.6f, 0.6f);
                g.text(font, n, 0, 0, members >= total ? 0xFFFF5555 : 0xFFFFFFFF, true);
                pose.popMatrix();
            }
        }
    }
}
