package de.example.riftkingextras.dyes.settings

import de.example.riftkingextras.dyes.DyeAddons
import de.example.riftkingextras.dyes.data.ColorCodes.GRAY
import de.example.riftkingextras.dyes.settings.categories.Debug
import de.example.riftkingextras.dyes.settings.categories.Dyes
import de.example.riftkingextras.dyes.settings.categories.General
import de.example.riftkingextras.dyes.settings.categories.QOL
import de.example.riftkingextras.dyes.utils.extensions.openUriCompat
import com.teamresourceful.resourcefulconfig.api.types.options.TranslatableValue
import com.teamresourceful.resourcefulconfigkt.api.ConfigKt

object Settings : ConfigKt("${DyeAddons.MOD_ID}/config"){
    override val name: TranslatableValue
        get() = Literal("${DyeAddons.MOD_NAME} ${DyeAddons.rawVersion} by Anlg")

    override val description: TranslatableValue
        get() = Literal("A mod for hypixel skyblock that focuses on dye trackers and qol.")

    init {
        separator {
            title = "Welcome to ${DyeAddons.MOD_NAME}!"
            description = "${GRAY}Dye tracking and qol mod for Hypixel Skyblock."
        }

        button {
            title = "Modrinth"
            description = "Find official releases and changelogs here."
            text = "Open"
            onClick {
                openLink("https://modrinth.com/mod/dyeaddons/versions")
            }
        }

        button {
            title = "GitHub"
            description = "Find source code here."
            text = "Open"
            onClick {
                openLink("https://github.com/AlexanderMartens/DyeAddons")
            }
        }

        button {
            title = "Dye Discord"
            description = "Dye community discord with guides, extra dye info, and more! Check out #mod-support for support and #mod-suggestions to make a suggestion or suggest a guide."
            text = "Join Discord"
            onClick {
                openLink("https://discord.gg/9kNJZf8Edv")
            }
        }

        // Categories
        category(General)
        category(Dyes)
        category(QOL)
        category(Debug)
    }

    fun save() = DyeAddons.INSTANCE.settings.save()

    private fun openLink(url: String) {
        openUriCompat(url)
    }
}
