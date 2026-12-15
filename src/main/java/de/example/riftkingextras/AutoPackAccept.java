package de.example.riftkingextras;

import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;

import java.lang.reflect.Field;

/**
 * Accepts server resource packs automatically ("This server requires the use of a custom resource pack" -> Proceed):
 * the current server is set to "Server Resource Packs: Enabled", so Minecraft accepts by itself, and if the
 * confirm screen still opens it is answered with Proceed right away.
 */
final class AutoPackAccept {
    private AutoPackAccept() {}

    /** The connection we already released the packs for (Minecraft only does that when the connection starts). */
    private static Object allowedFor = null;

    static void tick(Minecraft mc) {
        if (!MiscConfig.autoAcceptPacks) return;
        ServerData server = mc.getCurrentServer();
        Object connection = mc.getConnection() != null ? mc.getConnection().getConnection() : null;
        if (connection == null) { allowedFor = null; }
        if (server != null && server.getResourcePackStatus() != ServerData.ServerPackStatus.ENABLED) {
            server.setResourcePackStatus(ServerData.ServerPackStatus.ENABLED);
            allowedFor = null; // switched during this connection: the pack manager still waits for an answer
        }
        // Without this a pack sent later (e.g. when SkyBlock reconfigures) waits forever: "Reconfiguring..." hangs.
        if (server != null && connection != null && allowedFor != connection) {
            try {
                mc.getDownloadedPackSource().allowServerPacks();
            } catch (RuntimeException e) {
                System.err.println("[RiftKingExtras] allowing server packs failed: " + e);
            }
            allowedFor = connection;
        }
        Screen screen = mc.gui.screen();
        if (screen != null && screen.getClass().getName().contains("PackConfirm")) proceed(screen);
    }

    /** Calls the screen's yes/no callback with "yes" (same as clicking Proceed). */
    private static void proceed(Screen screen) {
        for (Class<?> c = screen.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (!BooleanConsumer.class.isAssignableFrom(f.getType())) continue;
                try {
                    f.setAccessible(true);
                    BooleanConsumer callback = (BooleanConsumer) f.get(screen);
                    if (callback != null) callback.accept(true);
                } catch (ReflectiveOperationException | RuntimeException e) {
                    System.err.println("[RiftKingExtras] auto resource pack accept failed: " + e);
                }
                return;
            }
        }
    }
}
