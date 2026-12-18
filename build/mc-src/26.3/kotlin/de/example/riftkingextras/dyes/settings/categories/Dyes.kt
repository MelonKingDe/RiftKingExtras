package de.example.riftkingextras.dyes.settings.categories

import de.example.riftkingextras.dyes.data.ModVersion
import de.example.riftkingextras.dyes.utils.SoundUtils
import com.teamresourceful.resourcefulconfigkt.api.CategoryKt

object Dyes : CategoryKt("Dyes") {

    var progressFormat by string("2%") {
        this.name = Translated("Progress format")
        this.description = Translated("First character is decimal places 0-9. Rest is added after your progress. If % is second character, then the progress will be multiplied by 100. For example \"2%\" = 102.25%, \"3x\" = 1.023x.")
        this.searchTerms = listOf(ModVersion.VERSION_0_4_0)
    }

    var dyeEtaToggle by boolean(false) {
        this.name = Translated("Toggle ETA in dye overlay")
        this.description = Translated("Shows the estimated time it will take to drop the dye in the overlay.")
        this.searchTerms = listOf(ModVersion.VERSION_0_4_3)
    }

    var dyeRotationStatsToggle by boolean(false) {
        this.name = Translated("Dye Rotation Stats")
        this.description = Translated("At the end of every skyblock year, see how much progress you gained for every dye that was multiplied.")
        this.searchTerms = listOf(ModVersion.VERSION_0_4_0)
    }

    var copyDyeToClipboard by boolean(false) {
        this.name = Translated("Copy dye drops to clipboard")
        this.description = Translated("Copies the WOW! or SUPER WOW! dye message to clipboard when you drop a dye. If you have a custom dye drop message, copies that instead.")
        this.searchTerms = listOf(ModVersion.VERSION_0_5_2)
    }

    var partyCommandToggle by boolean(false) {
        this.name = Translated("Party Commands")
        this.description = Translated("Enables party commands. Use !progress {dye} to get your total progress on a dye and how many you dropped, !dropped {dye} to get how many dyes you dropped, !since {dye} to get the progress since your last dye drop of that dye.")
        this.searchTerms = listOf(ModVersion.VERSION_0_5_2)
    }

    init {
        separator {
            this.title = "Custom Dye Message"
        }
    }

    var customDyeMessageToggle by boolean(false) {
        this.name = Translated("Toggle Custom Dye Message")
        this.description = Translated("Modifies the message when you get a dye. ")
        this.searchTerms = listOf(ModVersion.VERSION_0_2_0)
    }

    var customDyeMessage by strings("&d&lWOW! {player} &6found {an} {dye} Dye&6!") {
        this.name = Translated("Custom Dye Message")
        this.description = Translated("Use {player} for the player name (including rank), {dye} for the dye name, {dropped} for how many dropped, {progress} for total dye progress %, {since} for progress % since last dye drop, and {an} for proper a/an for the dye. Keeps player and dye colors.")
        this.searchTerms = listOf(ModVersion.VERSION_0_2_0)
    }

    var customLootshareDyeMessage by strings("&d&lSUPER WOW! {player} &6lootshared {an} {dye} Dye&6!") {
        this.name = Translated("Custom Lootshare Dye Message")
        this.description = Translated("Use {player} for the player name (including rank), {dye} for the dye name, {dropped} for how many dropped, {progress} for total dye progress %, {since} for progress % since last dye drop, and {an} for proper a/an for the dye. Keeps player and dye colors.")
        this.searchTerms = listOf(ModVersion.VERSION_0_5_2)
    }

    init {
        separator {
            this.title = "Dye Animation"
        }
    }

    var dyeAnimationToggle by boolean(false) {
        this.name = Translated("Toggle Dye Animation")
        this.description = Translated("Plays a custom dye animation when you get a dye.")
        this.searchTerms = listOf(ModVersion.VERSION_0_5_2)
    }

    init {
        separator {
            this.title = "Dye Jump Scare"
            this.description = "Randomly shows a fake dye message and plays the dye drop sound when you roll for a dye."
        }
    }

    var fakeDyeDropRate by double(0.0) {
        this.name = Translated("Dye Jump Scare")
        this.description = Translated("The relative rate of getting a dye jump scare. 10 = 10x more likely, 0.1 = 10x less likely than a real dye. Set to 0 to disable.")
        this.searchTerms = listOf(ModVersion.VERSION_0_3_0)
    }

    var fakeDyeAnimationToggle by boolean(false) {
        this.name = Translated("Toggle Dye Animation on Jump Scares")
        this.description = Translated("Plays the dye animation when you get a dye jump scare.")
        this.searchTerms = listOf(ModVersion.VERSION_0_5_2)
    }

    var addLegacyFakeDyes by boolean(false) {
        this.name = Translated("Add Legacy Dyes to Dye Jump Scares")
        this.description = Translated("Adds dye jump scares to old emerald and mango dye.")
        this.searchTerms = listOf(ModVersion.VERSION_0_5_0)
    }

    var fakeDyeLegacyDropRate by boolean(false) {
        this.name = Translated("Use legacy drop rates for fake dyes")
        this.description = Translated("Replaces drop rates with pre mf rework drop rates for dye jump scares.")
        this.searchTerms = listOf(ModVersion.VERSION_0_5_0)
    }

    var jumpScareOnWitnessDye by boolean(false) {
        this.name = Translated("Play Dye Sound on Witnessed Dyes")
        this.description = Translated("Plays the dye drop sound when another person in your lobby drops a dye.")
        this.searchTerms = listOf(ModVersion.VERSION_0_4_3)
    }

    init {
        separator {
            this.title = "Time since last dye drop message"
        }
    }

    var timeSinceLastDyeDrop by boolean(false) {
        this.name = Translated("Show time since last dye")
        this.description = Translated("Shows a chat message of how long since your last dye when you get one.")
        this.searchTerms = listOf(ModVersion.VERSION_0_4_0)
    }

    var timeSinceLastDyeWithShop by boolean(false) {
        this.name = Translated("Include shop dyes since last")
        this.description = Translated("Takes into consideration of purchased dyes.")
        this.searchTerms = listOf(ModVersion.VERSION_0_4_0)
    }

    var timeSinceLastUnique by boolean(false) {
        this.name = Translated("Show time since last unique")
        this.description = Translated("Shows a chat message of how long since your last unique dye.")
        this.searchTerms = listOf(ModVersion.VERSION_0_4_0)
    }

    var timeSinceSameDye by boolean(false) {
        this.name = Translated("Show time since last same dye")
        this.description = Translated("Shows a chat message of how long since your last dye of the same type.")
        this.searchTerms = listOf(ModVersion.VERSION_0_4_0)
    }

    init {
        separator {
            this.title = "Vincent Menu Render"
        }
    }

    var highlightObtainedDyes by boolean(false) {
        this.name = Translated("Highlight obtained dyes in dye menu")
        this.description = Translated("Highlights the dyes you obtained in green in the dye menu from /dyes.")
        this.searchTerms = listOf(ModVersion.VERSION_0_5_1)
    }

    var highlightGemDyes by boolean(false) {
        this.name = Translated("Highlight dyes obtained from gems")
        this.description = Translated("Highlights the dyes obtained from gems (firesale and taylor) in red in the dye menu from /dyes.")
        this.searchTerms = listOf(ModVersion.VERSION_0_5_1)
    }

    var dyeMenuItemStack by boolean(false) {
        this.name = Translated("Number of dyes obtained as item stack")
        this.description = Translated("Draws the number of dyes you obtained as the item stack in the dye menu from /dyes.")
        this.searchTerms = listOf(ModVersion.VERSION_0_5_1)
    }

    init {
        separator {
            this.title = "Custom Dye Sound"
        }
    }

    var customDyeSound by string("") {
        this.name = Translated("Custom Dye Sound")
        this.description = Translated("Plays a custom sound when getting a dye. Put the name of the .ogg file in your config/dyeaddons/sounds folder here.")
        this.searchTerms = listOf(ModVersion.VERSION_0_4_0)
    }

    val customDyeSoundOnBoughtDyes by boolean(false) {
        this.name = Translated("Also play for purchased dyes")
        this.description = Translated("Plays the custom dye sound for purchased dyes (pure white/black, chocolate, bingo blue, dark purple)")
        this.searchTerms = listOf(ModVersion.VERSION_0_4_0)
    }

    init {
        button {
            title = "Test Custom Dye Sound"
            description = "Plays the custom dye sound to test if it works."
            text = "Play"

            onClick {
                SoundUtils.playCustomUserSound(customDyeSound)
            }
        }
    }

    init {
        separator {
            this.title = "Medal Integration"
            this.description = "Saves Medal clips on dye drops. Requires Medal to be running locally. Make sure you have auto clipping enabled in medal for minecraft."
        }
    }

    var medalClipToggle by boolean(false) {
        this.name = Translated("Enable Medal Clips")
        this.description = Translated("Saves medal clips on some events.")
        this.searchTerms = listOf(ModVersion.VERSION_0_4_0)
    }

    var medalClipDyes by boolean(false) {
        this.name = Translated("Clip Dye Drops")
        this.description = Translated("Saves a medal clip when you drop a dye.")
        this.searchTerms = listOf(ModVersion.VERSION_0_4_0)
    }

    var medalClipPurchaseDyes by boolean(false) {
        this.name = Translated("Clip Purchased Dyes")
        this.description = Translated("Saves medal clips for purchased dyes (Chocolate, Pure White/Black, Bingo Blue).")
        this.searchTerms = listOf(ModVersion.VERSION_0_4_0)
    }

    var medalClipDurationSeconds by int(30) {
        this.range = 1..120
        this.slider = true
        this.name = Translated("Clip Duration (seconds)")
        this.description = Translated("How long Medal clips should be.")
        this.searchTerms = listOf(ModVersion.VERSION_0_4_0)
    }

    var medalCaptureDelayMs by int (10000) {
        this.range = 0..60000
        this.slider = true
        this.name = Translated("Capture Delay (ms)")
        this.description = Translated("Delay before Medal captures clips")
        this.searchTerms = listOf(ModVersion.VERSION_0_4_0)
    }
}
