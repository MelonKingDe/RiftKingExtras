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

object FossilTracker {

    private val dye = Dye.FOSSIL

    private val EXCAVATOR_PATTERN = Regex("""EXCAVATION COMPLETE""")

    fun init() {
        EventBus.subscribe(ChatEvent::class, ::onChat)
    }

    private fun onChat(event: ChatEvent) {
        if (!SkyblockUtils.hypixelMain ||
            !SkyblockUtils.isInSkyblock() ||
            SkyblockUtils.getWorldName() != "Dwarven Mines") return

        if (EXCAVATOR_PATTERN.matches(event.unformattedText.trim())) {
            updateDyeStats()
            updateDyeProgress()
            DyeAddons.debug("Tracked excavator use!", DebugCategories.DYE_PROGRESS_EVENT)
        }

    }

    private fun updateDyeStats() {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        stats.incrementStat(dye, "Suspicious Scrap Excavated")
    }

    private fun updateDyeProgress() {
        val stats = ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.statistics ?: return

        // TODO: Get stats + charges from chisel
        val prehistorian = stats["Prehistorian Perk Level"]?.asInt() ?: 0
        val citrine = stats["At least one citrine in chisel"]?.asBool() ?: false
        val onyx = stats["Number of onyx in chisel"]?.asInt() ?: 0

        val rollsPerScrap = 11.5 + onyx
        val slotsInExcavator = 54.0
        val clicksPerExcavation = 24.0

        val odds = if (citrine) {
            dye.getDropRate("Excavator") / rollsPerScrap
        } else {
            dye.getDropRate("Excavator") / (rollsPerScrap * clicksPerExcavation / slotsInExcavator)
        } / (1.0 + prehistorian / 100.0)

        val profileStats = ProfileStorage.lastPlayedProfile() ?: return

        val dropRate = 1.0 / odds * profileStats.getDyeMultiplier(dye)

        ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.progress += dropRate

        val fakeDropRate = if (Dyes.fakeDyeLegacyDropRate) {
            dye.getDropRate("Excavator (Legacy)")
        } else {
            dye.getDropRate("Excavator")
        }
        val fakeOdds = if (citrine) {
            fakeDropRate / rollsPerScrap
        } else {
            fakeDropRate / (rollsPerScrap * clicksPerExcavation / slotsInExcavator)
        } / (1.0 + prehistorian / 100.0)
        val fakeDropChance = 1.0 / fakeOdds * profileStats.getDyeMultiplier(dye)

        FakeDyeDrop.rollFakeDyeDrop(
            dye,
            fakeDropRate,
            fakeDropChance,
        )
    }
}
