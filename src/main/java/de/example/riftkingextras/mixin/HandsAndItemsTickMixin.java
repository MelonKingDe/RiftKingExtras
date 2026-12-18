package de.example.riftkingextras.mixin;

import org.spongepowered.asm.mixin.Mixin;

/**
 * "No equip animation" from 26.3 on: the held-item heights moved from ItemInHandRenderer to FirstPersonHandsAndItems
 * (same field names). Up to 26.2 ItemInHandRendererMixin does this; there this class is empty.
 */
//#if MC >= 26.3
//$ @Mixin(net.minecraft.client.player.FirstPersonHandsAndItems.class)
//$ public class HandsAndItemsTickMixin {
//$     @org.spongepowered.asm.mixin.injection.Inject(method = "tick", at = @org.spongepowered.asm.mixin.injection.At("TAIL"), require = 0)
//$     private void riftkingextras$noEquip(net.minecraft.client.player.LocalPlayer player,
//$                                         org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
//$         de.example.riftkingextras.Viewmodel.afterRendererTick(this);
//$     }
//$ }
//#else
@Mixin(net.minecraft.client.player.LocalPlayer.class)
public class HandsAndItemsTickMixin {
}
//#endif
