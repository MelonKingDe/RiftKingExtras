package de.example.riftkingextras;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;

import java.io.ByteArrayInputStream;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * A rough networth from a profile in the Hypixel API: the items in inventory, armor, equipment, ender chest,
 * wardrobe, backpacks and the accessory bag, plus pets, purse and bank, priced with Bazaar, lowest BIN (as far as
 * known) and NPC prices.
 */
public final class Networth {
    private Networth() {}

    /** Category -> coins. */
    static Map<String, Double> compute(JsonObject member, JsonObject profile) {
        Map<String, Double> out = new LinkedHashMap<>();
        JsonObject inv = member.has("inventory") && member.get("inventory").isJsonObject() ? member.getAsJsonObject("inventory") : null;
        if (inv != null) {
            out.put("Inventory", data(inv, "inv_contents"));
            out.put("Armor", data(inv, "inv_armor") + data(inv, "equipment_contents"));
            out.put("Ender chest", data(inv, "ender_chest_contents"));
            out.put("Wardrobe", data(inv, "wardrobe_contents"));
            double bp = 0;
            if (inv.has("backpack_contents") && inv.get("backpack_contents").isJsonObject())
                for (Map.Entry<String, JsonElement> e : inv.getAsJsonObject("backpack_contents").entrySet())
                    if (e.getValue().isJsonObject() && e.getValue().getAsJsonObject().has("data")) bp += decode(e.getValue().getAsJsonObject().get("data").getAsString());
            out.put("Backpacks", bp);
            JsonObject bags = inv.has("bag_contents") && inv.get("bag_contents").isJsonObject() ? inv.getAsJsonObject("bag_contents") : null;
            if (bags != null) out.put("Accessories", data(bags, "talisman_bag"));
        }
        double pets = 0;
        JsonObject pd = member.has("pets_data") && member.get("pets_data").isJsonObject() ? member.getAsJsonObject("pets_data") : null;
        if (pd != null && pd.has("pets") && pd.get("pets").isJsonArray()) {
            for (JsonElement e : pd.getAsJsonArray("pets")) {
                JsonObject p = e.getAsJsonObject();
                if (!p.has("type") || !p.has("tier")) continue;
                double v = DropPrices.priceById("PET_" + p.get("type").getAsString() + "?Rarity=" + p.get("tier").getAsString());
                if (v > 0) pets += v;
            }
        }
        out.put("Pets", pets);
        JsonObject cur = member.has("currencies") && member.get("currencies").isJsonObject() ? member.getAsJsonObject("currencies") : null;
        double purse = cur != null && cur.has("coin_purse") ? cur.get("coin_purse").getAsDouble() : 0;
        double bank = profile.has("banking") && profile.get("banking").isJsonObject() && profile.getAsJsonObject("banking").has("balance")
                ? profile.getAsJsonObject("banking").get("balance").getAsDouble() : 0;
        out.put("Purse and bank", purse + bank);
        return out;
    }

    private static double data(JsonObject parent, String key) {
        if (!parent.has(key) || !parent.get(key).isJsonObject()) return 0;
        JsonObject o = parent.getAsJsonObject(key);
        return o.has("data") ? decode(o.get("data").getAsString()) : 0;
    }

    /** Base64 gzipped NBT with a list "i" of items -> their value. */
    private static double decode(String b64) {
        try {
            CompoundTag root = NbtIo.readCompressed(new ByteArrayInputStream(Base64.getDecoder().decode(b64)), NbtAccounter.unlimitedHeap());
            ListTag list = root.getListOrEmpty("i");
            double total = 0;
            for (int i = 0; i < list.size(); i++) {
                CompoundTag item = list.getCompoundOrEmpty(i);
                if (item.isEmpty()) continue;
                int count = Math.max(1, item.getByteOr("Count", (byte) 1));
                CompoundTag extra = item.getCompoundOrEmpty("tag").getCompoundOrEmpty("ExtraAttributes");
                String id = extra.getStringOr("id", "");
                if (id.isEmpty()) continue;
                if (id.equals("PET")) {
                    try {
                        JsonObject pet = JsonParser.parseString(extra.getStringOr("petInfo", "{}")).getAsJsonObject();
                        if (pet.has("type") && pet.has("tier")) id = "PET_" + pet.get("type").getAsString() + "?Rarity=" + pet.get("tier").getAsString();
                    } catch (RuntimeException ignored) {
                    }
                } else if (id.equals("ENCHANTED_BOOK")) {
                    CompoundTag ench = extra.getCompoundOrEmpty("enchantments");
                    if (ench.size() == 1) {
                        String n = ench.keySet().iterator().next();
                        id = "ENCHANTMENT_" + n.toUpperCase(Locale.ROOT) + "_" + ench.getIntOr(n, 1);
                    }
                }
                double v = DropPrices.bazaarSell(id);
                if (v <= 0) v = DropPrices.bin(id);
                if (v <= 0) v = DropPrices.npc(id);
                if (v > 0) total += v * count;
            }
            return total;
        } catch (Exception e) {
            return 0;
        }
    }
}
