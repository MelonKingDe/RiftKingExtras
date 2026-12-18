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

class BrickRedCalculator(
    x : Int,
    y : Int,
    width : Int,
    height : Int,
) : AbstractCalculator(
    x,
    y,
    width,
    height,
    Component.literal("Brick Red Dye"),
    mapOf(
        "Vincent Dye Buff" to DropDownCalcWidget(x, y, width, 25, Component.literal("Vincent Dye Buff"), listOf("1x", "2x", "3x")),
        "Boss Tier" to DropDownCalcWidget(x, y, width, 25, Component.literal("Boss Tier"), listOf("Tier 1", "Tier 2", "Tier 3", "Tier 4", "Tier 5"), default = "Tier 5"),
        "Bosses per hour" to EditTextCalcWidget(x, y, width, 25, Component.literal("Bosses per hour"), Parsers.FLOAT),
        "Magic Find" to EditTextCalcWidget(x, y, width, 25, Component.literal("Magic Find"), Parsers.FLOAT),
        "Aatrox Slayer XP Buff" to CheckboxCalcWidget(x, y, width, 25, Component.literal("Aatrox Slayer XP Buff")),
        "Aatrox SLASHED Pricing" to CheckboxCalcWidget(x, y, width, 25, Component.literal("Aatrox SLASHED Pricing")),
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
        val tier = context.getString("Boss Tier")
        val bossesPerHour = context.getFloat("Bosses per hour")
        val magicFind = context.getFloat("Magic Find")
        val xpBuff = if (context.getBoolean("Aatrox Slayer XP Buff")) 1.25f else 1f
        val slashedPricing = if (context.getBoolean("Aatrox SLASHED Pricing")) 0.5f else 1f
        val fullMeter = context.getBoolean("Full Meter")
        val pityShard = context.getInt("Pity Attribute")

        val (coinsPerBoss, xpPerBoss, oddsPerBoss) = when(tier) {
            "Tier 1" -> Triple(2000f, 5f, Dye.BRICK_RED.getDropRate("T1").toFloat())
            "Tier 2" -> Triple(7500f, 25f, Dye.BRICK_RED.getDropRate("T2").toFloat())
            "Tier 3" -> Triple(20000f, 100f, Dye.BRICK_RED.getDropRate("T3").toFloat())
            "Tier 4" -> Triple(50000f, 500f, Dye.BRICK_RED.getDropRate("T4").toFloat())
            "Tier 5" -> Triple(100000f, 1500f, Dye.BRICK_RED.getDropRate("T5").toFloat())
            else -> Triple(0f, 0f, 0f)
        }

        if (bossesPerHour == 0f || coinsPerBoss == 0f) {
            return "Invalid Input"
        }

        val coins = if (fullMeter) {
            RngMeter.SPIDER.maxMeter / (xpPerBoss * xpBuff * (1f + pityShard / 100f)) * coinsPerBoss * slashedPricing
        } else {
            oddsPerBoss / (1f + magicFind / 100f) * coinsPerBoss * slashedPricing / vincent
        }

        val result = if (fullMeter) {
            RngMeter.SPIDER.maxMeter / (bossesPerHour * xpPerBoss * xpBuff * (1f + pityShard / 100f))
        } else {
            (oddsPerBoss / (1f + magicFind / 100f) / (bossesPerHour)) / vincent
        }
        return DecimalFormat("#,###.##").format(result) + " hours and ${DecimalFormat("#,###.##").format(coins)} coins"
    }
}
