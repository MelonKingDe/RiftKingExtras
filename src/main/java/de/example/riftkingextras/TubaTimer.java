package de.example.riftkingextras;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;

/**
 * Weird Tuba / Weirder Tuba: a green "R" where the stack number sits while Howl is ready, and a countdown
 * from 20 (one per second) after you right-click with the tuba in your hand.
 */
public final class TubaTimer {
    public static final long COOLDOWN_MS = 20_000;
    private static volatile long readyAt = 0;

    private TubaTimer() {}

    static boolean isTuba(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        String id = MotesPrices.skyBlockId(stack);
        if (id != null) return id.equals("WEIRDER_TUBA") || id.equals("WEIRD_TUBA");
        String name = stack.getHoverName().getString();
        return name.contains("Weirder Tuba") || name.contains("Weird Tuba");
    }

    private static void used(ItemStack stack) {
        if (!RkeConfig.tubaTimer || !isTuba(stack)) return;
        if (System.currentTimeMillis() >= readyAt) readyAt = System.currentTimeMillis() + COOLDOWN_MS;
    }

    public static void register() {
        UseItemCallback.EVENT.register((player, level, hand) -> {
            if (level.isClientSide()) used(player.getItemInHand(hand));
            return InteractionResult.PASS;
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (level.isClientSide()) used(player.getItemInHand(hand));
            return InteractionResult.PASS;
        });
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide()) used(player.getItemInHand(hand));
            return InteractionResult.PASS;
        });
    }

    /** The text drawn on the item: "R" (ready) or the seconds left, or null for other items. */
    public static String label(ItemStack stack) {
        if (!RkeConfig.tubaTimer || !isTuba(stack)) return null;
        long left = readyAt - System.currentTimeMillis();
        if (left <= 0) return "R";
        return String.valueOf((left + 999) / 1000);
    }

    public static int color(String label) {
        return "R".equals(label) ? 0xFF55FF55 : 0xFFFFAA00;
    }
}
