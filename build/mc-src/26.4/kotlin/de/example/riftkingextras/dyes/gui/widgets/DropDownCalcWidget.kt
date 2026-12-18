package de.example.riftkingextras.dyes.gui.widgets

import de.example.riftkingextras.dyes.data.CalcValue
import de.example.riftkingextras.dyes.utils.extensions.renderElement
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.CycleButton
import net.minecraft.network.chat.Component

class DropDownCalcWidget (
    x : Int,
    y : Int,
    width : Int,
    height:  Int,
    message : Component,
    values : List<String> = listOf(),
    default : String = values.first(),
    hidden : Boolean = false,
) : AbstractCalcWidget(
    x,
    y,
    width,
    height,
    message,
    CycleButton.builder<String>(
        { s : String -> Component.literal(s)},
        {default})
        .withValues(values)
        .displayOnlyValue()
        .create(
        x,
        y,
        width,
        height,
        message
    ),
    hidden
) {
    val cycleButton = widget as CycleButton<*>

    override fun extractWidgetRenderState(context: GuiGraphicsExtractor) { val mouseX = context.mouseX(); val mouseY = context.mouseY(); val a = context.partialTicks();
        super.extractWidgetRenderState(context)

        cycleButton.x = x + width - 85
        cycleButton.y = y + 3
        cycleButton.width = 75
        cycleButton.height = height - 6
        cycleButton.renderElement(context, mouseX, mouseY, a)
    }

    override fun getValue(): CalcValue {
        return CalcValue.StringVal(cycleButton.value.toString())
    }
}
