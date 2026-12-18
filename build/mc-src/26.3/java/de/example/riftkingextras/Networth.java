package de.example.riftkingextras;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Networth like the common SkyBlock networth model, every upgrade counted at full price (SkyCrypt / SkyHelper style): every item is its base price
 * plus what was applied to it (hot potato books, recombobulator, stars, enchantments, gemstones, reforge stone,
 * scrolls, drill and rod parts, dyes, runes...). Pets are priced by level between their level 1 and level 100
 * (200) prices. Includes inventory, armor, equipment, wardrobe (also the new loadouts), ender chest, backpacks,
 * vault, all bags, sacks, essence, museum, pets, purse and bank.
 *
 * <p>Prices: the public SkyHelper price list (lowest BIN / bazaar for every item, enchantment and pet level),
 * falling back to our own bazaar and BIN prices. Item data (stars, categories): the public Hypixel items API.
 * Pet levels and reforge stones: the public NEU repository.
 */
public final class Networth {
    private Networth() {}

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private static volatile Map<String, Double> prices = Map.of();
    private static volatile long pricesAt = 0;
    private static volatile Map<String, JsonObject> items = Map.of();
    private static volatile List<Integer> petLevels = List.of();
    private static volatile Map<String, Integer> rarityOffset = Map.of();
    private static volatile Map<String, Integer> petMax = Map.of();
    private static volatile Map<String, String> reforgeStones = Map.of();

    private static final String[] TIERS = {"COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC", "DIVINE", "SPECIAL", "VERY_SPECIAL", "ULTIMATE"};
    private static final String[] MASTER_STARS = {"FIRST_MASTER_STAR", "SECOND_MASTER_STAR", "THIRD_MASTER_STAR", "FOURTH_MASTER_STAR", "FIFTH_MASTER_STAR"};
    private static final Set<String> STACKING = Set.of("EXPERTISE", "COMPACT", "ABSORB", "CULTIVATING", "CHAMPION", "HECATOMB", "TOXOPHILITE");
    private static final Set<String> RECOMB_CATEGORIES = Set.of("ACCESSORY", "NECKLACE", "GLOVES", "BRACELET", "BELT", "CLOAK", "VACUUM");
    /** Enchantment -> {item that upgrades it, level from which it was used}. */
    private static final Map<String, Object[]> ENCHANT_UPGRADES = Map.of(
            "SCAVENGER", new Object[]{"GOLDEN_BOUNTY", 6}, "PESTERMINATOR", new Object[]{"PESTHUNTING_GUIDE", 6},
            "LUCK_OF_THE_SEA", new Object[]{"GOLD_BOTTLE_CAP", 7}, "PISCARY", new Object[]{"TROUBLED_BUBBLE", 7},
            "FRAIL", new Object[]{"SEVERED_PINCER", 7}, "SPIKED_HOOK", new Object[]{"OCTOPUS_TENDRIL", 7},
            "CHARM", new Object[]{"CHAIN_END_TIMES", 6}, "VENOMOUS", new Object[]{"FATEFUL_STINGER", 7});
    /** ExtraAttributes counter -> item applied that many times. */
    private static final String[][] COUNTED = {{"art_of_war_count", "THE_ART_OF_WAR"}, {"artOfPeaceApplied", "THE_ART_OF_PEACE"},
            {"tuned_transmission", "TRANSMISSION_TUNER"}, {"wood_singularity_count", "WOOD_SINGULARITY"},
            {"divan_powder_coating", "DIVAN_POWDER_COATING"}, {"farming_for_dummies_count", "FARMING_FOR_DUMMIES"},
            {"jalapeno_count", "JALAPENO_BOOK"}, {"mana_disintegrator_count", "MANA_DISINTEGRATOR"}, {"polarvoid", "POLARVOID_BOOK"}};

    // ------------------------------------------------------------------ data

    private static JsonElement getJson(String url) throws Exception {
        HttpResponse<String> r = HTTP.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(30)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() != 200) throw new IllegalStateException("HTTP " + r.statusCode());
        return JsonParser.parseString(r.body());
    }

    private static synchronized void ensureData() {
        if (prices.isEmpty() || System.currentTimeMillis() - pricesAt > 30 * 60_000L) {
            try {
                Map<String, Double> m = new HashMap<>();
                for (Map.Entry<String, JsonElement> e : getJson("https://raw.githubusercontent.com/SkyHelperBot/Prices/main/pricesV2.json").getAsJsonObject().entrySet())
                    if (e.getValue().isJsonPrimitive() && e.getValue().getAsJsonPrimitive().isNumber() && e.getValue().getAsDouble() > 0)
                        m.put(e.getKey().toUpperCase(Locale.ROOT), e.getValue().getAsDouble());
                if (!m.isEmpty()) {
                    prices = m;
                    pricesAt = System.currentTimeMillis();
                }
            } catch (Exception ignored) {
            }
        }
        if (items.isEmpty()) {
            try {
                Map<String, JsonObject> m = new HashMap<>();
                for (JsonElement e : getJson("https://api.hypixel.net/v2/resources/skyblock/items").getAsJsonObject().getAsJsonArray("items")) {
                    JsonObject o = e.getAsJsonObject();
                    if (o.has("id")) m.put(o.get("id").getAsString(), o);
                }
                items = m;
            } catch (Exception ignored) {
            }
        }
        if (petLevels.isEmpty()) {
            try {
                JsonObject p = getJson("https://raw.githubusercontent.com/NotEnoughUpdates/NotEnoughUpdates-REPO/master/constants/pets.json").getAsJsonObject();
                List<Integer> lv = new ArrayList<>();
                for (JsonElement e : p.getAsJsonArray("pet_levels")) lv.add(e.getAsInt());
                Map<String, Integer> off = new HashMap<>();
                for (Map.Entry<String, JsonElement> e : p.getAsJsonObject("pet_rarity_offset").entrySet()) off.put(e.getKey(), e.getValue().getAsInt());
                Map<String, Integer> max = new HashMap<>();
                if (p.has("custom_pet_leveling")) {
                    for (Map.Entry<String, JsonElement> e : p.getAsJsonObject("custom_pet_leveling").entrySet()) {
                        JsonObject c = e.getValue().getAsJsonObject();
                        if (c.has("max_level")) max.put(e.getKey(), c.get("max_level").getAsInt());
                        if (c.has("pet_levels") && lv.size() < 300)
                            for (JsonElement x : c.getAsJsonArray("pet_levels")) lv.add(x.getAsInt());
                    }
                }
                rarityOffset = off;
                petMax = max;
                petLevels = lv;
            } catch (Exception ignored) {
            }
        }
        if (reforgeStones.isEmpty()) {
            try {
                Map<String, String> m = new HashMap<>();
                for (Map.Entry<String, JsonElement> e : getJson("https://raw.githubusercontent.com/NotEnoughUpdates/NotEnoughUpdates-REPO/master/constants/reforgestones.json").getAsJsonObject().entrySet()) {
                    JsonObject o = e.getValue().getAsJsonObject();
                    if (o.has("reforgeName")) m.put(o.get("reforgeName").getAsString().toLowerCase(Locale.ROOT).replace(' ', '_').replace("'", ""), e.getKey());
                }
                reforgeStones = m;
            } catch (Exception ignored) {
            }
        }
    }

    /** Best known price of one item id (SkyHelper list, then our bazaar / BIN). */
    static double price(String id) {
        if (id == null || id.isEmpty()) return 0;
        String k = id.toUpperCase(Locale.ROOT);
        Double p = prices.get(k);
        if (p != null) return p;
        double v = DropPrices.bazaarSell(k);
        if (v <= 0) v = DropPrices.bin(k);
        return Math.max(0, v);
    }

    // ------------------------------------------------------------------ totals

    /** Category -> coins. Blocking (downloads price lists the first time), call it off the render thread. */
    static Map<String, Double> compute(JsonObject member, JsonObject profile) {
        return compute(member, profile, null);
    }

    static Map<String, Double> compute(JsonObject member, JsonObject profile, JsonObject museumMember) {
        ensureData();
        Map<String, Double> out = new LinkedHashMap<>();
        JsonObject inv = obj(member, "inventory");
        JsonObject bags = obj(inv, "bag_contents");
        out.put("Inventory", sum(field(inv, "inv_contents")));
        out.put("Armor", sum(field(inv, "inv_armor")));
        double equip = sum(field(inv, "equipment_contents"));
        double wardrobe = 0;
        JsonObject loadout = obj(member, "loadout");
        JsonObject armorLayouts = obj(loadout, "armor");
        if (armorLayouts != null) {
            for (Map.Entry<String, JsonElement> e : armorLayouts.entrySet())
                if (e.getValue().isJsonObject())
                    for (String slot : new String[]{"HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS"}) wardrobe += sum(decode(e.getValue().getAsJsonObject().get(slot)));
        }
        if (wardrobe == 0) wardrobe = sum(field(inv, "wardrobe_contents"));
        JsonObject equipLayouts = obj(loadout, "equipment");
        if (equipLayouts != null) {
            for (Map.Entry<String, JsonElement> e : equipLayouts.entrySet())
                if (e.getValue().isJsonObject())
                    for (int s = 1; s <= 4; s++) equip += sum(decode(e.getValue().getAsJsonObject().get("EQUIPMENT_SLOT_" + s)));
        }
        out.put("Equipment", equip);
        out.put("Wardrobe", wardrobe);
        out.put("Ender chest", sum(field(inv, "ender_chest_contents")));
        double storage = 0;
        for (String key : new String[]{"backpack_contents", "backpack_icons"}) {
            JsonObject bp = obj(inv, key);
            if (bp != null) for (Map.Entry<String, JsonElement> e : bp.entrySet()) storage += sum(decode(e.getValue()));
        }
        out.put("Storage", storage);
        out.put("Personal vault", sum(field(inv, "personal_vault_contents")));
        out.put("Accessories", sum(field(bags, "talisman_bag")));
        double bagSum = 0;
        for (String b : new String[]{"fishing_bag", "potion_bag", "quiver", "sacks_bag"}) bagSum += sum(field(bags, b));
        JsonObject shared = obj(member, "shared_inventory");
        for (String b : new String[]{"candy_inventory_contents", "carnival_mask_inventory_contents"}) bagSum += sum(field(shared, b));
        out.put("Bags", bagSum);
        // sacks
        double sacks = 0;
        JsonObject counts = obj(inv, "sacks_counts");
        if (counts == null) counts = obj(member, "sacks_counts");
        if (counts != null)
            for (Map.Entry<String, JsonElement> e : counts.entrySet())
                if (e.getValue().isJsonPrimitive() && e.getValue().getAsDouble() > 0) sacks += price(e.getKey()) * e.getValue().getAsDouble();
        out.put("Sacks", sacks);
        // essence
        double essence = 0;
        JsonObject ess = obj(obj(member, "currencies"), "essence");
        if (ess != null)
            for (Map.Entry<String, JsonElement> e : ess.entrySet()) {
                double amount = e.getValue().isJsonObject() ? num(e.getValue().getAsJsonObject(), "current")
                        : e.getValue().isJsonPrimitive() ? e.getValue().getAsDouble() : 0;
                if (amount > 0) essence += price("ESSENCE_" + e.getKey().toUpperCase(Locale.ROOT)) * amount;
            }
        out.put("Essence", essence);
        // museum
        if (museumMember != null) {
            double museum = 0;
            JsonObject mi = obj(museumMember, "items");
            if (mi != null)
                for (Map.Entry<String, JsonElement> e : mi.entrySet()) {
                    JsonObject v = e.getValue().isJsonObject() ? e.getValue().getAsJsonObject() : null;
                    if (v == null || v.has("borrowing") && v.get("borrowing").getAsBoolean()) continue;
                    museum += sum(decode(v.get("items")));
                }
            if (museumMember.has("special") && museumMember.get("special").isJsonArray())
                for (JsonElement e : museumMember.getAsJsonArray("special"))
                    if (e.isJsonObject()) museum += sum(decode(e.getAsJsonObject().get("items")));
            out.put("Museum", museum);
        }
        // pets
        double pets = 0;
        JsonObject pd = obj(member, "pets_data");
        if (pd != null && pd.has("pets") && pd.get("pets").isJsonArray())
            for (JsonElement e : pd.getAsJsonArray("pets")) if (e.isJsonObject()) pets += petValue(e.getAsJsonObject());
        out.put("Pets", pets);
        double purse = num(obj(member, "currencies"), "coin_purse");
        double bank = num(obj(profile, "banking"), "balance");
        if (bank <= 0) bank = num(obj(member, "profile"), "bank_account");
        out.put("Purse and bank", purse + bank);
        return out;
    }

    // ------------------------------------------------------------------ items

    private static List<CompoundTag> field(JsonObject parent, String key) {
        return parent == null ? List.of() : decode(parent.get(key));
    }

    /** A {"type":0,"data":"..."} object or a plain base64 string -> the item tags (empty slots skipped). */
    static List<CompoundTag> decode(JsonElement el) {
        String b64 = null;
        if (el != null && el.isJsonObject() && el.getAsJsonObject().has("data") && el.getAsJsonObject().get("data").isJsonPrimitive())
            b64 = el.getAsJsonObject().get("data").getAsString();
        else if (el != null && el.isJsonPrimitive()) b64 = el.getAsString();
        List<CompoundTag> out = new ArrayList<>();
        if (b64 == null || b64.isEmpty()) return out;
        try {
            CompoundTag root = NbtIo.readCompressed(new ByteArrayInputStream(Base64.getDecoder().decode(b64)), NbtAccounter.unlimitedHeap());
            ListTag list = root.getListOrEmpty("i");
            for (int i = 0; i < list.size(); i++) {
                CompoundTag t = list.getCompoundOrEmpty(i);
                if (!t.isEmpty()) out.add(t);
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private static double sum(List<CompoundTag> list) {
        double s = 0;
        for (CompoundTag t : list) {
            try {
                s += itemValue(t);
            } catch (RuntimeException ignored) {
            }
        }
        return s;
    }

    /** Value of one item stack from the API (NBT with tag.ExtraAttributes). */
    static double itemValue(CompoundTag nbt) {
        int count = Math.max(1, nbt.getByteOr("Count", (byte) 1));
        CompoundTag tag = nbt.getCompoundOrEmpty("tag");
        CompoundTag ea = tag.getCompoundOrEmpty("ExtraAttributes");
        String id = ea.getStringOr("id", "");
        if (id.isEmpty()) return 0;
        // items holding other items
        if (id.endsWith("_BACKPACK") || id.equals("NEW_YEAR_CAKE_BAG") || id.endsWith("_SACK")) {
            double inner = 0;
            for (String k : ea.keySet()) {
                if (!k.endsWith("_data") && !k.equals("new_year_cake_bag_data")) continue;
                byte[] raw = ea.getByteArray(k).orElse(null);
                if (raw == null) continue;
                try {
                    CompoundTag root = NbtIo.readCompressed(new ByteArrayInputStream(raw), NbtAccounter.unlimitedHeap());
                    ListTag l = root.getListOrEmpty("i");
                    for (int i = 0; i < l.size(); i++) if (!l.getCompoundOrEmpty(i).isEmpty()) inner += itemValue(l.getCompoundOrEmpty(i));
                } catch (Exception ignored) {
                }
            }
            return inner + price(id) * count;
        }
        if (id.equals("PET")) {
            try {
                return petValue(JsonParser.parseString(ea.getStringOr("petInfo", "{}")).getAsJsonObject());
            } catch (RuntimeException e) {
                return 0;
            }
        }
        JsonObject info = items.get(id);
        String category = info != null && info.has("category") ? info.get("category").getAsString() : "";
        // base price (with the variants that have their own price)
        String priceId = id;
        String skin = ea.getStringOr("skin", "");
        if (!skin.isEmpty() && price(id + "_SKINNED_" + skin) > price(id)) priceId = id + "_SKINNED_" + skin;
        if ((id.equals("RUNE") || id.equals("UNIQUE_RUNE"))) {
            CompoundTag runes = ea.getCompoundOrEmpty("runes");
            if (!runes.isEmpty()) {
                String type = runes.keySet().iterator().next();
                priceId = ("RUNE_" + type + "_" + runes.getIntOr(type, 1)).toUpperCase(Locale.ROOT);
            }
        }
        if (id.equals("NEW_YEAR_CAKE")) priceId = "NEW_YEAR_CAKE_" + ea.getIntOr("new_years_cake", 0);
        if (ea.contains("is_shiny") && price(id + "_SHINY") > 0) priceId = id + "_SHINY";
        if (id.startsWith("STARRED_") && price(id) <= 0) priceId = id.substring(8);
        if (id.equals("ENCHANTED_BOOK")) {
            CompoundTag ench = ea.getCompoundOrEmpty("enchantments");
            double v = 0;
            for (String n : ench.keySet()) v += price("ENCHANTMENT_" + n.toUpperCase(Locale.ROOT) + "_" + ench.getIntOr(n, 1));
            return v * count;
        }
        double total = price(priceId) * count;
        // hot potato / fuming
        int hpb = ea.getIntOr("hot_potato_count", 0);
        if (hpb > 0) {
            total += price("HOT_POTATO_BOOK") * Math.min(10, hpb);
            if (hpb > 10) total += price("FUMING_POTATO_BOOK") * (hpb - 10);
        }
        // recombobulator
        if (ea.getIntOr("rarity_upgrades", 0) > 0 && !ea.contains("item_tier")) {
            ListTag lore = tag.getCompoundOrEmpty("display").getListOrEmpty("Lore");
            String last = lore.isEmpty() ? "" : lore.getStringOr(lore.size() - 1, "");
            if (!ea.getCompoundOrEmpty("enchantments").isEmpty() || RECOMB_CATEGORIES.contains(category)
                    || last.contains("ACCESSORY") || last.contains("HATCESSORY") || id.startsWith("DIVAN_") || id.startsWith("FERMENTO_"))
                total += price("RECOMBOBULATOR_3000");
        }
        for (String[] c : COUNTED) {
            int n = ea.getIntOr(c[0], 0);
            if (n > 0) total += price(c[1]) * n;
        }
        if (ea.contains("ethermerge")) total += price("ETHERWARP_CONDUIT");
        // stars
        int stars = Math.max(ea.getIntOr("upgrade_level", 0), ea.getIntOr("dungeon_item_level", 0));
        if (stars > 0) {
            JsonArray costs = info != null && info.has("upgrade_costs") ? info.getAsJsonArray("upgrade_costs") : null;
            if (costs != null) {
                for (int i = 0; i < Math.min(stars, costs.size()); i++) {
                    JsonElement step = costs.get(i);
                    if (step.isJsonArray()) for (JsonElement c : step.getAsJsonArray()) total += starCost(c.getAsJsonObject());
                    else if (step.isJsonObject()) total += starCost(step.getAsJsonObject());
                }
            }
            if (stars > 5 && (costs == null || costs.size() <= 5))
                for (int i = 0; i < Math.min(5, stars - 5); i++) total += price(MASTER_STARS[i]);
        }
        // reforge stone
        String modifier = ea.getStringOr("modifier", "");
        if (!modifier.isEmpty() && !category.equals("ACCESSORY")) {
            String stone = reforgeStones.get(modifier.toLowerCase(Locale.ROOT));
            if (stone != null) total += price(stone);
        }
        // enrichment
        String enrich = ea.getStringOr("talisman_enrichment", "");
        if (!enrich.isEmpty()) {
            double min = Double.MAX_VALUE;
            for (String s : new String[]{"CRITICAL_CHANCE", "CRITICAL_DAMAGE", "DEFENSE", "HEALTH", "INTELLIGENCE", "MAGIC_FIND", "WALK_SPEED",
                    "STRENGTH", "ATTACK_SPEED", "FEROCITY", "SEA_CREATURE_CHANCE"}) {
                double p = price("TALISMAN_ENRICHMENT_" + s);
                if (p > 0) min = Math.min(min, p);
            }
            if (min < Double.MAX_VALUE) total += min;
        }
        // gemstones
        CompoundTag gems = ea.getCompoundOrEmpty("gems");
        for (String key : gems.keySet()) {
            if (key.equals("unlocked_slots") || key.endsWith("_gem")) continue;
            Tag v = gems.get(key);
            String quality = v instanceof CompoundTag ct ? ct.getStringOr("quality", "") : gems.getStringOr(key, "");
            if (quality.isEmpty()) continue;
            String type = gems.getStringOr(key + "_gem", "");
            if (type.isEmpty()) type = key.contains("_") ? key.substring(0, key.indexOf('_')) : key;
            total += price((quality + "_" + type + "_GEM").toUpperCase(Locale.ROOT));
        }
        // scrolls, drill and rod parts
        ListTag scrolls = ea.getListOrEmpty("ability_scroll");
        for (int i = 0; i < scrolls.size(); i++) total += price(scrolls.getStringOr(i, ""));
        for (String k : new String[]{"drill_part_upgrade_module", "drill_part_fuel_tank", "drill_part_engine"}) total += price(ea.getStringOr(k, ""));
        for (String k : new String[]{"line", "hook", "sinker"}) total += price(ea.getCompoundOrEmpty(k).getStringOr("part", ""));
        // enchantments
        CompoundTag ench = ea.getCompoundOrEmpty("enchantments");
        for (String n : ench.keySet()) {
            String name = n.toUpperCase(Locale.ROOT);
            int lvl = ench.getIntOr(n, 1);
            if (name.equals("SCAVENGER") && lvl == 5) continue;
            if ((id.equals("BONE_BOOMERANG") || id.equals("DEATH_BOW")) && (name.equals("OVERLOAD") || name.equals("POWER") || name.equals("ULTIMATE_SOUL_EATER"))) continue;
            if (id.contains("GARDENING_") && name.equals("REPLENISH")) continue;
            if (name.equals("EFFICIENCY") && lvl >= 6 && !id.startsWith("PROMISING_"))
                total += price("SIL_EX") * (lvl - (id.equals("STONK_PICKAXE") ? 6 : 5));
            Object[] up = ENCHANT_UPGRADES.get(name);
            if (up != null && lvl >= (int) up[1]) total += price((String) up[0]);
            total += price("ENCHANTMENT_" + name + "_" + (STACKING.contains(name) ? 1 : lvl));
        }
        // cosmetics on the item
        total += price(ea.getStringOr("dye_item", ""));
        CompoundTag runes = ea.getCompoundOrEmpty("runes");
        if (!runes.isEmpty() && !id.startsWith("RUNE")) {
            String type = runes.keySet().iterator().next();
            total += price(("RUNE_" + type + "_" + runes.getIntOr(type, 1)).toUpperCase(Locale.ROOT));
        }
        return total;
    }

    private static double starCost(JsonObject c) {
        int amount = c.has("amount") ? c.get("amount").getAsInt() : 0;
        if (c.has("essence_type")) return price("ESSENCE_" + c.get("essence_type").getAsString().toUpperCase(Locale.ROOT)) * amount;
        if (c.has("item_id")) return price(c.get("item_id").getAsString()) * amount;
        return 0;
    }

    // ------------------------------------------------------------------ pets

    static double petValue(JsonObject pet) {
        if (pet == null || !pet.has("type") || !pet.has("tier")) return 0;
        String type = pet.get("type").getAsString(), tier = pet.get("tier").getAsString();
        double exp = num(pet, "exp");
        String held = pet.has("heldItem") && !pet.get("heldItem").isJsonNull() ? pet.get("heldItem").getAsString() : "";
        String skin = pet.has("skin") && !pet.get("skin").isJsonNull() ? pet.get("skin").getAsString() : "";
        int tierIdx = 0;
        for (int i = 0; i < TIERS.length; i++) if (TIERS[i].equals(tier)) tierIdx = i;
        String boosted = TIERS[Math.min(TIERS.length - 1, tierIdx + (held.equals("PET_ITEM_TIER_BOOST") ? 1 : 0))];
        String base = tier + "_" + type, skinned = base + (skin.isEmpty() ? "" : "_SKINNED_" + skin);
        double l1 = Math.max(price("LVL_1_" + base), skin.isEmpty() ? 0 : price("LVL_1_" + skinned));
        double l100 = Math.max(price("LVL_100_" + base), skin.isEmpty() ? 0 : price("LVL_100_" + skinned));
        double l200 = Math.max(price("LVL_200_" + base), skin.isEmpty() ? 0 : price("LVL_200_" + skinned));
        // level from exp
        int maxLevel = petMax.getOrDefault(type, 100);
        int offset = rarityOffset.getOrDefault(type.equals("BINGO") ? "COMMON" : boosted, 0);
        List<Integer> table = petLevels;
        int level = 1;
        double spent = 0, xpTo100 = 0;
        for (int i = offset; i < Math.min(table.size(), offset + 99); i++) xpTo100 += table.get(i);
        for (int i = offset; i < table.size() && level < maxLevel; i++) {
            if (spent + table.get(i) > exp) break;
            spent += table.get(i);
            level++;
        }
        double value = l200 > 0 ? l200 : l100;
        if (level < 100 && xpTo100 > 0 && l100 > 0) value = (l100 - l1) / xpTo100 * exp + l1;
        else if (level > 100 && level < 200 && l200 > 0) value = (l200 - l100) / 100.0 * (level - 100) + l100;
        if (value <= 0) value = l1;
        if (!held.isEmpty()) value += price(held);
        if (!skin.isEmpty() && price("LVL_100_" + skinned) <= 0) {
            double s = price("PET_SKIN_" + skin);
            value += s;
        }
        return Math.max(0, value);
    }

    // ------------------------------------------------------------------ json

    private static JsonObject obj(JsonObject o, String key) {
        return o != null && o.has(key) && o.get(key).isJsonObject() ? o.getAsJsonObject(key) : null;
    }

    private static double num(JsonObject o, String key) {
        return o != null && o.has(key) && o.get(key).isJsonPrimitive() && o.get(key).getAsJsonPrimitive().isNumber() ? o.get(key).getAsDouble() : 0;
    }
}
