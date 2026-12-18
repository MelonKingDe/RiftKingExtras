package de.example.riftkingextras.dyes.features.dye

import de.example.riftkingextras.dyes.DyeAddons
import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.ChatModifyEvent
import de.example.riftkingextras.dyes.settings.categories.DebugCategories
import de.example.riftkingextras.dyes.settings.categories.Dyes
import de.example.riftkingextras.dyes.utils.ChatUtils
import de.example.riftkingextras.dyes.utils.ChatUtils.removeFormatting
import de.example.riftkingextras.dyes.utils.SkyblockUtils
import de.example.riftkingextras.dyes.utils.StringUtils
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component

object CustomDyeMessage {

    private val DYE_PATTERN = Regex("""§d§lWOW! (?<player>(?:§.\[[^]]+]\s)?(?<name>[A-Za-z0-9_]+))§f §6found (?<an>an?) (?<dye>§.[A-Za-z ]+) Dye(?: §8#[\d,]+)?§6!""")
    private val LOOTSHARE_DYE_PATTERN = Regex("""§d§lSUPER WOW! (?<player>(?:§.\[[^]]+]\s)?(?<name>[A-Za-z0-9_]+))§f §6lootshared (?<an>an?) (?<dye>§.[A-Za-z ]+) Dye(?: §8#[\d,]+)?§6!""")

    fun init() {
        EventBus.subscribe(ChatModifyEvent::class, ::onModifyChat)
    }

    private fun onModifyChat(event: ChatModifyEvent) {
        if (!Dyes.customDyeMessageToggle || !SkyblockUtils.isInSkyblock()) return
        val match = DYE_PATTERN.matchEntire(event.formattedText.trim()) ?: LOOTSHARE_DYE_PATTERN.matchEntire(event.formattedText.trim()) ?: return
        val isLootshare = LOOTSHARE_DYE_PATTERN.matchEntire(event.formattedText.trim()) != null

        val player = match.groups["player"]?.value ?: return
        val name = match.groups["name"]?.value ?: return
        if (name != Minecraft.getInstance().player?.name?.string) return
        val dyeName = match.groups["dye"]?.value ?: return
        val an = match.groups["an"]?.value ?: return

        val dye = Dye.fromValue(dyeName.removeFormatting())
        if (dye == null) {
            DyeAddons.debug("Could not parse dye: ${dyeName.removeFormatting()}", DebugCategories.DYE_EVENT)
            return
        }

        val dyeData = ProfileStorage.lastPlayedProfile()?.dyeData[dye]
        val dropped = dyeData?.dropped ?: 0
        val progress = dyeData?.progress ?: 0.0

        val dyeProgresses = dyeData?.dyesDropped?.map { it.progress }?.sortedDescending()
        val sinceLast = (dyeProgresses?.getOrNull(0) ?: 0.0) - (dyeProgresses?.getOrNull(1) ?: 0.0)

        val customDyeMessage = (if (isLootshare) Dyes.customLootshareDyeMessage.joinToString("\n").trim()
        else Dyes.customDyeMessage.joinToString("\n").trim())
            .replace("{player}", player)
            .replace("{dye}", dyeName)
            .replace("{dropped}", dropped.toString())
            .replace("{progress}",  StringUtils.formatProgress(progress))
            .replace("{since}", StringUtils.formatProgress(sinceLast))
            .replace("{an}", an)
            .replace("&", "§")

        if (Dyes.copyDyeToClipboard) {
            ChatUtils.copyToClipboard(customDyeMessage)
            ChatUtils.addLocalChatMessage("Copied dye message to clipboard!", true)
        }
        event.modifiedMessage = Component.literal(customDyeMessage)
    }
}
