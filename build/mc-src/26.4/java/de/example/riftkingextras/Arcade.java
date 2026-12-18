package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.Function;

/** The MelonClient arcade (/mc arcade): 2048, Minesweeper, Tic-Tac-Toe, a reaction test, Memory and Melon Clicker. */
public final class Arcade {
    private Arcade() {}

    static final Random R = new Random();

    /** Shared frame, sounds and closing for all games. */
    abstract static class Base extends Screen {
        final Screen parent;

        Base(String title, Screen parent) {
            super(Component.literal(title));
            this.parent = parent;
        }

        @Override
        public void onClose() {
            this.minecraft.gui.setScreen(parent);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }

        void sound(Object e, float pitch) {
            try {
                this.minecraft.getSoundManager().play(de.example.riftkingextras.compat.Sounds.forUI(e, pitch, 0.5f));
            } catch (Throwable ignored) {
            }
        }

        /** Panel with title; returns {x, y, w, h} of the inner area. */
        int[] frame(GuiGraphicsExtractor g, int w, int h, String right) {
            int x = (this.width - w) / 2, y = (this.height - h) / 2 + 8;
            int accent = Theme.accent();
            ClientSettingsScreen.fillRound(g, x - 8, y - 26, x + w + 8, y + h + 8, 8, 0xE005080A);
            ClientSettingsScreen.outlineRound(g, x - 8, y - 26, x + w + 8, y + h + 8, 8, accent);
            g.text(this.font, this.title.getString(), x, y - 18, accent, false);
            if (right != null) g.text(this.font, right, x + w - this.font.width(right), y - 18, 0xFFE0E0E0, false);
            return new int[]{x, y, w, h};
        }

        void center(GuiGraphicsExtractor g, String s, int cx, int y, int color) {
            g.text(this.font, s, cx - this.font.width(s) / 2, y, color, false);
        }

        static boolean in(double mx, double my, int x, int y, int w, int h) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    // ================================================================== menu

    static final class Menu extends Base {
        private record Game(String name, String desc, Function<Screen, Screen> open, java.util.function.Supplier<String> best) {}

        private final List<Game> games = List.of(
                new Game("Melon Catcher", "Catch falling melons", MelonGameScreen::new, () -> "Best " + MiscConfig.melonGameBest),
                new Game("Melon Snake", "The classic, with melons", MelonSnakeScreen::new, () -> "Best " + MiscConfig.snakeBest),
                new Game("2048", "Slide and merge tiles", G2048::new, () -> "Best " + FunConfig.c.best2048),
                new Game("Minesweeper", "Find the 10 mines", Mines::new, () -> FunConfig.c.minesWins + " wins"),
                new Game("Tic-Tac-Toe", "Beat the melon (if you can)", TicTacToe::new, () -> FunConfig.c.tttWins + " wins"),
                new Game("Reaction", "Click when it turns green", Reaction::new, () -> FunConfig.c.bestReactionMs > 0 ? "Best " + FunConfig.c.bestReactionMs + " ms" : "-"),
                new Game("Memory", "Find all the pairs", Memory::new, () -> FunConfig.c.bestMemoryMoves > 0 ? "Best " + FunConfig.c.bestMemoryMoves + " moves" : "-"),
                new Game("Melon Clicker", "Grow a melon empire", Clicker::new, () -> Clicker.fmt(FunConfig.c.clickerMelons) + " melons"),
                new Game("Flappy Melon", "Flap through the pipes", Arcade2.Flappy::new, () -> "Best " + FunConfig.c.bestFlappy),
                new Game("Pong", "First to 7", Arcade2.Pong::new, () -> FunConfig.c.pongWins + " wins"),
                new Game("Breakout", "Smash the bricks", Arcade2.Breakout::new, () -> "Best " + FunConfig.c.bestBreakout),
                new Game("Simon", "Repeat the colours", Arcade2.Simon::new, () -> "Best " + FunConfig.c.bestSimon),
                new Game("Hangman", "SkyBlock words", Arcade2.Hangman::new, () -> FunConfig.c.hangmanWins + " wins"),
                new Game("Melordle", "Guess the 5-letter word", Arcade2.Wordle::new, () -> FunConfig.c.wordleWins + " wins"),
                new Game("Guess the number", "1 to 100", Arcade2.Guess::new, () -> FunConfig.c.guessBest > 0 ? "Best " + FunConfig.c.guessBest : "-"),
                new Game("Typing test", "How fast can you type?", Arcade2.Typing::new, () -> FunConfig.c.bestWpm > 0 ? FunConfig.c.bestWpm + " WPM" : "-"),
                new Game("Connect Four", "Four in a row", Arcade2.ConnectFour::new, () -> FunConfig.c.c4Wins + " wins"),
                new Game("Lights Out", "Switch them all off", Arcade2.LightsOut::new, () -> FunConfig.c.lightsBest > 0 ? "Best " + FunConfig.c.lightsBest : "-"),
                new Game("15 Puzzle", "Slide the tiles in order", Arcade2.SlidePuzzle::new, () -> FunConfig.c.puzzleBest > 0 ? "Best " + FunConfig.c.puzzleBest : "-"),
                new Game("Whack-a-Melon", "30 seconds of whacking", Arcade2.Whack::new, () -> "Best " + FunConfig.c.bestWhack),
                new Game("Melon Runner", "Jump over the cacti", Arcade2.Runner::new, () -> "Best " + FunConfig.c.bestRunner),
                new Game("SkyBlock Quiz", "10 questions", Arcade2.Quiz::new, () -> "Best " + FunConfig.c.quizBest + "/10"),
                new Game("Blocks", "Falling blocks, clear lines", Arcade3.Blocks::new, () -> "Best " + FunConfig.c.bestTetris),
                new Game("Sudoku", "Fill the 9x9 grid", Arcade3.Sudoku::new, () -> FunConfig.c.sudokuWins + " solved"),
                new Game("Melon Invaders", "Defend against the melons", Arcade3.Invaders::new, () -> "Best " + FunConfig.c.bestInvaders),
                new Game("Blackjack", "Get to 21 (chips)", Arcade3.Blackjack::new, () -> FunConfig.c.chips + " chips"),
                new Game("Melon Slots", "Spin for chips", Arcade3.Slots::new, () -> "Best +" + FunConfig.c.slotsBest),
                new Game("Higher or Lower", "Guess the next card", Arcade3.HiLo::new, () -> "Best " + FunConfig.c.hiloBest),
                new Game("Mastermind", "Crack the colour code", Arcade3.Mastermind::new, () -> FunConfig.c.mastermindWins + " wins"),
                new Game("Word Scramble", "Unscramble SkyBlock words", Arcade3.Scramble::new, () -> FunConfig.c.scrambleWins + " solved"),
                new Game("Math Sprint", "60 seconds of math", Arcade3.MathSprint::new, () -> "Best " + FunConfig.c.bestMath),
                new Game("Tower Stack", "Stack it high", Arcade3.Tower::new, () -> "Best " + FunConfig.c.bestTower),
                new Game("Bubble Wrap", "Pop pop pop", Toolbox.BubbleWrap::new, () -> FunConfig.c.bubblesPopped + " popped"),
                new Game("Calculator", "With k / m / b", Toolbox.Calculator::new, () -> ""));

        Menu(Screen parent) {
            super("MelonClient Arcade", parent);
        }

        private static final int COLS = 4, CH = 24, GAP = 3, W = 420;

        private int rows() { return (games.size() + COLS - 1) / COLS; }

        private int[] cell(int i, int[] f) {
            int cw = (f[2] - GAP * (COLS - 1)) / COLS;
            return new int[]{f[0] + (i % COLS) * (cw + GAP), f[1] + (i / COLS) * (CH + GAP), cw, CH};
        }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float delta = g.partialTicks();
            super.extractBackground(g);
            int[] f = frame(g, W, rows() * (CH + GAP) - GAP, games.size() + " games  ★ = game of the day");
            for (int i = 0; i < games.size(); i++) {
                int[] c = cell(i, f);
                boolean hover = in(mx, my, c[0], c[1], c[2], c[3]);
                TrackerHud.rrect(g, c[0], c[1], c[0] + c[2], c[1] + c[3], hover ? 0xFF1C2A22 : 0xFF12181A);
                boolean daily = i == (int) (java.time.LocalDate.now().toEpochDay() % games.size());
                if (hover || daily) TrackerHud.border(g, c[0], c[1], c[0] + c[2], c[1] + c[3], daily ? 0xFFFFD84A : Theme.accent());
                if (daily) g.text(this.font, "★", c[0] + c[2] - 9, c[1] + 3, 0xFFFFD84A, false);
                Game gm = games.get(i);
                g.text(this.font, gm.name(), c[0] + 5, c[1] + 4, 0xFFFFFFFF, false);
                String b = gm.best().get();
                g.text(this.font, b, c[0] + 5, c[1] + 15, Theme.accent(), false);
                if (hover) {
                    int tw = this.font.width(gm.desc()) + 8;
                    TrackerHud.rrect(g, mx + 8, my - 12, mx + 8 + tw, my, 0xF0101010);
                    g.text(this.font, gm.desc(), mx + 12, my - 10, 0xFFD0D0D0, false);
                }
            }
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
            int[] f = {(this.width - W) / 2, (this.height - (rows() * (CH + GAP) - GAP)) / 2 + 8, W, 0};
            for (int i = 0; i < games.size(); i++) {
                int[] c = cell(i, f);
                if (in(e.x(), e.y(), c[0], c[1], c[2], c[3])) {
                    sound(SoundEvents.UI_BUTTON_CLICK.value(), 1.0f);
                    this.minecraft.gui.setScreen(games.get(i).open().apply(this));
                    return true;
                }
            }
            return super.mouseClicked(e, dbl);
        }
    }

    // ================================================================== 2048

    static final class G2048 extends Base {
        private int[][] b = new int[4][4];
        private int score = 0;
        private boolean over = false;

        G2048(Screen parent) {
            super("2048", parent);
            add();
            add();
        }

        private void add() {
            List<int[]> free = new ArrayList<>();
            for (int y = 0; y < 4; y++) for (int x = 0; x < 4; x++) if (b[y][x] == 0) free.add(new int[]{x, y});
            if (free.isEmpty()) return;
            int[] p = free.get(R.nextInt(free.size()));
            b[p[1]][p[0]] = R.nextInt(10) == 0 ? 4 : 2;
        }

        /** Slides left after rotating the board dir times; returns whether something moved. */
        private boolean move(int dir) {
            for (int i = 0; i < dir; i++) b = rotate(b);
            boolean moved = false;
            for (int y = 0; y < 4; y++) {
                int[] row = new int[4];
                int n = 0, last = 0;
                for (int x = 0; x < 4; x++) {
                    int v = b[y][x];
                    if (v == 0) continue;
                    if (last == v && n > 0 && row[n - 1] == v) {
                        row[n - 1] = v * 2;
                        score += v * 2;
                        last = 0;
                    } else {
                        row[n++] = v;
                        last = v;
                    }
                }
                for (int x = 0; x < 4; x++) if (b[y][x] != row[x]) moved = true;
                b[y] = row;
            }
            for (int i = 0; i < (4 - dir) % 4; i++) b = rotate(b);
            return moved;
        }

        private static int[][] rotate(int[][] m) {
            int[][] r = new int[4][4];
            for (int y = 0; y < 4; y++) for (int x = 0; x < 4; x++) r[x][3 - y] = m[y][x];
            return r;
        }

        private boolean canMove() {
            for (int y = 0; y < 4; y++)
                for (int x = 0; x < 4; x++) {
                    if (b[y][x] == 0) return true;
                    if (x < 3 && b[y][x] == b[y][x + 1]) return true;
                    if (y < 3 && b[y][x] == b[y + 1][x]) return true;
                }
            return false;
        }

        private static int color(int v) {
            return switch (v) {
                case 2 -> 0xFF3A4A40; case 4 -> 0xFF40604A; case 8 -> 0xFF2BA85B; case 16 -> 0xFF2BD67B;
                case 32 -> 0xFFE0A030; case 64 -> 0xFFE07030; case 128 -> 0xFFFF5F73; case 256 -> 0xFFE04080;
                case 512 -> 0xFFB060FF; case 1024 -> 0xFF55C8FF; case 2048 -> 0xFFFFD84A; default -> v == 0 ? 0xFF1A2020 : 0xFFFFFFFF;
            };
        }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float delta = g.partialTicks();
            super.extractBackground(g);
            int s = 40, gap = 4, w = 4 * s + 5 * gap;
            int[] f = frame(g, w, w + 14, "Score " + score + "  Best " + FunConfig.c.best2048);
            TrackerHud.rrect(g, f[0], f[1], f[0] + w, f[1] + w, 0xFF101414);
            for (int y = 0; y < 4; y++)
                for (int x = 0; x < 4; x++) {
                    int tx = f[0] + gap + x * (s + gap), ty = f[1] + gap + y * (s + gap), v = b[y][x];
                    TrackerHud.rrect(g, tx, ty, tx + s, ty + s, color(v));
                    if (v > 0) center(g, String.valueOf(v), tx + s / 2, ty + s / 2 - 4, v >= 2048 ? 0xFF101010 : 0xFFFFFFFF);
                }
            center(g, over ? "No moves left! Space = new game" : "Arrow keys / WASD", f[0] + w / 2, f[1] + w + 4, over ? 0xFFFF5A6E : 0xFF707070);
        }

        @Override
        public boolean keyPressed(KeyEvent e) {
            int k = e.key();
            if (over && k == 32) {
                b = new int[4][4];
                score = 0;
                over = false;
                add();
                add();
                return true;
            }
            int dir = switch (k) {
                case 263, 65 -> 0; // left
                case 265, 87 -> 1; // up
                case 262, 68 -> 2; // right
                case 264, 83 -> 3; // down
                default -> -1;
            };
            if (dir < 0 || over) return super.keyPressed(e);
            // rotate so the wanted direction becomes "left": left 0, down 1? use mapping below
            int rot = switch (dir) { case 0 -> 0; case 1 -> 3; case 2 -> 2; default -> 1; };
            if (move(rot)) {
                add();
                sound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.4f);
                if (score > FunConfig.c.best2048) {
                    FunConfig.c.best2048 = score;
                    FunConfig.save();
                }
                if (!canMove()) {
                    over = true;
                    sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6f);
                }
            }
            return true;
        }
    }

    // ================================================================== Minesweeper

    static final class Mines extends Base {
        private static final int N = 9, MINES = 10;
        private boolean[][] mine, open, flag;
        private boolean first, over, won;
        private long start;

        Mines(Screen parent) {
            super("Minesweeper", parent);
            reset();
        }

        private void reset() {
            mine = new boolean[N][N];
            open = new boolean[N][N];
            flag = new boolean[N][N];
            first = true;
            over = won = false;
            start = 0;
        }

        private void place(int sx, int sy) {
            int n = 0;
            while (n < MINES) {
                int x = R.nextInt(N), y = R.nextInt(N);
                if (mine[y][x] || Math.abs(x - sx) <= 1 && Math.abs(y - sy) <= 1) continue;
                mine[y][x] = true;
                n++;
            }
        }

        private int count(int x, int y) {
            int c = 0;
            for (int dy = -1; dy <= 1; dy++)
                for (int dx = -1; dx <= 1; dx++) {
                    int nx = x + dx, ny = y + dy;
                    if (nx >= 0 && ny >= 0 && nx < N && ny < N && mine[ny][nx]) c++;
                }
            return c;
        }

        private void reveal(int x, int y) {
            if (x < 0 || y < 0 || x >= N || y >= N || open[y][x] || flag[y][x]) return;
            open[y][x] = true;
            if (!mine[y][x] && count(x, y) == 0)
                for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) if (dx != 0 || dy != 0) reveal(x + dx, y + dy);
        }

        private int[] f() {
            int s = 18;
            return new int[]{(this.width - N * s) / 2, (this.height - (N * s + 14)) / 2 + 8, s};
        }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float delta = g.partialTicks();
            super.extractBackground(g);
            int s = 18;
            int flags = 0;
            for (boolean[] r : flag) for (boolean b2 : r) if (b2) flags++;
            long secs = start == 0 ? 0 : ((over ? endAt : System.currentTimeMillis()) - start) / 1000;
            int[] f = frame(g, N * s, N * s + 14, "Mines " + (MINES - flags) + "  " + secs + "s");
            int[] nums = {0, 0xFF55C8FF, 0xFF2BD67B, 0xFFFF5A6E, 0xFFB060FF, 0xFFE07030, 0xFF40E0D0, 0xFFFFFFFF, 0xFF909090};
            for (int y = 0; y < N; y++)
                for (int x = 0; x < N; x++) {
                    int cx = f[0] + x * s, cy = f[1] + y * s;
                    boolean o = open[y][x] || over && mine[y][x];
                    boolean hover = !o && in(mx, my, cx, cy, s, s);
                    g.fill(cx + 1, cy + 1, cx + s - 1, cy + s - 1, o ? 0xFF1A2020 : hover ? 0xFF3C5046 : 0xFF2C3A34);
                    if (o && mine[y][x]) {
                        g.fill(cx + 5, cy + 5, cx + s - 5, cy + s - 5, won ? 0xFF2BD67B : 0xFFFF5A6E);
                    } else if (o) {
                        int c = count(x, y);
                        if (c > 0) center(g, String.valueOf(c), cx + s / 2 + 1, cy + 5, nums[c]);
                    } else if (flag[y][x]) {
                        g.fill(cx + 7, cy + 4, cx + 8, cy + 14, 0xFFE0E0E0);
                        g.fill(cx + 8, cy + 4, cx + 13, cy + 8, 0xFFFF5A6E);
                    }
                }
            String hint = over ? (won ? "You won! Space = again" : "Boom! Space = again") : "Left click open, right click flag";
            center(g, hint, f[0] + N * s / 2, f[1] + N * s + 4, over ? (won ? 0xFF2BD67B : 0xFFFF5A6E) : 0xFF707070);
        }

        private long endAt = 0;

        @Override
        public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
            int[] f = f();
            int s = f[2];
            int x = (int) Math.floor((e.x() - f[0]) / s), y = (int) Math.floor((e.y() - f[1]) / s);
            if (over || x < 0 || y < 0 || x >= N || y >= N) return super.mouseClicked(e, dbl);
            if (e.button() == 1) {
                if (!open[y][x]) flag[y][x] = !flag[y][x];
                sound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.0f);
                return true;
            }
            if (flag[y][x]) return true;
            if (first) {
                place(x, y);
                first = false;
                start = System.currentTimeMillis();
            }
            if (mine[y][x]) {
                over = true;
                endAt = System.currentTimeMillis();
                sound(SoundEvents.GENERIC_EXPLODE.value(), 1.2f);
                return true;
            }
            reveal(x, y);
            sound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.6f);
            int closed = 0;
            for (int yy = 0; yy < N; yy++) for (int xx = 0; xx < N; xx++) if (!open[yy][xx]) closed++;
            if (closed == MINES) {
                over = won = true;
                endAt = System.currentTimeMillis();
                FunConfig.c.minesWins++;
                FunConfig.save();
                sound(SoundEvents.PLAYER_LEVELUP, 1.2f);
            }
            return true;
        }

        @Override
        public boolean keyPressed(KeyEvent e) {
            if (over && e.key() == 32) {
                reset();
                return true;
            }
            return super.keyPressed(e);
        }
    }

    // ================================================================== Tic-Tac-Toe

    static final class TicTacToe extends Base {
        private int[] b = new int[9]; // 0 empty, 1 you (X), 2 melon (O)
        private int result = 0; // 0 running, 1 you, 2 melon, 3 draw

        TicTacToe(Screen parent) {
            super("Tic-Tac-Toe", parent);
        }

        private static final int[][] LINES = {{0, 1, 2}, {3, 4, 5}, {6, 7, 8}, {0, 3, 6}, {1, 4, 7}, {2, 5, 8}, {0, 4, 8}, {2, 4, 6}};

        private static int winner(int[] b) {
            for (int[] l : LINES) if (b[l[0]] != 0 && b[l[0]] == b[l[1]] && b[l[1]] == b[l[2]]) return b[l[0]];
            for (int v : b) if (v == 0) return 0;
            return 3;
        }

        private static int minimax(int[] b, boolean melon, int depth) {
            int w = winner(b);
            if (w == 2) return 10 - depth;
            if (w == 1) return depth - 10;
            if (w == 3) return 0;
            int best = melon ? -100 : 100;
            for (int i = 0; i < 9; i++)
                if (b[i] == 0) {
                    b[i] = melon ? 2 : 1;
                    int v = minimax(b, !melon, depth + 1);
                    b[i] = 0;
                    best = melon ? Math.max(best, v) : Math.min(best, v);
                }
            return best;
        }

        private void melonMove() {
            // a little mistake now and then, so you can win
            List<Integer> free = new ArrayList<>();
            for (int i = 0; i < 9; i++) if (b[i] == 0) free.add(i);
            if (free.isEmpty()) return;
            int pick = free.get(R.nextInt(free.size()));
            if (R.nextInt(100) >= 22) {
                int best = -1000;
                for (int i : free) {
                    b[i] = 2;
                    int v = minimax(b, false, 0);
                    b[i] = 0;
                    if (v > best) { best = v; pick = i; }
                }
            }
            b[pick] = 2;
        }

        private int[] f() {
            int s = 40;
            return new int[]{(this.width - 3 * s) / 2, (this.height - (3 * s + 14)) / 2 + 8, s};
        }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float delta = g.partialTicks();
            super.extractBackground(g);
            int s = 40;
            int[] f = frame(g, 3 * s, 3 * s + 14, FunConfig.c.tttWins + " wins");
            for (int i = 0; i < 9; i++) {
                int cx = f[0] + (i % 3) * s, cy = f[1] + (i / 3) * s;
                boolean hover = b[i] == 0 && result == 0 && in(mx, my, cx, cy, s, s);
                g.fill(cx + 2, cy + 2, cx + s - 2, cy + s - 2, hover ? 0xFF243028 : 0xFF161C1C);
                if (b[i] == 1) {
                    for (int k = 0; k < 24; k++) {
                        g.fill(cx + 8 + k, cy + 8 + k, cx + 11 + k, cy + 11 + k, 0xFF55C8FF);
                        g.fill(cx + s - 11 - k, cy + 8 + k, cx + s - 8 - k, cy + 11 + k, 0xFF55C8FF);
                    }
                } else if (b[i] == 2) {
                    int ccx = cx + s / 2, ccy = cy + s / 2;
                    for (int dy = -12; dy <= 12; dy++) {
                        int dx = (int) Math.round(Math.sqrt(144 - dy * dy)), inner = (int) Math.round(Math.sqrt(Math.max(0, 81 - dy * dy)));
                        int col = dy > 7 ? 0xFF2BA85B : 0xFFFF5F73;
                        g.fill(ccx - dx, ccy + dy, ccx - inner, ccy + dy + 1, col);
                        g.fill(ccx + inner, ccy + dy, ccx + dx, ccy + dy + 1, col);
                    }
                }
            }
            String t = switch (result) {
                case 1 -> "You win! Click to play again";
                case 2 -> "The melon wins! Click to play again";
                case 3 -> "Draw! Click to play again";
                default -> "You are X – click a field";
            };
            center(g, t, f[0] + 3 * s / 2, f[1] + 3 * s + 4, result == 1 ? 0xFF2BD67B : result == 2 ? 0xFFFF5A6E : 0xFF909090);
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
            if (result != 0) {
                b = new int[9];
                result = 0;
                if (R.nextBoolean()) melonMove();
                return true;
            }
            int[] f = f();
            int x = (int) Math.floor((e.x() - f[0]) / f[2]), y = (int) Math.floor((e.y() - f[1]) / f[2]);
            if (x < 0 || y < 0 || x > 2 || y > 2 || b[y * 3 + x] != 0) return super.mouseClicked(e, dbl);
            b[y * 3 + x] = 1;
            sound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.4f);
            result = winner(b);
            if (result == 0) {
                melonMove();
                result = winner(b);
            }
            if (result == 1) {
                FunConfig.c.tttWins++;
                FunConfig.save();
                sound(SoundEvents.PLAYER_LEVELUP, 1.4f);
            } else if (result == 2) sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6f);
            return true;
        }
    }

    // ================================================================== Reaction test

    static final class Reaction extends Base {
        private int state = 0; // 0 ready, 1 waiting (red), 2 go (green), 3 result, 4 too soon
        private long goAt = 0, result = 0;

        Reaction(Screen parent) {
            super("Reaction test", parent);
        }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float delta = g.partialTicks();
            super.extractBackground(g);
            int w = 240, h = 130;
            int[] f = frame(g, w, h, FunConfig.c.bestReactionMs > 0 ? "Best " + FunConfig.c.bestReactionMs + " ms" : null);
            long now = System.currentTimeMillis();
            if (state == 1 && now >= goAt) {
                state = 2;
                sound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.6f);
            }
            int col = switch (state) { case 1 -> 0xFFB02030; case 2 -> 0xFF1FA060; case 4 -> 0xFF806020; default -> 0xFF1A2A30; };
            TrackerHud.rrect(g, f[0], f[1], f[0] + w, f[1] + h, col);
            String a, b2 = null;
            switch (state) {
                case 1 -> a = "Wait for green...";
                case 2 -> a = "CLICK!";
                case 3 -> {
                    a = result + " ms";
                    b2 = result < 200 ? "Lightning fast!" : result < 280 ? "Nice!" : result < 400 ? "Not bad." : "Sleepy?";
                }
                case 4 -> a = "Too soon!";
                default -> a = "Click to start";
            }
            center(g, a, f[0] + w / 2, f[1] + h / 2 - 8, 0xFFFFFFFF);
            if (b2 != null) center(g, b2, f[0] + w / 2, f[1] + h / 2 + 6, 0xFFE0E0E0);
            if (state >= 3) center(g, "Click to try again", f[0] + w / 2, f[1] + h - 14, 0xB0FFFFFF);
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
            long now = System.currentTimeMillis();
            switch (state) {
                case 1 -> state = 4;
                case 2 -> {
                    result = now - goAt;
                    state = 3;
                    if (FunConfig.c.bestReactionMs == 0 || result < FunConfig.c.bestReactionMs) {
                        FunConfig.c.bestReactionMs = (int) result;
                        FunConfig.save();
                    }
                }
                default -> {
                    state = 1;
                    goAt = now + 1500 + R.nextInt(2500);
                }
            }
            return true;
        }
    }

    // ================================================================== Memory

    static final class Memory extends Base {
        private static final String[] SYM = {"❤", "★", "☀", "♫", "☃", "⚔", "✿", "☕"};
        private static final int[] COL = {0xFFFF6FA8, 0xFFFFD84A, 0xFFFFA030, 0xFF7CF0B0, 0xFFFFFFFF, 0xFFB0B0FF, 0xFFFF8AE0, 0xFFC08040};
        private final int[] card = new int[16];
        private final boolean[] done = new boolean[16];
        private int a = -1, b = -1, moves = 0, pairs = 0;
        private long hideAt = 0;

        Memory(Screen parent) {
            super("Memory", parent);
            reset();
        }

        private void reset() {
            List<Integer> l = new ArrayList<>();
            for (int i = 0; i < 16; i++) l.add(i / 2);
            Collections.shuffle(l, R);
            for (int i = 0; i < 16; i++) { card[i] = l.get(i); done[i] = false; }
            a = b = -1;
            moves = pairs = 0;
        }

        private int[] f() {
            int s = 36;
            return new int[]{(this.width - 4 * s) / 2, (this.height - (4 * s + 14)) / 2 + 8, s};
        }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float delta = g.partialTicks();
            super.extractBackground(g);
            int s = 36;
            if (b >= 0 && System.currentTimeMillis() > hideAt) a = b = -1;
            int[] f = frame(g, 4 * s, 4 * s + 14, moves + " moves");
            for (int i = 0; i < 16; i++) {
                int cx = f[0] + (i % 4) * s, cy = f[1] + (i / 4) * s;
                boolean up = done[i] || i == a || i == b;
                boolean hover = !up && in(mx, my, cx, cy, s, s);
                TrackerHud.rrect(g, cx + 2, cy + 2, cx + s - 2, cy + s - 2, up ? (done[i] ? 0xFF1C3A2A : 0xFF2A3440) : hover ? 0xFF3C5046 : 0xFF2C3A34);
                if (up) {
                    var pose = g.pose();
                    pose.pushMatrix();
                    pose.translate(cx + s / 2f, cy + s / 2f);
                    pose.scale(2f, 2f);
                    g.text(this.font, SYM[card[i]], -this.font.width(SYM[card[i]]) / 2, -4, COL[card[i]], false);
                    pose.popMatrix();
                } else g.text(this.font, "?", cx + s / 2 - 2, cy + s / 2 - 4, 0xFF607068, false);
            }
            String t = pairs == 8 ? "All pairs in " + moves + " moves! Click to play again" : "Find all 8 pairs";
            center(g, t, f[0] + 2 * s, f[1] + 4 * s + 4, pairs == 8 ? 0xFF2BD67B : 0xFF707070);
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
            if (pairs == 8) {
                reset();
                return true;
            }
            int[] f = f();
            int x = (int) Math.floor((e.x() - f[0]) / f[2]), y = (int) Math.floor((e.y() - f[1]) / f[2]);
            if (x < 0 || y < 0 || x > 3 || y > 3) return super.mouseClicked(e, dbl);
            int i = y * 4 + x;
            if (done[i] || i == a) return true;
            if (b >= 0) a = b = -1;
            sound(SoundEvents.BOOK_PAGE_TURN, 1.3f);
            if (a < 0) a = i;
            else {
                b = i;
                moves++;
                if (card[a] == card[b]) {
                    done[a] = done[b] = true;
                    pairs++;
                    a = b = -1;
                    sound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.5f);
                    if (pairs == 8 && (FunConfig.c.bestMemoryMoves == 0 || moves < FunConfig.c.bestMemoryMoves)) {
                        FunConfig.c.bestMemoryMoves = moves;
                        FunConfig.save();
                    }
                } else hideAt = System.currentTimeMillis() + 900;
            }
            return true;
        }
    }

    // ================================================================== Melon Clicker

    static final class Clicker extends Base {
        private final List<float[]> pops = new ArrayList<>(); // x, y, age, value
        private long lastFrame = 0, bounceAt = 0;
        private double offline = 0;

        Clicker(Screen parent) {
            super("Melon Clicker", parent);
            long now = System.currentTimeMillis();
            if (FunConfig.c.clickerLast > 0 && FunConfig.c.clickerFarmers > 0) {
                double secs = Math.min(8 * 3600, (now - FunConfig.c.clickerLast) / 1000.0);
                offline = secs * perSecond() * 0.5; // farmers work half as hard without you
                FunConfig.c.clickerMelons += offline;
            }
            FunConfig.c.clickerLast = now;
        }

        static String fmt(double v) {
            if (v < 1000) return String.valueOf((long) v);
            String[] u = {"k", "M", "B", "T", "Q"};
            int i = -1;
            while (v >= 1000 && i < u.length - 1) { v /= 1000; i++; }
            return String.format(java.util.Locale.ROOT, v < 10 ? "%.2f%s" : v < 100 ? "%.1f%s" : "%.0f%s", v, u[i]);
        }

        private static double mult() { return 1 + FunConfig.c.clickerPrestige * 0.25; }
        private static double perClick() { return (1 + FunConfig.c.clickerLevel * (1 + FunConfig.c.clickerLevel / 5.0)) * mult(); }
        private long goldenUntil = 0, nextGolden = System.currentTimeMillis() + 20000 + R.nextInt(40000);
        private int gx, gy;
        private static double perSecond() { return FunConfig.c.clickerFarmers * 0.8 * (1 + FunConfig.c.clickerFarmers / 10.0) * mult(); }
        private static double knifeCost() { return Math.floor(15 * Math.pow(1.55, FunConfig.c.clickerLevel)); }
        private static double farmerCost() { return Math.floor(40 * Math.pow(1.45, FunConfig.c.clickerFarmers)); }

        private int[] f() {
            return new int[]{(this.width - 260) / 2, (this.height - 170) / 2 + 8, 260, 170};
        }

        @Override
        public void removed() {
            FunConfig.c.clickerLast = System.currentTimeMillis();
            FunConfig.save();
            super.removed();
        }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float delta = g.partialTicks();
            super.extractBackground(g);
            long now = System.currentTimeMillis();
            float dt = lastFrame == 0 ? 0 : Math.min(0.25f, (now - lastFrame) / 1000f);
            lastFrame = now;
            FunConfig.c.clickerMelons += perSecond() * dt;
            int[] f = frame(g, 260, 170, fmt(FunConfig.c.clickerMelons) + " melons");
            // the big melon
            int cx = f[0] + 70, cy = f[1] + 80;
            double bounce = Math.max(0, 1 - (now - bounceAt) / 150.0);
            int r = (int) (46 - bounce * 4);
            for (int dy = -r; dy <= r; dy++) {
                int dx = (int) Math.round(Math.sqrt(r * r - dy * dy));
                g.fill(cx - dx, cy + dy, cx + dx, cy + dy + 1, 0xFF2BA85B);
            }
            for (int sx = -r + 6; sx < r; sx += 14) {
                for (int dy = -r; dy <= r; dy++) {
                    int dx = (int) Math.round(Math.sqrt(r * r - dy * dy));
                    if (sx >= -dx && sx + 4 <= dx) g.fill(cx + sx, cy + dy, cx + sx + 4, cy + dy + 1, 0xFF1C7A40);
                }
            }
            g.fill(cx - 2, cy - r - 6, cx + 2, cy - r + 1, 0xFF6B4A2A);
            center(g, "+" + fmt(perClick()) + " per click", cx, cy + r + 6, 0xFFE0E0E0);
            // pops
            pops.removeIf(p -> (p[2] += dt) > 0.9f);
            for (float[] p : pops) {
                int a = (int) (255 * (1 - p[2] / 0.9f));
                center(g, "+" + fmt(p[3]), (int) p[0], (int) (p[1] - p[2] * 30), (a << 24) | 0xFFD84A);
            }
            // shop
            int sx = f[0] + 140, sw = 120;
            g.text(this.font, fmt(perSecond()) + " melons / s", sx, f[1] + 4, 0xFF2BD67B, false);
            shop(g, mx, my, sx, f[1] + 22, sw, "Sharper knife (" + FunConfig.c.clickerLevel + ")", "More per click", knifeCost());
            shop(g, mx, my, sx, f[1] + 62, sw, "Hire farmer (" + FunConfig.c.clickerFarmers + ")", "Melons every second", farmerCost());
            if (offline > 0) g.text(this.font, "While you were away: +" + fmt(offline), sx, f[1] + 110, 0xFFB0B0B0, false);
            g.text(this.font, "Click the melon!", sx, f[1] + 150, 0xFF707070, false);
            if (FunConfig.c.clickerPrestige > 0) g.text(this.font, "Prestige " + FunConfig.c.clickerPrestige + " (x" + mult() + ")", f[0] + 4, f[1] + 4, 0xFFFFD84A, false);
            if (FunConfig.c.clickerMelons >= 1_000_000) {
                boolean hov = in(mx, my, sx, f[1] + 124, 120, 20);
                TrackerHud.rrect(g, sx, f[1] + 124, sx + 120, f[1] + 144, hov ? 0xFF5A4A10 : 0xFF3A3010);
                g.text(this.font, "Prestige (+25% forever)", sx + 4, f[1] + 130, 0xFFFFD84A, false);
            }
            // golden melon
            if (now > nextGolden && goldenUntil == 0) {
                goldenUntil = now + 5000;
                gx = f[0] + 10 + R.nextInt(240);
                gy = f[1] + 10 + R.nextInt(150);
            }
            if (goldenUntil > 0) {
                if (now > goldenUntil) { goldenUntil = 0; nextGolden = now + 30000 + R.nextInt(60000); }
                else {
                    int gr = 7 + (int) (Math.sin(now / 120.0) * 1.5);
                    for (int dy = -gr; dy <= gr; dy++) {
                        int dx = (int) Math.round(Math.sqrt(gr * gr - dy * dy));
                        g.fill(gx - dx, gy + dy, gx + dx, gy + dy + 1, 0xFFE8B030);
                    }
                    g.fill(gx - 2, gy - 4, gx, gy - 2, 0xFFFFF4C0);
                }
            }
        }

        private void shop(GuiGraphicsExtractor g, int mx, int my, int x, int y, int w, String name, String desc, double cost) {
            boolean can = FunConfig.c.clickerMelons >= cost, hover = in(mx, my, x, y, w, 34);
            TrackerHud.rrect(g, x, y, x + w, y + 34, hover && can ? 0xFF1C2A22 : 0xFF12181A);
            if (hover) TrackerHud.border(g, x, y, x + w, y + 34, can ? Theme.accent() : 0xFF603030);
            g.text(this.font, name, x + 5, y + 4, 0xFFFFFFFF, false);
            g.text(this.font, desc, x + 5, y + 14, 0xFF909090, false);
            g.text(this.font, fmt(cost) + " melons", x + 5, y + 24, can ? 0xFF2BD67B : 0xFFFF5A6E, false);
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
            int[] f = f();
            if (goldenUntil > 0 && Math.abs(e.x() - gx) < 9 && Math.abs(e.y() - gy) < 9) {
                double bonus = Math.max(perClick() * 50, perSecond() * 60);
                FunConfig.c.clickerMelons += bonus;
                pops.add(new float[]{(float) e.x(), (float) e.y(), 0, (float) bonus});
                goldenUntil = 0;
                nextGolden = System.currentTimeMillis() + 30000 + R.nextInt(60000);
                sound(SoundEvents.PLAYER_LEVELUP, 1.6f);
                return true;
            }
            if (FunConfig.c.clickerMelons >= 1_000_000 && in(e.x(), e.y(), f[0] + 140, f[1] + 124, 120, 20)) {
                FunConfig.c.clickerPrestige++;
                FunConfig.c.clickerMelons = 0;
                FunConfig.c.clickerLevel = 0;
                FunConfig.c.clickerFarmers = 0;
                FunConfig.save();
                Extras.confetti();
                sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f);
                return true;
            }
            int cx = f[0] + 70, cy = f[1] + 80;
            double dx = e.x() - cx, dy = e.y() - cy;
            if (dx * dx + dy * dy <= 46 * 46) {
                double v = perClick();
                FunConfig.c.clickerMelons += v;
                pops.add(new float[]{(float) e.x(), (float) e.y(), 0, (float) v});
                bounceAt = System.currentTimeMillis();
                sound(SoundEvents.SLIME_SQUISH_SMALL, 1.3f + R.nextFloat() * 0.3f);
                return true;
            }
            int sx = f[0] + 140;
            if (in(e.x(), e.y(), sx, f[1] + 22, 120, 34) && FunConfig.c.clickerMelons >= knifeCost()) {
                FunConfig.c.clickerMelons -= knifeCost();
                FunConfig.c.clickerLevel++;
                sound(SoundEvents.ANVIL_USE, 1.6f);
                FunConfig.save();
                return true;
            }
            if (in(e.x(), e.y(), sx, f[1] + 62, 120, 34) && FunConfig.c.clickerMelons >= farmerCost()) {
                FunConfig.c.clickerMelons -= farmerCost();
                FunConfig.c.clickerFarmers++;
                sound(SoundEvents.VILLAGER_YES, 1.2f);
                FunConfig.save();
                return true;
            }
            return super.mouseClicked(e, dbl);
        }
    }
}
