package de.example.riftkingextras.dyes.config

import de.example.riftkingextras.dyes.DyeAddons
import de.example.riftkingextras.dyes.utils.SkyblockUtils

object ProfileStorage {

    fun currentProfile(): ProfileData? {
        val uuid = DyeAddons.mc.player?.uuid ?: return null
        val profileName = SkyblockUtils.profileName
        if (profileName.isEmpty()) return null

        val player = ConfigManager.data.players.getOrPut(uuid) {
                PlayerData()
            }

        return player.profiles.getOrPut(profileName) {
            ProfileData()
        }
    }

    fun lastPlayedProfile(): ProfileData? {
        val uuid = DyeAddons.mc.player?.uuid ?: return null
        val profileName = lastPlayedProfileName() ?: return currentProfile()
        return getProfileData(profileName)
    }

    fun lastPlayedProfileName() : String? {
        val uuid = DyeAddons.mc.player?.uuid ?: return null
        val profileName = ConfigManager.data.players[uuid]?.lastPlayedProfile ?: return null
        if (profileName.isEmpty()) return null
        return profileName
    }

    fun getProfileData(profile : String) : ProfileData? {
        if (profile.isEmpty()) return null
        val uuid = DyeAddons.mc.player?.uuid ?: return null
        val player = ConfigManager.data.players.getOrPut(uuid) {
            PlayerData()
        }
        return player.profiles.getOrDefault(profile, null)
    }
}
