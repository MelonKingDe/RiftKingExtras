package de.example.riftkingextras.dyes.gui.statistics

import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.api.ProfileCache
import de.example.riftkingextras.dyes.api.getMember
import de.example.riftkingextras.dyes.api.sumOfKills
import de.example.riftkingextras.dyes.data.CalcContext
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.data.Parsers
import de.example.riftkingextras.dyes.utils.calc.TrapperAnimal
import de.example.riftkingextras.dyes.utils.calc.TrapperTable
import net.minecraft.client.gui.components.EditBox
import net.minecraft.network.chat.Component

class PeltStatistics(
    x: Int,
    y: Int,
    width: Int,
    height: Int
) : AbstractStatistics(
    x,
    y,
    width,
    height,
    Component.literal("Pelt Dye"),
    listOf(
        StatisticField("Trackable Animal Kills", Parsers.INT, true),
        StatisticField("Untrackable Animal Kills", Parsers.INT, true),
        StatisticField("Undetected Animal Kills", Parsers.INT, true),
        StatisticField("Endangered Animal Kills", Parsers.INT, true),
        StatisticField("Elusive Animal Kills", Parsers.INT, true),
        StatisticField("Magic Find", Parsers.FLOAT),
    ),
    Dye.PELT,
    requiresApi = true
) {
    override fun loadFromApi() {
        val profileStats = ProfileCache.latestProfile?.getMember(mc.player?.uuid)
        val playerStats = profileStats?.playerStats

        val totalTrapperKills = playerStats?.sumOfKills(
            listOf("trapper_horse", "trapper_chiecken", "trapper_cow", "trapper_sheep", "trapper_pig", "trapper_rabbit")
        ) ?: 0

        val estimatedTrapperKills = TrapperTable(0f, true).getExpectedDistribution(totalTrapperKills)

        val trackableKills = estimatedTrapperKills[TrapperAnimal.TRACKABLE]
        val untrackableKills = estimatedTrapperKills[TrapperAnimal.UNTRACKABLE]
        val undetectedKills = estimatedTrapperKills[TrapperAnimal.UNDETECTED]
        val endangeredKills = estimatedTrapperKills[TrapperAnimal.ENDANGERED]
        val elusiveKills = estimatedTrapperKills[TrapperAnimal.ELUSIVE]

        (this.widgets["Trackable Animal Kills"]?.widget as EditBox).value = trackableKills.toString()
        (this.widgets["Untrackable Animal Kills"]?.widget as EditBox).value = untrackableKills.toString()
        (this.widgets["Undetected Animal Kills"]?.widget as EditBox).value = undetectedKills.toString()
        (this.widgets["Endangered Animal Kills"]?.widget as EditBox).value = endangeredKills.toString()
        (this.widgets["Elusive Animal Kills"]?.widget as EditBox).value = elusiveKills.toString()
    }

    override fun getProgress(): Double {
        val context = CalcContext(widgets)

        val trackableKills = context.getMultipliedInt("Trackable Animal Kills")
        val untrackableKills = context.getMultipliedInt("Untrackable Animal Kills")
        val undetectedKills = context.getMultipliedInt("Undetected Animal Kills")
        val endangeredKills = context.getMultipliedInt("Endangered Animal Kills")
        val elusiveKills = context.getMultipliedInt("Elusive Animal Kills")
        val magicFind = context.getFloat("Magic Find")

        val legacyTrackableKills = context.getMultipliedInt("Trackable Animal Kills", legacy = true)
        val legacyUntrackableKills = context.getMultipliedInt("Untrackable Animal Kills", legacy = true)
        val legacyUndetectedKills = context.getMultipliedInt("Undetected Animal Kills", legacy = true)
        val legacyEndangeredKills = context.getMultipliedInt("Endangered Animal Kills", legacy = true)
        val legacyElusiveKills = context.getMultipliedInt("Elusive Animal Kills", legacy = true)

        val currentProgress = (trackableKills / dye.getDropRate("Trackable") +
                untrackableKills / dye.getDropRate("Untrackable") +
                undetectedKills / dye.getDropRate("Undetected") +
                endangeredKills / dye.getDropRate("Endangered") +
                elusiveKills / dye.getDropRate("Elusive")) * (1.0 + magicFind / 100.0)
        val legacyProgress = legacyTrackableKills / dye.getDropRate("Trackable (Legacy)") +
                legacyUntrackableKills / dye.getDropRate("Untrackable (Legacy)") +
                legacyUndetectedKills / dye.getDropRate("Undetected (Legacy)") +
                legacyEndangeredKills / dye.getDropRate("Endangered (Legacy)") +
                legacyElusiveKills / dye.getDropRate("Elusive (Legacy)")

        return currentProgress + legacyProgress
    }
}
