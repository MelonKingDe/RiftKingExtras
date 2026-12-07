package de.example.riftkingextras;

import net.minecraft.client.Minecraft;

import java.util.ArrayDeque;

/** A short log of clicks in menus, for /rke clickdebug: shows where a click gets stuck. */
public final class ClickDebug {
    private ClickDebug() {}

    private static final ArrayDeque<String> LINES = new ArrayDeque<>();

    public static void log(String line) {
        try {
            long t = System.currentTimeMillis() % 100000;
            synchronized (LINES) {
                LINES.addLast(String.format(java.util.Locale.ROOT, "%05d %s", t, line));
                while (LINES.size() > 40) LINES.removeFirst();
            }
        } catch (Throwable ignored) {
        }
    }

    public static String dump() {
        StringBuilder sb = new StringBuilder();
        synchronized (LINES) {
            if (LINES.isEmpty()) sb.append("(no clicks in menus yet)\n");
            for (String l : LINES) sb.append(l).append('\n');
        }
        sb.append("--- storage screen ---\n").append(StorageScreen.debugDump()).append('\n');
        try {
            sb.append("--- mods ---\n");
            for (var mod : net.fabricmc.loader.api.FabricLoader.getInstance().getAllMods()) {
                String id = mod.getMetadata().getId();
                if (id.startsWith("fabric") || id.equals("java") || id.equals("minecraft") || id.equals("mixinextras")) continue;
                sb.append(id).append(' ').append(mod.getMetadata().getVersion().getFriendlyString()).append('\n');
            }
        } catch (Throwable ignored) {
        }
        return sb.toString();
    }

    public static String screenName() {
        var s = Minecraft.getInstance().gui.screen();
        return s == null ? "none" : s.getClass().getName().replaceAll("^.*\\.", "");
    }
}
