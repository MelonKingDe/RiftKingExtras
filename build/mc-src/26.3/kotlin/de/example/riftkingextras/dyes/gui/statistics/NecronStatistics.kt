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

class NecronStatistics(
    x: Int,
    y: Int,
    width: Int,
    height: Int
) : AbstractStatistics(
    x,
    y,
    width,
    height,
    Component.literal("Necron Dye"),
    listOf(
        StatisticField("Master Mode Floor 7 Completions", Parsers.INT, true),
        StatisticField("Kismet Feathers used on Bedrock Chests", Parsers.INT, true),
        StatisticField("Metered Dyes", Parsers.INT),
        ),
    Dye.NECRON,
    requiresApi = true
) {
    override fun loadFromApi() {
        val profileStats = ProfileCache.latestProfile?.getMember(mc.player?.uuid)

        val runs = profileStats?.dungeons?.objPath("dungeon_types", "master_catacombs", "tier_completions")?.get("7")?.asInt ?: 0

        (this.widgets["Master Mode Floor 7 Completions"]?.widget as EditBox).value = runs.toString()
    }

    override fun getProgress(): Double {
        val context = CalcContext(widgets)

        val runs = context.getMultipliedInt("Master Mode Floor 7 Completions")
        val kismets = context.getMultipliedInt("Kismet Feathers used on Bedrock Chests")
        val meteredDyes = context.getInt("Metered Dyes")

        val result = (runs + kismets) / dye.getDropRate("M7")
        return result + meteredDyes
    }
}
