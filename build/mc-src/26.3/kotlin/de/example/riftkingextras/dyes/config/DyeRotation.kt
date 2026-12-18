package de.example.riftkingextras.dyes.config

import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.utils.SkyblockTime

data class DyeRotation(
    val multipliers : Map<Dye, Int> = mapOf(),
    val year : Int = 0
) {
    fun getMultiplier(dye : Dye) : Int {
        return if (SkyblockTime.now().year == year) multipliers[dye] ?: 1 else 1
    }
}
