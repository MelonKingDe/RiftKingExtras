package de.example.riftkingextras.dyes.gui.overlay

import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.config.Alignment
import de.example.riftkingextras.dyes.utils.extensions.withScale
import net.minecraft.client.DeltaTracker
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.network.chat.Component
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

    override fun extractRenderState(context: GuiGraphicsExtractor, deltaTracker: DeltaTracker) {
        val textRenderer = mc.font
        val title = provider.textOverlayData.title
        val lines = provider.textOverlayData.lines
        val color = provider.textOverlayData.color

        height = (provider.textOverlayData.lines.size + if (provider.textOverlayData.title != null) 1 else 0) * textRenderer.lineHeight
        width = max(provider.textOverlayData.lines.maxOfOrNull { textRenderer.width(it)} ?: 0,
            textRenderer.width(provider.textOverlayData.title ?: Component.literal("")))
        if (height == 0) height = defaultHeight
        if (width == 0) width = defaultWidth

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