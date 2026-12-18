package de.example.riftkingextras.dyes.gui.statistics

import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.api.ProfileCache
import de.example.riftkingextras.dyes.api.getMember
import de.example.riftkingextras.dyes.data.CalcContext
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.data.Parsers
import net.minecraft.client.gui.components.EditBox
import net.minecraft.network.chat.Component

class FossilStatistics(
    x: Int,
    y: Int,
    width: Int,
    height: Int
) : AbstractStatistics(
    x,
    y,
    width,
    height,
    Component.literal("Fossil Dye"),
    listOf(
        StatisticField("Suspicious Scrap Excavated", Parsers.INT, true),
        StatisticField("Prehistorian Perk Level", Parsers.INT),
        StatisticField("At least one citrine in chisel", Parsers.BOOL),
        StatisticField("Number of onyx in chisel", Parsers.INT),
        ),
    Dye.FOSSIL,
    requiresApi = true
) {
    override fun loadFromApi() {
        val profileStats = ProfileCache.latestProfile?.getMember(mc.player?.uuid)

        val prehistorian = profileStats?.playerData?.perks["prehistorian"] ?: 0

        (this.widgets["Prehistorian Perk Level"]?.widget as EditBox).value = prehistorian.toString()
    }

    override fun getProgress(): Double {
        val context = CalcContext(widgets)

        val scraps = context.getMultipliedInt("Suspicious Scrap Excavated")
        val legacyScraps = context.getMultipliedInt("Suspicious Scrap Excavated", legacy = true)
        val prehistorian = context.getInt("Prehistorian Perk Level")
        val citrine = context.getBoolean("At least one citrine in chisel")
        val onyx = context.getInt("Number of onyx in chisel")

        val dyeRollsPerScrap = if (citrine) {
            11.5 + onyx
        } else {
            24.0 / 54.0 * (11.5 + onyx)
        }

        val currentProgress = scraps * dyeRollsPerScrap / dye.getDropRate("Excavator") * (1.0 + prehistorian / 100.0)
        val legacyProgress = legacyScraps * dyeRollsPerScrap / dye.getDropRate("Excavator (Legacy)") * (1.0 + prehistorian / 100.0)

        return legacyProgress + currentProgress
    }
}
