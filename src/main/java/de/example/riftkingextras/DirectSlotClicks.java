package de.example.riftkingextras;

import de.example.riftkingextras.dyes.events.EventBus;
import de.example.riftkingextras.dyes.events.models.SlotClickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

/**
 * Sends a click in an RKE menu straight to the server. Other mods (e.g. a "middle click in menus" option) hook the vanilla
 * slotClicked and turn left clicks into middle clicks, which cannot move items - in the RKE storage and chest screens
 * that made taking and putting items impossible.
 */
final class DirectSlotClicks {
    private DirectSlotClicks() {}

    static void send(AbstractContainerScreen<?> screen, Slot slot, int slotId, int button, ContainerInput input) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gameMode == null || mc.player == null) return;
        if (slot != null) slotId = slot.index;
        try {
            EventBus.INSTANCE.publish(new SlotClickEvent(screen, slot, slotId, button, input));
        } catch (Throwable ignored) {
        }
        mc.gameMode.handleContainerInput(screen.getMenu().containerId, slotId, button, input, mc.player);
    }
}
