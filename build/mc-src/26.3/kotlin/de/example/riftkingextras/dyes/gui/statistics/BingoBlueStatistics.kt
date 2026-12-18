package de.example.riftkingextras.dyes.gui.statistics

import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.CalcContext
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.data.Parsers
import net.minecraft.network.chat.Component

class BingoBlueStatistics(
    x: Int,
    y: Int,
    width: Int,
    height: Int
) : AbstractStatistics(
    x,
    y,
    width,
    height,
    Component.literal("Bingo Blue Dye"),
    listOf(
        StatisticField("Bingo Points", Parsers.INT),),
    Dye.BINGO_BLUE
) {
    override fun getProgress(): Double {
        val context = CalcContext(widgets)

        val bingoPoints = context.getInt("Bingo Points")

        val result = bingoPoints / dye.getDropRate("Bingo Points") + (ProfileStorage.lastPlayedProfile()?.dyeData[Dye.BINGO_BLUE]?.dropped ?: 0)
        return result
    }
}
