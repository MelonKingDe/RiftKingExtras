package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import org.joml.Matrix3x2fStack;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A big warning on screen when your quiver is running low or empty. */
public final class QuiverWarning {
    private QuiverWarning() {}

    private static final Pattern LOW = Pattern.compile("You only have (\\d+) Arrows? left in your Quiver!");
    private static String text = "";
    private static long until = 0;

    static void onChat(String raw) {
        if (!MiscConfig.quiverWarning || raw == null) return;
        String t = raw.replaceAll("§.", "").trim();
        Matcher m = LOW.matcher(t);
        if (m.find()) show("Only " + m.group(1) + " arrows left!");
        else if (t.contains("You don't have any more Arrows left in your Quiver!") || t.contains("Your Quiver is empty")) show("Quiver empty!");
    }

    private static void show(String s) {
        text = s;
        until = System.currentTimeMillis() + 3000;
        try {
            Minecraft.getInstance().getSoundManager().play(de.example.riftkingextras.compat.Sounds.forUI(SoundEvents.NOTE_BLOCK_PLING.value(), 0.5f, 1f));
        } catch (Throwable ignored) {
        }
    }

    static void render(GuiGraphicsExtractor g) {
        if (System.currentTimeMillis() > until) return;
        Font font = Minecraft.getInstance().font;
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(g.guiWidth() / 2f, g.guiHeight() / 2f - 50);
        pose.scale(2f, 2f);
        g.text(font, text, -font.width(text) / 2, -4, 0xFFFF5555, true);
        pose.popMatrix();
    }
}
