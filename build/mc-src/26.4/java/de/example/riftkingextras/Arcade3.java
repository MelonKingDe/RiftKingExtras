package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static de.example.riftkingextras.Arcade.R;
import static de.example.riftkingextras.Arcade2.now;

/** Even more arcade games: Blocks (Tetris), Sudoku, Melon Invaders, Blackjack, Slots, Higher or Lower, Mastermind,
 *  Word Scramble, Math Sprint and Tower Stack. */
public final class Arcade3 {
    private Arcade3() {}

    static void chips(int delta) {
        FunConfig.c.chips = Math.max(0, FunConfig.c.chips + delta);
        if (FunConfig.c.chips == 0) FunConfig.c.chips = 100; // a fresh start when you're broke
        FunConfig.save();
    }

    // ================================================================== Blocks

    static final class Blocks extends Arcade.Base {
        private static final int W = 10, H = 18;
        private static final int[][][] SHAPES = {
                {{0, 0}, {1, 0}, {2, 0}, {3, 0}}, {{0, 0}, {1, 0}, {0, 1}, {1, 1}}, {{1, 0}, {0, 1}, {1, 1}, {2, 1}},
                {{0, 0}, {0, 1}, {1, 1}, {2, 1}}, {{2, 0}, {0, 1}, {1, 1}, {2, 1}}, {{1, 0}, {2, 0}, {0, 1}, {1, 1}}, {{0, 0}, {1, 0}, {1, 1}, {2, 1}}};
        private static final int[] COLORS = {0xFF55C8FF, 0xFFFFD84A, 0xFFB060FF, 0xFF3A70FF, 0xFFFFA030, 0xFF2BD67B, 0xFFFF5F73};
        private final int[][] grid = new int[H][W];
        private int[][] cur;
        private int curType, px, py, score, lines;
        private long lastDrop;
        private boolean over;

        Blocks(Screen p) { super("Blocks", p); spawn(); }

        private void spawn() {
            curType = R.nextInt(SHAPES.length);
            cur = new int[4][];
            for (int i = 0; i < 4; i++) cur[i] = SHAPES[curType][i].clone();
            px = 3; py = 0;
            if (!fits(cur, px, py)) {
                over = true;
                if (score > FunConfig.c.bestTetris) { FunConfig.c.bestTetris = score; FunConfig.save(); }
                sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.5f);
            }
        }

        private boolean fits(int[][] s, int x, int y) {
            for (int[] c : s) {
                int a = x + c[0], b = y + c[1];
                if (a < 0 || a >= W || b >= H || b >= 0 && grid[b][a] != 0) return false;
            }
            return true;
        }

        private void lock() {
            for (int[] c : cur) if (py + c[1] >= 0) grid[py + c[1]][px + c[0]] = curType + 1;
            int cleared = 0;
            for (int y = H - 1; y >= 0; y--) {
                boolean full = true;
                for (int x = 0; x < W; x++) full &= grid[y][x] != 0;
                if (full) {
                    for (int yy = y; yy > 0; yy--) grid[yy] = grid[yy - 1].clone();
                    grid[0] = new int[W];
                    cleared++;
                    y++;
                }
            }
            if (cleared > 0) {
                lines += cleared;
                score += new int[]{0, 100, 300, 500, 800}[cleared];
                sound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.2f + cleared * 0.1f);
            }
            spawn();
        }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
            super.extractBackground(g);
            int s = 9;
            int[] f = frame(g, W * s + 70, H * s, "Score " + score + "  Best " + FunConfig.c.bestTetris);
            long n = now();
            int speed = Math.max(100, 600 - lines * 25);
            if (!over && n - lastDrop > speed) {
                lastDrop = n;
                if (fits(cur, px, py + 1)) py++;
                else lock();
            }
            g.fill(f[0], f[1], f[0] + W * s, f[1] + H * s, 0xFF0C1010);
            for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) if (grid[y][x] != 0)
                g.fill(f[0] + x * s, f[1] + y * s, f[0] + x * s + s - 1, f[1] + y * s + s - 1, COLORS[grid[y][x] - 1]);
            if (!over) {
                int gy = py;
                while (fits(cur, px, gy + 1)) gy++;
                for (int[] c : cur) g.fill(f[0] + (px + c[0]) * s, f[1] + (gy + c[1]) * s, f[0] + (px + c[0]) * s + s - 1, f[1] + (gy + c[1]) * s + s - 1, 0x30FFFFFF);
                for (int[] c : cur) if (py + c[1] >= 0)
                    g.fill(f[0] + (px + c[0]) * s, f[1] + (py + c[1]) * s, f[0] + (px + c[0]) * s + s - 1, f[1] + (py + c[1]) * s + s - 1, COLORS[curType]);
            }
            int tx = f[0] + W * s + 8;
            g.text(this.font, "Lines " + lines, tx, f[1] + 4, 0xFFE0E0E0, false);
            g.text(this.font, "←→ move", tx, f[1] + 30, 0xFF808080, false);
            g.text(this.font, "↑ rotate", tx, f[1] + 40, 0xFF808080, false);
            g.text(this.font, "↓ drop", tx, f[1] + 50, 0xFF808080, false);
            g.text(this.font, "Space slam", tx, f[1] + 60, 0xFF808080, false);
            if (over) g.text(this.font, "Game over!", tx, f[1] + 90, 0xFFFF5A6E, false);
            if (over) g.text(this.font, "Enter = again", tx, f[1] + 100, 0xFFB0B0B0, false);
        }

        @Override public boolean keyPressed(KeyEvent e) {
            int k = e.key();
            if (over) {
                if (k == 257) { for (int[] r : grid) Arrays.fill(r, 0); score = lines = 0; over = false; spawn(); return true; }
                return super.keyPressed(e);
            }
            switch (k) {
                case 263, 65 -> { if (fits(cur, px - 1, py)) px--; }
                case 262, 68 -> { if (fits(cur, px + 1, py)) px++; }
                case 264, 83 -> { if (fits(cur, px, py + 1)) { py++; score++; } }
                case 265, 87 -> {
                    if (curType != 1) {
                        int[][] r = new int[4][];
                        for (int i = 0; i < 4; i++) r[i] = new int[]{2 - cur[i][1], cur[i][0]};
                        for (int dx : new int[]{0, -1, 1, -2, 2}) if (fits(r, px + dx, py)) { cur = r; px += dx; break; }
                    }
                }
                case 32 -> { while (fits(cur, px, py + 1)) { py++; score += 2; } lock(); }
                default -> { return super.keyPressed(e); }
            }
            return true;
        }
    }

    // ================================================================== Sudoku

    static final class Sudoku extends Arcade.Base {
        private final int[][] sol = new int[9][9], cell = new int[9][9];
        private final boolean[][] given = new boolean[9][9];
        private int selX = -1, selY = -1, mistakes;

        Sudoku(Screen p) { super("Sudoku", p); generate(); }

        private void generate() {
            int[][] base = new int[9][9];
            for (int r = 0; r < 9; r++) for (int c = 0; c < 9; c++) base[r][c] = (r * 3 + r / 3 + c) % 9 + 1;
            List<Integer> digits = new ArrayList<>(List.of(1, 2, 3, 4, 5, 6, 7, 8, 9));
            Collections.shuffle(digits, R);
            int[] rows = perm(), cols = perm();
            for (int r = 0; r < 9; r++) for (int c = 0; c < 9; c++) sol[r][c] = digits.get(base[rows[r]][cols[c]] - 1);
            for (int r = 0; r < 9; r++) for (int c = 0; c < 9; c++) {
                given[r][c] = R.nextInt(100) < 45;
                cell[r][c] = given[r][c] ? sol[r][c] : 0;
            }
            mistakes = 0;
        }

        /** A permutation of 0..8 that keeps the 3x3 bands intact. */
        private static int[] perm() {
            List<Integer> bands = new ArrayList<>(List.of(0, 1, 2));
            Collections.shuffle(bands, R);
            int[] p = new int[9];
            int i = 0;
            for (int b : bands) {
                List<Integer> in = new ArrayList<>(List.of(0, 1, 2));
                Collections.shuffle(in, R);
                for (int x : in) p[i++] = b * 3 + x;
            }
            return p;
        }

        private boolean solved() { for (int r = 0; r < 9; r++) for (int c = 0; c < 9; c++) if (cell[r][c] != sol[r][c]) return false; return true; }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
            super.extractBackground(g);
            int s = 16;
            int[] f = frame(g, 9 * s, 9 * s + 14, "Mistakes " + mistakes + "  Wins " + FunConfig.c.sudokuWins);
            g.fill(f[0], f[1], f[0] + 9 * s, f[1] + 9 * s, 0xFF1A2020);
            for (int r = 0; r < 9; r++) for (int c = 0; c < 9; c++) {
                int x = f[0] + c * s, y = f[1] + r * s;
                boolean sel = r == selY && c == selX;
                boolean same = selX >= 0 && cell[r][c] != 0 && cell[r][c] == cell[selY][selX];
                g.fill(x + 1, y + 1, x + s, y + s, sel ? 0xFF305040 : same ? 0xFF243830 : ((r / 3 + c / 3) % 2 == 0 ? 0xFF101414 : 0xFF151A1A));
                if (cell[r][c] != 0) center(g, String.valueOf(cell[r][c]), x + s / 2 + 1, y + 4, given[r][c] ? 0xFFFFFFFF : Theme.accent());
            }
            for (int i = 0; i <= 9; i += 3) {
                g.fill(f[0] + i * s, f[1], f[0] + i * s + 1, f[1] + 9 * s, 0xFF909090);
                g.fill(f[0], f[1] + i * s, f[0] + 9 * s, f[1] + i * s + 1, 0xFF909090);
            }
            center(g, solved() ? "Solved! Click for a new one" : "Click a cell, type 1-9", f[0] + 9 * s / 2, f[1] + 9 * s + 4, solved() ? 0xFF2BD67B : 0xFF909090);
        }

        @Override public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
            if (solved()) { generate(); return true; }
            int s = 16, x0 = (this.width - 9 * s) / 2, y0 = (this.height - (9 * s + 14)) / 2 + 8;
            int c = (int) Math.floor((e.x() - x0) / s), r = (int) Math.floor((e.y() - y0) / s);
            if (c < 0 || r < 0 || c > 8 || r > 8) return super.mouseClicked(e, dbl);
            selX = c; selY = r;
            return true;
        }

        @Override public boolean keyPressed(KeyEvent e) {
            int k = e.key();
            int v = k >= 49 && k <= 57 ? k - 48 : k >= 321 && k <= 329 ? k - 320 : -1;
            if (selX >= 0 && v > 0 && !given[selY][selX]) {
                if (sol[selY][selX] == v) {
                    cell[selY][selX] = v;
                    sound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.5f);
                    if (solved()) { FunConfig.c.sudokuWins++; FunConfig.save(); sound(SoundEvents.PLAYER_LEVELUP, 1.3f); }
                } else { mistakes++; sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.7f); }
                return true;
            }
            if (selX >= 0 && k >= 262 && k <= 265) {
                if (k == 262) selX = Math.min(8, selX + 1);
                if (k == 263) selX = Math.max(0, selX - 1);
                if (k == 264) selY = Math.min(8, selY + 1);
                if (k == 265) selY = Math.max(0, selY - 1);
                return true;
            }
            return super.keyPressed(e);
        }
    }

    // ================================================================== Melon Invaders

    static final class Invaders extends Arcade.Base {
        private final boolean[][] alive = new boolean[4][8];
        private float ax = 10, ay = 10, dir = 1, px = 130;
        private final List<float[]> shots = new ArrayList<>(), bombs = new ArrayList<>();
        private int score, lives = 3, wave = 1;
        private boolean left, right, over;
        private long last, lastShot;

        Invaders(Screen p) { super("Melon Invaders", p); newWave(); }

        private void newWave() { for (boolean[] r : alive) Arrays.fill(r, true); ax = 10; ay = 10; dir = 1; }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
            super.extractBackground(g);
            int W = 260, H = 170;
            int[] f = frame(g, W, H, "Score " + score + "  ❤" + lives + "  Best " + FunConfig.c.bestInvaders);
            g.fill(f[0], f[1], f[0] + W, f[1] + H, 0xFF06080C);
            long n = now();
            float dt = last == 0 ? 0 : Math.min(0.05f, (n - last) / 1000f);
            last = n;
            if (!over) {
                if (left) px -= 140 * dt;
                if (right) px += 140 * dt;
                px = Math.max(8, Math.min(W - 8, px));
                ax += dir * (20 + wave * 6) * dt;
                int minC = 8, maxC = -1, maxR = -1, count = 0;
                for (int r = 0; r < 4; r++) for (int c = 0; c < 8; c++) if (alive[r][c]) { minC = Math.min(minC, c); maxC = Math.max(maxC, c); maxR = Math.max(maxR, r); count++; }
                if (count == 0) { wave++; newWave(); }
                else {
                    if (ax + maxC * 24 + 16 > W || ax + minC * 24 < 0) { dir = -dir; ay += 8; ax += dir * 2; }
                    if (ay + maxR * 16 + 10 > H - 20) over = true;
                    if (R.nextFloat() < dt * (0.8f + wave * 0.2f)) {
                        int c = R.nextInt(8);
                        for (int r = 3; r >= 0; r--) if (alive[r][c]) { bombs.add(new float[]{ax + c * 24 + 8, ay + r * 16 + 10}); break; }
                    }
                }
                for (float[] s : shots) s[1] -= 220 * dt;
                for (float[] b : bombs) b[1] += 90 * dt;
                shots.removeIf(s -> {
                    if (s[1] < 0) return true;
                    for (int r = 0; r < 4; r++) for (int c = 0; c < 8; c++)
                        if (alive[r][c] && s[0] > ax + c * 24 && s[0] < ax + c * 24 + 16 && s[1] > ay + r * 16 && s[1] < ay + r * 16 + 10) {
                            alive[r][c] = false; score += (4 - r) * 10;
                            sound(SoundEvents.SLIME_SQUISH_SMALL, 1.4f);
                            return true;
                        }
                    return false;
                });
                bombs.removeIf(b -> {
                    if (b[1] > H) return true;
                    if (b[1] > H - 12 && Math.abs(b[0] - px) < 8) {
                        lives--; sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6f);
                        if (lives <= 0) over = true;
                        return true;
                    }
                    return false;
                });
                if (over && score > FunConfig.c.bestInvaders) { FunConfig.c.bestInvaders = score; FunConfig.save(); }
            }
            for (int r = 0; r < 4; r++) for (int c = 0; c < 8; c++) if (alive[r][c])
                Arcade2.melon(g, f[0] + (int) ax + c * 24 + 8, f[1] + (int) ay + r * 16 + 5, 5, r == 0);
            for (float[] s : shots) g.fill(f[0] + (int) s[0], f[1] + (int) s[1], f[0] + (int) s[0] + 1, f[1] + (int) s[1] + 4, 0xFFFFFFFF);
            for (float[] b : bombs) g.fill(f[0] + (int) b[0] - 1, f[1] + (int) b[1], f[0] + (int) b[0] + 1, f[1] + (int) b[1] + 3, 0xFFFF5A6E);
            int sx = f[0] + (int) px;
            g.fill(sx - 7, f[1] + H - 6, sx + 8, f[1] + H - 2, Theme.accent());
            g.fill(sx - 1, f[1] + H - 10, sx + 2, f[1] + H - 6, Theme.accent());
            if (over) center(g, "Game over – " + score + ". Enter = again", f[0] + W / 2, f[1] + H / 2, 0xFFFFFFFF);
        }

        @Override public boolean keyPressed(KeyEvent e) {
            int k = e.key();
            if (over && k == 257) { score = 0; lives = 3; wave = 1; over = false; shots.clear(); bombs.clear(); newWave(); return true; }
            if (k == 263 || k == 65) { left = true; return true; }
            if (k == 262 || k == 68) { right = true; return true; }
            if (k == 32 && !over && now() - lastShot > 300) { lastShot = now(); shots.add(new float[]{px, 170 - 12}); sound(SoundEvents.NOTE_BLOCK_HAT.value(), 2f); return true; }
            return super.keyPressed(e);
        }

        @Override public boolean keyReleased(KeyEvent e) {
            if (e.key() == 263 || e.key() == 65) left = false;
            if (e.key() == 262 || e.key() == 68) right = false;
            return super.keyReleased(e);
        }
    }

    // ================================================================== cards

    static String card(int v) {
        String[] n = {"A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K"};
        return n[v % 13] + "♠♥♦♣".charAt(v / 13);
    }

    static void drawCard(Arcade.Base b, GuiGraphicsExtractor g, int x, int y, int v, boolean hidden) {
        TrackerHud.rrect(g, x, y, x + 26, y + 36, hidden ? 0xFF2050A0 : 0xFFF4F4F0);
        if (hidden) return;
        int suit = v / 13;
        g.text(b.getFont(), card(v), x + 3, y + 3, suit == 1 || suit == 2 ? 0xFFD02030 : 0xFF101010, false);
    }

    // ================================================================== Blackjack

    static final class Blackjack extends Arcade.Base {
        private final List<Integer> deck = new ArrayList<>(), me = new ArrayList<>(), dealer = new ArrayList<>();
        private int state = 0; // 0 betting, 1 playing, 2 done
        private String result = "";
        private static final int BET = 10;

        Blackjack(Screen p) { super("Blackjack", p); }

        private int draw() {
            if (deck.isEmpty()) { for (int i = 0; i < 52; i++) deck.add(i); Collections.shuffle(deck, R); }
            return deck.remove(deck.size() - 1);
        }

        static int value(List<Integer> h) {
            int v = 0, aces = 0;
            for (int c : h) { int r = c % 13; if (r == 0) { aces++; v += 11; } else v += Math.min(10, r + 1); }
            while (v > 21 && aces-- > 0) v -= 10;
            return v;
        }

        private void deal() {
            me.clear(); dealer.clear(); deck.clear();
            me.add(draw()); dealer.add(draw()); me.add(draw()); dealer.add(draw());
            state = 1;
            chips(-BET);
            if (value(me) == 21) finish();
        }

        private void finish() {
            while (value(dealer) < 17) dealer.add(draw());
            int a = value(me), b = value(dealer);
            if (a > 21) result = "Bust! -" + BET;
            else if (b > 21 || a > b) { result = (a == 21 && me.size() == 2 ? "Blackjack! +" + BET * 5 / 2 : "You win! +" + BET * 2); chips(a == 21 && me.size() == 2 ? BET * 5 / 2 : BET * 2); FunConfig.c.bjWins++; FunConfig.save(); sound(SoundEvents.PLAYER_LEVELUP, 1.3f); }
            else if (a == b) { result = "Push (draw)"; chips(BET); }
            else { result = "Dealer wins. -" + BET; sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.7f); }
            state = 2;
        }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
            super.extractBackground(g);
            int W = 240, H = 130;
            int[] f = frame(g, W, H, FunConfig.c.chips + " chips  " + FunConfig.c.bjWins + " wins");
            g.fill(f[0], f[1], f[0] + W, f[1] + H, 0xFF145030);
            if (state == 0) { center(g, "Click to deal (bet " + BET + " chips)", f[0] + W / 2, f[1] + H / 2 - 4, 0xFFFFFFFF); return; }
            g.text(this.font, "Dealer" + (state == 2 ? " (" + value(dealer) + ")" : ""), f[0] + 6, f[1] + 4, 0xFFE0E0E0, false);
            for (int i = 0; i < dealer.size(); i++) drawCard(this, g, f[0] + 6 + i * 30, f[1] + 14, dealer.get(i), state == 1 && i == 1);
            g.text(this.font, "You (" + value(me) + ")", f[0] + 6, f[1] + 56, 0xFFE0E0E0, false);
            for (int i = 0; i < me.size(); i++) drawCard(this, g, f[0] + 6 + i * 30, f[1] + 66, me.get(i), false);
            if (state == 1) center(g, "H = hit   S = stand", f[0] + W / 2, f[1] + H - 12, 0xFFFFFFFF);
            else center(g, result + " – click to deal again", f[0] + W / 2, f[1] + H - 12, 0xFFFFD84A);
        }

        @Override public boolean mouseClicked(MouseButtonEvent e, boolean dbl) { if (state != 1) deal(); return true; }

        @Override public boolean keyPressed(KeyEvent e) {
            if (state == 1 && e.key() == 72) { me.add(draw()); sound(SoundEvents.BOOK_PAGE_TURN, 1.4f); if (value(me) >= 21) finish(); return true; }
            if (state == 1 && e.key() == 83) { finish(); return true; }
            return super.keyPressed(e);
        }
    }

    // ================================================================== Slots

    static final class Slots extends Arcade.Base {
        private static final String[] SYM = {"🍉", "❤", "★", "♦", "7", "☀"};
        private static final String[] SHOW = {"M", "❤", "★", "♦", "7", "☀"};
        private static final int[] COL = {0xFF2BD67B, 0xFFFF5F73, 0xFFFFD84A, 0xFF55C8FF, 0xFFFF3030, 0xFFFFA030};
        private final int[] reel = {0, 1, 2};
        private long spinUntil = 0;
        private String msg = "Click to spin (5 chips)";

        Slots(Screen p) { super("Melon Slots", p); }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
            super.extractBackground(g);
            int W = 200, H = 100;
            int[] f = frame(g, W, H, FunConfig.c.chips + " chips  best win " + FunConfig.c.slotsBest);
            long n = now();
            for (int i = 0; i < 3; i++) {
                int x = f[0] + 20 + i * 56, y = f[1] + 14;
                TrackerHud.rrect(g, x, y, x + 46, y + 46, 0xFFF4F4F0);
                int sym = n < spinUntil - (2 - i) * 250 ? (int) ((n / 70 + i * 3) % 6) : reel[i];
                var pose = g.pose();
                pose.pushMatrix();
                pose.translate(x + 23, y + 23);
                pose.scale(3, 3);
                g.text(this.font, SHOW[sym], -this.font.width(SHOW[sym]) / 2, -4, COL[sym], false);
                pose.popMatrix();
            }
            if (spinUntil > 0 && n >= spinUntil) {
                spinUntil = 0;
                int win = 0;
                if (reel[0] == reel[1] && reel[1] == reel[2]) win = reel[0] == 4 ? 250 : reel[0] == 0 ? 100 : 50;
                else if (reel[0] == reel[1] || reel[1] == reel[2] || reel[0] == reel[2]) win = 8;
                if (win > 0) {
                    chips(win);
                    msg = (win >= 50 ? "JACKPOT! +" : "Win! +") + win;
                    if (win > FunConfig.c.slotsBest) { FunConfig.c.slotsBest = win; FunConfig.save(); }
                    sound(win >= 50 ? SoundEvents.PLAYER_LEVELUP : SoundEvents.NOTE_BLOCK_PLING.value(), 1.3f);
                    if (win >= 50) Extras.confetti();
                } else msg = "No luck. Click to spin again";
            }
            center(g, msg, f[0] + W / 2, f[1] + H - 18, 0xFFFFFFFF);
        }

        @Override public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
            if (spinUntil > 0) return true;
            chips(-5);
            for (int i = 0; i < 3; i++) reel[i] = R.nextInt(6);
            spinUntil = now() + 1300;
            msg = "...";
            sound(SoundEvents.UI_BUTTON_CLICK.value(), 1.0f);
            return true;
        }
    }

    // ================================================================== Higher or Lower

    static final class HiLo extends Arcade.Base {
        private int cur = R.nextInt(52), next = -1, streak;
        private String msg = "Is the next card higher or lower?";

        HiLo(Screen p) { super("Higher or Lower", p); }

        private void guess(boolean higher) {
            next = R.nextInt(52);
            int a = cur % 13, b = next % 13;
            if (a == b) msg = "Same value – free pass!";
            else if (b > a == higher) {
                streak++;
                msg = "Right! Streak " + streak;
                sound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.0f + Math.min(streak, 10) * 0.08f);
                if (streak > FunConfig.c.hiloBest) { FunConfig.c.hiloBest = streak; FunConfig.save(); }
            } else { msg = "Wrong! Streak lost at " + streak; streak = 0; sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.7f); }
            cur = next;
        }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
            super.extractBackground(g);
            int W = 200, H = 110;
            int[] f = frame(g, W, H, "Streak " + streak + "  Best " + FunConfig.c.hiloBest);
            drawCard(this, g, f[0] + W / 2 - 13, f[1] + 10, cur, false);
            boolean hu = in(mx, my, f[0] + 10, f[1] + 56, 85, 22), hd = in(mx, my, f[0] + W - 95, f[1] + 56, 85, 22);
            TrackerHud.rrect(g, f[0] + 10, f[1] + 56, f[0] + 95, f[1] + 78, hu ? 0xFF2A5A3A : 0xFF1C3A2A);
            TrackerHud.rrect(g, f[0] + W - 95, f[1] + 56, f[0] + W - 10, f[1] + 78, hd ? 0xFF5A2A3A : 0xFF3A1C2A);
            center(g, "▲ Higher", f[0] + 52, f[1] + 63, 0xFFFFFFFF);
            center(g, "▼ Lower", f[0] + W - 52, f[1] + 63, 0xFFFFFFFF);
            center(g, msg, f[0] + W / 2, f[1] + 90, 0xFFB0B0B0);
        }

        @Override public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
            int W = 200, x0 = (this.width - W) / 2, y0 = (this.height - 110) / 2 + 8;
            if (in(e.x(), e.y(), x0 + 10, y0 + 56, 85, 22)) guess(true);
            else if (in(e.x(), e.y(), x0 + W - 95, y0 + 56, 85, 22)) guess(false);
            return true;
        }

        @Override public boolean keyPressed(KeyEvent e) {
            if (e.key() == 265) { guess(true); return true; }
            if (e.key() == 264) { guess(false); return true; }
            return super.keyPressed(e);
        }
    }

    // ================================================================== Mastermind

    static final class Mastermind extends Arcade.Base {
        private static final int[] COL = {0xFFFF5F73, 0xFF2BD67B, 0xFF55C8FF, 0xFFFFD84A, 0xFFB060FF, 0xFFFFA030};
        private final int[] code = new int[4];
        private final List<int[]> guesses = new ArrayList<>(), marks = new ArrayList<>();
        private final List<Integer> cur = new ArrayList<>();

        Mastermind(Screen p) { super("Mastermind", p); reset(); }

        private void reset() { for (int i = 0; i < 4; i++) code[i] = R.nextInt(6); guesses.clear(); marks.clear(); cur.clear(); }

        private boolean won() { return !marks.isEmpty() && marks.get(marks.size() - 1)[0] == 4; }
        private boolean over() { return won() || guesses.size() >= 10; }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
            super.extractBackground(g);
            int W = 160, H = 10 * 14 + 40;
            int[] f = frame(g, W, H, FunConfig.c.mastermindWins + " wins");
            for (int r = 0; r < 10; r++) {
                int y = f[1] + r * 14;
                int[] gs = r < guesses.size() ? guesses.get(r) : null;
                for (int i = 0; i < 4; i++) {
                    int c = gs != null ? COL[gs[i]] : r == guesses.size() && i < cur.size() ? COL[cur.get(i)] : 0xFF2A3030;
                    g.fill(f[0] + 4 + i * 16, y + 2, f[0] + 14 + i * 16, y + 12, c);
                }
                if (gs != null) {
                    int[] m = marks.get(r);
                    for (int i = 0; i < 4; i++) {
                        int c = i < m[0] ? 0xFF2BD67B : i < m[0] + m[1] ? 0xFFFFFFFF : 0xFF303838;
                        g.fill(f[0] + 80 + i * 8, y + 5, f[0] + 85 + i * 8, y + 10, c);
                    }
                }
            }
            int py = f[1] + 10 * 14 + 6;
            for (int i = 0; i < 6; i++) g.fill(f[0] + 4 + i * 20, py, f[0] + 20 + i * 20, py + 14, COL[i]);
            String t = won() ? "Cracked! Click to play again" : over() ? "Out of tries. Click to play again" : "Click colours; green = right spot";
            center(g, t, f[0] + W / 2, py + 20, won() ? 0xFF2BD67B : 0xFF909090);
            if (over()) for (int i = 0; i < 4; i++) g.fill(f[0] + 130 + i * 6, py + 2, f[0] + 135 + i * 6, py + 12, COL[code[i]]);
        }

        @Override public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
            if (over()) { reset(); return true; }
            int W = 160, x0 = (this.width - W) / 2, y0 = (this.height - (10 * 14 + 40)) / 2 + 8, py = y0 + 10 * 14 + 6;
            for (int i = 0; i < 6; i++) if (in(e.x(), e.y(), x0 + 4 + i * 20, py, 16, 14)) {
                cur.add(i);
                sound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.2f + i * 0.1f);
                if (cur.size() == 4) {
                    int[] gs = cur.stream().mapToInt(Integer::intValue).toArray();
                    int black = 0, white = 0;
                    int[] cc = new int[6], gc = new int[6];
                    for (int k = 0; k < 4; k++) { if (gs[k] == code[k]) black++; else { cc[code[k]]++; gc[gs[k]]++; } }
                    for (int k = 0; k < 6; k++) white += Math.min(cc[k], gc[k]);
                    guesses.add(gs); marks.add(new int[]{black, white}); cur.clear();
                    if (won()) { FunConfig.c.mastermindWins++; FunConfig.save(); sound(SoundEvents.PLAYER_LEVELUP, 1.3f); }
                }
                return true;
            }
            return super.mouseClicked(e, dbl);
        }

        @Override public boolean keyPressed(KeyEvent e) {
            if (e.key() == 259 && !cur.isEmpty()) { cur.remove(cur.size() - 1); return true; }
            return super.keyPressed(e);
        }
    }

    // ================================================================== Word Scramble

    static final class Scramble extends Arcade.Base {
        private String word, shuffled, cur = "", msg = "Unscramble the SkyBlock word!";
        private int streak;

        Scramble(Screen p) { super("Word Scramble", p); next(); }

        private void next() {
            word = Arcade2.WORDS[R.nextInt(Arcade2.WORDS.length)];
            List<Character> l = new ArrayList<>();
            for (char c : word.toCharArray()) l.add(c);
            do Collections.shuffle(l, R); while (l.size() > 1 && toStr(l).equals(word));
            shuffled = toStr(l);
            cur = "";
        }

        private static String toStr(List<Character> l) { StringBuilder sb = new StringBuilder(); for (char c : l) sb.append(c); return sb.toString(); }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
            super.extractBackground(g);
            int W = 220, H = 90;
            int[] f = frame(g, W, H, "Streak " + streak + "  Solved " + FunConfig.c.scrambleWins);
            var pose = g.pose();
            pose.pushMatrix();
            pose.translate(f[0] + W / 2f, f[1] + 14);
            pose.scale(2, 2);
            String s = shuffled.toUpperCase(java.util.Locale.ROOT);
            g.text(this.font, s, -this.font.width(s) / 2, 0, Theme.accent(), false);
            pose.popMatrix();
            TrackerHud.rrect(g, f[0] + 40, f[1] + 40, f[0] + W - 40, f[1] + 56, 0xFF1A2020);
            center(g, cur.toUpperCase(java.util.Locale.ROOT) + ((now() / 500) % 2 == 0 ? "_" : ""), f[0] + W / 2, f[1] + 44, 0xFFFFFFFF);
            center(g, msg + "  (Tab = skip)", f[0] + W / 2, f[1] + 70, 0xFF909090);
        }

        @Override public boolean keyPressed(KeyEvent e) {
            int k = e.key();
            if (k == 258) { msg = "It was " + word.toUpperCase(java.util.Locale.ROOT); streak = 0; next(); return true; }
            if (k == 259 && !cur.isEmpty()) { cur = cur.substring(0, cur.length() - 1); return true; }
            if (k == 257 || k == 335) {
                if (cur.equals(word)) { streak++; FunConfig.c.scrambleWins++; FunConfig.save(); msg = "Correct!"; sound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.5f); next(); }
                else { msg = "Nope, try again"; sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.8f); }
                return true;
            }
            char c = Arcade2.letter(e);
            if (c != 0 && cur.length() < 16) { cur += c; return true; }
            return super.keyPressed(e);
        }
    }

    // ================================================================== Math Sprint

    static final class MathSprint extends Arcade.Base {
        private long start;
        private int a, b, op, answer, score;
        private String cur = "";

        MathSprint(Screen p) { super("Math Sprint", p); }

        private boolean running() { return start > 0 && now() - start < 60000; }

        private void next() {
            op = R.nextInt(3);
            if (op == 0) { a = R.nextInt(90) + 10; b = R.nextInt(90) + 10; answer = a + b; }
            else if (op == 1) { a = R.nextInt(90) + 10; b = R.nextInt(a); answer = a - b; }
            else { a = R.nextInt(11) + 2; b = R.nextInt(11) + 2; answer = a * b; }
            cur = "";
        }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
            super.extractBackground(g);
            int W = 200, H = 90;
            int left = start == 0 ? 60 : (int) Math.max(0, 60 - (now() - start) / 1000);
            int[] f = frame(g, W, H, "Score " + score + "  " + left + "s  Best " + FunConfig.c.bestMath);
            if (start > 0 && !running() && score > FunConfig.c.bestMath) { FunConfig.c.bestMath = score; FunConfig.save(); }
            if (!running()) {
                center(g, start == 0 ? "60 seconds of mental math" : "Time! " + score + " correct", f[0] + W / 2, f[1] + 26, 0xFFFFFFFF);
                center(g, "Press Enter to start", f[0] + W / 2, f[1] + 46, 0xFF909090);
                return;
            }
            String q = a + " " + "+-×".charAt(op) + " " + b + " = " + cur + ((now() / 500) % 2 == 0 ? "_" : "");
            var pose = g.pose();
            pose.pushMatrix();
            pose.translate(f[0] + W / 2f, f[1] + 30);
            pose.scale(2, 2);
            g.text(this.font, q, -this.font.width(q) / 2, 0, 0xFFFFFFFF, false);
            pose.popMatrix();
        }

        @Override public boolean keyPressed(KeyEvent e) {
            int k = e.key();
            if (!running()) { if (k == 257 || k == 335) { start = now(); score = 0; next(); return true; } return super.keyPressed(e); }
            if (k >= 48 && k <= 57 && cur.length() < 4) cur += (char) k;
            else if (k >= 320 && k <= 329 && cur.length() < 4) cur += (char) ('0' + k - 320);
            else if (k == 259 && !cur.isEmpty()) cur = cur.substring(0, cur.length() - 1);
            else return super.keyPressed(e);
            if (!cur.isEmpty() && Integer.parseInt(cur) == answer) { score++; sound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.6f); next(); }
            return true;
        }
    }

    // ================================================================== Tower Stack

    static final class Tower extends Arcade.Base {
        private final List<float[]> blocks = new ArrayList<>(); // x, w
        private float x, w = 80, dir = 1;
        private boolean over = false;
        private long last;

        Tower(Screen p) { super("Tower Stack", p); reset(); }

        private void reset() { blocks.clear(); blocks.add(new float[]{60, 80}); w = 80; x = 0; dir = 1; over = false; }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
            super.extractBackground(g);
            int W = 200, H = 170, bh = 8;
            int score = blocks.size() - 1;
            int[] f = frame(g, W, H, "Height " + score + "  Best " + FunConfig.c.bestTower);
            long n = now();
            float dt = last == 0 ? 0 : Math.min(0.05f, (n - last) / 1000f);
            last = n;
            if (!over) { x += dir * (70 + score * 6) * dt; if (x < 0 || x + w > W) { dir = -dir; x = Math.max(0, Math.min(W - w, x)); } }
            int visible = (H - 20) / bh, off = Math.max(0, blocks.size() - visible + 1);
            for (int i = off; i < blocks.size(); i++) {
                float[] b = blocks.get(i);
                int y = f[1] + H - (i - off + 1) * bh;
                int c = java.awt.Color.HSBtoRGB((i * 0.05f) % 1f, 0.55f, 0.95f);
                g.fill(f[0] + (int) b[0], y, f[0] + (int) (b[0] + b[1]), y + bh - 1, c);
            }
            if (!over) {
                int y = f[1] + H - (blocks.size() - off + 1) * bh;
                g.fill(f[0] + (int) x, y, f[0] + (int) (x + w), y + bh - 1, Theme.accent());
            } else center(g, "Tower fell! Height " + score + ". Click to rebuild", f[0] + W / 2, f[1] + 10, 0xFFFFFFFF);
        }

        @Override public boolean mouseClicked(MouseButtonEvent e, boolean dbl) { click(); return true; }

        private void click() {
            if (over) { reset(); return; }
            float[] top = blocks.get(blocks.size() - 1);
            float l = Math.max(x, top[0]), r = Math.min(x + w, top[0] + top[1]);
            if (r - l <= 1) {
                over = true;
                int score = blocks.size() - 1;
                if (score > FunConfig.c.bestTower) { FunConfig.c.bestTower = score; FunConfig.save(); }
                sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6f);
                return;
            }
            boolean perfect = Math.abs(x - top[0]) < 2;
            if (perfect) { l = top[0]; r = top[0] + top[1]; }
            blocks.add(new float[]{l, r - l});
            w = r - l;
            x = dir > 0 ? 0 : 200 - w;
            sound(perfect ? SoundEvents.NOTE_BLOCK_PLING.value() : de.example.riftkingextras.compat.Sounds.event("block.stone.place"), perfect ? 1.8f : 1.2f);
        }

        @Override public boolean keyPressed(KeyEvent e) {
            if (e.key() == 32) { click(); return true; }
            return super.keyPressed(e);
        }
    }
}
