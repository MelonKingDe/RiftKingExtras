package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.decoration.ArmorStand;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A health bar over every SkyBlock mob whose name shows its health (green, then yellow, then red). */
public final class HealthBars {
    private HealthBars() {}

    private static final Pattern HP = Pattern.compile("([\\d.,]+[kKmMbB]?)/([\\d.,]+[kKmMbB]?)❤");
    private static final List<double[]> BARS = new ArrayList<>(); // x, y, z, fraction
    private static int ticks = 0;

    static void init() {
        WorldDraw.register(f -> {
            if (!MiscConfig.healthBars) return;
            for (double[] b : BARS) {
                double frac = b[3];
                int color = frac > 0.5 ? 0xE055E055 : frac > 0.25 ? 0xE0E8D040 : 0xE0E04040;
                f.billboard(b[0], b[1], b[2], 1.0, 0.1, 0, 1, 0xB0101010, false);
                f.billboard(b[0], b[1], b[2], 1.0, 0.1, 0, frac, color, false);
            }
        });
    }

    private static double parse(String s) {
        s = s.replace(",", "");
        double mul = 1;
        char last = Character.toLowerCase(s.charAt(s.length() - 1));
        if (last == 'k') mul = 1e3;
        else if (last == 'm') mul = 1e6;
        else if (last == 'b') mul = 1e9;
        if (mul > 1) s = s.substring(0, s.length() - 1);
        return Double.parseDouble(s) * mul;
    }

    static void tick(Minecraft mc) {
        if (++ticks % 2 != 0) return;
        BARS.clear();
        if (!MiscConfig.healthBars || mc.player == null || mc.level == null || !SkyBlockState.onSkyBlock) return;
        for (ArmorStand a : mc.level.getEntitiesOfClass(ArmorStand.class, mc.player.getBoundingBox().inflate(32), x -> x.isInvisible() && x.hasCustomName())) {
            String n = a.getName().getString();
            Matcher m = HP.matcher(n);
            if (!m.find()) continue;
            try {
                double cur = parse(m.group(1)), max = parse(m.group(2));
                if (max <= 0) continue;
                BARS.add(new double[]{a.getX(), a.getY() + a.getBbHeight() + 0.55, a.getZ(), Math.max(0, Math.min(1, cur / max))});
            } catch (RuntimeException ignored) {
            }
        }
    }
}
