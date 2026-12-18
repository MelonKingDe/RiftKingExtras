package de.example.riftkingextras.dyes.settings.categories

import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.config.Alignment
import de.example.riftkingextras.dyes.config.ConfigManager
import de.example.riftkingextras.dyes.config.OverlayConfig
import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.ModVersion
import de.example.riftkingextras.dyes.gui.DyesScreen
import de.example.riftkingextras.dyes.gui.overlay.MoveOverlaysScreen
import de.example.riftkingextras.dyes.gui.overlay.Overlay
import de.example.riftkingextras.dyes.utils.SoundUtils
import de.example.riftkingextras.dyes.utils.extensions.openPathCompat
import de.example.riftkingextras.dyes.utils.extensions.openScreen
import com.teamresourceful.resourcefulconfigkt.api.CategoryKt
import com.teamresourceful.resourcefulconfigkt.api.ObservableEntry

object General : CategoryKt("General") {

    init {
        button {
            title = "Open dye compendium"
            description = "Opens the /dyeaddons compendium menu"
            text = "Open"
            onClick {
                mc.openScreen(DyesScreen())
            }
        }

        button {
            title = "Move overlays"
            description = "Opens the screen to move overlays"
            text = "Open"
            onClick {
                mc.openScreen(MoveOverlaysScreen())
            }
        }

        button {
            title = "Reset Overlays"
            description = "Resets the position and scale of all overlays"
            text = "Reset"
            onClick {
                Overlay.resetOverlays()
            }
        }

        button {
            title = "Open Custom Sound Directory"
            description = "Opens the folder to put custom sounds in. Do /dyeaddons reloadsounds after putting your sound in."
            text = "Open"
            onClick {
                val dir = SoundUtils.configSoundDirectory.toFile()
                if (!dir.exists()) dir.mkdirs()
                openPathCompat(dir.toPath())
            }
        }
    }

    var rotationOverlayToggle by ObservableEntry(
        boolean(ConfigManager.data.config.overlays["Rotation"]?.toggled ?: false) {
            this.name = Translated("Toggle rotation overlay")
            this.description = Translated("Adds/removes the rotation overlay to your screen")
        }
    ) { _, new ->
        val overlay = ConfigManager.data.config.overlays.getOrPut("Rotation") {
            OverlayConfig(0, 0, 1f, true)
        }

        overlay.toggled = new
        Overlay.refreshOverlays()
    }

    var soundMode by boolean(true) {
        this.name = Translated("Enable sounds")
        this.description = Translated("Enables sounds played by this mod")
        this.searchTerms = listOf(ModVersion.VERSION_0_4_0)
    }

    var announcementToggle by ObservableEntry(
        boolean(ConfigManager.data.config.overlays["Text:Announcement"]?.toggled ?: true) {
            this.name = Translated("Enable Announcements")
            this.description = Translated("Plays announcements messages and sounds")
            this.searchTerms = listOf(ModVersion.VERSION_0_2_1)
        }
    ) { _, new ->
        val overlay = ConfigManager.data.config.overlays.getOrPut("Text:Announcement") {
            OverlayConfig(480, 100, 1f, true, Alignment.CENTER)
        }

        overlay.toggled = new
        Overlay.refreshOverlays()
    }

    var dynamicMagicFind by boolean(false) {
        this.name = Translated("Enable Dynamic Magic Find")
        this.description = Translated("Uses chat to update your magic find for trackers. Resets when changing lobbies. Defaults to magic find in stats if no magic find found.")
        this.searchTerms = listOf(ModVersion.VERSION_0_5_0)
    }

    var dynamicOverbloom by boolean(false) {
        this.name = Translated("Enable Dynamic Overbloom")
        this.description = Translated("Uses chat to update your overbloom for trackers. Defaults to overbloom in stats if no overbloom found.")
        this.searchTerms = listOf(ModVersion.VERSION_0_5_0)
    }

    var paintPalette by ObservableEntry(
        boolean(ProfileStorage.lastPlayedProfile()?.dyeModifiers["Paint Palette"] == 1) {
            this.name = Translated("Set Refractive Paint Palette")
            this.description = Translated("Enable this if you have consumed the Refracted Paint Palette.")
            this.searchTerms = listOf(ModVersion.VERSION_0_4_3)
        }
    ) { _, new ->
        if (new) {
            ProfileStorage.lastPlayedProfile()?.dyeModifiers["Paint Palette"] = 1
        } else {
            ProfileStorage.lastPlayedProfile()?.dyeModifiers["Paint Palette"] = 0
        }
    }
}
