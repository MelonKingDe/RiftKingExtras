package de.example.riftkingextras.dyes.gui.overlay

import de.example.riftkingextras.dyes.config.Alignment
import de.example.riftkingextras.dyes.config.ConfigManager
import de.example.riftkingextras.dyes.config.OverlayConfig
import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.ClientTickEvent
import de.example.riftkingextras.dyes.settings.categories.General
import de.example.riftkingextras.dyes.utils.SoundUtils
import net.minecraft.network.chat.Component
import net.minecraft.sounds.SoundEvent
import java.util.*

object AnnouncementOverlay: TextOverlayProvider {

    data class AnnouncementMessage(
        val message: Component,
        val duration: Int
    )

    override var textOverlayData: TextOverlayData = TextOverlayData()
    override val defaultWidth: Int = 300
    override val defaultHeight: Int = 40
    override val textScale: Float = 2f

    private val messageQueue: Queue<AnnouncementMessage> = LinkedList()

    private var currentMessage: Component? = null
    private var currentDuration: Int = 0

    fun init() {
        OverlayRegistry.textProviders["Announcement"] = this
        EventBus.subscribe(ClientTickEvent::class, ::onTick)

        ConfigManager.data.config.overlays.getOrPut("Text:Announcement") {
            OverlayConfig(400, 300, 1f, true, Alignment.CENTER)
        }
    }

    private fun onTick(@Suppress("UNUSED_PARAMETER") event: ClientTickEvent) {
        textOverlayData.title = currentMessage

        if (currentDuration > 0) currentDuration--

        if (currentDuration == 0) {
            currentMessage = null
        }

        if (currentDuration != 0 || messageQueue.isEmpty()) return

        val nextAnnouncement = messageQueue.poll()
        currentMessage = nextAnnouncement.message
        currentDuration = nextAnnouncement.duration

    }

    /**
     * Adds a message to the announcement queue.
     * @param message The text of the announcement
     * @param duration How many ticks the announcement lasts
     * @param sound Optional sound to be played when receiving the announcement, null is no sound
     */
    fun queueAnnouncement(message: Component, duration: Int, sound: SoundEvent? = null) {
        if (!General.announcementToggle) return
        messageQueue.offer(AnnouncementMessage(message, duration))
        sound?.let {
            SoundUtils.playSound(it)
        }
    }
}
