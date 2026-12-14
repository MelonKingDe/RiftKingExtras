package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

import java.util.ArrayList;
import java.util.List;

/** Client-side cosmetics on your own player: hats (third person), a glowing aura ring, orbiting melons and footprints. */
public final class Wearables {
    private Wearables() {}

    static final String[] HATS_CLASSIC = {"Off", "Halo", "Crown", "Melon hat", "Top hat", "Party hat", "Rift horns", "Witch hat", "Santa hat", "Cowboy hat", "Headphones", "Cat ears", "Propeller cap", "Antenna", "Viking helmet", "Chef hat", "Graduation cap", "Beanie", "Wizard hat", "Pirate hat"};
    static final String[] AURAS_CLASSIC = {"Off", "Rainbow", "Melon", "Fire", "Ice", "Void", "Galaxy", "Sakura", "Gold", "Toxic", "Ocean", "Lava", "Double rainbow", "Snow"};
    static final String[] WINGS_CLASSIC = {"Off", "Angel", "Demon", "Butterfly", "Melon", "Rift", "Dragon", "Bat", "Phoenix"};
    static final String[] BALLOONS_CLASSIC = {"Off", "Red", "Blue", "Green", "Melon", "Rainbow", "Purple", "Gold", "Pink"};
    static final String[] ORBITS_CLASSIC = {"Off", "Melons", "Stars", "Rift shards", "Hearts", "Fireflies", "Moons", "Diamonds", "Leaves", "Snowflakes"};

    static final String[] PRINTS_CLASSIC = {"Dirt", "Snow", "Accent", "Rainbow"};
    static final String[] HATS = withHd(HATS_CLASSIC, CosmeticArt.HATS);
    static final String[] AURAS = withHd(AURAS_CLASSIC, CosmeticArt.AURAS);
    static final String[] WINGS = withHd(WINGS_CLASSIC, CosmeticArt.WINGS);
    static final String[] BALLOONS = withHd(BALLOONS_CLASSIC, CosmeticArt.BALLOONS);
    static final String[] ORBITS = withHd(ORBITS_CLASSIC, CosmeticArt.ORBITS);
    static final String[] PRINTS = withHd(PRINTS_CLASSIC, CosmeticArt.PRINTS);
    static final String[] PETS_CLASSIC = {"Off"};
    static final String[] PETS = withHd(PETS_CLASSIC, CosmeticArt.PETS);
    static final String[] BACKS_CLASSIC = {"Off"};
    static final String[] BACKS = withHd(BACKS_CLASSIC, CosmeticArt.BACKS);
    static final String[] OVERHEADS_CLASSIC = {"Off"};
    static final String[] OVERHEADS = withHd(OVERHEADS_CLASSIC, CosmeticArt.OVERHEADS);
    private static double petX, petY, petZ;
    private static boolean petPlaced = false;

    private static String[] withHd(String[] classic, CosmeticArt.Design[] hd) {
        String[] out = new String[classic.length + hd.length];
        System.arraycopy(classic, 0, out, 0, classic.length);
        for (int i = 0; i < hd.length; i++) out[classic.length + i] = hd[i].name() + " (HD)";
        return out;
    }

    /** The HD design for a config value, or null for a classic one. */
    static CosmeticArt.Design hd(int value, String[] classic, CosmeticArt.Design[] hd) {
        int i = value - classic.length;
        return i >= 0 && i < hd.length ? hd[i] : null;
    }

    private static double px, py, pz, cx, cy, cz, height = 1.8;
    private static long tickAt = 0;
    private static final List<double[]> STEPS = new ArrayList<>(); // x, y, z, angle, time
    private static double lastPrintX, lastPrintZ;
    private static boolean leftFoot = false;

    static void tick(Minecraft mc) {
        if (mc.player != null && mc.player.tickCount == 100) WardrobeScreen.dailyCheck();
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
        STEPS.removeIf(f -> now - f[4] > 8000);
        if (FunConfig.c.footprints && p.onGround() && !p.isInWater()) {
            double dx = cx - lastPrintX, dz = cz - lastPrintZ;
            if (dx * dx + dz * dz > 0.36) {
                double len = Math.sqrt(dx * dx + dz * dz);
                double side = (leftFoot ? 1 : -1) * 0.13;
                leftFoot = !leftFoot;
                STEPS.add(new double[]{cx - dz / len * side, cy + 0.01, cz + dx / len * side, Math.atan2(dz, dx), now});
                if (STEPS.size() > 80) STEPS.remove(0);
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
        WorldDraw.register(Wearables::drawOthers);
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
        CosmeticArt.Design printHd = hd(FunConfig.c.footprintColor, PRINTS_CLASSIC, CosmeticArt.PRINTS);
        net.minecraft.resources.Identifier printTex = printHd == null ? null : CosmeticTextures.get(printHd);
        for (double[] fp : STEPS) {
            int a = (int) (0x70 * Math.min(1, (8000 - (now - fp[4])) / 2500.0));
            if (printHd != null) {
                if (printTex == null) continue;
                double fa = Math.min(1, (8000 - (now - fp[4])) / 2500.0);
                double ca = Math.cos(fp[3]), sa = Math.sin(fp[3]);
                double hl = 0.2, hw = 0.1; // half length along the walk, half width
                double fy = fp[1] + 0.003;
                // the toes point the way we walk: v 0 is the toes
                double[] toeL = {fp[0] + ca * hl - sa * hw, fy, fp[2] + sa * hl + ca * hw}, toeR = {fp[0] + ca * hl + sa * hw, fy, fp[2] + sa * hl - ca * hw};
                double[] heelR = {fp[0] - ca * hl + sa * hw, fy, fp[2] - sa * hl - ca * hw}, heelL = {fp[0] - ca * hl - sa * hw, fy, fp[2] - sa * hl + ca * hw};
                f.sprite(printTex, toeL, toeR, heelR, heelL, 0f, 0f, 1f, 1f, ((int) (fa * 230) << 24) | 0xFFFFFF);
                continue;
            }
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
        CosmeticArt.Design auraHd = hd(aura, AURAS_CLASSIC, CosmeticArt.AURAS);
        if (auraHd != null) drawAura(f, auraHd, x, y, z, t);
        if (aura > 0 && aura < AURAS_CLASSIC.length) {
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
        CosmeticArt.Design orbitHd = hd(orbit, ORBITS_CLASSIC, CosmeticArt.ORBITS);
        if (orbitHd != null) drawOrbit(f, orbitHd, x, head, z, t);
        if (orbit > 0 && orbit < ORBITS_CLASSIC.length) {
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
        CosmeticArt.Design hatHd = hd(FunConfig.c.hat, HATS_CLASSIC, CosmeticArt.HATS);
        if (hatHd != null) drawHat(f, hatHd, p, x, head, z, t);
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
        CosmeticArt.Design wingsHd = hd(wings, WINGS_CLASSIC, CosmeticArt.WINGS);
        if (wingsHd != null) drawWings(f, wingsHd, p, x, y, z, t);
        if (wings > 0 && wings < WINGS_CLASSIC.length) {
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

        // back item: a sword, bow, shield, staff, guitar, backpack or jetpack on your back
        CosmeticArt.Design backHd = hd(FunConfig.c.back, BACKS_CLASSIC, CosmeticArt.BACKS);
        if (backHd != null) drawBack(f, backHd, p, x, y, z);

        // above the head: a little cloud, sun, moon, rainbow or thought bubble
        CosmeticArt.Design ohHd = hd(FunConfig.c.overhead, OVERHEADS_CLASSIC, CosmeticArt.OVERHEADS);
        if (ohHd != null) drawOverhead(f, ohHd, x, head, z, t);

        // pet: a little buddy that floats next to your shoulder and follows you
        CosmeticArt.Design petHd = hd(FunConfig.c.pet, PETS_CLASSIC, CosmeticArt.PETS);
        if (petHd != null) drawPet(f, petHd, p, x, y, z, t);
        else petPlaced = false;

        // balloon
        int balloon = FunConfig.c.balloon;
        CosmeticArt.Design balloonHd = hd(balloon, BALLOONS_CLASSIC, CosmeticArt.BALLOONS);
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
            if (balloonHd != null) {
                net.minecraft.resources.Identifier bt = CosmeticTextures.get(balloonHd);
                // the picture: 1 wide, 1.5 tall; the balloon's knot sits at about 0.83 of its height
                if (bt != null) f.spriteFacing(bt, ballX, ballY + 0.37, ballZ, 0.75, 1.125, 0xFFFFFFFF);
                return;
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

    // ------------------------------------------------------------------ HD cosmetics (textured quads)

    private static double[] pt(double x, double y, double z) {
        return new double[]{x, y, z};
    }

    private static double[] add(double[] a, double[] d, double k) {
        return new double[]{a[0] + d[0] * k, a[1] + d[1] * k, a[2] + d[2] * k};
    }

    private static void drawAura(WorldDraw.Frame f, CosmeticArt.Design d, double x, double y, double z, double t) {
        net.minecraft.resources.Identifier tex = CosmeticTextures.get(d);
        if (tex == null) return;
        double size = 1.1, ang = t * 0.45;
        double ca = Math.cos(ang) * size, sa = Math.sin(ang) * size;
        double fy = y + 0.04;
        int alpha = (int) (215 + 40 * Math.sin(t * 2.2));
        f.sprite(tex, pt(x - ca + sa, fy, z - sa - ca), pt(x + ca + sa, fy, z + sa - ca), pt(x + ca - sa, fy, z + sa + ca), pt(x - ca - sa, fy, z - sa + ca),
                0f, 0f, 1f, 1f, (alpha << 24) | 0xFFFFFF);
    }

    private static void drawOrbit(WorldDraw.Frame f, CosmeticArt.Design d, double x, double head, double z, double t) {
        net.minecraft.resources.Identifier tex = CosmeticTextures.get(d);
        if (tex == null) return;
        for (int i = 0; i < 3; i++) {
            double ang = t * 1.6 + i * Math.PI * 2 / 3;
            double ox = x + Math.cos(ang) * 0.62, oz = z + Math.sin(ang) * 0.62, oy = head - 0.15 + Math.sin(t * 2 + i) * 0.1;
            f.spriteFacing(tex, ox, oy, oz, 0.3, 0.3, 0xFFFFFFFF);
        }
    }

    private static void drawWings(WorldDraw.Frame f, CosmeticArt.Design d, net.minecraft.world.entity.player.Player p, double x, double y, double z, double t) {
        net.minecraft.resources.Identifier tex = CosmeticTextures.get(d);
        if (tex == null) return;
        double yaw = Math.toRadians(p.yBodyRot);
        double bx = Math.sin(yaw), bz = -Math.cos(yaw); // backwards
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw); // to the right
        boolean air = !p.onGround();
        double flap = Math.toRadians(28 + Math.sin(t * (air ? 6.5 : 2.2)) * (air ? 26 : 10));
        double size = 1.3;
        double shoulder = y + p.getBbHeight() * (p.isCrouching() ? 0.62 : 0.76);
        double[] root = pt(x + bx * 0.2, shoulder, z + bz * 0.2);
        double[] up = {bx * 0.22, 1, bz * 0.22};
        double ul = Math.sqrt(up[0] * up[0] + 1 + up[2] * up[2]);
        up = new double[]{up[0] / ul, 1 / ul, up[2] / ul};
        // each wing has two parts: the inner half and the outer half bent a little further back, so it looks less flat
        double bend = Math.toRadians(16 + Math.sin(t * (air ? 6.5 : 2.2) - 0.6) * (air ? 14 : 6));
        for (int side = -1; side <= 1; side += 2) {
            double ox = rx * side * Math.cos(flap) + bx * Math.sin(flap), oz = rz * side * Math.cos(flap) + bz * Math.sin(flap);
            double a2 = flap + bend;
            double ox2 = rx * side * Math.cos(a2) + bx * Math.sin(a2), oz2 = rz * side * Math.cos(a2) + bz * Math.sin(a2);
            double[] out = {ox, 0, oz}, out2 = {ox2, 0, oz2};
            double[] base = add(root, out, 0.04);
            double[] tl = add(base, up, size * 0.3);
            double[] tm = add(tl, out, size * 0.5);
            double[] tr = add(tm, out2, size * 0.5);
            double[] bl = add(tl, up, -size), bm = add(tm, up, -size), br = add(tr, up, -size);
            f.sprite(tex, tl, tm, bm, bl, 0f, 0f, 0.5f, 1f, 0xFFFFFFFF);
            f.sprite(tex, tm, tr, br, bm, 0.5f, 0f, 1f, 1f, 0xFFFFFFFF);
        }
    }

    private static void drawHat(WorldDraw.Frame f, CosmeticArt.Design d, net.minecraft.world.entity.player.Player p, double x, double head, double z, double t) {
        net.minecraft.resources.Identifier tex = CosmeticTextures.get(d);
        if (tex == null) return;
        double yaw = Math.toRadians(p.getYHeadRot());
        double fx = -Math.sin(yaw), fz = Math.cos(yaw); // forwards
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw); // to the right
        switch (d.mount()) {
            case CosmeticArt.HALO -> {
                double hy = head + 0.3 + Math.sin(t * 2) * 0.03, s = 0.34;
                double ang = t * 0.3;
                double ca = Math.cos(ang) * s, sa = Math.sin(ang) * s;
                f.sprite(tex, pt(x - ca + sa, hy, z - sa - ca), pt(x + ca + sa, hy, z + sa - ca), pt(x + ca - sa, hy, z + sa + ca), pt(x - ca - sa, hy, z - sa + ca),
                        0f, 0f, 1f, 1f, 0xFFFFFFFF);
            }
            case CosmeticArt.BAND -> { // eight sides around the head
                double r = 0.3, top = head + 0.2, bottom = head - 0.02;
                for (int k = 0; k < 8; k++) {
                    double a0 = yaw + k * Math.PI / 4, a1 = yaw + (k + 1) * Math.PI / 4;
                    double x0 = x + Math.cos(a0) * r, z0 = z + Math.sin(a0) * r, x1 = x + Math.cos(a1) * r, z1 = z + Math.sin(a1) * r;
                    f.sprite(tex, pt(x0, top, z0), pt(x1, top, z1), pt(x1, bottom, z1), pt(x0, bottom, z0), k / 8f, 0f, (k + 1) / 8f, 1f, 0xFFFFFFFF);
                }
            }
            default -> { // ears or horns, one on each side, facing forwards
                double s = 0.3;
                for (int side = -1; side <= 1; side += 2) {
                    double cx = x + rx * side * 0.17, cz = z + rz * side * 0.17;
                    double tilt = side * 0.25; // lean out a little
                    double hx = rx * side * Math.cos(tilt) * s / 2, hz = rz * side * Math.cos(tilt) * s / 2;
                    double lean = Math.sin(tilt) * s;
                    double[] bl = pt(cx - hx, head - 0.03, cz - hz), br = pt(cx + hx, head - 0.03, cz + hz);
                    double[] tl = pt(cx - hx + rx * lean, head - 0.03 + s, cz - hz + rz * lean), tr = pt(cx + hx + rx * lean, head - 0.03 + s, cz + hz + rz * lean);
                    // the picture is the right ear; the left one is mirrored
                    float u0 = side > 0 ? 0f : 1f, u1 = side > 0 ? 1f : 0f;
                    f.sprite(tex, side > 0 ? tl : tr, side > 0 ? tr : tl, side > 0 ? br : bl, side > 0 ? bl : br, u0, 0f, u1, 1f, 0xFFFFFFFF);
                }
            }
        }
    }

    private static final double[] MY_PET = new double[4]; // x, y, z, last time
    private static final java.util.Map<java.util.UUID, double[]> OTHER_PETS = new java.util.HashMap<>();

    private static void drawPet(WorldDraw.Frame f, CosmeticArt.Design d, LocalPlayer p, double x, double y, double z, double t) {
        if (!petPlaced) MY_PET[3] = 0;
        petPlaced = true;
        followPet(f, d, p, x, y, z, t, MY_PET);
    }

    /** Moves a pet smoothly towards its place next to the player's shoulder and draws it. */
    private static void followPet(WorldDraw.Frame f, CosmeticArt.Design d, net.minecraft.world.entity.player.Player p, double x, double y, double z, double t, double[] st) {
        net.minecraft.resources.Identifier tex = CosmeticTextures.get(d);
        double yaw = Math.toRadians(p.yBodyRot);
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw), bx = Math.sin(yaw), bz = -Math.cos(yaw);
        double tx = x - rx * 0.75 + bx * 0.25, ty = y + p.getBbHeight() + 0.15 + Math.sin(t * 2.4) * 0.08, tz = z - rz * 0.75 + bz * 0.25;
        long now = System.currentTimeMillis();
        double dt = st[3] == 0 ? 0 : Math.min(0.1, (now - st[3]) / 1000.0);
        if (st[3] == 0 || Math.abs(tx - st[0]) + Math.abs(ty - st[1]) + Math.abs(tz - st[2]) > 12) {
            st[0] = tx;
            st[1] = ty;
            st[2] = tz;
        }
        st[3] = now;
        double k = 1 - Math.exp(-dt * 4); // smooth following
        st[0] += (tx - st[0]) * k;
        st[1] += (ty - st[1]) * k;
        st[2] += (tz - st[2]) * k;
        if (tex != null) f.spriteFacing(tex, st[0], st[1], st[2], 0.5, 0.5, 0xFFFFFFFF);
    }

    // ------------------------------------------------------------------ other MelonClient players

    private static final java.util.Map<String, int[]> PARSED = new java.util.HashMap<>();

    /** An outfit line (names in wardrobe order) as indices: cape, wings, aura, hat, orbit. */
    static int[] parse(String line) {
        return PARSED.computeIfAbsent(line, l -> {
            String[] parts = l.split(",", -1);
            String[][] lists = {Capes.NAMES, WINGS, AURAS, HATS, ORBITS, BACKS, PETS, OVERHEADS};
            int[] at = {0, 1, 2, 3, 4, 10, 9, 11}; // where each sits in the outfit line (wardrobe tab order)
            int[] out = new int[lists.length];
            for (int i = 0; i < lists.length; i++)
                if (at[i] < parts.length) out[i] = Math.max(0, java.util.Arrays.asList(lists[i]).indexOf(parts[at[i]].trim()));
            return out;
        });
    }

    /** The HD cosmetics of other players who shared their outfit in users.txt (only on your screen). */
    private static void drawOthers(WorldDraw.Frame f) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !FunConfig.c.showOthersCosmetics) return;
        double t = System.currentTimeMillis() / 1000.0;
        double k = Math.min(1, (System.currentTimeMillis() - tickAt) / 50.0);
        for (net.minecraft.client.player.AbstractClientPlayer o : mc.level.players()) {
            if (o == mc.player || o.isInvisible() || o.distanceToSqr(mc.player) > 64 * 64) continue;
            String line = RkeUsers.outfit(o.getName().getString());
            if (line == null) continue;
            int[] sel = parse(line);
            double x = o.xo + (o.getX() - o.xo) * k, y = o.yo + (o.getY() - o.yo) * k, z = o.zo + (o.getZ() - o.zo) * k;
            CosmeticArt.Design aura = hd(sel[2], AURAS_CLASSIC, CosmeticArt.AURAS);
            if (aura != null) drawAura(f, aura, x, y, z, t);
            double head = y + o.getBbHeight() + 0.02 + (o.isCrouching() ? -0.05 : 0);
            CosmeticArt.Design orbit = hd(sel[4], ORBITS_CLASSIC, CosmeticArt.ORBITS);
            if (orbit != null) drawOrbit(f, orbit, x, head, z, t);
            CosmeticArt.Design hat = hd(sel[3], HATS_CLASSIC, CosmeticArt.HATS);
            if (hat != null) drawHat(f, hat, o, x, head, z, t);
            CosmeticArt.Design wings = hd(sel[1], WINGS_CLASSIC, CosmeticArt.WINGS);
            if (wings != null) drawWings(f, wings, o, x, y, z, t);
            CosmeticArt.Design back = hd(sel[5], BACKS_CLASSIC, CosmeticArt.BACKS);
            if (back != null) drawBack(f, back, o, x, y, z);
            CosmeticArt.Design pet = hd(sel[6], PETS_CLASSIC, CosmeticArt.PETS);
            if (pet != null) {
                double[] st = OTHER_PETS.computeIfAbsent(o.getUUID(), u -> new double[]{x, y + 2, z, 0});
                followPet(f, pet, o, x, y, z, t, st);
            }
            CosmeticArt.Design oh = hd(sel[7], OVERHEADS_CLASSIC, CosmeticArt.OVERHEADS);
            if (oh != null) drawOverhead(f, oh, x, head, z, t);
        }
        if (OTHER_PETS.size() > 40) OTHER_PETS.clear();
    }

    private static void drawBack(WorldDraw.Frame f, CosmeticArt.Design d, net.minecraft.world.entity.player.Player p, double x, double y, double z) {
        net.minecraft.resources.Identifier tex = CosmeticTextures.get(d);
        if (tex == null) return;
        double yaw = Math.toRadians(p.yBodyRot);
        double bx = Math.sin(yaw), bz = -Math.cos(yaw); // backwards
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw); // to the right
        int st = d.style();
        boolean flat = st == CosmeticArt.K_SHIELD || st == CosmeticArt.K_ROUNDSHIELD || st == CosmeticArt.K_BACKPACK || st == CosmeticArt.K_JETPACK;
        double ang = flat ? 0 : Math.toRadians(35);
        double h = flat ? 0.95 : 1.35, w = h / 2;
        double hgt = p.getBbHeight();
        double cy = y + hgt * (p.isCrouching() ? 0.5 : 0.56);
        double off = flat ? 0.17 : 0.2;
        double cx = x + bx * off, cz = z + bz * off;
        // the item's up and right directions in the plane of the back
        double ux = rx * Math.sin(ang), uy = Math.cos(ang), uz = rz * Math.sin(ang);
        double qx = rx * Math.cos(ang), qy = -Math.sin(ang), qz = rz * Math.cos(ang);
        double[] tl = {cx - qx * w / 2 + ux * h / 2, cy - qy * w / 2 + uy * h / 2, cz - qz * w / 2 + uz * h / 2};
        double[] tr = {cx + qx * w / 2 + ux * h / 2, cy + qy * w / 2 + uy * h / 2, cz + qz * w / 2 + uz * h / 2};
        double[] br = {cx + qx * w / 2 - ux * h / 2, cy + qy * w / 2 - uy * h / 2, cz + qz * w / 2 - uz * h / 2};
        double[] bl = {cx - qx * w / 2 - ux * h / 2, cy - qy * w / 2 - uy * h / 2, cz - qz * w / 2 - uz * h / 2};
        f.sprite(tex, tl, tr, br, bl, 0f, 0f, 1f, 1f, 0xFFFFFFFF);
    }

    private static void drawOverhead(WorldDraw.Frame f, CosmeticArt.Design d, double x, double head, double z, double t) {
        net.minecraft.resources.Identifier tex = CosmeticTextures.get(d);
        if (tex == null) return;
        double cy = head + 0.75 + Math.sin(t * 1.6) * 0.04;
        f.spriteFacing(tex, x, cy, z, 0.9, 0.675, 0xFFFFFFFF);
        int st = d.style();
        boolean rain = st == CosmeticArt.OH_RAIN || st == CosmeticArt.OH_STORM, snow = st == CosmeticArt.OH_SNOW;
        if (!rain && !snow) return;
        int col = (rain ? d.pal()[st == CosmeticArt.OH_STORM ? 1 : 2] : 0xFFFFFF);
        double bottom = cy - 0.12;
        for (int i = 0; i < 14; i++) {
            double h1 = CapeArt.hash(i, 1, 77), h2 = CapeArt.hash(i, 2, 77), h3 = CapeArt.hash(i, 3, 77);
            double speed = rain ? 1.6 : 0.45;
            double phase = (t * speed + h1) % 1.0;
            double dx = (h2 - 0.5) * 0.6, dz = (h3 - 0.5) * 0.6;
            if (snow) {
                dx += Math.sin(t * 2 + i) * 0.05;
                dz += Math.cos(t * 1.7 + i) * 0.05;
            }
            double py = bottom - phase * 0.9;
            int a = (int) (200 * Math.min(1, (1 - phase) * 3));
            int c = (a << 24) | (col & 0xFFFFFF);
            if (rain) f.box(x + dx - 0.008, py - 0.09, z + dz - 0.008, x + dx + 0.008, py, z + dz + 0.008, c, false);
            else f.box(x + dx - 0.02, py - 0.02, z + dz - 0.02, x + dx + 0.02, py + 0.02, z + dz + 0.02, c, false);
        }
        if (st == CosmeticArt.OH_STORM && (t % 3.0) < 0.12) { // a flash now and then
            f.box(x - 0.01, bottom - 0.8, z - 0.01, x + 0.01, bottom, z + 0.01, 0xE0FFF4A0, false);
        }
    }
}
