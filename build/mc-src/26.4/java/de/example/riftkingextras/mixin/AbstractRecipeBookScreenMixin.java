package de.example.riftkingextras.mixin;

import de.example.riftkingextras.MiscFeatures;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hides the recipe book and its button in the inventory on SkyBlock (same places as Skysoft on 26.x). */
@Mixin(AbstractRecipeBookScreen.class)
public class AbstractRecipeBookScreenMixin {
    @Shadow
    @Final
    private RecipeBookComponent<?> recipeBookComponent;

    //#if MC >= 26.4
    @Inject(method = "init", at = @At("TAIL"), require = 0)
    //#else
    //$ @Inject(method = "init", at = @At(value = "INVOKE",
            //$ target = "Lnet/minecraft/client/gui/screens/recipebook/RecipeBookComponent;updateScreenPosition(II)I"), require = 0)
    //#endif
    private void riftkingextras$closeBook(CallbackInfo ci) {
        if ((Object) this instanceof InventoryScreen && MiscFeatures.hideRecipeBook()) {
            //#if MC >= 26.4
            recipeBookComponent.setVisible(false);
            //#else
            //$ ((RecipeBookComponentAccessor) recipeBookComponent).riftkingextras$setVisible(false);
            //#endif
        }
    }

    @Inject(method = "initButton", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$noButton(CallbackInfo ci) {
        if ((Object) this instanceof InventoryScreen && MiscFeatures.hideRecipeBook()) ci.cancel();
    }
}
