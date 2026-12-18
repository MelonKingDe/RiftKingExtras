package de.example.riftkingextras.dyes.events.dyes

import de.example.riftkingextras.dyes.DyeAddons
import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.ChatEvent
import de.example.riftkingextras.dyes.events.models.ChestType
import de.example.riftkingextras.dyes.events.models.InstanceType
import de.example.riftkingextras.dyes.events.models.KismetUsedEvent
import de.example.riftkingextras.dyes.settings.categories.DebugCategories
import de.example.riftkingextras.dyes.utils.ScoreboardUtils
import de.example.riftkingextras.dyes.utils.SkyblockUtils

object TentacleTracker {

    private val dye = Dye.TENTACLE

    private val KUUDRA_DOWN_PATTERN = Regex("""KUUDRA DOWN!""")

    fun init() {
        EventBus.subscribe(ChatEvent::class, ::onChat)
        EventBus.subscribe(KismetUsedEvent::class, ::onKismetUsed)
    }

    private fun onChat(event: ChatEvent) {
        if (!SkyblockUtils.hypixelMain ||
            !SkyblockUtils.isInSkyblock()) return

        if (KUUDRA_DOWN_PATTERN.matches(event.unformattedText.trim())) {
            val tier = ScoreboardUtils.getLineAfter("Kuudra's Hollow")
            updateDyeStats(tier)
            updateDyeProgress(tier)
            DyeAddons.debug("Tracked $tier tier kuudra completed", DebugCategories.DYE_PROGRESS_EVENT)
        }
    }

    private fun onKismetUsed(event: KismetUsedEvent) {
        if (!SkyblockUtils.hypixelMain ||
            !SkyblockUtils.isInSkyblock()) return

        if (event.chestType != ChestType.PAID) return

        val tier = when (event.instanceType) {
            InstanceType.KUUDRA_BASIC -> "(T1)"
            InstanceType.KUUDRA_HOT -> "(T2)"
            InstanceType.KUUDRA_BURNING -> "(T3)"
            InstanceType.KUUDRA_FIERY -> "(T4)"
            InstanceType.KUUDRA_INFERNAL -> "(T5)"
            else -> return
        }
        updateDyeStats(tier)
        updateDyeProgress(tier)
    }

    private fun updateDyeStats(tier: String) {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        when (tier) {
            "(T1)" -> stats.incrementStat(dye, "Basic Kuudra Completions + Kismets Used")
            "(T2)" -> stats.incrementStat(dye, "Hot Kuudra Completions + Kismets Used")
            "(T3)" -> stats.incrementStat(dye, "Burning Kuudra Completions + Kismets Used")
            "(T4)" -> stats.incrementStat(dye, "Fiery Kuudra Completions + Kismets Used")
            "(T5)" -> stats.incrementStat(dye, "Infernal Kuudra Completions + Kismets Used")
        }
    }

    private fun updateDyeProgress(tier: String) {
        val baseChance = when (tier) {
            "(T1)" -> dye.getDropRate("Basic")
            "(T2)" -> dye.getDropRate("Hot")
            "(T3)" -> dye.getDropRate("Burning")
            "(T4)" -> dye.getDropRate("Fiery")
            "(T5)" -> dye.getDropRate("Infernal")
            else -> { DyeAddons.debug("Could not determine kuudra tier", DebugCategories.ERROR); return }
        }

        val stats = ProfileStorage.lastPlayedProfile() ?: return

        val dropRate = 1.0 / baseChance * stats.getDyeMultiplier(dye)

        ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.progress += dropRate
    }
}
