package de.example.riftkingextras.mixin;

import de.example.riftkingextras.RkeVisuals;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.DispenserScreen;
import net.minecraft.client.gui.screens.inventory.HopperScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Vanilla containers get an RKE panel over their texture. */
@Mixin({ContainerScreen.class, HopperScreen.class, DispenserScreen.class, ShulkerBoxScreen.class})
public abstract class ContainerLookMixin {
    @Inject(method = "extractBackground", at = @At("TAIL"), require = 0)
    private void riftkingextras$panel(GuiGraphicsExtractor g, CallbackInfo ci) { int mouseX = g.mouseX(); int mouseY = g.mouseY(); float partial = g.partialTicks();
        RkeVisuals.containerPanel((AbstractContainerScreen<?>) (Object) this, g);
    }
}
