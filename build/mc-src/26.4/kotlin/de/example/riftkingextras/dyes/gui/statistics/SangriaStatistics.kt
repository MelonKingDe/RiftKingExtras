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

class SangriaStatistics(
    x: Int,
    y: Int,
    width: Int,
    height: Int
) : AbstractStatistics(
    x,
    y,
    width,
    height,
    Component.literal("Sangria Dye"),
    listOf(
        StatisticField("T1 Riftstalker Bloodfiend Kills", Parsers.INT, true),
        StatisticField("T2 Riftstalker Bloodfiend Kills", Parsers.INT, true),
        StatisticField("T3 Riftstalker Bloodfiend Kills", Parsers.INT, true),
        StatisticField("T4 Riftstalker Bloodfiend Kills", Parsers.INT, true),
        StatisticField("T5 Riftstalker Bloodfiend Kills", Parsers.INT, true),
        StatisticField("Magic Find", Parsers.FLOAT),
        StatisticField("Metered Dyes", Parsers.INT),
    ),
    Dye.SANGRIA,
    requiresApi = true
) {
    override fun loadFromApi() {
        val profileStats = ProfileCache.latestProfile?.getMember(mc.player?.uuid)
        val slayerStats = profileStats?.slayer?.objPath("slayer_bosses", "vampire")
        val t1Kills = slayerStats?.get("boss_kills_tier_0")?.asInt ?: 0
        val t2Kills = slayerStats?.get("boss_kills_tier_1")?.asInt ?: 0
        val t3Kills = slayerStats?.get("boss_kills_tier_2")?.asInt ?: 0
        val t4Kills = slayerStats?.get("boss_kills_tier_3")?.asInt ?: 0
        val t5Kills = slayerStats?.get("boss_kills_tier_4")?.asInt ?: 0

        (this.widgets["T1 Riftstalker Bloodfiend Kills"]?.widget as EditBox).value = t1Kills.toString()
        (this.widgets["T2 Riftstalker Bloodfiend Kills"]?.widget as EditBox).value = t2Kills.toString()
        (this.widgets["T3 Riftstalker Bloodfiend Kills"]?.widget as EditBox).value = t3Kills.toString()
        (this.widgets["T4 Riftstalker Bloodfiend Kills"]?.widget as EditBox).value = t4Kills.toString()
        (this.widgets["T5 Riftstalker Bloodfiend Kills"]?.widget as EditBox).value = t5Kills.toString()
    }

    override fun getProgress(): Double {
        val context = CalcContext(widgets)

        val t1Kills = context.getMultipliedInt("T1 Riftstalker Bloodfiend Kills")
        val t2Kills = context.getMultipliedInt("T2 Riftstalker Bloodfiend Kills")
        val t3Kills = context.getMultipliedInt("T3 Riftstalker Bloodfiend Kills")
        val t4Kills = context.getMultipliedInt("T4 Riftstalker Bloodfiend Kills")
        val t5Kills = context.getMultipliedInt("T5 Riftstalker Bloodfiend Kills")
        val magicFind = context.getFloat("Magic Find")
        val meteredDyes = context.getInt("Metered Dyes")

        val legacyT1Kills = context.getMultipliedInt("T1 Riftstalker Bloodfiend Kills", legacy = true)
        val legacyT2Kills = context.getMultipliedInt("T2 Riftstalker Bloodfiend Kills", legacy = true)
        val legacyT3Kills = context.getMultipliedInt("T3 Riftstalker Bloodfiend Kills", legacy = true)
        val legacyT4Kills = context.getMultipliedInt("T4 Riftstalker Bloodfiend Kills", legacy = true)
        val legacyT5Kills = context.getMultipliedInt("T5 Riftstalker Bloodfiend Kills", legacy = true)

        val legacyProgress = legacyT1Kills / dye.getDropRate("T1 (Legacy)") +
                legacyT2Kills / dye.getDropRate("T2 (Legacy)") +
                legacyT3Kills / dye.getDropRate("T3 (Legacy)") +
                legacyT4Kills / dye.getDropRate("T4 (Legacy)") +
                legacyT5Kills / dye.getDropRate("T5 (Legacy)")

        val currentProgress = (t1Kills / dye.getDropRate("T1") +
                t2Kills / dye.getDropRate("T2") +
                t3Kills / dye.getDropRate("T3") +
                t4Kills / dye.getDropRate("T4") +
                t5Kills / dye.getDropRate("T5")) * (1.0 + magicFind / 100.0)

        return legacyProgress + currentProgress + meteredDyes
    }
}
