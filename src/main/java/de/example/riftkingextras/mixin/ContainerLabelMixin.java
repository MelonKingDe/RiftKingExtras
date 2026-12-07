package de.example.riftkingextras.mixin;

import de.example.riftkingextras.RkeVisuals;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Light title labels on the dark RKE panel. */
@Mixin(AbstractContainerScreen.class)
public abstract class ContainerLabelMixin {
    @ModifyConstant(method = "extractLabels", constant = @Constant(intValue = -12566464), require = 0)
    private int riftkingextras$labelColor(int original) {
        return RkeVisuals.labelColor(this, original);
    }
}
