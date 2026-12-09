package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/**
 * Mob highlights: your own slayer boss gets a box (found by its "Spawned by: you" tag), and in dungeons the starred
 * mobs (the ones that count for score) are boxed too.
 */
public final class MobHighlight {
    private MobHighlight() {}

    private static final List<double[]> BOXES = new ArrayList<>(); // minX, minY, minZ, maxX, maxY, maxZ, color
    private static int ticks = 0;

    static void init() {
        WorldDraw.register(f -> {
            for (double[] b : BOXES) f.box(b[0], b[1], b[2], b[3], b[4], b[5], (int) (long) b[6], true);
        });
    }

    private static LivingEntity below(Minecraft mc, ArmorStand tag) {
        AABB area = new AABB(tag.getX() - 1, tag.getY() - 4, tag.getZ() - 1, tag.getX() + 1, tag.getY(), tag.getZ() + 1);
        LivingEntity best = null;
        double bd = Double.MAX_VALUE;
        for (LivingEntity e : mc.level.getEntitiesOfClass(LivingEntity.class, area, x -> !(x instanceof ArmorStand) && x != mc.player && x.isAlive())) {
            double d = e.distanceToSqr(tag);
            if (d < bd) {
                bd = d;
                best = e;
            }
        }
        return best;
    }

    private static void add(LivingEntity e, int color) {
        AABB b = e.getBoundingBox();
        BOXES.add(new double[]{b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, color});
    }

    static void tick(Minecraft mc) {
        if (++ticks % 4 != 0) return;
        BOXES.clear();
        if (mc.player == null || mc.level == null || !SkyBlockState.onSkyBlock) return;
        boolean boss = MiscConfig.slayer && MiscConfig.slayerBossBox && SlayerHelper.fighting();
        boolean stars = MiscConfig.dungeons && MiscConfig.starredMobs && DungeonScore.inDungeon();
        if (!boss && !stars) return;
        String me = mc.player.getName().getString();
        for (ArmorStand a : mc.level.getEntitiesOfClass(ArmorStand.class, mc.player.getBoundingBox().inflate(40), ArmorStand::hasCustomName)) {
            String n = a.getName().getString();
            if (boss && n.contains("Spawned by") && n.contains(me)) {
                LivingEntity e = below(mc, a);
                if (e != null) add(e, 0x50FF3030);
            } else if (stars && n.contains("✯")) {
                LivingEntity e = below(mc, a);
                if (e != null) add(e, 0x40FFD24A);
            }
        }
    }
}
