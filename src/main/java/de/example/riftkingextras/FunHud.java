package de.example.riftkingextras;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;

import java.time.LocalTime;
import java.util.ArrayDeque;
import java.util.Deque;

/** Screen filters, cinematic bars, an analog clock, keystrokes with CPS, a speedometer and a compass bar. */
public final class FunHud {
    private FunHud() {}

    static final String[] FILTERS = {"Off", "Warm", "Cool", "Sepia", "Night", "Retro green", "Candy", "Noir", "Vaporwave", "Sunset", "Underwater", "Golden hour", "Arctic", "Blood moon", "Matrix"};
    static final String[] CORNERS = {"Top left", "Top right", "Bottom left", "Bottom right"};
    static final String[] BARS = {"Off", "Thin", "Cinema", "Only in F5"};

    // ------------------------------------------------------------------ filter + bars (drawn first, under the HUD)

    static void renderBack(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        int w = g.guiWidth(), h = g.guiHeight();
        int f = FunConfig.c.screenFilter;
        if (f > 0) {
            int col = switch (f) {
                case 1 -> 0x28FF9A3C;
                case 2 -> 0x2840A0FF;
                case 3 -> 0x40A07840;
                case 4 -> 0x55000820;
                case 5 -> 0x3850B040;
                case 6 -> 0x26FF70C8;
                case 7 -> 0x60303030;
                case 8 -> 0x30C060FF;
                case 9 -> 0x30FF7040;
                case 10 -> 0x402060A0;
                case 11 -> 0x30FFB040;
                case 12 -> 0x30C0F0FF;
                case 13 -> 0x40A00010;
                default -> 0x3020C040;
            };
            g.fill(0, 0, w, h, col);
        }
        int bars = FunConfig.c.letterbox;
        boolean show = bars == 1 || bars == 2 || bars == 3 && !mc.options.getCameraType().isFirstPerson();
        barK += ((show ? 1 : 0) - barK) * 0.15f;
        if (barK > 0.01f) {
            int bh = (int) ((bars == 1 ? h * 0.06f : h * 0.11f) * barK);
            g.fill(0, 0, w, bh, 0xFF000000);
            g.fill(0, h - bh, w, h, 0xFF000000);
        }
    }

    private static float barK = 0;

    // ------------------------------------------------------------------ small HUDs

    static int[] corner(GuiGraphicsExtractor g, int corner, int bw, int bh, int slot) {
        int w = g.guiWidth(), h = g.guiHeight(), m = 4;
        int x = corner % 2 == 0 ? m : w - bw - m;
        int y = corner < 2 ? m + slot : h - bh - m - slot;
        return new int[]{x, y};
    }

    static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        int[] used = new int[4];
        if (FunConfig.c.clock) used[FunConfig.c.clockCorner] += clock(g, mc.font, used[FunConfig.c.clockCorner]) + 4;
        if (FunConfig.c.keystrokes) used[FunConfig.c.keysCorner] += keys(g, mc, used[FunConfig.c.keysCorner]) + 4;
        if (FunConfig.c.speedometer) used[FunConfig.c.speedCorner] += speed(g, mc, used[FunConfig.c.speedCorner]) + 4;
        if (FunConfig.c.compass) compass(g, mc);
        Utilities.render(g, mc, used);
        try {
            QolPack.render(g, mc, used);
        } catch (RuntimeException ignored) {
        }
        try {
            SkyTimers.render(g, mc, used);
            DungeonSplits.render(g, mc, used);
            KuudraSplits.render(g, mc, used);
            CoinGraph.render(g, mc, used);
        } catch (RuntimeException ignored) {
        }
        MoreFun.render(g, mc, used);
        Toolbox.render(g, mc);
    }

    private static int panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        TrackerHud.rrect(g, x, y, x + w, y + h, 0xB0101418);
        TrackerHud.border(g, x, y, x + w, y + h, (Theme.accent() & 0xFFFFFF) | 0x90000000);
        return h;
    }

    private static int clock(GuiGraphicsExtractor g, Font font, int slot) {
        int r = 16, w = 40, h = FunConfig.c.clockDigital ? 50 : 40;
        int[] p = corner(g, FunConfig.c.clockCorner, w, h, slot);
        panel(g, p[0], p[1], w, h);
        int cx = p[0] + w / 2, cy = p[1] + 20;
        for (int dy = -r; dy <= r; dy++) {
            int dx = (int) Math.round(Math.sqrt(r * r - dy * dy));
            int inner = (int) Math.round(Math.sqrt(Math.max(0, (r - 1) * (r - 1) - dy * dy)));
            g.fill(cx - dx, cy + dy, cx - inner, cy + dy + 1, 0xFFD0D0D0);
            g.fill(cx + inner, cy + dy, cx + dx, cy + dy + 1, 0xFFD0D0D0);
        }
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            int tx = cx + (int) Math.round(Math.sin(a) * (r - 3)), ty = cy - (int) Math.round(Math.cos(a) * (r - 3));
            g.fill(tx, ty, tx + 1, ty + 1, i % 3 == 0 ? Theme.accent() : 0xFF909090);
        }
        LocalTime t = LocalTime.now();
        double sec = t.getSecond() + t.getNano() / 1e9, min = t.getMinute() + sec / 60, hr = t.getHour() % 12 + min / 60;
        hand(g, cx, cy, hr / 12 * Math.PI * 2, r - 8, 0xFFFFFFFF);
        hand(g, cx, cy, min / 60 * Math.PI * 2, r - 4, 0xFFFFFFFF);
        hand(g, cx, cy, sec / 60 * Math.PI * 2, r - 3, Theme.accent());
        g.fill(cx, cy, cx + 1, cy + 1, 0xFFFF5050);
        if (FunConfig.c.clockDigital) {
            String s = String.format("%02d:%02d", t.getHour(), t.getMinute());
            g.text(font, s, cx - font.width(s) / 2 + 1, p[1] + 39, 0xFFE0E0E0, false);
        }
        return h;
    }

    private static void hand(GuiGraphicsExtractor g, int cx, int cy, double a, int len, int c) {
        for (int i = 0; i <= len; i++) {
            int x = cx + (int) Math.round(Math.sin(a) * i), y = cy - (int) Math.round(Math.cos(a) * i);
            g.fill(x, y, x + 1, y + 1, c);
        }
    }

    // keystrokes + clicks per second
    private static final Deque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();
    private static boolean wasL, wasR;

    private static int keys(GuiGraphicsExtractor g, Minecraft mc, int slot) {
        long now = System.currentTimeMillis();
        boolean l = mc.options.keyAttack.isDown(), r = mc.options.keyUse.isDown();
        if (l && !wasL) LEFT.add(now);
        if (r && !wasR) RIGHT.add(now);
        wasL = l;
        wasR = r;
        while (!LEFT.isEmpty() && now - LEFT.peekFirst() > 1000) LEFT.pollFirst();
        while (!RIGHT.isEmpty() && now - RIGHT.peekFirst() > 1000) RIGHT.pollFirst();
        int k = 18, gap = 2, w = k * 3 + gap * 2, h = k * 3 + gap * 3 + 10;
        int[] p = corner(g, FunConfig.c.keysCorner, w, h, slot);
        int x = p[0], y = p[1];
        key(g, mc.font, x + k + gap, y, k, k, "W", mc.options.keyUp);
        key(g, mc.font, x, y + k + gap, k, k, "A", mc.options.keyLeft);
        key(g, mc.font, x + k + gap, y + k + gap, k, k, "S", mc.options.keyDown);
        key(g, mc.font, x + 2 * (k + gap), y + k + gap, k, k, "D", mc.options.keyRight);
        int half = (w - gap) / 2;
        key(g, mc.font, x, y + 2 * (k + gap), half, k, LEFT.size() + " CPS", mc.options.keyAttack);
        key(g, mc.font, x + half + gap, y + 2 * (k + gap), half, k, RIGHT.size() + " CPS", mc.options.keyUse);
        key(g, mc.font, x, y + 3 * (k + gap), w, 10, "", mc.options.keyJump);
        g.fill(x + w / 2 - 8, y + 3 * (k + gap) + 4, x + w / 2 + 8, y + 3 * (k + gap) + 5, mc.options.keyJump.isDown() ? 0xFF101010 : 0xFFD0D0D0);
        return h;
    }

    private static void key(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, String label, KeyMapping km) {
        boolean down = km.isDown();
        TrackerHud.rrect(g, x, y, x + w, y + h, down ? (Theme.accent() & 0xFFFFFF) | 0xE0000000 : 0xA0101418);
        if (!label.isEmpty()) {
            float s = font.width(label) > w - 2 ? 0.75f : 1f;
            int tw = (int) (font.width(label) * s);
            var pose = g.pose();
            pose.pushMatrix();
            pose.translate(x + (w - tw) / 2f, y + (h - 8 * s) / 2f + 0.5f);
            pose.scale(s, s);
            g.text(font, label, 0, 0, down ? 0xFF101010 : 0xFFE0E0E0, false);
            pose.popMatrix();
        }
    }

    // speedometer
    private static double speed = 0, lastX, lastZ, top = 0;
    private static long lastT = 0;

    static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null) return;
        double dx = p.getX() - lastX, dz = p.getZ() - lastZ;
        lastX = p.getX();
        lastZ = p.getZ();
        double v = Math.sqrt(dx * dx + dz * dz) * 20;
        if (v > 100) v = 0; // teleport
        speed += (v - speed) * 0.35;
        top = Math.max(top * 0.999, speed);
    }

    private static int speed(GuiGraphicsExtractor g, Minecraft mc, int slot) {
        int w = 70, h = 24;
        int[] p = corner(g, FunConfig.c.speedCorner, w, h, slot);
        panel(g, p[0], p[1], w, h);
        String s = String.format("%.1f b/s", speed);
        g.text(mc.font, s, p[0] + 5, p[1] + 4, 0xFFFFFFFF, false);
        int bw = w - 10;
        double k = Math.min(1, speed / 15.0);
        g.fill(p[0] + 5, p[1] + 16, p[0] + 5 + bw, p[1] + 19, 0x50FFFFFF);
        int c = k < 0.5 ? 0xFF2BD67B : k < 0.8 ? 0xFFFFD24A : 0xFFFF5A6E;
        g.fill(p[0] + 5, p[1] + 16, p[0] + 5 + (int) (bw * k), p[1] + 19, c);
        return h;
    }

    // compass bar at the top
    private static void compass(GuiGraphicsExtractor g, Minecraft mc) {
        int w = 180, cx = g.guiWidth() / 2, y = 3 + (FunConfig.c.letterbox > 0 ? (int) (g.guiHeight() * 0.11f * barK) : 0);
        double heading = ((mc.player.getYRot() + 180) % 360 + 360) % 360;
        TrackerHud.rrect(g, cx - w / 2 - 4, y, cx + w / 2 + 4, y + 16, 0x90101418);
        String[] names = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        for (int d = 0; d < 360; d += 15) {
            double off = ((d - heading + 540) % 360) - 180;
            if (Math.abs(off) > 88) continue;
            int x = cx + (int) Math.round(off);
            int a = (int) (255 * (1 - Math.abs(off) / 95));
            if (d % 45 == 0) {
                String n = names[d / 45];
                int col = d == 0 ? 0xFF5A5A : d % 90 == 0 ? 0xFFFFFF : 0xB0B0B0;
                g.text(mc.font, n, x - mc.font.width(n) / 2 + 1, y + 4, (a << 24) | col, false);
            } else g.fill(x, y + 6, x + 1, y + 10, (a << 24) | 0x909090);
        }
        g.fill(cx, y + 13, cx + 1, y + 16, Theme.accent());
        g.fill(cx - 1, y + 14, cx + 2, y + 15, Theme.accent());
        String deg = (int) Math.round(heading) + "°";
        g.text(mc.font, deg, cx - mc.font.width(deg) / 2 + 1, y + 18, 0xC0E0E0E0, false);
    }
}
