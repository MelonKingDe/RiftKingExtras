package de.example.riftkingextras.dyes.events.dyes

import de.example.riftkingextras.dyes.DyeAddons
import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.ChatEvent
import de.example.riftkingextras.dyes.features.dye.FakeDyeDrop
import de.example.riftkingextras.dyes.settings.categories.DebugCategories
import de.example.riftkingextras.dyes.settings.categories.Dyes
import de.example.riftkingextras.dyes.utils.SkyblockUtils

enum class FrozenCorpse {
    LAPIS,
    UMBER,
    TUNGSTEN,
    VANGUARD,
}

object FrostbittenTracker {

    private val dye = Dye.FROSTBITTEN

    private val LAPIS_CORPSE_PATTERN = Regex("""LAPIS CORPSE LOOT!""")

    private val UMBER_CORPSE_PATTERN = Regex("""UMBER CORPSE LOOT!""")

    private val TUNGSTEN_CORPSE_PATTERN = Regex("""TUNGSTEN CORPSE LOOT!""")

    private val VANGUARD_CORPSE_PATTERN = Regex("""VANGUARD CORPSE LOOT!""")

    fun init() {
        EventBus.subscribe(ChatEvent::class, ::onChat)
    }

    private fun onChat(event: ChatEvent) {
        if (!SkyblockUtils.hypixelMain ||
            !SkyblockUtils.isInSkyblock() ||
            SkyblockUtils.getWorldName() != "Mineshaft") return

        var baseAddedMeter : Int? = null
        if (LAPIS_CORPSE_PATTERN.matches(event.unformattedText.trim())) {
            updateDyeStats(FrozenCorpse.LAPIS)
            updateDyeProgress(FrozenCorpse.LAPIS)
            baseAddedMeter = 500
        }
        if (UMBER_CORPSE_PATTERN.matches(event.unformattedText.trim())) {
            updateDyeStats(FrozenCorpse.UMBER)
            updateDyeProgress(FrozenCorpse.UMBER)
            baseAddedMeter = 2_500
        }
        if (TUNGSTEN_CORPSE_PATTERN.matches(event.unformattedText.trim())) {
            updateDyeStats(FrozenCorpse.TUNGSTEN)
            updateDyeProgress(FrozenCorpse.TUNGSTEN)
            baseAddedMeter = 2_500
        }
        if (VANGUARD_CORPSE_PATTERN.matches(event.unformattedText.trim())) {
            updateDyeStats(FrozenCorpse.VANGUARD)
            updateDyeProgress(FrozenCorpse.VANGUARD)
            baseAddedMeter = 25_000
        }
        if (baseAddedMeter == null) return
        val meter = ProfileStorage.lastPlayedProfile()?.rngMeters["nucleus"]
        val pityShard = ProfileStorage.lastPlayedProfile()?.dyeModifiers["Pity Level"] ?: 0
        val addedMeter = (1f + pityShard / 100f) * baseAddedMeter
        meter?.progress += addedMeter.toInt()

    }

    private fun updateDyeStats(corpse: FrozenCorpse) {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        DyeAddons.debug("Tracked $corpse corpse", DebugCategories.DYE_PROGRESS_EVENT)
        when (corpse) {
            FrozenCorpse.LAPIS -> stats.incrementStat(dye, "Lapis Corpses Looted")
            FrozenCorpse.UMBER -> stats.incrementStat(dye, "Umber/Tungsten Corpses Looted")
            FrozenCorpse.TUNGSTEN -> stats.incrementStat(dye, "Umber/Tungsten Corpses Looted")
            FrozenCorpse.VANGUARD -> stats.incrementStat(dye, "Vanguard Corpses Looted")
        }
    }

    private fun updateDyeProgress(corpse: FrozenCorpse) {
        val stats = ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.statistics
        val hotmPerk = stats?.get("Gifts from the Departed Perk")?.asInt() ?: 0
        val milestone = stats?.get("Frozen Corpse Milestone")?.asInt() ?: 0

        var extraItems = 0.0
        extraItems += hotmPerk / 500.0
        if (milestone >= 3) extraItems += 0.1
        if (milestone >= 6) extraItems += 0.1

        val (dropChance, rolls) = when (corpse) {
            FrozenCorpse.LAPIS -> dye.getDropRate("Lapis") to 4.5
            FrozenCorpse.UMBER -> dye.getDropRate("Umber") to 5.5
            FrozenCorpse.TUNGSTEN -> dye.getDropRate("Tungsten") to 5.5
            FrozenCorpse.VANGUARD -> dye.getDropRate("Vanguard") to 6.5
        }

        val profileStats = ProfileStorage.lastPlayedProfile() ?: return

        val dropRate = (1.0 / dropChance) * (rolls + extraItems) * profileStats.getDyeMultiplier(dye)

        ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.progress += dropRate

        val fakeDropRate = when (corpse) {
            FrozenCorpse.LAPIS -> dye.getDropRate("Lapis")
            FrozenCorpse.UMBER -> if (Dyes.fakeDyeLegacyDropRate) dye.getDropRate("Umber (Legacy)") else dye.getDropRate("Umber")
            FrozenCorpse.TUNGSTEN -> if (Dyes.fakeDyeLegacyDropRate) dye.getDropRate("Tungsten (Legacy)") else dye.getDropRate("Tungsten")
            FrozenCorpse.VANGUARD -> dye.getDropRate("Vanguard")
        }
        val fakeDropChance = (1.0 / fakeDropRate) * (rolls + extraItems) * profileStats.getDyeMultiplier(dye)

        FakeDyeDrop.rollFakeDyeDrop(
            dye,
            fakeDropRate,
            fakeDropChance,
        )
    }

}
