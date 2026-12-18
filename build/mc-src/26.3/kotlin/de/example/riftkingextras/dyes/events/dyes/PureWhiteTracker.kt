package de.example.riftkingextras.dyes.events.dyes

import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.CalcValue
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.ClientTickEvent
import de.example.riftkingextras.dyes.utils.ScoreboardUtils
import de.example.riftkingextras.dyes.utils.SkyblockUtils

object PureWhiteTracker {

    private val dye = Dye.PURE_WHITE

    private const val TICKS_PER_UPDATE = 20
    private var tickCounter = 0

    fun init() {
        EventBus.subscribe(ClientTickEvent::class, ::onClientTick)
    }


    private fun onClientTick(@Suppress("UNUSED_PARAMETER") event: ClientTickEvent) {
        tickCounter++
        if (tickCounter < TICKS_PER_UPDATE) return
        tickCounter = 0

        if (SkyblockUtils.hypixelMain && SkyblockUtils.isInSkyblock()) {
            updateDyeStats()
            updateDyeProgress()
        }
    }

    private fun updateDyeStats() {
        val bits = getBits() ?: return

        val stats = ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.statistics

        stats?.set("Bits", CalcValue.IntVal(bits))
    }

    private fun updateDyeProgress() {
        val bits = getBits() ?: return

        ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.progress = bits / 250_000.0 +
                (ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.dropped ?: 0)
    }

    private fun getBits() : Int? {
        return ScoreboardUtils.getLineAfter("Bits:").replace(",","").toIntOrNull()
    }

}
