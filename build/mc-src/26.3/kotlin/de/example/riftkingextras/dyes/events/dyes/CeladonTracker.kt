package de.example.riftkingextras.dyes.events.dyes

import de.example.riftkingextras.dyes.DyeAddons
import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.config.DyeMultiplier
import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.ChatEvent
import de.example.riftkingextras.dyes.events.models.EntityHitEvent
import de.example.riftkingextras.dyes.events.models.MobKillEvent
import de.example.riftkingextras.dyes.events.models.ServerTickEvent
import de.example.riftkingextras.dyes.events.models.WorldChangedEvent
import de.example.riftkingextras.dyes.features.dye.FakeDyeDrop
import de.example.riftkingextras.dyes.settings.categories.DebugCategories
import de.example.riftkingextras.dyes.settings.categories.Dyes
import de.example.riftkingextras.dyes.utils.SkyblockUtils

object CeladonTracker {

    private val dye = Dye.CELADON

    private val BLOBBERCYST_PATTERN = Regex("""§aBlobbercyst §ekilled by (?:§.\[[^]]+]\s)?([A-Za-z0-9_]+)§e!""")

    private enum class CeladonMob(val baseChance: Double) {
        BACTE(dye.getDropRate("Bacte")),
        BLOBBERCYST(dye.getDropRate("Blobbercyst")),
        LEECH_SUPREME(dye.getDropRate("Leech Supreme")),
        LEECH_ALPHA(dye.getDropRate("Leech Alpha")),
        LEECH_SWARM(dye.getDropRate("Leech Swarm")),
    }

    private val celadonMobs = listOf(
        "Bacte",
        "Leech Supreme",
        "Leech Alpha",
        "Leech Swarm",
    )

    private val hitMobs: MutableMap<Int, Int> = mutableMapOf() // armorstand id to last time it was hit

    private var tickCounter = 0
    private const val TICK_WINDOW = 5

    fun init() {
        EventBus.subscribe(ChatEvent::class, ::onChat)
        EventBus.subscribe(MobKillEvent::class, ::onMobKill)
        EventBus.subscribe(EntityHitEvent::class, ::onEntityHit)
        EventBus.subscribe(ServerTickEvent::class, ::onServerTick)
        EventBus.subscribe(WorldChangedEvent::class, ::onWorldChange)
    }

    private fun onChat(event: ChatEvent) {
        if (!SkyblockUtils.hypixelMain ||
            !SkyblockUtils.isInSkyblock() ||
            SkyblockUtils.getWorldName() != "The Rift") return

        val blobbercystMatch = BLOBBERCYST_PATTERN.find(event.formattedText)?.groupValues?.get(1)

        if (blobbercystMatch == mc.player?.name?.string) { // Blobbercyst lootshare unsupported
            updateDyeStats(CeladonMob.BLOBBERCYST, false)
            updateDyeProgress(CeladonMob.BLOBBERCYST, false)
        }
    }

    private fun onMobKill(event: MobKillEvent) {
        if (!SkyblockUtils.hypixelMain ||
            !SkyblockUtils.isInSkyblock() ||
            SkyblockUtils.getWorldName() != "The Rift") return

        val lootshare = hitMobs[event.armorStand?.id]?.let { it < tickCounter - TICK_WINDOW } ?: true

        val mobType = when (event.mobName) {
            "Leech Alpha" -> {
                CeladonMob.LEECH_ALPHA
            }
            "Leech Swarm" -> {
                CeladonMob.LEECH_SWARM
            }
            "Leech Supreme" -> {
                CeladonMob.LEECH_SUPREME
            }
            "Bacte" -> {
                CeladonMob.BACTE
            }
            else -> return
        }
        //DyeAddons.debug("Detected kill: $mobType, lootshare $lootshare, difference: ${tickCounter - (hitMobs[event.armorStand?.id] ?: 0)}")

        updateDyeStats(mobType, lootshare)
        updateDyeProgress(mobType, lootshare)
        hitMobs.remove(event.armorStand?.id)
    }

    private fun onEntityHit(event: EntityHitEvent) {
        if (!SkyblockUtils.hypixelMain ||
            !SkyblockUtils.isInSkyblock() ||
            SkyblockUtils.getWorldName() != "The Rift") return

        val nametag = event.world.getEntity(event.entity.id + 1)?.displayName?.string ?: return
        if (celadonMobs.none { nametag.contains(it, ignoreCase = true)}) return

        hitMobs[event.entity.id + 1] = tickCounter + SkyblockUtils.averagePing.toInt() / 20 + 1
    }

    private fun onServerTick(@Suppress("UNUSED_PARAMETER") event: ServerTickEvent) {
        tickCounter = event.tick
    }

    private fun onWorldChange(@Suppress("UNUSED_PARAMETER") event: WorldChangedEvent) {
        hitMobs.clear()
    }

    private fun updateDyeStats(mobType : CeladonMob, lootshare: Boolean) {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        DyeAddons.debug("Tracked $mobType kill, Lootshare: $lootshare", DebugCategories.DYE_PROGRESS_EVENT)

        val stat = when (mobType) {
            CeladonMob.BACTE -> "Bacte Kills"
            CeladonMob.BLOBBERCYST -> "Blobbercyst Kills"
            CeladonMob.LEECH_SUPREME -> "Leech Supreme Kills"
            CeladonMob.LEECH_SWARM -> "Leech Swarm Kills"
            CeladonMob.LEECH_ALPHA -> "Leech Alpha Kills"
        }

        stats.incrementStat(dye, "$stat${if (lootshare) " (Lootshare)" else ""}")
    }

    private fun updateDyeProgress(mobType : CeladonMob, lootshare: Boolean) {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        val dropRate = (1.0 / mobType.baseChance) * stats.getDyeMultiplier(dye) * if (lootshare) 0.2 else 1.0

        ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.progress += dropRate

        val fakeDropRate = if (Dyes.fakeDyeLegacyDropRate) {
            when (mobType) {
                CeladonMob.BACTE -> dye.getDropRate("Bacte (Legacy)")
                CeladonMob.BLOBBERCYST -> dye.getDropRate("Blobbercyst (Legacy)")
                else -> mobType.baseChance
            }
        } else {
            mobType.baseChance
        } * if (lootshare) 5.0 else 1.0
        val fakeDropChance = 1.0 / fakeDropRate * stats.getDyeMultiplier(dye)

        FakeDyeDrop.rollFakeDyeDrop(
            dye,
            fakeDropRate,
            fakeDropChance,
            stats.getMagicFind(dye, DyeMultiplier.MAGIC_FIND)
        )
    }
}
