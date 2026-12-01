package de.example.riftkingextras.dyes.utils

import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.data.ColorCodes.*
import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.ClientTickEvent
import de.example.riftkingextras.dyes.events.models.WorldChangedEvent
import de.example.riftkingextras.dyes.settings.categories.DebugCategories
import de.example.riftkingextras.dyes.utils.extensions.chatComponent
import com.mojang.blaze3d.platform.ClipboardManager
import com.mojang.blaze3d.platform.Window
import net.minecraft.ChatFormatting
import net.minecraft.client.gui.components.ChatComponent
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.Style
import net.minecraft.network.chat.TextColor
import java.util.*

object ChatUtils {

    val MOD_PREFIX = "${GRAY}[${RED}DyeAddons${GRAY}]"
    val DEBUG_PREFIX = "${GRAY}[${RED}DyeAddons Debug${GRAY}]"

    private val partyMessageQueue = ArrayDeque<String>()
    private var lastSendTime: Long? = null
    private const val MESSAGE_COOLDOWN_MS = 250L

    fun init() {
        EventBus.subscribe(ClientTickEvent::class, ::onClientTick)
        EventBus.subscribe(WorldChangedEvent::class, ::onWorldChanged)
    }

    private fun onClientTick(@Suppress("UNUSED_PARAMETER") event: ClientTickEvent) {
        processQueue()
    }

    private fun onWorldChanged(@Suppress("UNUSED_PARAMETER") event: WorldChangedEvent) {
        partyMessageQueue.clear()
    }

    private fun processQueue() {
        if (!SkyblockUtils.onHypixel) return

        val next = partyMessageQueue.firstOrNull() ?: return
        val now = System.currentTimeMillis()

        if (lastSendTime == null || now - (lastSendTime ?: 0L) >= MESSAGE_COOLDOWN_MS) {
            partyMessageQueue.removeFirst()
            lastSendTime = now
            sendPartyMessageImmediate(next)
        }
    }

    /**
     * Sends a message to the client that only the client can see
     * @param message The message to send.
     */
    fun addLocalChatMessage(message: String, withPrefix: Boolean = false) {
        if (message.isEmpty()) return
        val formattedMessage = if (withPrefix) "${MOD_PREFIX} ${RESET}${message}" else message
        mc.execute {
            mc.chatComponent.addClientSystemMessage(Component.literal(formattedMessage))
        }
    }

    /**
     * Sends a message to the client that only the client can see
     * @param message The message to send.
     */
    fun addLocalChatMessage(message: Component, withPrefix: Boolean = false) {
        if (message.string.isEmpty()) return
        val formattedMessage = if (withPrefix) Component.literal("$MOD_PREFIX $RESET").append(message) else message
        mc.execute {
            mc.chatComponent.addClientSystemMessage(formattedMessage)
        }
    }

    /**
     * Sends a chat message to the client if they are in debug mode
     */
    fun addDebugChatMessage(message: String, category: DebugCategories = DebugCategories.OTHER) {
        if (message.isEmpty()) return
        val formattedMessage = "${DEBUG_PREFIX} ${GRAY}(${category.displayName}${GRAY}) ${RESET}${message}"
        mc.execute {
            mc.chatComponent.addClientSystemMessage(Component.literal(formattedMessage))
        }
    }

    /**
     * Removes all formatting from a string
     */
    fun String.removeFormatting(): String {
        if (this.isEmpty()) return ""
        return this.replace(Regex("§."), "")
    }

    /**
     * Get a string with color and formatting codes.
     * Credits to SkyblockOverhaul
     */
    fun Component.getFormattedString(): String {
        val builder = StringBuilder()

        this.visit(
            { style, str ->
                builder.append(style.getFormatting())
                builder.append(str)
                Optional.empty<Any>()
            },
            Style.EMPTY
        )
        return builder.toString()
    }

    /**
     * Get color and formatting codes for the Style, e.g. §b§l
     */
    private fun Style.getFormatting() = buildString {
        val color = this@getFormatting.color
        if (color != null) getColorCode(color)?.let { append(it) }

        val formatting = when {
            this@getFormatting.isBold -> "§l"
            this@getFormatting.isItalic -> "§o"
            this@getFormatting.isUnderlined -> "§n"
            this@getFormatting.isStrikethrough -> "§m"
            this@getFormatting.isObfuscated -> "§k"
            else -> ""
        }
        append(formatting)
    }

    private fun getColorCode(color: TextColor): String? = colorToChar[color]?.toString()

    private val colorToChar: Map<TextColor, ChatFormatting> = ChatFormatting.entries.mapNotNull { format ->
        TextColor.fromLegacyFormat(format)?.let { it to format }
    }.toMap()

    /**
     * Creates a chat break line that spans the full width of the chat.
     * Credits: Feesh
     */
    fun getChatBreak(character: String = "-"): String {
        if (character.isNullOrEmpty()) return ""

        val textRenderer = mc.font

        val chatWidth = ChatComponent.getWidth(mc.options.chatWidth().get())

        val characterWidth = textRenderer.width(Component.literal(character))
        val characterCount = if (characterWidth > 0) (chatWidth / characterWidth).coerceAtLeast(1).coerceAtMost(200) else 50

        return character.repeat(characterCount)
    }

    /**
     * Sends a chat message in the party channel. Messages are sent with 250 ms cooldown.
     */
    fun sendPartyMessage(message: String) {
        if (!SkyblockUtils.onHypixel || message.isEmpty()) return
        lastSendTime = System.currentTimeMillis()
        partyMessageQueue.add(message.removeFormatting())
    }

    private fun sendPartyMessageImmediate(message: String) {
        mc.player?.connection?.sendCommand("pchat $message")
    }

    /**
     * Copies the string to the clipboard
     */
    fun copyToClipboard(message: String) {
        ClipboardManager().setClipboard(mc.window, message.removeFormatting())

    }

}