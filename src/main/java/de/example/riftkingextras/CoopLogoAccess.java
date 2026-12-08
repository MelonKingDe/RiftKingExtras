package de.example.riftkingextras;

import net.minecraft.resources.Identifier;

/** Public door to CoopLogo for the mixin. */
public final class CoopLogoAccess {
    private CoopLogoAccess() {}

    public static boolean hide(Identifier id) {
        try {
            return CoopLogo.hide(id);
        } catch (Throwable t) {
            return false;
        }
    }
}
