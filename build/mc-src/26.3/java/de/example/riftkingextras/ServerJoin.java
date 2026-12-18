package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/** Connects to a server. ConnectScreen.startConnecting is found by name, its parameters differ between versions. */
final class ServerJoin {
    private ServerJoin() {}

    /** Returns null on success, or what went wrong. */
    static String connect(Minecraft mc, Screen parent, String ip, ServerData data) {
        try {
            ServerAddress address = ServerAddress.parseString(ip);
            for (Method m : ConnectScreen.class.getMethods()) {
                if (!m.getName().equals("startConnecting") || !Modifier.isStatic(m.getModifiers())) continue;
                Class<?>[] types = m.getParameterTypes();
                Object[] args = new Object[types.length];
                for (int i = 0; i < types.length; i++) {
                    Class<?> t = types[i];
                    if (Screen.class.isAssignableFrom(t)) args[i] = parent != null ? parent : new TitleScreen();
                    else if (t == Minecraft.class) args[i] = mc;
                    else if (t == ServerAddress.class) args[i] = address;
                    else if (t == ServerData.class) args[i] = data;
                    else if (t == boolean.class) args[i] = false;
                    else args[i] = null;
                }
                m.invoke(null, args);
                return null;
            }
            return "no connect method";
        } catch (ReflectiveOperationException | RuntimeException e) {
            return e.getClass().getSimpleName();
        }
    }

    static void joinHypixel(Minecraft mc, Screen parent) {
        ServerData data = new ServerData("Hypixel", "mc.hypixel.net", ServerData.Type.OTHER);
        connect(mc, parent, "mc.hypixel.net", data);
    }
}
