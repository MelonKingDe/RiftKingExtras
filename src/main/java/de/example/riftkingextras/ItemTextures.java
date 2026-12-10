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
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null || ++ticks % 20 != 0) return;
            try {
                for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) learn(mc.player.getInventory().getItem(i));
                if (mc.player.containerMenu != null) for (Slot s : mc.player.containerMenu.slots) learn(s.getItem());
            } catch (RuntimeException ignored) {
            }
            if (dirty && ticks % 200 == 0) save();
        });
    }

    private static void learn(ItemStack st) {
        if (st == null || st.isEmpty()) return;
        CustomData cd = st.get(DataComponents.CUSTOM_DATA);
        Identifier model = st.get(DataComponents.ITEM_MODEL);
        if (cd == null || model == null) return;
        String id = cd.copyTag().getStringOr("id", "");
        if (id.isEmpty()) return;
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

    /** Gives a stack the SkyBlock id, attributes, name and (if known) the server's item model. Changes the stack. */
    static ItemStack dress(ItemStack st, String id, CompoundTag attributes, String name) {
        if (st == null || st.isEmpty() || id == null || id.isEmpty()) return st;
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
