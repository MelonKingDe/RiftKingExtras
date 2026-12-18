package de.example.riftkingextras.dyes.events.dyes

import de.example.riftkingextras.dyes.DyeAddons
import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.ChatEvent
import de.example.riftkingextras.dyes.events.models.ChestType
import de.example.riftkingextras.dyes.events.models.InstanceType
import de.example.riftkingextras.dyes.events.models.KismetUsedEvent
import de.example.riftkingextras.dyes.settings.categories.DebugCategories
import de.example.riftkingextras.dyes.utils.SkyblockUtils
import de.example.riftkingextras.dyes.utils.TabListUtils

object LividTracker {

    private val dye = Dye.LIVID

    private val DUNGEON_FLOOR_PATTERN = Regex("""(Master Mode )?The Catacombs - Floor ([A-Z]+)""")

    private val DUNGEON_SCORE_PATTERN = Regex("""Team Score: (\d+) \([A-Z]\+?\)(?: \(NEW RECORD!\))?""")

    private var completedM5 = false

    fun init() {
        EventBus.subscribe(ChatEvent::class, ::onChat)
        EventBus.subscribe(KismetUsedEvent::class, ::onKismetUsed)
    }

    private fun onChat(event: ChatEvent) {
        if (!SkyblockUtils.hypixelMain ||
            !SkyblockUtils.isInSkyblock() ||
            TabListUtils.getLineAfter("Dungeon:").trim() != "Catacombs") return

        if (DUNGEON_FLOOR_PATTERN.matches(event.unformattedText.trim())) {
            val match = DUNGEON_FLOOR_PATTERN.find(event.unformattedText.trim())
            val masterMode = match?.groupValues?.get(1) ?: ""
            val floor = match?.groupValues?.get(2) ?: ""
            completedM5 = masterMode == "Master Mode " && floor == "V"
        }
        if (DUNGEON_SCORE_PATTERN.matches(event.unformattedText.trim())) {
            val score = DUNGEON_SCORE_PATTERN.find(event.unformattedText.trim())?.groupValues?.get(1)?.toInt() ?: 0

            val meter = ProfileStorage.lastPlayedProfile()?.rngMeters["m5"]
            val pityShard = ProfileStorage.lastPlayedProfile()?.dyeModifiers["Pity Level"] ?: 0
            val addedMeter = (1f + pityShard / 100f) * (if (score >= 270) (score * (if (score < 300) 0.7f else 1f)) else 0f)
            meter?.progress += addedMeter.toInt()

            if (score >= 300 && completedM5) {
                updateDyeStats()
                updateDyeProgress()
                DyeAddons.debug("Tracked S+ M5 run completed", DebugCategories.DYE_PROGRESS_EVENT)
            }
            completedM5 = false
        }
    }

    private fun onKismetUsed(event: KismetUsedEvent) {
        if (!SkyblockUtils.hypixelMain ||
            !SkyblockUtils.isInSkyblock()) return

        if (event.chestType != ChestType.BEDROCK ||
            event.instanceType != InstanceType.MASTER_CATACOMBS_FLOOR_V) return

        updateDyeStats(true)
        updateDyeProgress()
    }

    private fun updateDyeStats(isKismet : Boolean = false) {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        if (!isKismet) {
            stats.incrementStat(dye, "Master Mode Floor 5 S+ Completions")
        } else {
            stats.incrementStat(dye, "Kismet Feathers used on Bedrock Chests")
        }
    }

    private fun updateDyeProgress() {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        val dropRate = (1.0 / dye.getDropRate("M5")) * stats.getDyeMultiplier(dye)

        ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.progress += dropRate

    }

}
