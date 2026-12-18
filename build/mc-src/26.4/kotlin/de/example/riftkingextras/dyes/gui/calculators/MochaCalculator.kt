package de.example.riftkingextras.dyes.gui.calculators

import de.example.riftkingextras.dyes.data.CalcContext
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.data.Parsers
import de.example.riftkingextras.dyes.gui.widgets.DropDownCalcWidget
import de.example.riftkingextras.dyes.gui.widgets.EditTextCalcWidget
import net.minecraft.network.chat.Component
import java.text.DecimalFormat

class MochaCalculator(
    x: Int,
    y: Int,
    width: Int,
    height: Int,
) : AbstractCalculator(
    x,
    y,
    width,
    height,
    Component.literal("Mocha Dye"),
    mapOf(
        "Vincent Dye Buff" to DropDownCalcWidget(x, y, width, 25, Component.literal("Vincent Dye Buff"), listOf("1x", "2x", "3x")),
        "Potion Level" to DropDownCalcWidget(x, y, width, 25, Component.literal("Potion Level"), listOf("T1", "T2", "T3", "T4", "T5", "T6", "T7", "T8"), "T7"),
        "Potions per hour" to EditTextCalcWidget(x, y, width, 25, Component.literal("Potions per hour"), Parsers.FLOAT),
        "Cost per three Potions" to EditTextCalcWidget(x, y, width, 25, Component.literal("Cost per three Potions"), Parsers.FLOAT))
) {
    override fun getOutput(): String {
        val context = CalcContext(widgets)

        val vincent = when(context.getString("Vincent Dye Buff")) {
            "1x" -> 1f
            "2x" -> 2f
            "3x" -> 3f
            else -> 1f
        }
        val baseChance = Dye.MOCHA.getDropRate(context.getString("Potion Level")).toFloat()
        val potionsPerHour = context.getFloat("Potions per hour")
        val cost = context.getFloat("Cost per three Potions") / 3f

        if (baseChance == 0f || potionsPerHour == 0f) {
            return "Invalid Input"
        }
        val result = baseChance / potionsPerHour / vincent
        return DecimalFormat("#,###.##").format(result) + " hours" +
                if (cost != 0f) {
                    " " + DecimalFormat("#,###.##").format(baseChance * cost / vincent) + " coins"
                } else ""
    }
}
