package de.example.riftkingextras;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.List;
import java.util.Random;

/**
 * The Rift phone: very rarely your phone rings. Press Y to answer (N to decline) and a voice from the Rift talks to
 * you in subtitles. Nobody answers? A missed call in the chat. /mc call makes it ring right away.
 */
public final class RiftPhone {
    private enum State { IDLE, RINGING, TALKING }

    private static final Random RANDOM = new Random();
    private static final long RING_MS = 9_000, LINE_MS = 2_600;
    private static final List<List<String>> CALLS = List.of(
            List.of("...hello? Can you hear me?", "I'm calling from the other side of the rift.", "Your mushrooms...", "...they're watching you.", "*click*"),
            List.of("This is Rift Customer Service.", "Your rift time has been extended.", "Indefinitely.", "...just kidding.", "Please hold.", "*hold music*"),
            List.of("It's me. You. From the future.", "%rival% is still ahead.", "Farm harder.", "Also, buy more burgers.", "*beep*"),
            List.of("Hey, it's the Motes Grubber.", "I'm hungry.", "Bring burgers.", "Lots of burgers.", "*chewing noises*"),
            List.of("The crystal wants to speak to you.", "...", "......", "It said hi.", "*click*"),
            List.of("Congratulations, %player%!", "You've won a free trip to the Rift!", "Terms and conditions apply.", "You can never leave.", "*evil laugh*"),
            List.of("Is this %player%?", "Wrong number. Sorry.", "...", "Actually, while I have you...", "Have you heard about our lord and savior, the Mushroom?", "*click*"),
            List.of("We have been trying to reach you about your rift's extended warranty.", "It has expired.", "Your rift is now leaking.", "Have a nice day."));

    private static State state = State.IDLE;
    private static long stateStart = 0, nextCall = 0;
    private static List<String> call = List.of();
    private static int ringBeat = 0;

    private RiftPhone() {}

    /** /mc call: ring now. */
    static void ringNow() {
        startRinging();
    }

    private static void startRinging() {
        state = State.RINGING;
        stateStart = System.currentTimeMillis();
        call = CALLS.get(RANDOM.nextInt(CALLS.size()));
        ringBeat = 0;
    }

    static void tick(Minecraft mc) {
        long now = System.currentTimeMillis();
        if (mc.player == null) {
            if (state != State.IDLE) state = State.IDLE;
            return;
        }
        if (nextCall == 0) nextCall = now + (60 + RANDOM.nextInt(120)) * 60_000L; // the first call after 1-3 hours
        if (state == State.IDLE) {
            if (MiscConfig.riftPhone && now >= nextCall && mc.gui.screen() == null) startRinging();
            return;
        }
        if (state == State.RINGING) {
            // ring ring: two bell notes every 1.5 seconds
            int beat = (int) ((now - stateStart) / 150);
            if (beat != ringBeat) {
                ringBeat = beat;
                int step = beat % 10;
                if (step == 0 || step == 1) sound(mc, step == 0 ? 1.4f : 1.6f);
            }
            boolean free = mc.gui.screen() == null;
            if (free && de.example.riftkingextras.compat.Input.keyDown(com.mojang.blaze3d.platform.InputConstants.KEY_Y)) {
                state = State.TALKING;
                stateStart = now;
            } else if (free && de.example.riftkingextras.compat.Input.keyDown(com.mojang.blaze3d.platform.InputConstants.KEY_N)) {
                end(mc, "You declined a call from: The Rift. It will remember that.");
            } else if (now - stateStart > RING_MS) {
                end(mc, "Missed call from: The Rift (1)");
            }
            return;
        }
        // talking
        if (now - stateStart > call.size() * LINE_MS + 800) end(mc, null);
    }

    private static void end(Minecraft mc, String message) {
        state = State.IDLE;
        nextCall = System.currentTimeMillis() + (90 + RANDOM.nextInt(150)) * 60_000L; // the next one in 1.5-4 hours
        if (message != null) {
            ChatOut.send(Component.literal("[Melon] ").withStyle(ChatFormatting.LIGHT_PURPLE)
                    .append(Component.literal(message).withStyle(ChatFormatting.GRAY)));
        }
    }

    private static void sound(Minecraft mc, float pitch) {
        try {
            mc.getSoundManager().play(de.example.riftkingextras.compat.Sounds.forUI(SoundEvents.NOTE_BLOCK_BELL.value(), pitch, 0.7f));
        } catch (RuntimeException ignored) {
        }
    }

    private static String fill(String s) {
        Minecraft mc = Minecraft.getInstance();
        String rival = RaceConfig.rival == null || RaceConfig.rival.equalsIgnoreCase("top") ? "Your rival" : RaceConfig.rival;
        String player = mc.player != null ? mc.player.getName().getString() : "you";
        return s.replace("%rival%", rival).replace("%player%", player);
    }

    /** The phone in the HUD: ringing card, then the subtitles typed out letter by letter. */
    static void render(GuiGraphicsExtractor g) {
        if (state == State.IDLE) return;
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        long age = System.currentTimeMillis() - stateStart;

        if (state == State.RINGING) {
            float shake = (age / 150) % 10 < 2 ? (float) Math.sin(age * 0.25) * 2f : 0f;
            int cw = 170, ch = 40, x = (w - cw) / 2 + Math.round(shake), y = 34;
            TrackerHud.rrect(g, x, y, x + cw, y + ch, 0xF00E0A16);
            float pulse = 0.5f + 0.5f * (float) Math.sin(age / 120.0);
            TrackerHud.border(g, x, y, x + cw, y + ch, (int) (0x80 + 0x7F * pulse) << 24 | 0xB060FF);
            Logo.crystal(g, x + 8, y + 8, 24);
            g.text(font, Component.literal("Incoming call..."), x + 32, y + 8, 0xFFFFFFFF, true);
            g.text(font, Component.literal("The Rift"), x + 32, y + 19, 0xFFC890FF, false);
            String keys = "[Y] answer   [N] decline";
            g.text(font, keys, x + cw - 6 - font.width(keys), y + ch - 10, 0xFF9AA0AA, false);
            return;
        }
        // subtitles
        int line = (int) Math.min(call.size() - 1, age / LINE_MS);
        String text = fill(call.get(line));
        long into = age - line * LINE_MS;
        int shown = (int) Math.min(text.length(), into / 35);
        String visible = text.substring(0, shown);
        int tw = Math.max(font.width(text), 120) + 20, x = (w - tw) / 2, y = h - 92;
        TrackerHud.rrect(g, x, y, x + tw, y + 30, 0xE00E0A16);
        TrackerHud.border(g, x, y, x + tw, y + 30, 0x88B060FF);
        g.text(font, Component.literal("☎ The Rift").withStyle(ChatFormatting.LIGHT_PURPLE), x + 8, y + 5, 0xFFC890FF, false);
        g.text(font, visible, x + 8, y + 17, 0xFFFFFFFF, false);
    }
}
