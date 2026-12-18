package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import org.joml.Matrix3x2fStack;

import java.util.LinkedHashMap;
import java.util.Map;

/** Big alert texts in the middle of the screen (boss spawned, stake now ...), one per key, newest on top. */
public final class Titles {
    private Titles() {}

    private record Entry(String text, int color, long until) {}

    private static final Map<String, Entry> ACTIVE = new LinkedHashMap<>();

    /** Shows (or keeps showing) a title for ms milliseconds; sound only when it was not showing already. */
    public static void show(String key, String text, int color, long ms, boolean sound) {
        Entry old = ACTIVE.get(key);
        ACTIVE.put(key, new Entry(text, color, System.currentTimeMillis() + ms));
        if (sound && (old == null || old.until < System.currentTimeMillis())) {
            try {
                Minecraft.getInstance().getSoundManager().play(de.example.riftkingextras.compat.Sounds.forUI(SoundEvents.NOTE_BLOCK_PLING.value(), 1.4f, 1f));
            } catch (Throwable ignored) {
            }
        }
    }

    public static void hide(String key) {
        ACTIVE.remove(key);
    }

    static void render(GuiGraphicsExtractor g) {
        if (ACTIVE.isEmpty()) return;
        long now = System.currentTimeMillis();
        ACTIVE.values().removeIf(e -> e.until < now);
        Font font = Minecraft.getInstance().font;
        Matrix3x2fStack pose = g.pose();
        int i = 0;
        for (Entry e : ACTIVE.values()) {
            pose.pushMatrix();
            pose.translate(g.guiWidth() / 2f, g.guiHeight() / 2f - 60 + i * 24);
            pose.scale(2.2f, 2.2f);
            g.text(font, e.text, -font.width(e.text) / 2, -4, e.color, true);
            pose.popMatrix();
            i++;
        }
    }
}
