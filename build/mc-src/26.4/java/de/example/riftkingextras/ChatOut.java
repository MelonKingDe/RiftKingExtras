package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Writes a line into the own chat (only visible to you). On 26.2 the chat sits at gui -> hud -> chat; it is found by
 * name at runtime, so a different getter name in a Minecraft version does not break the build.
 */
final class ChatOut {
    private ChatOut() {}

    private static Object member(Object owner, String... names) {
        if (owner == null) return null;
        for (String name : names) {
            try {
                Method m = owner.getClass().getMethod(name);
                return m.invoke(owner);
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // try the next name
            }
            for (Class<?> c = owner.getClass(); c != null; c = c.getSuperclass()) {
                try {
                    Field f = c.getDeclaredField(name);
                    f.setAccessible(true);
                    return f.get(owner);
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    // try the next class
                }
            }
        }
        return null;
    }

    static void send(Component text) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (mc.player == null) return;
            Object hud = member(mc.gui, "hud", "getHud");
            Object chat = member(hud != null ? hud : mc.gui, "chat", "getChat");
            if (chat == null) return;
            for (String name : new String[]{"addClientSystemMessage", "addMessage"}) {
                try {
                    chat.getClass().getMethod(name, Component.class).invoke(chat, text);
                    return;
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    // try the next name
                }
            }
        });
    }
}
