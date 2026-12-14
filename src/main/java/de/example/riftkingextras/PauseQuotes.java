package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;

import java.util.Random;

/** A random quote at the bottom of the pause menu: SkyBlock fun facts, tips for the mod and some nonsense. */
public final class PauseQuotes {
    private static final String[] QUOTES = {
            // tips for the mod
            "Tip: /mc wrapped shows your year so far.",
            "Tip: In the GUI editor the arrow keys move a HUD by 1 pixel, with Shift by 10.",
            "Tip: /mc race graph shows the whole history against your rival.",
            "Tip: Visuals \u2192 HUD style has Void, Rift Tear and Aurora.",
            "Tip: Right click in the GUI editor resets a HUD.",
            "Tip: /mc dyes opens the dye menu directly.",
            "Tip: The auto updater fetches new MelonClient versions by itself.",
            "Tip: In the Rift the tooltip shows what an item is worth at the Motes Grubber.",
            "Tip: Every McGrubber Burger adds 5 % to your motes sell price.",
            "Tip: Command keybinds save you from typing /warp garden ever again.",
            // SkyBlock
            "Fun fact: Rift time only runs out while you are in the Rift.",
            "Fun fact: The Motes Grubber has never said no to a burger.",
            "Fun fact: Pests love the plots you are not looking at.",
            "Fun fact: A Jacob's Contest starts every 3 SkyBlock days.",
            "Fun fact: A SkyBlock year takes about 124 real hours.",
            "Fun fact: No visitor has ever said \"thanks, I don't need anything\".",
            "Fun fact: Enigma Souls love to hide right behind you.",
            "Fun fact: The Garden wasn't farmed in a day.",
            // RiftKing
            "The rift is open. And you're taking a break?",
            "A true RiftKing only pauses to come back stronger.",
            "Between dimensions there is always time for a snack.",
            "The mushrooms keep growing without you. Probably.",
            "Your rival is not taking a break right now. Just saying.",
            "Somewhere in the Rift a crystal is laughing at you.",
            "Short break, long collection.",
            "Game paused. Ambition still running.",
            "Melons are just vegetables with ambitions.",
            "Did you drink water today? Your character didn't either.",
            "The skybox missed you.",
            "Back in my day there was less lag. And fewer motes.",
            "A dye a day keeps bankruptcy away.",
            "This mod has feelings. Mostly purple ones.",
            "Your mouse wheel deserves a vacation too.",
            "He who farms last, farms longest.",
            "Fun fact: This line contains no fun fact.",
            "MelonClient: Now with 100 % more melons than necessary.",
            "Breathe in. Breathe out. Warp garden.",
            "There is no confetti at 1 million mushrooms. Yet.",
            "Congratulations, you found the pause menu!",
            "Behind every great farmer is a broken mouse wheel.",
            "Your rift time is running. You are not.",
            "Warning: This break may contain traces of productivity.",
            "If you can read this, your rival is 3 mushrooms ahead.",
            "Life is like a visitor: it always wants exactly what you don't have.",
            "See you in the Rift. Or the Garden. Or the lobby after the next disconnect."
    };
    private static final Random RANDOM = new Random();
    private static Screen lastScreen = null;
    private static int current = 0;

    private PauseQuotes() {}

    /** Called after a screen was drawn: on the pause menu the quote at the bottom. */
    public static void render(Screen screen, GuiGraphicsExtractor g) {
        if (!(screen instanceof PauseScreen) || !MiscConfig.pauseQuotes) return;
        if (screen != lastScreen) { // a new quote every time the menu opens
            lastScreen = screen;
            int next = RANDOM.nextInt(QUOTES.length);
            if (next == current) next = (next + 1) % QUOTES.length;
            current = next;
        }
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        String quote = QUOTES[current];
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        int tw = font.width(quote);
        int max = w - 40;
        float scale = tw > max ? max / (float) tw : 1f;
        float t = System.currentTimeMillis() / 1000f;
        float glow = 0.75f + 0.25f * (float) Math.sin(t * 2.0f);
        int color = Theme.tint((int) (255 * glow) << 24 | 0xD9B8FF);
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(w / 2f, h - 22);
        pose.scale(scale, scale);
        int bw = tw + 26;
        TrackerHud.rrect(g, -bw / 2, -4, bw / 2, 12, 0xA00E0A16);
        TrackerHud.border(g, -bw / 2, -4, bw / 2, 12, 0x55B060FF);
        Logo.crystal(g, -bw / 2 + 5, -2, 11);
        g.text(font, quote, -tw / 2 + 7, 0, color, false);
        pose.popMatrix();
    }
}
