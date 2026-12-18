package de.example.riftkingextras.mixin;

import de.example.riftkingextras.MenuItemIcon;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every item drawn in a GUI (hotbar, inventory, HUDs) passes here: the SkyBlock Menu star becomes the melon logo. */
@Mixin(GuiGraphicsExtractor.class)
public abstract class MenuItemIconMixin {
    @Inject(method = "item(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;III)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$melonMenu(LivingEntity entity, Level level, ItemStack stack, int x, int y, int seed, CallbackInfo ci) {
        if (MenuItemIcon.draw((GuiGraphicsExtractor) (Object) this, stack, x, y)) ci.cancel();
    }

    @Inject(method = "fakeItem(Lnet/minecraft/world/item/ItemStack;III)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$melonMenuFake(ItemStack stack, int x, int y, int seed, CallbackInfo ci) {
        if (MenuItemIcon.draw((GuiGraphicsExtractor) (Object) this, stack, x, y)) ci.cancel();
    }
}
