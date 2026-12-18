package de.example.riftkingextras.dyes.gui.calculators

import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.CalcContext
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.data.Parsers
import de.example.riftkingextras.dyes.gui.widgets.DropDownCalcWidget
import de.example.riftkingextras.dyes.gui.widgets.EditTextCalcWidget
import de.example.riftkingextras.dyes.utils.calc.MythologicalCreature
import de.example.riftkingextras.dyes.utils.calc.MythologicalTable
import net.minecraft.network.chat.Component
import java.text.DecimalFormat

class MythologicalCalculator(
    x: Int,
    y: Int,
    width: Int,
    height: Int,
) : AbstractCalculator(
    x,
    y,
    width,
    height,
    Component.literal("Mythological Dye"),
    mapOf(
        "Vincent Dye Buff" to DropDownCalcWidget(x, y, width, 25, Component.literal("Vincent Dye Buff"), listOf("1x", "2x", "3x")),
        "Griffin Rarity" to DropDownCalcWidget(x, y, width, 25, Component.literal("Griffin Rarity"), listOf("Common", "Uncommon", "Rare", "Epic", "Legendary", "Mythic"), "Mythic"),
        "Burrows per hour" to EditTextCalcWidget(x, y, width, 25, Component.literal("Burrows per hour"), Parsers.FLOAT),
        "Magic Find" to EditTextCalcWidget(x, y, width, 25, Component.literal("Magic Find"), Parsers.FLOAT,
            defaultValue = ProfileStorage.lastPlayedProfile()?.dyeData[Dye.MYTHOLOGICAL]?.statistics["Magic Find"]?.asFloat()?.toString() ?: ""),
        "Tracking" to EditTextCalcWidget(x, y, width, 25, Component.literal("Tracking"), Parsers.FLOAT),
        "Party Size" to EditTextCalcWidget(x, y, width, 25, Component.literal("Party Size"), Parsers.INT),
        "Sharing Rarity" to DropDownCalcWidget(x, y, width, 25, Component.literal("Sharing Rarity"),
            listOf("None", "Legendary+", "Only Mythic")),
        )
) {
    override fun getOutput(): String {
        val context = CalcContext(widgets)

        val vincent = when(context.getString("Vincent Dye Buff")) {
            "1x" -> 1f
            "2x" -> 2f
            "3x" -> 3f
            else -> 1f
        }
        val griffinRarity = when(context.getString("Griffin Rarity")) {
            "Common" -> MythologicalCreature.COMMON
            "Uncommon" -> MythologicalCreature.UNCOMMON
            "Rare" -> MythologicalCreature.RARE
            "Epic" -> MythologicalCreature.EPIC
            "Legendary" -> MythologicalCreature.LEGENDARY
            "Mythic" -> MythologicalCreature.MYTHIC
            else -> MythologicalCreature.COMMON
        }
        val burrowsPerHour = context.getFloat("Burrows per hour")
        val magicFind = context.getFloat("Magic Find")
        val tracking = context.getFloat("Tracking")
        val partySize = context.getInt("Party Size").coerceAtLeast(1)
        val sharingRarity = when (context.getString("Sharing Rarity")) {
            "None" -> null
            "Legendary+" -> MythologicalCreature.LEGENDARY
            "Only Mythic" -> MythologicalCreature.MYTHIC
            else -> null
        }

        val mobsPerHour = burrowsPerHour * 0.9f * 0.75f

        if (burrowsPerHour == 0f) {
            return "Invalid Input"
        }
        val result = MythologicalTable(tracking, griffinRarity, partySize, sharingRarity).getAverageDropChance() / mobsPerHour / (1f + magicFind / 100f) / vincent
        return DecimalFormat("#,###.##").format(result) + " hours"
    }
}
