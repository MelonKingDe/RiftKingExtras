package de.example.riftkingextras.dyes.events.dyes

import de.example.riftkingextras.dyes.DyeAddons
import de.example.riftkingextras.dyes.config.DyeMultiplier
import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.MobKillEvent
import de.example.riftkingextras.dyes.features.dye.FakeDyeDrop
import de.example.riftkingextras.dyes.settings.categories.DebugCategories
import de.example.riftkingextras.dyes.utils.SkyblockUtils

object BoneTracker {

    private val dye = Dye.BONE

    private val skeletonNames = setOf(
        "Skeleton",
        "Apostle",
        "Flint Skeleton",
        "Jockey Skeleton",
        "Miner Skeleton",
        "Obsidian Defender",
        "Seer",
        "Scared Skeleton",
        "Sea Archer",
        "Seer",
        "Skeleton Grunt",
        "Skeleton Lord",
        "Skeleton Master",
        "Skeletor",
        "Sniper",
        "Super Archer",
        "Undead Skeleton",
        "Wither Gourd",
        "Wither Guard",
        "Wither Husk",
        "Wither Miner",
        "Wither Skeleton",
        "Wither Spectre",
        "Withermancer",
        "Bogged",
        "Haggard",
        "Loch Emperor",
        "Bladesoul",
        "Chillblade",
        "Chillshot",
        "Headless Horseman"
    )

    fun init() {
        EventBus.subscribe(MobKillEvent::class, ::onMobKillEvent)
    }

    private fun onMobKillEvent(event: MobKillEvent) {
        if (!SkyblockUtils.hypixelMain || !SkyblockUtils.isInSkyblock()) return
        if (event.mobName !in skeletonNames) return

        DyeAddons.debug("Tracked Skeleton Kill, MobName: ${event.mobName}", DebugCategories.DYE_PROGRESS_EVENT)
        updateDyeStats()
        updateDyeProgress()
    }

    private fun updateDyeStats() {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        stats.incrementStat(dye, "Skeleton Kills")
    }

    private fun updateDyeProgress() {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        val dropRate = (1.0 / dye.getDropRate("Skeleton")) * stats.getDyeMultiplier(dye)

        ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.progress += dropRate
        FakeDyeDrop.rollFakeDyeDrop(dye,
            dye.getDropRate("Skeleton"),
            dropRate,
            stats.getMagicFind(dye, DyeMultiplier.MAGIC_FIND))
    }

}
