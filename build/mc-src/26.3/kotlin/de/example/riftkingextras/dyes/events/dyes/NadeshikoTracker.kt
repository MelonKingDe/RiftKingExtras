package de.example.riftkingextras.dyes.events.dyes

import de.example.riftkingextras.dyes.DyeAddons
import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.InventoryOpenEvent
import de.example.riftkingextras.dyes.features.dye.FakeDyeDrop
import de.example.riftkingextras.dyes.settings.categories.DebugCategories
import de.example.riftkingextras.dyes.settings.categories.Dyes
import de.example.riftkingextras.dyes.utils.InventoryUtils.findMatchInLore
import de.example.riftkingextras.dyes.utils.SkyblockUtils

object NadeshikoTracker {

    private val dye = Dye.NADESHIKO

    private val SUPERPAIRS_PATTERN = Regex("""Stakes:.*?(\w+)""")

    private enum class Superpairs(val baseChance: Double){
        SUPREME(dye.getDropRate("Supreme")),
        TRANSCENDENT(dye.getDropRate("Transcendent")),
        METAPHYSICAL(dye.getDropRate("Metaphysical")),
    }

    fun init() {
        EventBus.subscribe(InventoryOpenEvent::class, ::onInventoryOpen)
    }

    private fun onInventoryOpen(event: InventoryOpenEvent) {
        if (!SkyblockUtils.hypixelMain ||
            !SkyblockUtils.isInSkyblock() ||
            SkyblockUtils.getWorldName() != "Private Island") return

        val menu = event.screen.menu
        val title = event.inventoryName

        if (!title.contains("Superpairs Rewards")) return

        val superpairsItem = menu.slots[13].item

        val match = superpairsItem.findMatchInLore(SUPERPAIRS_PATTERN)?.groupValues?.get(1)

        val superpair = when (match) {
            "Supreme" -> Superpairs.SUPREME
            "Transcendent" -> Superpairs.TRANSCENDENT
            "Metaphysical" -> Superpairs.METAPHYSICAL
            else -> return
        }

        updateDyeStats(superpair)
        updateDyeProgress(superpair)
        DyeAddons.debug("Tracked $superpair experimentation complete", DebugCategories.DYE_PROGRESS_EVENT)
    }

    private fun updateDyeStats(superpairs : Superpairs) {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        when (superpairs) {
            Superpairs.SUPREME -> stats.incrementStat(dye, "Supreme Superpairs Experiments")
            Superpairs.TRANSCENDENT -> stats.incrementStat(dye, "Transcendent Superpairs Experiments")
            Superpairs.METAPHYSICAL -> stats.incrementStat(dye, "Metaphysical Superpairs Experiments")
        }
    }

    private fun updateDyeProgress(superpairs : Superpairs) {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        val dropRate = (1.0 / superpairs.baseChance) * stats.getDyeMultiplier(dye)

        ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.progress += dropRate

        val fakeDropRate = if (Dyes.fakeDyeLegacyDropRate) {
            when (superpairs) {
                Superpairs.SUPREME -> dye.getDropRate("Supreme (Legacy)")
                Superpairs.TRANSCENDENT -> dye.getDropRate("Transcendent (Legacy)")
                Superpairs.METAPHYSICAL -> dye.getDropRate("Metaphysical (Legacy)")
            }
        } else {
            superpairs.baseChance
        }
        val fakeDropChance = 1.0 / fakeDropRate * stats.getDyeMultiplier(dye)

        FakeDyeDrop.rollFakeDyeDrop(
            dye,
            fakeDropRate,
            fakeDropChance,
        )
    }
}
