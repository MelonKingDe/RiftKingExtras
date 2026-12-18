package de.example.riftkingextras.dyes.gui.overlay

import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.config.Alignment
import de.example.riftkingextras.dyes.config.ConfigManager
import de.example.riftkingextras.dyes.config.OverlayConfig
import de.example.riftkingextras.dyes.data.ColorCodes.YELLOW
import de.example.riftkingextras.dyes.utils.InputUtils
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component
import java.awt.Color
import java.util.Locale.getDefault
import kotlin.math.max

class MoveOverlaysScreen : Screen(Component.literal("DyeAddons Move Overlays")) {

    private val enabledOverlays = Overlay.registeredElements.values.filter { it.shouldRender() }
    private var isDraggingOverlay: AbstractOverlay? = null
    private var dragOffsetX = 0
    private var dragOffsetY = 0
    private var lastDraggedOverlay: AbstractOverlay? = null

    override fun extractRenderState(context: GuiGraphicsExtractor) { val mouseX = context.mouseX(); val mouseY = context.mouseY(); val a = context.partialTicks();

        val textRenderer = mc.font

        // Draw background
        context.fill(
            0,
            0,
            width,
            height,
            Color(6, 4, 10, 150).rgb
        )

        // Draw hints
        context.centeredText(
            textRenderer,
            Component.literal("${YELLOW}Enable Overlays to see them here!"),
            width / 2,
            10,
            Color(255, 255, 255, 255).rgb
        )
        context.centeredText(
            textRenderer,
            Component.literal("${YELLOW}Move them with your mouse, scroll to scale. Press 0 to change alignment. Press ESC to exit."),
            width / 2,
            20,
            Color(255, 255, 255, 255).rgb
        )

        // Draw samples
        enabledOverlays.forEach { overlay ->
            overlay.drawSample(context)
        }

        enabledOverlays.firstOrNull() { overlay ->
            overlay.isInSample(mouseX.toDouble(), mouseY.toDouble())
        }?.let { overlay ->
            val tooltip = listOf(
                Component.literal("${YELLOW}${overlay.getDisplayName()}"),
                Component.literal("X: ${overlay.x}"),
                Component.literal("Y: ${overlay.y}"),
                Component.literal("Scale: ${"%.1f".format(overlay.scale)}"),
                Component.literal("Alignment: ${
                    overlay.alignment.name.lowercase()
                        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(getDefault()) else it.toString() }
                }"),
            )
            context.setComponentTooltipForNextFrame(textRenderer, tooltip, mouseX, mouseY)
        }


        super.extractRenderState(context)
    }

    override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
        if (!InputUtils.isLeftMouseButton(event.button())) return super.mouseClicked(event, doubleClick)
        val mouseX = event.x()
        val mouseY = event.y()

        enabledOverlays.forEach { overlay ->
            val isInSample = overlay.isInSample(mouseX, mouseY)

            if (!isInSample) return@forEach

            isDraggingOverlay = overlay
            lastDraggedOverlay = overlay

            dragOffsetX = (mouseX - overlay.leftEdge).toInt()
            dragOffsetY = (mouseY - overlay.y).toInt()
            return true
        }

        return super.mouseClicked(event, doubleClick)
    }

    override fun mouseDragged(event: MouseButtonEvent, dx: Double, dy: Double): Boolean {
        if (!InputUtils.isLeftMouseButton(event.button()) || isDraggingOverlay == null) return super.mouseDragged(event, dx, dy)
        val overlay = isDraggingOverlay!!
        val mouseX = event.x()
        val mouseY = event.y()

        val newX = (mouseX - dragOffsetX).toInt().coerceIn(0, max(0, width - (overlay.width * overlay.scale).toInt()))
        val newY = (mouseY - dragOffsetY).toInt().coerceIn(0, max(0, height - (overlay.height * overlay.scale).toInt()))

        overlay.x = when (overlay.alignment) {
            Alignment.LEFT -> newX
            Alignment.CENTER -> newX + (overlay.width / 2 * overlay.scale).toInt()
            Alignment.RIGHT -> newX + (overlay.width * overlay.scale).toInt()
        }
        overlay.y = newY

        ConfigManager.data.config.overlays[overlay.name] = OverlayConfig(
            overlay.x,
            overlay.y,
            overlay.scale,
            true,
            overlay.alignment,
        )

        Overlay.refreshOverlays()

        return super.mouseDragged(event, dx, dy)
    }

    override fun mouseReleased(event: MouseButtonEvent): Boolean {
        if (InputUtils.isLeftMouseButton(event.button())) {
            isDraggingOverlay = null
        }
        return super.mouseReleased(event)
    }

    override fun mouseScrolled(x: Double, y: Double, scrollX: Double, scrollY: Double): Boolean {
        if (lastDraggedOverlay != null && scrollY != 0.0) {
            val delta = if (scrollY > 0) 0.1f else -0.1f
            lastDraggedOverlay!!.scale = (lastDraggedOverlay!!.scale + delta).coerceAtLeast(0.2f)

            val overlay = lastDraggedOverlay!!
            ConfigManager.data.config.overlays[overlay.name] = OverlayConfig(
                overlay.x,
                overlay.y,
                overlay.scale,
                true,
                overlay.alignment,
            )

            Overlay.refreshOverlays()

            return true
        }
        return super.mouseScrolled(x, y, scrollX, scrollY)
    }

    override fun keyPressed(event: KeyEvent): Boolean {
        val keyCode = event.key()

        if (lastDraggedOverlay != null) {
            when {
                InputUtils.isZeroKey(keyCode) -> {
                    changeAlignment(lastDraggedOverlay!!)
                    return true
                }
            }
        }

        return super.keyPressed(event)
    }

    private fun changeAlignment(overlay: AbstractOverlay) {
        when (overlay.alignment) {
            Alignment.LEFT -> {
                overlay.alignment = Alignment.CENTER
                overlay.x += (overlay.width / 2 * overlay.scale).toInt()
            }
            Alignment.CENTER -> {
                overlay.alignment = Alignment.RIGHT
                overlay.x += (overlay.width / 2 * overlay.scale).toInt()
            }
            Alignment.RIGHT -> {
                overlay.alignment = Alignment.LEFT
                overlay.x -=(overlay.width * overlay.scale).toInt()
            }
        }
        ConfigManager.data.config.overlays[overlay.name] = OverlayConfig(
            overlay.x,
            overlay.y,
            overlay.scale,
            true,
            overlay.alignment,
        )

        Overlay.refreshOverlays()
    }

    override fun isPauseScreen(): Boolean {
        return false
    }

    override fun onClose() {
        ConfigManager.save()
        super.onClose()
    }
}
