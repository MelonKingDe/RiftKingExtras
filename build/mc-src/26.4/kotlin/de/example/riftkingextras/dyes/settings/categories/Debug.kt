package de.example.riftkingextras.dyes.settings.categories

import de.example.riftkingextras.dyes.config.ConfigManager
import de.example.riftkingextras.dyes.data.ColorCodes.*
import de.example.riftkingextras.dyes.utils.extensions.openPathCompat
import com.teamresourceful.resourcefulconfigkt.api.CategoryKt

enum class DebugCategories(val displayName : String) {
    ALL("${WHITE}All"),
    OTHER("${GRAY}Other"),
    ERROR("${RED}Error"),
    FILESYSTEM("${DARK_AQUA}File System"),
    DYE_EVENT("${GOLD}Dye Event"),
    DYE_PROGRESS_EVENT("${AQUA}Dye Progress Event"),
    MENU_EVENT("${GREEN}Menu Event"),
    KILL_EVENT("${DARK_RED}Kill Event"),
}

object Debug : CategoryKt("Debug") {

    var debugMessages by select(DebugCategories.ERROR) {
        this.name = Translated("Select debug messages to see in chat")
        this.description = Translated("All will select every debug message, Other will select messages without a category")
    }

    var debugMessagesInChat by boolean(false) {
        this.name = Translated("Also show debug messages in chat")
        this.description = Translated("Debug messages will play in chat if enabled.")
    }

    var alwaysHypixelMain by boolean(false) {
        this.name = Translated("Always on Hypixel Main")
        this.description = Translated("Makes mod think you are always on the main hypixel server")
    }

    var alwaysOnSkyblock by boolean(false) {
        this.name = Translated("Always on Skyblock")
        this.description = Translated("Makes mod think you are always on skyblock")
    }

    init {
        button {
            title = "Open backups folder"
            description = "Opens the folder where data backups are stored on game close."
            text = "Open"
            onClick {
                val dir = ConfigManager.backupDir
                if (!dir.exists()) dir.mkdirs()
                openPathCompat(dir.toPath())
            }
        }
    }
}
