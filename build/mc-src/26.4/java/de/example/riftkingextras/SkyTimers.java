package de.example.riftkingextras;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Timers that only read what the game shows you:
 * - Forge: open The Forge once, then a HUD counts down every slot and tells you when an item is ready (even later).
 * - Hoppity's Hunt: when a chocolate egg appears or is found (chat), the HUD shows which eggs are up and when the
 *   next of each kind comes (one of each per SkyBlock day, which is 20 minutes).
 */
public final class SkyTimers {
    private SkyTimers() {}

    private static final Pattern DUR = Pattern.compile("(\\d+)\\s*([dhms])");
    private static final Pattern EGG_UP = Pattern.compile("HOPPITY'S HUNT A (?:Chocolate )?(.+?) Egg has appeared");
    private static final Pattern EGG_FOUND = Pattern.compile("HOPPITY'S HUNT You found (?:a |an )?(?:Chocolate )?(.+?) Egg");
    private static final long SB_DAY = 20 * 60 * 1000L;

    /** Egg kind -> {appeared at, found (1/0)}. */
    private static final Map<String, long[]> EGGS = new LinkedHashMap<>();
    private static long lastForgeScan = 0;

    static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof AbstractContainerScreen<?> cs)) return;
            String title = screen.getTitle().getString();
            if (!title.contains("Forge")) return;
            ScreenEvents.afterExtract(screen).register((scr, g) -> { int mx = g.mouseX(); int my = g.mouseY(); float delta = g.partialTicks();
                long now = System.currentTimeMillis();
                if (now - lastForgeScan < 1000) return;
                lastForgeScan = now;
                try {
                    scanForge(cs);
                } catch (RuntimeException ignored) {
                }
            });
        });
        ClientReceiveMessageEvents.GAME.register((m, overlay) -> {
            if (overlay) return;
            try {
                chat(ScoreboardModel.plain(m).trim());
            } catch (RuntimeException ignored) {
            }
        });
    }

    // ------------------------------------------------------------------ forge

    private static void scanForge(AbstractContainerScreen<?> cs) {
        List<String> found = new ArrayList<>();
        long now = System.currentTimeMillis();
        for (Slot s : cs.getMenu().slots) {
            if (s.container == Minecraft.getInstance().player.getInventory()) continue;
            ItemStack st = s.getItem();
            if (st.isEmpty()) continue;
            ItemLore lore = st.get(DataComponents.LORE);
            if (lore == null) continue;
            String name = ScoreboardModel.plain(st.getHoverName()).trim();
            for (Component c : lore.lines()) {
                String line = ScoreboardModel.plain(c).trim();
                if (line.startsWith("Time Remaining")) {
                    String rest = line.substring(line.indexOf(':') + 1).trim();
                    long end = now;
                    if (!rest.toLowerCase(Locale.ROOT).contains("ready") && !rest.toLowerCase(Locale.ROOT).contains("completed")) end = now + duration(rest);
                    found.add(name.replace("|", "/") + "|" + end + "|0");
                    break;
                }
                if (line.contains("Click to Claim") || line.contains("Click to claim") || line.contains("ready to be collected")) {
                    found.add(name.replace("|", "/") + "|" + now + "|1");
                    break;
                }
            }
        }
        // only replace what we know when the menu really showed the forge slots
        if (!found.isEmpty()) {
            FunConfig.c.forgeTimers = found;
            FunConfig.save();
        }
    }

    static long duration(String s) {
        Matcher m = DUR.matcher(s.toLowerCase(Locale.ROOT));
        long ms = 0;
        while (m.find()) {
            long n = Long.parseLong(m.group(1));
            ms += switch (m.group(2)) {
                case "d" -> n * 86_400_000L;
                case "h" -> n * 3_600_000L;
                case "m" -> n * 60_000L;
                default -> n * 1000L;
            };
        }
        return ms;
    }

    /** Called every frame from the HUD: tells you once when a forge item is ready. */
    private static void checkForgeReady() {
        List<String> list = FunConfig.c.forgeTimers;
        if (list == null || list.isEmpty()) return;
        long now = System.currentTimeMillis();
        boolean changed = false;
        for (int i = 0; i < list.size(); i++) {
            String[] p = list.get(i).split("\\|");
            if (p.length < 3 || !p[2].equals("0")) continue;
            long end = parseLong(p[1]);
            if (end > now) continue;
            list.set(i, p[0] + "|" + end + "|1");
            changed = true;
            if (FunConfig.c.forgeNotify) {
                Titles.show("forge", p[0] + " is ready in the Forge", 0xFFFFAA00, 3000, true);
                try {
                    Minecraft.getInstance().getSoundManager().play(de.example.riftkingextras.compat.Sounds.forUI(SoundEvents.ANVIL_USE, 1.4f, 0.5f));
                } catch (Throwable ignored) {
                }
            }
        }
        if (changed) FunConfig.save();
    }

    private static long parseLong(String s) {
        try {
            return Long.parseLong(s.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // ------------------------------------------------------------------ hoppity

    private static void chat(String plain) {
        if (!plain.startsWith("HOPPITY'S HUNT")) return;
        long now = System.currentTimeMillis();
        Matcher m = EGG_UP.matcher(plain);
        if (m.find()) {
            EGGS.put(m.group(1).trim(), new long[]{now, 0});
            return;
        }
        m = EGG_FOUND.matcher(plain);
        if (m.find()) {
            String kind = m.group(1).trim();
            long[] e = EGGS.get(kind);
            if (e == null) EGGS.put(kind, new long[]{now, 1});
            else e[1] = 1;
        }
    }

    // ------------------------------------------------------------------ HUD

    static void render(GuiGraphicsExtractor g, Minecraft mc, int[] used) {
        checkForgeReady();
        List<String> lines = new ArrayList<>();
        long now = System.currentTimeMillis();
        if (FunConfig.c.forgeHud && FunConfig.c.forgeTimers != null && !FunConfig.c.forgeTimers.isEmpty() && SkyBlockState.onSkyBlock) {
            lines.add("§6Forge");
            for (String entry : FunConfig.c.forgeTimers) {
                String[] p = entry.split("\\|");
                if (p.length < 2) continue;
                long left = parseLong(p[1]) - now;
                String name = mc.font.plainSubstrByWidth(p[0], 110);
                lines.add("§f" + name + ": " + (left <= 0 ? "§aReady" : "§e" + fmt(left)));
            }
        }
        if (FunConfig.c.hoppityHud && !EGGS.isEmpty() && SkyBlockState.onSkyBlock) {
            lines.add("§dHoppity's Hunt");
            for (Map.Entry<String, long[]> e : EGGS.entrySet()) {
                long[] v = e.getValue();
                long next = v[0] + SB_DAY;
                while (next < now) next += SB_DAY; // eggs come back every SkyBlock day
                boolean upNow = now - v[0] < SB_DAY && v[1] == 0;
                String state = upNow ? "§aUp now" : "§7next in §e" + fmt(next - now);
                lines.add("§f" + e.getKey() + ": " + state);
            }
        }
        if (lines.isEmpty()) return;
        int w = 0;
        for (String l : lines) w = Math.max(w, mc.font.width(l));
        int h = lines.size() * 10 + 6;
        int corner = Math.max(0, Math.min(3, FunConfig.c.qTimersCorner));
        int[] p = FunHud.corner(g, corner, w + 8, h, used[corner]);
        ClientSettingsScreen.fillRound(g, p[0], p[1], p[0] + w + 8, p[1] + h, 3, 0x90101519);
        for (int i = 0; i < lines.size(); i++) g.text(mc.font, lines.get(i), p[0] + 4, p[1] + 4 + i * 10, 0xFFFFFFFF, true);
        used[corner] += h + 4;
    }

    static String fmt(long ms) {
        long s = Math.max(0, ms / 1000);
        long d = s / 86400, h = s % 86400 / 3600, m = s % 3600 / 60, sec = s % 60;
        if (d > 0) return d + "d " + h + "h";
        if (h > 0) return h + "h " + m + "m";
        return m + ":" + String.format(Locale.ROOT, "%02d", sec);
    }
}
