package de.example.riftkingextras.dyes.gui.statistics

import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.api.ProfileCache
import de.example.riftkingextras.dyes.api.getMember
import de.example.riftkingextras.dyes.api.objPath
import de.example.riftkingextras.dyes.data.CalcContext
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.data.Parsers
import de.example.riftkingextras.dyes.gui.widgets.CheckboxCalcWidget
import de.example.riftkingextras.dyes.utils.calc.AttributeLevelParser
import de.example.riftkingextras.dyes.utils.calc.AttributeRarity
import net.minecraft.client.gui.components.Checkbox
import net.minecraft.client.gui.components.EditBox
import net.minecraft.network.chat.Component

class JadeStatistics(
    x: Int,
    y: Int,
    width: Int,
    height: Int
) : AbstractStatistics(
    x,
    y,
    width,
    height,
    Component.literal("Jade Dye"),
    listOf(
        StatisticField("Nucleus Runs Completed", Parsers.INT, true),
        StatisticField("Mole Pet Level", Parsers.INT),
        StatisticField("High Roller Perk", Parsers.BOOL),
        StatisticField("Miner's Blessing HOTM Perk", Parsers.BOOL),
        StatisticField("Bigger Box Level", Parsers.INT),
        StatisticField("Echo of Box Level", Parsers.INT),
        StatisticField("Echo of Echo Level", Parsers.INT),
        StatisticField("Metered Dyes", Parsers.INT),
        ),
    Dye.JADE,
    requiresApi = true
) {
    override fun loadFromApi() {
        val profileStats = ProfileCache.latestProfile?.getMember(mc.player?.uuid)
        val attributes = profileStats?.attributes?.getAsJsonObject("stacks")

        val nucleusRuns = profileStats?.miningCore?.objPath("crystals", "jade_crystal")?.get("total_placed") ?: 0
        val highRoller = profileStats?.playerData?.perks["high_roller"] == 1
        val biggerBox = AttributeLevelParser.getAttributeLevel(AttributeRarity.UNCOMMON, attributes?.get("bigger_box")?.asInt ?: 0)
        val echoBox = AttributeLevelParser.getAttributeLevel(AttributeRarity.UNCOMMON, attributes?.get("echo_of_boxes")?.asInt ?: 0)
        val echoEcho = AttributeLevelParser.getAttributeLevel(AttributeRarity.LEGENDARY, attributes?.get("echo_of_echoes")?.asInt ?: 0)

        (this.widgets["Nucleus Runs Completed"]?.widget as EditBox).value = nucleusRuns.toString()
        (this.widgets["High Roller Perk"] as CheckboxCalcWidget).checkbox = Checkbox.builder(
            Component.literal(""), mc.font)
            .selected(highRoller)
            .build()
        (this.widgets["Bigger Box Level"]?.widget as EditBox).value = biggerBox.toString()
        (this.widgets["Echo of Box Level"]?.widget as EditBox).value = echoBox.toString()
        (this.widgets["Echo of Echo Level"]?.widget as EditBox).value = echoEcho.toString()
    }

    override fun getProgress(): Double {
        val context = CalcContext(widgets)

        val nucleusRuns = context.getMultipliedInt("Nucleus Runs Completed")
        val legacyNucleusRuns = context.getMultipliedInt("Nucleus Runs Completed", legacy = true)
        val molePet = context.getInt("Mole Pet Level")
        val highRoller = context.getBoolean("High Roller Perk")
        val minersBlessing = context.getBoolean("Miner's Blessing HOTM Perk")
        val biggerBox = context.getInt("Bigger Box Level")
        val echoBox = context.getInt("Echo of Box Level")
        val echoEcho = context.getInt("Echo of Echo Level")
        val meteredDyes = context.getInt("Metered Dyes")

        var extraItems = 0.0
        extraItems += molePet / 100.0
        if (highRoller) extraItems += 1.0
        if (minersBlessing) extraItems += 1.0
        extraItems += (biggerBox / 20.0) * (1.0 + (echoBox / 50.0) * (1.0 + (echoEcho / 20.0)))

        val currentProgress = nucleusRuns * (17.0 + extraItems) / dye.getDropRate("Nucleus")
        val legacyProgress = legacyNucleusRuns * (17.0 + extraItems) / dye.getDropRate("Nucleus (Legacy)")

        return currentProgress + legacyProgress + meteredDyes
    }
}
