package de.example.riftkingextras;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.List;
import java.util.Locale;

/**
 * Prices in item tooltips: Bazaar buy and sell, the lowest BIN on the Auction House (Coflnet) and the NPC price, for one
 * and for the whole stack. Pets are priced with their rarity, enchanted books by their enchantment.
 */
public final class ItemPrices {
    private ItemPrices() {}

    static void init() {
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            try {
                add(stack, lines, flag.isAdvanced());
            } catch (RuntimeException ignored) {
            }
        });
    }

    /** The id prices are known by: pets with rarity, books by their (single) enchantment. */
    static String priceId(ItemStack stack) {
        String id = MotesPrices.skyBlockId(stack);
        if (id == null) return null;
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        CompoundTag tag = data == null ? null : data.copyTag();
        if (id.equals("PET") && tag != null) {
            try {
                JsonObject pet = JsonParser.parseString(tag.getStringOr("petInfo", "{}")).getAsJsonObject();
                if (pet.has("type") && pet.has("tier")) return "PET_" + pet.get("type").getAsString() + "?Rarity=" + pet.get("tier").getAsString();
            } catch (RuntimeException ignored) {
            }
        }
        if (id.equals("ENCHANTED_BOOK") && tag != null) {
            CompoundTag ench = tag.getCompoundOrEmpty("enchantments");
            if (ench.size() == 1) {
                String name = ench.keySet().iterator().next();
                return "ENCHANTMENT_" + name.toUpperCase(Locale.ROOT) + "_" + ench.getIntOr(name, 1);
            }
        }
        return id;
    }

    private static final java.util.Map<ItemStack, double[]> CACHE = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** The value of one item: Bazaar sell, else lowest BIN, else NPC price; -1 if unknown. Cached for 3 s per stack. */
    static double value(ItemStack stack) {
        long now = System.currentTimeMillis();
        double[] c = CACHE.get(stack);
        if (c != null && now - c[1] < 3000) return c[0];
        double v = computeValue(stack);
        CACHE.put(stack, new double[]{v, now});
        return v;
    }

    private static double computeValue(ItemStack stack) {
        String id = priceId(stack);
        if (id == null) return -1;
        double v = DropPrices.bazaarSell(id);
        if (v > 0) return v;
        v = DropPrices.bin(id);
        if (v > 0) return v;
        return DropPrices.npc(id);
    }

    private static final java.time.format.DateTimeFormatter DATE = java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy").withZone(java.time.ZoneId.systemDefault());

    /** Item details from its SkyBlock data: when you got it, Hot Potato Books, recombobulated, stars, museum. */
    private static void details(ItemStack stack, List<Component> lines, boolean advanced) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return;
        CompoundTag tag = data.copyTag();
        if (!tag.contains("id")) return;
        List<String> parts = new java.util.ArrayList<>();
        try {
            long ts = tag.getLongOr("timestamp", 0);
            if (ts > 0) {
                long days = (System.currentTimeMillis() - ts) / 86_400_000L;
                String ago = days < 1 ? "today" : days < 60 ? days + " days ago" : days < 730 ? days / 30 + " months ago" : days / 365 + " years ago";
                parts.add("Obtained " + DATE.format(java.time.Instant.ofEpochMilli(ts)) + " (" + ago + ")");
            }
        } catch (RuntimeException ignored) {
        }
        int hpb = tag.getIntOr("hot_potato_count", 0);
        if (hpb > 0) parts.add(Math.min(hpb, 10) + (hpb > 10 ? " HPB + " + (hpb - 10) + " Fuming" : " HPB"));
        if (tag.getIntOr("rarity_upgrades", 0) > 0) parts.add("Recombobulated");
        int stars = Math.max(tag.getIntOr("upgrade_level", 0), tag.getIntOr("dungeon_item_level", 0));
        if (stars > 0) parts.add(stars + "\u272A");
        if (tag.getBooleanOr("donated_museum", false)) parts.add("In museum");
        if (!parts.isEmpty()) lines.add(Component.literal(String.join("  \u00B7  ", parts)).withStyle(ChatFormatting.DARK_GRAY));
        if (advanced) lines.add(Component.literal("SkyBlock ID: " + tag.getStringOr("id", "")).withStyle(ChatFormatting.DARK_GRAY));
    }

    private static void add(ItemStack stack, List<Component> lines) {
        add(stack, lines, false);
    }

    private static void add(ItemStack stack, List<Component> lines, boolean advanced) {
        if (MiscConfig.itemDetails && !stack.isEmpty() && SkyBlockState.onSkyBlock) details(stack, lines, advanced);
        if (!MiscConfig.itemPrices || stack.isEmpty() || !SkyBlockState.onSkyBlock) return;
        String id = priceId(stack);
        if (id == null) return;
        int n = stack.getCount();
        if (DropPrices.onBazaar(id)) {
            double buy = DropPrices.bazaarBuyById(id), sell = DropPrices.bazaarSell(id);
            lines.add(line("Bazaar buy", buy, n, ChatFormatting.GOLD));
            lines.add(line("Bazaar sell", sell, n, ChatFormatting.GOLD));
            if (MiscConfig.itemPricesFlip && buy > 0 && sell > 0) {
                double margin = buy - sell;
                lines.add(Component.literal(String.format(java.util.Locale.ROOT, "Flip margin: %s (%.1f%%)", TrackerHud.fmt(Math.round(margin)), margin * 100 / sell)).withStyle(ChatFormatting.DARK_AQUA));
            }
        } else {
            double bin = DropPrices.bin(id);
            if (bin > 0) lines.add(line("Lowest BIN", bin, n, ChatFormatting.GOLD));
            else if (MiscConfig.dropsCoflnet) lines.add(Component.literal("Lowest BIN: loading...").withStyle(ChatFormatting.DARK_GRAY));
        }
        double npc = DropPrices.npc(id);
        if (npc > 0 && MiscConfig.itemPricesNpc) lines.add(line("NPC sell", npc, n, ChatFormatting.YELLOW));
    }

    private static Component line(String label, double each, int n, ChatFormatting color) {
        String t = label + ": " + TrackerHud.fmt(Math.round(each));
        if (n > 1) t += "  (" + n + "x: " + TrackerHud.fmt(Math.round(each * n)) + ")";
        return Component.literal(t).withStyle(color);
    }
}
