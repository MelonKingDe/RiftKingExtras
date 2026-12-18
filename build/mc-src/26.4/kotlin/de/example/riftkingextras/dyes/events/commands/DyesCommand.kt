package de.example.riftkingextras.dyes.events.commands

/*import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.ChatEvent
import de.example.riftkingextras.dyes.events.models.ChatModifyEvent
import de.example.riftkingextras.dyes.utils.ChatUtils.removeFormatting
import de.example.riftkingextras.dyes.data.Sounds
import de.example.riftkingextras.dyes.features.dye.DyeAnimation*/
import de.example.riftkingextras.dyes.DyeAddons
import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.config.ConfigManager
import de.example.riftkingextras.dyes.data.ColorCodes.*
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.features.dye.MedalIntegration
import de.example.riftkingextras.dyes.features.qol.QuickStart
import de.example.riftkingextras.dyes.gui.DyesScreen
import de.example.riftkingextras.dyes.gui.overlay.MoveOverlaysScreen
import de.example.riftkingextras.dyes.gui.overlay.Overlay
import de.example.riftkingextras.dyes.settings.categories.General
import de.example.riftkingextras.dyes.utils.ChatUtils
import de.example.riftkingextras.dyes.utils.SoundUtils
import de.example.riftkingextras.dyes.utils.extensions.openScreen
import com.mojang.brigadier.arguments.FloatArgumentType
import com.mojang.brigadier.arguments.StringArgumentType
import com.teamresourceful.resourcefulconfig.api.client.ResourcefulConfigScreen
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback
import net.fabricmc.fabric.api.client.command.v2.ClientCommands
import net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal
import net.minecraft.network.chat.ClickEvent
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.HoverEvent

object DyesCommand {

    fun init() {
        ClientCommandRegistrationCallback.EVENT.register { dispatcher, _ ->
            dispatcher.register(literal("dyeaddons")
                    .executes {
                        mc.execute { mc.openScreen(DyesScreen()) }
                        1
                    }
                .then(literal("compendium")
                    .executes {
                        mc.execute { mc.openScreen(DyesScreen()) }
                        1
                    }
                )
                .then(literal("config")
                    .executes {
                        mc.execute { mc.openScreen(ResourcefulConfigScreen.getFactory("dyeaddons").apply(null)) }
                        1
                    }
                    .then(ClientCommands.argument("query", StringArgumentType.greedyString())
                        .executes { context ->
                            val query = StringArgumentType.getString(context, "query")
                            DyeAddons.logger.info("Opening config with query: $query")
                            mc.execute {
                                mc.openScreen(ResourcefulConfigScreen.make(DyeAddons.INSTANCE.settings)
                                    .withQuery(query)
                                    .build())
                            }
                            1
                        }
                    )
                )
                .then(literal("gui")
                    .executes {
                        mc.execute { mc.openScreen(MoveOverlaysScreen()) }
                        1
                    }
                )
                .then(literal("toggleRotationOverlay")
                    .executes {
                        ConfigManager.data.config.toggleOverlay("Rotation")
                        General.rotationOverlayToggle = ConfigManager.data.config.overlays["Rotation"]?.toggled ?: false
                        1
                    }
                )
                .then(literal("resetOverlays")
                    .executes {
                        Overlay.resetOverlays()
                        1
                    }
                )
                .then(literal("reloadsounds")
                    .executes {
                        SoundUtils.reload()
                        ChatUtils.addLocalChatMessage("Reloaded custom sounds.", true)
                        1
                    }
                )
                .then(literal("medaltest")
                    .then(ClientCommands.argument("dye", StringArgumentType.greedyString())
                        .executes { context ->
                            val dye = Dye.fromValue(StringArgumentType.getString(context, "dye"))
                            if (dye != null) {
                                MedalIntegration.testClip(dye)
                            }
                            1
                        }
                    )
                )
                .then(literal("quickstart")
                    .then(ClientCommands.argument("magic find", FloatArgumentType.floatArg(0f))
                        .then(ClientCommands.argument("overbloom", FloatArgumentType.floatArg(0f))
                            .executes { context ->
                                val magicFind = FloatArgumentType.getFloat(context, "magic find")
                                val overbloom = FloatArgumentType.getFloat(context, "overbloom")
                                ChatUtils.addLocalChatMessage(
                                    Component.literal("${RED}${BOLD}Warning! " +
                                            "${RESET}This will overwrite your dye statistics and progress. " +
                                            "Only do this if you just downloaded the mod or your data has been corrupted. ")
                                        .append(Component.literal("${RED}${BOLD}[Confirm]")
                                            .withStyle { it.withHoverEvent(
                                                HoverEvent.ShowText(
                                                Component.literal("${YELLOW}Click here to run /dyeaddons quickstart $magicFind $overbloom confirm")
                                            ))}
                                            .withStyle { it.withClickEvent(
                                                ClickEvent.RunCommand("/dyeaddons quickstart $magicFind $overbloom confirm")
                                            )}),
                                    true)
                                1
                            }
                            .then(literal("confirm")
                                .executes { context ->
                                    val magicFind = FloatArgumentType.getFloat(context, "magic find")
                                    val overbloom = FloatArgumentType.getFloat(context, "overbloom")
                                    QuickStart.quickStart(magicFind, overbloom)
                                    1
                                }
                            )
                        )
                    )
                )
                /* Commands for testing
                .then(literal("testdyeanimation")
                    .then(ClientCommands.argument("dye", StringArgumentType.greedyString())
                        .executes { context ->
                            val dye = Dye.fromValue(StringArgumentType.getString(context, "dye")) ?: return@executes 1
                            //SoundUtils.playCustomSound(Sounds.DYE_DROP)
                            DyeAnimation.playDyeAnimation(dye)
                            1
                        }
                    )
                )
                .then(literal("testchatmessage")
                    .then(ClientCommands.argument("message", StringArgumentType.greedyString())
                        .executes { context ->
                            val message = StringArgumentType.getString(context, "message").replace("&", "§")

                            ChatUtils.addLocalChatMessage(message)
                            EventBus.publish(
                                ChatEvent(
                                    Component.literal(message),
                                    message,
                                    message.removeFormatting()
                                )
                            )
                            1
                        }
                    )
                )*/
            )
        }
    }
}
