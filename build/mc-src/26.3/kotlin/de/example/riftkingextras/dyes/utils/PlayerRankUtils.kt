package de.example.riftkingextras.dyes.utils

import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.config.ConfigManager
import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.ChatEvent

object PlayerRankUtils {

    private val RANK_PATTERN = Regex("""(?<rank>§.\[[^]]+] |§7)(?<name>[A-Za-z0-9_]+)§.""")

    fun init() {
        EventBus.subscribe(ChatEvent::class, ::onChat)
    }

    private fun onChat(event: ChatEvent) {
        val match = RANK_PATTERN.find(event.formattedText) ?: return

        val rank = match.groups["rank"]?.value ?: return
        val name = match.groups["name"]?.value ?: return

        if (name != mc.player?.name?.string) return
        ConfigManager.data.players[mc.player?.uuid]?.playerRankText = rank
    }

}
