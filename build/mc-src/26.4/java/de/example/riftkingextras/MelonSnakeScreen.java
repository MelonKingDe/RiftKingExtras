package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

/** Melon Snake: a tiny snake game. Arrow keys or WASD, eat melons, golden melons are worth 5. /mc snake */
public class MelonSnakeScreen extends Screen {
    private static final int COLS = 24, ROWS = 18;
    private final Screen parent;
    private final Deque<int[]> snake = new ArrayDeque<>();
    private final Random rng = new Random();
    private int dir = 1, nextDir = 1; // 0 up 1 right 2 down 3 left
    private int[] food;
    private boolean golden = false;
    private int score = 0;
    private long lastStep = 0;
    private boolean over = false, newBest = false, started = false;

    public MelonSnakeScreen(Screen parent) {
        super(Component.literal("Melon Snake"));
        this.parent = parent;
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }

    private void restart() {
        snake.clear();
        for (int i = 0; i < 4; i++) snake.addFirst(new int[]{5 + i, ROWS / 2});
        dir = nextDir = 1;
        score = 0;
        over = newBest = false;
        started = true;
        lastStep = System.currentTimeMillis();
        spawn();
    }

    private void spawn() {
        while (true) {
            int[] f = {rng.nextInt(COLS), rng.nextInt(ROWS)};
            boolean hit = false;
            for (int[] s : snake) if (s[0] == f[0] && s[1] == f[1]) { hit = true; break; }
            if (!hit) {
                food = f;
                golden = rng.nextInt(8) == 0;
                return;
            }
        }
    }

    private void sound(Object e, float pitch) {
        try {
            this.minecraft.getSoundManager().play(de.example.riftkingextras.compat.Sounds.forUI(e, pitch, 0.5f));
        } catch (Throwable ignored) {
        }
    }

    private void step() {
        dir = nextDir;
        int[] head = snake.peekFirst();
        int nx = head[0] + (dir == 1 ? 1 : dir == 3 ? -1 : 0), ny = head[1] + (dir == 2 ? 1 : dir == 0 ? -1 : 0);
        nx = (nx + COLS) % COLS;
        ny = (ny + ROWS) % ROWS;
        boolean eat = nx == food[0] && ny == food[1];
        if (!eat) snake.pollLast();
        for (int[] s : snake) if (s[0] == nx && s[1] == ny) {
            over = true;
            if (score > MiscConfig.snakeBest) {
                MiscConfig.snakeBest = score;
                MiscConfig.save();
                newBest = true;
            }
            sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.5f);
            return;
        }
        snake.addFirst(new int[]{nx, ny});
        if (eat) {
            score += golden ? 5 : 1;
            sound(golden ? SoundEvents.PLAYER_LEVELUP : SoundEvents.GENERIC_EAT.value(), golden ? 1.6f : 1.2f);
            if (golden) for (int i = 0; i < 4; i++) snake.addLast(snake.peekLast().clone());
            spawn();
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float delta = g.partialTicks();
        super.extractBackground(g);
        int cell = Math.max(6, Math.min((this.width - 40) / COLS, (this.height - 70) / ROWS));
        int bw = COLS * cell, bh = ROWS * cell;
        int bx = (this.width - bw) / 2, by = (this.height - bh) / 2 + 10;
        int accent = Theme.accent();
        ClientSettingsScreen.fillRound(g, bx - 6, by - 26, bx + bw + 6, by + bh + 6, 8, 0xE005080A);
        ClientSettingsScreen.outlineRound(g, bx - 6, by - 26, bx + bw + 6, by + bh + 6, 8, accent);
        g.text(this.font, "Melon Snake", bx, by - 18, accent, false);
        String sc = "Score " + score + "   Best " + MiscConfig.snakeBest;
        g.text(this.font, sc, bx + bw - this.font.width(sc), by - 18, 0xFFE0E0E0, false);
        for (int y = 0; y < ROWS; y++)
            for (int x = 0; x < COLS; x++)
                if ((x + y) % 2 == 0) g.fill(bx + x * cell, by + y * cell, bx + (x + 1) * cell, by + (y + 1) * cell, 0x14FFFFFF);
        if (!started) restart();
        long now = System.currentTimeMillis();
        int speed = Math.max(55, 140 - score * 3);
        if (!over) while (now - lastStep >= speed && !over) {
            lastStep += speed;
            step();
        }
        // food: a little melon (or a golden one)
        int fx = bx + food[0] * cell, fy = by + food[1] * cell;
        int rind = golden ? 0xFFE0A020 : 0xFF2BA85B, flesh = golden ? 0xFFFFE070 : 0xFFFF5F73;
        g.fill(fx + 1, fy + 1, fx + cell - 1, fy + cell - 1, rind);
        g.fill(fx + 2, fy + 2, fx + cell - 2, fy + cell - 2, flesh);
        g.fill(fx + cell / 2 - 1, fy + cell / 2 - 1, fx + cell / 2, fy + cell / 2, 0xFF1E1414);
        // snake
        int i = 0, n = snake.size();
        for (int[] s : snake) {
            float k = n <= 1 ? 1 : 1 - i / (float) (n - 1) * 0.55f;
            int r = (int) (((accent >> 16) & 0xFF) * k), gr = (int) (((accent >> 8) & 0xFF) * k), b = (int) ((accent & 0xFF) * k);
            int c = over ? 0xFF805050 : 0xFF000000 | r << 16 | gr << 8 | b;
            g.fill(bx + s[0] * cell + 1, by + s[1] * cell + 1, bx + (s[0] + 1) * cell - 1, by + (s[1] + 1) * cell - 1, c);
            if (i == 0) {
                int ex = bx + s[0] * cell + cell / 2, ey = by + s[1] * cell + cell / 2;
                g.fill(ex - 2, ey - 2, ex - 1, ey - 1, 0xFF101010);
                g.fill(ex + 1, ey - 2, ex + 2, ey - 1, 0xFF101010);
            }
            i++;
        }
        if (over) {
            g.fill(bx, by + bh / 2 - 22, bx + bw, by + bh / 2 + 22, 0xC0000000);
            String a = newBest ? "New best: " + score + "!" : "Game over – " + score;
            g.text(this.font, a, bx + (bw - this.font.width(a)) / 2, by + bh / 2 - 12, newBest ? 0xFFFFD84A : 0xFFFFFFFF, false);
            String b2 = "Space to play again";
            g.text(this.font, b2, bx + (bw - this.font.width(b2)) / 2, by + bh / 2 + 4, 0xFFA0A0A0, false);
        } else {
            String h = "Arrow keys / WASD";
            g.text(this.font, h, bx + (bw - this.font.width(h)) / 2, by + bh + 10 > this.height - 10 ? by + bh - 10 : by + bh + 10, 0xFF707070, false);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int k = event.key();
        if (over && k == 32) {
            restart();
            return true;
        }
        int d = switch (k) {
            case 265, 87 -> 0;  // up, W
            case 262, 68 -> 1;  // right, D
            case 264, 83 -> 2;  // down, S
            case 263, 65 -> 3;  // left, A
            default -> -1;
        };
        if (d >= 0) {
            if ((d + 2) % 4 != dir) nextDir = d;
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
