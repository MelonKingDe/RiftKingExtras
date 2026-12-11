package de.example.riftkingextras;

import com.google.common.collect.ImmutableMultimap;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ResolvableProfile;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Items from the Hypixel API (base64 gzipped NBT in the old 1.8 format) turned into icons with their tooltips. */
final class PvItems {
    private PvItems() {}

    /** One slot: an icon, the tooltip lines (with Hypixel's colour codes), the SkyBlock id, the count and the value. */
    record Item(ItemStack stack, List<Component> tooltip, String id, String name, int count, double value) {
        String plainName() {
            return name.replaceAll("§.", "");
        }
    }

    private static volatile Map<String, DropPrices.ItemInfo> byId = null;

    static DropPrices.ItemInfo info(String id) {
        Map<String, DropPrices.ItemInfo> m = byId;
        if (m == null || m.isEmpty()) {
            Map<String, DropPrices.ItemInfo> n = new HashMap<>();
            try {
                for (DropPrices.ItemInfo i : DropPrices.items()) n.put(i.id(), i);
            } catch (RuntimeException ignored) {
            }
            if (!n.isEmpty()) byId = n;
            m = n;
        }
        return m.get(id);
    }

    /** All slots of one inventory; empty slots stay null so grids keep their shape. */
    static List<Item> decode(String b64) {
        List<Item> out = new ArrayList<>();
        if (b64 == null || b64.isEmpty()) return out;
        try {
            CompoundTag root = NbtIo.readCompressed(new ByteArrayInputStream(Base64.getDecoder().decode(b64)), NbtAccounter.unlimitedHeap());
            ListTag list = root.getListOrEmpty("i");
            for (int i = 0; i < list.size(); i++) out.add(item(list.getCompoundOrEmpty(i)));
        } catch (Exception ignored) {
        }
        return out;
    }

    static Item item(CompoundTag nbt) {
        if (nbt == null || nbt.isEmpty() || !nbt.contains("tag") && nbt.getShortOr("id", (short) 0) == 0) return null;
        CompoundTag tag = nbt.getCompoundOrEmpty("tag");
        CompoundTag extra = tag.getCompoundOrEmpty("ExtraAttributes");
        CompoundTag display = tag.getCompoundOrEmpty("display");
        String id = extra.getStringOr("id", "");
        String name = display.getStringOr("Name", id.isEmpty() ? "?" : id);
        int count = Math.max(1, nbt.getByteOr("Count", (byte) 1));
        DropPrices.ItemInfo info = id.isEmpty() ? null : info(id);
        ItemStack stack = info != null ? ItemListOverlay.icon(info).copy() : legacy(nbt.getShortOr("id", (short) 0));
        if (stack.isEmpty()) stack = new ItemStack(Items.PAPER);
        stack.setCount(Math.min(stack.getMaxStackSize(), count));
        // player head texture
        CompoundTag owner = tag.getCompoundOrEmpty("SkullOwner");
        if (!owner.isEmpty()) {
            try {
                String tex = owner.getCompoundOrEmpty("Properties").getListOrEmpty("textures").getCompoundOrEmpty(0).getStringOr("Value", "");
                if (!tex.isEmpty()) {
                    stack = new ItemStack(Items.PLAYER_HEAD, stack.getCount());
                    GameProfile gp = new GameProfile(UUID.nameUUIDFromBytes(tex.getBytes()), "pv",
                            new PropertyMap(ImmutableMultimap.of("textures", new Property("textures", tex))));
                    stack.set(DataComponents.PROFILE, ResolvableProfile.createResolved(gp));
                }
            } catch (Throwable ignored) {
            }
        }
        if (display.contains("color")) {
            try {
                stack.set(DataComponents.DYED_COLOR, new DyedItemColor(display.getIntOr("color", 0)));
            } catch (Throwable ignored) {
            }
        }
        stack = ItemTextures.dress(stack, id, extra, name);
        if (!tag.getListOrEmpty("ench").isEmpty()) stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        double value = value(id, extra) * count;
        List<Component> tip = new ArrayList<>();
        tip.add(Component.literal(name));
        ListTag lore = display.getListOrEmpty("Lore");
        for (int i = 0; i < lore.size(); i++) tip.add(Component.literal(lore.getStringOr(i, "")));
        if (value > 0) {
            tip.add(Component.literal(""));
            tip.add(Component.literal("§6Value: §e" + TrackerHud.fmt(Math.round(value)) + " coins"));
        }
        return new Item(stack, tip, id, name, count, value);
    }

    /** Price of one item: bazaar sell, lowest BIN or NPC price (pets and books by their special ids). */
    static double value(String id, CompoundTag extra) {
        if (id == null || id.isEmpty()) return 0;
        String key = id;
        if (id.equals("PET")) {
            try {
                JsonObject pet = JsonParser.parseString(extra.getStringOr("petInfo", "{}")).getAsJsonObject();
                if (pet.has("type") && pet.has("tier")) key = "PET_" + pet.get("type").getAsString() + "?Rarity=" + pet.get("tier").getAsString();
            } catch (RuntimeException ignored) {
            }
        } else if (id.equals("ENCHANTED_BOOK")) {
            CompoundTag ench = extra.getCompoundOrEmpty("enchantments");
            if (ench.size() == 1) {
                String n = ench.keySet().iterator().next();
                key = "ENCHANTMENT_" + n.toUpperCase(Locale.ROOT) + "_" + ench.getIntOr(n, 1);
            }
        }
        double v = DropPrices.bazaarSell(key);
        if (v <= 0) v = DropPrices.bin(key);
        if (v <= 0) v = DropPrices.npc(key);
        return Math.max(0, v);
    }

    /** A few old numeric ids for items without a SkyBlock id. */
    private static ItemStack legacy(int id) {
        return new ItemStack(switch (id) {
            case 1 -> Items.STONE;
            case 3 -> Items.DIRT;
            case 4 -> Items.COBBLESTONE;
            case 17 -> Items.OAK_LOG;
            case 54 -> Items.CHEST;
            case 102, 160 -> Items.GLASS_PANE;
            case 261 -> Items.BOW;
            case 262 -> Items.ARROW;
            case 264 -> Items.DIAMOND;
            case 276 -> Items.DIAMOND_SWORD;
            case 278 -> Items.DIAMOND_PICKAXE;
            case 339 -> Items.PAPER;
            case 340 -> Items.BOOK;
            case 346 -> Items.FISHING_ROD;
            case 368 -> Items.ENDER_PEARL;
            case 397 -> Items.PLAYER_HEAD;
            case 399 -> Items.NETHER_STAR;
            case 403 -> Items.ENCHANTED_BOOK;
            default -> Items.BARRIER;
        });
    }
}
