package de.example.riftkingextras;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Melon Catcher (/mc game): melons fall, catch them with the basket (mouse), golden ones are worth 5, rotten ones cost a
 * life. It gets faster over time. Your highscore is saved.
 */
public class MelonGameScreen extends Screen {
    private final Screen parent;
    private final List<float[]> falling = new ArrayList<>(); // x, y, speed, kind (0 melon, 1 golden, 2 rotten)
    private final List<float[]> pops = new ArrayList<>();    // x, y, age, value
    private final Random rng = new Random();
    private float basket = 0.5f;
    private int score = 0, lives = 3;
    private long start = 0, last = 0, nextSpawn = 0;
    private boolean over = false, newBest = false;

    public MelonGameScreen(Screen parent) {
        super(Component.literal("Melon Catcher"));
        this.parent = parent;
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }

    private int[] box() {
        int w = Math.min(this.width - 20, 300), h = Math.min(this.height - 20, 260);
        return new int[]{(this.width - w) / 2, (this.height - h) / 2, w, h};
    }

    private void restart() {
        falling.clear();
        pops.clear();
        score = 0;
        lives = 3;
        start = System.currentTimeMillis();
        last = 0;
        nextSpawn = 0;
        over = false;
        newBest = false;
    }

    private void sound(Object e, float pitch) {
        try {
            this.minecraft.getSoundManager().play(de.example.riftkingextras.compat.Sounds.forUI(e, pitch, 0.6f));
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float delta = g.partialTicks();
        super.extractBackground(g);
        int[] b = box();
        int bx = b[0], by = b[1], bw = b[2], bh = b[3];
        Font font = this.font;
        int accent = Theme.accent();
        ClientSettingsScreen.fillRound(g, bx, by, bx + bw, by + bh, 8, 0xE005080A);
        ClientSettingsScreen.outlineRound(g, bx, by, bx + bw, by + bh, 8, accent);
        if (start == 0) restart();
        long now = System.currentTimeMillis();
        float dt = last == 0 ? 0 : Math.min(0.05f, (now - last) / 1000f);
        last = now;
        float t = (now - start) / 1000f;
        int floor = by + bh - 18;
        basket = Math.max(0.06f, Math.min(0.94f, (mx - bx) / (float) bw));
        float basketX = bx + basket * bw;
        if (!over) {
            if (now >= nextSpawn) {
                float r = rng.nextFloat();
                int kind = r < 0.1f ? 1 : r < 0.25f + Math.min(0.15f, t / 400f) ? 2 : 0;
                falling.add(new float[]{bx + 12 + rng.nextFloat() * (bw - 24), by + 20, 50 + t * 1.6f + rng.nextFloat() * 30, kind});
                nextSpawn = now + Math.max(260, 900 - (long) (t * 9));
            }
            for (Iterator<float[]> it = falling.iterator(); it.hasNext(); ) {
                float[] m = it.next();
                m[1] += m[2] * dt;
                if (m[1] >= floor - 8 && m[1] <= floor + 2 && Math.abs(m[0] - basketX) < 18) {
                    it.remove();
                    if (m[3] == 2) {
                        lives--;
                        sound(SoundEvents.VILLAGER_NO, 1f);
                        pops.add(new float[]{m[0], m[1], 0, -1});
                    } else {
                        int v = m[3] == 1 ? 5 : 1;
                        score += v;
                        sound(SoundEvents.EXPERIENCE_ORB_PICKUP, m[3] == 1 ? 1.6f : 1.0f + rng.nextFloat() * 0.3f);
                        pops.add(new float[]{m[0], m[1], 0, v});
                    }
                } else if (m[1] > floor + 6) {
                    it.remove();
                    if (m[3] != 2) {
                        lives--;
                        sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6f);
                    }
                }
            }
            if (lives <= 0) {
                over = true;
                if (score > MiscConfig.melonGameBest) {
                    MiscConfig.melonGameBest = score;
                    MiscConfig.save();
                    newBest = true;
                    Extras.confetti();
                    Achievements.count(a -> { });
                }
            }
        }
        // ground
        g.fill(bx + 6, floor + 4, bx + bw - 6, floor + 6, 0xFF3F7A3A);
        // melons
        for (float[] m : falling) drawMelon(g, Math.round(m[0]), Math.round(m[1]), (int) m[3]);
        // basket
        int kx = Math.round(basketX);
        g.fill(kx - 16, floor - 4, kx + 16, floor + 2, 0xFF8A5A2B);
        g.fill(kx - 16, floor - 8, kx - 13, floor - 4, 0xFF8A5A2B);
        g.fill(kx + 13, floor - 8, kx + 16, floor - 4, 0xFF8A5A2B);
        g.fill(kx - 14, floor - 3, kx + 14, floor - 2, 0xFF5E3B1A);
        // pops
        for (Iterator<float[]> it = pops.iterator(); it.hasNext(); ) {
            float[] p = it.next();
            p[2] += dt;
            if (p[2] > 0.7f) {
                it.remove();
                continue;
            }
            String s = p[3] < 0 ? "-1 ❤" : "+" + (int) p[3];
            int a = (int) ((1 - p[2] / 0.7f) * 255) << 24;
            g.text(font, s, Math.round(p[0]) - font.width(s) / 2, Math.round(p[1] - 10 - p[2] * 30), a | (p[3] < 0 ? 0xFF5555 : p[3] >= 5 ? 0xFFD24A : 0x7CFFB4), true);
        }
        // header
        g.text(font, "MELON CATCHER", bx + 10, by + 7, accent, false);
        String sc = "Score " + score + "   Best " + Math.max(MiscConfig.melonGameBest, score);
        g.text(font, sc, bx + bw - 10 - font.width(sc), by + 7, 0xFFFFFFFF, false);
        StringBuilder hearts = new StringBuilder();
        for (int i = 0; i < 3; i++) hearts.append(i < lives ? "❤" : "♡");
        g.text(font, hearts.toString(), bx + 10, by + 18, 0xFFFF5555, false);
        if (over) {
            Matrix3x2fStack pose = g.pose();
            pose.pushMatrix();
            pose.translate(bx + bw / 2f, by + bh / 2f - 20);
            pose.scale(2f, 2f);
            String go = newBest ? "NEW BEST!" : "GAME OVER";
            g.text(font, go, -font.width(go) / 2, -4, newBest ? 0xFFFFD24A : 0xFFFF5555, true);
            pose.popMatrix();
            String again = "Click or press Space to play again";
            g.text(font, again, bx + bw / 2 - font.width(again) / 2, by + bh / 2 + 4, 0xFFB8C0C6, false);
        } else if (t < 3) {
            String help = "Catch melons, golden ones are worth 5, avoid the rotten ones!";
            g.text(font, font.plainSubstrByWidth(help, bw - 20), bx + 10, by + 30, 0xFF8A949B, false);
        }
    }

    private static void drawMelon(GuiGraphicsExtractor g, int x, int y, int kind) {
        int rind = kind == 1 ? 0xFFE8B030 : kind == 2 ? 0xFF5A5A30 : 0xFF2BA85B;
        int flesh = kind == 1 ? 0xFFFFE070 : kind == 2 ? 0xFF8A7A50 : 0xFFFF5A6E;
        g.fill(x - 6, y - 3, x + 6, y + 3, rind);
        g.fill(x - 5, y - 5, x + 5, y + 5, rind);
        g.fill(x - 4, y - 4, x + 4, y + 4, flesh);
        g.fill(x - 2, y - 1, x - 1, y, 0xFF202020);
        g.fill(x + 1, y + 1, x + 2, y + 2, 0xFF202020);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (over) {
            restart();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (over && event.key() == 32) {
            restart();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
