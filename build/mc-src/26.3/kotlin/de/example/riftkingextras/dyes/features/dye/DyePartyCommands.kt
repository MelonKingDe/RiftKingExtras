package de.example.riftkingextras.dyes.features.dye

import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.PartyCommandEvent
import de.example.riftkingextras.dyes.settings.categories.Dyes
import de.example.riftkingextras.dyes.utils.ChatUtils
import de.example.riftkingextras.dyes.utils.SkyblockUtils
import de.example.riftkingextras.dyes.utils.StringUtils

object DyePartyCommands {

    fun init() {
        EventBus.subscribe(PartyCommandEvent::class, ::onPartyCommand)
    }

    private fun onPartyCommand(event: PartyCommandEvent) {
        if (!SkyblockUtils.onHypixel || !Dyes.partyCommandToggle) return

        val dye = Dye.fromValue(event.arguments) ?: return

        val response = when (event.command) {
            "since" -> getSinceResponse(dye)
            "progress" -> getProgressResponse(dye)
            "dropped" -> getDroppedResponse(dye)
            else -> return
        }

        ChatUtils.sendPartyMessage(response)
    }

    private fun getSinceResponse(dye: Dye): String {
        val dyeData = ProfileStorage.lastPlayedProfile()?.dyeData[dye]
        val progress = dyeData?.progress ?: 0.0
        val lastDyeProgress = dyeData?.dyesDropped?.maxOfOrNull { it.progress }
        val sinceLast = progress - (lastDyeProgress ?: 0.0)

        return "Progress since last $dye Dye: ${StringUtils.formatProgress(sinceLast)}"
    }

    private fun getProgressResponse(dye: Dye): String {
        val dyeData = ProfileStorage.lastPlayedProfile()?.dyeData[dye]
        val progress = dyeData?.progress ?: 0.0
        val dropped = dyeData?.dropped ?: 0

        return "$dye Dye progress: ${StringUtils.formatProgress(progress)}, $dropped dropped"
    }

    private fun getDroppedResponse(dye: Dye): String {
        val dyeData = ProfileStorage.lastPlayedProfile()?.dyeData[dye]
        val dropped = dyeData?.dropped ?: 0

        return "$dye Dyes dropped: $dropped"
    }
}
