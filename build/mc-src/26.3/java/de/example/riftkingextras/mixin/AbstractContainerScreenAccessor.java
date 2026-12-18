package de.example.riftkingextras.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Gives access to the menu (and so to the slots) and the position of any container screen. */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Accessor("menu")
    AbstractContainerMenu riftkingextras$getMenu();

    @Accessor("leftPos")
    int riftkingextras$leftPos();

    @Accessor("topPos")
    int riftkingextras$topPos();

    @Accessor("imageWidth")
    int riftkingextras$imageWidth();

    @Accessor("imageHeight")
    int riftkingextras$imageHeight();
}
