package de.example.riftkingextras.dyes.gui.calculators

import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.CalcContext
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.data.Parsers
import de.example.riftkingextras.dyes.gui.widgets.DropDownCalcWidget
import de.example.riftkingextras.dyes.gui.widgets.EditTextCalcWidget
import net.minecraft.network.chat.Component
import java.text.DecimalFormat

class PearlescentCalculator(
    x: Int,
    y: Int,
    width: Int,
    height: Int,
) : AbstractCalculator(
    x,
    y,
    width,
    height,
    Component.literal("Pearlescent Dye"),
    mapOf(
        "Vincent Dye Buff" to DropDownCalcWidget(x, y, width, 25, Component.literal("Vincent Dye Buff"), listOf("1x", "2x", "3x")),
        "Base Chance" to DropDownCalcWidget(x, y, width, 25, Component.literal("Tier of Mob"), listOf("T1", "T2", "T3")),
        "Kills per hour" to EditTextCalcWidget(x, y, width, 25, Component.literal("Kills per hour"), Parsers.FLOAT),
        "Magic Find" to EditTextCalcWidget(x, y, width, 25, Component.literal("Magic Find"), Parsers.FLOAT,
            defaultValue = ProfileStorage.lastPlayedProfile()?.dyeData[Dye.PEARLESCENT]?.statistics["Magic Find"]?.asFloat()?.toString() ?: "")),
) {
    override fun getOutput(): String {
        val context = CalcContext(widgets)

        val vincent = when(context.getString("Vincent Dye Buff")) {
            "1x" -> 1f
            "2x" -> 2f
            "3x" -> 3f
            else -> 1f
        }
        val baseChance = when(context.getString("Base Chance")) {
            "T1" -> Dye.PEARLESCENT.getDropRate("T1").toFloat()
            "T2" -> Dye.PEARLESCENT.getDropRate("T2").toFloat()
            "T3" -> Dye.PEARLESCENT.getDropRate("T3").toFloat()
            else -> 0f
        }
        val killsPerHour = context.getFloat("Kills per hour")
        val magicFind = context.getFloat("Magic Find")

        if (killsPerHour == 0f || baseChance == 0f) {
            return "Invalid Input"
        }
        val result = baseChance / killsPerHour / (1 + magicFind / 100) / vincent
        return DecimalFormat("#,###.##").format(result) + " hours"
    }
}
