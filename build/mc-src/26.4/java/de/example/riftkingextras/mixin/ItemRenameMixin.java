package de.example.riftkingextras.mixin;

import de.example.riftkingextras.ItemRename;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Items you renamed with /mc rename show your name. */
@Mixin(ItemStack.class)
public abstract class ItemRenameMixin {
    @Inject(method = "getHoverName", at = @At("RETURN"), cancellable = true, require = 0)
    private void riftkingextras$rename(CallbackInfoReturnable<Component> cir) {
        Component c = ItemRename.name((ItemStack) (Object) this);
        if (c != null) cir.setReturnValue(c);
    }
}
