package de.example.riftkingextras;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Breaking the fourth wall: now and then the mod talks to you in the chat, about how long you have been playing, the
 * time, your deaths or just about being a mod. Rare on purpose: at most once every 25 minutes.
 */
public final class FourthWall {
    private static final Random RANDOM = new Random();
    private static final long MIN_GAP_MS = 25 * 60_000L;
    private static final List<String> RANDOM_LINES = List.of(
            "Sometimes I render things just for you. Don't tell the other mods.",
            "There are %mods% other mods here. I'm the best one. Don't tell them.",
            "I'm version %version% and I still don't know what a mushroom tastes like.",
            "I can't see your face. But I can feel you squinting at the scoreboard.",
            "Psst. %rival% is probably farming right now. Just saying.",
            "If you ever uninstall me, I'll just be a .jar in your recycle bin. Thinking about you.",
            "I was coded at 3 AM. You can tell, right?",
            "Do you ever wonder what the HUDs do when you close the game? Me neither.",
            "I counted your clicks today. I'm not telling you the number. It's embarrassing.",
            "The crystal in my logo asked about you. I said you're doing fine.",
            "This message was not sponsored by the Motes Grubber. He couldn't afford it.",
            "Remember to blink. I can't, I'm a mod.",
            "I'm not saying you play a lot. I'm saying I've rendered %frames% frames for you today.");

    private static long sessionStart = 0, lastSaid = 0, lastMove = 0;
    private static double lastX, lastZ;
    private static final Set<String> saidThisSession = new HashSet<>();
    private static int ticks = 0;
    private static long frames = 0;

    private FourthWall() {}

    static void frame() {
        frames++;
    }

    private static void say(String text) {
        lastSaid = System.currentTimeMillis();
        ChatOut.send(Component.literal("[Melon] ").withStyle(ChatFormatting.LIGHT_PURPLE)
                .append(Component.literal(fill(text)).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)));
    }

    private static String fill(String s) {
        String rival = RaceConfig.rival == null || RaceConfig.rival.equalsIgnoreCase("top") ? "Your rival" : RaceConfig.rival;
        return s.replace("%mods%", String.valueOf(FabricLoader.getInstance().getAllMods().size() - 1))
                .replace("%version%", RiftKingExtrasClient.version())
                .replace("%rival%", rival)
                .replace("%frames%", String.format(java.util.Locale.US, "%,d", frames));
    }

    private static boolean once(String key) {
        return saidThisSession.add(key);
    }

    static void tick(Minecraft mc) {
        if (!MiscConfig.fourthWall || mc.player == null) {
            if (mc.player == null) sessionStart = 0;
            return;
        }
        long now = System.currentTimeMillis();
        if (sessionStart == 0) {
            sessionStart = now;
            lastSaid = now - MIN_GAP_MS + 15 * 60_000L; // the first message at the earliest after 15 minutes
            lastMove = now;
            saidThisSession.clear();
        }
        // standing still?
        double dx = mc.player.getX() - lastX, dz = mc.player.getZ() - lastZ;
        if (dx * dx + dz * dz > 0.01 || mc.gui.screen() != null) lastMove = now;
        lastX = mc.player.getX();
        lastZ = mc.player.getZ();

        if (++ticks % 100 != 0) return; // check every 5 seconds
        if (now - lastSaid < MIN_GAP_MS) return;

        long hours = (now - sessionStart) / 3_600_000L;
        int hour = LocalTime.now().getHour();
        if (hours >= 3 && once("hours" + hours)) {
            say("I can see you've been playing for " + hours + " hours. I'm not saying anything. I'm just a mod.");
        } else if (hour >= 2 && hour < 6 && once("night")) {
            say("It's " + LocalTime.now().withSecond(0).withNano(0) + ". Normal people are asleep. You're playing SkyBlock. Respect.");
        } else if (now - lastMove > 5 * 60_000L && once("idle" + (now - sessionStart) / 1_800_000L)) {
            say("Hello? Are you still there? It's getting lonely in here.");
        } else if (RANDOM.nextInt(60) == 0) { // about every 5 minutes of checks a small chance
            say(RANDOM_LINES.get(RANDOM.nextInt(RANDOM_LINES.size())));
        }
    }

    /** Called when you die (from the chat). */
    static void onDeath() {
        if (!MiscConfig.fourthWall) return;
        if (System.currentTimeMillis() - lastSaid < 10 * 60_000L || RANDOM.nextInt(3) != 0) return;
        say(RANDOM.nextBoolean() ? "I saw that. I won't tell anyone." : "That death was not my fault. I was just rendering the HUD.");
    }
}
