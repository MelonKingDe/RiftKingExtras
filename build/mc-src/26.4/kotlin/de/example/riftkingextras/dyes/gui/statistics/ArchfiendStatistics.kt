package de.example.riftkingextras.dyes.gui.statistics

import de.example.riftkingextras.dyes.data.CalcContext
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.data.Parsers
import net.minecraft.network.chat.Component

class ArchfiendStatistics(
    x: Int,
    y: Int,
    width: Int,
    height: Int
) : AbstractStatistics(
    x,
    y,
    width,
    height,
    Component.literal("Archfiend Dye"),
    listOf(
        StatisticField("Archfiend Dice Rolls", Parsers.INT, true),
        StatisticField("High Class Archfiend Dice Rolls", Parsers.INT, true)),
    Dye.ARCHFIEND
) {
    override fun getProgress(): Double {
        val context = CalcContext(widgets)

        val archfiendRolls = context.getMultipliedInt("Archfiend Dice Rolls")
        val highClassRolls = context.getMultipliedInt("High Class Archfiend Dice Rolls")

        val result = archfiendRolls / dye.getDropRate("Archfiend") + highClassRolls / dye.getDropRate("High Class")
        return result
    }
}
