package de.example.riftkingextras.dyes.utils.render

import com.mojang.renderpearl.api.pipeline.PrimitiveTopology
import com.mojang.blaze3d.pipeline.RenderPipeline
import de.example.riftkingextras.dyes.utils.setAlpha
import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.gui.render.TextureSetup
import net.minecraft.client.renderer.pipeline.RenderPipelines
import net.minecraft.client.renderer.state.gui.GuiElementRenderState
import net.minecraft.resources.Identifier
import java.awt.Color
import kotlin.math.cos
import kotlin.math.sin

data class RaysRenderState(
    val x: Int,
    val y: Int,
    val radius: Float,
    val rotation: Float,
    val rayCount: Int,
    val scissor: ScreenRectangle?,
    val color: Int,
) : GuiElementRenderState {

    companion object {
        //#if MC >= 26.4
        // 26.4: plain GUI quads; every ray is a quad with the tip vertex twice
        private val pipeline = net.minecraft.client.gui.GuiPipeline.DEFAULT
        //#else
        //$ private val pipeline = RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
            //$ .withLocation(Identifier.fromNamespaceAndPath("dyeaddons", "pipeline/rays"))
            //$ .withUsePipelineDrawModeForGui(true)
            //$ .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            //$ .build()
        //#endif
    }

    override fun buildVertices(vertexConsumer: VertexConsumer) {
        val angleStep = Math.PI.toFloat() * 2f / rayCount

        for (i in 0 until rayCount) {
            val angle = i * angleStep + rotation

            val leftAngle = angle - angleStep / 2f
            val rightAngle = angle + angleStep / 2f

            val x1 = x + cos(leftAngle) * radius
            val y1 = y + sin(leftAngle) * radius

            val x2 = x + cos(rightAngle) * radius
            val y2 = y + sin(rightAngle) * radius

            if (i % 2 == 0) {
                vertexConsumer.addVertex(x.toFloat(), y.toFloat(), 0f).setColor(color.setAlpha(155))
                vertexConsumer.addVertex(x2, y2, 0f).setColor(color.setAlpha(0))
                vertexConsumer.addVertex(x1, y1, 0f).setColor(color.setAlpha(0))
                //#if MC >= 26.4
                vertexConsumer.addVertex(x1, y1, 0f).setColor(color.setAlpha(0))
                //#endif
            } else {
                vertexConsumer.addVertex(x.toFloat(), y.toFloat(), 0f).setColor(Color(255, 255, 255, 55).rgb)
                vertexConsumer.addVertex(x2, y2, 0f).setColor(0xFFFFFF)
                vertexConsumer.addVertex(x1, y1, 0f).setColor(0xFFFFFF)
                //#if MC >= 26.4
                vertexConsumer.addVertex(x1, y1, 0f).setColor(0xFFFFFF)
                //#endif
            }
        }
    }

    //#if MC >= 26.4
    override fun pipeline(): net.minecraft.client.gui.GuiPipeline = pipeline
    //#else
    //$ override fun pipeline(): RenderPipeline = pipeline
    //#endif
    override fun textureSetup(): TextureSetup = TextureSetup.noTexture()
    override fun scissorArea(): ScreenRectangle? = scissor
    override fun bounds(): ScreenRectangle = ScreenRectangle(
            x - radius.toInt(),
            y - radius.toInt(),
            (radius * 2).toInt(),
            (radius * 2).toInt())

}
