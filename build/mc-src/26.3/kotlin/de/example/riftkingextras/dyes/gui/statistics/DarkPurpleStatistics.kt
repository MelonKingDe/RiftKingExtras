package de.example.riftkingextras.dyes.gui.statistics

import de.example.riftkingextras.dyes.data.CalcContext
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.data.Parsers
import net.minecraft.network.chat.Component

class DarkPurpleStatistics(
    x: Int,
    y: Int,
    width: Int,
    height: Int
) : AbstractStatistics(
    x,
    y,
    width,
    height,
    Component.literal("Dark Purple Dye"),
    listOf(
        StatisticField("Dark Auction Items Seen", Parsers.INT, true)),
    Dye.DARK_PURPLE
) {
    override fun getProgress(): Double {
        val context = CalcContext(widgets)

        val darkAuctionItems = context.getMultipliedInt("Dark Auction Items Seen")

        val result = darkAuctionItems / dye.getDropRate("Dark Auction")
        return result
    }
}
