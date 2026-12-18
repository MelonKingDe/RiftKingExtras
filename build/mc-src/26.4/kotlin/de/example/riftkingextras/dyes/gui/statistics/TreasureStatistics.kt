package de.example.riftkingextras.dyes.gui.statistics

import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.api.ProfileCache
import de.example.riftkingextras.dyes.api.getMember
import de.example.riftkingextras.dyes.data.CalcContext
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.data.Parsers
import net.minecraft.client.gui.components.EditBox
import net.minecraft.network.chat.Component

class TreasureStatistics(
    x: Int,
    y: Int,
    width: Int,
    height: Int
) : AbstractStatistics(
    x,
    y,
    width,
    height,
    Component.literal("Treasure Dye"),
    listOf(
        StatisticField("Good Treasure Catches", Parsers.INT, true),
        StatisticField("Great Treasure Catches", Parsers.INT, true),
        StatisticField("Outstanding Treasure Catches", Parsers.INT, true)),
    Dye.TREASURE,
    requiresApi = true
) {
    override fun loadFromApi() {
        val profileStats = ProfileCache.latestProfile?.getMember(mc.player?.uuid)
        val itemsFished = profileStats?.playerStats?.itemsFished

        val goodCatches = itemsFished?.get("treasure") ?: 0
        val greatCatches = itemsFished?.get("large_treasure") ?: 0
        val outstandingCatches = itemsFished?.get("outstanding") ?: 0

        (this.widgets["Good Treasure Catches"]?.widget as EditBox).value = goodCatches.toString()
        (this.widgets["Great Treasure Catches"]?.widget as EditBox).value = greatCatches.toString()
        (this.widgets["Outstanding Treasure Catches"]?.widget as EditBox).value = outstandingCatches.toString()
    }

    override fun getProgress(): Double {
        val context = CalcContext(widgets)

        val goodCatches = context.getMultipliedInt("Good Treasure Catches")
        val greatCatches = context.getMultipliedInt("Great Treasure Catches")
        val outstandingCatches = context.getMultipliedInt("Outstanding Treasure Catches")

        val result = goodCatches / dye.getDropRate("Good") +
                greatCatches / dye.getDropRate("Great") +
                outstandingCatches / dye.getDropRate("Outstanding")
        return result
    }
}
