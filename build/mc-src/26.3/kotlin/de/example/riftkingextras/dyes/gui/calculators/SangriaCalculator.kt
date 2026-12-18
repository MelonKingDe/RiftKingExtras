package de.example.riftkingextras.dyes.gui.calculators

import de.example.riftkingextras.dyes.data.CalcContext
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.data.Parsers
import de.example.riftkingextras.dyes.gui.widgets.CheckboxCalcWidget
import de.example.riftkingextras.dyes.gui.widgets.DropDownCalcWidget
import de.example.riftkingextras.dyes.gui.widgets.EditTextCalcWidget
import de.example.riftkingextras.dyes.utils.RngMeter
import net.minecraft.network.chat.Component
import java.text.DecimalFormat

class SangriaCalculator(
    x : Int,
    y : Int,
    width : Int,
    height : Int,
) : AbstractCalculator(
    x,
    y,
    width,
    height,
    Component.literal("Sangria Dye"),
    mapOf(
        "Vincent Dye Buff" to DropDownCalcWidget(x, y, width, 25, Component.literal("Vincent Dye Buff"), listOf("1x", "2x", "3x")),
        "Boss Tier" to DropDownCalcWidget(x, y, width, 25, Component.literal("Boss Tier"), listOf("Tier 1", "Tier 2", "Tier 3", "Tier 4", "Tier 5"), default = "Tier 4"),
        "Bosses per hour" to EditTextCalcWidget(x, y, width, 25, Component.literal("Bosses per hour"), Parsers.FLOAT),
        "Magic Find" to EditTextCalcWidget(x, y, width, 25, Component.literal("Magic Find"), Parsers.FLOAT),
        "Full Meter" to CheckboxCalcWidget(x, y, width, 25, Component.literal("Full Meter")),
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
        val tier = context.getString("Boss Tier")
        val bossesPerHour = context.getFloat("Bosses per hour")
        val magicFind = context.getFloat("Magic Find")
        val fullMeter = context.getBoolean("Full Meter")

        val (motesPerBoss, xpPerBoss, oddsPerBoss) = when(tier) {
            "Tier 1" -> Triple(2000f, 10f, Dye.SANGRIA.getDropRate("T1").toFloat())
            "Tier 2" -> Triple(4000f, 25f, Dye.SANGRIA.getDropRate("T2").toFloat())
            "Tier 3" -> Triple(5000f, 60f, Dye.SANGRIA.getDropRate("T3").toFloat())
            "Tier 4" -> Triple(7000f, 120f, Dye.SANGRIA.getDropRate("T4").toFloat())
            "Tier 5" -> Triple(10000f, 150f, Dye.SANGRIA.getDropRate("T5").toFloat())
            else -> Triple(0f, 0f, 0f)
        }

        if (bossesPerHour == 0f || motesPerBoss == 0f) {
            return "Invalid Input"
        }

        val motes = if (fullMeter) {
            RngMeter.VAMPIRE.maxMeter / xpPerBoss  * motesPerBoss
        } else {
            oddsPerBoss / (1f + magicFind / 100f) * motesPerBoss / vincent
        }

        val result = if (fullMeter) {
            RngMeter.VAMPIRE.maxMeter / (bossesPerHour * xpPerBoss)
        } else {
            (oddsPerBoss / (1f + magicFind / 100f) / (bossesPerHour)) / vincent
        }
        return DecimalFormat("#,###.##").format(result) + " hours and ${DecimalFormat("#,###.##").format(motes)} motes"
    }
}
