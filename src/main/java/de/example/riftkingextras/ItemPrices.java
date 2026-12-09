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
                add(stack, lines);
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

    /** The value of one item: Bazaar sell, else lowest BIN, else NPC price; -1 if unknown. */
    static double value(ItemStack stack) {
        String id = priceId(stack);
        if (id == null) return -1;
        double v = DropPrices.bazaarSell(id);
        if (v > 0) return v;
        v = DropPrices.bin(id);
        if (v > 0) return v;
        return DropPrices.npc(id);
    }

    private static void add(ItemStack stack, List<Component> lines) {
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
