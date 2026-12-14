package de.example.riftkingextras.dyes

import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.config.Alignment
import de.example.riftkingextras.dyes.config.ConfigManager
import de.example.riftkingextras.dyes.config.OverlayConfig
import de.example.riftkingextras.dyes.gui.DyesScreen
import de.example.riftkingextras.dyes.gui.overlay.AbstractOverlay
import de.example.riftkingextras.dyes.gui.overlay.MoveOverlaysScreen
import de.example.riftkingextras.dyes.gui.overlay.Overlay
import de.example.riftkingextras.dyes.gui.overlay.TextOverlay
import com.teamresourceful.resourcefulconfig.api.client.ResourcefulConfigScreen
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen

/** Entry points for the RiftKingExtras side (Java) into the dye features, also for the RKE GUI editor. */
object RkeDyes {
    @JvmStatic
    fun menu(parent: Screen?): Screen = DyesScreen(parent)

    @JvmStatic
    fun settings(parent: Screen?): Screen = ResourcefulConfigScreen.getFactory("dyeaddons").apply(parent)

    @JvmStatic
    fun moveOverlays(): Screen = MoveOverlaysScreen()

    // ------------------------------------------------------------------ GUI editor

    /** The dye overlays that are switched on. */
    @JvmStatic
    fun overlays(): List<AbstractOverlay> = try {
        Overlay.registeredElements.values.filter { it.shouldRender() }
    } catch (e: Exception) {
        emptyList()
    }

    @JvmStatic fun name(o: AbstractOverlay): String = o.getDisplayName().removePrefix("Dye:").removePrefix("Text:")
    @JvmStatic fun left(o: AbstractOverlay): Int = o.leftEdge
    @JvmStatic fun top(o: AbstractOverlay): Int = o.y
    @JvmStatic fun width(o: AbstractOverlay): Int = (o.width * o.scale).toInt()
    @JvmStatic fun height(o: AbstractOverlay): Int = (o.height * o.scale).toInt()
    @JvmStatic fun scale(o: AbstractOverlay): Float = o.scale

    /** The overlay as it looks in game; the grey sample if it has nothing to show. */
    @JvmStatic
    fun draw(g: GuiGraphicsExtractor, o: AbstractOverlay) {
        try {
            if (o is TextOverlay && o.isEmpty()) o.drawSample(g)
            else o.extractRenderState(g, mc.deltaTracker)
        } catch (e: Exception) {
            o.drawSample(g)
        }
    }

    /** Puts the top left corner of the overlay at (left, top), the alignment stays. */
    @JvmStatic
    fun moveTo(o: AbstractOverlay, left: Int, top: Int) {
        o.x = when (o.alignment) {
            Alignment.LEFT -> left
            Alignment.CENTER -> left + (o.width / 2 * o.scale).toInt()
            Alignment.RIGHT -> left + (o.width * o.scale).toInt()
        }
        o.y = top
        store(o)
    }

    @JvmStatic
    fun setScale(o: AbstractOverlay, scale: Float) {
        val left = o.leftEdge
        o.scale = scale.coerceIn(0.2f, 4f)
        moveTo(o, left, o.y)
    }

    @JvmStatic
    fun reset(o: AbstractOverlay) {
        o.scale = 1f
        o.alignment = Alignment.LEFT
        o.x = 0
        o.y = 0
        store(o)
    }

    private fun store(o: AbstractOverlay) {
        ConfigManager.data.config.overlays[o.name] = OverlayConfig(o.x, o.y, o.scale, true, o.alignment)
        Overlay.refreshOverlays()
    }

    @JvmStatic
    fun save() {
        try {
            ConfigManager.save()
        } catch (e: Exception) {
        }
    }
}
