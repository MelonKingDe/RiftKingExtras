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

object NecronTracker {

    private val dye = Dye.NECRON

    private val DUNGEON_FLOOR_PATTERN = Regex("""(Master Mode )?The Catacombs - Floor ([A-Z]+)""")

    private val DUNGEON_SCORE_PATTERN = Regex("""Team Score: (\d+) \([A-Z]\+?\)(?: \(NEW RECORD!\))?""")

    private val DUNGEON_COMPLETE_PATTERN = Regex(""". Defeated Maxor, Storm, Goldor, and Necron in \d+m \d+s""")

    private var completedM7 = false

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

            completedM7 = masterMode == "Master Mode " && floor == "VII"
        }
        if (completedM7 && DUNGEON_SCORE_PATTERN.matches(event.unformattedText.trim())) {
            val score = DUNGEON_SCORE_PATTERN.find(event.unformattedText.trim())?.groupValues?.get(1)?.toInt() ?: 0

            val meter = ProfileStorage.lastPlayedProfile()?.rngMeters["m7"]
            val pityShard = ProfileStorage.lastPlayedProfile()?.dyeModifiers["Pity Level"] ?: 0
            val addedMeter = (1f + pityShard / 100f) * (if (score >= 270) (score * (if (score < 300) 0.7f else 1f)) else 0f)
            meter?.progress += addedMeter.toInt()
        }
        if (completedM7 && DUNGEON_COMPLETE_PATTERN.matches(event.unformattedText.trim())) {
            updateDyeStats()
            updateDyeProgress()
            DyeAddons.debug("Tracked M7 completion", DebugCategories.DYE_PROGRESS_EVENT)
        }
    }

    private fun onKismetUsed(event: KismetUsedEvent) {
        if (!SkyblockUtils.hypixelMain ||
            !SkyblockUtils.isInSkyblock()) return

        if (event.chestType != ChestType.BEDROCK ||
            event.instanceType != InstanceType.MASTER_CATACOMBS_FLOOR_VII) return

        updateDyeStats(true)
        updateDyeProgress()
    }

    private fun updateDyeStats(isKismet : Boolean = false) {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        if (!isKismet) {
            stats.incrementStat(dye, "Master Mode Floor 7 Completions")
        } else {
            stats.incrementStat(dye, "Kismet Feathers used on Bedrock Chests")
        }
    }

    private fun updateDyeProgress() {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        val dropRate = (1.0 / dye.getDropRate("M7")) * stats.getDyeMultiplier(dye)

        ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.progress += dropRate
    }
}
