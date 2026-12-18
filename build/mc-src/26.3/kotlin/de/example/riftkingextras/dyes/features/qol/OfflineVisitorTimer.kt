package de.example.riftkingextras.dyes.features.qol

import de.example.riftkingextras.dyes.data.ColorCodes.RED
import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.ClientTickEvent
import de.example.riftkingextras.dyes.gui.overlay.AnnouncementOverlay
import de.example.riftkingextras.dyes.settings.categories.QOL
import de.example.riftkingextras.dyes.utils.ChatUtils
import de.example.riftkingextras.dyes.utils.SkyblockUtils
import de.example.riftkingextras.dyes.utils.TabListUtils
import net.minecraft.network.chat.Component
import net.minecraft.sounds.SoundEvents

object OfflineVisitorTimer {

    private var visitorTimer = -1
    private var pestTrapTimer = -1

    fun init() {
        EventBus.subscribe(ClientTickEvent::class, ::onTick)
    }

    private fun onTick(@Suppress("UNUSED_PARAMETER") event: ClientTickEvent) {
        if (SkyblockUtils.getWorldName() == "Garden") {
            val visitors = TabListUtils.getLineAfter("Visitors:")
                .removePrefix("(")
                .removeSuffix(")")
                .toIntOrNull() ?: 0

            visitorTimer = (QOL.offlineVisitorQueueLength - visitors) * QOL.offlineVisitorMinutes * 20 * 60 - 1
            pestTrapTimer = if (TabListUtils.getLineAfter("Full Traps:") != "#1, #2, #3") {
                QOL.pestTrapMinutes * 20 * 60 - 1
            } else -1
            return
        }

        if (visitorTimer == 0 && (SkyblockUtils.isInSkyblock() || QOL.offlineVisitorsOutsideSkyblock)) {
            AnnouncementOverlay.queueAnnouncement(
                Component.literal("${RED}Offline Visitors Ready"),
                60,
                SoundEvents.EXPERIENCE_ORB_PICKUP)
            ChatUtils.addLocalChatMessage("Offline visitors ready!", true)
            visitorTimer--
        }

        if (pestTrapTimer == 0 && (SkyblockUtils.isInSkyblock() || QOL.offlineVisitorsOutsideSkyblock)) {
            AnnouncementOverlay.queueAnnouncement(
                Component.literal("${RED}Pest Traps Ready"),
                60,
                SoundEvents.EXPERIENCE_ORB_PICKUP)
            ChatUtils.addLocalChatMessage("Pest Traps ready!", true)
            pestTrapTimer--
        }
        if (visitorTimer > 0) visitorTimer--
        if (pestTrapTimer > 0) pestTrapTimer--
    }
}
