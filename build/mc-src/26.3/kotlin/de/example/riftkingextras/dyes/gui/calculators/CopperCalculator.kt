package de.example.riftkingextras.dyes.gui.calculators

import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.CalcContext
import de.example.riftkingextras.dyes.data.Parsers
import de.example.riftkingextras.dyes.gui.widgets.CheckboxCalcWidget
import de.example.riftkingextras.dyes.gui.widgets.DropDownCalcWidget
import de.example.riftkingextras.dyes.gui.widgets.EditTextCalcWidget
import de.example.riftkingextras.dyes.utils.calc.Visitor
import de.example.riftkingextras.dyes.utils.calc.VisitorTable
import net.minecraft.network.chat.Component
import java.text.DecimalFormat

class CopperCalculator(
    x: Int,
    y: Int,
    width: Int,
    height: Int,
) : AbstractCalculator(
    x,
    y,
    width,
    height,
    Component.literal("Copper Dye"),
    mapOf(
        "Vincent Dye Buff" to DropDownCalcWidget(x, y, width, 25, Component.literal("Vincent Dye Buff"), listOf("1x", "2x", "3x")),
        "Visitors per hour" to EditTextCalcWidget(x, y, width, 25, Component.literal("Visitors per hour"), Parsers.FLOAT),
        "Finnegan Blooming Business" to CheckboxCalcWidget(x, y, width, 25, Component.literal("Finnegan Blooming Business")),
        "Copper Talisman Level" to DropDownCalcWidget(x, y, width, 25, Component.literal("Copper Talisman Level"), listOf("None", "Talisman", "Ring", "Artifact")),
        "Charmed Visitors" to DropDownCalcWidget(x, y, width, 25, Component.literal("Charmed Visitors"), listOf("None", "All", "Rare+", "Legendary+", "Mythic+", "Special"))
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
        val visitorsPerHour = context.getFloat("Visitors per hour")
        val bloomingBusiness = context.getBoolean("Finnegan Blooming Business")
        val copperTalisman = when(context.getString("Copper Talisman Level")) {
            "Talisman" -> 1
            "Ring" -> 2
            "Artifact" -> 3
            else -> 0
        }
        val fancyVisit = ProfileStorage.lastPlayedProfile()?.dyeModifiers["Fancy Visit Level"] ?: 0
        val charmed = when(context.getString("Charmed Visitors")) {
            "None" -> null
            "All" -> Visitor.UNCOMMON
            "Rare+" -> Visitor.RARE
            "Legendary+" -> Visitor.LEGENDARY
            "Mythic+" -> Visitor.MYTHIC
            "Special" -> Visitor.SPECIAL
            else -> null
        }

        if (visitorsPerHour == 0f) {
            return "Invalid Input"
        }

        val result = VisitorTable(bloomingBusiness,
            fancyVisit, 
            copperTalisman,
            charmed).getAverageDropChance() / visitorsPerHour / vincent
        return DecimalFormat("#,###.##").format(result) + " hours"
    }
}
