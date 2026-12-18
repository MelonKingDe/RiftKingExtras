package de.example.riftkingextras.dyes.gui.overlay

import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.config.Alignment
import de.example.riftkingextras.dyes.config.ConfigManager
import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.features.dye.DyeTracker
import de.example.riftkingextras.dyes.features.dye.TrackerState
import de.example.riftkingextras.dyes.gui.widgets.ProgressType
import de.example.riftkingextras.dyes.settings.categories.Dyes
import de.example.riftkingextras.dyes.utils.RngMeter
import de.example.riftkingextras.dyes.utils.SkyblockUtils
import de.example.riftkingextras.dyes.utils.StringUtils
import de.example.riftkingextras.dyes.utils.adjustBrightness
import de.example.riftkingextras.dyes.utils.extensions.currentScreen
import de.example.riftkingextras.dyes.utils.extensions.renderElement
import de.example.riftkingextras.dyes.utils.extensions.withScale
import de.example.riftkingextras.dyes.utils.poissonAtLeast
import net.minecraft.client.DeltaTracker
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.ChatScreen
import net.minecraft.client.gui.screens.inventory.InventoryScreen
import net.minecraft.client.renderer.pipeline.RenderPipelines
import java.awt.Color
import java.text.DecimalFormat
import kotlin.math.exp

class DyePanelOverlay(
    x : Int,
    y : Int,
    scale : Float,
    toggled : Boolean = false,
    alignment : Alignment,
    val dye : Dye,
) : AbstractOverlay(
    "Dye:$dye",
    x,
    y,
    150,
    40,
    scale,
    toggled,
    alignment,
) {

    val dyeTexture = dye.getTexture()

    private val buttons = mutableListOf<OverlayButton>()

    override fun shouldRender(): Boolean {
        return SkyblockUtils.isInSkyblock() && super.shouldRender()
    }

    override fun getDisplayName(): String {
        return "$dye Dye Overlay"
    }

    override fun extractRenderState(context: GuiGraphicsExtractor) { val deltaTracker = net.minecraft.client.Minecraft.getInstance().deltaTracker;

        val textRenderer = mc.font

        val dyeProgress = ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.progress ?: 0.0
        val dyesDropped = ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.dropped ?: 0

        val progress = if (ConfigManager.data.config.meterProgressBar && RngMeter.getMeterProgress(dye) != null) {
            RngMeter.getMeterProgress(dye) ?: 0.0
        } else {
            when (ConfigManager.data.config.progressType) {
                ProgressType.TOTAL -> dyeProgress
                ProgressType.SINCE_LAST -> dyeProgress - (ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.dyesDropped?.maxByOrNull{ it.progress }?.progress ?: 0.0)
                ProgressType.CHANCE_SINCE_LAST -> 1.0 - exp(-dyeProgress + (ProfileStorage.lastPlayedProfile()?.dyeData[dye]?.dyesDropped?.maxByOrNull{ it.progress }?.progress ?: 0.0))
                ProgressType.AT_LEAST_X_DYES -> poissonAtLeast(ConfigManager.data.config.atLeastXDyesProgressType, dyeProgress)
            }
        }

        val progressBar = (progress % 1.0).coerceAtLeast(0.0)
        val baseProgressColor = if (progress < 1.0) {
            Color(55, 55, 55, 255).rgb
        } else {
            adjustBrightness(dye.color, if (progress % 2.0 >= 1.0) 0f else 0.25f)
        }
        val filledProgressColor = adjustBrightness(dye.color, if (progress % 2.0 <= 1.0) 0f else 0.25f)

        buttons.clear()

        if (alignment == Alignment.RIGHT) {
            context.withScale(leftEdge, y, scale) {
                // Draw Background
                de.example.riftkingextras.RkeStyle.panel(context, 0, 0, width, height)
                // Draw Dye Text
                context.text(
                    textRenderer,
                    dye.toString(),
                    width - 30 - textRenderer.width(dye.toString()),
                    3,
                    Color(dye.color, false).rgb)

                // Draw Dye Texture
                context.blit(
                    net.minecraft.client.gui.GuiPipeline.TEXTURED,
                    dyeTexture,
                    width - 28,
                    3,
                    0f, 0f,
                    25,
                    25,
                    25,
                    25)

                // Draw Dyes Dropped
                context.text(
                    textRenderer,
                    dyesDropped.toString(),
                    2,
                    2,
                    Color(dye.color, false).rgb
                )

                // Draw Tracker ETA, progress per hour, and tracker buttons
                val tracker = DyeTracker.trackers[dye]
                tracker?.let {
                    val eta = StringUtils.formatTimeShort(tracker.getETA())
                    if (tracker.getETA() > 0L && tracker.state != TrackerState.NOT_STARTED && Dyes.dyeEtaToggle) {
                        context.withScale(50, 20, 0.75f) {
                            context.text(
                                textRenderer,
                                "ETA: $eta",
                                0,
                                0,
                                Color(dye.color, false).rgb
                            )
                        }
                    }
                    val progressPerHour = StringUtils.formatProgress(tracker.getProgressPerHour())
                    val progressPerHourMessage = "(+${progressPerHour}/h)"
                    if (tracker.getProgressPerHour() >= 0.0 && tracker.state != TrackerState.NOT_STARTED) {
                        if (dye != Dye.WILD_STRAWBERRY) { // Text goes over dyes dropped because of long name
                            context.text(
                                textRenderer,
                                progressPerHourMessage,
                                width - 33 - textRenderer.width(dye.toString() + progressPerHourMessage),
                                3,
                                Color(155, 155, 155, 255).rgb
                            )
                        } else {
                            context.withScale(width - 21 - textRenderer.width(progressPerHourMessage), 12, 0.75f) {
                                context.text(
                                    textRenderer,
                                    progressPerHourMessage,
                                    0,
                                    0,
                                    Color(155, 155, 155, 255).rgb
                                )
                            }
                        }
                    }
                    if (mc.currentScreen() is InventoryScreen || mc.currentScreen() is ChatScreen) {
                        when (tracker.state) {
                            TrackerState.NOT_STARTED -> {
                                buttons.add(OverlayButton(
                                    2,
                                    11,
                                    30,
                                    10,
                                    "Start",
                                    Color(55, 200, 55, 255).rgb,
                                    { tracker.start() },
                                    0.65f
                                ))
                            }
                            TrackerState.RUNNING -> {
                                buttons.add(OverlayButton(
                                    2,
                                    11,
                                    30,
                                    10,
                                    "Stop",
                                    Color(255, 55, 55, 255).rgb,
                                    { tracker.stop() },
                                    0.65f
                                ))                        }
                            TrackerState.STOPPED -> {
                                buttons.add(OverlayButton(
                                    2,
                                    11,
                                    30,
                                    10,
                                    "Resume",
                                    Color(200, 200, 55, 255).rgb,
                                    { tracker.resume() },
                                    0.65f
                                ))
                                buttons.add(OverlayButton(
                                    36,
                                    11,
                                    30,
                                    10,
                                    "Reset",
                                    Color(255, 55, 55, 255).rgb,
                                    { tracker.reset() },
                                    0.65f
                                ))
                            }
                        }
                    }
                }

                buttons.forEach { button ->
                    button.renderElement(context, deltaTracker)
                }

                // Draw Dye Progress bar
                context.withScale(0, height - 10, 1f) {
                    context.fill(
                        2,
                        0,
                        width - 2,
                        8,
                        Color(111, 111, 111, 255).rgb
                    )
                    context.fill(
                        3,
                        1,
                        width - 3,
                        7,
                        baseProgressColor
                    )
                    context.fill(
                        3,
                        1,
                        3 + (progressBar * (width - 6)).toInt(),
                        7,
                        filledProgressColor
                    )
                    val progressText = DecimalFormat("#.##%").format(progress)
                    context.withScale(
                        2,
                        1 - textRenderer.lineHeight,
                        0.85f) {
                        context.text(
                            textRenderer,
                            progressText,
                            0,
                            0,
                            Color(dye.color, false).rgb
                        )
                    }
                }
            }
        } else {
            context.withScale(leftEdge, y, scale) {
                // Draw Background
                de.example.riftkingextras.RkeStyle.panel(context, 0, 0, width, height)
                // Draw Dye Text
                context.text(
                    textRenderer,
                    dye.toString(),
                    30,
                    3,
                    Color(dye.color, false).rgb)

                // Draw Dye Texture
                context.blit(
                    net.minecraft.client.gui.GuiPipeline.TEXTURED,
                    dyeTexture,
                    3,
                    3,
                    0f, 0f,
                    25,
                    25,
                    25,
                    25)

                // Draw Dyes Dropped
                context.text(
                    textRenderer,
                    dyesDropped.toString(),
                    width - 2 - textRenderer.width(dyesDropped.toString()),
                    2,
                    Color(dye.color, false).rgb
                )

                // Draw Tracker ETA and tracker buttons
                val tracker = DyeTracker.trackers[dye]
                tracker?.let {
                    val eta = StringUtils.formatTimeShort(tracker.getETA())
                    if (tracker.getETA() > 0L && tracker.state != TrackerState.NOT_STARTED && Dyes.dyeEtaToggle) {
                        context.withScale(30, 20, 0.75f) {
                            context.text(
                                textRenderer,
                                "ETA: $eta",
                                0,
                                0,
                                Color(dye.color, false).rgb
                            )
                        }
                    }
                    val progressPerHour = StringUtils.formatProgress(tracker.getProgressPerHour())
                    if (tracker.getProgressPerHour() >= 0.0 && tracker.state != TrackerState.NOT_STARTED) {
                        if (dye != Dye.WILD_STRAWBERRY) { // Text goes over dyes dropped because of long name
                            context.text(
                                textRenderer,
                                "(+${progressPerHour}/h)",
                                textRenderer.width(dye.toString()) + 33,
                                3,
                                Color(155, 155, 155, 255).rgb
                            )
                        } else {
                            context.withScale(30, 12, 0.75f) {
                                context.text(
                                    textRenderer,
                                    "(+${progressPerHour}/h)",
                                    0,
                                    0,
                                    Color(155, 155, 155, 255).rgb
                                )
                            }
                        }
                    }
                    if (mc.currentScreen() is InventoryScreen || mc.currentScreen() is ChatScreen) {
                        when (tracker.state) {
                            TrackerState.NOT_STARTED -> {
                                buttons.add(OverlayButton(
                                    width - 32,
                                    11,
                                    30,
                                    10,
                                    "Start",
                                    Color(55, 200, 55, 255).rgb,
                                    { tracker.start() },
                                    0.65f
                                ))
                            }
                            TrackerState.RUNNING -> {
                                buttons.add(OverlayButton(
                                    width - 32,
                                    11,
                                    30,
                                    10,
                                    "Stop",
                                    Color(255, 55, 55, 255).rgb,
                                    { tracker.stop() },
                                    0.65f
                                ))
                            }
                            TrackerState.STOPPED -> {
                                buttons.add(OverlayButton(
                                    width - 32,
                                    11,
                                    30,
                                    10,
                                    "Resume",
                                    Color(200, 200, 55, 255).rgb,
                                    { tracker.resume() },
                                    0.65f
                                ))
                                buttons.add(OverlayButton(
                                    width - 64,
                                    11,
                                    30,
                                    10,
                                    "Reset",
                                    Color(255, 55, 55, 255).rgb,
                                    { tracker.reset() },
                                    0.65f
                                ))
                            }
                        }
                    }
                }

                buttons.forEach { button ->
                    button.renderElement(context, deltaTracker)
                }

                // Draw Dye Progress bar
                context.withScale(0, height - 10, 1f) {
                    context.fill(
                        2,
                        0,
                        width - 2,
                        8,
                        Color(111, 111, 111, 255).rgb
                    )
                    context.fill(
                        3,
                        1,
                        width - 3,
                        7,
                        baseProgressColor
                    )
                    context.fill(
                        3,
                        1,
                        3 + (progressBar * (width - 6)).toInt(),
                        7,
                        filledProgressColor
                    )
                    val progressText = StringUtils.formatProgress(progress)
                    context.withScale(
                        width - 3,
                        1 - textRenderer.lineHeight,
                        0.85f) {
                        context.text(
                            textRenderer,
                            progressText,
                            -textRenderer.width(progressText),
                            0,
                            Color(dye.color, false).rgb
                        )
                    }
                }
            }
        }
    }

    override fun onClick(mouseX : Double, mouseY : Double) {
        buttons.forEach { button ->
            button.onClick(mouseX, mouseY)
        }
    }
}
