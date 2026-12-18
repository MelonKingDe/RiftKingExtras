package de.example.riftkingextras.dyes.utils.render

import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.renderer.item.ItemStackRenderState
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState
import net.minecraft.network.chat.Component
import net.minecraft.world.phys.Vec3
import org.joml.Quaternionf

data class ItemPipRenderState(
    val item: ItemStackRenderState,
    val translation: Vec3,
    val rotation: Quaternionf,
    val modelScale: Float,
    val x0: Int,
    val y0: Int,
    val x1: Int,
    val y1: Int,
    val scissor: ScreenRectangle? = null,
    val message: Component? = null,
) : PictureInPictureRenderState {

    override fun x0() = x0
    override fun y0() = y0
    override fun x1() = x1
    override fun y1() = y1

    override fun scale() = 1f

    override fun scissorArea() = scissor

    override fun bounds(): ScreenRectangle? =
        PictureInPictureRenderState.getBounds(
            x0, y0, x1, y1, scissor
        )
}
