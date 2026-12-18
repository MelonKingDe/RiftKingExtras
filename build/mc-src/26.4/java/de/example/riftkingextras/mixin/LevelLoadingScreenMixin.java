package de.example.riftkingextras.mixin;

import de.example.riftkingextras.MiscConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * No "Loading terrain" screen on servers: the screen still runs (it closes itself when the world is ready, like
 * vanilla), but nothing of it is drawn, so you see the world (and the sky) right away instead of the dirt/blur screen.
 * Singleplayer keeps the normal screen with its progress.
 */
@Mixin(LevelLoadingScreen.class)
public abstract class LevelLoadingScreenMixin {
    private static boolean riftkingextras$hide() {
        Minecraft mc = Minecraft.getInstance();
        return MiscConfig.noLoadingScreen && mc.level != null && mc.getSingleplayerServer() == null;
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$noRender(GuiGraphicsExtractor g, CallbackInfo ci) { int mouseX = g.mouseX(); int mouseY = g.mouseY(); float delta = g.partialTicks();
        if (riftkingextras$hide()) ci.cancel();
    }

    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$noBackground(GuiGraphicsExtractor g, CallbackInfo ci) { int mouseX = g.mouseX(); int mouseY = g.mouseY(); float delta = g.partialTicks();
        if (riftkingextras$hide()) ci.cancel();
    }
}
