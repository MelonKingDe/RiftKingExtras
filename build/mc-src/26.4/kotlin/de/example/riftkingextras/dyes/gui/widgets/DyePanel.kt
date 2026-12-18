package de.example.riftkingextras.dyes.gui.widgets

import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.config.ConfigManager
import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.gui.GuideScreen
import de.example.riftkingextras.dyes.utils.InputUtils
import de.example.riftkingextras.dyes.utils.RngMeter
import de.example.riftkingextras.dyes.utils.StringUtils
import de.example.riftkingextras.dyes.utils.adjustBrightness
import de.example.riftkingextras.dyes.utils.extensions.openScreen
import de.example.riftkingextras.dyes.utils.extensions.outline
import de.example.riftkingextras.dyes.utils.extensions.withScale
import de.example.riftkingextras.dyes.utils.poissonAtLeast
import de.example.riftkingextras.dyes.utils.setAlpha
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.client.gui.narration.NarrationElementOutput
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.client.renderer.pipeline.RenderPipelines
import net.minecraft.network.chat.Component
import java.awt.Color
import kotlin.math.exp

enum class ProgressType {
    TOTAL,
    SINCE_LAST,
    CHANCE_SINCE_LAST,
    AT_LEAST_X_DYES,
}

class DyePanel(
    val dye : Dye,
    val dyesDropped : Int = 0,
    val dyeProgress : Double = 0.0,
    x: Int,
    y: Int,
    width: Int,
    height: Int,
    message: Component
) : AbstractWidget(x, y, width, height, message) {

    val dyeTexture = dye.getTexture()
    var progress = dyeProgress

    override fun extractWidgetRenderState(context: GuiGraphicsExtractor) { val mouseX = context.mouseX(); val mouseY = context.mouseY(); val a = context.partialTicks();
        val textRenderer = mc.font

        val iconSize = height / 3
        val padding = 3

        progress = if (ConfigManager.data.config.meterProgressBar && RngMeter.getMeterProgress(dye) != null) {
            RngMeter.getMeterProgress(dye) ?: 0.0
        } else {
            when (ConfigManager.data.config.progressType) {
                ProgressType.TOTAL -> dyeProgress
                ProgressType.SINCE_LAST -> dyeProgress - (ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.dyesDropped?.maxByOrNull{ it.progress }?.progress ?: 0.0)
                ProgressType.CHANCE_SINCE_LAST -> 1.0 - exp(-dyeProgress + (ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.dyesDropped?.maxByOrNull{ it.progress }?.progress ?: 0.0))
                ProgressType.AT_LEAST_X_DYES -> poissonAtLeast(ConfigManager.data.config.atLeastXDyesProgressType, dyeProgress)
            }
        }

        val progressBar = (progress % 1.0).coerceAtLeast(0.0)
        val baseProgressColor = if (progress < 1.0) {
            Color(55, 55, 55, 255).rgb
        } else {
            adjustBrightness(dye.color, if (progress % 2.0 >= 1.0) 0f else 0.25f)
        }
        val filledProgressColor = adjustBrightness(dye.color, if (progress % 2.0 <= 1.0) 0f else 0.25f)

        val inOverlay = ConfigManager.data.config.overlays["Dye:${dye}"]?.toggled ?: false

        // Draw Background
        context.fill(
            x + padding,
            y + padding,
            x + width - padding,
            y + height - padding,
            if (dyesDropped > 0) {
                Color(dye.color.setAlpha(66), true).rgb
            } else {
                Color(255, 255, 255, 18).rgb
            }
        )
        context.fill(
            x + padding,
            y + padding,
            x + width - padding,
            y + height - padding,
            if (isHovered) {
                Color(176, 96, 255, 80).rgb
            } else {
                Color(255, 255, 255, 18).rgb
            }
        )

        // Draw Dye Text
        context.text(
            textRenderer,
            dye.toString(),
            x + iconSize + 10,
            y + padding * 2 + textRenderer.lineHeight,
            Color(dye.color, false).rgb)

        // Draw Dye Description
        context.textWithWordWrap(
            textRenderer,
            net.minecraft.network.chat.FormattedText.of(dye.description),
            x + padding * 2,
            y + height / 2 + 12,
            width - 2 * padding - 10,
            Color(155, 155, 155, 255).rgb
        )

        // Draw Dye Texture
        context.blit(
            net.minecraft.client.gui.GuiPipeline.TEXTURED,
            dyeTexture,
            x + padding * 2,
            y + padding * 2,
            0f, 0f,
            iconSize, iconSize,
            iconSize,
            iconSize)

        // Draw Dyes Dropped
        context.withScale(
            x + width - padding * 2,
            y + padding * 2,
            1.5f
        ) {
            context.text(
                textRenderer,
                dyesDropped.toString(),
                -textRenderer.width(dyesDropped.toString()),
                0,
                Color(dye.color, false).rgb
            )
        }

        // Draw Dye Progress bar
        context.fill(
            x + padding * 2,
            y + height / 2,
            x + width - padding * 2,
            y + height / 2 + 10,
            Color(111, 111, 111, 255).rgb
        )
        context.fill(
            x + padding * 2 + 1,
            y + height / 2 + 1,
            x + width - padding * 2 - 1,
            y + height / 2 + 9,
            baseProgressColor
        )
        context.fill(
            x + padding * 2 + 1,
            y + height / 2 + 1,
            (x + padding * 2 + 1) + (progressBar * (width - padding * 4 - 2)).toInt(),
            y + height / 2 + 9,
           filledProgressColor
        )
        val progressText = StringUtils.formatProgress(progress)
        context.withScale(
            x + width - padding * 2,
            y + height / 2,
            1f
        ) {
            context.text(
                textRenderer,
                progressText,
                -textRenderer.width(progressText),
                -textRenderer.lineHeight,
                Color(dye.color, false).rgb
            )
        }

        // Highlight if toggled
        if (inOverlay) {
            context.outline(
                x + 1,
                y + 1,
                width - 2,
                height - 2,
                Color(dye.color, false).rgb,
                2
            )
            context.outline(
                x + 1,
                y + 1,
                width - 2,
                height - 2,
                Color(255, 255, 255, 100).rgb,
                3
            )
        }

        // Highlight red if stats not yet generated
        val incompleteStats = ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.statistics?.isEmpty() ?: true
        if (incompleteStats && dye.statistics != null) {
            context.fill(
                x + padding,
                y + padding,
                x + width - padding,
                y + height - padding,
                Color(200, 50, 50, 50).rgb
            )
            setTooltip(
                Tooltip.create(Component.literal("Incomplete Statistics\n" +
                        "Left Click and navigate to statistics tab to complete!"))
            )
        }
    }

    override fun onClick(event: MouseButtonEvent, doubleClick: Boolean){
        super.onClick(event, doubleClick)
        when {
            InputUtils.isLeftMouseButton(event.button()) -> mc.openScreen(GuideScreen(dye))
            InputUtils.isRightMouseButton(event.button()) -> ConfigManager.data.config.toggleOverlay("Dye:$dye")
        }
    }

    override fun updateWidgetNarration(output: NarrationElementOutput) {}

}
