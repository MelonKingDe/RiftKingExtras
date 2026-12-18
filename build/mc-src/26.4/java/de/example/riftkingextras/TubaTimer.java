package de.example.riftkingextras;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;

/**
 * Weird Tuba / Weirder Tuba: a green "R" where the stack number sits while Howl is ready, and a countdown
 * from 20 (one per second) once Howl was really used: after a right click with the tuba the action bar has to show
 * the mana cost ("-X Mana (Howl)", or mana spent right after the click). No mana, no countdown.
 */
public final class TubaTimer {
    public static final long COOLDOWN_MS = 20_000;
    private static volatile long readyAt = 0;
    private static volatile long clickedAt = 0;
    private static final java.util.regex.Pattern HOWL = java.util.regex.Pattern.compile("\\d[\\d,]*\\s*Mana\\s*\\(\\s*Howl\\s*\\)", java.util.regex.Pattern.CASE_INSENSITIVE);
    private static final java.util.regex.Pattern MANA_SPENT = java.util.regex.Pattern.compile("-\\s*\\d[\\d,]*\\s*Mana", java.util.regex.Pattern.CASE_INSENSITIVE);

    private TubaTimer() {}

    static boolean isTuba(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        String id = MotesPrices.skyBlockId(stack);
        if (id != null) return id.equals("WEIRDER_TUBA") || id.equals("WEIRD_TUBA");
        String name = stack.getHoverName().getString();
        return name.contains("Weirder Tuba") || name.contains("Weird Tuba");
    }

    private static volatile boolean pending = false;
    private static volatile String lastResult = "no right click with the tuba yet";
    private static final java.util.regex.Pattern FAIL = java.util.regex.Pattern.compile(
            "(not have enough mana|don't have enough mana|enough mana to|ability is on cooldown|on cooldown for)", java.util.regex.Pattern.CASE_INSENSITIVE);

    /** A right click with the tuba arms the timer; the mana message (or, without it, no failure message) decides. */
    private static void used(ItemStack stack) {
        if (!RkeConfig.tubaTimer || !isTuba(stack)) return;
        if (System.currentTimeMillis() < readyAt) return;
        clickedAt = System.currentTimeMillis();
        pending = true;
        lastResult = "clicked, waiting for the mana message";
    }

    /** The cooldown runs from the right click, not from when the mana message or the fallback confirmed it. */
    private static void start(String why) {
        long from = clickedAt > 0 && System.currentTimeMillis() - clickedAt < 3000 ? clickedAt : System.currentTimeMillis();
        readyAt = from + COOLDOWN_MS;
        pending = false;
        lastResult = "started: " + why;
    }

    /** Called with every new action bar text. */
    public static void onActionBar(String plain) {
        if (!RkeConfig.tubaTimer || plain == null) return;
        long now = System.currentTimeMillis();
        if (now < readyAt) return;                                   // already counting down
        boolean howl = HOWL.matcher(plain).find();
        boolean spentAfterClick = pending && now - clickedAt < 1500 && MANA_SPENT.matcher(plain).find();
        if (howl && now - clickedAt < 3000 || spentAfterClick) start("mana message \"" + plain + "\"");
    }

    /** Chat: "You do not have enough mana" / "on cooldown" right after the click cancels it. */
    static void onChat(String plain) {
        if (!pending || plain == null) return;
        if (System.currentTimeMillis() - clickedAt < 2000 && FAIL.matcher(plain).find()) {
            pending = false;
            lastResult = "not used: \"" + plain + "\"";
        }
    }

    /** Without any action bar message: after 1.2 s with no failure in chat the use counts. */
    private static void settle() {
        if (pending && System.currentTimeMillis() - clickedAt > 1200) start("no mana message seen, but no failure either");
    }

    static String debug() {
        return "Tuba timer: " + lastResult;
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
        net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.GAME.register((m, overlay) -> {
            if (!overlay) onChat(ScoreboardModel.plain(m));
        });
    }

    /** The text drawn on the item: "R" (ready) or the seconds left, or null for other items. */
    public static String label(ItemStack stack) {
        if (!RkeConfig.tubaTimer || !isTuba(stack)) return null;
        settle();
        long left = readyAt - System.currentTimeMillis();
        if (left <= 0) return "R";
        if (left < 10_000) {                                         // under 10 s: tenths, 9.8 9.7 ...
            long tenths = (left + 99) / 100;
            return tenths / 10 + "." + tenths % 10;
        }
        return String.valueOf((left + 999) / 1000);
    }

    /** Replaces the rarity colour (frame and background) of the tuba: green while R shows, orange during the countdown. */
    static int backgroundColor(ItemStack stack) {
        String label = label(stack);
        return label == null ? 0 : color(label);
    }

    public static int color(String label) {
        return "R".equals(label) ? 0xFF55FF55 : 0xFFFFAA00;
    }
}
