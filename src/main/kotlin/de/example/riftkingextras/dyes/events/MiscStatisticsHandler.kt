package de.example.riftkingextras.dyes.events

import de.example.riftkingextras.dyes.DyeAddons
import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.config.VisitorData
import de.example.riftkingextras.dyes.data.CalcValue
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.events.models.ChatEvent
import de.example.riftkingextras.dyes.events.models.InventoryOpenEvent
import de.example.riftkingextras.dyes.settings.categories.DebugCategories
import de.example.riftkingextras.dyes.settings.categories.General
import de.example.riftkingextras.dyes.utils.InventoryUtils
import de.example.riftkingextras.dyes.utils.InventoryUtils.findMatchInLore
import de.example.riftkingextras.dyes.utils.SkyblockUtils
import net.minecraft.network.chat.Component

// Grabs statistics for things not in api (visitors, bingo points, commissions, etc.)
object MiscStatisticsHandler {

    private val COMMISSION_PATTERN = Regex("""(\d[\d,]*)/[\d,]+""")

    private val PAINT_PALETTE_PATTERN = Regex("""You mix the 7 colors present on the palette into each other and behold the result\. A new color, never seen before and never to be seen again, forms a brief second before being washed away\. You feel a little bit more creative\.""")

    private val BINGO_POINTS_PATTERN = Regex("""Bingo Points:.*?(\d[\d,]*)""")

    var commissionsCompleted: Int? = null
        private set

    fun init() {
        EventBus.subscribe(InventoryOpenEvent::class, ::onInventoryOpen)
        EventBus.subscribe(ChatEvent::class, ::onChat)
    }

    private fun onInventoryOpen(event: InventoryOpenEvent) {
        if (!SkyblockUtils.hypixelMain ||
            !SkyblockUtils.isInSkyblock()) return
        val title = event.inventoryName

        when {
            title.contains("Commission Milestones") -> getCommissions(event)
            title.contains("Accessory Bag") -> {
                getTalismans(event)
            }
            title.contains("Visitor's Logbook") -> getVisitors(event)
            title.contains("Bingo - ") -> getBingoPoints(event)
        }
    }

    private fun onChat(event: ChatEvent) {
        if (!SkyblockUtils.hypixelMain ||
            !SkyblockUtils.isInSkyblock()) return

        if (PAINT_PALETTE_PATTERN.matches(event.unformattedText.trim())) {
            ProfileStorage.lastPlayedProfile()?.dyeModifiers?.put("Paint Palette", 1)
            General.paintPalette = true
        }
    }

    private fun getCommissions(event : InventoryOpenEvent) {

        event.slots.filter {
            it.item.hoverName.contains(Component.literal("Milestone I Rewards"))
        }.forEach { slot ->

            val commissions = slot.item.findMatchInLore(COMMISSION_PATTERN)?.groupValues?.get(1)
                ?.replace(",","")
                ?.toIntOrNull() ?: return@forEach

            commissionsCompleted = commissions
            DyeAddons.debug("Grabbed commissions", DebugCategories.MENU_EVENT)
        }
    }

    private fun getTalismans(event : InventoryOpenEvent) {
        if (event.slots.any {
            it.item.hoverName.contains(Component.literal("Bucket of Dye"))
            }) {
            ProfileStorage.lastPlayedProfile()?.dyeModifiers["Bucket of Dye"] = 1
            DyeAddons.debug("Grabbed Bucket of Dye", DebugCategories.MENU_EVENT)
        }
    }

    private fun getVisitors(event : InventoryOpenEvent) {
        val notVisitors = listOf(" ", "Logbook", "Unlocked", "Sort", "Close", "Rarity", "Visited", "Offers Accepted", "Next Page", "Previous Page")

        val visitorList = mutableListOf<VisitorData>()

        event.slots.filter {
            it.item.hoverName.string !in notVisitors
        }.forEach { slot ->
            val visitor = InventoryUtils.parseVisitorItem(slot.item) ?: return@forEach
            visitorList.add(visitor)
        }

        val currentVisitorList = ProfileStorage.lastPlayedProfile()?.visitorData
        val visitorMap = visitorList.associateBy { it.name }

        val updatedList =
            currentVisitorList?.map { current -> visitorMap[current.name] ?: current }
                ?.plus(visitorList.filter { new -> currentVisitorList.none { it.name == new.name } })

        updatedList?.let { ProfileStorage.lastPlayedProfile()?.visitorData = updatedList }
        DyeAddons.debug("Grabbed data for ${visitorList.size} visitors", DebugCategories.MENU_EVENT)
    }

    private fun getBingoPoints(event : InventoryOpenEvent) {
        event.slots.filter {
                it.item.hoverName.string == "Bingo Shop"
        }.forEach { slot ->

            val bingoPoints = slot.item.findMatchInLore(BINGO_POINTS_PATTERN)?.groupValues?.get(1)
                ?.replace(",","")
                ?.toIntOrNull() ?: return@forEach

            ProfileStorage.lastPlayedProfile()?.dyeData[Dye.BINGO_BLUE]?.statistics["Bingo Points"] = CalcValue.IntVal(bingoPoints)
            ProfileStorage.lastPlayedProfile()?.dyeData[Dye.BINGO_BLUE]?.progress = bingoPoints / 500.0 +
                    (ProfileStorage.lastPlayedProfile()?.dyeData[Dye.BINGO_BLUE]?.dropped ?: 0)
            DyeAddons.debug("Grabbed Bingo Points: $bingoPoints", DebugCategories.MENU_EVENT)
        }
    }
}