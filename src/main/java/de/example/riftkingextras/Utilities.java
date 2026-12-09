package de.example.riftkingextras;

import net.fabricmc.fabric.api.event.client.player.ClientPlayerBlockBreakEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Useful little things: coordinates, RAM and activity HUDs, a to-do list, notes, a coordinate pointer, hotbar numbers,
 * held item count, alarms, pomodoro, inventory-full warning, low-HP heartbeat, screenshot shutter and handy commands.
 */
public final class Utilities {
    private Utilities() {}

    private static final Random R = new Random();

    private static void out(String s) {
        ChatOut.send(Component.literal("§a[Melon] §7" + s));
    }

    static void init() {
        ClientPlayerBlockBreakEvents.AFTER.register((level, player, pos, state) -> blocks++);
    }

    // ------------------------------------------------------------------ counters

    private static double walked = 0, lx, ly, lz;
    private static int blocks = 0, deaths = 0, jumps = 0;
    private static boolean wasDead = false, wasOnGround = true, primed = false;
    private static final long SESSION = System.currentTimeMillis();

    // shutter / heartbeat / alarm / pomodoro state
    private static boolean shotDown = false;
    private static long shutterAt = 0, nextBeat = 0;

    static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null) { primed = false; return; }
        if (!primed) { lx = p.getX(); ly = p.getY(); lz = p.getZ(); primed = true; }
        double dx = p.getX() - lx, dz = p.getZ() - lz;
        double d = Math.sqrt(dx * dx + dz * dz);
        if (d < 3) walked += d;
        if (wasOnGround && !p.onGround() && p.getY() > ly + 0.01 && !p.isInWater()) jumps++;
        wasOnGround = p.onGround();
        lx = p.getX(); ly = p.getY(); lz = p.getZ();
        boolean dead = p.isDeadOrDying();
        if (dead && !wasDead) deaths++;
        wasDead = dead;

        // screenshot shutter
        boolean shot = mc.options.keyScreenshot.isDown();
        if (shot && !shotDown && FunConfig.c.shutter) {
            shutterAt = System.currentTimeMillis();
            FunEffects.sound(SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 1.6f, 0.7f);
        }
        shotDown = shot;

        // heartbeat at low health
        long now = System.currentTimeMillis();
        if (FunConfig.c.heartbeat && !dead && p.getHealth() / p.getMaxHealth() < 0.25f && now > nextBeat) {
            nextBeat = now + 900;
            FunEffects.sound(SoundEvents.WARDEN_HEARTBEAT, 1.0f, 0.8f);
        }

        // alarm
        if (alarm != null) {
            LocalTime t = LocalTime.now();
            if (t.getHour() == alarm.getHour() && t.getMinute() == alarm.getMinute()) {
                Titles.show("alarm", "⏰ " + (alarmText.isEmpty() ? "Alarm!" : alarmText), 0xFFFFD84A, 6000, false);
                FunEffects.sound(SoundEvents.BELL_BLOCK, 1.0f, 1f);
                out("Alarm: " + alarm + (alarmText.isEmpty() ? "" : " – " + alarmText));
                alarm = null;
            }
        }

        // pomodoro
        if (pomoEnd > 0 && now >= pomoEnd) {
            pomoWork = !pomoWork;
            if (pomoWork) pomoRounds++;
            pomoEnd = now + (pomoWork ? 25 : (pomoRounds % 4 == 0 ? 15 : 5)) * 60_000L;
            Titles.show("pomodoro", pomoWork ? "Focus time! 25 min" : "Break time! " + (pomoRounds % 4 == 0 ? 15 : 5) + " min", pomoWork ? 0xFFFF5F73 : 0xFF2BD67B, 4000, false);
            FunEffects.sound(SoundEvents.NOTE_BLOCK_CHIME.value(), pomoWork ? 1.0f : 1.4f, 1f);
        }

        // coordinate pointer: arrived?
        if (gotoX != Integer.MIN_VALUE) {
            double gx = gotoX + 0.5 - p.getX(), gz = gotoZ + 0.5 - p.getZ();
            if (gx * gx + gz * gz < 9) {
                Titles.show("goto", "You have arrived!", 0xFF2BD67B, 2500, true);
                gotoX = Integer.MIN_VALUE;
            }
        }
    }

    // ------------------------------------------------------------------ HUDs (share the corners with FunHud)

    static void render(GuiGraphicsExtractor g, Minecraft mc, int[] used) {
        LocalPlayer p = mc.player;
        Font font = mc.font;
        if (FunConfig.c.coordsHud) used[FunConfig.c.coordsCorner] += coords(g, mc, p, used[FunConfig.c.coordsCorner]) + 4;
        if (FunConfig.c.ramHud) used[FunConfig.c.ramCorner] += ram(g, font, used[FunConfig.c.ramCorner]) + 4;
        if (FunConfig.c.activityHud) used[FunConfig.c.activityCorner] += activity(g, font, used[FunConfig.c.activityCorner]) + 4;
        if (FunConfig.c.todoHud && !FunConfig.c.todos.isEmpty()) used[FunConfig.c.todoCorner] += todo(g, font, used[FunConfig.c.todoCorner]) + 4;
        if (gotoX != Integer.MIN_VALUE) pointer(g, mc, p);
        if (pomoEnd > 0) pomodoroHud(g, font);
        if (FunConfig.c.hotbarNumbers) hotbarNumbers(g, font);
        if (FunConfig.c.heldCount) heldCount(g, font, p);
        if (FunConfig.c.invFull) invFull(g, font, p);
        long age = System.currentTimeMillis() - shutterAt;
        if (age < 350) {
            int a = (int) (0xC0 * (1 - age / 350.0));
            g.fill(0, 0, g.guiWidth(), g.guiHeight(), (a << 24) | 0xFFFFFF);
        }
    }

    private static int lines(GuiGraphicsExtractor g, Font font, int corner, int slot, List<String> ls, int[] colors) {
        int w = 0;
        for (String s : ls) w = Math.max(w, font.width(s));
        w += 10;
        int h = ls.size() * 10 + 6;
        int[] pos = FunHud.corner(g, corner, w, h, slot);
        TrackerHud.rrect(g, pos[0], pos[1], pos[0] + w, pos[1] + h, 0xB0101418);
        TrackerHud.border(g, pos[0], pos[1], pos[0] + w, pos[1] + h, (Theme.accent() & 0xFFFFFF) | 0x90000000);
        for (int i = 0; i < ls.size(); i++) g.text(font, ls.get(i), pos[0] + 5, pos[1] + 4 + i * 10, colors[Math.min(i, colors.length - 1)], false);
        return h;
    }

    private static final String[] FACING = {"South (+Z)", "South-West", "West (-X)", "North-West", "North (-Z)", "North-East", "East (+X)", "South-East"};

    private static int coords(GuiGraphicsExtractor g, Minecraft mc, LocalPlayer p, int slot) {
        List<String> ls = new ArrayList<>();
        ls.add(String.format(Locale.ROOT, "XYZ  %.1f / %.1f / %.1f", p.getX(), p.getY(), p.getZ()));
        int dir = (int) Math.floorMod(Math.round(p.getYRot() / 45f), 8);
        ls.add("Facing  " + FACING[dir]);
        try {
            String b = mc.level.getBiome(p.blockPosition()).getRegisteredName();
            b = b.substring(b.indexOf(':') + 1).replace('_', ' ');
            ls.add("Biome  " + b);
        } catch (Throwable ignored) {
        }
        return lines(g, mc.font, FunConfig.c.coordsCorner, slot, ls, new int[]{0xFFFFFFFF, 0xFFB0B0B0});
    }

    private static int ram(GuiGraphicsExtractor g, Font font, int slot) {
        Runtime rt = Runtime.getRuntime();
        long used = (rt.totalMemory() - rt.freeMemory()) >> 20, max = rt.maxMemory() >> 20;
        int w = 90, h = 24;
        int[] pos = FunHud.corner(g, FunConfig.c.ramCorner, w, h, slot);
        TrackerHud.rrect(g, pos[0], pos[1], pos[0] + w, pos[1] + h, 0xB0101418);
        g.text(font, "RAM " + used + " / " + max + " MB", pos[0] + 5, pos[1] + 4, 0xFFFFFFFF, false);
        double k = Math.min(1, used / (double) max);
        g.fill(pos[0] + 5, pos[1] + 16, pos[0] + w - 5, pos[1] + 19, 0x50FFFFFF);
        g.fill(pos[0] + 5, pos[1] + 16, pos[0] + 5 + (int) ((w - 10) * k), pos[1] + 19, k < 0.7 ? 0xFF2BD67B : k < 0.9 ? 0xFFFFD24A : 0xFFFF5A6E);
        return h;
    }

    private static int activity(GuiGraphicsExtractor g, Font font, int slot) {
        long min = (System.currentTimeMillis() - SESSION) / 60000;
        List<String> ls = List.of("This session (" + min / 60 + "h " + min % 60 + "m)",
                "Walked  " + (walked >= 1000 ? String.format(Locale.ROOT, "%.2f km", walked / 1000) : (int) walked + " m"),
                "Jumps  " + jumps, "Kills  " + KillEffects.kills, "Blocks broken  " + blocks, "Deaths  " + deaths);
        return lines(g, font, FunConfig.c.activityCorner, slot, ls, new int[]{Theme.accent(), 0xFFE0E0E0});
    }

    private static int todo(GuiGraphicsExtractor g, Font font, int slot) {
        List<String> ls = new ArrayList<>();
        ls.add("To do");
        for (int i = 0; i < Math.min(8, FunConfig.c.todos.size()); i++) ls.add("☐ " + FunConfig.c.todos.get(i));
        if (FunConfig.c.todos.size() > 8) ls.add("+" + (FunConfig.c.todos.size() - 8) + " more");
        return lines(g, font, FunConfig.c.todoCorner, slot, ls, new int[]{Theme.accent(), 0xFFE0E0E0});
    }

    // ------------------------------------------------------------------ coordinate pointer

    private static int gotoX = Integer.MIN_VALUE, gotoZ;

    static String go(int x, int z) {
        gotoX = x;
        gotoZ = z;
        return "Pointing to " + x + " / " + z + ". /mc goto clear to stop.";
    }

    static String goClear() {
        gotoX = Integer.MIN_VALUE;
        return "Pointer cleared.";
    }

    private static void pointer(GuiGraphicsExtractor g, Minecraft mc, LocalPlayer p) {
        double dx = gotoX + 0.5 - p.getX(), dz = gotoZ + 0.5 - p.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        double target = Math.toDegrees(Math.atan2(-dx, dz));
        double rel = Math.toRadians(((target - p.getYRot()) % 360 + 540) % 360 - 180);
        int cx = g.guiWidth() / 2, cy = 46;
        for (int i = 0; i < 12; i++) {
            int x = cx + (int) Math.round(Math.sin(rel) * i), y = cy - (int) Math.round(Math.cos(rel) * i);
            g.fill(x - 1, y - 1, x + 2, y + 2, Theme.accent());
        }
        int tx = cx + (int) Math.round(Math.sin(rel) * 12), ty = cy - (int) Math.round(Math.cos(rel) * 12);
        g.fill(tx - 2, ty - 2, tx + 3, ty + 3, 0xFFFFFFFF);
        String s = (int) dist + " m  →  " + gotoX + " / " + gotoZ;
        g.text(mc.font, s, cx - mc.font.width(s) / 2, cy + 16, 0xFFE0E0E0, true);
    }

    // ------------------------------------------------------------------ hotbar bits

    private static void hotbarNumbers(GuiGraphicsExtractor g, Font font) {
        int x0 = g.guiWidth() / 2 - 91, y = g.guiHeight() - 22;
        for (int i = 0; i < 9; i++) g.text(font, String.valueOf(i + 1), x0 + i * 20 + 3, y + 2, 0x90FFFFFF, true);
    }

    private static void heldCount(GuiGraphicsExtractor g, Font font, LocalPlayer p) {
        ItemStack held = p.getMainHandItem();
        if (held.isEmpty() || held.getMaxStackSize() <= 1) return;
        int total = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (!s.isEmpty() && ItemStack.isSameItemSameComponents(s, held)) total += s.getCount();
        }
        if (total <= held.getCount()) return;
        String s = "Σ " + total;
        int x = g.guiWidth() / 2 + 96, y = g.guiHeight() - 14;
        g.text(font, s, x, y, 0xFFE0E0E0, true);
    }

    private static void invFull(GuiGraphicsExtractor g, Font font, LocalPlayer p) {
        for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).isEmpty()) return;
        String s = "Inventory full!";
        int a = (int) (180 + 75 * Math.sin(System.currentTimeMillis() / 200.0));
        g.text(font, s, g.guiWidth() / 2 - font.width(s) / 2, g.guiHeight() - 72, (a << 24) | 0xFF5A6E, true);
    }

    // ------------------------------------------------------------------ alarm + pomodoro

    private static LocalTime alarm = null;
    private static String alarmText = "";

    static String setAlarm(String time, String text) {
        try {
            String[] p = time.split(":");
            alarm = LocalTime.of(Integer.parseInt(p[0]), Integer.parseInt(p[1]));
            alarmText = text == null ? "" : text;
            return "Alarm set for " + alarm + (alarmText.isEmpty() ? "" : " (" + alarmText + ")") + ".";
        } catch (Exception e) {
            return "Use: /mc alarm HH:MM [text]";
        }
    }

    private static long pomoEnd = 0;
    private static boolean pomoWork = true;
    private static int pomoRounds = 1;

    static String pomodoro(boolean start) {
        if (!start) {
            pomoEnd = 0;
            return "Pomodoro stopped.";
        }
        pomoWork = true;
        pomoRounds = 1;
        pomoEnd = System.currentTimeMillis() + 25 * 60_000L;
        Titles.show("pomodoro", "Focus time! 25 min", 0xFFFF5F73, 3000, true);
        return "Pomodoro started: 25 min focus, 5 min break (15 after every 4th). /mc pomodoro stop";
    }

    private static void pomodoroHud(GuiGraphicsExtractor g, Font font) {
        long left = Math.max(0, pomoEnd - System.currentTimeMillis());
        String s = (pomoWork ? "🍅 Focus " : "☕ Break ") + String.format("%d:%02d", left / 60000, left / 1000 % 60);
        s = s.replace("🍅", "●");
        int w = font.width(s) + 10, x = (g.guiWidth() - w) / 2, y = g.guiHeight() - 88;
        TrackerHud.rrect(g, x, y, x + w, y + 14, 0xB0101418);
        g.text(font, s, x + 5, y + 3, pomoWork ? 0xFFFF8090 : 0xFF2BD67B, false);
    }

    // ------------------------------------------------------------------ commands

    static void copyCoords() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        String s = p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ();
        Minecraft.getInstance().keyboardHandler.setClipboard(s);
        out("Copied: §f" + s);
    }

    static void open(String url) {
        try {
            net.minecraft.util.Util.getPlatform().openUri(java.net.URI.create(url));
            out("Opening §f" + url);
        } catch (Throwable t) {
            out("Could not open " + url);
        }
    }

    static String enc(String s) {
        return java.net.URLEncoder.encode(s.trim(), java.nio.charset.StandardCharsets.UTF_8);
    }

    static void choose(String list) {
        String[] opts = list.split("\\s*[,|]\\s*|\\s+or\\s+");
        List<String> l = new ArrayList<>();
        for (String o : opts) if (!o.isBlank()) l.add(o.trim());
        if (l.size() < 2) { out("Use: /mc choose pizza, pasta, sushi"); return; }
        String pick = l.get(R.nextInt(l.size()));
        Titles.show("fun", pick, Theme.accent(), 2000, false);
        out("I choose: §e" + pick);
    }

    static void teams(int n, String names) {
        List<String> l = new ArrayList<>();
        for (String s : names.split("[,\\s]+")) if (!s.isBlank()) l.add(s);
        if (n < 2 || l.size() < n) { out("Use: /mc teams 2 Alice Bob Carl Dana"); return; }
        Collections.shuffle(l, R);
        for (int t = 0; t < n; t++) {
            StringBuilder sb = new StringBuilder();
            for (int i = t; i < l.size(); i += n) sb.append(sb.length() > 0 ? ", " : "").append(l.get(i));
            out("Team " + (t + 1) + ": §f" + sb);
        }
    }

    static void color(String hex) {
        String h = hex.replace("#", "");
        try {
            int rgb = Integer.parseInt(h, 16);
            ChatOut.send(Component.literal("§a[Melon] §7#" + h.toUpperCase(Locale.ROOT) + " ").append(Component.literal("████████").withColor(rgb))
                    .append(Component.literal(" §7rgb(" + (rgb >> 16 & 255) + ", " + (rgb >> 8 & 255) + ", " + (rgb & 255) + ")")));
        } catch (Exception e) {
            out("Use: /mc color FF8800");
        }
    }

    static void uuid(String name) {
        Thread t = new Thread(() -> {
            try {
                String u = Stalker.uuidOf(name);
                Minecraft.getInstance().execute(() -> {
                    if (u == null) { out("Player not found."); return; }
                    Minecraft.getInstance().keyboardHandler.setClipboard(u);
                    out(name + ": §f" + u + " §8(copied)");
                });
            } catch (Exception e) {
                Minecraft.getInstance().execute(() -> out("Could not look up " + name + "."));
            }
        }, "MelonClient-uuid");
        t.setDaemon(true);
        t.start();
    }

    static void todo(String action, String text) {
        List<String> l = FunConfig.c.todos;
        switch (action) {
            case "add" -> { if (!text.isBlank()) { l.add(text.trim()); out("Added: §f" + text.trim()); } }
            case "done", "remove" -> {
                try {
                    int i = Integer.parseInt(text.trim()) - 1;
                    out("Done: §m" + l.remove(i));
                    FunEffects.sound(SoundEvents.PLAYER_LEVELUP, 1.6f, 0.5f);
                } catch (Exception e) { out("Use: /mc todo done <number>"); }
            }
            case "clear" -> { l.clear(); out("To-do list cleared."); }
            default -> {
                if (l.isEmpty()) out("Your to-do list is empty. /mc todo add <text>");
                for (int i = 0; i < l.size(); i++) out((i + 1) + ". §f" + l.get(i));
            }
        }
        FunConfig.save();
    }

    static void note(String action, String text) {
        List<String> l = FunConfig.c.notes;
        switch (action) {
            case "add" -> { if (!text.isBlank()) { l.add(text.trim()); out("Note saved (#" + l.size() + ")."); } }
            case "remove" -> {
                try { l.remove(Integer.parseInt(text.trim()) - 1); out("Note removed."); } catch (Exception e) { out("Use: /mc note remove <number>"); }
            }
            case "clear" -> { l.clear(); out("All notes removed."); }
            default -> {
                if (l.isEmpty()) out("No notes. /mc note add <text>");
                for (int i = 0; i < l.size(); i++) out("§e#" + (i + 1) + " §f" + l.get(i));
            }
        }
        FunConfig.save();
    }
}
