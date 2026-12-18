package de.example.riftkingextras.mixin;

import de.example.riftkingextras.PauseQuotes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** After a screen is drawn: the random quote in the pause menu. */
@Mixin(Screen.class)
public abstract class ScreenQuoteMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"), require = 0)
    private void riftkingextras$quote(GuiGraphicsExtractor g, CallbackInfo ci) { int mouseX = g.mouseX(); int mouseY = g.mouseY(); float delta = g.partialTicks();
        try {
            PauseQuotes.render((Screen) (Object) this, g);
        } catch (RuntimeException ignored) {
        }
    }
}
