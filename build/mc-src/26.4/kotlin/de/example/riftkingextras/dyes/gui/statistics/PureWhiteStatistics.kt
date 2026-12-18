package de.example.riftkingextras.dyes.gui.statistics

import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.CalcContext
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.data.Parsers
import de.example.riftkingextras.dyes.utils.ScoreboardUtils
import net.minecraft.client.gui.components.EditBox
import net.minecraft.network.chat.Component

class PureWhiteStatistics(
    x: Int,
    y: Int,
    width: Int,
    height: Int
) : AbstractStatistics(
    x,
    y,
    width,
    height,
    Component.literal("Pure White Dye"),
    listOf(
        StatisticField("Bits", Parsers.INT),),
    Dye.PURE_WHITE
) {
    override fun loadFromApi() {
        val bits = ScoreboardUtils.getLineAfter("Bits:").replace(",","").toIntOrNull() ?: 0

        (this.widgets["Bits"]?.widget as EditBox).value = bits.toString()
    }
    
    override fun getProgress(): Double {
        val context = CalcContext(widgets)

        val bits = context.getInt("Bits")

        val result = bits / dye.getDropRate("Bits") + (ProfileStorage.lastPlayedProfile()?.dyeData[Dye.PURE_WHITE]?.dropped ?: 0)
        return result
    }
}
