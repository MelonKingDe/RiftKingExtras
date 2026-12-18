package de.example.riftkingextras.dyes.events.dyes

import de.example.riftkingextras.dyes.DyeAddons
import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.ChatEvent
import de.example.riftkingextras.dyes.settings.categories.DebugCategories
import de.example.riftkingextras.dyes.utils.SkyblockUtils

object DarkPurpleTracker {

    private val dye = Dye.DARK_PURPLE

    private val AUCTION_ITEM_PATTERN = Regex("""\[NPC] Sirius: (?:First|Next) up we have (?:a|an) (.+), the starting bid is .+ Coins!""")

    fun init() {
        EventBus.subscribe(ChatEvent::class, ::onChat)
    }

    private fun onChat(event: ChatEvent) {
        if (!SkyblockUtils.hypixelMain ||
            !SkyblockUtils.isInSkyblock() ||
            SkyblockUtils.getWorldName() != "Dark Auction") return

        val match = AUCTION_ITEM_PATTERN.find(event.unformattedText.trim())?.groupValues?.get(1) ?: return

        if (match in listOf("Flower Minion", "Plasma Nucleus", "Hegemony Artifact", "Midas Staff") || match.contains("Book")) return

        updateDyeStats()
        updateDyeProgress()

        DyeAddons.debug("Tracked Dark Auction item: $match", DebugCategories.DYE_PROGRESS_EVENT)
    }

    private fun updateDyeStats() {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        stats.incrementStat(dye, "Dark Auction Items Seen")
    }

    private fun updateDyeProgress() {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        val dropRate = 1.0 / dye.getDropRate("Dark Auction") * stats.getDyeMultiplier(dye)

        ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.progress += dropRate

    }

}
