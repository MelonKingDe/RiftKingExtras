package de.example.riftkingextras.mixin;

import de.example.riftkingextras.MiscConfig;
import de.example.riftkingextras.RkeLoading;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The RKE loading screen on top of the vanilla one: vanilla still runs everything (and removes the overlay when it is
 * done), the RKE screen is drawn over it with the same fade.
 */
@Mixin(LoadingOverlay.class)
public abstract class LoadingOverlayMixin {
    @Shadow private float currentProgress;
    @Shadow private long fadeOutStart;
    @Shadow private long fadeInStart;
    @Shadow private boolean fadeIn;

    @Inject(method = "extractRenderState", at = @At("TAIL"), require = 0)
    private void riftkingextras$rkeLoading(GuiGraphicsExtractor g, CallbackInfo ci) { int mouseX = g.mouseX(); int mouseY = g.mouseY(); float delta = g.partialTicks();
        if (!MiscConfig.rkeLoading) return;
        try {
            long now = Util.getMillis();
            float out = this.fadeOutStart > -1L ? (now - this.fadeOutStart) / 1000f : -1f;
            float in = this.fadeInStart > -1L ? (now - this.fadeInStart) / 500f : -1f;
            float alpha;
            if (out >= 1f) alpha = 1f - Math.max(0f, Math.min(1f, out - 1f));
            else if (this.fadeIn) alpha = Math.max(0.15f, Math.min(1f, in));
            else alpha = 1f;
            g.nextStratum();
            RkeLoading.draw(g, g.guiWidth(), g.guiHeight(), this.currentProgress, alpha);
        } catch (RuntimeException ignored) {
            // the vanilla screen stays visible
        }
    }
}
