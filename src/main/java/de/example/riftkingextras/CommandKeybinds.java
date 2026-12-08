package de.example.riftkingextras;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Runs commands when a key (or a mouse side button) is pressed. Several commands can be put into one bind, separated
 * by ";" (they are sent one after the other with a short pause). The leading "/" is optional.
 */
final class CommandKeybinds {
    static final int MOUSE_OFFSET = 1000;
    private static final long COOLDOWN_MS = 400;

    private static final Map<KeybindConfig.Bind, Boolean> WAS_DOWN = new IdentityHashMap<>();
    private static final Map<KeybindConfig.Bind, Long> LAST_RUN = new IdentityHashMap<>();
    private static final Deque<String> QUEUE = new ArrayDeque<>();
    private static int queueWait = 0;
    /** While true (the settings page waits for a key), nothing is run. */
    static volatile boolean capturing = false;

    private CommandKeybinds() {}

    // ------------------------------------------------------------------ keys

    static boolean isDown(Minecraft mc, int key) {
        if (key == KeybindConfig.NONE) return false;
        try {
            if (key >= MOUSE_OFFSET) {
                return GLFW.glfwGetMouseButton(mc.getWindow().handle(), key - MOUSE_OFFSET) == GLFW.GLFW_PRESS;
            }
            return InputConstants.isKeyDown(mc.getWindow(), key);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static boolean modifierDown(Minecraft mc, int modifier) {
        return switch (modifier) {
            case 1 -> isDown(mc, GLFW.GLFW_KEY_LEFT_SHIFT) || isDown(mc, GLFW.GLFW_KEY_RIGHT_SHIFT);
            case 2 -> isDown(mc, GLFW.GLFW_KEY_LEFT_CONTROL) || isDown(mc, GLFW.GLFW_KEY_RIGHT_CONTROL);
            case 3 -> isDown(mc, GLFW.GLFW_KEY_LEFT_ALT) || isDown(mc, GLFW.GLFW_KEY_RIGHT_ALT);
            default -> true;
        };
    }

    /** The name of a key for the settings, e.g. "R", "Mouse 4", "Shift + G". */
    static String keyName(int key, int modifier) {
        if (key == KeybindConfig.NONE) return "None";
        String name;
        try {
            name = key >= MOUSE_OFFSET
                    ? "Mouse " + (key - MOUSE_OFFSET + 1)
                    : InputConstants.Type.KEYSYM.getOrCreate(key).getDisplayName().getString();
        } catch (RuntimeException e) {
            name = "Key " + key;
        }
        String mod = switch (modifier) {
            case 1 -> "Shift + ";
            case 2 -> "Ctrl + ";
            case 3 -> "Alt + ";
            default -> "";
        };
        return mod + name;
    }

    // ------------------------------------------------------------------ every tick

    /** May binds run while this screen is open? Never in the chat or while typing in a text field. */
    private static boolean screenAllows(Screen screen, KeybindConfig.Bind bind) {
        if (screen == null) return true;
        if (screen instanceof ChatScreen || screen instanceof ClientPage || screen instanceof ClientSettingsScreen) return false;
        if (screen.getFocused() instanceof EditBox) return false;
        if (screen.getClass().getSimpleName().contains("Sign")) return false;
        return KeybindConfig.allowAllInGui || bind.inGui;
    }

    static void tick(Minecraft mc) {
        // send queued commands one after the other
        if (queueWait > 0) queueWait--;
        if (queueWait == 0 && !QUEUE.isEmpty() && mc.player != null) {
            mc.player.connection.sendCommand(QUEUE.poll());
            queueWait = 6; // about 0.3 s between two commands
        }

        if (!KeybindConfig.enabled || mc.player == null || capturing) {
            WAS_DOWN.clear();
            return;
        }
        Screen screen = mc.gui.screen();
        long now = System.currentTimeMillis();
        for (KeybindConfig.Bind bind : KeybindConfig.binds) {
            boolean down = bind.enabled && isDown(mc, bind.key) && modifierDown(mc, bind.modifier);
            boolean was = WAS_DOWN.getOrDefault(bind, false);
            WAS_DOWN.put(bind, down);
            if (!down || was) continue; // only the moment the key goes down
            if (!screenAllows(screen, bind)) continue;
            if (now - LAST_RUN.getOrDefault(bind, 0L) < COOLDOWN_MS) continue;
            LAST_RUN.put(bind, now);
            run(bind.command);
        }
    }

    /** Puts the command(s) of a bind into the queue. */
    static void run(String text) {
        for (String part : text.split(";")) {
            String command = part.trim();
            while (command.startsWith("/")) command = command.substring(1);
            if (!command.isEmpty() && QUEUE.size() < 10) QUEUE.add(command);
        }
    }

    static void feedback(String text) {
        ChatOut.send(Component.literal("§a[Melon] §7" + text));
    }
}
