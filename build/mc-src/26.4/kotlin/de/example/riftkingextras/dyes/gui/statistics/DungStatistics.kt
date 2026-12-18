package de.example.riftkingextras.dyes.gui.statistics

import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.api.ProfileCache
import de.example.riftkingextras.dyes.api.getMember
import de.example.riftkingextras.dyes.api.sumOfKills
import de.example.riftkingextras.dyes.data.CalcContext
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.data.Parsers
import net.minecraft.client.gui.components.EditBox
import net.minecraft.network.chat.Component

class DungStatistics(
    x: Int,
    y: Int,
    width: Int,
    height: Int
) : AbstractStatistics(
    x,
    y,
    width,
    height,
    Component.literal("Dung Dye"),
    listOf(
        StatisticField("Pest Kills", Parsers.INT, true),
        StatisticField("Elusive Pest Kills", Parsers.INT, true),
        StatisticField("Overbloom", Parsers.FLOAT)),
    Dye.DUNG,
    requiresApi = true
) {
    override fun loadFromApi() {
        val profileStats = ProfileCache.latestProfile?.getMember(mc.player?.uuid)
        val playerStats = profileStats?.playerStats

        val pests = playerStats?.sumOfKills(listOf(
            "pest_mosquito",
            "pest_rat",
            "pest_moth",
            "pest_cricket",
            "pest_worm",
            "pest_mite",
            "pest_locust",
            "pest_fly",
            "pest_slug",
            "pest_beetle",
            "pest_firefly",
            "pest_praying_mantis",
            "pest_dragonfly"
        )) ?: 0
        val elusivePests = playerStats?.sumOfKills(listOf("pest_mouse", "pest_lunar_moth")) ?: 0

        (this.widgets["Pest Kills"]?.widget as EditBox).value = pests.toString()
        (this.widgets["Elusive Pest Kills"]?.widget as EditBox).value = elusivePests.toString()
    }

    override fun getProgress(): Double {
        val context = CalcContext(widgets)

        val pests = context.getMultipliedInt("Pest Kills")
        val elusivePests = context.getMultipliedInt("Elusive Pest Kills")
        val overbloom = context.getFloat("Overbloom")

        val result = (pests / dye.getDropRate("Pest") + elusivePests / dye.getDropRate("Elusive")) *
                (1.0 + overbloom / 100.0)
        return result
    }
}
