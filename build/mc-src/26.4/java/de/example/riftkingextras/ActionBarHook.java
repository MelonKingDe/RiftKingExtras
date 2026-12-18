package de.example.riftkingextras;

import net.minecraft.network.chat.Component;

/** Public entry for the action bar mixin. */
public final class ActionBarHook {
    private ActionBarHook() {}

    public static void seen(Component message) {
        if (message != null) ActionBarReader.onPacket(message);
    }
}
