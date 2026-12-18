package de.example.riftkingextras.dyes.events.dyes

import de.example.riftkingextras.dyes.DyeAddons
import de.example.riftkingextras.dyes.config.DyeMultiplier
import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.ChatEvent
import de.example.riftkingextras.dyes.features.dye.FakeDyeDrop
import de.example.riftkingextras.dyes.settings.categories.DebugCategories
import de.example.riftkingextras.dyes.settings.categories.Dyes
import de.example.riftkingextras.dyes.utils.ScoreboardUtils
import de.example.riftkingextras.dyes.utils.SkyblockUtils

object BrickRedTracker {

    private val dye = Dye.BRICK_RED

    private val SLAYER_BOSS_COMPLETE_PATTERN = Regex("""SLAYER QUEST COMPLETE!""")
    private val SLAYER_KILL_PATTERN = Regex("""Your Slayer Kill gave you (?<hp>\d+) HP healing for 10 seconds!""")

    fun init() {
        EventBus.subscribe(ChatEvent::class, ::onChat)
    }

    private fun onChat(event: ChatEvent) {
        if (!SkyblockUtils.hypixelMain || !SkyblockUtils.isInSkyblock()) return

        if (SLAYER_BOSS_COMPLETE_PATTERN.matches(event.unformattedText.trim())) {
            val tier = when(ScoreboardUtils.getLineAfter("Tarantula Broodfather")) {
                "I" -> 1
                "II" -> 2
                "III" -> 3
                "IV" -> 4
                "V" -> 5
                else -> 0
            }
            updateDyeStats(tier)
            updateDyeProgress(tier)
        }
        if (SLAYER_KILL_PATTERN.matches(event.unformattedText.trim())) {
            val tier = when(ScoreboardUtils.getLineAfter("Tarantula Broodfather")) {
                "I" -> 1
                "II" -> 2
                "III" -> 3
                "IV" -> 4
                "V" -> 5
                else -> return
            }
            val stats = ProfileStorage.lastPlayedProfile() ?: return

            val fakeDropRate = if (Dyes.fakeDyeLegacyDropRate) {
                dye.getDropRate("T$tier (Legacy)")
            } else {
                dye.getDropRate("T$tier")
            }
            val fakeDropChance = (1.0 / fakeDropRate) * stats.getDyeMultiplier(dye)

            FakeDyeDrop.rollFakeDyeDrop(
                dye,
                fakeDropRate,
                fakeDropChance,
                stats.getMagicFind(dye, DyeMultiplier.MAGIC_FIND)
            )
        }
    }

    private fun updateDyeStats(tier : Int) {
        if (tier !in 1..5) return
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        DyeAddons.debug("Tracked Tier $tier tara boss kill", DebugCategories.DYE_PROGRESS_EVENT)
        stats.incrementStat(dye, "T$tier Tarantula Broodfather Kills")
    }

    private fun updateDyeProgress(tier : Int) {
        if (tier !in 1..5) return

        val baseOdds = dye.getDropRate("T$tier")

        val stats = ProfileStorage.lastPlayedProfile() ?: return

        val dropRate = (1.0 / baseOdds) * stats.getDyeMultiplier(dye)

        ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.progress += dropRate
    }
}
