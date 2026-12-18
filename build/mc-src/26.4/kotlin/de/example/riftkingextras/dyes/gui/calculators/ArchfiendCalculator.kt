package de.example.riftkingextras.dyes.gui.calculators

import de.example.riftkingextras.dyes.data.CalcContext
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.data.Parsers
import de.example.riftkingextras.dyes.gui.widgets.CheckboxCalcWidget
import de.example.riftkingextras.dyes.gui.widgets.DropDownCalcWidget
import de.example.riftkingextras.dyes.gui.widgets.EditTextCalcWidget
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.network.chat.Component
import java.text.DecimalFormat

class ArchfiendCalculator(
    x: Int,
    y: Int,
    width: Int,
    height: Int,
) : AbstractCalculator(
    x,
    y,
    width,
    height,
    Component.literal("Archfiend Dye"),
    mapOf(
        "Vincent Dye Buff" to DropDownCalcWidget(x, y, width, 25, Component.literal("Vincent Dye Buff"), listOf("1x", "2x", "3x")),
        "Buying Archfiend Dice" to CheckboxCalcWidget(x, y, width, 25, Component.literal("Buying Archfiend Dice"), true),
        "Archfiend Dice Price" to EditTextCalcWidget(x, y, width, 25, Component.literal("Archfiend Dice Price"), Parsers.FLOAT),
        "High Class Archfiend Dice Price" to EditTextCalcWidget(x, y, width, 25, Component.literal("High Class Archfiend Dice Price"), Parsers.FLOAT),
        "Inferno Demonlord T4 per hour" to EditTextCalcWidget(x, y, width, 25, Component.literal("Inferno Demonlord T4 per hour"), Parsers.FLOAT),
        "Magic Find" to EditTextCalcWidget(x, y, width, 25, Component.literal("Magic Find"), Parsers.FLOAT)),
) {

    override fun extractWidgetRenderState(context: GuiGraphicsExtractor) { val mouseX = context.mouseX(); val mouseY = context.mouseY(); val partialTick = context.partialTicks();
        if (CalcContext(widgets).getBoolean("Buying Archfiend Dice")) {
            widgets["Archfiend Dice Price"]?.hidden = false
            widgets["High Class Archfiend Dice Price"]?.hidden = false
            widgets["Inferno Demonlord T4 per hour"]?.hidden = true
            widgets["Magic Find"]?.hidden = true
        } else {
            widgets["Archfiend Dice Price"]?.hidden = true
            widgets["High Class Archfiend Dice Price"]?.hidden = true
            widgets["Inferno Demonlord T4 per hour"]?.hidden = false
            widgets["Magic Find"]?.hidden = false
        }

        super.extractWidgetRenderState(context)
    }
    override fun getOutput(): String {

        val context = CalcContext(widgets)
        val vincent = when(context.getString("Vincent Dye Buff")) {
            "1x" -> 1f
            "2x" -> 2f
            "3x" -> 3f
            else -> 1f
        }
        val buyingDice = context.getBoolean("Buying Archfiend Dice")
        val archfiendPrice = context.getFloat("Archfiend Dice Price")
        val highClassPrice = context.getFloat("High Class Archfiend Dice Price")
        val bossesPerHour = context.getFloat("Inferno Demonlord T4 per hour")
        val magicFind = context.getFloat("Magic Find")

        if ((buyingDice && archfiendPrice == 0f && highClassPrice == 0f) || (!buyingDice && bossesPerHour == 0f)) {
            return "Invalid Input"
        }

        val archfiendDropRate = Dye.ARCHFIEND.getDropRate("Archfiend")
        val highClassDropRate = Dye.ARCHFIEND.getDropRate("High Class")

        val shouldRollArchfiend = (archfiendDropRate / 24f / vincent * (archfiendPrice + 984_000f)) <
                (highClassDropRate / 16f / vincent * (highClassPrice + 5_600_000)) || highClassPrice == 0f

        val hours = if (buyingDice) {
            0f
        } else {
            val archfiendPerHour = (0.01f * (1f + magicFind / 100f)) * bossesPerHour
            val highclassPerHour = (0.0025f * (1f + magicFind / 100f)) * bossesPerHour
            1f / (archfiendPerHour / (archfiendDropRate / 24f / vincent) + highclassPerHour / (highClassDropRate / 16f / vincent))
        }

        var result : String

        if (!buyingDice) result = DecimalFormat("#,###.##").format(hours) + " hours" else {
            if (shouldRollArchfiend) {
                result = DecimalFormat("#,###").format(archfiendDropRate / 24f / vincent) +
                        " archfiend dice and " +
                        DecimalFormat("#,###").format(archfiendDropRate / 24f / vincent * (archfiendPrice + 984_000f)) +
                        " coins"
            } else {
                result = DecimalFormat("#,###").format(highClassDropRate / 16f / vincent) +
                        " high class archfiend dice and " +
                        DecimalFormat("#,###").format(highClassDropRate / 16f / vincent * (highClassPrice + 5_600_000)) +
                        " coins"
            }
        }

        return result
    }
}
