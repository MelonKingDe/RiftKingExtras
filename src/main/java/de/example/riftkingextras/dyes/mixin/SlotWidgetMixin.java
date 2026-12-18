package de.example.riftkingextras.dyes.mixin;

import org.spongepowered.asm.mixin.Mixin;

/**
 * From 26.4 on every slot is a SlotWidget that draws itself: the dye slot overlays hook in here (before 26.4 they
 * hook AbstractContainerScreen.extractSlot, see AbstractContainerScreenMixin). Empty on older versions.
 */
//#if MC >= 26.4
//$ @Mixin(net.minecraft.client.gui.components.inventory.SlotWidget.class)
//$ public abstract class SlotWidgetMixin {
//$     @org.spongepowered.asm.mixin.Shadow public abstract net.minecraft.world.inventory.Slot slot();
//$
//$     @org.spongepowered.asm.mixin.injection.Inject(method = "extractWidgetRenderState", at = @org.spongepowered.asm.mixin.injection.At("HEAD"), require = 0)
//$     private void dyeaddons$before(net.minecraft.client.gui.GuiGraphicsExtractor context, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
//$         if (net.minecraft.client.Minecraft.getInstance().gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen) {
//$             de.example.riftkingextras.dyes.events.EventBus.INSTANCE.publish(
//$                     new de.example.riftkingextras.dyes.events.models.BeforeSlotRenderedEvent(context, slot(), screen));
//$         }
//$     }
//$
//$     @org.spongepowered.asm.mixin.injection.Inject(method = "extractWidgetRenderState", at = @org.spongepowered.asm.mixin.injection.At("TAIL"), require = 0)
//$     private void dyeaddons$after(net.minecraft.client.gui.GuiGraphicsExtractor context, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
//$         if (net.minecraft.client.Minecraft.getInstance().gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen) {
//$             de.example.riftkingextras.dyes.events.EventBus.INSTANCE.publish(
//$                     new de.example.riftkingextras.dyes.events.models.AfterSlotRenderedEvent(context, slot(), screen));
//$         }
//$     }
//$ }
//#else
@Mixin(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.class)
public abstract class SlotWidgetMixin {
}
//#endif
