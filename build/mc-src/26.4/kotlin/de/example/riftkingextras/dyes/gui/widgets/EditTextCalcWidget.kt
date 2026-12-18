package de.example.riftkingextras.dyes.gui.widgets

import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.data.CalcValue
import de.example.riftkingextras.dyes.utils.extensions.renderElement
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.EditBox
import net.minecraft.network.chat.Component

class EditTextCalcWidget(
    x: Int,
    y: Int,
    width: Int,
    height: Int,
    message: Component,
    private val parser : (String) -> CalcValue,
    hidden : Boolean = false,
    val defaultValue : String = ""
) : AbstractCalcWidget(
    x,
    y,
    width,
    height,
    message,
    EditBox(
        mc.font,
        x + width - 75,
        y + 2,
        75,
        height - 4,
        message,
        ),
    hidden
) {
    val editBox = widget as EditBox

    init {
        editBox.value = defaultValue
    }

    override fun extractWidgetRenderState(context: GuiGraphicsExtractor) { val mouseX = context.mouseX(); val mouseY = context.mouseY(); val a = context.partialTicks();
        super.extractWidgetRenderState(context)

        editBox.setHint(Component.literal("0"))

        editBox.x = x + width - 85
        editBox.y = y + 3
        editBox.width = 75
        editBox.height = height - 6
        editBox.renderElement(context, mouseX, mouseY, a)
    }
        override fun getValue(): CalcValue {
            return parser(editBox.value)
    }
}
