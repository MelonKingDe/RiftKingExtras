package de.example.riftkingextras.dyes.events.dyes

import de.example.riftkingextras.dyes.DyeAddons
import de.example.riftkingextras.dyes.config.DyeMultiplier
import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.MobKillEvent
import de.example.riftkingextras.dyes.features.dye.FakeDyeDrop
import de.example.riftkingextras.dyes.settings.categories.DebugCategories
import de.example.riftkingextras.dyes.settings.categories.Dyes
import de.example.riftkingextras.dyes.utils.ChatUtils.getFormattedString
import de.example.riftkingextras.dyes.utils.SkyblockUtils

object PeriwinkleTracker {

    private val dye = Dye.PERIWINKLE

    private val RUNIC_MOB_PATTERN = Regex("""§5\[§dLv\d+§5]""")
    private val RUNIC_DUNGEON_MOB_PATTERN = Regex("""§5[a-z A-Z\-']+ §d""")

    fun init() {
        EventBus.subscribe(MobKillEvent::class, ::onMobKillEvent)
    }

    private fun onMobKillEvent(event: MobKillEvent) {
        if (!SkyblockUtils.hypixelMain ||
            !SkyblockUtils.isInSkyblock() ||
            SkyblockUtils.getWorldName() == "The Rift") return

        if (event.armorStand == null) return

        val nameTag = event.armorStand.displayName.getFormattedString()
        if (!RUNIC_MOB_PATTERN.containsMatchIn(nameTag) &&
            !RUNIC_DUNGEON_MOB_PATTERN.containsMatchIn(nameTag)) return
        val level = event.level

        DyeAddons.debug("Tracked Runic Kill, level: $level", DebugCategories.DYE_PROGRESS_EVENT)
        updateDyeStats(level)
        updateDyeProgress(level)
    }

    private fun updateDyeStats(level: Int) {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        when (level) {
            in 1..49 -> stats.incrementStat(dye, "T1 Runic Kills")
            in 50..99 -> stats.incrementStat(dye, "T2 Runic Kills")
            in 100..149 -> stats.incrementStat(dye, "T3 Runic Kills")
            in 150..199 -> stats.incrementStat(dye, "T4 Runic Kills")
            in 200..Int.MAX_VALUE -> stats.incrementStat(dye, "T5 Runic Kills")
            else -> return
        }
    }

    private fun updateDyeProgress(level: Int) {
        val dropChance = when (level) {
            in 1..49 -> dye.getDropRate("T1")
            in 50..99 -> dye.getDropRate("T2")
            in 100..149 -> dye.getDropRate("T3")
            in 150..199 -> dye.getDropRate("T4")
            in 200..Int.MAX_VALUE -> dye.getDropRate("T5")
            else -> return
        }

        val stats = ProfileStorage.lastPlayedProfile() ?: return

        val dropRate = 1.0 / dropChance * stats.getDyeMultiplier(dye)

        ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.progress += dropRate

        val fakeDropRate = if (Dyes.fakeDyeLegacyDropRate) {
            when (level) {
                in 1..99 -> dye.getDropRate("T1 (Legacy)")
                in 100..199 -> dye.getDropRate("T2 (Legacy)")
                in 200..299 -> dye.getDropRate("T3 (Legacy)")
                in 300..399 -> dye.getDropRate("T4 (Legacy)")
                in 400..Int.MAX_VALUE -> dye.getDropRate("T5 (Legacy)")
                else -> return
            }
        } else {
            dropChance
        }
        val fakeDropChance = 1.0 / fakeDropRate * stats.getDyeMultiplier(dye)

        FakeDyeDrop.rollFakeDyeDrop(dye,
            fakeDropRate,
            fakeDropChance,
            stats.getMagicFind(dye, DyeMultiplier.MAGIC_FIND))
    }
}
