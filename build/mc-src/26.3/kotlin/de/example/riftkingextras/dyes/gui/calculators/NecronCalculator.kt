package de.example.riftkingextras.dyes.gui.calculators

import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.CalcContext
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.data.Parsers
import de.example.riftkingextras.dyes.gui.widgets.CheckboxCalcWidget
import de.example.riftkingextras.dyes.gui.widgets.DropDownCalcWidget
import de.example.riftkingextras.dyes.gui.widgets.EditTextCalcWidget
import de.example.riftkingextras.dyes.utils.RngMeter
import net.minecraft.network.chat.Component
import java.text.DecimalFormat

class NecronCalculator(
    x: Int,
    y: Int,
    width: Int,
    height: Int,
) : AbstractCalculator(
    x,
    y,
    width,
    height,
    Component.literal("Necron Dye"),
    mapOf(
        "Vincent Dye Buff" to DropDownCalcWidget(x, y, width, 25, Component.literal("Vincent Dye Buff"), listOf("1x", "2x", "3x")),
        "M7 Runs per hour" to EditTextCalcWidget(x, y, width, 25, Component.literal("M7 Runs per hour"), Parsers.FLOAT),
        "Kismet" to CheckboxCalcWidget(x, y, width, 25, Component.literal("Kismet")),
        "Full Meter" to CheckboxCalcWidget(x, y, width, 25, Component.literal("Full Meter")),
        "Pity Attribute" to EditTextCalcWidget(x, y, width, 25, Component.literal("Pity Attribute"), Parsers.INT,
            defaultValue = ProfileStorage.lastPlayedProfile()?.dyeModifiers["Pity Level"]?.toString() ?: ""),
    )
) {
    override fun getOutput(): String {
        val context = CalcContext(widgets)

        val vincent = when(context.getString("Vincent Dye Buff")) {
            "1x" -> 1f
            "2x" -> 2f
            "3x" -> 3f
            else -> 1f
        }
        val runsPerHour = context.getFloat("M7 Runs per hour")
        val kismet = context.getBoolean("Kismet")
        val fullMeter = context.getBoolean("Full Meter")
        val pityShard = context.getInt("Pity Attribute")

        if (runsPerHour == 0f) {
            return "Invalid Input"
        }
        val result = if (fullMeter) {
            RngMeter.M7.maxMeter / (runsPerHour * 300f * (1f + pityShard / 100f))
        } else {
            (Dye.NECRON.getDropRate("M7") / runsPerHour / if (kismet) 2f else 1f )/ vincent
        }
        return DecimalFormat("#,###.##").format(result) + " hours"
    }
}
