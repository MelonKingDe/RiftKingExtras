package de.example.riftkingextras.mixin;

import de.example.riftkingextras.MiscConfig;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Softer text shadows. Vanilla makes the shadow the text colour times 0.25, so black text gets a black shadow
 * and white text a very dark one. Here dark text gets a grey shadow and light text a lighter, tinted shadow.
 * Shadows that a text sets itself (Style shadow colour) stay as they are.
 */
@Mixin(targets = "net.minecraft.client.gui.Font$PreparedTextBuilder")
public class FontShadowMixin {
    @Inject(method = "getShadowColor", at = @At("RETURN"), cancellable = true, require = 0)
    private void riftkingextras$softShadow(Style style, int textColor, CallbackInfoReturnable<Integer> cir) {
        if (!MiscConfig.softShadows) return;
        int vanilla = cir.getReturnValueI();
        if (vanilla == 0 || style.getShadowColor() != null) return;   // no shadow, or a custom one
        cir.setReturnValue(soft(textColor));
    }

    private static int soft(int c) {
        int a = c >>> 24, r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
        float lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f;
        if (lum < 0.4f) {           // dark text: a grey shadow
            r = (int) (r + (130 - r) * 0.75f); g = (int) (g + (130 - g) * 0.75f); b = (int) (b + (130 - b) * 0.75f);
        } else {                    // light text: lighter than vanilla, still tinted by the text colour
            r = (int) (r * 0.25f + 22); g = (int) (g * 0.25f + 22); b = (int) (b * 0.25f + 22);
        }
        return a << 24 | r << 16 | g << 8 | b;
    }
}
