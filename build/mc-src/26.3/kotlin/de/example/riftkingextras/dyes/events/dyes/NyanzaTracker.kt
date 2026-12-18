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

object NyanzaTracker {

    private val dye = Dye.NYANZA

    private val COMMISSION_PATTERN = Regex("""§eCommission Complete! Visit the King §eto claim your rewards!""")

    fun init() {
        EventBus.subscribe(ChatEvent::class, ::onChat)
    }

    private fun onChat(event: ChatEvent) {
        if (!SkyblockUtils.hypixelMain ||
            !SkyblockUtils.isInSkyblock() ||
            SkyblockUtils.getWorldName() !in listOf("Dwarven Mines", "Crystal Hollows", "Mineshaft")) return

        if (COMMISSION_PATTERN.containsMatchIn(event.formattedText)) {
            updateDyeStats()
            updateDyeProgress()
            DyeAddons.debug("Tracked commission completion", DebugCategories.DYE_PROGRESS_EVENT)
        }
    }

    private fun updateDyeStats() {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        stats.incrementStat(dye, "Mining Commissions Completed")
    }

    private fun updateDyeProgress() {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        val dropRate = 1.0 / dye.getDropRate("Commission") * stats.getDyeMultiplier(dye)

        ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.progress += dropRate

        val fakeDropRate = if (Dyes.fakeDyeLegacyDropRate) dye.getDropRate("Commission (Legacy)") else dye.getDropRate("Commission")
        val fakeDropChance = 1.0 / fakeDropRate * stats.getDyeMultiplier(dye)

        FakeDyeDrop.rollFakeDyeDrop(
            dye,
            fakeDropRate,
            fakeDropChance
        )
    }
}
