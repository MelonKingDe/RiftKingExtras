package de.melonclient.companion

import java.util.Locale

/** Hypixel game and SkyBlock island names (same table as MelonClient's Stalking HUD). */
object Places {
    fun describe(gameType: String, mode: String, map: String): String {
        if (gameType.equals("SKYBLOCK", true)) return "SkyBlock - " + island(mode)
        val game = game(gameType)
        if (mode.equals("LOBBY", true)) return "$game Lobby"
        if (map.isNotEmpty()) return "$game - $map"
        return game
    }

    private fun island(mode: String) = when (mode.lowercase(Locale.ROOT)) {
        "dynamic" -> "Private Island"
        "garden" -> "Garden"
        "hub" -> "Hub"
        "farming_1" -> "The Farming Islands"
        "foraging_1" -> "The Park"
        "foraging_2" -> "Galatea"
        "combat_1" -> "Spider's Den"
        "combat_3" -> "The End"
        "crimson_isle" -> "Crimson Isle"
        "mining_1" -> "Gold Mine"
        "mining_2" -> "Deep Caverns"
        "mining_3" -> "Dwarven Mines"
        "crystal_hollows" -> "Crystal Hollows"
        "mineshaft" -> "Glacite Mineshaft"
        "fishing_1" -> "Backwater Bayou"
        "winter" -> "Jerry's Workshop"
        "dungeon_hub" -> "Dungeon Hub"
        "dungeon" -> "Dungeons"
        "kuudra" -> "Kuudra"
        "rift" -> "The Rift"
        "dark_auction" -> "Dark Auction"
        "" -> "?"
        else -> pretty(mode)
    }

    private fun game(t: String) = when (t.uppercase(Locale.ROOT)) {
        "BEDWARS" -> "Bed Wars"
        "SKYWARS" -> "SkyWars"
        "DUELS" -> "Duels"
        "MAIN" -> "Main Lobby"
        "HOUSING" -> "Housing"
        "PIT" -> "The Pit"
        "BUILD_BATTLE" -> "Build Battle"
        "MURDER_MYSTERY" -> "Murder Mystery"
        "ARCADE" -> "Arcade"
        "PROTOTYPE" -> "Prototype"
        "TNTGAMES" -> "TNT Games"
        "UHC" -> "UHC"
        "WOOL_GAMES" -> "Wool Games"
        "LIMBO" -> "Limbo"
        "" -> "Hypixel"
        else -> pretty(t)
    }

    private fun pretty(id: String) = id.lowercase(Locale.ROOT).split("_").filter { it.isNotEmpty() }
        .joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
}
