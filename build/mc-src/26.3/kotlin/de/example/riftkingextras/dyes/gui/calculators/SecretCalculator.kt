package de.example.riftkingextras.dyes.gui.calculators

import de.example.riftkingextras.dyes.data.CalcContext
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.data.Parsers
import de.example.riftkingextras.dyes.gui.widgets.DropDownCalcWidget
import de.example.riftkingextras.dyes.gui.widgets.EditTextCalcWidget
import net.minecraft.network.chat.Component
import java.text.DecimalFormat

class SecretCalculator(
    x: Int,
    y: Int,
    width: Int,
    height: Int,
) : AbstractCalculator(
    x,
    y,
    width,
    height,
    Component.literal("Secret Dye"),
    mapOf(
        "Vincent Dye Buff" to DropDownCalcWidget(x, y, width, 25, Component.literal("Vincent Dye Buff"), listOf("1x", "2x", "3x")),
        "Secrets per hour" to EditTextCalcWidget(x, y, width, 25, Component.literal("Secrets per hour"), Parsers.FLOAT))
) {
    override fun getOutput(): String {
        val context = CalcContext(widgets)

        val vincent = when(context.getString("Vincent Dye Buff")) {
            "1x" -> 1f
            "2x" -> 2f
            "3x" -> 3f
            else -> 1f
        }
        val secretsPerHour = context.getFloat("Secrets per hour")

        if (secretsPerHour == 0f) {
            return "Invalid Input"
        }
        val result = Dye.SECRET.getDropRate("Secret") / secretsPerHour / vincent
        return DecimalFormat("#,###.##").format(result) + " hours"
    }
}
