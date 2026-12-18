package de.example.riftkingextras.dyes.gui.calculators

import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.gui.widgets.AbstractCalcWidget
import de.example.riftkingextras.dyes.utils.InputUtils
import de.example.riftkingextras.dyes.utils.extensions.renderElement
import net.minecraft.client.gui.ComponentPath
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.components.events.ContainerEventHandler
import net.minecraft.client.gui.components.events.GuiEventListener
import net.minecraft.client.gui.narration.NarrationElementOutput
import net.minecraft.client.gui.navigation.FocusNavigationEvent
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component
import java.awt.Color

abstract class AbstractCalculator(
    x : Int,
    y : Int,
    width : Int,
    height : Int,
    message : Component,
    val widgets : Map<String, AbstractCalcWidget>
) : AbstractWidget(
    x,
    y,
    width,
    height,
    message
), ContainerEventHandler {

    protected var scrollAmount = 0.0f
    private var focusedChild: GuiEventListener? = null
    private var dragging = false


    protected fun getContentHeight(): Int {
        return widgets.values.filter { !it.hidden }.sumOf { widget -> widget.height }
    }

    override fun extractWidgetRenderState(context: GuiGraphicsExtractor) { val mouseX = context.mouseX(); val mouseY = context.mouseY(); val partialTick = context.partialTicks();
        context.enableScissor(
            x,
            y,
            x + width,
            y + height
        )

        var widgetY = y - scrollAmount.toInt()

        widgets.values.filter { widget ->
            !widget.hidden
        }
            .forEach { widget ->
            widget.setPosition(x, widgetY)
            widget.width = width

            widget.renderElement(
                context,
                mouseX,
                mouseY,
                partialTick
            )

            widgetY += widget.height
        }

        context.disableScissor()

        renderScrollbar(context)
    }

    override fun children(): List<GuiEventListener> {
        return widgets.values.toList()
    }

    override fun mouseClicked(
        event: MouseButtonEvent,
        doubleClick: Boolean
    ): Boolean {

        val oldFocus = focusedChild

        for (child in children()) {
            if (child.mouseClicked(event, doubleClick) && !(child as AbstractCalcWidget).hidden) {

                if (oldFocus is AbstractCalcWidget && oldFocus !== child) {
                    oldFocus.widget.isFocused = false
                }

                setFocused(child)

                child.widget.isFocused = true

                return true
            }
        }

        if (oldFocus is AbstractCalcWidget) {
            oldFocus.widget.isFocused = false
        }

        focusedChild = null

        return false
    }

    override fun mouseReleased(event: MouseButtonEvent): Boolean {

        return children().any { child -> child.mouseReleased(event) }
    }

    override fun mouseDragged(
        event: MouseButtonEvent,
        dx: Double,
        dy: Double
    ): Boolean {

        return focusedChild?.mouseDragged(
            event,
            dx,
            dy
        ) ?: false
    }

    override fun isDragging(): Boolean {
        return dragging
    }

    override fun setDragging(dragging: Boolean) {
        this.dragging = dragging
    }

    override fun mouseScrolled(
        mouseX: Double,
        mouseY: Double,
        horizontalAmount: Double,
        verticalAmount: Double
    ): Boolean {
        if (!isMouseOver(mouseX, mouseY)) {
            return false
        }

        scrollAmount -= verticalAmount.toFloat() * 20

        val maxScroll = getMaxScroll()

        scrollAmount = scrollAmount.coerceIn(
            0.0f,
            maxScroll.toFloat()
        )

        return true
    }

    private fun focusableWidgets(): List<AbstractCalcWidget> =
        widgets.values.filter { !it.hidden && it.active && it.isVisible }

    override fun getFocused(): GuiEventListener? {
        return focusedChild
    }

    override fun setFocused(focused: GuiEventListener?) {
        focusedChild = focused
        if (focused != null) {
            mc.onTextInputFocusChange(focused, isFocused)
        }
    }

    override fun isFocused(): Boolean {
        return focusedChild != null
    }

    override fun setFocused(focused: Boolean) {
        super<ContainerEventHandler>.setFocused(focused)
    }

    override fun nextFocusPath(
        navigationEvent: FocusNavigationEvent
    ): ComponentPath? {

        for (child in children()) {
            val path = child.nextFocusPath(navigationEvent)

            if (path != null) {
                return ComponentPath.path(this, path)
            }
        }

        return null
    }

    private fun focusNext(backwards: Boolean) {
        val focusable = focusableWidgets()
        if (focusable.isEmpty()) return

        val currentIndex = focusable.indexOf(focusedChild)

        val nextIndex = when {
            currentIndex == -1 -> 0
            backwards -> (currentIndex - 1 + focusable.size) % focusable.size
            else -> (currentIndex + 1) % focusable.size
        }

        (focusedChild as? AbstractCalcWidget)?.widget?.isFocused = false

        focusedChild = focusable[nextIndex]
        focusable[nextIndex].widget.isFocused = true

        ensureVisible(focusable[nextIndex])
    }

    private fun ensureVisible(widget: AbstractCalcWidget) {
        val top = widget.y
        val bottom = widget.y + widget.height

        if (top < y) {
            scrollAmount -= (y - top)
        } else if (bottom > y + height) {
            scrollAmount += bottom - (y + height)
        }

        scrollAmount = scrollAmount.coerceIn(0f, getMaxScroll().toFloat())
    }

    override fun keyPressed(event: KeyEvent): Boolean {
        if (InputUtils.isTabKey(event.key)) {
            focusNext(event.hasShiftDown())
            return true
        }

        return focusedChild?.keyPressed(event) ?: false
    }

    override fun charTyped(event: CharacterEvent): Boolean {
        return focusedChild?.charTyped(event) ?: false
    }

    private fun renderScrollbar(
        context: GuiGraphicsExtractor
    ) {
        val contentHeight = getContentHeight()

        if (contentHeight <= height) {
            return
        }

        val thumbHeight =
            maxOf(
                20,
                (height.toFloat() * height / contentHeight).toInt()
            )

        val maxScroll = getMaxScroll()

        val thumbY = y + ((scrollAmount / maxScroll) * (height - thumbHeight)).toInt()

        context.fill(
            x + width - 5,
            thumbY,
            x + width,
            thumbY + thumbHeight,
            Color(155, 155, 155, 200).rgb
        )
    }

    protected fun getMaxScroll(): Int {
        return maxOf(
            0,
            getContentHeight() - height
        )
    }

    override fun updateWidgetNarration(output: NarrationElementOutput) {}

    abstract fun getOutput() : String

}
