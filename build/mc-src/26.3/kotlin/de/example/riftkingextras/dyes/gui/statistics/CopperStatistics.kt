package de.example.riftkingextras.dyes.gui.statistics

import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.CalcContext
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.data.Parsers
import de.example.riftkingextras.dyes.utils.calc.Visitor
import net.minecraft.client.gui.components.EditBox
import net.minecraft.network.chat.Component

class CopperStatistics(
    x: Int,
    y: Int,
    width: Int,
    height: Int
) : AbstractStatistics(
    x,
    y,
    width,
    height,
    Component.literal("Copper Dye"),
    listOf(
        StatisticField("Uncommon Visitor Visits", Parsers.INT, true),
        StatisticField("Rare Visitor Visits", Parsers.INT, true),
        StatisticField("Legendary Visitor Visits", Parsers.INT, true),
        StatisticField("Mythic Visitor Visits", Parsers.INT, true),
        StatisticField("Special Visitor Visits", Parsers.INT, true)),
    Dye.COPPER
) {
    override fun loadFromApi() {
        val visitorData = ProfileStorage.lastPlayedProfile()?.visitorData
        if (visitorData.isNullOrEmpty()) return

        val uncommonVisits = visitorData.filter { it.rarity == Visitor.UNCOMMON }.sumOf { it.visits }
        val rareVisits = visitorData.filter { it.rarity == Visitor.RARE }.sumOf { it.visits }
        val legendaryVisits = visitorData.filter { it.rarity == Visitor.LEGENDARY }.sumOf { it.visits }
        val mythicVisits = visitorData.filter { it.rarity == Visitor.MYTHIC }.sumOf { it.visits }
        val specialVisits = visitorData.filter { it.rarity == Visitor.SPECIAL }.sumOf { it.visits }

        (this.widgets["Uncommon Visitor Visits"]?.widget as EditBox).value = uncommonVisits.toString()
        (this.widgets["Rare Visitor Visits"]?.widget as EditBox).value = rareVisits.toString()
        (this.widgets["Legendary Visitor Visits"]?.widget as EditBox).value = legendaryVisits.toString()
        (this.widgets["Mythic Visitor Visits"]?.widget as EditBox).value = mythicVisits.toString()
        (this.widgets["Special Visitor Visits"]?.widget as EditBox).value = specialVisits.toString()
    }

    override fun getProgress(): Double {
        val context = CalcContext(widgets)

        val uncommonVisits = context.getMultipliedInt("Uncommon Visitor Visits")
        val rareVisits = context.getMultipliedInt("Rare Visitor Visits")
        val legendaryVisits = context.getMultipliedInt("Legendary Visitor Visits")
        val mythicVisits = context.getMultipliedInt("Mythic Visitor Visits")
        val specialVisits = context.getMultipliedInt("Special Visitor Visits")

        val result = uncommonVisits / dye.getDropRate("Uncommon") +
                rareVisits / dye.getDropRate("Rare") +
                legendaryVisits / dye.getDropRate("Legendary") +
                mythicVisits / dye.getDropRate("Mythic") +
                specialVisits / dye.getDropRate("Special")
        return result
    }
}
