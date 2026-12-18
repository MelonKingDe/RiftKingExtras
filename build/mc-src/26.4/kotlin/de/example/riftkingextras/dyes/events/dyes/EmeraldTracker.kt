package de.example.riftkingextras.dyes.events.dyes

import de.example.riftkingextras.dyes.DyeAddons
import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.ChatEvent
import de.example.riftkingextras.dyes.events.models.OreMinedEvent
import de.example.riftkingextras.dyes.features.dye.FakeDyeDrop
import de.example.riftkingextras.dyes.settings.categories.DebugCategories
import de.example.riftkingextras.dyes.settings.categories.Dyes
import de.example.riftkingextras.dyes.utils.SkyblockUtils
import net.minecraft.world.level.block.Blocks

object EmeraldTracker {

    private val dye = Dye.EMERALD

    enum class CritterRarity(val dropChance: Double) {
        COMMON(dye.getDropRate("Common")),
        UNCOMMON(dye.getDropRate("Uncommon")),
        RARE(dye.getDropRate("Rare")),
        EPIC(dye.getDropRate("Epic")),
        LEGENDARY(dye.getDropRate("Legendary")),
    }


    private val CRITTER_PATTERN = Regex("""(?:(?<lootshare>§e§lLOOT SHARE!)|§a§lCAPTURE!) §7(?:You caught a |You received a )(?:§6§l(?<sparkling>SPARKLING) )?§(?<color>.)""")
    private val HIDEYHO_PATTERN = Regex("""§a§lCAPTURE! §7You found §(?<color>.)Hideyho§7""")
    private val SPARKLING_PATTERN = Regex("""§6§lSPARKLING! §.(?<player>[A-Z-a-z0-9_]+)§e caught a §6§lSPARKLING §(?<color>.)[A-Za-z ]+§e!""")

    fun init() {
        EventBus.subscribe(OreMinedEvent::class, ::onOreMined)
        EventBus.subscribe(ChatEvent::class, ::onChat)
    }

    // Only for legacy fake dye drop
    private fun onOreMined(event: OreMinedEvent) {
        if (!SkyblockUtils.isInSkyblock() || !Dyes.addLegacyFakeDyes) return

        val emeraldBlocks = event.blocks.filter { it.state.block == Blocks.EMERALD_BLOCK || it.state.block == Blocks.EMERALD_ORE }

        if (emeraldBlocks.isEmpty()) return

        DyeAddons.debug("Broke ${emeraldBlocks.size} emerald blocks", DebugCategories.DYE_PROGRESS_EVENT)
        val totalBlocks = emeraldBlocks.size

        val stats = ProfileStorage.lastPlayedProfile() ?: return
        val dropRate = 1.0 / dye.getDropRate("Emerald (Legacy)") * stats.getDyeMultiplier(dye)
        for (i in 0 until totalBlocks) {
            FakeDyeDrop.rollFakeDyeDrop(dye, dye.getDropRate("Emerald (Legacy)"), dropRate)
        }
    }

    private fun onChat(event: ChatEvent) {
        if (!SkyblockUtils.hypixelMain ||
            !SkyblockUtils.isInSkyblock() ||
            SkyblockUtils.getWorldName() != "Safari") return

        if (HIDEYHO_PATTERN.matchesAt(event.formattedText.trim(), 0)) {
            DyeAddons.debug("Found Critter! Rarity: RARE, Sparkling: false, Loot share: false")
            updateDyeStats(CritterRarity.RARE)
            updateDyeProgress(CritterRarity.RARE)
            return
        }

        SPARKLING_PATTERN.matchEntire(event.formattedText.trim())?.let {
            val rarity = when(it.groups["color"]?.value) {
                "f" -> CritterRarity.COMMON
                "a" -> CritterRarity.UNCOMMON
                "9" -> CritterRarity.RARE
                "5" -> CritterRarity.EPIC
                "6" -> CritterRarity.LEGENDARY
                else -> return
            }
            val lootshare = it.groups["player"]?.value != mc.player?.name?.string
            DyeAddons.debug("Sparkling mob caught! Rarity: $rarity, Sparkling: true, Loot share: $lootshare", DebugCategories.DYE_PROGRESS_EVENT)
            updateDyeStats(rarity)
            updateDyeProgress(rarity, true)
            return
        }

        val match = CRITTER_PATTERN.matchAt(event.formattedText.trim(), 0) ?: return

        val rarity = when(match.groups["color"]?.value) {
            "f" -> CritterRarity.COMMON
            "a" -> CritterRarity.UNCOMMON
            "9" -> CritterRarity.RARE
            "5" -> CritterRarity.EPIC
            "6" -> CritterRarity.LEGENDARY
            else -> return
        }

        if (match.groups["sparkling"]?.value != null) return // We already count sparklings in the other message

        val lootShare = match.groups["lootshare"]?.value != null

        DyeAddons.debug("Found Critter! Rarity: $rarity, Sparkling: false, Loot share: $lootShare", DebugCategories.DYE_PROGRESS_EVENT)
        updateDyeStats(rarity)
        updateDyeProgress(rarity, false)
    }

    private fun updateDyeStats(rarity: CritterRarity) {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        when (rarity) {
            CritterRarity.COMMON -> stats.incrementStat(dye, "Common Safari Critters Hunted")
            CritterRarity.UNCOMMON -> stats.incrementStat(dye, "Uncommon Safari Critters Hunted")
            CritterRarity.RARE -> stats.incrementStat(dye, "Rare Safari Critters Hunted")
            CritterRarity.EPIC -> stats.incrementStat(dye, "Epic Safari Critters Hunted")
            CritterRarity.LEGENDARY -> stats.incrementStat(dye, "Legendary Safari Critters Hunted")
        }
    }

    private fun updateDyeProgress(rarity: CritterRarity, sparkling: Boolean = false) {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        val dropRate = 1.0 / rarity.dropChance *
                (if (sparkling) dye.getDropRate("Sparkling") else 1.0) *
                stats.getDyeMultiplier(dye)

        ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.progress += dropRate
        FakeDyeDrop.rollFakeDyeDrop(dye,
            rarity.dropChance / (if (sparkling) dye.getDropRate("Sparkling") else 1.0),
            dropRate,
            0f)
    }
}
