package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.Locale;
import java.util.Random;

/** Little fun commands that only show things on your own screen: coin, dice, rock paper scissors, roll, facts, shout, stopwatch, countdown. */
public final class FunCommands {
    private FunCommands() {}

    private static final Random R = new Random();

    private static void out(String s) {
        ChatOut.send(Component.literal("§a[Melon] §7" + s));
    }

    static void coin() {
        boolean heads = R.nextBoolean();
        FunEffects.sound(de.example.riftkingextras.compat.Sounds.event("block.chain.place"), 1.6f, 0.6f);
        Titles.show("fun", heads ? "Heads!" : "Tails!", 0xFFFFD84A, 1500, false);
        out("You flipped a coin: §e" + (heads ? "Heads" : "Tails"));
    }

    private static final String[] DIE = {"⚀", "⚁", "⚂", "⚃", "⚄", "⚅"};

    static void dice(int n) {
        n = Math.max(1, Math.min(10, n));
        StringBuilder sb = new StringBuilder();
        int sum = 0;
        for (int i = 0; i < n; i++) {
            int v = R.nextInt(6) + 1;
            sum += v;
            sb.append(DIE[v - 1]).append(' ');
        }
        FunEffects.sound(de.example.riftkingextras.compat.Sounds.event("block.bone_block.place"), 1.4f, 0.6f);
        Titles.show("fun", n == 1 ? String.valueOf(sum) : sum + " (" + sb.toString().trim() + ")", 0xFFFFFFFF, 1800, false);
        out("You rolled " + n + (n == 1 ? " die" : " dice") + ": §f" + sb + (n > 1 ? "§7= §e" + sum : ""));
    }

    static void roll(int max) {
        max = Math.max(2, max);
        int v = R.nextInt(max) + 1;
        Titles.show("fun", v + " / " + max, v == max ? 0xFF2BD67B : 0xFFFFFFFF, 1500, false);
        out("Roll 1-" + max + ": §e" + v + (v == max ? " §a(max!)" : v == 1 ? " §c(ouch)" : ""));
    }

    static void rps(String pick) {
        String[] opts = {"rock", "paper", "scissors"};
        int me = -1;
        for (int i = 0; i < 3; i++) if (opts[i].startsWith(pick.toLowerCase(Locale.ROOT))) me = i;
        if (me < 0 || pick.isEmpty()) {
            out("Use /mc rps rock|paper|scissors");
            return;
        }
        int cpu = R.nextInt(3);
        String res = me == cpu ? "§eDraw!" : (me - cpu + 3) % 3 == 1 ? "§aYou win!" : "§cYou lose!";
        out("You: §f" + opts[me] + " §7vs Melon: §f" + opts[cpu] + " §7- " + res);
        if (res.contains("win")) FunEffects.sound(SoundEvents.PLAYER_LEVELUP, 1.6f, 0.5f);
    }

    private static final String[] FACTS = {
            "Melons were one of the first crops in the Garden. Coincidence? We think not.",
            "The Rift was added in 2023 and runs on its own time – Motes instead of coins.",
            "A Fairy Soul is worth exactly one fairy exchange in the Wilderness... five souls at a time.",
            "Jerry is the most famous villager on Hypixel. He has his own season.",
            "The Dark Auction happens every SkyBlock day at 23:55 in the Hub.",
            "A SkyBlock day lasts 20 real minutes, a SkyBlock year about 124 hours.",
            "The Hyperion sword was once the most-used item in Dungeons by a mile.",
            "Mort, the dungeon NPC, has said 'Here, I found this map when I first entered the dungeon' millions of times.",
            "The Garden's Jacob's Contests run every 3 SkyBlock days.",
            "Spooky Festival happens on Autumn 29th–31st of each SkyBlock year.",
            "Zealots in the End have a 1 in 420 chance to be a Special Zealot.",
            "The Crystal Hollows reset every few hours of real time... well, the lobby does.",
            "Pests in the Garden were added to stop AFK farming from being too easy.",
            "The Bazaar processes millions of orders per day.",
            "Melon blocks drop 3-7 melon slices in vanilla Minecraft. MelonClient drops 100% fun."};

    static void fact() {
        out("§dFun fact: §f" + FACTS[R.nextInt(FACTS.length)]);
    }

    static void shout(String text) {
        if (text.length() > 40) text = text.substring(0, 40);
        Titles.show("shout", text, Theme.accent(), 3500, true);
    }

    // ------------------------------------------------------------------ stopwatch

    private static long swStart = 0, swAcc = 0;
    private static boolean swRunning = false, swShown = false;

    static void stopwatch(String what) {
        long now = System.currentTimeMillis();
        switch (what) {
            case "start" -> {
                if (!swRunning) { swStart = now; swRunning = true; }
                swShown = true;
            }
            case "stop" -> {
                if (swRunning) { swAcc += now - swStart; swRunning = false; }
                out("Stopwatch: §f" + fmt(swAcc));
            }
            case "lap" -> out("Lap: §f" + fmt(swAcc + (swRunning ? now - swStart : 0)));
            case "reset" -> { swAcc = 0; swRunning = false; swShown = false; swLastSent = 0; }
            default -> {
                if (swRunning) stopwatch("stop"); else stopwatch("start");
            }
        }
    }

    static String partyEvery(int min) {
        FunConfig.c.partyTimerMinutes = Math.max(0, Math.min(120, min));
        FunConfig.save();
        return min <= 0 ? "Party timer messages are off." : "Stopwatch and countdown now post to party chat every " + min + " min.";
    }

    private static String fmt(long ms) {
        return String.format("%d:%02d.%02d", ms / 60000, ms / 1000 % 60, ms / 10 % 100);
    }

    // ------------------------------------------------------------------ countdown

    private static long cdEnd = 0;
    private static int cdLastShown = -1, cdTotal = 0;

    static void countdown(int seconds) {
        seconds = Math.max(1, Math.min(600, seconds));
        cdEnd = System.currentTimeMillis() + seconds * 1000L;
        cdLastShown = -1;
        cdLastSent = (int) Math.ceil(seconds / 60.0); // no message right at the start
        cdTotal = seconds;
    }

    private static int swLastSent = 0, cdLastSent = -1;

    private static void party(String msg) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        try {
            mc.player.connection.sendCommand("pc [MelonClient] " + msg);
        } catch (Throwable ignored) {
        }
    }

    static void tick() {
        int every = FunConfig.c.partyTimerMinutes;
        if (every > 0 && swRunning) {
            long ms = swAcc + System.currentTimeMillis() - swStart;
            int min = (int) (ms / 60000);
            if (min > 0 && min % every == 0 && min != swLastSent) {
                swLastSent = min;
                party("Stopwatch: " + min + " min");
            }
        }
        if (cdEnd == 0) return;
        long left = cdEnd - System.currentTimeMillis();
        if (every > 0 && left > 0) {
            int minLeft = (int) Math.ceil(left / 60000.0);
            if (minLeft != cdLastSent && minLeft % every == 0 && left % 60000 > 58000) {
                cdLastSent = minLeft;
                party("Countdown: " + minLeft + " min left");
            }
        }
        int s = (int) Math.ceil(left / 1000.0);
        if (s != cdLastShown) {
            cdLastShown = s;
            if (s <= 0) {
                Titles.show("countdown", "GO!", 0xFF2BD67B, 1500, false);
                FunEffects.sound(SoundEvents.PLAYER_LEVELUP, 1.2f, 0.8f);
                if (FunConfig.c.partyTimerMinutes > 0 && cdTotal >= 60) party("Countdown finished!");
                cdEnd = 0;
            } else if (s <= 10 || s % 10 == 0) {
                Titles.show("countdown", String.valueOf(s), s <= 3 ? 0xFFFF5A6E : 0xFFFFFFFF, 1100, false);
                FunEffects.sound(SoundEvents.NOTE_BLOCK_HAT.value(), s <= 3 ? 1.6f : 1.0f, 0.5f);
            }
        }
    }

    static void render(GuiGraphicsExtractor g) {
        if (!swShown) return;
        long ms = swAcc + (swRunning ? System.currentTimeMillis() - swStart : 0);
        String s = "⏱ " + fmt(ms);
        var font = Minecraft.getInstance().font;
        int w = font.width(s) + 10, x = (g.guiWidth() - w) / 2, y = g.guiHeight() - 72;
        TrackerHud.rrect(g, x, y, x + w, y + 14, 0xB0101418);
        g.text(font, s, x + 5, y + 3, swRunning ? 0xFFFFFFFF : 0xFFFFD84A, false);
    }
}
