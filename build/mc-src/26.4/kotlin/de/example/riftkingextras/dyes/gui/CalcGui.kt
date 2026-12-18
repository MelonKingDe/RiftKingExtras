package de.example.riftkingextras.dyes.gui

import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.gui.widgets.TabWidget
import de.example.riftkingextras.dyes.utils.extensions.openScreen
import de.example.riftkingextras.dyes.utils.extensions.withScale
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.network.chat.Component
import java.awt.Color

class CalcScreen(val dye : Dye) : Screen(Component.literal("Calculator")) {

    val textRenderer = mc.font

    var panelX = 100
    var panelY = 100
    var panelWidth = 100
    var panelHeight = 100

    val calculator = dye.calculator?.let {
        it(
            panelX,
            panelY + 50,
            panelWidth,
            panelHeight - 100)
    }

    val tabs = TabWidget(
        dye,
        panelWidth / 6,
        "Calculator",
        panelWidth,
        15,
        panelX,
        panelY - 15,
        Component.literal("Tabs")
    )

    init {
        addRenderableWidget(tabs)
        calculator?.let {
            addRenderableWidget(calculator)
        }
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

        de.example.riftkingextras.RkeStyle.panel(context, panelX, panelY, panelX + panelWidth, panelY + panelHeight)

        // Draw title
        context.withScale(
            panelX + panelWidth / 2,
            panelY + 10,
            2.0f
        ) {
            context.centeredText(
                textRenderer,
                "$dye Dye Calculator",
                0,
                0,
                Color(dye.color, false).rgb
            )
        }

        // Manage Tabs
        tabs.x = panelX
        tabs.y = panelY - 15
        tabs.tabWidth = panelWidth / 6

        // Calculator
        calculator?.x = panelX
        calculator?.y = panelY + panelHeight / 6
        calculator?.width = panelWidth
        calculator?.height = panelHeight - panelHeight / 3

        // Draw Result
        context.withScale(
            panelX + panelWidth / 2,
            panelY + panelHeight - 22,
            1.5f
        ) {
            context.centeredText(
                textRenderer,
                calculator?.getOutput() ?: "Calculator Missing",
                0,
                0,
                Color(dye.color, false).rgb
            )
        }

        super.extractRenderState(context)
    }

    override fun keyPressed(event : KeyEvent): Boolean {
        if (calculator != null && calculator.keyPressed(event)) {
            return true
        }

        return super.keyPressed(event)
    }

    override fun charTyped(event : CharacterEvent): Boolean {
        if (calculator != null && calculator.charTyped(event)) {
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
