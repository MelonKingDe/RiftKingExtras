package de.example.riftkingextras.dyes.events.dyes

import de.example.riftkingextras.dyes.DyeAddons
import de.example.riftkingextras.dyes.config.DyeMultiplier
import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.MobKillEvent
import de.example.riftkingextras.dyes.features.dye.FakeDyeDrop
import de.example.riftkingextras.dyes.settings.categories.DebugCategories
import de.example.riftkingextras.dyes.settings.categories.Dyes
import de.example.riftkingextras.dyes.utils.SkyblockUtils

object AquamarineTracker {

    private val dye = Dye.AQUAMARINE

    private val commonMobs = setOf(
        "Squid",
        "Sea Walker",
        "Frog Man",
        "Trash Gobbler",
        "Atoll Croaker",
        "Bogged",
        "Haggard",
        "Frozen Steve",
        "Jumpin' Jack",
    )
    private val uncommonMobs = setOf(
        "Sea Witch",
        "Sea Archer",
        "Rider of the Deep",
        "Inkling",
        "Oasis Sheep",
        "Oasis Rabbit",
        "Dumpster Diver",
        "Lotus Guardian",
        "Nurse Shark",
        "Wetwing",
        "Brineling",
        "Frosty",
        "Scarecrow",
    )
    private val rareMobs = setOf(
        "Catfish",
        "Sea Leech",
        "Snapping Turtle",
        "Water Worm",
        "Poisoned Water Worm",
        "Banshee",
        "gorF",
        "Blue Shark",
        "Tadgang",
        "Carrot King",
        "Agarimoo",
        "Sprawl",
        "Grinch",
        "Nightmare",
    )
    private val epicMobs = setOf(
        "Guardian Defender",
        "Deep Sea Protector",
        "Manta Ray",
        "Bayou Sludge",
        "Drowned Captain",
        "Tiger Shark",
        "Ent",
        "Torrid",
        "Nutcracker",
        "Werewolf",
    )
    private val legendaryMobs = setOf(
        "Water Hydra",
        "Blue Ringed Octopus",
        "Abyssal Miner",
        "Alligator",
        "Puddle Jumper",
        "Great White Shark",
        "The Loch Emperor",
        "Silkbreeze",
        "Yeti",
        "Phantom Fisher"
    )
    private val mythicMobs = setOf(
        "Wiki Tiki",
        "Titanoboa",
        "Frog Prince",
        "Nesse",
        "Giant Isopod",
        "Grim Reaper",
    )

    private enum class SeaCreature (val baseChance : Double){
        COMMON(dye.getDropRate("Common")),
        UNCOMMON(dye.getDropRate("Uncommon")),
        RARE(dye.getDropRate("Rare")),
        EPIC(dye.getDropRate("Epic")),
        LEGENDARY(dye.getDropRate("Legendary")),
        MYTHIC(dye.getDropRate("Mythic"))
    }

    fun init() {
        EventBus.subscribe(MobKillEvent::class, ::onMobKillEvent)
    }

    private fun onMobKillEvent(event: MobKillEvent) {
        if (!SkyblockUtils.hypixelMain ||
            !SkyblockUtils.isInSkyblock()) return

        val mobName = event.mobName

        if (mobName == "Tadgang" && event.level == 1) return // Tadpoles from Tadgang no longer roll for dye

        val mobType = when (mobName) {
            in commonMobs -> SeaCreature.COMMON
            in uncommonMobs -> SeaCreature.UNCOMMON
            in rareMobs -> SeaCreature.RARE
            in epicMobs -> SeaCreature.EPIC
            in legendaryMobs -> SeaCreature.LEGENDARY
            in mythicMobs -> SeaCreature.MYTHIC
            else -> return
        }

        DyeAddons.debug("Tracked $mobName Kill, Type: $mobType, Lootshare: ${event.lootshared}", DebugCategories.DYE_PROGRESS_EVENT)
        updateDyeStats(mobType, event.lootshared)
        updateDyeProgress(mobType, event.lootshared)
    }

    private fun updateDyeStats(mobType: SeaCreature, lootshare: Boolean) {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        val stat = when (mobType) {
            SeaCreature.COMMON -> "Common Sea Creatures"
            SeaCreature.UNCOMMON -> "Uncommon Sea Creatures"
            SeaCreature.RARE -> "Rare Sea Creatures"
            SeaCreature.EPIC -> "Epic Sea Creatures"
            SeaCreature.LEGENDARY -> "Legendary Sea Creatures"
            SeaCreature.MYTHIC -> "Mythic Sea Creatures"
        }

        stats.incrementStat(dye, "$stat${if (lootshare) " (Lootshare)" else ""}")
    }

    private fun updateDyeProgress(mobType: SeaCreature, lootshare: Boolean) {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        val dropRate = 1.0 / mobType.baseChance * stats.getDyeMultiplier(dye) * if (lootshare) 0.2 else 1.0

        ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.progress += dropRate

        val fakeDropRate = if (Dyes.fakeDyeLegacyDropRate) {
            when (mobType) {
                SeaCreature.COMMON -> dye.getDropRate("Common (Legacy)")
                SeaCreature.UNCOMMON -> dye.getDropRate("Uncommon (Legacy)")
                SeaCreature.RARE -> dye.getDropRate("Rare (Legacy)")
                SeaCreature.EPIC -> dye.getDropRate("Epic (Legacy)")
                SeaCreature.LEGENDARY -> dye.getDropRate("Legendary (Legacy)")
                SeaCreature.MYTHIC -> dye.getDropRate("Mythic (Legacy)")
            }
        } else {
            mobType.baseChance * if (lootshare) 5.0 else 1.0
        }
        val fakeDropChance = 1.0 / fakeDropRate * stats.getDyeMultiplier(dye)

        FakeDyeDrop.rollFakeDyeDrop(dye,
            fakeDropRate,
            fakeDropChance,
            stats.getMagicFind(dye, DyeMultiplier.MAGIC_FIND),
            lootshare)
    }

}
