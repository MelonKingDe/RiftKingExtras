package de.example.riftkingextras.dyes.events.dyes

import de.example.riftkingextras.dyes.DyeAddons
import de.example.riftkingextras.dyes.config.DyeMultiplier
import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.ChatEvent
import de.example.riftkingextras.dyes.features.dye.FakeDyeDrop
import de.example.riftkingextras.dyes.settings.categories.DebugCategories
import de.example.riftkingextras.dyes.utils.SkyblockUtils

object DungTracker {

    private val dye = Dye.DUNG

    private val PEST_PATTERN = Regex("""You received \d+x Enchanted .+ for killing (?:a|an) (.+)!""")

    private var lunarMothFix = 0 // Lunar moth gives 3 rewards, so count every 3 rewards

    private enum class Pest(val baseChance: Double){
        NORMAL(dye.getDropRate("Pest")),
        ELUSIVE(dye.getDropRate("Elusive"))
    }

    fun init() {
        EventBus.subscribe(ChatEvent::class, ::onChat)
    }

    private fun onChat(event: ChatEvent) {
        if (!SkyblockUtils.hypixelMain ||
            !SkyblockUtils.isInSkyblock() ||
            SkyblockUtils.getWorldName() != "Garden") return

        if (PEST_PATTERN.matches(event.unformattedText.trim())) {
            val pest = PEST_PATTERN.find(event.unformattedText.trim())?.groupValues?.get(1) ?: return
            if (pest == "Field Mouse") {
                updateDyeStats(Pest.ELUSIVE)
                updateDyeProgress(Pest.ELUSIVE)
                DyeAddons.debug("Tracked $pest pest", DebugCategories.DYE_PROGRESS_EVENT)
            } else if (pest == "Lunar Moth") {
                if (lunarMothFix == 0) {
                    updateDyeStats(Pest.ELUSIVE)
                    updateDyeProgress(Pest.ELUSIVE)
                    DyeAddons.debug("Tracked $pest pest", DebugCategories.DYE_PROGRESS_EVENT)
                }
                lunarMothFix = (lunarMothFix + 1) % 3
            } else {
                updateDyeStats(Pest.NORMAL)
                updateDyeProgress(Pest.NORMAL)
                DyeAddons.debug("Tracked $pest pest", DebugCategories.DYE_PROGRESS_EVENT)
            }
        }

    }

    private fun updateDyeStats(pest: Pest) {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        when (pest) {
            Pest.NORMAL -> stats.incrementStat(dye, "Pest Kills")
            Pest.ELUSIVE -> stats.incrementStat(dye, "Elusive Pest Kills")
        }
    }

    private fun updateDyeProgress(pest: Pest) {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        val dropRate = 1.0 / pest.baseChance * stats.getDyeMultiplier(dye)

        ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.progress += dropRate
        FakeDyeDrop.rollFakeDyeDrop(dye,
            pest.baseChance,
            dropRate,
            stats.getMagicFind(dye, DyeMultiplier.OVERBLOOM))
    }

}
