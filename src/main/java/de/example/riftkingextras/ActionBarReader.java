package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.lang.reflect.Field;

/**
 * Reads the current action bar text straight from the game's HUD object, whichever packet the server used to send it.
 * The field is found by its type (Component) and name (contains "overlay"), so it keeps working when it is renamed.
 * Since 26.x the field lives in Gui.hud (class Hud) instead of Gui, so the objects inside Gui are searched too.
 * As a second source the action bar packets from Fabric's message event are used as well.
 */
final class ActionBarReader {
    private static Field field = null;
    private static Field holderField = null; // e.g. Gui.hud when the text sits in Hud
    private static boolean resolved = false;
    private static String status = "not resolved yet";
    private static String last = "";
    private static int ticks = 0;

    private ActionBarReader() {}

    static String status() {
        return status;
    }

    private static Field overlayField(Class<?> c) {
        for (; c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (f.getType() == Component.class && f.getName().toLowerCase().contains("overlay")) return f;
            }
        }
        return null;
    }

    private static void resolve(Object gui) {
        resolved = true;
        try {
            Field f = overlayField(gui.getClass());
            if (f != null) {
                f.setAccessible(true);
                field = f;
                status = "reading field " + f.getName();
                return;
            }
            for (Field h : gui.getClass().getDeclaredFields()) {      // 26.x: Gui.hud -> Hud.overlayMessageString
                if (h.getType().isPrimitive() || h.getType().getName().startsWith("java.")) continue;
                Field inner = overlayField(h.getType());
                if (inner == null) continue;
                h.setAccessible(true);
                inner.setAccessible(true);
                holderField = h;
                field = inner;
                status = "reading field " + h.getName() + "." + inner.getName();
                return;
            }
        } catch (RuntimeException e) {
            status = "not accessible: " + e.getClass().getSimpleName();
        }
        if (field == null) status = "NOT FOUND (only the message event is used)";
    }

    /** Action bar packets from Fabric's message event (second source, same de-duplication). */
    static void onPacket(Component c) {
        try {
            String plain = ScoreboardModel.plain(c);
            if (plain.isEmpty()) return;
            if (plain.equals(last)) {
                StatsTracker.touchActionBar();
            } else {
                last = plain;
                StatsTracker.onActionBar(plain);
            }
        } catch (RuntimeException ignored) {
        }
    }

    static void register() {
        net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.GAME.register((m, overlay) -> {
            if (overlay) onPacket(m);
        });
    }

    /** Called every client tick (checks every second tick). */
    static void tick(Minecraft mc) {
        if (++ticks % 2 != 0 || mc.player == null) return;
        if (!resolved) resolve(mc.gui);
        if (field == null) return;
        try {
            Object owner = holderField == null ? mc.gui : holderField.get(mc.gui);
            Object value = owner == null ? null : field.get(owner);
            if (!(value instanceof Component)) {
                last = ""; // the action bar is gone: the same text can arrive again later and counts as new
                return;
            }
            if (value instanceof Component c) {
                String plain = ScoreboardModel.plain(c);
                if (plain.isEmpty()) {
                    last = "";
                    return;
                }
                if (plain.equals(last)) {
                    StatsTracker.touchActionBar();
                } else {
                    last = plain;
                    StatsTracker.onActionBar(plain);
                }
            }
        } catch (IllegalAccessException | RuntimeException ignored) {
            // try again next time
        }
    }
}
