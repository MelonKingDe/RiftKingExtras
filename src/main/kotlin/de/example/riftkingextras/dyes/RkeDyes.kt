package de.example.riftkingextras.dyes

import de.example.riftkingextras.dyes.gui.DyesScreen
import de.example.riftkingextras.dyes.gui.overlay.MoveOverlaysScreen
import com.teamresourceful.resourcefulconfig.api.client.ResourcefulConfigScreen
import net.minecraft.client.gui.screens.Screen

/** Entry points for the RiftKingExtras settings (Java side) into the dye features. */
object RkeDyes {
    @JvmStatic
    fun menu(parent: Screen?): Screen = DyesScreen(parent)

    @JvmStatic
    fun settings(parent: Screen?): Screen = ResourcefulConfigScreen.getFactory("dyeaddons").apply(parent)

    @JvmStatic
    fun moveOverlays(): Screen = MoveOverlaysScreen()
}
