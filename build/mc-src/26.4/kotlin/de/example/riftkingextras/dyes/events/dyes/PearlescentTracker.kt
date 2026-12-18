package de.example.riftkingextras.dyes.events.dyes

import de.example.riftkingextras.dyes.DyeAddons
import de.example.riftkingextras.dyes.config.DyeMultiplier
import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.ChatEvent
import de.example.riftkingextras.dyes.events.models.MobKillEvent
import de.example.riftkingextras.dyes.features.dye.FakeDyeDrop
import de.example.riftkingextras.dyes.settings.categories.DebugCategories
import de.example.riftkingextras.dyes.utils.SkyblockUtils

object PearlescentTracker {

    private val dye = Dye.PEARLESCENT

    val t1Mobs = setOf(
        "Enderman",
        "Endermite",
        "Obsidian Defender",
        "Seer",
        "Zealot",
        "Zealot Bruiser"
    )
    val t2Mobs = setOf(
        "Nest Endermite",
        "Voidling Extremist",
        "Voidling Fanatic",
    )
    val t3Mobs = setOf(
        "Special Zealot"
    )

    val BOSS_PATTERN = Regex("""[A-Z ]+ DOWN!""")

    private enum class PearlescentType (val dropRate: Double){
        T1(dye.getDropRate("T1")),
        T2(dye.getDropRate("T2")),
        T3(dye.getDropRate("T3")),
        BOSS(dye.getDropRate("T3")),
        SUPERIOR(dye.getDropRate("Superior"))
    }

    fun init() {
        EventBus.subscribe(MobKillEvent::class, ::onMobKillEvent)
        EventBus.subscribe(ChatEvent::class, ::onChat)
    }

    private fun onMobKillEvent(event: MobKillEvent) {
        if (!SkyblockUtils.hypixelMain ||
            !SkyblockUtils.isInSkyblock() ||
            SkyblockUtils.getWorldName() != "The End") return

        val mobName = event.mobName

        val mobType = when (mobName) {
            in t1Mobs -> PearlescentType.T1
            in t2Mobs -> PearlescentType.T2
            in t3Mobs -> PearlescentType.T3
            else -> return
        }

        DyeAddons.debug("Tracked $mobName Kill, Type: $mobType", DebugCategories.DYE_PROGRESS_EVENT)
        updateDyeStats(mobType)
        updateDyeProgress(mobType)
    }

    private fun onChat(event: ChatEvent) {
        if (!SkyblockUtils.hypixelMain ||
            !SkyblockUtils.isInSkyblock() ||
            SkyblockUtils.getWorldName() != "End") return

        if (BOSS_PATTERN.matches(event.unformattedText.trim())) {
            DyeAddons.debug("Tracked Miniboss Kill", DebugCategories.DYE_PROGRESS_EVENT)
            updateDyeStats(PearlescentType.BOSS)
            if (event.unformattedText.trim().contains("SUPERIOR")) {
                updateDyeProgress(PearlescentType.SUPERIOR)
            } else {
                updateDyeProgress(PearlescentType.BOSS)
            }
        }
    }

    private fun updateDyeStats(mobType: PearlescentType) {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        when (mobType) {
            PearlescentType.T1 -> stats.incrementStat(dye, "T1 Mob Kills")
            PearlescentType.T2 -> stats.incrementStat(dye, "T2 Mob Kills")
            PearlescentType.T3 -> stats.incrementStat(dye, "T3 Mob Kills")
            PearlescentType.BOSS -> stats.incrementStat(dye, "Boss Kills")
            PearlescentType.SUPERIOR -> stats.incrementStat(dye, "Boss Kills")
        }
    }

    private fun updateDyeProgress(mobType: PearlescentType) {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        val dropRate = 1.0 / mobType.dropRate *
                if (mobType !in setOf(PearlescentType.BOSS, PearlescentType.SUPERIOR)) {
                    stats.getDyeMultiplier(dye)
                } else {
                    stats.getDyeMultiplier(
                        dye,
                        DyeMultiplier.VINCENT,
                        DyeMultiplier.BUCKET_OF_DYE,
                        DyeMultiplier.MIRACLE_CHANCE,
                        DyeMultiplier.PAINT_PALETTE)
                }

        ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.progress += dropRate
        if (mobType !in setOf(PearlescentType.BOSS, PearlescentType.SUPERIOR)) {
            FakeDyeDrop.rollFakeDyeDrop(dye,
                mobType.dropRate,
                dropRate,
                stats.getMagicFind(dye, DyeMultiplier.MAGIC_FIND))
        } else {
            FakeDyeDrop.rollFakeDyeDrop(dye,
                mobType.dropRate,
                dropRate)
        }
    }
}
