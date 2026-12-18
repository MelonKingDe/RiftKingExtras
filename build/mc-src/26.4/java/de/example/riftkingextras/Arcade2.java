package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static de.example.riftkingextras.Arcade.R;

/** More arcade games: Flappy Melon, Pong, Breakout, Simon, Hangman, Wordle, Number Guess, Typing Test, Connect Four,
 *  Lights Out, 15 Puzzle, Whack-a-Melon, Melon Runner and a SkyBlock quiz. */
public final class Arcade2 {
    private Arcade2() {}

    static long now() { return System.currentTimeMillis(); }

    static char letter(KeyEvent e) {
        int k = e.key();
        return k >= 65 && k <= 90 ? (char) ('a' + k - 65) : 0;
    }

    static void melon(GuiGraphicsExtractor g, int cx, int cy, int r, boolean rotten) {
        for (int dy = -r; dy <= r; dy++) {
            int dx = (int) Math.round(Math.sqrt(r * r - dy * dy));
            g.fill(cx - dx, cy + dy, cx + dx, cy + dy + 1, rotten ? 0xFF5A5A30 : 0xFF2BA85B);
        }
        for (int sx = -r + 2; sx < r - 1; sx += 5)
            for (int dy = -r; dy <= r; dy++) {
                int dx = (int) Math.round(Math.sqrt(r * r - dy * dy));
                if (sx >= -dx && sx + 2 <= dx) g.fill(cx + sx, cy + dy, cx + sx + 2, cy + dy + 1, rotten ? 0xFF3A3A20 : 0xFF1C7A40);
            }
    }

    // ================================================================== Flappy Melon

    static final class Flappy extends Arcade.Base {
        private float y, vy;
        private final List<float[]> pipes = new ArrayList<>(); // x, gapY, scored
        private int score;
        private boolean started, over;
        private long last;

        Flappy(Screen p) { super("Flappy Melon", p); reset(); }

        private void reset() { y = 80; vy = 0; pipes.clear(); score = 0; started = over = false; last = 0; }

        private void flap() {
            if (over) { reset(); return; }
            started = true;
            vy = -170;
            sound(SoundEvents.BAT_TAKEOFF, 1.6f);
        }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
            super.extractBackground(g);
            int W = 260, H = 180;
            int[] f = frame(g, W, H, "Score " + score + "  Best " + FunConfig.c.bestFlappy);
            g.fill(f[0], f[1], f[0] + W, f[1] + H, 0xFF4AA0D8);
            long n = now();
            float dt = last == 0 ? 0 : Math.min(0.05f, (n - last) / 1000f);
            last = n;
            if (started && !over) {
                vy += 520 * dt;
                y += vy * dt;
                if (pipes.isEmpty() || pipes.get(pipes.size() - 1)[0] < W - 110) pipes.add(new float[]{W, 35 + R.nextInt(H - 100), 0});
                for (float[] p : pipes) {
                    p[0] -= 80 * dt;
                    if (p[2] == 0 && p[0] + 22 < 50) { p[2] = 1; score++; sound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.5f); }
                    if (p[0] < 58 && p[0] + 22 > 42 && (y - 7 < p[1] || y + 7 > p[1] + 52)) over = true;
                }
                pipes.removeIf(p -> p[0] < -30);
                if (y > H - 8 || y < 0) over = true;
                if (over) {
                    sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6f);
                    if (score > FunConfig.c.bestFlappy) { FunConfig.c.bestFlappy = score; FunConfig.save(); }
                }
            }
            g.enableScissor(f[0], f[1], f[0] + W, f[1] + H);
            for (float[] p : pipes) {
                int px = f[0] + (int) p[0];
                g.fill(px, f[1], px + 22, f[1] + (int) p[1], 0xFF2BA85B);
                g.fill(px, f[1] + (int) p[1] + 52, px + 22, f[1] + H, 0xFF2BA85B);
                g.fill(px - 2, f[1] + (int) p[1] - 6, px + 24, f[1] + (int) p[1], 0xFF1C7A40);
                g.fill(px - 2, f[1] + (int) p[1] + 52, px + 24, f[1] + (int) p[1] + 58, 0xFF1C7A40);
            }
            g.disableScissor();
            melon(g, f[0] + 50, f[1] + (int) y, 7, false);
            g.fill(f[0] + 52, f[1] + (int) y - 3, f[0] + 54, f[1] + (int) y - 1, 0xFF101010);
            if (!started) center(g, "Space or click to flap", f[0] + W / 2, f[1] + H / 2 + 20, 0xFFFFFFFF);
            if (over) center(g, "Game over – " + score + " (space to retry)", f[0] + W / 2, f[1] + H / 2, 0xFFFFFFFF);
        }

        @Override public boolean mouseClicked(MouseButtonEvent e, boolean dbl) { flap(); return true; }

        @Override public boolean keyPressed(KeyEvent e) { if (e.key() == 32) { flap(); return true; } return super.keyPressed(e); }
    }

    // ================================================================== Pong

    static final class Pong extends Arcade.Base {
        private float py = 60, cy = 60, bx, by, vx, vy;
        private int me, cpu;
        private long last;
        private boolean up, down;

        Pong(Screen p) { super("Pong", p); serve(1); }

        private void serve(int dir) { bx = 130; by = 75; vx = 120 * dir; vy = (R.nextFloat() - 0.5f) * 120; }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
            super.extractBackground(g);
            int W = 260, H = 150;
            int[] f = frame(g, W, H, me + " : " + cpu + "   wins " + FunConfig.c.pongWins);
            g.fill(f[0], f[1], f[0] + W, f[1] + H, 0xFF0C1010);
            for (int yy = 0; yy < H; yy += 8) g.fill(f[0] + W / 2, f[1] + yy, f[0] + W / 2 + 1, f[1] + yy + 4, 0x40FFFFFF);
            long n = now();
            float dt = last == 0 ? 0 : Math.min(0.05f, (n - last) / 1000f);
            last = n;
            boolean done = me >= 7 || cpu >= 7;
            if (!done) {
                if (mx >= f[0] && mx < f[0] + W && my >= f[1] && my < f[1] + H) py = my - f[1];
                if (up) py -= 160 * dt;
                if (down) py += 160 * dt;
                py = Math.max(15, Math.min(H - 15, py));
                cy += Math.signum(by - cy) * Math.min(Math.abs(by - cy), 95 * dt);
                bx += vx * dt;
                by += vy * dt;
                if (by < 3 || by > H - 3) { vy = -vy; by = Math.max(3, Math.min(H - 3, by)); }
                if (bx < 14 && bx > 6 && Math.abs(by - py) < 17 && vx < 0) { vx = -vx * 1.06f; vy += (by - py) * 5; sound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.4f); }
                if (bx > W - 14 && bx < W - 6 && Math.abs(by - cy) < 17 && vx > 0) { vx = -vx * 1.06f; vy += (by - cy) * 5; sound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.1f); }
                if (bx < 0) { cpu++; serve(1); sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.7f); }
                if (bx > W) { me++; serve(-1); sound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.4f); if (me >= 7) { FunConfig.c.pongWins++; FunConfig.save(); } }
            }
            g.fill(f[0] + 8, f[1] + (int) py - 15, f[0] + 12, f[1] + (int) py + 15, Theme.accent());
            g.fill(f[0] + W - 12, f[1] + (int) cy - 15, f[0] + W - 8, f[1] + (int) cy + 15, 0xFFFF5F73);
            g.fill(f[0] + (int) bx - 2, f[1] + (int) by - 2, f[0] + (int) bx + 2, f[1] + (int) by + 2, 0xFFFFFFFF);
            if (done) center(g, (me >= 7 ? "You win!" : "The melon wins!") + " Click to play again", f[0] + W / 2, f[1] + H / 2 - 4, 0xFFFFFFFF);
        }

        @Override public boolean mouseClicked(MouseButtonEvent e, boolean dbl) { if (me >= 7 || cpu >= 7) { me = cpu = 0; serve(1); } return true; }

        @Override public boolean keyPressed(KeyEvent e) {
            if (e.key() == 87 || e.key() == 265) { up = true; return true; }
            if (e.key() == 83 || e.key() == 264) { down = true; return true; }
            return super.keyPressed(e);
        }

        @Override public boolean keyReleased(KeyEvent e) {
            if (e.key() == 87 || e.key() == 265) up = false;
            if (e.key() == 83 || e.key() == 264) down = false;
            return super.keyReleased(e);
        }
    }

    // ================================================================== Breakout

    static final class Breakout extends Arcade.Base {
        private final boolean[][] bricks = new boolean[5][10];
        private float px = 130, bx, by, vx, vy;
        private int score, lives;
        private boolean launched, over;
        private long last;

        Breakout(Screen p) { super("Breakout", p); reset(); }

        private void reset() {
            for (boolean[] r : bricks) java.util.Arrays.fill(r, true);
            score = 0; lives = 3; launched = over = false;
        }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
            super.extractBackground(g);
            int W = 260, H = 170;
            int[] f = frame(g, W, H, "Score " + score + "  ❤" + lives + "  Best " + FunConfig.c.bestBreakout);
            g.fill(f[0], f[1], f[0] + W, f[1] + H, 0xFF0C1010);
            long n = now();
            float dt = last == 0 ? 0 : Math.min(0.03f, (n - last) / 1000f);
            last = n;
            px = Math.max(20, Math.min(W - 20, mx - f[0]));
            int bw = W / 10;
            int[] rowCol = {0xFFFF5F73, 0xFFFFA030, 0xFFFFD84A, 0xFF2BD67B, 0xFF55C8FF};
            if (!launched) { bx = px; by = H - 16; }
            else if (!over) {
                bx += vx * dt; by += vy * dt;
                if (bx < 2 || bx > W - 2) { vx = -vx; bx = Math.max(2, Math.min(W - 2, bx)); }
                if (by < 2) { vy = Math.abs(vy); }
                if (by > H - 14 && by < H - 8 && Math.abs(bx - px) < 22 && vy > 0) { vy = -Math.abs(vy); vx = (bx - px) * 7; sound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.2f); }
                int r = (int) ((by - 14) / 8), c = (int) (bx / bw);
                if (r >= 0 && r < 5 && c >= 0 && c < 10 && bricks[r][c]) {
                    bricks[r][c] = false; vy = -vy; score += (5 - r) * 10;
                    sound(SoundEvents.NOTE_BLOCK_PLING.value(), 0.8f + (5 - r) * 0.15f);
                    if (score > FunConfig.c.bestBreakout) { FunConfig.c.bestBreakout = score; FunConfig.save(); }
                    boolean any = false;
                    for (boolean[] row : bricks) for (boolean b : row) any |= b;
                    if (!any) { for (boolean[] row : bricks) java.util.Arrays.fill(row, true); launched = false; }
                }
                if (by > H) { lives--; launched = false; sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6f); if (lives <= 0) over = true; }
            }
            for (int r = 0; r < 5; r++) for (int c = 0; c < 10; c++) if (bricks[r][c])
                g.fill(f[0] + c * bw + 1, f[1] + 14 + r * 8, f[0] + (c + 1) * bw - 1, f[1] + 21 + r * 8, rowCol[r]);
            g.fill(f[0] + (int) px - 20, f[1] + H - 10, f[0] + (int) px + 20, f[1] + H - 6, Theme.accent());
            g.fill(f[0] + (int) bx - 2, f[1] + (int) by - 2, f[0] + (int) bx + 2, f[1] + (int) by + 2, 0xFFFFFFFF);
            if (over) center(g, "Game over – " + score + ". Click to play again", f[0] + W / 2, f[1] + H / 2 + 20, 0xFFFFFFFF);
            else if (!launched) center(g, "Click to launch", f[0] + W / 2, f[1] + H / 2 + 20, 0xFFB0B0B0);
        }

        @Override public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
            if (over) { reset(); return true; }
            if (!launched) { launched = true; vx = (R.nextFloat() - 0.5f) * 120; vy = -150; }
            return true;
        }
    }

    // ================================================================== Simon

    static final class Simon extends Arcade.Base {
        private final List<Integer> seq = new ArrayList<>();
        private int input = 0, showing = -1, lit = -1;
        private long showAt = 0, litUntil = 0;
        private boolean over;
        private static final int[] COL = {0xFF2BD67B, 0xFFFF5F73, 0xFFFFD84A, 0xFF55C8FF};
        private static final float[] PITCH = {0.8f, 1.0f, 1.2f, 1.5f};

        Simon(Screen p) { super("Simon", p); next(); }

        private void next() { seq.add(R.nextInt(4)); input = 0; showing = 0; showAt = now() + 700; }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
            super.extractBackground(g);
            int s = 60;
            int[] f = frame(g, 2 * s + 6, 2 * s + 20, "Round " + seq.size() + "  Best " + FunConfig.c.bestSimon);
            long n = now();
            if (showing >= 0 && n >= showAt) {
                if (showing < seq.size()) {
                    lit = seq.get(showing); litUntil = n + 420;
                    sound(SoundEvents.NOTE_BLOCK_HARP.value(), PITCH[lit]);
                    showing++; showAt = n + 600;
                } else showing = -1;
            }
            for (int i = 0; i < 4; i++) {
                int x = f[0] + (i % 2) * (s + 6), y = f[1] + (i / 2) * (s + 6);
                boolean on = lit == i && n < litUntil;
                int c = on ? COL[i] : (COL[i] & 0xFFFFFF) | 0x50000000;
                TrackerHud.rrect(g, x, y, x + s, y + s, c);
            }
            String t = over ? "Wrong! " + (seq.size() - 1) + " rounds. Click to retry" : showing >= 0 ? "Watch..." : "Your turn";
            center(g, t, f[0] + s + 3, f[1] + 2 * s + 10, over ? 0xFFFF5A6E : 0xFFB0B0B0);
        }

        @Override public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
            if (over) { seq.clear(); over = false; next(); return true; }
            if (showing >= 0) return true;
            int s = 60, x0 = (this.width - (2 * s + 6)) / 2, y0 = (this.height - (2 * s + 20)) / 2 + 8;
            int cx = (int) Math.floor((e.x() - x0) / (s + 6)), cyy = (int) Math.floor((e.y() - y0) / (s + 6));
            if (cx < 0 || cx > 1 || cyy < 0 || cyy > 1) return super.mouseClicked(e, dbl);
            int i = cyy * 2 + cx;
            lit = i; litUntil = now() + 250;
            sound(SoundEvents.NOTE_BLOCK_HARP.value(), PITCH[i]);
            if (seq.get(input) != i) {
                over = true;
                sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.5f);
                return true;
            }
            input++;
            if (input == seq.size()) {
                if (seq.size() > FunConfig.c.bestSimon) { FunConfig.c.bestSimon = seq.size(); FunConfig.save(); }
                next();
            }
            return true;
        }
    }

    // ================================================================== Hangman

    static final String[] WORDS = {"hyperion", "terminator", "necron", "livid", "sadan", "thorn", "bonzo", "scarf", "goldor", "storm",
            "maxor", "kuudra", "vampire", "enderman", "zealot", "dragon", "garden", "melon", "pumpkin", "cactus", "mushroom", "wheat",
            "carrot", "potato", "cocoa", "sugarcane", "netherwart", "bazaar", "auction", "dungeon", "slayer", "revenant", "tarantula",
            "sven", "voidgloom", "blaze", "mithril", "gemstone", "glacite", "jerry", "mayor", "diana", "derpy", "scorpius", "rift",
            "motes", "enigma", "wizard", "museum", "fairy", "booster", "cookie", "reforge", "enchant", "minion", "collection"};

    static final class Hangman extends Arcade.Base {
        private String word;
        private final Set<Character> tried = new HashSet<>();
        private int wrong;

        Hangman(Screen p) { super("Hangman", p); reset(); }

        private void reset() { word = WORDS[R.nextInt(WORDS.length)]; tried.clear(); wrong = 0; }

        private boolean won() { for (char c : word.toCharArray()) if (!tried.contains(c)) return false; return true; }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
            super.extractBackground(g);
            int W = 240, H = 130;
            int[] f = frame(g, W, H, FunConfig.c.hangmanWins + " wins");
            int bx = f[0] + 20, by = f[1] + 100, c = 0xFFD0D0D0;
            g.fill(bx, by, bx + 50, by + 2, c);
            g.fill(bx + 10, by - 80, bx + 12, by, c);
            g.fill(bx + 10, by - 80, bx + 45, by - 78, c);
            g.fill(bx + 44, by - 80, bx + 45, by - 70, c);
            int hx = bx + 44;
            if (wrong > 0) { g.fill(hx - 5, by - 70, hx + 6, by - 60, 0xFF2BA85B); }
            if (wrong > 1) g.fill(hx, by - 60, hx + 1, by - 40, c);
            if (wrong > 2) for (int i = 0; i < 8; i++) g.fill(hx - i, by - 55 + i / 2, hx - i + 1, by - 54 + i / 2, c);
            if (wrong > 3) for (int i = 0; i < 8; i++) g.fill(hx + i, by - 55 + i / 2, hx + i + 1, by - 54 + i / 2, c);
            if (wrong > 4) for (int i = 0; i < 9; i++) g.fill(hx - i, by - 40 + i, hx - i + 1, by - 39 + i, c);
            if (wrong > 5) for (int i = 0; i < 9; i++) g.fill(hx + i, by - 40 + i, hx + i + 1, by - 39 + i, c);
            StringBuilder sb = new StringBuilder();
            for (char ch : word.toCharArray()) sb.append(tried.contains(ch) || wrong >= 6 ? Character.toUpperCase(ch) : '_').append(' ');
            g.text(this.font, sb.toString(), f[0] + 90, f[1] + 30, 0xFFFFFFFF, false);
            StringBuilder t = new StringBuilder();
            for (char ch : tried) if (word.indexOf(ch) < 0) t.append(Character.toUpperCase(ch)).append(' ');
            g.text(this.font, "Wrong: " + t, f[0] + 90, f[1] + 50, 0xFFFF5A6E, false);
            String s = won() ? "You got it! Space = next word" : wrong >= 6 ? "Hanged! Space = next word" : "Type letters (SkyBlock words)";
            g.text(this.font, s, f[0] + 90, f[1] + 75, won() ? 0xFF2BD67B : 0xFF909090, false);
        }

        @Override public boolean keyPressed(KeyEvent e) {
            if ((won() || wrong >= 6) && e.key() == 32) { reset(); return true; }
            char c = letter(e);
            if (c == 0 || won() || wrong >= 6) return super.keyPressed(e);
            if (tried.add(c)) {
                if (word.indexOf(c) < 0) { wrong++; sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.7f); }
                else sound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.4f);
                if (won()) { FunConfig.c.hangmanWins++; FunConfig.save(); sound(SoundEvents.PLAYER_LEVELUP, 1.3f); }
            }
            return true;
        }
    }

    // ================================================================== Wordle

    static final String[] FIVE = {"melon", "sword", "magic", "mayor", "jerry", "storm", "thorn", "bonzo", "livid", "sadan", "blaze",
            "wheat", "cocoa", "stone", "pearl", "quest", "armor", "bones", "skull", "flame",
            "frost", "ender", "spawn", "craft", "plank", "glass", "drill", "gourd", "seeds", "pesty", "trade", "coins", 
            "ghost", "crypt", "giant", "witch", "mines", "lapis", "slime", "candy", "tiger", "shark", "golem", "derpy", "diana", "maxor"};

    static final class Wordle extends Arcade.Base {
        private String word;
        private final List<String> guesses = new ArrayList<>();
        private String cur = "";

        Wordle(Screen p) { super("Melordle", p); reset(); }

        private void reset() {
            do word = FIVE[R.nextInt(FIVE.length)]; while (word.length() != 5);
            guesses.clear(); cur = "";
        }

        private boolean won() { return !guesses.isEmpty() && guesses.get(guesses.size() - 1).equals(word); }
        private boolean over() { return won() || guesses.size() >= 6; }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
            super.extractBackground(g);
            int s = 20, gap = 3, W = 5 * s + 4 * gap;
            int[] f = frame(g, W, 6 * (s + gap) + 14, FunConfig.c.wordleWins + " wins");
            for (int r = 0; r < 6; r++) {
                String gs = r < guesses.size() ? guesses.get(r) : r == guesses.size() ? cur : "";
                for (int c = 0; c < 5; c++) {
                    int x = f[0] + c * (s + gap), y = f[1] + r * (s + gap);
                    int col = 0xFF1A2020;
                    if (r < guesses.size()) {
                        char ch = gs.charAt(c);
                        col = word.charAt(c) == ch ? 0xFF2BA85B : word.indexOf(ch) >= 0 ? 0xFFC0A030 : 0xFF3A3A3A;
                    }
                    g.fill(x, y, x + s, y + s, col);
                    if (c < gs.length()) center(g, String.valueOf(Character.toUpperCase(gs.charAt(c))), x + s / 2 + 1, y + 6, 0xFFFFFFFF);
                }
            }
            String t = won() ? "Solved! Space = new word" : over() ? "It was " + word.toUpperCase(Locale.ROOT) + ". Space = new word" : "Type a 5-letter word, Enter";
            center(g, t, f[0] + W / 2, f[1] + 6 * (s + gap) + 3, won() ? 0xFF2BD67B : 0xFF909090);
        }

        @Override public boolean keyPressed(KeyEvent e) {
            if (over()) { if (e.key() == 32) { reset(); return true; } return super.keyPressed(e); }
            if (e.key() == 259 && !cur.isEmpty()) { cur = cur.substring(0, cur.length() - 1); return true; }
            if ((e.key() == 257 || e.key() == 335) && cur.length() == 5) {
                guesses.add(cur); cur = "";
                if (won()) { FunConfig.c.wordleWins++; FunConfig.save(); sound(SoundEvents.PLAYER_LEVELUP, 1.3f); }
                else sound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.0f);
                return true;
            }
            char c = letter(e);
            if (c != 0 && cur.length() < 5) { cur += c; return true; }
            return super.keyPressed(e);
        }
    }

    // ================================================================== Number guess

    static final class Guess extends Arcade.Base {
        private int target, tries;
        private String cur = "", hint = "I'm thinking of a number from 1 to 100";
        private boolean done;

        Guess(Screen p) { super("Guess the number", p); reset(); }

        private void reset() { target = R.nextInt(100) + 1; tries = 0; cur = ""; done = false; hint = "I'm thinking of a number from 1 to 100"; }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
            super.extractBackground(g);
            int W = 220, H = 80;
            int[] f = frame(g, W, H, FunConfig.c.guessBest > 0 ? "Best " + FunConfig.c.guessBest + " tries" : null);
            center(g, hint, f[0] + W / 2, f[1] + 10, 0xFFE0E0E0);
            TrackerHud.rrect(g, f[0] + W / 2 - 30, f[1] + 30, f[0] + W / 2 + 30, f[1] + 46, 0xFF1A2020);
            center(g, cur + ((now() / 500) % 2 == 0 && !done ? "_" : ""), f[0] + W / 2, f[1] + 34, 0xFFFFFFFF);
            center(g, done ? "Space = play again" : "Type digits, Enter = guess (" + tries + " tries)", f[0] + W / 2, f[1] + 60, 0xFF909090);
        }

        @Override public boolean keyPressed(KeyEvent e) {
            int k = e.key();
            if (done) { if (k == 32) { reset(); return true; } return super.keyPressed(e); }
            if (k >= 48 && k <= 57 && cur.length() < 3) { cur += (char) k; return true; }
            if (k >= 320 && k <= 329 && cur.length() < 3) { cur += (char) ('0' + k - 320); return true; }
            if (k == 259 && !cur.isEmpty()) { cur = cur.substring(0, cur.length() - 1); return true; }
            if ((k == 257 || k == 335) && !cur.isEmpty()) {
                int v = Integer.parseInt(cur);
                tries++; cur = "";
                if (v == target) {
                    done = true; hint = v + " is right! " + tries + " tries";
                    sound(SoundEvents.PLAYER_LEVELUP, 1.3f);
                    if (FunConfig.c.guessBest == 0 || tries < FunConfig.c.guessBest) { FunConfig.c.guessBest = tries; FunConfig.save(); }
                } else { hint = v + " is too " + (v < target ? "low" : "high") + "!"; sound(SoundEvents.NOTE_BLOCK_HAT.value(), v < target ? 1.5f : 0.8f); }
                return true;
            }
            return super.keyPressed(e);
        }
    }

    // ================================================================== Typing test

    static final String[] SENTENCES = {"the quick brown fox jumps over the lazy melon", "farming melons in the garden is my favourite thing",
            "never trust a zealot that looks at you funny", "the rift is a strange place full of purple things",
            "jerry is back and he brought all his friends", "i found a fairy soul behind the waterfall",
            "the dark auction starts in five minutes", "my minions are working harder than i am",
            "one more dungeon run and then i go to bed", "pests ate all of my pumpkins again"};

    static final class Typing extends Arcade.Base {
        private String text, typed = "";
        private long start;
        private int errors;
        private boolean done;

        Typing(Screen p) { super("Typing test", p); reset(); }

        private void reset() { text = SENTENCES[R.nextInt(SENTENCES.length)]; typed = ""; start = 0; errors = 0; done = false; }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
            super.extractBackground(g);
            int W = Math.max(260, this.font.width(text) + 20), H = 80;
            int[] f = frame(g, W, H, FunConfig.c.bestWpm > 0 ? "Best " + FunConfig.c.bestWpm + " WPM" : null);
            int x = f[0] + 10;
            for (int i = 0; i < text.length(); i++) {
                String ch = String.valueOf(text.charAt(i));
                int col = i < typed.length() ? 0xFF2BD67B : i == typed.length() ? 0xFFFFFFFF : 0xFF707070;
                g.text(this.font, ch, x, f[1] + 20, col, false);
                if (i == typed.length() && (now() / 400) % 2 == 0) g.fill(x, f[1] + 30, x + Math.max(3, this.font.width(ch)), f[1] + 31, 0xFFFFFFFF);
                x += this.font.width(ch);
            }
            long ms = start == 0 ? 0 : (done ? finish : now()) - start;
            int wpm = ms < 1000 ? 0 : (int) (typed.length() / 5.0 / (ms / 60000.0));
            center(g, done ? wpm + " WPM, " + errors + " typos. Enter = again" : start == 0 ? "Start typing!" : wpm + " WPM", f[0] + W / 2, f[1] + 50, done ? 0xFF2BD67B : 0xFFB0B0B0);
        }

        private long finish;

        @Override public boolean keyPressed(KeyEvent e) {
            if (done) { if (e.key() == 257) { reset(); return true; } return super.keyPressed(e); }
            char c = e.key() == 32 ? ' ' : letter(e);
            if (c == 0) return super.keyPressed(e);
            if (start == 0) start = now();
            if (text.charAt(typed.length()) == c) {
                typed += c;
                sound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.8f);
                if (typed.length() == text.length()) {
                    done = true; finish = now();
                    int wpm = (int) (text.length() / 5.0 / ((finish - start) / 60000.0));
                    if (wpm > FunConfig.c.bestWpm) { FunConfig.c.bestWpm = wpm; FunConfig.save(); }
                    sound(SoundEvents.PLAYER_LEVELUP, 1.3f);
                }
            } else { errors++; sound(SoundEvents.NOTE_BLOCK_BASS.value(), 1.0f); }
            return true;
        }
    }

    // ================================================================== Connect Four

    static final class ConnectFour extends Arcade.Base {
        private int[][] b = new int[6][7];
        private int result = 0;

        ConnectFour(Screen p) { super("Connect Four", p); }

        private static int drop(int[][] b, int c, int who) {
            for (int r = 5; r >= 0; r--) if (b[r][c] == 0) { b[r][c] = who; return r; }
            return -1;
        }

        private static int win(int[][] b) {
            int[][] dirs = {{0, 1}, {1, 0}, {1, 1}, {1, -1}};
            for (int r = 0; r < 6; r++) for (int c = 0; c < 7; c++) {
                int w = b[r][c];
                if (w == 0) continue;
                for (int[] d : dirs) {
                    int k = 1;
                    while (k < 4) {
                        int rr = r + d[0] * k, cc = c + d[1] * k;
                        if (rr < 0 || rr >= 6 || cc < 0 || cc >= 7 || b[rr][cc] != w) break;
                        k++;
                    }
                    if (k == 4) return w;
                }
            }
            for (int c = 0; c < 7; c++) if (b[0][c] == 0) return 0;
            return 3;
        }

        private void cpu() {
            for (int who : new int[]{2, 1}) for (int c = 0; c < 7; c++) {
                int r = drop(b, c, who);
                if (r < 0) continue;
                boolean w = win(b) == who;
                b[r][c] = 0;
                if (w) { drop(b, c, 2); return; }
            }
            int[] pref = {3, 2, 4, 1, 5, 0, 6};
            for (int i = 0; i < 20; i++) {
                int c = R.nextInt(3) == 0 ? R.nextInt(7) : pref[R.nextInt(3)];
                if (b[0][c] == 0) { drop(b, c, 2); return; }
            }
            for (int c : pref) if (b[0][c] == 0) { drop(b, c, 2); return; }
        }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
            super.extractBackground(g);
            int s = 24;
            int[] f = frame(g, 7 * s, 6 * s + 14, FunConfig.c.c4Wins + " wins");
            g.fill(f[0], f[1], f[0] + 7 * s, f[1] + 6 * s, 0xFF203A80);
            int hc = (int) Math.floor((mx - f[0]) / (double) s);
            for (int r = 0; r < 6; r++) for (int c = 0; c < 7; c++) {
                int cx = f[0] + c * s + s / 2, cy = f[1] + r * s + s / 2;
                int col = b[r][c] == 1 ? 0xFFFFD84A : b[r][c] == 2 ? 0xFFFF5F73 : (c == hc && result == 0 ? 0xFF304A90 : 0xFF0C1020);
                for (int dy = -9; dy <= 9; dy++) {
                    int dx = (int) Math.round(Math.sqrt(81 - dy * dy));
                    g.fill(cx - dx, cy + dy, cx + dx, cy + dy + 1, col);
                }
            }
            String t = switch (result) { case 1 -> "You win! Click to play again"; case 2 -> "The melon wins! Click to play again"; case 3 -> "Draw! Click to play again"; default -> "You are yellow – click a column"; };
            center(g, t, f[0] + 7 * s / 2, f[1] + 6 * s + 4, result == 1 ? 0xFF2BD67B : 0xFFB0B0B0);
        }

        @Override public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
            if (result != 0) { b = new int[6][7]; result = 0; return true; }
            int s = 24, x0 = (this.width - 7 * s) / 2;
            int c = (int) Math.floor((e.x() - x0) / s);
            if (c < 0 || c > 6 || b[0][c] != 0) return super.mouseClicked(e, dbl);
            drop(b, c, 1);
            sound(de.example.riftkingextras.compat.Sounds.event("block.stone.place"), 1.4f);
            result = win(b);
            if (result == 0) { cpu(); result = win(b); }
            if (result == 1) { FunConfig.c.c4Wins++; FunConfig.save(); sound(SoundEvents.PLAYER_LEVELUP, 1.3f); }
            return true;
        }
    }

    // ================================================================== Lights Out

    static final class LightsOut extends Arcade.Base {
        private final boolean[][] on = new boolean[5][5];
        private int moves;

        LightsOut(Screen p) { super("Lights Out", p); reset(); }

        private void toggle(int x, int y) {
            int[][] d = {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int[] o : d) { int a = x + o[0], b = y + o[1]; if (a >= 0 && b >= 0 && a < 5 && b < 5) on[b][a] = !on[b][a]; }
        }

        private void reset() {
            for (boolean[] r : on) java.util.Arrays.fill(r, false);
            for (int i = 0; i < 12; i++) toggle(R.nextInt(5), R.nextInt(5));
            moves = 0;
        }

        private boolean solved() { for (boolean[] r : on) for (boolean b : r) if (b) return false; return true; }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
            super.extractBackground(g);
            int s = 28;
            int[] f = frame(g, 5 * s, 5 * s + 14, moves + " moves" + (FunConfig.c.lightsBest > 0 ? "  Best " + FunConfig.c.lightsBest : ""));
            for (int y = 0; y < 5; y++) for (int x = 0; x < 5; x++)
                TrackerHud.rrect(g, f[0] + x * s + 2, f[1] + y * s + 2, f[0] + (x + 1) * s - 2, f[1] + (y + 1) * s - 2, on[y][x] ? 0xFFFFD84A : 0xFF1A2020);
            center(g, solved() ? "All lights out! Click to play again" : "Turn every light off", f[0] + 5 * s / 2, f[1] + 5 * s + 4, solved() ? 0xFF2BD67B : 0xFF909090);
        }

        @Override public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
            if (solved()) { reset(); return true; }
            int s = 28, x0 = (this.width - 5 * s) / 2, y0 = (this.height - (5 * s + 14)) / 2 + 8;
            int x = (int) Math.floor((e.x() - x0) / s), y = (int) Math.floor((e.y() - y0) / s);
            if (x < 0 || y < 0 || x > 4 || y > 4) return super.mouseClicked(e, dbl);
            toggle(x, y); moves++;
            sound(SoundEvents.LEVER_CLICK, 1.2f);
            if (solved()) {
                sound(SoundEvents.PLAYER_LEVELUP, 1.3f);
                if (FunConfig.c.lightsBest == 0 || moves < FunConfig.c.lightsBest) { FunConfig.c.lightsBest = moves; FunConfig.save(); }
            }
            return true;
        }
    }

    // ================================================================== 15 puzzle

    static final class SlidePuzzle extends Arcade.Base {
        private final int[] t = new int[16];
        private int moves;

        SlidePuzzle(Screen p) { super("15 Puzzle", p); reset(); }

        private int blank() { for (int i = 0; i < 16; i++) if (t[i] == 0) return i; return 15; }

        private boolean slide(int i) {
            int b = blank();
            if (Math.abs(i % 4 - b % 4) + Math.abs(i / 4 - b / 4) != 1) return false;
            t[b] = t[i]; t[i] = 0;
            return true;
        }

        private void reset() {
            for (int i = 0; i < 15; i++) t[i] = i + 1;
            t[15] = 0;
            for (int k = 0; k < 400; k++) {
                int b = blank();
                int[] n = {b - 4, b + 4, b % 4 > 0 ? b - 1 : -1, b % 4 < 3 ? b + 1 : -1};
                int i = n[R.nextInt(4)];
                if (i >= 0 && i < 16) slide(i);
            }
            moves = 0;
        }

        private boolean solved() { for (int i = 0; i < 15; i++) if (t[i] != i + 1) return false; return true; }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
            super.extractBackground(g);
            int s = 34;
            int[] f = frame(g, 4 * s, 4 * s + 14, moves + " moves" + (FunConfig.c.puzzleBest > 0 ? "  Best " + FunConfig.c.puzzleBest : ""));
            for (int i = 0; i < 16; i++) {
                if (t[i] == 0) continue;
                int x = f[0] + (i % 4) * s, y = f[1] + (i / 4) * s;
                boolean right = t[i] == i + 1;
                TrackerHud.rrect(g, x + 2, y + 2, x + s - 2, y + s - 2, right ? 0xFF1F6A40 : 0xFF2C3A34);
                center(g, String.valueOf(t[i]), x + s / 2 + 1, y + s / 2 - 4, 0xFFFFFFFF);
            }
            center(g, solved() ? "Solved! Click to shuffle" : "Click a tile next to the gap", f[0] + 2 * s, f[1] + 4 * s + 4, solved() ? 0xFF2BD67B : 0xFF909090);
        }

        @Override public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
            if (solved()) { reset(); return true; }
            int s = 34, x0 = (this.width - 4 * s) / 2, y0 = (this.height - (4 * s + 14)) / 2 + 8;
            int x = (int) Math.floor((e.x() - x0) / s), y = (int) Math.floor((e.y() - y0) / s);
            if (x < 0 || y < 0 || x > 3 || y > 3) return super.mouseClicked(e, dbl);
            if (slide(y * 4 + x)) {
                moves++;
                sound(de.example.riftkingextras.compat.Sounds.event("block.wood.place"), 1.4f);
                if (solved()) {
                    sound(SoundEvents.PLAYER_LEVELUP, 1.3f);
                    if (FunConfig.c.puzzleBest == 0 || moves < FunConfig.c.puzzleBest) { FunConfig.c.puzzleBest = moves; FunConfig.save(); }
                }
            }
            return true;
        }
    }

    // ================================================================== Whack-a-Melon

    static final class Whack extends Arcade.Base {
        private final long[] until = new long[9];
        private final boolean[] rotten = new boolean[9];
        private long start = 0, nextPop = 0;
        private int score;

        Whack(Screen p) { super("Whack-a-Melon", p); }

        private boolean running() { return start > 0 && now() - start < 30000; }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
            super.extractBackground(g);
            int s = 44;
            long n = now();
            int left = start == 0 ? 30 : (int) Math.max(0, 30 - (n - start) / 1000);
            int[] f = frame(g, 3 * s, 3 * s + 14, "Score " + score + "  " + left + "s  Best " + FunConfig.c.bestWhack);
            if (running() && n >= nextPop) {
                int i = R.nextInt(9);
                until[i] = n + Math.max(450, 1100 - (n - start) / 40);
                rotten[i] = R.nextInt(5) == 0;
                nextPop = n + 350 + R.nextInt(400);
            }
            for (int i = 0; i < 9; i++) {
                int cx = f[0] + (i % 3) * s + s / 2, cy = f[1] + (i / 3) * s + s / 2;
                g.fill(cx - 16, cy + 8, cx + 16, cy + 14, 0xFF3A2A1A);
                if (n < until[i]) melon(g, cx, cy, 12, rotten[i]);
            }
            if (start > 0 && !running() && score > FunConfig.c.bestWhack) { FunConfig.c.bestWhack = score; FunConfig.save(); }
            center(g, start == 0 ? "Click to start – hit the melons, not the rotten ones!" : running() ? "" : "Time! " + score + " points. Click to play again",
                    f[0] + 3 * s / 2, f[1] + 3 * s + 4, 0xFFB0B0B0);
        }

        @Override public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
            if (!running()) { start = now(); score = 0; java.util.Arrays.fill(until, 0); return true; }
            int s = 44, x0 = (this.width - 3 * s) / 2, y0 = (this.height - (3 * s + 14)) / 2 + 8;
            int x = (int) Math.floor((e.x() - x0) / s), y = (int) Math.floor((e.y() - y0) / s);
            if (x < 0 || y < 0 || x > 2 || y > 2) return true;
            int i = y * 3 + x;
            if (now() < until[i]) {
                until[i] = 0;
                if (rotten[i]) { score = Math.max(0, score - 3); sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6f); }
                else { score++; sound(SoundEvents.SLIME_SQUISH_SMALL, 1.4f); }
            }
            return true;
        }
    }

    // ================================================================== Melon Runner

    static final class Runner extends Arcade.Base {
        private float y = 0, vy = 0, speed = 120, dist = 0;
        private final List<float[]> obs = new ArrayList<>(); // x, h
        private boolean started, over;
        private long last;

        Runner(Screen p) { super("Melon Runner", p); }

        private void jump() {
            if (over) { obs.clear(); dist = 0; speed = 120; over = false; started = true; return; }
            started = true;
            if (y == 0) { vy = 260; sound(SoundEvents.SLIME_JUMP_SMALL, 1.4f); }
        }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
            super.extractBackground(g);
            int W = 280, H = 110, ground = H - 20;
            int score = (int) (dist / 10);
            int[] f = frame(g, W, H, "Score " + score + "  Best " + FunConfig.c.bestRunner);
            long n = now();
            float dt = last == 0 ? 0 : Math.min(0.05f, (n - last) / 1000f);
            last = n;
            if (started && !over) {
                vy -= 800 * dt; y = Math.max(0, y + vy * dt); if (y == 0) vy = 0;
                speed += dt * 4; dist += speed * dt;
                if (obs.isEmpty() || obs.get(obs.size() - 1)[0] < W - 90 - R.nextInt(120)) obs.add(new float[]{W + 10, 10 + R.nextInt(14)});
                for (float[] o : obs) {
                    o[0] -= speed * dt;
                    if (o[0] < 48 && o[0] + 8 > 32 && y < o[1]) over = true;
                }
                obs.removeIf(o -> o[0] < -20);
                if (over) {
                    sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6f);
                    if (score > FunConfig.c.bestRunner) { FunConfig.c.bestRunner = score; FunConfig.save(); }
                }
            }
            g.fill(f[0], f[1] + ground, f[0] + W, f[1] + ground + 1, 0xFF909090);
            g.enableScissor(f[0], f[1], f[0] + W, f[1] + H);
            for (float[] o : obs) {
                int ox = f[0] + (int) o[0];
                g.fill(ox, f[1] + ground - (int) o[1], ox + 8, f[1] + ground, 0xFF3A8A30);
                g.fill(ox - 3, f[1] + ground - (int) o[1] + 4, ox, f[1] + ground - (int) o[1] + 7, 0xFF3A8A30);
            }
            g.disableScissor();
            melon(g, f[0] + 40, f[1] + ground - 8 - (int) y, 8, false);
            if (!started) center(g, "Space to jump", f[0] + W / 2, f[1] + 30, 0xFFE0E0E0);
            if (over) center(g, "Ouch! " + score + " – space to run again", f[0] + W / 2, f[1] + 30, 0xFFFFFFFF);
        }

        @Override public boolean keyPressed(KeyEvent e) { if (e.key() == 32 || e.key() == 265 || e.key() == 87) { jump(); return true; } return super.keyPressed(e); }

        @Override public boolean mouseClicked(MouseButtonEvent e, boolean dbl) { jump(); return true; }
    }

    // ================================================================== Quiz

    private record Q(String q, String right, String a, String b, String c) {}

    private static final Q[] QUESTIONS = {
            new Q("Which mayor brings the Mythological Ritual?", "Diana", "Derpy", "Paul", "Marina"),
            new Q("What do you spend in the Rift?", "Motes", "Bits", "Gems", "Copper"),
            new Q("Who is the boss of Dungeon Floor 7?", "Necron", "Sadan", "Livid", "Thorn"),
            new Q("Which slayer is the Enderman slayer?", "Voidgloom Seraph", "Sven Packmaster", "Inferno Demonlord", "Riftstalker Bloodfiend"),
            new Q("What currency do Garden visitors give?", "Copper", "Motes", "Bits", "North Stars"),
            new Q("How long is one SkyBlock day in real time?", "20 minutes", "10 minutes", "1 hour", "24 minutes"),
            new Q("Where do you find Fairy Souls?", "All over SkyBlock", "Only in the Hub", "Only in Dungeons", "In the Rift only"),
            new Q("Which item gives you Bits?", "Booster Cookie", "God Potion", "Kat Flower", "Fuming Potato Book"),
            new Q("What drops from Zealots that spawns a Dragon?", "Summoning Eye", "Ender Pearl", "Remnant of the Eye", "Dragon Fragment"),
            new Q("Who runs Jacob's Farming Contest?", "Jacob", "Anita", "Sam", "Elizabeth"),
            new Q("Which island is full of lava and Kuudra?", "Crimson Isle", "Spider's Den", "The End", "Dwarven Mines"),
            new Q("What do Dungeon puzzles NOT include?", "Fishing Race", "Three Weirdos", "Ice Path", "Boulder"),
            new Q("Which skill does a Fungi Cutter belong to?", "Farming", "Mining", "Foraging", "Fishing"),
            new Q("What does the Dark Auction sell?", "Rare items like Midas", "Only minions", "Pets only", "Enchanted Books only"),
            new Q("The Hyperion uses which ability?", "Wither Impact", "Instant Transmission", "Ragnarok", "Shadow Fury")};

    static final class Quiz extends Arcade.Base {
        private final List<Integer> order = new ArrayList<>();
        private int idx, score, picked = -1;
        private String[] opts;
        private long nextAt;

        Quiz(Screen p) { super("SkyBlock Quiz", p); reset(); }

        private void reset() {
            order.clear();
            for (int i = 0; i < QUESTIONS.length; i++) order.add(i);
            Collections.shuffle(order, R);
            idx = 0; score = 0; load();
        }

        private void load() {
            picked = -1;
            if (idx >= 10) return;
            Q q = QUESTIONS[order.get(idx)];
            List<String> l = new ArrayList<>(List.of(q.right(), q.a(), q.b(), q.c()));
            Collections.shuffle(l, R);
            opts = l.toArray(new String[0]);
        }

        @Override
        public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
            super.extractBackground(g);
            int W = 280, H = 140;
            int[] f = frame(g, W, H, (idx < 10 ? "Question " + (idx + 1) + "/10  " : "") + "Best " + FunConfig.c.quizBest + "/10");
            if (picked >= 0 && now() > nextAt) { idx++; load(); }
            if (idx >= 10) {
                center(g, "You got " + score + " of 10 right!", f[0] + W / 2, f[1] + 50, 0xFFFFFFFF);
                center(g, score >= 9 ? "SkyBlock professor!" : score >= 6 ? "Pretty good!" : "Time to play more SkyBlock :)", f[0] + W / 2, f[1] + 64, Theme.accent());
                center(g, "Click to play again", f[0] + W / 2, f[1] + 100, 0xFF909090);
                return;
            }
            Q q = QUESTIONS[order.get(idx)];
            center(g, q.q(), f[0] + W / 2, f[1] + 6, 0xFFFFFFFF);
            for (int i = 0; i < 4; i++) {
                int x = f[0] + (i % 2) * (W / 2 + 2), y = f[1] + 30 + (i / 2) * 50, w = W / 2 - 2;
                boolean hover = picked < 0 && in(mx, my, x, y, w, 44);
                int col = hover ? 0xFF243028 : 0xFF161C1C;
                if (picked >= 0) {
                    if (opts[i].equals(q.right())) col = 0xFF1F6A40;
                    else if (i == picked) col = 0xFF7A2030;
                }
                TrackerHud.rrect(g, x, y, x + w, y + 44, col);
                center(g, opts[i], x + w / 2, y + 18, 0xFFFFFFFF);
            }
        }

        @Override public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
            if (idx >= 10) { reset(); return true; }
            if (picked >= 0) return true;
            int W = 280, x0 = (this.width - W) / 2, y0 = (this.height - 140) / 2 + 8;
            for (int i = 0; i < 4; i++) {
                int x = x0 + (i % 2) * (W / 2 + 2), y = y0 + 30 + (i / 2) * 50;
                if (in(e.x(), e.y(), x, y, W / 2 - 2, 44)) {
                    picked = i; nextAt = now() + 1100;
                    if (opts[i].equals(QUESTIONS[order.get(idx)].right())) { score++; sound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.5f); }
                    else sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.7f);
                    if (idx == 9 && score > FunConfig.c.quizBest) { FunConfig.c.quizBest = score; FunConfig.save(); }
                    return true;
                }
            }
            return super.mouseClicked(e, dbl);
        }
    }
}
