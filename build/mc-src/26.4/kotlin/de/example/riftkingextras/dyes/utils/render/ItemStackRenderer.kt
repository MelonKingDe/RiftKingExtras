package de.example.riftkingextras.dyes.utils.render

import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.util.LightCoordsUtil
import org.joml.Matrix4f
import java.awt.Color

class ItemStackRenderer : PictureInPictureRenderer<ItemPipRenderState>() {

    override fun getRenderStateClass(): Class<ItemPipRenderState> =
        ItemPipRenderState::class.java

    override fun getTextureLabel(): String =
        "dyeaddons_item"

    override fun renderToTexture(
        state: ItemPipRenderState,
        poseStack: PoseStack,
        submitNodeCollector: SubmitNodeCollector
    ) {
        poseStack.pushPose()

        poseStack.translate(
            0f,
            -(state.y1 - state.y0) / 2f,
            0f
        )

        poseStack.translate(
            state.translation.x,
            state.translation.y,
            state.translation.z
        )

        poseStack.pushPose()

        poseStack.mulPose(Matrix4f().rotation(state.rotation))

        poseStack.scale(state.modelScale,
            -state.modelScale,
            state.modelScale,
        )

        state.item.submit(
            poseStack,
            submitNodeCollector,
            LightCoordsUtil.FULL_BRIGHT,
            OverlayTexture.NO_OVERLAY,
            0
        )

        poseStack.popPose()

        state.message?.let {
            poseStack.mulPose(Matrix4f().rotation(state.rotation).rotateX(-state.rotation.x))
            poseStack.scale(state.modelScale,
                -state.modelScale,
                state.modelScale,
            )
            poseStack.scale(0.025f, -0.025f, 0.025f)
            submitNodeCollector.submitText(
                poseStack,
                -mc.font.width(it.string) / 2f,
                16f,
                it.visualOrderText,
                false,
                Font.DisplayMode.POLYGON_OFFSET,
                LightCoordsUtil.FULL_BRIGHT,
                Color(255, 255, 255, 255).rgb,
                0,
                0,
                )
        }

        poseStack.popPose()
    }
}
