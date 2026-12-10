package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

import java.util.ArrayList;
import java.util.List;

/** Client-side cosmetics on your own player: hats (third person), a glowing aura ring, orbiting melons and footprints. */
public final class Wearables {
    private Wearables() {}

    static final String[] HATS = {"Off", "Halo", "Crown", "Melon hat", "Top hat", "Party hat", "Rift horns", "Witch hat", "Santa hat", "Cowboy hat", "Headphones", "Cat ears", "Propeller cap", "Antenna", "Viking helmet", "Chef hat", "Graduation cap", "Beanie", "Wizard hat", "Pirate hat"};
    static final String[] AURAS = {"Off", "Rainbow", "Melon", "Fire", "Ice", "Void", "Galaxy", "Sakura", "Gold", "Toxic", "Ocean", "Lava", "Double rainbow", "Snow"};
    static final String[] WINGS = {"Off", "Angel", "Demon", "Butterfly", "Melon", "Rift", "Dragon", "Bat", "Phoenix"};
    static final String[] BALLOONS = {"Off", "Red", "Blue", "Green", "Melon", "Rainbow", "Purple", "Gold", "Pink"};
    static final String[] ORBITS = {"Off", "Melons", "Stars", "Rift shards", "Hearts", "Fireflies", "Moons", "Diamonds", "Leaves", "Snowflakes"};

    private static double px, py, pz, cx, cy, cz, height = 1.8;
    private static long tickAt = 0;
    private static final List<double[]> PRINTS = new ArrayList<>(); // x, y, z, angle, time
    private static double lastPrintX, lastPrintZ;
    private static boolean leftFoot = false;

    static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null) return;
        px = cx;
        py = cy;
        pz = cz;
        cx = p.getX();
        cy = p.getY();
        cz = p.getZ();
        if (Math.abs(cx - px) + Math.abs(cy - py) + Math.abs(cz - pz) > 10) {
            px = cx;
            py = cy;
            pz = cz;
        }
        height = p.getBbHeight();
        tickAt = System.currentTimeMillis();
        long now = tickAt;
        PRINTS.removeIf(f -> now - f[4] > 8000);
        if (FunConfig.c.footprints && p.onGround() && !p.isInWater()) {
            double dx = cx - lastPrintX, dz = cz - lastPrintZ;
            if (dx * dx + dz * dz > 0.36) {
                double len = Math.sqrt(dx * dx + dz * dz);
                double side = (leftFoot ? 1 : -1) * 0.13;
                leftFoot = !leftFoot;
                PRINTS.add(new double[]{cx - dz / len * side, cy + 0.01, cz + dx / len * side, Math.atan2(dz, dx), now});
                if (PRINTS.size() > 80) PRINTS.remove(0);
                lastPrintX = cx;
                lastPrintZ = cz;
            }
        } else {
            lastPrintX = cx;
            lastPrintZ = cz;
        }
    }

    static void init() {
        WorldDraw.register(Wearables::draw);
    }

    private static int rainbow(double t) {
        float h = (float) (t % 1.0);
        return java.awt.Color.HSBtoRGB(h, 0.75f, 1f) & 0xFFFFFF;
    }

    private static void draw(WorldDraw.Frame f) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || p.isInvisible()) return;
        double k = Math.min(1, (System.currentTimeMillis() - tickAt) / 50.0);
        double x = px + (cx - px) * k, y = py + (cy - py) * k, z = pz + (cz - pz) * k;
        double t = System.currentTimeMillis() / 1000.0;
        boolean third = !mc.options.getCameraType().isFirstPerson();

        // footprints
        long now = System.currentTimeMillis();
        for (double[] fp : PRINTS) {
            int a = (int) (0x70 * Math.min(1, (8000 - (now - fp[4])) / 2500.0));
            double ca = Math.cos(fp[3]) * 0.11, sa = Math.sin(fp[3]) * 0.11;
            f.box(fp[0] - Math.abs(ca) - 0.04, fp[1], fp[2] - Math.abs(sa) - 0.04, fp[0] + Math.abs(ca) + 0.04, fp[1] + 0.005, fp[2] + Math.abs(sa) + 0.04, (a << 24) | switch (FunConfig.c.footprintColor) { case 1 -> 0xF0F8FF; case 2 -> Theme.accent() & 0xFFFFFF; case 3 -> rainbow(fp[4] / 4000.0); default -> 0x2A1E14; }, false);
        }

        if (FunConfig.c.spotlight) {
            for (int i = 0; i < 12; i++) {
                double r = 0.15 + i * 0.07, by = y + height + 2 + i * 1.5;
                int a = (int) (0x50 * (1 - i / 12.0));
                f.box(x - r, by, z - r, x + r, by + 1.5, z + r, (a << 24) | 0xFFF4C0, false);
            }
        }

        // aura ring at the feet
        int aura = FunConfig.c.aura;
        if (aura > 0) {
            int n = 18;
            for (int i = 0; i < n; i++) {
                double ang = t * 1.4 + i * Math.PI * 2 / n;
                double r = 0.65 + Math.sin(t * 3 + i) * 0.04;
                double ax = x + Math.cos(ang) * r, az = z + Math.sin(ang) * r, ay = y + 0.05 + Math.max(0, Math.sin(t * 4 + i * 0.7)) * 0.12;
                int c = switch (aura) {
                    case 1 -> rainbow(t * 0.3 + i / (double) n);
                    case 2 -> i % 2 == 0 ? 0x2BD67B : 0xFF5F73;
                    case 3 -> i % 3 == 0 ? 0xFFD24A : 0xFF6A20;
                    case 4 -> i % 2 == 0 ? 0xA8E8FF : 0xFFFFFF;
                    case 5 -> i % 2 == 0 ? 0x8A4FD8 : 0x2A1050;
                    case 6 -> (Math.sin(t * 5 + i * 1.7) > 0.6) ? 0xFFFFFF : i % 2 == 0 ? 0x5040C0 : 0x9050E0;
                    case 7 -> i % 3 == 0 ? 0xFFFFFF : 0xFFA0C8;
                    case 8 -> i % 2 == 0 ? 0xFFD84A : 0xE0A020;
                    case 9 -> i % 2 == 0 ? 0x80FF40 : 0xE0FF30;
                    case 10 -> i % 2 == 0 ? 0x2060E0 : 0x60D0FF;
                    case 11 -> (Math.sin(t * 6 + i) > 0.3) ? 0xFFE040 : 0xE03010;
                    case 12 -> rainbow(t * 0.5 - i / (double) n);
                    default -> 0xF0F8FF;
                };
                f.box(ax - 0.035, ay, az - 0.035, ax + 0.035, ay + 0.07, az + 0.035, 0xC0000000 | c, false);
            }
        }
        if (aura == 12)
            for (int i = 0; i < 18; i++) {
                double ang = -t * 1.1 + i * Math.PI * 2 / 18;
                double ax = x + Math.cos(ang) * 0.9, az = z + Math.sin(ang) * 0.9, ay = y + 0.3;
                f.box(ax - 0.03, ay, az - 0.03, ax + 0.03, ay + 0.06, az + 0.03, 0xC0000000 | rainbow(t * 0.5 + i / 18.0), false);
            }
        if (!third) return;
        double head = y + height + 0.02 + (p.isCrouching() ? -0.05 : 0);

        // orbiting things around the head
        int orbit = FunConfig.c.orbit;
        if (orbit > 0) {
            for (int i = 0; i < 3; i++) {
                double ang = t * 1.8 + i * Math.PI * 2 / 3;
                double ox = x + Math.cos(ang) * 0.6, oz = z + Math.sin(ang) * 0.6, oy = head - 0.2 + Math.sin(t * 2 + i) * 0.1;
                double s = 0.07;
                if (orbit == 1) {
                    f.box(ox - s, oy - s, oz - s, ox + s, oy + s, oz + s, 0xFF2BA85B, false);
                    f.box(ox - s * 0.7, oy + s * 0.2, oz - s * 0.7, ox + s * 0.7, oy + s * 1.02, oz + s * 0.7, 0xFFFF5F73, false);
                } else if (orbit == 2) {
                    f.box(ox - s, oy - s * 0.3, oz - s * 0.3, ox + s, oy + s * 0.3, oz + s * 0.3, 0xFFFFD84A, false);
                    f.box(ox - s * 0.3, oy - s, oz - s * 0.3, ox + s * 0.3, oy + s, oz + s * 0.3, 0xFFFFD84A, false);
                } else if (orbit == 3)
                    f.box(ox - s * 0.5, oy - s * 1.3, oz - s * 0.5, ox + s * 0.5, oy + s * 1.3, oz + s * 0.5, 0xE0A070FF, false);
                else if (orbit == 4) {
                    double hs = s * 0.5;
                    f.box(ox - hs * 2, oy, oz - hs, ox, oy + hs * 2, oz + hs, 0xFFFF4060, false);
                    f.box(ox, oy, oz - hs, ox + hs * 2, oy + hs * 2, oz + hs, 0xFFFF4060, false);
                    f.box(ox - hs, oy - hs * 1.5, oz - hs, ox + hs, oy + hs, oz + hs, 0xFFFF4060, false);
                } else if (orbit == 5) {
                    double r2 = 0.45 + i * 0.25, ang2 = t * (0.7 + i * 0.4) + i * 2.1;
                    double fx2 = x + Math.cos(ang2) * r2, fz2 = z + Math.sin(ang2) * r2, fy2 = head - 0.6 + Math.sin(t * 1.3 + i * 3) * 0.5;
                    int a2 = (int) (140 + 115 * Math.max(0, Math.sin(t * 4 + i * 2)));
                    f.box(fx2 - 0.03, fy2 - 0.03, fz2 - 0.03, fx2 + 0.03, fy2 + 0.03, fz2 + 0.03, (a2 << 24) | 0xE8FF60, false);
                } else if (orbit == 7) {
                    f.box(ox - s * 0.6, oy - s * 0.2, oz - s * 0.6, ox + s * 0.6, oy + s * 0.3, oz + s * 0.6, 0xFF60F0F0, false);
                    f.box(ox - s * 0.3, oy - s * 1.0, oz - s * 0.3, ox + s * 0.3, oy - s * 0.2, oz + s * 0.3, 0xFF40C8D8, false);
                } else if (orbit == 8) {
                    f.box(ox - s * 0.8, oy - s * 0.15, oz - s * 0.4, ox + s * 0.8, oy + s * 0.15, oz + s * 0.4, i == 1 ? 0xFFD08030 : 0xFF50B040, false);
                } else if (orbit == 9) {
                    f.box(ox - s * 0.8, oy - s * 0.15, oz - s * 0.15, ox + s * 0.8, oy + s * 0.15, oz + s * 0.15, 0xFFF0F8FF, false);
                    f.box(ox - s * 0.15, oy - s * 0.8, oz - s * 0.15, ox + s * 0.15, oy + s * 0.8, oz + s * 0.15, 0xFFF0F8FF, false);
                    f.box(ox - s * 0.15, oy - s * 0.15, oz - s * 0.8, ox + s * 0.15, oy + s * 0.15, oz + s * 0.8, 0xFFF0F8FF, false);
                } else {
                    double ang3 = t * 0.6 + i * Math.PI * 2 / 3;
                    double mx2 = x + Math.cos(ang3) * 0.75, mz2 = z + Math.sin(ang3) * 0.75;
                    f.box(mx2 - 0.09, head - 0.1, mz2 - 0.09, mx2 + 0.09, head + 0.08, mz2 + 0.09, i == 0 ? 0xFFE8E8E0 : 0xFFB0B0A8, false);
                }
            }
        }

        // hats
        switch (FunConfig.c.hat) {
            case 1 -> { // halo
                double hy = head + 0.28 + Math.sin(t * 2) * 0.03;
                for (int i = 0; i < 20; i++) {
                    double ang = i * Math.PI * 2 / 20;
                    double hx = x + Math.cos(ang) * 0.27, hz = z + Math.sin(ang) * 0.27;
                    f.box(hx - 0.03, hy, hz - 0.03, hx + 0.03, hy + 0.035, hz + 0.03, 0xF0FFE070, false);
                }
            }
            case 2 -> { // crown
                double s = 0.27;
                f.box(x - s, head, z - s, x + s, head + 0.1, z + s, 0xFFE8B030, false);
                for (int i = 0; i < 4; i++) {
                    double ox = i % 2 == 0 ? (i == 0 ? -s : s) : 0, oz = i % 2 == 1 ? (i == 1 ? -s : s) : 0;
                    for (int j = -1; j <= 1; j += 2) {
                        double sx = ox != 0 ? x + ox : x + j * s * 0.6, sz = oz != 0 ? z + oz : z + j * s * 0.6;
                        f.box(sx - 0.04, head + 0.1, sz - 0.04, sx + 0.04, head + 0.2, sz + 0.04, 0xFFE8B030, false);
                    }
                }
                f.box(x - 0.05, head + 0.03, z - s - 0.01, x + 0.05, head + 0.08, z - s + 0.01, 0xFFE03050, false);
            }
            case 3 -> { // melon hat
                double s = 0.29;
                f.box(x - s, head, z - s, x + s, head + 0.3, z + s, 0xFF2BA85B, false);
                for (int i = -1; i <= 1; i++)
                    f.box(x + i * 0.18 - 0.03, head - 0.001, z - s - 0.002, x + i * 0.18 + 0.03, head + 0.301, z + s + 0.002, 0xFF1C7A40, false);
                f.box(x - 0.03, head + 0.3, z - 0.03, x + 0.03, head + 0.38, z + 0.03, 0xFF6B4A2A, false);
            }
            case 4 -> { // top hat
                f.box(x - 0.36, head, z - 0.36, x + 0.36, head + 0.04, z + 0.36, 0xFF181818, false);
                f.box(x - 0.22, head + 0.04, z - 0.22, x + 0.22, head + 0.44, z + 0.22, 0xFF202020, false);
                f.box(x - 0.225, head + 0.06, z - 0.225, x + 0.225, head + 0.12, z + 0.225, 0xFFB02030, false);
            }
            case 5 -> { // party hat
                for (int i = 0; i < 8; i++) {
                    double s = 0.22 * (1 - i / 8.0), hy = head + i * 0.06;
                    f.box(x - s, hy, z - s, x + s, hy + 0.06, z + s, i % 2 == 0 ? 0xFFFF5FA0 : 0xFF55C8FF, false);
                }
                f.box(x - 0.05, head + 0.48, z - 0.05, x + 0.05, head + 0.58, z + 0.05, 0xFFFFD84A, false);
            }
            case 6 -> { // rift horns (in front of the face direction does not matter, they sit left and right)
                double yaw = Math.toRadians(p.getYHeadRot());
                double rx = Math.cos(yaw) * 0.22, rz = Math.sin(yaw) * 0.22;
                for (int side = -1; side <= 1; side += 2)
                    for (int i = 0; i < 4; i++) {
                        double s = 0.06 - i * 0.012;
                        double hx = x + rx * side * (1 + i * 0.15), hz = z + rz * side * (1 + i * 0.15), hy = head - 0.05 + i * 0.08;
                        f.box(hx - s, hy, hz - s, hx + s, hy + 0.09, hz + s, i == 3 ? 0xFF2BD67B : 0xFF6A2FB0, false);
                    }
            }
            case 7 -> { // witch hat
                f.box(x - 0.42, head, z - 0.42, x + 0.42, head + 0.04, z + 0.42, 0xFF2A1840, false);
                f.box(x - 0.24, head + 0.04, z - 0.24, x + 0.24, head + 0.09, z + 0.24, 0xFF40C060, false);
                for (int i = 0; i < 6; i++) {
                    double s = 0.22 * (1 - i / 6.5), lean = i * i * 0.012;
                    f.box(x - s + lean, head + 0.09 + i * 0.08, z - s, x + s + lean, head + 0.17 + i * 0.08, z + s, 0xFF2A1840, false);
                }
            }
            case 8 -> { // santa hat
                f.box(x - 0.3, head, z - 0.3, x + 0.3, head + 0.08, z + 0.3, 0xFFF0F0F0, false);
                for (int i = 0; i < 5; i++) {
                    double s = 0.25 * (1 - i / 6.0), lean = i * 0.04;
                    f.box(x - s + lean, head + 0.08 + i * 0.07, z - s, x + s + lean, head + 0.15 + i * 0.07, z + s, 0xFFD02030, false);
                }
                f.box(x + 0.22, head + 0.36, z - 0.06, x + 0.34, head + 0.48, z + 0.06, 0xFFFFFFFF, false);
            }
            case 9 -> { // cowboy hat
                f.box(x - 0.45, head, z - 0.45, x + 0.45, head + 0.035, z + 0.45, 0xFF8A5A30, false);
                f.box(x - 0.45, head + 0.035, z - 0.45, x - 0.38, head + 0.09, z + 0.45, 0xFF8A5A30, false);
                f.box(x + 0.38, head + 0.035, z - 0.45, x + 0.45, head + 0.09, z + 0.45, 0xFF8A5A30, false);
                f.box(x - 0.24, head + 0.035, z - 0.24, x + 0.24, head + 0.3, z + 0.24, 0xFF9A6A3A, false);
                f.box(x - 0.245, head + 0.05, z - 0.245, x + 0.245, head + 0.1, z + 0.245, 0xFF302018, false);
            }
            case 10, 11 -> { // headphones / cat ears: left and right of the head
                double yaw = Math.toRadians(p.getYHeadRot());
                double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
                if (FunConfig.c.hat == 10) {
                    for (int side = -1; side <= 1; side += 2) {
                        double hx = x + rx * side * 0.3, hz = z + rz * side * 0.3;
                        f.box(hx - 0.09, head - 0.38, hz - 0.09, hx + 0.09, head - 0.18, hz + 0.09, 0xFF202028, false);
                        f.box(hx - 0.06, head - 0.35, hz - 0.06, hx + 0.06, head - 0.21, hz + 0.06, Theme.accent(), false);
                        f.box(hx - 0.03, head - 0.18, hz - 0.03, hx + 0.03, head + 0.02, hz + 0.03, 0xFF303038, false);
                    }
                    for (int i = -3; i <= 3; i++) {
                        double hx = x + rx * i * 0.09, hz = z + rz * i * 0.09;
                        f.box(hx - 0.04, head + 0.02 + (3 - Math.abs(i)) * 0.012, hz - 0.04, hx + 0.04, head + 0.06 + (3 - Math.abs(i)) * 0.012, hz + 0.04, 0xFF303038, false);
                    }
                } else {
                    for (int side = -1; side <= 1; side += 2)
                        for (int i = 0; i < 3; i++) {
                            double s = 0.08 - i * 0.025;
                            double hx = x + rx * side * 0.17, hz = z + rz * side * 0.17;
                            f.box(hx - s, head + i * 0.06, hz - s, hx + s, head + 0.06 + i * 0.06, hz + s, i == 0 ? 0xFFF0A040 : 0xFFFFC0C0, false);
                        }
                }
            }
            case 12 -> { // propeller cap
                f.box(x - 0.27, head, z - 0.27, x + 0.27, head + 0.1, z + 0.27, 0xFFE03050, false);
                f.box(x - 0.27, head, z - 0.27, x, head + 0.1, z, 0xFF3060E0, false);
                f.box(x, head, z, x + 0.27, head + 0.1, z + 0.27, 0xFFF0D030, false);
                f.box(x - 0.02, head + 0.1, z - 0.02, x + 0.02, head + 0.18, z + 0.02, 0xFF909090, false);
                double ang = t * 14;
                for (int i = -5; i <= 5; i++) {
                    if (i == 0) continue;
                    double bx = x + Math.cos(ang) * i * 0.045, bz = z + Math.sin(ang) * i * 0.045;
                    f.box(bx - 0.025, head + 0.18, bz - 0.025, bx + 0.025, head + 0.2, bz + 0.025, 0xFF3060E0, false);
                }
            }
            case 13 -> { // antenna
                double sway = Math.sin(t * 2.2) * 0.05;
                for (int i = 0; i < 6; i++)
                    f.box(x - 0.015 + sway * i / 6, head + i * 0.06, z - 0.015, x + 0.015 + sway * i / 6, head + (i + 1) * 0.06, z + 0.015, 0xFF808080, false);
                int glow = (int) (180 + 75 * Math.sin(t * 4));
                f.box(x - 0.06 + sway, head + 0.36, z - 0.06, x + 0.06 + sway, head + 0.48, z + 0.06, (glow << 24) | 0xFF4060, false);
            }
            case 14 -> { // viking helmet
                f.box(x - 0.27, head - 0.06, z - 0.27, x + 0.27, head + 0.16, z + 0.27, 0xFF8A8A90, false);
                f.box(x - 0.28, head - 0.06, z - 0.28, x + 0.28, head - 0.01, z + 0.28, 0xFF6A5030, false);
                double yaw = Math.toRadians(p.getYHeadRot());
                double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
                for (int side = -1; side <= 1; side += 2)
                    for (int i = 0; i < 4; i++) {
                        double s = 0.05 - i * 0.01;
                        double hx = x + rx * side * (0.3 + i * 0.05), hz = z + rz * side * (0.3 + i * 0.05);
                        f.box(hx - s, head + 0.06 + i * 0.07, hz - s, hx + s, head + 0.13 + i * 0.07, hz + s, 0xFFF0E8D0, false);
                    }
            }
            case 15 -> { // chef hat
                f.box(x - 0.25, head, z - 0.25, x + 0.25, head + 0.12, z + 0.25, 0xFFF4F4F4, false);
                f.box(x - 0.31, head + 0.12, z - 0.31, x + 0.31, head + 0.36, z + 0.31, 0xFFFFFFFF, false);
            }
            case 16 -> { // graduation cap
                f.box(x - 0.24, head, z - 0.24, x + 0.24, head + 0.1, z + 0.24, 0xFF181820, false);
                f.box(x - 0.4, head + 0.1, z - 0.4, x + 0.4, head + 0.13, z + 0.4, 0xFF181820, false);
                f.box(x + 0.36, head - 0.08, z - 0.02, x + 0.4, head + 0.11, z + 0.02, 0xFFFFD84A, false);
            }
            case 17 -> { // beanie
                f.box(x - 0.28, head - 0.08, z - 0.28, x + 0.28, head + 0.04, z + 0.28, 0xFFC03040, false);
                f.box(x - 0.26, head + 0.04, z - 0.26, x + 0.26, head + 0.18, z + 0.26, 0xFF3070C0, false);
                f.box(x - 0.07, head + 0.18, z - 0.07, x + 0.07, head + 0.3, z + 0.07, 0xFFF0F0F0, false);
            }
            case 18 -> { // wizard hat
                f.box(x - 0.4, head, z - 0.4, x + 0.4, head + 0.04, z + 0.4, 0xFF203080, false);
                for (int i = 0; i < 8; i++) {
                    double s = 0.25 * (1 - i / 8.5);
                    f.box(x - s, head + 0.04 + i * 0.08, z - s, x + s, head + 0.12 + i * 0.08, z + s, 0xFF203080, false);
                }
                for (int i = 0; i < 4; i++) {
                    double a = t + i * Math.PI / 2, r = 0.2;
                    f.box(x + Math.cos(a) * r - 0.025, head + 0.15 + i * 0.1, z + Math.sin(a) * r - 0.025, x + Math.cos(a) * r + 0.025, head + 0.2 + i * 0.1, z + Math.sin(a) * r + 0.025, 0xFFFFE070, false);
                }
            }
            case 19 -> { // pirate hat
                double yaw = Math.toRadians(p.getYHeadRot());
                double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
                f.box(x - 0.26, head, z - 0.26, x + 0.26, head + 0.15, z + 0.26, 0xFF141414, false);
                for (int i = -4; i <= 4; i++) {
                    double hx = x + rx * i * 0.09, hz = z + rz * i * 0.09, up = Math.abs(i) * 0.03;
                    f.box(hx - 0.06, head + 0.1 + up, hz - 0.06, hx + 0.06, head + 0.2 + up, hz + 0.06, 0xFF141414, false);
                }
                f.box(x - 0.04, head + 0.06, z - 0.04, x + 0.04, head + 0.12, z + 0.04, 0xFFF0F0F0, false);
            }
            default -> {
            }
        }

        // wings on the back
        int wings = FunConfig.c.wings;
        if (wings > 0) {
            double yaw = Math.toRadians(p.yBodyRot);
            double bx = Math.sin(yaw), bz = -Math.cos(yaw);  // backwards
            double rx = -Math.cos(yaw), rz = -Math.sin(yaw); // right
            double flap = Math.toRadians(15 + Math.sin(t * (p.onGround() ? 2.5 : 7)) * 18);
            double cyw = y + height * 0.72, back = 0.2;
            int[][] cols = {{}, {0xFFFFFFFF, 0xFFE8E8F0}, {0xFF301018, 0xFF801020}, {0xFFFF9A30, 0xFF4060E0}, {0xFF2BA85B, 0xFFFF5F73}, {0xFF6A2FB0, 0xFF2BD67B}, {0xFF2A6030, 0xFF183818}, {0xFF202020, 0xFF402030}, {0xFFFF6020, 0xFFFFD040}};
            for (int side = -1; side <= 1; side += 2)
                for (int i = 0; i < 9; i++) {
                    double d = 0.08 + i * 0.075;
                    double ox = rx * side * d * Math.cos(flap) + bx * (back + d * 0.25), oz = rz * side * d * Math.cos(flap) + bz * (back + d * 0.25);
                    double oy = d * Math.sin(flap);
                    double hTop = 0.06 + Math.sin(i / 8.0 * Math.PI) * 0.22, hBot = 0.04 + (8 - i) * 0.035;
                    int c = cols[wings][i % 3 == 2 ? 1 : 0];
                    if (wings == 3) c = cols[3][i < 5 ? 0 : 1];
                    if (wings == 8) c = i < 3 ? 0xFFFFE070 : i < 6 ? 0xFFFF8020 : 0xFFE02010;
                    f.box(x + ox - 0.04, cyw + oy - hBot, z + oz - 0.04, x + ox + 0.04, cyw + oy + hTop, z + oz + 0.04, c, false);
                }
        }

        // balloon
        int balloon = FunConfig.c.balloon;
        if (balloon > 0) {
            double yaw = Math.toRadians(p.yBodyRot);
            double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
            double hx = x + rx * 0.4, hz = z + rz * 0.4, hy = y + height * 0.45;
            double ballX = hx + Math.sin(t * 0.9) * 0.15, ballZ = hz + Math.cos(t * 0.7) * 0.15, ballY = y + height + 1.0 + Math.sin(t * 1.3) * 0.08;
            for (int i = 0; i < 14; i++) {
                double k2 = i / 14.0;
                double sx = hx + (ballX - hx) * k2, sy = hy + (ballY - hy) * k2, sz = hz + (ballZ - hz) * k2;
                f.box(sx - 0.008, sy, sz - 0.008, sx + 0.008, sy + 0.08, sz + 0.008, 0xFFE0E0E0, false);
            }
            int c = switch (balloon) {
                case 1 -> 0xFFE03040;
                case 2 -> 0xFF3070E0;
                case 3 -> 0xFF30C060;
                case 4 -> 0xFF2BA85B;
                case 5 -> 0xFF000000 | rainbow(t * 0.2);
                case 6 -> 0xFF8040D0;
                case 7 -> 0xFFE8B030;
                default -> 0xFFFF70B0;
            };
            for (int i = 0; i < 5; i++) {
                double s = 0.13 + Math.sin((i + 0.5) / 5 * Math.PI) * 0.13;
                f.box(ballX - s, ballY + i * 0.1, ballZ - s, ballX + s, ballY + (i + 1) * 0.1, ballZ + s, c, false);
            }
            if (balloon == 4) f.box(ballX - 0.2, ballY + 0.2, ballZ - 0.2, ballX + 0.2, ballY + 0.36, ballZ + 0.2, 0xFFFF5F73, false);
            f.box(ballX - 0.03, ballY - 0.04, ballZ - 0.03, ballX + 0.03, ballY, ballZ + 0.03, c, false);
        }
    }
}
