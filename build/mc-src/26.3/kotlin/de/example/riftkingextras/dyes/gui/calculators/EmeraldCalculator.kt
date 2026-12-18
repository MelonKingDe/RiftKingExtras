package de.example.riftkingextras.dyes.gui.calculators

import de.example.riftkingextras.dyes.data.CalcContext
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.data.Parsers
import de.example.riftkingextras.dyes.gui.widgets.CheckboxCalcWidget
import de.example.riftkingextras.dyes.gui.widgets.DropDownCalcWidget
import de.example.riftkingextras.dyes.gui.widgets.EditTextCalcWidget
import net.minecraft.network.chat.Component
import java.text.DecimalFormat

class EmeraldCalculator(
    x: Int,
    y: Int,
    width: Int,
    height: Int,
) : AbstractCalculator(
    x,
    y,
    width,
    height,
    Component.literal("Emerald Dye"),
    mapOf(
        "Vincent Dye Buff" to DropDownCalcWidget(x, y, width, 25, Component.literal("Vincent Dye Buff"), listOf("1x", "2x", "3x")),
        "Safaris per hour" to EditTextCalcWidget(x, y, width, 25, Component.literal("Safaris per hour"), Parsers.FLOAT),
        "Common Critters per Safari" to EditTextCalcWidget(x, y, width, 25, Component.literal("Common Critters per Safari"), Parsers.FLOAT),
        "Uncommon Critters per Safari" to EditTextCalcWidget(x, y, width, 25, Component.literal("Uncommon Critters per Safari"), Parsers.FLOAT),
        "Rare Critters per Safari" to EditTextCalcWidget(x, y, width, 25, Component.literal("Rare Critters per Safari"), Parsers.FLOAT),
        "Epic Critters per Safari" to EditTextCalcWidget(x, y, width, 25, Component.literal("Epic Critters per Safari"), Parsers.FLOAT),
        "Legendary Critters per Safari" to EditTextCalcWidget(x, y, width, 25, Component.literal("Legendary Critters per Safari"), Parsers.FLOAT),
        "Sparkling Specialist" to CheckboxCalcWidget(x, y, width, 25, Component.literal("Sparkling Specialist"), true),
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
        val safarisPerHour = context.getFloat("Safaris per hour")
        val commonCritter = context.getFloat("Common Critters per Safari")
        val uncommonCritter = context.getFloat("Uncommon Critters per Safari")
        val rareCritter = context.getFloat("Rare Critters per Safari")
        val epicCritter = context.getFloat("Epic Critters per Safari")
        val legendaryCritter = context.getFloat("Legendary Critters per Safari")

        val sparklingSpecialist = context.getBoolean("Sparkling Specialist")

        val sparklingChance = if (sparklingSpecialist) 2048f else 4096f

        if (safarisPerHour == 0f) {
            return "Invalid Input"
        }

        val safaris = 1f / (commonCritter / Dye.EMERALD.getDropRate("Common") +
                uncommonCritter / Dye.EMERALD.getDropRate("Uncommon") +
                rareCritter / Dye.EMERALD.getDropRate("Rare") +
                epicCritter / Dye.EMERALD.getDropRate("Epic") +
                legendaryCritter / Dye.EMERALD.getDropRate("Legendary")) *
                (1f + (Dye.EMERALD.getDropRate("Sparkling") - 1) / sparklingChance) / vincent
        val result = safaris / safarisPerHour
        return DecimalFormat("#,###.##").format(safaris) + " safaris and " +
                DecimalFormat("#,###.##").format(result) + " hours"
    }
}
