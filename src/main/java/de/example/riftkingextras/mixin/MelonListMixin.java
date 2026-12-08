package de.example.riftkingextras.mixin;

import de.example.riftkingextras.MelonScreens;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The server list: a see-through panel instead of the dark list texture and its separator lines. */
@Mixin(AbstractSelectionList.class)
public abstract class MelonListMixin {
    @Inject(method = "extractListBackground", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$listBackground(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (MelonScreens.current()) {
            MelonScreens.listBackground((AbstractWidget) (Object) this, g);
            ci.cancel();
        }
    }

    @Inject(method = "extractListSeparators", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$separators(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (MelonScreens.current()) ci.cancel();
    }
}
