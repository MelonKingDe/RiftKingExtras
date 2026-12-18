package de.example.riftkingextras.dyes.gui.statistics

import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.api.ProfileCache
import de.example.riftkingextras.dyes.api.getMember
import de.example.riftkingextras.dyes.api.objPath
import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.CalcContext
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.data.Parsers
import net.minecraft.client.gui.components.EditBox
import net.minecraft.network.chat.Component

class ChocolateStatistics(
    x: Int,
    y: Int,
    width: Int,
    height: Int
) : AbstractStatistics(
    x,
    y,
    width,
    height,
    Component.literal("Chocolate Dye"),
    listOf(
        StatisticField("Chocolate", Parsers.LONG),),
    Dye.CHOCOLATE,
    requiresApi = true
) {
    override fun loadFromApi() {
        val profileStats = ProfileCache.latestProfile?.getMember(mc.player?.uuid)
        val chocolate = profileStats?.events?.objPath("easter")?.get("chocolate")?.asLong ?: 0L

        (this.widgets["Chocolate"]?.widget as EditBox).value = chocolate.toString()
    }

    override fun getProgress(): Double {
        val context = CalcContext(widgets)

        val chocolate = context.getLong("Chocolate")

        val result = chocolate / 40_000_000_000.0 + (ProfileStorage.lastPlayedProfile()?.dyeData[Dye.CHOCOLATE]?.dropped ?: 0)
        return result
    }
}
