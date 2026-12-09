package de.example.riftkingextras;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * Rename your items, only for you: /mc rename <name> gives the held SkyBlock item a name of your choice (& colour codes
 * work, e.g. &6&lMy Sword), /mc rename reset gives it its real name back. Works by the item's unique id.
 */
public final class ItemRename {
    private ItemRename() {}

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("riftkingextras-renames.json");
    private static Map<String, String> names;

    private static Map<String, String> names() {
        if (names == null) {
            try {
                if (Files.exists(FILE)) names = new Gson().fromJson(Files.readString(FILE, StandardCharsets.UTF_8), new TypeToken<Map<String, String>>() {}.getType());
            } catch (Exception ignored) {
            }
            if (names == null) names = new HashMap<>();
        }
        return names;
    }

    private static void save() {
        try {
            Files.writeString(FILE, new Gson().toJson(names()), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    private static String uuid(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        String u = data.copyTag().getStringOr("uuid", "");
        return u.isEmpty() ? null : u;
    }

    /** The custom name for this item, or null. */
    public static Component name(ItemStack stack) {
        if (!MiscConfig.itemRename || names == null && !Files.exists(FILE)) return null;
        if (names().isEmpty()) return null;
        String u = uuid(stack);
        if (u == null) return null;
        String n = names().get(u);
        return n == null ? null : Component.literal(n.replace('&', '§'));
    }

    static String rename(String name) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return "Not in a world.";
        ItemStack st = mc.player.getMainHandItem();
        String u = uuid(st);
        if (u == null) return "This item has no unique id - only SkyBlock items with one can be renamed.";
        if (name.equalsIgnoreCase("reset")) {
            names().remove(u);
            save();
            return "Real name restored.";
        }
        names().put(u, name);
        save();
        return "Renamed (only you see it).";
    }
}
