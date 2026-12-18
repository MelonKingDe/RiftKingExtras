package de.example.riftkingextras.dyes.gui.overlay

import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.config.Alignment
import de.example.riftkingextras.dyes.utils.extensions.withScale
import net.minecraft.client.DeltaTracker
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.network.chat.Component
import java.awt.Color
import kotlin.math.max

class TextOverlay(
    name: String,
    x : Int,
    y : Int,
    scale : Float,
    toggled : Boolean = false,
    alignment : Alignment,
    val provider: TextOverlayProvider,
    val defaultWidth: Int = 50,
    val defaultHeight: Int = 13,
) : AbstractOverlay(
    "Text:$name",
    x,
    y,
    defaultWidth,
    defaultHeight,
    scale,
    toggled,
    alignment
) {

    override fun shouldRender(): Boolean {
        return super.shouldRender() && provider.shouldRender()
    }

    override fun getDisplayName(): String {
        return name.removePrefix("Text:") + " Overlay"
    }

    /** True while there is nothing to show (e.g. no announcement right now). */
    fun isEmpty(): Boolean = provider.textOverlayData.title == null && provider.textOverlayData.lines.isEmpty()

    /** Size on screen (before the overlay scale): the text is drawn with the provider's text scale, so the size includes it. */
    private fun updateSize() {
        val textRenderer = mc.font
        val data = provider.textOverlayData
        val lineCount = data.lines.size + if (data.title != null) 1 else 0
        val textWidth = max(data.lines.maxOfOrNull { textRenderer.width(it) } ?: 0,
            textRenderer.width(data.title ?: Component.literal("")))
        height = (lineCount * textRenderer.lineHeight * provider.textScale).toInt()
        width = (textWidth * provider.textScale).toInt()
        if (height == 0) height = defaultHeight
        if (width == 0) width = defaultWidth
    }

    /** Sample for the editors while it is empty: a box with the overlay's name, so you can see what you are moving. */
    override fun drawSample(context: GuiGraphicsExtractor) {
        if (!isEmpty()) {
            super.drawSample(context)
            return
        }
        updateSize()
        val textRenderer = mc.font
        val label = getDisplayName() + " (example)"
        context.withScale(leftEdge, y, scale) {
            context.fill(0, 0, width, height, Color(20, 16, 24, 170).rgb)
            context.text(textRenderer, label, (width - textRenderer.width(label)) / 2,
                (height - textRenderer.lineHeight) / 2 + 1, 0xFFC8CDD2.toInt(), false)
        }
    }

    override fun extractRenderState(context: GuiGraphicsExtractor) { val deltaTracker = net.minecraft.client.Minecraft.getInstance().deltaTracker;
        val textRenderer = mc.font
        val title = provider.textOverlayData.title
        val lines = provider.textOverlayData.lines
        val color = provider.textOverlayData.color

        updateSize()

        context.withScale(x, y, scale * provider.textScale) {
            var lineOffset = 0

            title?.let {
                when (alignment) {
                    Alignment.LEFT -> {
                        context.text(textRenderer,
                            it,
                            0,
                            lineOffset,
                            color)
                    }
                    Alignment.CENTER -> {
                        context.centeredText(textRenderer,
                            it,
                            0,
                            lineOffset,
                            color)
                    }
                    Alignment.RIGHT -> {
                        context.text(textRenderer,
                            it,
                            -textRenderer.width(it),
                            lineOffset,
                            color)
                    }
                }

                lineOffset += textRenderer.lineHeight
            }

            for (line in lines) {
                when (alignment) {
                    Alignment.LEFT -> {
                        context.text(textRenderer,
                            line,
                            0,
                            lineOffset,
                            color)
                    }
                    Alignment.CENTER -> {
                        context.centeredText(textRenderer,
                            line,
                            0,
                            lineOffset,
                            color)
                    }
                    Alignment.RIGHT -> {
                        context.text(textRenderer,
                            line,
                            -textRenderer.width(line),
                            lineOffset,
                            color)
                    }
                }

                lineOffset += textRenderer.lineHeight
            }
        }
    }
}
