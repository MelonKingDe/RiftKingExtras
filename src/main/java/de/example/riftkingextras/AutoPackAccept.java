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

    static void tick(Minecraft mc) {
        if (!MiscConfig.autoAcceptPacks) return;
        ServerData server = mc.getCurrentServer();
        if (server != null && server.getResourcePackStatus() != ServerData.ServerPackStatus.ENABLED) {
            server.setResourcePackStatus(ServerData.ServerPackStatus.ENABLED);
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
