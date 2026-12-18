package de.example.riftkingextras.dyes.events.dyes

import de.example.riftkingextras.dyes.DyeAddons
import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.CalcValue
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.InventoryOpenEvent
import de.example.riftkingextras.dyes.settings.categories.DebugCategories
import de.example.riftkingextras.dyes.utils.ChatUtils.getFormattedString
import de.example.riftkingextras.dyes.utils.ChatUtils.removeFormatting
import de.example.riftkingextras.dyes.utils.SkyblockUtils

object ChocolateTracker {

    private val dye = Dye.CHOCOLATE

    private val CHOCOLATE_PATTERN = Regex("""(\d[\d,]*) Chocolate""")

    fun init() {
        EventBus.subscribe(InventoryOpenEvent::class, ::onInventoryOpen)
    }

    private fun onInventoryOpen(event: InventoryOpenEvent) {
        if (!SkyblockUtils.hypixelMain || !SkyblockUtils.isInSkyblock()) return

        val title = event.inventoryName

        if (!title.contains("Chocolate Factory")) return

        event.slots.filter {
                it.item.hoverName.string.contains("Chocolate")
        }.forEach { slot ->

            val hoverName = slot.item.hoverName

            val match = CHOCOLATE_PATTERN.find(hoverName.getFormattedString().removeFormatting())?.groupValues?.get(1)
            val chocolate = match?.replace(",","")?.toLongOrNull() ?: return@forEach

            updateDyeStats(chocolate)
            updateDyeProgress(chocolate)
            DyeAddons.debug("Tracked $chocolate chocolate", DebugCategories.MENU_EVENT)
        }

    }

    private fun updateDyeStats(chocolate : Long) {
        val stats = ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.statistics ?: return
        stats["Chocolate"] = CalcValue.LongVal(chocolate)
    }

    private fun updateDyeProgress(chocolate : Long) {
        ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.progress = chocolate / 40_000_000_000.0 +
                (ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.dropped ?: 0)
    }


}
