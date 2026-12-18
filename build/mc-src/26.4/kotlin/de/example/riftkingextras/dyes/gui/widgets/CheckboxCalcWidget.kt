package de.example.riftkingextras.dyes.gui.widgets

import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.data.CalcValue
import de.example.riftkingextras.dyes.utils.extensions.renderElement
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.Checkbox
import net.minecraft.network.chat.Component


class CheckboxCalcWidget (
    x : Int,
    y : Int,
    width : Int,
    height:  Int,
    message : Component,
    defaultValue : Boolean = false,
    hidden : Boolean = false,
) : AbstractCalcWidget(
    x,
    y,
    width,
    height,
    message,
    Checkbox.builder(Component.literal(""), mc.font)
        .selected(defaultValue)
        .build(),
    hidden
) {

    var checkbox = widget as Checkbox

    override fun extractWidgetRenderState(context: GuiGraphicsExtractor) { val mouseX = context.mouseX(); val mouseY = context.mouseY(); val a = context.partialTicks();
        super.extractWidgetRenderState(context)

        checkbox.x = x + width - 27
        checkbox.y = y + 3
        checkbox.width = 50
        checkbox.height = height - 6
        checkbox.renderElement(context, mouseX, mouseY, a)
    }

    override fun getValue(): CalcValue {
        return CalcValue.BoolVal(checkbox.selected())
    }
}
