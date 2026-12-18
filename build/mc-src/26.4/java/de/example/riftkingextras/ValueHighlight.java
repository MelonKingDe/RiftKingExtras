package de.example.riftkingextras;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Valuable items: in chests and menus, slots whose items are worth at least the set amount (Bazaar, lowest BIN or NPC
 * price) get a gold frame, and their value can be written small in the corner.
 */
public final class ValueHighlight {
    private ValueHighlight() {}

    static final long[] THRESHOLDS = {100_000, 500_000, 1_000_000, 5_000_000, 10_000_000, 50_000_000, 100_000_000};

    static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof AbstractContainerScreen<?> cs)) return;
            ScreenEvents.afterExtract(screen).register((scr, g) -> { int mx = g.mouseX(); int my = g.mouseY(); float delta = g.partialTicks();
                if (!FunConfig.c.valueHighlight || !SkyBlockState.onSkyBlock) return;
                try {
                    draw(cs, g);
                } catch (RuntimeException ignored) {
                }
            });
        });
    }

    private static void draw(AbstractContainerScreen<?> cs, GuiGraphicsExtractor g) {
        de.example.riftkingextras.mixin.AbstractContainerScreenAccessor a = (de.example.riftkingextras.mixin.AbstractContainerScreenAccessor) cs;
        int left = a.riftkingextras$leftPos(), top = a.riftkingextras$topPos();
        long min = THRESHOLDS[Math.max(0, Math.min(THRESHOLDS.length - 1, FunConfig.c.valueThreshold))];
        Minecraft mc = Minecraft.getInstance();
        for (Slot s : cs.getMenu().slots) {
            ItemStack st = s.getItem();
            if (st.isEmpty()) continue;
            double v = ItemPrices.value(st);
            if (v <= 0) continue;
            double total = v * st.getCount();
            if (total < min) continue;
            int x = left + s.x, y = top + s.y;
            int c = total >= min * 10 ? 0xFFFF55FF : 0xFFFFAA00;
            g.fill(x, y, x + 16, y + 1, c);
            g.fill(x, y + 15, x + 16, y + 16, c);
            g.fill(x, y, x + 1, y + 16, c);
            g.fill(x + 15, y, x + 16, y + 16, c);
            if (FunConfig.c.valueLabels) {
                String t = ProfileViewerScreen.big(total);
                g.pose().pushMatrix();
                g.pose().translate(x + 1, y + 1);
                g.pose().scale(0.5f, 0.5f);
                g.text(mc.font, t, 0, 0, 0xFFFFFF55, true);
                g.pose().popMatrix();
            }
        }
    }
}
