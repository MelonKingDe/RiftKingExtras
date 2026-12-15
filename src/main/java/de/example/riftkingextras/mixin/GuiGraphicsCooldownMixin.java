package de.example.riftkingextras.mixin;

import de.example.riftkingextras.MiscFeatures;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import de.example.riftkingextras.TubaTimer;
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

    /** Weird(er) Tuba: green "R" when Howl is ready, otherwise the seconds left, where the stack number sits. */
    @Inject(method = "itemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V", at = @At("TAIL"), require = 0)
    private void riftkingextras$tuba(Font font, ItemStack stack, int x, int y, String countText, CallbackInfo ci) {
        try {
            String label = TubaTimer.label(stack);
            if (label == null) return;
            ((GuiGraphicsExtractor) (Object) this).text(font, label, x + 19 - 2 - font.width(label), y + 6 + 3, TubaTimer.color(label), true);
        } catch (RuntimeException ignored) {
            // no label
        }
    }
}
