package de.example.riftkingextras;

import de.example.riftkingextras.mixin.AbstractContainerScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Experimentation Table solvers: Ultrasequencer (the numbers are remembered and the next one is highlighted),
 * Chronomatron (the colour order is remembered and the next colour highlighted) and Superpairs (every revealed item
 * stays visible on its slot, pairs are marked).
 */
public final class ExperimentSolvers {
    private ExperimentSolvers() {}

    private enum Kind { ULTRA, CHRONO, SUPERPAIRS }

    private static Kind kind;
    // Ultrasequencer: slot -> number
    private static final Map<Integer, Integer> NUMBERS = new HashMap<>();
    // Chronomatron: colour order of this round, the slot that is lit right now
    private static final List<String> COLORS = new ArrayList<>();
    private static int litSlot = -1;
    private static int clicks = 0;
    private static boolean wasShowing = true;
    // Superpairs: slot -> revealed item
    private static final Map<Integer, ItemStack> SEEN = new HashMap<>();

    static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof AbstractContainerScreen<?> cs)) return;
            String title = screen.getTitle().getString();
            Kind k = title.startsWith("Ultrasequencer (") ? Kind.ULTRA : title.startsWith("Chronomatron (") ? Kind.CHRONO
                    : title.startsWith("Superpairs (") ? Kind.SUPERPAIRS : null;
            if (k == null) return;
            kind = k;
            NUMBERS.clear();
            COLORS.clear();
            SEEN.clear();
            clicks = 0;
            litSlot = -1;
            wasShowing = true;
            ScreenEvents.afterExtract(screen).register((scr, g) -> { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
                try {
                    if (MiscConfig.experiments) update(cs, g);
                } catch (RuntimeException ignored) {
                }
            });
            ScreenMouseEvents.afterMouseClick(screen).register((scr, event, consumed) -> {
                clicks++;
                return consumed;
            });
        });
    }

    private static String timer(AbstractContainerScreen<?> cs) {
        List<Slot> slots = cs.getMenu().slots;
        return slots.size() > 49 ? slots.get(49).getItem().getHoverName().getString() : "";
    }

    private static String color(ItemStack st) {
        String p = BuiltInRegistries.ITEM.getKey(st.getItem()).getPath();
        return p.replace("_stained_glass_pane", "").replace("_stained_glass", "").replace("_terracotta", "");
    }

    private static void update(AbstractContainerScreen<?> cs, GuiGraphicsExtractor g) {
        AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) cs;
        int l = acc.riftkingextras$leftPos(), t = acc.riftkingextras$topPos();
        Font font = Minecraft.getInstance().font;
        List<Slot> slots = cs.getMenu().slots;
        int chest = Math.min(54, slots.size() - 36);
        boolean showing = timer(cs).startsWith("Remember");
        if (showing && !wasShowing) {
            // a new round: remember again, count clicks from zero
            if (kind == Kind.CHRONO) COLORS.clear();
            clicks = 0;
        }
        if (!showing && wasShowing) clicks = 0;
        wasShowing = showing;

        switch (kind) {
            case ULTRA -> {
                if (showing) {
                    for (int i = 0; i < Math.min(45, chest); i++) {
                        ItemStack st = slots.get(i).getItem();
                        String p = BuiltInRegistries.ITEM.getKey(st.getItem()).getPath();
                        if (!st.isEmpty() && !p.contains("glass")) NUMBERS.put(i, st.getCount());
                    }
                } else {
                    int next = clicks + 1;
                    for (Map.Entry<Integer, Integer> e : NUMBERS.entrySet()) {
                        Slot s = slots.get(e.getKey());
                        int x = l + s.x, y = t + s.y;
                        if (e.getValue() == next) g.fill(x, y, x + 16, y + 16, 0xA033E07A);
                        String n = String.valueOf(e.getValue());
                        g.text(font, n, x + 9 - font.width(n) / 2, y + 4, e.getValue() < next ? 0xFF808080 : 0xFFFFFFFF, true);
                    }
                }
            }
            case CHRONO -> {
                if (showing) {
                    int lit = -1;
                    for (int i = 9; i < chest - 9; i++) if (slots.get(i).getItem().hasFoil()) {
                        lit = i;
                        break;
                    }
                    if (lit >= 0 && lit != litSlot) COLORS.add(color(slots.get(lit).getItem()));
                    litSlot = lit;
                } else if (clicks < COLORS.size()) {
                    String want = COLORS.get(clicks);
                    for (int i = 9; i < chest - 9; i++) {
                        ItemStack st = slots.get(i).getItem();
                        if (!st.isEmpty() && color(st).equals(want)) {
                            Slot s = slots.get(i);
                            g.fill(l + s.x, t + s.y, l + s.x + 16, t + s.y + 16, 0xA033E07A);
                        }
                    }
                    String order = (clicks + 1) + " / " + COLORS.size() + ": " + want.replace('_', ' ');
                    g.text(font, order, l + 8, t - 11, 0xFF33E07A, true);
                }
            }
            case SUPERPAIRS -> {
                for (int i = 0; i < chest; i++) {
                    ItemStack st = slots.get(i).getItem();
                    String p = BuiltInRegistries.ITEM.getKey(st.getItem()).getPath();
                    boolean hidden = st.isEmpty() || p.endsWith("stained_glass") || p.endsWith("stained_glass_pane");
                    if (!hidden) SEEN.put(i, st.copy());
                }
                Map<String, Integer> counts = new HashMap<>();
                for (ItemStack st : SEEN.values()) counts.merge(st.getHoverName().getString(), 1, Integer::sum);
                for (Map.Entry<Integer, ItemStack> e : SEEN.entrySet()) {
                    Slot s = slots.get(e.getKey());
                    ItemStack cur = s.getItem();
                    String p = BuiltInRegistries.ITEM.getKey(cur.getItem()).getPath();
                    if (!(cur.isEmpty() || p.endsWith("stained_glass") || p.endsWith("stained_glass_pane"))) continue;
                    int x = l + s.x, y = t + s.y;
                    boolean pair = counts.getOrDefault(e.getValue().getHoverName().getString(), 0) >= 2;
                    g.fill(x, y, x + 16, y + 16, pair ? 0xC033E07A : 0xC0303038);
                    g.item(e.getValue(), x, y);
                }
            }
        }
    }
}
