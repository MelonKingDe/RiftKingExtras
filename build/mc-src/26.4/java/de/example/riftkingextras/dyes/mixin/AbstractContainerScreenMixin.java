package de.example.riftkingextras.dyes.mixin;

import de.example.riftkingextras.dyes.events.EventBus;
import de.example.riftkingextras.dyes.events.models.AfterSlotRenderedEvent;
import de.example.riftkingextras.dyes.events.models.BeforeSlotRenderedEvent;
import de.example.riftkingextras.dyes.events.models.SlotClickEvent;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public class AbstractContainerScreenMixin {

    //#if MC >= 26.4
    @Inject(method = "slotClicked(Lnet/minecraft/client/gui/components/inventory/SlotWidget;IILnet/minecraft/world/inventory/ContainerInput;)V", at = @At("HEAD"))
    private void dyeaddons$slotClicked(net.minecraft.client.gui.components.inventory.SlotWidget widget, int slotId, int button,
                                       ContainerInput containerInput, CallbackInfo ci) {
        Slot slot = widget == null ? null : widget.slot();
    //#else
    //$ @Inject(method = "slotClicked(Lnet/minecraft/world/inventory/Slot;IILnet/minecraft/world/inventory/ContainerInput;)V", at = @At("HEAD"))
    //$ private void dyeaddons$slotClicked(Slot slot,
                                       //$ int slotId,
                                       //$ int button,

                                       //$ ContainerInput containerInput,
                                       //$ CallbackInfo ci) {
    //#endif
        EventBus.INSTANCE.publish(
                new SlotClickEvent((AbstractContainerScreen<?>)(Object)this, slot, slotId, button, containerInput));

    }

    //#if MC < 26.4
    //$ @Inject(method = "extractSlot(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/inventory/Slot;II)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;item(Lnet/minecraft/world/item/ItemStack;III)V"), require = 1)
    //$ private void dyeaddons$onSlotBeforeItemDrawn(GuiGraphicsExtractor context, Slot slot, int x, int y, CallbackInfo ci) {
        //$ AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
        //$ EventBus.INSTANCE.publish(new BeforeSlotRenderedEvent(context, slot, screen));
    //$ }

    //$ @Inject(method = "extractSlot(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/inventory/Slot;II)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;itemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V"), require = 1)
    //$ private void dyeaddons$onSlotAfterItemDrawn(GuiGraphicsExtractor context, Slot slot, int x, int y, CallbackInfo ci) {
        //$ AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
        //$ EventBus.INSTANCE.publish(new AfterSlotRenderedEvent(context, slot, screen));
    //$ }
    //#endif
}
