package de.example.riftkingextras.dyes.events.dyes

import de.example.riftkingextras.dyes.DyeAddons
import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.ChatEvent
import de.example.riftkingextras.dyes.events.models.SoundPlayEvent
import de.example.riftkingextras.dyes.features.dye.FakeDyeDrop
import de.example.riftkingextras.dyes.settings.categories.DebugCategories
import de.example.riftkingextras.dyes.settings.categories.Dyes
import de.example.riftkingextras.dyes.utils.SkyblockUtils

object MangoTracker {

    private val dye = Dye.MANGO

    private val TREE_GIFT_PATTERN = Regex("""You helped cut (?<cut>[\d.]+)% of the (?<tree>\w+) Tree.""")

    private enum class TreeType (val dropRate: Double) {
        FIG(dye.getDropRate("Fig")),
        MANGROVE(dye.getDropRate("Mangrove")),
        HELIX(dye.getDropRate("Helix")),
    }

    fun init() {
        EventBus.subscribe(ChatEvent::class, ::onChat)
        EventBus.subscribe(SoundPlayEvent::class, ::onSound)
    }

    private fun onSound(event: SoundPlayEvent) {
        if (!SkyblockUtils.isInSkyblock() ||
            SkyblockUtils.getWorldName() == "Private Island" ||
            !Dyes.addLegacyFakeDyes) return

        val soundName = event.name
        if (soundName != "block.ladder.break") return

        //DyeAddons.debug("Tracked log broken", DebugCategories.DYE_PROGRESS_EVENT)

        val stats = ProfileStorage.lastPlayedProfile() ?: return

        val dropRate = 1.0 / dye.getDropRate("Log (Legacy)") * stats.getDyeMultiplier(dye)
        FakeDyeDrop.rollFakeDyeDrop(dye, dye.getDropRate("Log (Legacy)"), dropRate)
    }

    private fun onChat(event: ChatEvent) {
        if (!SkyblockUtils.hypixelMain ||
            !SkyblockUtils.isInSkyblock()) return

        val match = TREE_GIFT_PATTERN.matchEntire(event.unformattedText.trim()) ?: return

        val cut = match.groups["cut"]?.value?.toFloat() ?: return
        val tree = match.groups["tree"]?.value ?: return

        if (cut < 10f) return

        val treeType = when (tree) {
            "Fig" -> TreeType.FIG
            "Mangrove" -> TreeType.MANGROVE
            "Helix" -> TreeType.HELIX
            else -> return
        }

        updateDyeStats(treeType)
        updateDyeProgress(treeType)
        DyeAddons.debug("Tracked tree gift: $treeType", DebugCategories.DYE_PROGRESS_EVENT)
    }

    private fun updateDyeStats(treeType: TreeType) {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        when (treeType) {
            TreeType.FIG -> stats.incrementStat(dye, "Fig Tree Gifts")
            TreeType.MANGROVE -> stats.incrementStat(dye, "Mangrove Tree Gifts")
            TreeType.HELIX -> stats.incrementStat(dye, "Helix Tree Gifts")
        }
    }

    private fun updateDyeProgress(treeType: TreeType) {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        val dropRate = 1.0 / treeType.dropRate * stats.getDyeMultiplier(dye)

        ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.progress += dropRate
        FakeDyeDrop.rollFakeDyeDrop(dye,
            treeType.dropRate,
            dropRate)
    }
}
