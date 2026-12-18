package de.example.riftkingextras.dyes.events

import de.example.riftkingextras.dyes.events.models.ChatEvent
import de.example.riftkingextras.dyes.events.models.PartyCommandEvent
import de.example.riftkingextras.dyes.utils.SkyblockUtils

object PartyCommandHandler {

    private val PARTY_COMMAND_PATTERN = Regex("""Party > (?:\[[^]]+]\s)?(?<player>[A-Za-z0-9_]+): !(?<command>[A-Za-z_]+) ?(?<arguments>.+)?""")

    fun init() {
        EventBus.subscribe(ChatEvent::class, ::onChat)
    }

    private fun onChat(event: ChatEvent) {
        if (!SkyblockUtils.onHypixel) return

        val match = PARTY_COMMAND_PATTERN.matchEntire(event.unformattedText.trim()) ?: return

        val target = match.groups["player"]?.value ?: return
        val command = match.groups["command"]?.value ?: return
        val arguments = match.groups["arguments"]?.value ?: ""

        EventBus.publish(PartyCommandEvent(
            target,
            command,
            arguments,
        ))
    }
}
