package de.example.riftkingextras.mixin;

import de.example.riftkingextras.MiscFeatures;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No grey cooldown overlay over Shortbows (same place as Skysoft on 26.x). */
@Mixin(GuiGraphicsExtractor.class)
public class GuiGraphicsCooldownMixin {
    @Inject(method = "itemCooldown", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$shortbow(ItemStack stack, int x, int y, CallbackInfo ci) {
        try {
            if (MiscFeatures.hideCooldown(stack)) ci.cancel();
        } catch (RuntimeException ignored) {
            // keep the overlay
        }
    }
}
