package de.example.riftkingextras.dyes.gui

import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.gui.widgets.TabWidget
import de.example.riftkingextras.dyes.utils.extensions.openScreen
import de.example.riftkingextras.dyes.utils.extensions.withScale
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.FormattedText
import net.minecraft.util.FormattedCharSequence
import java.awt.Color
import kotlin.math.max
import kotlin.math.sign

class GuideScreen(val dye : Dye) : Screen(Component.literal("Guide")) {

    val textRenderer = mc.font

    val guide = dye.getGuide()

    var panelX = 100
    var panelY = 100
    var panelWidth = 100
    var panelHeight = 100

    val tabs = TabWidget(
        dye,
        panelWidth / 6,
        "Guide",
        panelWidth,
        15,
        panelX,
        panelY - 15,
        Component.literal("Tabs")
    )

    private var scrollOffset = 0

    private val lineHeight = textRenderer.lineHeight + 2
    private var visibleLines = 10

    private var wrappedLines: List<FormattedCharSequence> = emptyList()

    init {
        addRenderableWidget(tabs)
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

        visibleLines = (panelHeight - 60) / lineHeight
        wrappedLines = textRenderer.split(
            FormattedText.of(guide.content),
            panelWidth - 20 // width of text area
        )

        val maxScrollOffset = max(0, wrappedLines.size - visibleLines)
        scrollOffset = scrollOffset.coerceIn(0, maxScrollOffset)

        de.example.riftkingextras.RkeStyle.panel(context, panelX, panelY, panelX + panelWidth, panelY + panelHeight)

        // Draw title
        context.withScale(
            panelX + panelWidth / 2,
            panelY + 10,
            2.0f
        ) {
            context.centeredText(
                textRenderer,
                "$dye Dye Guide",
                0,
                0,
                Color(dye.color, false).rgb
            )
        }

        // Manage Tabs
        tabs.x = panelX
        tabs.y = panelY - 15
        tabs.tabWidth = panelWidth / 6

        // Draw guide text
        for (i in scrollOffset until scrollOffset + visibleLines) {

            if (i >= wrappedLines.size) {
                break
            }

            context.text(
                textRenderer,
                wrappedLines[i],
                panelX + 10,
                panelY + 40 + (i - scrollOffset) * lineHeight,
                Color(255, 255, 255, 200).rgb
            )
        }

        context.text(
            textRenderer,
            "Author: ${guide.author}",
            panelX + 10,
            panelY + panelHeight - 20,
            Color(155, 155, 155, 200).rgb
        )

        // Draw Scroll Bar
        if (maxScrollOffset > 0) {
            context.fill(
                panelX + panelWidth - 5,
                panelY + (panelHeight * (scrollOffset / (maxScrollOffset + visibleLines).toFloat())).toInt(),
                panelX + panelWidth,
                panelY + panelHeight - (panelHeight * ((maxScrollOffset - scrollOffset)  / (maxScrollOffset + visibleLines).toFloat())).toInt(),
                Color(155, 155, 155, 200).rgb,
            )
        }

        super.extractRenderState(context)
    }

    override fun mouseScrolled(x: Double, y: Double, scrollX: Double, scrollY: Double): Boolean {

        val maxScrollOffset = max(0, wrappedLines.size - visibleLines)

        scrollOffset -= sign(scrollY).toInt()

        scrollOffset = scrollOffset.coerceIn(0, maxScrollOffset)

        return super.mouseScrolled(x, y, scrollX, scrollY)
    }

    override fun onClose() {
        mc.openScreen(DyesScreen())
    }

    override fun isPauseScreen(): Boolean {
        return false
    }
}
