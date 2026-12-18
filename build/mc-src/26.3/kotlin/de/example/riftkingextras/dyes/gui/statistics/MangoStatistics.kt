package de.example.riftkingextras.dyes.gui.statistics

import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.api.ProfileCache
import de.example.riftkingextras.dyes.api.getMember
import de.example.riftkingextras.dyes.api.objPath
import de.example.riftkingextras.dyes.data.CalcContext
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.data.Parsers
import net.minecraft.client.gui.components.EditBox
import net.minecraft.network.chat.Component

class MangoStatistics(
    x: Int,
    y: Int,
    width: Int,
    height: Int
) : AbstractStatistics(
    x,
    y,
    width,
    height,
    Component.literal("Mango Dye"),
    listOf(
        StatisticField("Fig Tree Gifts", Parsers.INT, true),
        StatisticField("Mangrove Tree Gifts", Parsers.INT, true),
        StatisticField("Helix Tree Gifts", Parsers.INT, true),
        ),
    Dye.MANGO,
    requiresApi = true
) {
    override fun loadFromApi() {
        val profileStats = ProfileCache.latestProfile?.getMember(mc.player?.uuid)

        val treeGifts = profileStats?.foraging?.objPath("tree_gifts")

        val figGifts = treeGifts?.get("FIG")?.asInt ?: 0
        val mangroveGifts = treeGifts?.get("MANGROVE")?.asInt ?: 0
        val helixGifts = treeGifts?.get("HELIX")?.asInt ?: 0

        (this.widgets["Fig Tree Gifts"]?.widget as EditBox).value = figGifts.toString()
        (this.widgets["Mangrove Tree Gifts"]?.widget as EditBox).value = mangroveGifts.toString()
        (this.widgets["Helix Tree Gifts"]?.widget as EditBox).value = helixGifts.toString()
    }

    override fun getProgress(): Double {
        val context = CalcContext(widgets)

        val legacyLogsBroken = context.getMultipliedInt("Logs Broken", legacy = true)
        val fig = context.getMultipliedInt("Fig Tree Gifts")
        val mangrove = context.getMultipliedInt("Mangrove Tree Gifts")
        val helix = context.getMultipliedInt("Helix Tree Gifts")

        val currentProgress = fig / dye.getDropRate("Fig") + mangrove / dye.getDropRate("Mangrove") + helix / dye.getDropRate("Helix")
        val legacyProgress = legacyLogsBroken / dye.getDropRate("Log (Legacy)")

        return currentProgress + legacyProgress
    }
}
