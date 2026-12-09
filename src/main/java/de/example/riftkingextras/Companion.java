package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import org.joml.Matrix3x2fStack;

import java.util.Random;

/**
 * A little pixel companion that floats on the HUD and reacts to what happens: it celebrates rare drops, cheers on level
 * ups, gets scared when you are hit, is sad when you die, falls asleep when you are AFK and loves being petted (tap
 * sneak twice). Only you can see it.
 */
final class Companion {
    private Companion() {}

    enum Mood { IDLE, HAPPY, CELEBRATE, EXCITED, SCARED, SAD, SLEEP, DANCE }

    static final String[] SKINS = {"Rifty (ghost)", "Shroomy (mushroom)", "Gloop (slime)", "Slice (melon)", "Boo (white ghost)", "Mitzi (cat)", "Pip (penguin)"};
    private static final int BOX_W = 40, BOX_H = 46, P = 2; // logical size, one sprite pixel = 2 x 2
    private static final Random R = new Random();

    // ------------------------------------------------------------------ sprites (16 x 16)

    private record Skin(String[] rows, int body, int second, int light, int eyeLeft, int eyeRight, int eyeY, int mouthY, boolean hops) {}

    private static final Skin[] SKIN = {
            new Skin(new String[]{
                    "......####......",
                    "....########....",
                    "...##########...",
                    "..############..",
                    "..#d##########..",
                    ".#dd###########.",
                    ".##############.",
                    ".##############.",
                    ".##############.",
                    ".##############.",
                    ".##############.",
                    ".##############.",
                    ".##############.",
                    ".##############.",
                    ".###..####..###.",
                    ".##....##....##."}, 0xFFB98CFF, 0xFFB98CFF, 0xFFE6D6FF, 5, 9, 6, 10, false),
            new Skin(new String[]{
                    "................",
                    ".....######.....",
                    "...##########...",
                    "..####dd######..",
                    ".#####dd###dd##.",
                    ".###########dd#.",
                    "################",
                    "#dd#############",
                    ".##############.",
                    "....ssssssss....",
                    "...ssssssssss...",
                    "...ssssssssss...",
                    "...ssssssssss...",
                    "...ssssssssss...",
                    "...ssssssssss...",
                    "....ssssssss...."}, 0xFFD94660, 0xFFF3E3C3, 0xFFFFF4F0, 5, 9, 10, 13, false),
            new Skin(new String[]{
                    "................",
                    "................",
                    "................",
                    "..############..",
                    ".##############.",
                    ".#dd###########.",
                    ".#d############.",
                    ".##############.",
                    ".##############.",
                    ".##############.",
                    ".##############.",
                    ".##############.",
                    ".##############.",
                    "..############..",
                    "................",
                    "................"}, 0xFF7EDB6A, 0xFF7EDB6A, 0xFFD8FFD0, 4, 10, 7, 11, true),
            // a melon slice: green rind, pink inside
            new Skin(new String[]{
                    "................",
                    "................",
                    "................",
                    "................",
                    "ssssssssssssssss",
                    ".ssssssssssssss.",
                    ".ssssssssssssss.",
                    "..ssssssssssss..",
                    "..ssssssssssss..",
                    "...ssssssssss...",
                    "...##########...",
                    "....########....",
                    ".....######.....",
                    "................",
                    "................",
                    "................"}, 0xFF2BA85B, 0xFFFF6B7E, 0xFFFFB0BC, 5, 10, 6, 8, true),
            // a little ghost
            new Skin(new String[]{
                    ".....######.....",
                    "...##########...",
                    "..############..",
                    "..#dd#########..",
                    ".##dd##########.",
                    ".##############.",
                    ".##############.",
                    ".##############.",
                    ".##############.",
                    ".##############.",
                    ".##############.",
                    ".##############.",
                    ".##############.",
                    ".##.###..###.##.",
                    ".#...##..##...#.",
                    "................"}, 0xFFE8EEF4, 0xFFE8EEF4, 0xFFFFFFFF, 5, 9, 6, 10, false),
            // a cat
            new Skin(new String[]{
                    "..#..........#..",
                    ".###........###.",
                    ".####......####.",
                    ".##############.",
                    "################",
                    "################",
                    "################",
                    "################",
                    "#######ss#######",
                    ".#####ssss#####.",
                    ".####ssssss####.",
                    ".####ssssss####.",
                    ".####ssssss####.",
                    ".##############.",
                    ".###..####..###.",
                    ".##....##....##."}, 0xFFF0A040, 0xFFFFF0E0, 0xFFFFC0C0, 5, 10, 5, 8, false),
            // a penguin
            new Skin(new String[]{
                    "....########....",
                    "...##########...",
                    "..############..",
                    "..###ssssss###..",
                    ".###ssssssss###.",
                    ".###ssssssss###.",
                    ".###ssssssss###.",
                    "####sssddsss####",
                    "####ssssssss####",
                    "####ssssssss####",
                    ".###ssssssss###.",
                    ".###ssssssss###.",
                    "..##ssssssss##..",
                    "..###ssssss###..",
                    "...dddd..dddd...",
                    "................"}, 0xFF283040, 0xFFF0F0F0, 0xFFFFA020, 5, 10, 5, 9, true),
    };

    private static final int[][][] COLORS = new int[SKIN.length][][];

    static {
        for (int k = 0; k < SKIN.length; k++) COLORS[k] = build(SKIN[k]);
    }

    /** Pixel colors of a skin with a darker outline and a slightly darker bottom. */
    private static int[][] build(Skin s) {
        int[][] c = new int[16][16];
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                char ch = s.rows()[y].charAt(x);
                if (ch == '.') continue;
                int col = ch == 's' ? s.second() : ch == 'd' ? s.light() : s.body();
                boolean edge = empty(s, x - 1, y) || empty(s, x + 1, y) || empty(s, x, y - 1) || empty(s, x, y + 1);
                if (edge) col = shade(col, 0.55f);
                else if (y >= 11 && ch != 'd') col = shade(col, 0.88f);
                c[y][x] = col;
            }
        }
        return c;
    }

    private static boolean empty(Skin s, int x, int y) {
        return x < 0 || y < 0 || x > 15 || y > 15 || s.rows()[y].charAt(x) == '.';
    }

    private static int shade(int argb, float k) {
        int r = (int) (((argb >> 16) & 255) * k), g = (int) (((argb >> 8) & 255) * k), b = (int) ((argb & 255) * k);
        return (argb & 0xFF000000) | r << 16 | g << 8 | b;
    }

    // ------------------------------------------------------------------ state

    private static Mood mood = Mood.IDLE;
    private static long moodStart = 0, moodUntil = 0;
    private static String bubble = null;
    private static long bubbleStart = 0, bubbleUntil = 0;
    private static long lastActive = System.currentTimeMillis(), nextChatter = System.currentTimeMillis() + 90_000;
    private static long lastSneakTap = 0, lastScared = 0, nextBlink = 0;
    private static boolean wasSneaking = false;
    private static double lastX, lastY, lastZ;
    private static float lastYaw, lastPitch, look = 0;
    private static int lastHurt = 0;

    private static final String[] IDLE_LINES = {"Nice weather in here, huh?", "I believe in you!", "Is that a mushroom? I love mushrooms.",
            "Don't forget to drink water!", "We make a great team.", "*hums a little song*", "Are we rich yet?",
            "Boo! ...did I scare you?", "I counted your blocks. Lots.", "Five more minutes?", "You're doing great!",
            "I wonder what's in the Rift today...", "*wiggles*"};
    private static final String[] PET_LINES = {"Hehe, that tickles!", "Pats received!", "I like you too!", "More pats please!", "*happy wiggle*"};
    private static final String[] SCARED_LINES = {"Eek!", "Careful!!", "Ouch!", "Run!!", "Hey, leave us alone!"};
    private static final String[] SAD_LINES = {"Nooo... you'll be back!", "That was not your fault.", "*sniff* ...again?", "We'll get them next time."};
    private static final String[] WAKE_LINES = {"Huh? I'm awake! I'm awake!", "Oh, you're back!", "*yawn* Hi again!"};
    private static final String[] LEVEL_LINES = {"LEVEL UP! You're amazing!", "Look at you go!", "Bigger numbers! Yay!"};
    private static final String[] CATCH_LINES = {"Nice catch!", "Fishy!", "Ooh, what is it?"};
    private static final String[] DROP_LINES = {"WOAH! %s!", "No way! %s!", "RICH! %s!", "%s?! Let's gooo!"};

    private static String pick(String[] lines) {
        return lines[R.nextInt(lines.length)];
    }

    private static void set(Mood m, long ms, String text) {
        long now = System.currentTimeMillis();
        mood = m;
        moodStart = now;
        moodUntil = ms > 0 ? now + ms : 0;
        if (text != null) say(text);
    }

    static void say(String text) {
        long now = System.currentTimeMillis();
        bubble = text;
        bubbleStart = now;
        bubbleUntil = now + 2500 + text.length() * 70L;
    }

    /** Celebrates something (an achievement): jumps with stars and says the text. */
    static void cheer(String text) {
        if (!MiscConfig.petEnabled) return;
        set(Mood.CELEBRATE, 5000, text);
    }

    /** Pets the companion (double-tap sneak or the button in the settings). */
    static void pet() {
        set(Mood.HAPPY, 3500, pick(PET_LINES));
        lastActive = System.currentTimeMillis();
    }

    static Mood mood() { return mood; }

    private static final String[] JOKES = {"Why did the Enderman stay home? It couldn't find its way past the Watcher!",
            "I asked a Zealot for directions. It just teleported away.", "My favourite crop? Melons. Obviously.",
            "What do you call a lazy Pest? A garden visitor.", "I tried fishing once. The fish caught me.",
            "Why are Hypixel coins so heavy? Because of all the inflation!", "Knock knock. Who's there? A Jerry. Again.",
            "I'm not short, I'm pixel-efficient.", "Mort says hi. Mort always says hi.", "The Rift is just a fancy word for 'time out'."};
    private static final String[] FEED_LINES = {"Yum! Melon!", "*munch munch*", "Delicious!", "More please!", "Best snack ever!"};
    private static final String[] DANCE_LINES = {"Let's dance!", "*boogies*", "Watch these moves!", "Party time!"};

    /** /mc pet <emote> */
    static String emote(String what) {
        if (!MiscConfig.petEnabled) return "Your companion is off. Turn it on in the settings first.";
        lastActive = System.currentTimeMillis();
        switch (what) {
            case "dance" -> set(Mood.DANCE, 6000, pick(DANCE_LINES));
            case "joke" -> set(Mood.HAPPY, 4000, pick(JOKES));
            case "feed" -> {
                set(Mood.HAPPY, 3000, pick(FEED_LINES));
                Achievements.count(a -> a.petFed++);
            }
            case "pat", "pet" -> pet();
            case "sleep" -> set(Mood.SLEEP, 0, "Good night... Zzz");
            case "wake" -> set(Mood.EXCITED, 2000, pick(WAKE_LINES));
            case "party" -> {
                set(Mood.CELEBRATE, 5000, "PARTY!!");
                Extras.confetti();
            }
            default -> {
                return "Emotes: dance, joke, feed, pat, sleep, wake, party";
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ reactions

    static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (!MiscConfig.petEnabled || p == null) return;
        long now = System.currentTimeMillis();

        double dx = p.getX() - lastX, dy = p.getY() - lastY, dz = p.getZ() - lastZ;
        float dyaw = net.minecraft.util.Mth.wrapDegrees(p.getYRot() - lastYaw), dpitch = p.getXRot() - lastPitch;
        boolean moved = dx * dx + dy * dy + dz * dz > 0.0004 || Math.abs(dyaw) > 0.5f || Math.abs(dpitch) > 0.5f;
        lastX = p.getX(); lastY = p.getY(); lastZ = p.getZ(); lastYaw = p.getYRot(); lastPitch = p.getXRot();
        look += (Math.max(-1f, Math.min(1f, dyaw / 6f)) - look) * 0.35f; // the eyes follow your turns

        if (moved || mc.gui.screen() != null) {
            if (mood == Mood.SLEEP) set(Mood.HAPPY, 2000, pick(WAKE_LINES));
            lastActive = now;
        }
        if (mood == Mood.IDLE && now - lastActive > 45_000) set(Mood.SLEEP, 0, "Zzz...");

        // hit: hurtTime jumps up
        int hurt = p.hurtTime;
        if (hurt > lastHurt && hurt >= 8 && mood != Mood.SAD && now - lastScared > 1200) {
            boolean talk = now - lastScared > 10_000 && R.nextInt(3) == 0;
            lastScared = now;
            set(Mood.SCARED, 1400, talk ? pick(SCARED_LINES) : null);
        }
        lastHurt = hurt;

        // petting: tap sneak twice quickly
        boolean sneak = p.isShiftKeyDown();
        if (sneak && !wasSneaking) {
            if (now - lastSneakTap < 350) {
                pet();
                lastSneakTap = 0;
            } else {
                lastSneakTap = now;
            }
        }
        wasSneaking = sneak;

        if (moodUntil > 0 && now > moodUntil) {
            mood = Mood.IDLE;
            moodUntil = 0;
        }
        if (now > nextChatter) {
            nextChatter = now + 150_000 + R.nextInt(210_000);
            if (mood == Mood.IDLE) say(pick(IDLE_LINES));
        }
    }

    static void onChat(String raw) {
        if (!MiscConfig.petEnabled || raw == null) return;
        String t = raw.replaceAll("§.", "").trim();
        if (t.startsWith("RARE DROP!") || t.startsWith("VERY RARE DROP!") || t.startsWith("CRAZY RARE DROP!")
                || t.startsWith("INSANE DROP!") || t.startsWith("PET DROP!") || t.startsWith("RNG DROP!")) {
            String item = t.substring(t.indexOf('!') + 1).trim();
            int cut = item.indexOf(" (");
            if (cut > 0) item = item.substring(0, cut);
            if (item.length() > 22) item = item.substring(0, 21) + ".";
            set(Mood.CELEBRATE, 6000, String.format(pick(DROP_LINES), item.isEmpty() ? "A drop" : item));
        } else if (t.startsWith("☠ You") || t.startsWith("☠  You")) {
            set(Mood.SAD, 7000, pick(SAD_LINES));
        } else if (t.contains("SKILL LEVEL UP") || t.contains("LEVEL UP!") && t.contains("SkyBlock")) {
            set(Mood.EXCITED, 4500, pick(LEVEL_LINES));
        } else if (t.startsWith("GOOD CATCH!") || t.startsWith("GREAT CATCH!") || t.startsWith("OUTSTANDING CATCH!")) {
            set(Mood.HAPPY, 3000, pick(CATCH_LINES));
        }
    }

    // ------------------------------------------------------------------ drawing

    static int scaledWidth() { return (int) Math.ceil(BOX_W * MiscConfig.petScale); }
    static int scaledHeight() { return (int) Math.ceil(BOX_H * MiscConfig.petScale); }

    static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (!MiscConfig.petEnabled || mc.player == null) return;
        if (HudEditScreen.previewing(mc, HudKind.PET)) return;
        int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();
        draw(g, HudKind.PET.clampX(sw, MiscConfig.petX), HudKind.PET.clampY(sh, MiscConfig.petY));
    }

    static void draw(GuiGraphicsExtractor g, int x, int y) {
        Minecraft mc = Minecraft.getInstance();
        int sw = mc.getWindow().getGuiScaledWidth();
        boolean rightSide = x + scaledWidth() / 2 > sw / 2;
        boolean bubbleBelow = y < 22;
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(MiscConfig.petScale, MiscConfig.petScale);
        try {
            drawContent(g, mc.font, rightSide, bubbleBelow);
        } finally {
            pose.popMatrix();
        }
    }

    private static void drawContent(GuiGraphicsExtractor g, Font font, boolean rightSide, boolean bubbleBelow) {
        long now = System.currentTimeMillis();
        double t = now / 1000.0, since = (now - moodStart) / 1000.0;
        int skinIndex = Math.max(0, Math.min(SKIN.length - 1, MiscConfig.petSkin));
        Skin skin = SKIN[skinIndex];

        // motion
        double bob = Math.sin(t * 2.2) * 2;
        double jump = 0;
        int shake = 0;
        switch (mood) {
            case CELEBRATE -> jump = Math.abs(Math.sin(t * 9)) * 7;
            case DANCE -> {
                jump = Math.abs(Math.sin(t * 8)) * 3;
                shake = (int) Math.round(Math.sin(t * 4) * 4);
            }
            case EXCITED -> jump = Math.abs(Math.sin(t * 7)) * 4;
            case HAPPY -> jump = Math.abs(Math.sin(t * 6)) * 2;
            case SCARED -> shake = (int) Math.round(Math.sin(t * 60) * 1.5);
            case SAD -> bob = 2 + Math.sin(t * 1.2);
            case SLEEP -> bob = Math.sin(t * 1.1) * 1.2 + 1;
            default -> {
                if (skin.hops()) jump = Math.max(0, Math.sin(t * 2.6)) * 3;
            }
        }
        int sx = 4 + shake, sy = (int) Math.round(10 + bob - jump);

        // shadow: smaller while in the air
        int sh = (int) Math.round(9 - jump * 0.6);
        g.fill(20 - sh, 43, 20 + sh, 45, 0x38000000);

        // body: runs of equal color per row
        int[][] c = COLORS[skinIndex];
        for (int row = 0; row < 16; row++) {
            int col = 0;
            while (col < 16) {
                int color = c[row][col];
                int end = col + 1;
                while (end < 16 && c[row][end] == color) end++;
                if (color != 0) g.fill(sx + col * P, sy + row * P, sx + end * P, sy + (row + 1) * P, color);
                col = end;
            }
        }
        drawFace(g, skin, sx, sy, now);
        drawEffects(g, font, sx, sy, t, since);
        drawBubble(g, font, now, rightSide, bubbleBelow);
    }

    private static void px(GuiGraphicsExtractor g, int sx, int sy, int x, int y, int color) {
        g.fill(sx + x * P, sy + y * P, sx + (x + 1) * P, sy + (y + 1) * P, color);
    }

    private static void drawFace(GuiGraphicsExtractor g, Skin s, int sx, int sy, long now) {
        int dark = 0xFF1A1024, white = 0xFFFFFFFF, pink = 0xFFFF8FB8;
        int shift = Math.round(look);
        int ey = s.eyeY(), my = s.mouthY();
        if (now > nextBlink + 150) nextBlink = now + 2500 + R.nextInt(3500);
        boolean blinking = now >= nextBlink && now < nextBlink + 150;
        for (int side = 0; side < 2; side++) {
            int ex = (side == 0 ? s.eyeLeft() : s.eyeRight()) + shift;
            switch (mood) {
                case HAPPY, CELEBRATE, DANCE -> { // ^ ^
                    int cx = side == 0 ? ex - 1 : ex;
                    px(g, sx, sy, cx, ey + 1, dark);
                    px(g, sx, sy, cx + 1, ey, dark);
                    px(g, sx, sy, cx + 2, ey + 1, dark);
                }
                case SLEEP -> {
                    px(g, sx, sy, ex, ey + 1, dark);
                    px(g, sx, sy, ex + 1, ey + 1, dark);
                }
                case SAD -> {
                    px(g, sx, sy, ex, ey + 1, dark);
                    px(g, sx, sy, ex + 1, ey + 1, dark);
                    if (side == 0) { // a tear that runs down
                        int drop = (int) ((now / 160) % 4);
                        px(g, sx, sy, ex, ey + 2 + drop, 0xFF6FB8FF);
                    }
                }
                case SCARED -> {
                    for (int dy = 0; dy < 2; dy++) for (int dx = 0; dx < 2; dx++) px(g, sx, sy, ex + dx, ey + dy, white);
                    px(g, sx, sy, ex + (side == 0 ? 1 : 0), ey + 1, dark);
                }
                default -> {
                    if (blinking) {
                        px(g, sx, sy, ex, ey + 1, dark);
                        px(g, sx, sy, ex + 1, ey + 1, dark);
                    } else {
                        for (int dy = 0; dy < 2; dy++) for (int dx = 0; dx < 2; dx++) px(g, sx, sy, ex + dx, ey + dy, dark);
                        px(g, sx, sy, ex + (look >= 0 ? 1 : 0), ey, white);
                    }
                }
            }
        }
        if (mood == Mood.HAPPY || mood == Mood.CELEBRATE || mood == Mood.EXCITED) { // blush
            px(g, sx, sy, s.eyeLeft() - 1, ey + 2, pink);
            px(g, sx, sy, s.eyeRight() + 2, ey + 2, pink);
        }
        switch (mood) {
            case HAPPY, CELEBRATE, EXCITED, DANCE -> {
                for (int x = 6; x <= 9; x++) px(g, sx, sy, x, my, dark);
                px(g, sx, sy, 7, my + 1, 0xFFE05080);
                px(g, sx, sy, 8, my + 1, 0xFFE05080);
            }
            case SCARED -> {
                for (int dy = 0; dy < 2; dy++) for (int dx = 7; dx <= 8; dx++) px(g, sx, sy, dx, my + dy, dark);
                px(g, sx, sy, s.eyeRight() + 3, ey - 1, 0xFF8FD0FF); // sweat drop
            }
            case SAD -> {
                px(g, sx, sy, 6, my + 1, dark);
                px(g, sx, sy, 7, my, dark);
                px(g, sx, sy, 8, my, dark);
                px(g, sx, sy, 9, my + 1, dark);
            }
            case SLEEP -> {
                px(g, sx, sy, 7, my, dark);
                px(g, sx, sy, 8, my, dark);
            }
            default -> {
                px(g, sx, sy, 6, my, dark);
                px(g, sx, sy, 7, my + 1, dark);
                px(g, sx, sy, 8, my + 1, dark);
                px(g, sx, sy, 9, my, dark);
            }
        }
    }

    private static void drawEffects(GuiGraphicsExtractor g, Font font, int sx, int sy, double t, double since) {
        int cx = sx + 16, cy = sy + 16;
        switch (mood) {
            case HAPPY -> {
                for (int i = 0; i < 3; i++) {
                    double k = (since * 0.9 + i * 0.33) % 1.0;
                    int a = (int) (255 * (1 - k));
                    g.text(font, "❤", sx + 2 + i * 11, (int) (sy + 4 - k * 18), (a << 24) | 0xFF6FA8, false);
                }
            }
            case CELEBRATE -> {
                for (int i = 0; i < 6; i++) {
                    double ang = t * 3 + i * Math.PI / 3;
                    int x = (int) (cx + Math.cos(ang) * 20) - 3, y = (int) (cy + Math.sin(ang) * 14) - 4;
                    g.text(font, "✦", x, y, i % 2 == 0 ? 0xFFFFD84A : 0xFFFF8AE0, false);
                }
            }
            case DANCE -> {
                for (int i = 0; i < 3; i++) {
                    double k = (since * 0.7 + i * 0.33) % 1.0;
                    int a = (int) (255 * (1 - k));
                    int x = (int) (cx + Math.sin(t * 3 + i * 2) * 18) - 3;
                    g.text(font, i % 2 == 0 ? "♪" : "♫", x, (int) (sy + 6 - k * 22), (a << 24) | (i == 1 ? 0x7CF0B0 : 0xFFD84A), false);
                }
            }
            case EXCITED -> g.text(font, "!", cx - 1 + (int) Math.round(Math.sin(t * 20)), sy - 9, 0xFFFFD84A, false);
            case SLEEP -> {
                for (int i = 0; i < 2; i++) {
                    double k = (t * 0.45 + i * 0.5) % 1.0;
                    int a = (int) (255 * Math.min(1, (1 - k) * 1.5));
                    g.text(font, i == 0 ? "z" : "Z", (int) (sx + 28 + k * 6), (int) (sy + 2 - k * 14), (a << 24) | 0xD9C8FF, false);
                }
            }
            default -> {
            }
        }
    }

    private static void drawBubble(GuiGraphicsExtractor g, Font font, long now, boolean rightSide, boolean below) {
        if (bubble == null || now > bubbleUntil || !MiscConfig.petBubbles) return;
        int chars = (int) Math.min(bubble.length(), (now - bubbleStart) / 30 + 1); // typed out
        String shown = bubble.substring(0, chars);
        int w = font.width(bubble) + 10, h = 14;
        int bx = rightSide ? BOX_W - w : 0;
        int by = below ? BOX_H + 3 : -h - 3;
        float fade = Math.min(1f, (bubbleUntil - now) / 300f);
        int a = (int) (0xEE * fade);
        TrackerHud.rrect(g, bx, by, bx + w, by + h, (a << 24) | 0x1A1028);
        TrackerHud.border(g, bx, by, bx + w, by + h, ((int) (0xFF * fade) << 24) | 0x8A4FD8);
        int tail = rightSide ? BOX_W - 14 : 14; // little tail toward the companion
        if (below) g.fill(tail, by - 2, tail + 3, by, (a << 24) | 0x8A4FD8);
        else g.fill(tail, by + h, tail + 3, by + h + 2, (a << 24) | 0x8A4FD8);
        if (fade > 0.1f) g.text(font, shown, bx + 5, by + 3, ((int) (0xFF * fade) << 24) | 0xF0E6FF, false);
    }
}
