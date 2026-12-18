package de.example.riftkingextras.mixin;

import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RecipeBookComponent.class)
public interface RecipeBookComponentAccessor {
    //#if MC < 26.4
    //$ @Accessor("visible")
    //$ void riftkingextras$setVisible(boolean visible);
    //#endif
}
