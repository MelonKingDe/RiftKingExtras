package de.example.riftkingextras.dyes.events.models

/**
 * Called when someone in a party uses a party command like !progress Fossil.
 * @param target The name of the person who invoked the command.
 * @param command The name of the command (the word right after the !)
 * @param arguments Any arguments to the command.
 */
data class PartyCommandEvent(
    val target: String,
    val command: String,
    val arguments: String,
)
