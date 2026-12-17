package de.example.riftkingextras.compat;

import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

/**
 * Build check only: with -Dmelonclient.mixinAudit=true the game applies every mixin of every mod right at the
 * start (before a window opens), prints the result and quits. The CI uses it to find mixins that do not fit a new
 * Minecraft version before a player does. Without the property this does nothing.
 */
public final class MixinAudit implements PreLaunchEntrypoint {
    @Override
    public void onPreLaunch() {
        if (!Boolean.getBoolean("melonclient.mixinAudit")) return;
        int code = 0;
        try {
            org.spongepowered.asm.mixin.MixinEnvironment.getCurrentEnvironment().audit();
            System.out.println("[MelonClient] MIXIN AUDIT PASSED");
        } catch (Throwable t) {
            code = 1;
            System.out.println("[MelonClient] MIXIN AUDIT FAILED: " + t);
            t.printStackTrace(System.out);
        }
        System.out.flush();
        Runtime.getRuntime().halt(code);
    }
}
