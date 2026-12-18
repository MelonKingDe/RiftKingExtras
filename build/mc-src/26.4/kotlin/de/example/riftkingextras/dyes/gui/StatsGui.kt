package de.example.riftkingextras.dyes.gui

import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.gui.widgets.TabWidget
import de.example.riftkingextras.dyes.utils.extensions.openScreen
import de.example.riftkingextras.dyes.utils.extensions.withScale
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.network.chat.Component
import java.awt.Color

class StatsScreen(val dye : Dye) : Screen(Component.literal("Statistics")) {

    val textRenderer = mc.font

    var panelX = 100
    var panelY = 100
    var panelWidth = 100
    var panelHeight = 100

    val statistics = dye.statistics?.let {
        it(
            panelX,
            panelY + 50,
            panelWidth,
            panelHeight - 150)
    }

    // Save Buttons
    val saveStatsButton = Button.builder(
        Component.literal("Save Stats")
    ) { statistics?.onSaveStats() }
        .bounds(
            panelX + panelWidth - textRenderer.width("Save Stats") - 10,
            panelY + panelHeight - 42,
            textRenderer.width("Save Stats") + 10,
            20,)
        .build()

    val saveProgressButton = Button.builder(
        Component.literal("Save Progress")
    ) { statistics?.onSaveProgress() }
        .bounds(
            panelX + panelWidth - textRenderer.width("Save Progress") - 10,
            panelY + panelHeight - 20,
            textRenderer.width("Save Progress") + 10,
            20,)
        .build()

    // Api Button
    val apiButton = Button.builder(
        Component.literal("Grab from Api")
    ) { statistics?.getFromApi() }
        .bounds(
            panelX + panelWidth - textRenderer.width("Grab from Api") - 10,
            panelY + panelHeight - 64,
            textRenderer.width("Grab from Api") + 10,
            20,)
        .tooltip(
            Tooltip.create(
                Component.literal(dye.apiTooltip)
            )
        )
        .build()

    val tabs = TabWidget(
        dye,
        panelWidth / 6,
        "Stats",
        panelWidth,
        15,
        panelX,
        panelY - 15,
        Component.literal("Tabs")
    )

    init {
        addRenderableWidget(tabs)
        statistics?.let {
            addRenderableWidget(it)
        }
        addRenderableWidget(saveStatsButton)
        addRenderableWidget(saveProgressButton)
        addRenderableWidget(apiButton)
    }

    override fun extractRenderState(context: GuiGraphicsExtractor) { val mouseX = context.mouseX(); val mouseY = context.mouseY(); val a = context.partialTicks();

        // Draw background
        context.fill(
            0,
            0,
            width,
            height,
            Color(6, 4, 10, 150).rgb
        )

        // Draw Panel
        panelX = (width * 0.1).toInt()
        panelY = (height * 0.1).toInt()
        panelWidth = (width * 0.8).toInt()
        panelHeight = (height * 0.8).toInt()
        val padding = width / 100

        de.example.riftkingextras.RkeStyle.panel(context, panelX, panelY, panelX + panelWidth, panelY + panelHeight)

        // Draw title
        context.withScale(
            panelX + panelWidth / 2,
            panelY + 5,
            2.0f
        ) {
            context.centeredText(
                textRenderer,
                "$dye Dye Statistics",
                0,
                0,
                Color(dye.color, false).rgb
            )
        }

        // Manage Tabs
        tabs.x = panelX
        tabs.y = panelY - 15
        tabs.tabWidth = panelWidth / 6

        // Statistics
        statistics?.x = panelX
        statistics?.y = panelY + panelHeight / 8
        statistics?.width = panelWidth
        statistics?.height = panelHeight - panelHeight / 8 - 64 - padding * 2

        // Draw Result
        context.withScale(
            panelX + panelWidth / 2,
            panelY + panelHeight - 22,
            1.5f
        ) {
            context.centeredText(
                textRenderer,
                statistics?.getOutput() ?: "Statistics Missing",
                0,
                0,
                Color(dye.color, false).rgb
            )
        }

        // Move buttons
        saveStatsButton.x = panelX + panelWidth - textRenderer.width("Save Stats") - 10 - padding
        saveStatsButton.y = panelY + panelHeight - 42 - padding
        saveStatsButton.width = textRenderer.width("Save Stats") + 10

        saveProgressButton.x = panelX + panelWidth - textRenderer.width("Save Progress") - 10 - padding
        saveProgressButton.y = panelY + panelHeight - 20 - padding
        saveProgressButton.width = textRenderer.width("Save Progress") + 10

        apiButton.x = panelX + panelWidth - textRenderer.width("Grab from Api") - 10 - padding
        apiButton.y = panelY + panelHeight - 64 - padding
        apiButton.width = textRenderer.width("Grab from Api") + 10

        super.extractRenderState(context)
    }

    override fun keyPressed(event : KeyEvent): Boolean {
        if (statistics != null && statistics.keyPressed(event)) {
            return true
        }

        return super.keyPressed(event)
    }

    override fun charTyped(event : CharacterEvent): Boolean {
        if (statistics != null && statistics.charTyped(event)) {
            return true
        }

        return super.charTyped(event)
    }

    override fun onClose() {
        mc.openScreen(DyesScreen())
    }

    override fun isPauseScreen(): Boolean {
        return false
    }
}
