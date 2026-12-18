package de.example.riftkingextras.dyes.config

import de.example.riftkingextras.dyes.gui.overlay.Overlay
import de.example.riftkingextras.dyes.gui.widgets.ProgressType

data class UserConfigData(
    var currentDyeRotation : DyeRotation? = null,
    var overlays : MutableMap<String, OverlayConfig> = mutableMapOf(),
    var compendiumSort: String = "A-Z",
    var compendiumObtainedFilter: String = "Show All",
    var compendiumSecondaryFilter: String = "Show All",
    var progressType: ProgressType = ProgressType.TOTAL,
    var atLeastXDyesProgressType: Int = 1,
    var meterProgressBar : Boolean = false,
    var cachedSbYear : Int = 0,
    var lastVersion : String = "",
) {
    fun toggleOverlay(name: String) {
        val overlay = ConfigManager.data.config.overlays.getOrPut(name) {
            OverlayConfig(0, 0, 1f, false, Alignment.LEFT)
        }
        overlay.toggled = !overlay.toggled
        Overlay.refreshOverlays()
    }
}

data class OverlayConfig(
    var x : Int,
    var y : Int,
    var scale : Float,
    var toggled : Boolean = false,
    var alignment : Alignment = Alignment.LEFT,
)

enum class Alignment {
    LEFT,
    CENTER,
    RIGHT,
}
