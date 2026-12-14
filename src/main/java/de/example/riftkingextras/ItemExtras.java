package de.example.riftkingextras;

import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Small item tooltip extras:
 * - Item age: when the item was made ("Obtained 12.03.2024, 2 years ago"), read from its SkyBlock data.
 * - Item notes: /mc note <text> while holding an item puts your own note into its tooltip (kept by the item's id).
 */
public final class ItemExtras {
    private ItemExtras() {}

    private static final DateTimeFormatter OUT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final DateTimeFormatter IN = DateTimeFormatter.ofPattern("M/d/yy h:mm a", Locale.US);

    static void init() {
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            try {
                add(stack, lines);
            } catch (RuntimeException ignored) {
            }
        });
    }

    private static CompoundTag data(ItemStack stack) {
        CustomData d = stack.get(DataComponents.CUSTOM_DATA);
        return d == null ? null : d.copyTag();
    }

    static String uuid(ItemStack stack) {
        CompoundTag t = data(stack);
        if (t == null) return null;
        String u = t.getStringOr("uuid", "");
        return u.isEmpty() ? null : u;
    }

    private static void add(ItemStack stack, List<Component> lines) {
        if (stack.isEmpty()) return;
        CompoundTag t = data(stack);
        if (t == null) return;
        if (FunConfig.c.itemNotesOn) {
            String u = t.getStringOr("uuid", "");
            String note = u.isEmpty() ? null : FunConfig.c.itemNotes.get(u);
            if (note != null) lines.add(Component.literal("✎ " + note).withStyle(ChatFormatting.AQUA));
        }
        if (FunConfig.c.itemAge) {
            long ms = t.getLongOr("timestamp", 0L);
            LocalDateTime when = null;
            if (ms > 1_000_000_000_000L) when = LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), ZoneId.systemDefault());
            else {
                String s = t.getStringOr("timestamp", "");
                if (!s.isEmpty()) try {
                    when = LocalDateTime.parse(s.trim().toUpperCase(Locale.ROOT), IN);
                } catch (RuntimeException ignored) {
                }
            }
            if (when != null) {
                long days = java.time.Duration.between(when, LocalDateTime.now()).toDays();
                String ago = days < 1 ? "today" : days < 60 ? days + " days ago" : days < 730 ? days / 30 + " months ago" : days / 365 + " years ago";
                lines.add(Component.literal("Obtained " + when.format(OUT) + ", " + ago).withStyle(ChatFormatting.DARK_GRAY));
            }
        }
    }

    /** /mc note <text> (empty or "clear" removes it). */
    static String note(String text) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return "Join a world first";
        String u = uuid(mc.player.getMainHandItem());
        if (u == null) return "Hold a SkyBlock item that has its own id (weapons, armor, tools, pets...)";
        if (text == null || text.isBlank() || text.trim().equalsIgnoreCase("clear")) {
            FunConfig.c.itemNotes.remove(u);
            FunConfig.save();
            return "Note removed";
        }
        FunConfig.c.itemNotes.put(u, text.trim());
        FunConfig.save();
        return "Note saved; it shows in the item's tooltip";
    }
}
