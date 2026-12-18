package de.example.riftkingextras.dyes.gui.overlay

import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.config.Alignment
import de.example.riftkingextras.dyes.config.ConfigManager
import de.example.riftkingextras.dyes.utils.SkyblockTime
import de.example.riftkingextras.dyes.utils.SkyblockUtils
import de.example.riftkingextras.dyes.utils.extensions.withScale
import net.minecraft.client.DeltaTracker
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.pipeline.RenderPipelines
import net.minecraft.network.chat.Component
import java.awt.Color

class RotationOverlay(
    x : Int,
    y : Int,
    scale : Float,
    toggled : Boolean = true,
    alignment : Alignment
) : AbstractOverlay(
    "Rotation",
    x,
    y,
    120,
    60,
    scale,
    toggled,
    alignment,
) {
    override fun shouldRender(): Boolean {
        return SkyblockUtils.isInSkyblock() && super.shouldRender()
    }

    override fun getDisplayName(): String {
        return "Rotation Overlay"
    }

    override fun extractRenderState(context: GuiGraphicsExtractor) { val deltaTracker = net.minecraft.client.Minecraft.getInstance().deltaTracker;
        val textRenderer = mc.font

        val rotationYear = ConfigManager.data.config.currentDyeRotation?.year

        if (rotationYear == null || rotationYear != SkyblockTime.now().year) {
            context.withScale(leftEdge, y, scale) {
                de.example.riftkingextras.RkeStyle.panel(context, 0, 0, width, height)

                context.textWithWordWrap(
                    textRenderer,
                    Component.literal("Dye rotation out of date! Talk to Vincent or do /dyes to load dye rotation"),
                    5,
                    5,
                    width - 10,
                    Color(255, 55, 55, 255).rgb
                )
            }
            return
        }

        val dyeRotation = ConfigManager.data.config.currentDyeRotation?.multipliers ?: return
        val dyeTextures = dyeRotation.keys.associateWith { it.getTexture() }

        context.withScale(leftEdge, y, scale) {
            // Draw Background
            de.example.riftkingextras.RkeStyle.panel(context, 0, 0, width, height)

            // Draw Title
            context.centeredText(
                textRenderer,
                "Year $rotationYear dyes",
                width / 2,
                5,
                Color(255, 255, 255, 255).rgb
            )

            // Draw Dyes
            var currentX = 5

            dyeRotation.forEach { dye, multiplier ->
                // Image
                context.blit(
                    net.minecraft.client.gui.GuiPipeline.TEXTURED,
                    dyeTextures[dye]!!,
                    currentX,
                    15,
                    0f, 0f,
                    30,
                    30,
                    30,
                    30
                )

                // Multiplier Text
                context.centeredText(
                    textRenderer,
                    "${multiplier}x",
                    currentX + 15,
                    50,
                    Color(255, 255, 255, 255).rgb
                )

                currentX += 40
            }
        }
    }
}
