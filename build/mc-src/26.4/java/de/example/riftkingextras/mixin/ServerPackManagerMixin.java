package de.example.riftkingextras.mixin;

import com.google.common.hash.HashCode;
import de.example.riftkingextras.ServerPackKeeper;
import net.minecraft.client.resources.server.PackLoadFeedback;
import net.minecraft.client.resources.server.ServerPackManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Server resource packs without the loading screen when nothing changed:
 * - a pack the server sends again with the same hash while it is still active is not loaded a second time;
 * - the Hypixel SkyBlock pack stays loaded when you leave SkyBlock or the server, so coming back needs no reload.
 * The decisions are in ServerPackKeeper; this class only hooks the pack manager (same methods as Skysoft on 26.x).
 */
@Mixin(ServerPackManager.class)
public abstract class ServerPackManagerMixin {
    @Shadow
    @Final
    private PackLoadFeedback packLoadFeedback;

    @Shadow
    @Final
    private List<?> packs;

    @Shadow
    public abstract void popPack(UUID id);

    @Unique
    private boolean riftkingextras$allowPop = false;

    @Inject(method = "pushPack", at = @At("HEAD"), cancellable = true)
    private void riftkingextras$push(UUID id, URL url, HashCode hash, CallbackInfo ci) {
        ServerPackKeeper.Decision d = ServerPackKeeper.onPush(id, url, hash, packs);
        if (d.skip()) {
            // already active with the same content: tell the server it is applied, load nothing
            packLoadFeedback.reportUpdate(id, PackLoadFeedback.Update.ACCEPTED);
            packLoadFeedback.reportUpdate(id, PackLoadFeedback.Update.DOWNLOADED);
            packLoadFeedback.reportFinalResult(id, PackLoadFeedback.FinalResult.APPLIED);
            ci.cancel();
            return;
        }
        if (d.dropKept() != null) { // the SkyBlock pack was updated: the old one may go now
            riftkingextras$allowPop = true;
            try {
                popPack(d.dropKept());
            } finally {
                riftkingextras$allowPop = false;
            }
        }
    }

    @Inject(method = "popPack", at = @At("HEAD"), cancellable = true)
    private void riftkingextras$pop(UUID id, CallbackInfo ci) {
        if (!riftkingextras$allowPop && ServerPackKeeper.keep(id, packs)) ci.cancel();
    }

    @Inject(method = "popAll", at = @At("HEAD"), cancellable = true)
    private void riftkingextras$popAll(CallbackInfo ci) {
        UUID kept = ServerPackKeeper.keptActive(packs);
        if (kept == null) return;
        // remove every pack except the kept SkyBlock pack
        for (UUID other : new ArrayList<>(ServerPackKeeper.ids(packs))) {
            if (!other.equals(kept)) popPack(other);
        }
        ci.cancel();
    }
}
