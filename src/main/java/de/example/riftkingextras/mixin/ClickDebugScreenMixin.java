package de.example.riftkingextras.mixin;

import de.example.riftkingextras.ClickDebug;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Records clicks in every menu screen for /mc clickdebug. */
@Mixin(value = AbstractContainerScreen.class, priority = 1)
public abstract class ClickDebugScreenMixin {
    @Inject(method = "mouseClicked", at = @At("HEAD"), require = 0)
    private void riftkingextras$clickHead(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        ClickDebug.log(String.format(java.util.Locale.ROOT, "press %.0f,%.0f b%d in %s", event.x(), event.y(), event.button(),
                this.getClass().getSimpleName()));
    }

    @Inject(method = "mouseClicked", at = @At("RETURN"), require = 0)
    private void riftkingextras$clickReturn(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        ClickDebug.log("  -> handled=" + cir.getReturnValue());
    }

    @Inject(method = "slotClicked(Lnet/minecraft/world/inventory/Slot;IILnet/minecraft/world/inventory/ContainerInput;)V", at = @At("HEAD"), require = 0)
    private void riftkingextras$slot(Slot slot, int slotId, int button, ContainerInput input, CallbackInfo ci) {
        ClickDebug.log("  slotClicked id=" + slotId + " button=" + button + " " + input
                + (slot == null ? "" : " item='" + slot.getItem().getHoverName().getString() + "'"));
    }
}
