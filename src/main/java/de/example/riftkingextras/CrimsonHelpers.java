package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Giant;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Crimson Isle: Kuudra (supply and fuel waypoints, ballista build spots, a danger warning when the floor under you is
 * about to break, a warning when you start DPS without Toxic Arrow Poison) and the Dojo (Discipline: which sword the
 * zombie you look at wants; Force: the zombies that take points away are marked red).
 */
public final class CrimsonHelpers {
    private CrimsonHelpers() {}

    private enum Phase { OTHER, SUPPLIES, DPS, LAIR }

    private static Phase phase = Phase.OTHER;
    private static boolean inKuudra = false;

    static boolean inKuudra() {
        return inKuudra;
    }
    private static String dojo = "";
    private static final List<int[]> SUPPLIES = new ArrayList<>();
    private static final List<int[]> BUILD = new ArrayList<>();
    private static final List<double[]> FORCE_BAD = new ArrayList<>();
    private static int ticks = 0;

    static void init() {
        WorldDraw.register(f -> {
            if (!MiscConfig.crimson) return;
            for (int[] p : SUPPLIES) {
                f.block(p[0], p[1], p[2], phase == Phase.DPS ? 0x60FFDD33 : 0x6055FFFF, true);
                f.beam(p[0], p[1], p[2], phase == Phase.DPS ? 0xFFFFDD33 : 0xFF55FFFF);
            }
            for (int[] p : BUILD) f.block(p[0], p[1], p[2], 0x6055FF55, true);
            for (double[] z : FORCE_BAD) f.box(z[0] - 0.4, z[1], z[2] - 0.4, z[0] + 0.4, z[1] + 2, z[2] + 0.4, 0x60FF3030, true);
        });
    }

    static void onChat(String raw) {
        if (!MiscConfig.crimson || raw == null) return;
        String t = raw.replaceAll("§.", "").trim();
        if (t.startsWith("[NPC] Elle: Talk with me to begin!") || t.startsWith("[NPC] Elle: Okay adventurers, I will go and fish up Kuudra!")) phase = Phase.OTHER;
        if (t.equals("[NPC] Elle: ARGH! All of the supplies fell into the lava! You need to retrieve them quickly!")) phase = Phase.SUPPLIES;
        if (t.equals("[NPC] Elle: Phew! The Ballista is finally ready! It should be strong enough to tank Kuudra's blows now!")) {
            phase = Phase.DPS;
            if (MiscConfig.kuudraArrowPoison && !hasArrowPoison()) Titles.show("poison", "NO TOXIC ARROW POISON!", 0xFFFF5555, 3500, true);
        }
        if (t.equals("[NPC] Elle: POW! SURELY THAT'S IT! I don't think he has any more in him!")) phase = Phase.OTHER;
        if (t.equals("[NPC] Elle: What just happened!? Is this Kuudra's real lair?")) phase = Phase.LAIR;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("^\\s*Test of (\\w+) OBJECTIVES").matcher(raw.replaceAll("§.", ""));
        if (m.find()) dojo = m.group(1);
        if (t.matches("CHALLENGE (?:COMPLETED|FAILED).*")) dojo = "";
    }

    private static boolean hasArrowPoison() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return true;
        var inv = mc.player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            String id = MotesPrices.skyBlockId(inv.getItem(i));
            if ("TOXIC_ARROW_POISON".equals(id)) return true;
        }
        return false;
    }

    static void tick(Minecraft mc) {
        if (!MiscConfig.crimson || mc.player == null || mc.level == null || ++ticks % 5 != 0) return;
        inKuudra = false;
        try {
            ScoreboardReader.Board b = ScoreboardReader.read(mc);
            if (b != null) for (Component l : b.lines()) if (ScoreboardModel.plain(l).toLowerCase(Locale.ROOT).contains("kuudra's hollow")) inKuudra = true;
        } catch (RuntimeException ignored) {
        }
        SUPPLIES.clear();
        BUILD.clear();
        FORCE_BAD.clear();
        if (inKuudra) kuudra(mc);
        else phase = Phase.OTHER;
        if (!dojo.isEmpty()) dojo(mc);
    }

    private static void kuudra(Minecraft mc) {
        var box = mc.player.getBoundingBox().inflate(200);
        if (MiscConfig.kuudraWaypoints && (phase == Phase.SUPPLIES || phase == Phase.DPS)) {
            // supplies and fuel cells are carried by invisible giants; the item sits a bit to the side of them
            for (Giant gi : mc.level.getEntitiesOfClass(Giant.class, box, x -> x.getY() < 67)) {
                double yaw = Math.toRadians(gi.getYRot() + 115);
                SUPPLIES.add(new int[]{(int) Math.floor(gi.getX() + 4.5 * Math.cos(yaw)), 75, (int) Math.floor(gi.getZ() + 4.5 * Math.sin(yaw))});
            }
        }
        if (MiscConfig.kuudraWaypoints) {
            for (ArmorStand a : mc.level.getEntitiesOfClass(ArmorStand.class, box, ArmorStand::hasCustomName)) {
                if (a.getName().getString().contains("SNEAK + PUNCH")) {
                    BlockPos p = a.blockPosition();
                    BUILD.add(new int[]{p.getX(), p.getY(), p.getZ()});
                }
            }
        }
        if (MiscConfig.kuudraDanger) {
            for (int i = 1; i <= 5; i++) {
                String path = BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(mc.player.blockPosition().below(i)).getBlock()).getPath();
                int color = switch (path) {
                    case "green_terracotta" -> 0xFF55AA55;
                    case "lime_terracotta" -> 0xFF80FF20;
                    case "yellow_terracotta" -> 0xFFFFFF55;
                    case "orange_terracotta" -> 0xFFFFAA00;
                    case "pink_terracotta" -> 0xFFFF77CC;
                    case "red_terracotta" -> 0xFFFF3030;
                    default -> 0;
                };
                if (color != 0) {
                    Titles.show("danger", "DANGER", color, 400, false);
                    break;
                }
            }
        }
    }

    private static String material(ItemStack st) {
        String p = BuiltInRegistries.ITEM.getKey(st.getItem()).getPath();
        int i = p.indexOf('_');
        return i < 0 ? p : p.substring(0, i);
    }

    private static void dojo(Minecraft mc) {
        if (dojo.equals("Discipline") && MiscConfig.dojoHelpers) {
            if (mc.hitResult instanceof EntityHitResult ehr && ehr.getEntity() instanceof Mob z && BuiltInRegistries.ENTITY_TYPE.getKey(z.getType()).getPath().contains("zombie")) {
                String helmet = material(z.getItemBySlot(EquipmentSlot.HEAD));
                String sword = switch (helmet) {
                    case "leather" -> "Wooden Sword";
                    case "iron" -> "Iron Sword";
                    case "golden" -> "Golden Sword";
                    case "diamond" -> "Diamond Sword";
                    default -> "";
                };
                if (!sword.isEmpty()) Titles.show("dojo", sword, 0xFFFFFF55, 400, false);
            }
        }
        if (dojo.equals("Force") && MiscConfig.dojoHelpers) {
            for (ArmorStand a : mc.level.getEntitiesOfClass(ArmorStand.class, mc.player.getBoundingBox().inflate(30), ArmorStand::hasCustomName)) {
                String n = a.getName().getString().trim();
                if (n.startsWith("-")) {
                    for (Entity e : mc.level.getEntitiesOfClass(Mob.class, a.getBoundingBox().inflate(1, 3, 1), x -> BuiltInRegistries.ENTITY_TYPE.getKey(x.getType()).getPath().contains("zombie"))) {
                        FORCE_BAD.add(new double[]{e.getX(), e.getY(), e.getZ()});
                    }
                }
            }
        }
    }
}
