package de.example.riftkingextras.dyes.events.dyes

import de.example.riftkingextras.dyes.DyeAddons
import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.ChatEvent
import de.example.riftkingextras.dyes.features.dye.FakeDyeDrop
import de.example.riftkingextras.dyes.settings.categories.DebugCategories
import de.example.riftkingextras.dyes.utils.SkyblockUtils

enum class ArchfiendDice(val baseChance : Double) {
    ARCHFIEND(Dye.ARCHFIEND.getDropRate("Archfiend")),
    HIGH_CLASS_ARCHFIEND(Dye.ARCHFIEND.getDropRate("High Class"))
}
object ArchfiendTracker {

    private val dye = Dye.ARCHFIEND

    private val ARCHFIEND_PATTERN = Regex("""§eYour §5Archfiend Dice §erolled a""")

    private val HIGH_CLASS_PATTERN = Regex("""§eYour §6High Class Archfiend Dice §erolled a""")

    fun init() {
        EventBus.subscribe(ChatEvent::class, ::onChat)
    }

    private fun onChat(event: ChatEvent) {

        if (!SkyblockUtils.hypixelMain || !SkyblockUtils.isInSkyblock()) return

        if (ARCHFIEND_PATTERN.containsMatchIn(event.formattedText)) {
            updateDyeStats(ArchfiendDice.ARCHFIEND)
            updateDyeProgress(ArchfiendDice.ARCHFIEND)
        }
        if (HIGH_CLASS_PATTERN.containsMatchIn(event.formattedText)) {
            updateDyeStats(ArchfiendDice.HIGH_CLASS_ARCHFIEND)
            updateDyeProgress(ArchfiendDice.HIGH_CLASS_ARCHFIEND)
        }
    }

    private fun updateDyeStats(dice : ArchfiendDice) {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        DyeAddons.debug("Tracked $dice dice roll", DebugCategories.DYE_PROGRESS_EVENT)
        when (dice) {
            ArchfiendDice.ARCHFIEND -> stats.incrementStat(dye, "Archfiend Dice Rolls")
            ArchfiendDice.HIGH_CLASS_ARCHFIEND -> stats.incrementStat(dye, "High Class Archfiend Dice Rolls")
        }
    }

    private fun updateDyeProgress(dice : ArchfiendDice) {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        val dropRate = (1.0 / dice.baseChance) * stats.getDyeMultiplier(dye)

        ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.progress += dropRate
        FakeDyeDrop.rollFakeDyeDrop(dye,
            dice.baseChance,
            dropRate)
    }

}
