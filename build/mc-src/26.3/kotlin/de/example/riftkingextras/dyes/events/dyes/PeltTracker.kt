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
import de.example.riftkingextras.dyes.utils.SkyblockUtils
import de.example.riftkingextras.dyes.utils.calc.TrapperAnimal

object PeltTracker {

    private val dye = Dye.PELT

    private val TRAPPER_ANIMAL_PATTERN = Regex("""\[NPC] Trevor: You can find your (.+) animal near the .+\.""")

    private val ANIMAL_KILLED_PATTERN = Regex("""Killing the animal rewarded you \d+ pelts\.""")

    private var currentAnimal : TrapperAnimal? = null

    fun init() {
        EventBus.subscribe(ChatEvent::class, ::onChat)
    }

    private fun onChat(event: ChatEvent) {
        if (!SkyblockUtils.hypixelMain ||
            !SkyblockUtils.isInSkyblock() ||
            SkyblockUtils.getWorldName() != "The Farming Islands") return

        if (TRAPPER_ANIMAL_PATTERN.matches(event.unformattedText.trim())) {
            val animal = TRAPPER_ANIMAL_PATTERN.find(event.unformattedText.trim())?.groupValues?.get(1)

            try {
                currentAnimal = TrapperAnimal.valueOf(animal!!)
                DyeAddons.debug("Tracked animal: $animal", DebugCategories.DYE_PROGRESS_EVENT)
            } catch (_: IllegalArgumentException) {
                DyeAddons.debug("Could not parse animal: $animal", DebugCategories.ERROR)
            }
        }

        if (ANIMAL_KILLED_PATTERN.matches(event.unformattedText.trim())) {
            if (currentAnimal != null) {
                updateDyeStats(currentAnimal!!)
                updateDyeProgress(currentAnimal!!)
                DyeAddons.debug("Tracked dye progress: $currentAnimal", DebugCategories.DYE_PROGRESS_EVENT)
                currentAnimal = null
            }
        }
    }

    private fun updateDyeStats(animal: TrapperAnimal) {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        when (animal) {
            TrapperAnimal.TRACKABLE -> stats.incrementStat(dye, "Trackable Animal Kills")
            TrapperAnimal.UNTRACKABLE -> stats.incrementStat(dye, "Untrackable Animal Kills")
            TrapperAnimal.UNDETECTED -> stats.incrementStat(dye, "Undetected Animal Kills")
            TrapperAnimal.ENDANGERED -> stats.incrementStat(dye, "Endangered Animal Kills")
            TrapperAnimal.ELUSIVE -> stats.incrementStat(dye, "Elusive Animal Kills")
        }
    }

    private fun updateDyeProgress(animal: TrapperAnimal) {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        val dropRate = 1.0 / animal.baseChance * stats.getDyeMultiplier(dye)

        ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.progress += dropRate

        val fakeDropRate = if (Dyes.fakeDyeLegacyDropRate) {
            when (animal) {
                TrapperAnimal.TRACKABLE -> dye.getDropRate("Trackable (Legacy)")
                TrapperAnimal.UNTRACKABLE -> dye.getDropRate("Untrackable (Legacy)")
                TrapperAnimal.UNDETECTED -> dye.getDropRate("Undetected (Legacy)")
                TrapperAnimal.ENDANGERED -> dye.getDropRate("Endangered (Legacy)")
                TrapperAnimal.ELUSIVE -> dye.getDropRate("Elusive (Legacy)")
            }
        } else {
            animal.baseChance
        }
        val fakeDropChance = 1.0 / fakeDropRate * stats.getDyeMultiplier(dye)

        FakeDyeDrop.rollFakeDyeDrop(dye,
            fakeDropRate,
            fakeDropChance,
            stats.getMagicFind(dye, DyeMultiplier.MAGIC_FIND))
    }
}
