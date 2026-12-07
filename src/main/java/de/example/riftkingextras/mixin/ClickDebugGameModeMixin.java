package de.example.riftkingextras.mixin;

import de.example.riftkingextras.ClickDebug;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Records whether a menu click is sent to the server (the menu id must match the open menu). */
@Mixin(MultiPlayerGameMode.class)
public abstract class ClickDebugGameModeMixin {
    @Inject(method = "handleContainerInput", at = @At("HEAD"), require = 0)
    private void riftkingextras$send(int containerId, int slotId, int button, ContainerInput input, Player player, CallbackInfo ci) {
        int open = player.containerMenu == null ? -1 : player.containerMenu.containerId;
        ClickDebug.log("  send menu=" + containerId + " open=" + open + (open == containerId ? " ok" : " MISMATCH (not sent)")
                + " screen=" + ClickDebug.screenName());
    }
}
