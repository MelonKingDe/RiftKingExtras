package de.example.riftkingextras.dyes.events.dyes

import de.example.riftkingextras.dyes.DyeAddons
import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.ChatEvent
import de.example.riftkingextras.dyes.events.models.SoundPlayEvent
import de.example.riftkingextras.dyes.features.dye.FakeDyeDrop
import de.example.riftkingextras.dyes.settings.categories.DebugCategories
import de.example.riftkingextras.dyes.settings.categories.Dyes
import de.example.riftkingextras.dyes.utils.SkyblockUtils
import net.minecraft.world.phys.Vec3

object JadeTracker {

    private val dye = Dye.JADE

    private val NUCLEUS_PATTERN = Regex("""CRYSTAL NUCLEUS LOOT BUNDLE""")

    fun init() {
        EventBus.subscribe(ChatEvent::class, ::onChat)
        EventBus.subscribe(SoundPlayEvent::class, ::onSound)
    }

    private fun onChat(event: ChatEvent) {
        if (!SkyblockUtils.hypixelMain ||
            !SkyblockUtils.isInSkyblock() ||
            SkyblockUtils.getWorldName() != "Crystal Hollows") return

        if (NUCLEUS_PATTERN.matches(event.unformattedText.trim())) {
            val meter = ProfileStorage.lastPlayedProfile()?.rngMeters["nucleus"]
            val pityShard = ProfileStorage.lastPlayedProfile()?.dyeModifiers["Pity Level"] ?: 0
            val addedMeter = (1f + pityShard / 100f) * 1_000f
            meter?.progress += addedMeter.toInt()

            updateDyeStats()
            updateDyeProgress()
            DyeAddons.debug("Tracked nucleus run completed", DebugCategories.DYE_PROGRESS_EVENT)
        }
    }

    private fun onSound(event: SoundPlayEvent) {
        if (!SkyblockUtils.hypixelMain ||
            !SkyblockUtils.isInSkyblock() ||
            SkyblockUtils.getWorldName() != "Crystal Hollows") return

        val nucleusPos = Vec3(513.5, 106.0, 551.5)
        val soundPos = Vec3(event.x, event.y, event.z)

        if (soundPos.distanceToSqr(nucleusPos) > 49.0) return

        val soundName = event.sound.identifier.toString().removePrefix("minecraft:")
        if (soundName != "entity.item.pickup") return

        val profileStats = ProfileStorage.lastPlayedProfile() ?: return

        val fakeDropRate = if (Dyes.fakeDyeLegacyDropRate) dye.getDropRate("Nucleus (Legacy)") else dye.getDropRate("Nucleus")
        val fakeDropChance = (1.0 / fakeDropRate) * profileStats.getDyeMultiplier(dye)

        FakeDyeDrop.rollFakeDyeDrop(
            dye,
            fakeDropRate,
            fakeDropChance / 2.0 // This system overcounts the drops (also includes base drops that aren't jade dye rolls, so odds are halved to compensate
        )
    }

    private fun updateDyeStats() {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        stats.incrementStat(dye, "Nucleus Runs Completed")
    }

    private fun updateDyeProgress() {
        val stats = ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.statistics

        val molePet = stats?.get("Mole Pet Level")?.asInt() ?: 0
        val highRoller = stats?.get("High Roller Perk")?.asBool() ?: false
        val minersBlessing = stats?.get("Miner's Blessing HOTM Perk")?.asBool() ?: false
        val biggerBox = stats?.get("Bigger Box Level")?.asInt() ?: 0
        val echoBox = stats?.get("Echo of Box Level")?.asInt() ?: 0
        val echoEcho = stats?.get("Echo of Echo Level")?.asInt() ?: 0

        var extraItems = 0.0
        extraItems += molePet / 100.0
        if (highRoller) extraItems += 1.0
        if (minersBlessing) extraItems += 1.0
        extraItems += (biggerBox / 20.0) * (1.0 + (echoBox / 50.0) * (1.0 + (echoEcho / 20.0)))

        val profileStats = ProfileStorage.lastPlayedProfile() ?: return

        val dropRate = (1.0 / dye.getDropRate("Nucleus")) * (17.0 + extraItems) * profileStats.getDyeMultiplier(dye)

        ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.progress += dropRate
    }

}
