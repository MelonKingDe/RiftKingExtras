package de.example.riftkingextras.dyes.features.dye

import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.ChatEvent
import de.example.riftkingextras.dyes.events.models.WorldChangedEvent
import de.example.riftkingextras.dyes.utils.SkyblockUtils

object DynamicStats {

    var dynamicMagicFind: Float? = null
        private set
    var dynamicSlayerMagicFind: Float? = null
        private set
    var dynamicCropOverbloom: Float? = null
        private set
    var dynamicPestOverbloom: Float? = null
        private set

    private val MAGIC_FIND_PATTERN = Regex("""\(\+([\d.]+). Magic Find\)$""")
    private val OVERBLOOM_PATTERN = Regex("""(RARE CROP!|RARE DROP!) [A-z0-9()\[\] ]+ \(\+([\d.]+).\)""")

    private val slayerDropMessages = listOf("VERY RARE DROP!", "CRAZY RARE DROP!", "INSANE DROP!")

    fun init() {
        EventBus.subscribe(ChatEvent::class, ::onChat)
        EventBus.subscribe(WorldChangedEvent::class, ::onWorldChange)
    }

    private fun onChat(event: ChatEvent) {
        if (!SkyblockUtils.isInSkyblock()) return

        if (SkyblockUtils.getWorldName() == "Garden") {
            val match = OVERBLOOM_PATTERN.matchEntire(event.unformattedText.trim()) ?: return
            val isRareDrop = match.groupValues[1] == "RARE DROP!"
            val overbloom = match.groupValues[2].toFloatOrNull() ?: return

            if (isRareDrop) {
                dynamicPestOverbloom = overbloom
            } else {
                dynamicCropOverbloom = overbloom
            }
            return
        }

        val match = MAGIC_FIND_PATTERN.find(event.unformattedText.trim()) ?: return
        val magicFind = match.groupValues[1].toFloatOrNull() ?: return
        if (event.unformattedText.startsWith("RARE DROP!")) {
            dynamicMagicFind = magicFind
        } else if (slayerDropMessages.any { event.unformattedText.startsWith(it)}) {
            dynamicSlayerMagicFind = magicFind
        }
    }

    private fun onWorldChange(@Suppress("UNUSED_PARAMETER") event: WorldChangedEvent) {
        dynamicMagicFind = null
    }
}
