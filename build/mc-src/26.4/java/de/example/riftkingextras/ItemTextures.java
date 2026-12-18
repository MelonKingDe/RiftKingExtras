package de.example.riftkingextras;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Makes items we build ourselves (profile viewer, item list) look like the real ones, so texture packs apply:
 * they get the SkyBlock id in custom_data (what SkyBlock resource packs check) and the custom name. The item model
 * the server's own resource pack uses for an id is learned from items you see in your inventory and in menus,
 * and remembered between sessions.
 */
public final class ItemTextures {
    private ItemTextures() {}

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("riftkingextras-itemmodels.json");
    private static final Map<String, String> MODELS = new ConcurrentHashMap<>();
    /** The real stack last seen for each SkyBlock id (this session, plus the saved ones once a world is loaded). */
    private static final Map<String, ItemStack> SEEN = new ConcurrentHashMap<>();
    private static final Path STACK_FILE = FabricLoader.getInstance().getConfigDir().resolve("riftkingextras-itemlooks.json");
    private static com.google.gson.JsonObject pendingStacks = null;
    private static boolean stacksDirty = false;
    /** Goes up whenever a new model is learned, so caches of dressed stacks can rebuild. */
    static volatile int version = 0;
    private static boolean dirty = false;
    private static int ticks = 0;

    static void init() {
        try {
            if (Files.exists(FILE)) {
                Map<String, String> m = new Gson().fromJson(Files.readString(FILE), new TypeToken<Map<String, String>>() {}.getType());
                if (m != null) MODELS.putAll(m);
            }
        } catch (Exception ignored) {
        }
        try {
            if (Files.exists(STACK_FILE)) pendingStacks = com.google.gson.JsonParser.parseString(Files.readString(STACK_FILE)).getAsJsonObject();
        } catch (Exception ignored) {
        }
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null || ++ticks % 20 != 0) return;
            if (pendingStacks != null && mc.level != null) loadStacks(mc);
            try {
                for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) learn(mc.player.getInventory().getItem(i));
                if (mc.player.containerMenu != null) for (Slot s : mc.player.containerMenu.slots) learn(s.getItem());
            } catch (RuntimeException ignored) {
            }
            if (dirty && ticks % 200 == 0) save();
            if (stacksDirty && ticks % 600 == 0 && mc.level != null) saveStacks(mc);
        });
    }

    private static void learn(ItemStack st) {
        if (st == null || st.isEmpty()) return;
        CustomData cd = st.get(DataComponents.CUSTOM_DATA);
        if (cd == null) return;
        String id = cd.copyTag().getStringOr("id", "");
        if (id.isEmpty()) return;
        ItemStack old = SEEN.get(id);
        if (old == null || !look(old).equals(look(st))) {
            SEEN.put(id, st.copyWithCount(1));
            stacksDirty = true;
            version++;
        }
        Identifier model = st.get(DataComponents.ITEM_MODEL);
        if (model == null) return;
        if (model.equals(BuiltInRegistries.ITEM.getKey(st.getItem()))) return; // just the vanilla model
        String m = model.toString();
        if (!m.equals(MODELS.put(id, m))) {
            dirty = true;
            version++;
        }
    }

    private static void save() {
        dirty = false;
        try {
            Files.writeString(FILE, new Gson().toJson(MODELS));
        } catch (Exception ignored) {
        }
    }

    /** What decides how an item looks (so changing lore or timers don't count as a new look). */
    private static String look(ItemStack st) {
        return BuiltInRegistries.ITEM.getKey(st.getItem()) + "|" + st.get(DataComponents.ITEM_MODEL) + "|" + st.get(DataComponents.CUSTOM_MODEL_DATA)
                + "|" + st.get(DataComponents.PROFILE) + "|" + st.get(DataComponents.DYED_COLOR);
    }

    private static void loadStacks(Minecraft mc) {
        com.google.gson.JsonObject o = pendingStacks;
        pendingStacks = null;
        try {
            var ops = mc.level.registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
            for (Map.Entry<String, com.google.gson.JsonElement> e : o.entrySet()) {
                if (SEEN.containsKey(e.getKey())) continue;
                ItemStack.CODEC.parse(ops, e.getValue()).result().ifPresent(st -> SEEN.put(e.getKey(), st));
            }
            version++;
        } catch (RuntimeException ignored) {
        }
    }

    private static void saveStacks(Minecraft mc) {
        stacksDirty = false;
        try {
            var ops = mc.level.registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE);
            com.google.gson.JsonObject out = new com.google.gson.JsonObject();
            for (Map.Entry<String, ItemStack> e : SEEN.entrySet())
                ItemStack.CODEC.encodeStart(ops, e.getValue()).result().ifPresent(j -> out.add(e.getKey(), j));
            Files.writeString(STACK_FILE, out.toString());
        } catch (Exception ignored) {
        }
    }

    /** The real stack of this SkyBlock id as last seen in game (server textures and all), or null. */
    static ItemStack seen(String id) {
        ItemStack st = id == null ? null : SEEN.get(id);
        return st == null ? null : st.copy();
    }

    /**
     * Gives a stack the SkyBlock id, attributes, name and (if known) the server's item model. When the real item was
     * seen in game before, its look (item, model, head, colour) is used instead, so server resource packs apply.
     */
    static ItemStack dress(ItemStack st, String id, CompoundTag attributes, String name) {
        if (st == null || st.isEmpty() || id == null || id.isEmpty()) return st;
        ItemStack real = seen(id);
        if (real != null) {
            real.setCount(Math.max(1, Math.min(real.getMaxStackSize(), st.getCount())));
            // this item's own head skin and dye colour win over the remembered one
            if (st.has(DataComponents.PROFILE)) real.set(DataComponents.PROFILE, st.get(DataComponents.PROFILE));
            if (st.has(DataComponents.DYED_COLOR)) real.set(DataComponents.DYED_COLOR, st.get(DataComponents.DYED_COLOR));
            return real;
        }
        try {
            CompoundTag t = attributes != null ? attributes.copy() : new CompoundTag();
            if (!t.contains("id")) t.putString("id", id);
            st.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
            if (name != null && !name.isEmpty()) st.set(DataComponents.CUSTOM_NAME, Component.literal(name));
            String m = MODELS.get(id);
            if (m != null) {
                Identifier ident = Identifier.tryParse(m);
                if (ident != null && Minecraft.getInstance().getModelManager() != null) st.set(DataComponents.ITEM_MODEL, ident);
            }
        } catch (RuntimeException ignored) {
        }
        return st;
    }
}
