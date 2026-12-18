package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A small list under the crosshair of what just came into (or left) your inventory: "+64 Enchanted Hay Bale". */
public final class ItemPickups {
    private ItemPickups() {}

    private static final class Entry {
        ItemStack icon;
        String name;
        int amount;
        long time;
    }

    private static Map<String, Integer> last = null;
    private static final Map<String, ItemStack> ICONS = new HashMap<>();
    private static final LinkedHashMap<String, Entry> SHOWN = new LinkedHashMap<>();
    private static int ticks = 0;

    static void tick(Minecraft mc) {
        if (!MiscConfig.itemPickups || mc.player == null || ++ticks % 4 != 0) return;
        if (mc.gui.screen() != null) {
            last = null; // moving items around in menus is not a pickup
            return;
        }
        Map<String, Integer> now = new HashMap<>();
        Inventory inv = mc.player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.isEmpty()) continue;
            String name = st.getHoverName().getString();
            if (name.contains("SkyBlock Menu")) continue;
            now.merge(name, st.getCount(), Integer::sum);
            ICONS.putIfAbsent(name, st.copyWithCount(1));
        }
        if (last != null) {
            Map<String, Integer> all = new HashMap<>(now);
            for (String k : last.keySet()) all.putIfAbsent(k, 0);
            for (Map.Entry<String, Integer> e : all.entrySet()) {
                int d = e.getValue() - last.getOrDefault(e.getKey(), 0);
                if (d == 0) continue;
                Entry en = SHOWN.remove(e.getKey());
                if (en == null) {
                    en = new Entry();
                    en.name = e.getKey();
                    en.icon = ICONS.getOrDefault(e.getKey(), ItemStack.EMPTY);
                }
                en.amount += d;
                en.time = System.currentTimeMillis();
                SHOWN.put(e.getKey(), en);
            }
        }
        last = now;
        long t = System.currentTimeMillis();
        SHOWN.values().removeIf(e -> t - e.time > 4000 || e.amount == 0);
    }

    static void render(GuiGraphicsExtractor g) {
        if (!MiscConfig.itemPickups || SHOWN.isEmpty()) return;
        Font font = Minecraft.getInstance().font;
        List<Entry> list = new ArrayList<>(SHOWN.values());
        int x = g.guiWidth() / 2 + 12, y = g.guiHeight() / 2 + 12;
        long t = System.currentTimeMillis();
        int n = 0;
        for (int i = list.size() - 1; i >= 0 && n < 6; i--, n++) {
            Entry e = list.get(i);
            float fade = Math.min(1f, (4000 - (t - e.time)) / 600f);
            int a = (int) (Math.max(0.05f, fade) * 255) << 24;
            String txt = (e.amount > 0 ? "+" : "") + e.amount + " " + e.name;
            var pose = g.pose();
            pose.pushMatrix();
            pose.translate(x, y + n * 11);
            pose.scale(0.6f, 0.6f);
            if (!e.icon.isEmpty()) g.item(e.icon, 0, 0);
            pose.popMatrix();
            g.text(font, txt, x + 12, y + n * 11, a | (e.amount > 0 ? 0x9AE6B4 : 0xFF8080), true);
        }
    }
}
