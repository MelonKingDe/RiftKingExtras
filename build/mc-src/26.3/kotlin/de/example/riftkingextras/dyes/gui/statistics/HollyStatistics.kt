package de.example.riftkingextras.dyes.gui.statistics

import de.example.riftkingextras.dyes.data.CalcContext
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.data.Parsers
import net.minecraft.network.chat.Component

class HollyStatistics(
    x: Int,
    y: Int,
    width: Int,
    height: Int
) : AbstractStatistics(
    x,
    y,
    width,
    height,
    Component.literal("Holly Dye"),
    listOf(
        StatisticField("Red Gifts given/opened", Parsers.INT, true)),
    Dye.HOLLY
) {
    override fun getProgress(): Double {
        val context = CalcContext(widgets)

        val gifts = context.getMultipliedInt("Red Gifts given/opened")

        val result = gifts / dye.getDropRate("Red Gift")
        return result
    }
}
