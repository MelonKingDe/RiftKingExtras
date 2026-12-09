package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

import java.util.ArrayList;
import java.util.List;

/** Client-side cosmetics on your own player: hats (third person), a glowing aura ring, orbiting melons and footprints. */
public final class Wearables {
    private Wearables() {}

    static final String[] HATS = {"Off", "Halo", "Crown", "Melon hat", "Top hat", "Party hat", "Rift horns"};
    static final String[] AURAS = {"Off", "Rainbow", "Melon", "Fire", "Ice", "Void"};
    static final String[] ORBITS = {"Off", "Melons", "Stars", "Rift shards"};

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
            f.box(fp[0] - Math.abs(ca) - 0.04, fp[1], fp[2] - Math.abs(sa) - 0.04, fp[0] + Math.abs(ca) + 0.04, fp[1] + 0.005, fp[2] + Math.abs(sa) + 0.04, (a << 24) | 0x2A1E14, false);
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
                    default -> i % 2 == 0 ? 0x8A4FD8 : 0x2A1050;
                };
                f.box(ax - 0.035, ay, az - 0.035, ax + 0.035, ay + 0.07, az + 0.035, 0xC0000000 | c, false);
            }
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
                } else
                    f.box(ox - s * 0.5, oy - s * 1.3, oz - s * 0.5, ox + s * 0.5, oy + s * 1.3, oz + s * 0.5, 0xE0A070FF, false);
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
            default -> {
            }
        }
    }
}
