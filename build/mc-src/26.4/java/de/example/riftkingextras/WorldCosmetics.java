package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Dropped items on the ground glow in their rarity colour (with a small beam for epic and up), a gentle snowfall over
 * the screen in December, and /mc price and /mc held for quick price checks.
 */
public final class WorldCosmetics {
    private WorldCosmetics() {}

    private static final List<double[]> GLOW = new ArrayList<>(); // x, y, z, color, beam
    private static int ticks = 0;

    static void init() {
        WorldDraw.register(f -> {
            if (!MiscConfig.itemGlow) return;
            for (double[] it : GLOW) {
                int c = (int) (long) it[3];
                f.box(it[0] - 0.3, it[1], it[2] - 0.3, it[0] + 0.3, it[1] + 0.6, it[2] + 0.3, (c & 0xFFFFFF) | 0x40000000, false);
                if (it[4] > 0) f.box(it[0] - 0.05, it[1] + 0.6, it[2] - 0.05, it[0] + 0.05, it[1] + 4, it[2] + 0.05, (c & 0xFFFFFF) | 0x60000000, false);
            }
        });
    }

    static void tick(Minecraft mc) {
        if (++ticks % 5 != 0) return;
        GLOW.clear();
        if (!MiscConfig.itemGlow || mc.player == null || mc.level == null || !SkyBlockState.onSkyBlock) return;
        for (ItemEntity e : mc.level.getEntitiesOfClass(ItemEntity.class, mc.player.getBoundingBox().inflate(24), x -> true)) {
            ItemStack st = e.getItem();
            int c = ItemRarity.colorOf(st);
            if (c == 0) continue;
            int rgb = c & 0xFFFFFF;
            boolean big = rgb == 0xAA00AA || rgb == 0xFFAA00 || rgb == 0xFF55FF || rgb == 0x55FFFF || rgb == 0xFF5555;
            GLOW.add(new double[]{e.getX(), e.getY(), e.getZ(), c, big ? 1 : 0});
        }
    }

    // ------------------------------------------------------------------ December snow

    private static final List<float[]> FLAKES = new ArrayList<>();
    private static final Random RNG = new Random();
    private static long last = 0;

    static boolean snowing() {
        return MiscConfig.snow == 2 || MiscConfig.snow == 1 && LocalDate.now().getMonthValue() == 12;
    }

    static void renderSnow(GuiGraphicsExtractor g) {
        if (!snowing()) {
            FLAKES.clear();
            return;
        }
        int w = g.guiWidth(), h = g.guiHeight();
        long now = System.currentTimeMillis();
        float dt = last == 0 ? 0.016f : Math.min(0.05f, (now - last) / 1000f);
        last = now;
        while (FLAKES.size() < 70) FLAKES.add(new float[]{RNG.nextFloat() * w, -RNG.nextFloat() * h, 10 + RNG.nextFloat() * 25, RNG.nextFloat() * 6.28f, 1 + RNG.nextInt(2)});
        for (float[] f : FLAKES) {
            f[1] += f[2] * dt;
            f[3] += dt;
            float x = f[0] + (float) Math.sin(f[3]) * 6;
            if (f[1] > h) {
                f[1] = -4;
                f[0] = RNG.nextFloat() * w;
            }
            int s = (int) f[4];
            g.fill(Math.round(x), Math.round(f[1]), Math.round(x) + s, Math.round(f[1]) + s, 0x90FFFFFF);
        }
    }

    // ------------------------------------------------------------------ price checks

    static void priceCheck(String name) {
        String id = DropPrices.id(name);
        double bb = DropPrices.bazaarBuyById(id), bs = DropPrices.bazaarSell(id), bin = DropPrices.bin(id), npc = DropPrices.npc(id);
        StringBuilder sb = new StringBuilder("§a[Melon] §f" + name + "§7: ");
        boolean any = false;
        if (bb > 0) { sb.append("Bazaar buy §6").append(TrackerHud.fmt(Math.round(bb))).append("§7, sell §6").append(TrackerHud.fmt(Math.round(bs))).append("§7"); any = true; }
        else if (bin > 0) { sb.append("Lowest BIN §6").append(TrackerHud.fmt(Math.round(bin))).append("§7"); any = true; }
        if (npc > 0) { sb.append(any ? ", " : "").append("NPC §e").append(TrackerHud.fmt(Math.round(npc))); any = true; }
        if (!any) sb.append("no price known (yet). An Auction House price may need a second try.");
        ChatOut.send(Component.literal(sb.toString()));
    }

    static void held() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        ItemStack st = mc.player.getMainHandItem();
        String id = ItemPrices.priceId(st);
        if (id == null) {
            ChatOut.send(Component.literal("§a[Melon] §7That item has no SkyBlock id."));
            return;
        }
        mc.keyboardHandler.setClipboard(id);
        double v = ItemPrices.value(st);
        ChatOut.send(Component.literal("§a[Melon] §f" + st.getHoverName().getString() + "§7: id §f" + id + "§7 (copied)" + (v > 0 ? ", worth §6" + TrackerHud.fmt(Math.round(v)) : "")));
    }
}
