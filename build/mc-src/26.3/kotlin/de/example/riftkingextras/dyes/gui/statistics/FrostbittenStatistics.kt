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

class FrostbittenStatistics(
    x: Int,
    y: Int,
    width: Int,
    height: Int
) : AbstractStatistics(
    x,
    y,
    width,
    height,
    Component.literal("Frostbitten Dye"),
    listOf(
        StatisticField("Lapis Corpses Looted", Parsers.INT, true),
        StatisticField("Umber/Tungsten Corpses Looted", Parsers.INT, true),
        StatisticField("Vanguard Corpses Looted", Parsers.INT, true),
        StatisticField("Gifts from the Departed Perk", Parsers.INT),
        StatisticField("Frozen Corpse Milestone", Parsers.INT),
        StatisticField("Metered Dyes", Parsers.INT),
        ),
    Dye.FROSTBITTEN,
    requiresApi = true
) {
    override fun loadFromApi() {
        val profileStats = ProfileCache.latestProfile?.getMember(mc.player?.uuid)
        val corpsesLooted = profileStats?.glacitePlayerData?.objPath("corpses_looted")

        val lapis = corpsesLooted?.get("lapis")?.asInt ?: 0
        val umber = corpsesLooted?.get("umber")?.asInt ?: 0
        val tungsten = corpsesLooted?.get("tungsten")?.asInt ?: 0
        val vanguard = corpsesLooted?.get("vanguard")?.asInt ?: 0

        (this.widgets["Lapis Corpses Looted"]?.widget as EditBox).value = lapis.toString()
        (this.widgets["Umber/Tungsten Corpses Looted"]?.widget as EditBox).value = (umber + tungsten).toString()
        (this.widgets["Vanguard Corpses Looted"]?.widget as EditBox).value = vanguard.toString()
    }
    override fun getProgress(): Double {
        val context = CalcContext(widgets)

        val lapis = context.getMultipliedInt("Lapis Corpses Looted")
        val umberTungsten = context.getMultipliedInt("Umber/Tungsten Corpses Looted")
        val legacyUmberTungsten = context.getMultipliedInt("Umber/Tungsten Corpses Looted", legacy = true)
        val vanguard = context.getMultipliedInt("Vanguard Corpses Looted")
        val hotmPerk = context.getInt("Gifts from the Departed Perk")
        val milestone = context.getInt("Frozen Corpse Milestone")
        val meteredDyes = context.getInt("Metered Dyes")

        var extraItems = 0.0
        extraItems += hotmPerk / 500.0
        if (milestone >= 3) extraItems += 0.1
        if (milestone >= 6) extraItems += 0.1

        val legacyProgress = legacyUmberTungsten * (5.5 + extraItems) / dye.getDropRate("Umber/Tungsten (Legacy)")

        val currentProgress = (lapis * (4.5 + extraItems) / dye.getDropRate("Lapis") +
                umberTungsten * (5.5 + extraItems) / dye.getDropRate("Umber/Tungsten") +
                vanguard * (6.5 + extraItems) / dye.getDropRate("Vanguard"))

        return currentProgress + legacyProgress + meteredDyes
    }
}
