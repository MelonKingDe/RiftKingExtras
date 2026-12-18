package de.example.riftkingextras.dyes.gui.calculators

import de.example.riftkingextras.dyes.data.CalcContext
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.data.Parsers
import de.example.riftkingextras.dyes.gui.widgets.CheckboxCalcWidget
import de.example.riftkingextras.dyes.gui.widgets.DropDownCalcWidget
import de.example.riftkingextras.dyes.gui.widgets.EditTextCalcWidget
import net.minecraft.network.chat.Component
import java.text.DecimalFormat

class TentacleCalculator(
    x: Int,
    y: Int,
    width: Int,
    height: Int,
) : AbstractCalculator(
    x,
    y,
    width,
    height,
    Component.literal("Tentacle Dye"),
    mapOf(
        "Vincent Dye Buff" to DropDownCalcWidget(x, y, width, 25, Component.literal("Vincent Dye Buff"), listOf("1x", "2x", "3x")),
        "Kuudra Tier" to DropDownCalcWidget(x, y, width, 25, Component.literal("Kuudra Tier"), listOf("Basic", "Hot", "Burning", "Fiery", "Infernal")),
        "Runs per hour" to EditTextCalcWidget(x, y, width, 25, Component.literal("Runs per hour"), Parsers.FLOAT),
        "Kismet" to CheckboxCalcWidget(x, y, width, 25, Component.literal("Kismet")))
) {
    override fun getOutput(): String {
        val context = CalcContext(widgets)

        val vincent = when(context.getString("Vincent Dye Buff")) {
            "1x" -> 1f
            "2x" -> 2f
            "3x" -> 3f
            else -> 1f
        }
        val baseChance = Dye.TENTACLE.getDropRate(context.getString("Kuudra Tier"))
        val runsPerHour = context.getFloat("Runs per hour")
        val kismet = context.getBoolean("Kismet")

        if (baseChance == 0.0 || runsPerHour == 0f) {
            return "Invalid Input"
        }
        val result = baseChance / runsPerHour / vincent / if (kismet) 2f else 1f
        return DecimalFormat("#,###.##").format(result) + " hours"
    }
}
