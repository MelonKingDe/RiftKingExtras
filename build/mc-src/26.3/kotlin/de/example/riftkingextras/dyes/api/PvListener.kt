package de.example.riftkingextras.dyes.api

import de.example.riftkingextras.dyes.DyeAddons.Companion.logger
import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.utils.ChatUtils
import de.example.riftkingextras.dyes.utils.calc.AttributeLevelParser
import de.example.riftkingextras.dyes.utils.calc.AttributeRarity
import com.google.gson.GsonBuilder
import com.google.gson.JsonObject

object PvListener {

    private val hypixelApiGson by lazy {
        GsonBuilder()
            .setPrettyPrinting()
            .excludeFieldsWithModifiers()
            .create()
    }

    @JvmStatic
    fun onPvLoad(data: JsonObject) {
        try {
            val profile = hypixelApiGson.fromJson(data, Profile::class.java)

            ProfileCache.latestProfile = profile

            // Update dye modifiers
            ProfileStorage.lastPlayedProfile()?.dyeModifiers["Pity Level"] = AttributeLevelParser.getAttributeLevel(
                AttributeRarity.LEGENDARY,
                ProfileCache.latestProfile?.getMember(mc.player?.uuid)?.attributes?.objPath("stacks")?.get("pity")?.asInt ?: 0)
            ProfileStorage.lastPlayedProfile()?.dyeModifiers["Miracle Chance"] = AttributeLevelParser.getAttributeLevel(
                AttributeRarity.LEGENDARY,
                ProfileCache.latestProfile?.getMember(mc.player?.uuid)?.attributes?.objPath("stacks")?.get("miracle_chance")?.asInt ?: 0)

            ChatUtils.addLocalChatMessage("Successfully loaded profile!", true)

        } catch (e: Exception) {
            logger.error("Failed to parse PV profile", e)
        }
    }
}
