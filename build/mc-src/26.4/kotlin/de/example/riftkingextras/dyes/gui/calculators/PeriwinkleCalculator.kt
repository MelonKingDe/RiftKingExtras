package de.example.riftkingextras.dyes.gui.calculators

import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.CalcContext
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.data.Parsers
import de.example.riftkingextras.dyes.gui.widgets.CheckboxCalcWidget
import de.example.riftkingextras.dyes.gui.widgets.DropDownCalcWidget
import de.example.riftkingextras.dyes.gui.widgets.EditTextCalcWidget
import net.minecraft.network.chat.Component
import java.text.DecimalFormat

class PeriwinkleCalculator(
    x: Int,
    y: Int,
    width: Int,
    height: Int,
) : AbstractCalculator(
    x,
    y,
    width,
    height,
    Component.literal("Periwinkle Dye"),
    mapOf(
        "Vincent Dye Buff" to DropDownCalcWidget(x, y, width, 25, Component.literal("Vincent Dye Buff"), listOf("1x", "2x", "3x")),
        "Mob Level" to EditTextCalcWidget(x, y, width, 25, Component.literal("Mob Level"), Parsers.INT),
        "Kills per hour" to EditTextCalcWidget(x, y, width, 25, Component.literal("Kills per hour"), Parsers.FLOAT),
        "Only Runic" to CheckboxCalcWidget(x, y, width, 25, Component.literal("Only Runic")),
        "Magic Find" to EditTextCalcWidget(x, y, width, 25, Component.literal("Magic Find"), Parsers.FLOAT,
            defaultValue = ProfileStorage.lastPlayedProfile()?.dyeData[Dye.PERIWINKLE]?.statistics["Magic Find"]?.asFloat()?.toString() ?: "")),
) {
    override fun getOutput(): String {
        val context = CalcContext(widgets)

        val vincent = when(context.getString("Vincent Dye Buff")) {
            "1x" -> 1f
            "2x" -> 2f
            "3x" -> 3f
            else -> 1f
        }
        val baseChance = when(context.getInt("Mob Level")) {
            in 1..49 -> Dye.PERIWINKLE.getDropRate("T1").toFloat()
            in 50..99 -> Dye.PERIWINKLE.getDropRate("T2").toFloat()
            in 100..149 -> Dye.PERIWINKLE.getDropRate("T3").toFloat()
            in 150..199 -> Dye.PERIWINKLE.getDropRate("T4").toFloat()
            in 200..Int.MAX_VALUE -> Dye.PERIWINKLE.getDropRate("T5").toFloat()
            else -> 0f
        }
        val onlyRunic = context.getBoolean("Only Runic")
        val killsPerHour = context.getFloat("Kills per hour") / if (onlyRunic) 1f else 200f
        val magicFind = context.getFloat("Magic Find")

        if (killsPerHour == 0f || baseChance == 0f) {
            return "Invalid Input"
        }
        val result = baseChance / killsPerHour / (1 + magicFind / 100) / vincent
        return DecimalFormat("#,###.##").format(result) + " hours"
    }
}
