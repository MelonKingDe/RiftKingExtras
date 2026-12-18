package de.example.riftkingextras.dyes.events.dyes

import de.example.riftkingextras.dyes.config.DyeMultiplier
import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.BlockBreakEvent
import de.example.riftkingextras.dyes.features.dye.FakeDyeDrop
import de.example.riftkingextras.dyes.utils.SkyblockUtils
import net.minecraft.core.BlockPos
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.IntegerProperty

// Vincent handled in CopperTracker
object WildStrawberryTracker {

    private val dye = Dye.WILD_STRAWBERRY

    private var lastLocation: BlockPos? = null

    fun init() {
        EventBus.subscribe(BlockBreakEvent::class, ::onBlockBreak)
    }

    private fun onBlockBreak(event: BlockBreakEvent) {
        if (!SkyblockUtils.hypixelMain ||
            !SkyblockUtils.isInSkyblock() ||
            SkyblockUtils.getWorldName() != "Garden") return

        val cropBlocks = listOf(
            Blocks.WHEAT,
            Blocks.CARROTS,
            Blocks.POTATOES,
            Blocks.CARVED_PUMPKIN,
            Blocks.SUGAR_CANE,
            Blocks.MELON,
            Blocks.CACTUS,
            Blocks.COCOA,
            Blocks.RED_MUSHROOM,
            Blocks.BROWN_MUSHROOM,
            Blocks.NETHER_WART,
            Blocks.ROSE_BUSH,
            Blocks.SUNFLOWER
        )
        if (event.state.block !in cropBlocks) return
        if (event.state.block !in listOf(Blocks.CACTUS, Blocks.SUGAR_CANE) && event.state.isBabyCrop()) return

        if (lastLocation == event.pos) return

        lastLocation = event.pos
        updateDyeStats()
        updateDyeProgress()
        //DyeAddons.debug("Tracked crop ${event.state.block} broken", DebugCategories.DYE_PROGRESS_EVENT)
    }

    private fun updateDyeStats() {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        stats.incrementStat(dye, "Crop Blocks Broken")
    }

    private fun updateDyeProgress() {
        val stats = ProfileStorage.lastPlayedProfile() ?: return

        val dropRate = 1.0 / dye.getDropRate("Crop") * stats.getDyeMultiplier(dye)

        ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.progress += dropRate
        FakeDyeDrop.rollFakeDyeDrop(dye,
            dye.getDropRate("Crop"),
            dropRate,
            stats.getMagicFind(dye, DyeMultiplier.OVERBLOOM))
    }

    fun BlockState.isBabyCrop(): Boolean {
        val property = (block.stateDefinition.properties.find { it.name == "age" } as? IntegerProperty) ?: return false
        return getValue(property) == 0
    }

}
