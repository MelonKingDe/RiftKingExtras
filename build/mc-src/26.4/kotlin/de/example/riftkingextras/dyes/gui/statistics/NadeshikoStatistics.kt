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

class NadeshikoStatistics(
    x: Int,
    y: Int,
    width: Int,
    height: Int
) : AbstractStatistics(
    x,
    y,
    width,
    height,
    Component.literal("Nadeshiko Dye"),
    listOf(
        StatisticField("Supreme Superpairs Experiments", Parsers.INT, true),
        StatisticField("Transcendent Superpairs Experiments", Parsers.INT, true),
        StatisticField("Metaphysical Superpairs Experiments", Parsers.INT, true),
        StatisticField("Metered Dyes", Parsers.INT),
        ),
    Dye.NADESHIKO,
    requiresApi = true
) {
    override fun loadFromApi() {
        val profileStats = ProfileCache.latestProfile?.getMember(mc.player?.uuid)
        val superpairsStats = profileStats?.experimentation?.objPath("pairings")

        val t1Experiment = superpairsStats?.get("claims_3") ?: 0
        val t2Experiment = superpairsStats?.get("claims_4") ?: 0
        val t3Experiment = superpairsStats?.get("claims_5") ?: 0

        (this.widgets["Supreme Superpairs Experiments"]?.widget as EditBox).value = t1Experiment.toString()
        (this.widgets["Transcendent Superpairs Experiments"]?.widget as EditBox).value = t2Experiment.toString()
        (this.widgets["Metaphysical Superpairs Experiments"]?.widget as EditBox).value = t3Experiment.toString()
    }

    override fun getProgress(): Double {
        val context = CalcContext(widgets)

        val t1Experiment = context.getMultipliedInt("Supreme Superpairs Experiments")
        val t2Experiment = context.getMultipliedInt("Transcendent Superpairs Experiments")
        val t3Experiment = context.getMultipliedInt("Metaphysical Superpairs Experiments")
        val legacyT1Experiment = context.getMultipliedInt("Supreme Superpairs Experiments", legacy = true)
        val legacyT2Experiment = context.getMultipliedInt("Transcendent Superpairs Experiments", legacy = true)
        val legacyT3Experiment = context.getMultipliedInt("Metaphysical Superpairs Experiments", legacy = true)
        val meteredDyes = context.getInt("Metered Dyes")

        val currentProgress = t1Experiment / dye.getDropRate("Supreme") +
                t2Experiment / dye.getDropRate("Transcendent") +
                t3Experiment / dye.getDropRate("Metaphysical")
        val legacyProgress = legacyT1Experiment / dye.getDropRate("Supreme (Legacy)") +
                legacyT2Experiment / dye.getDropRate("Transcendent (Legacy)") +
                legacyT3Experiment / dye.getDropRate("Metaphysical (Legacy)")

        return currentProgress + legacyProgress + meteredDyes
    }
}
