package de.example.riftkingextras.dyes.gui.statistics

import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.CalcContext
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.data.Parsers
import net.minecraft.client.gui.components.EditBox
import net.minecraft.network.chat.Component

class WildStrawberryStatistics(
    x: Int,
    y: Int,
    width: Int,
    height: Int
) : AbstractStatistics(
    x,
    y,
    width,
    height,
    Component.literal("Wild Strawberry Dye"),
    listOf(
        StatisticField("Crop Blocks Broken", Parsers.INT, true),
        StatisticField("Vincent Visitor Visits", Parsers.INT, true),
        StatisticField("Overbloom", Parsers.FLOAT)),
    Dye.WILD_STRAWBERRY
) {
    override fun loadFromApi() {
        val visitorData = ProfileStorage.lastPlayedProfile()?.visitorData
        if (visitorData.isNullOrEmpty()) return

        val vincentVisits = visitorData.filter { it.name == "Vincent" }.sumOf { it.visits }

        (this.widgets["Vincent Visitor Visits"]?.widget as EditBox).value = vincentVisits.toString()
    }

    override fun getProgress(): Double {
        val context = CalcContext(widgets)

        val crops = context.getMultipliedInt("Crop Blocks Broken")
        val vincentVisits = context.getMultipliedInt("Vincent Visitor Visits")
        val overbloom = context.getFloat("Overbloom")

        val result = crops / dye.getDropRate("Crop") * (1.0 + overbloom / 100.0) +
                vincentVisits / dye.getDropRate("Vincent")
        return result
    }
}
