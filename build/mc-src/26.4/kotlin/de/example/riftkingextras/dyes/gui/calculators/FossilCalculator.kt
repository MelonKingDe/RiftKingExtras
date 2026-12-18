package de.example.riftkingextras.dyes.gui.calculators

import de.example.riftkingextras.dyes.config.ProfileStorage
import de.example.riftkingextras.dyes.data.CalcContext
import de.example.riftkingextras.dyes.data.Dye
import de.example.riftkingextras.dyes.data.Parsers
import de.example.riftkingextras.dyes.gui.widgets.CheckboxCalcWidget
import de.example.riftkingextras.dyes.gui.widgets.DropDownCalcWidget
import de.example.riftkingextras.dyes.gui.widgets.EditTextCalcWidget
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.network.chat.Component
import java.text.DecimalFormat

class FossilCalculator(
    x: Int,
    y: Int,
    width: Int,
    height: Int,
) : AbstractCalculator(
    x,
    y,
    width,
    height,
    Component.literal("Fossil Dye"),
    mapOf(
        "Vincent Dye Buff" to DropDownCalcWidget(x, y, width, 25, Component.literal("Vincent Dye Buff"), listOf("1x", "2x", "3x")),
        "Buying Suspicious Scrap" to CheckboxCalcWidget(x, y, width, 25, Component.literal("Buying Suspicious Scrap"), true),
        "Suspicious Scrap Price" to EditTextCalcWidget(x, y, width, 25, Component.literal("Suspicious Scrap Price"), Parsers.FLOAT),
        "Suspicious Scrap per hour" to EditTextCalcWidget(x, y, width, 25, Component.literal("Suspicious Scrap per hour"), Parsers.FLOAT),
        "Excavations per hour" to EditTextCalcWidget(x, y, width, 25, Component.literal("Excavations per hour"), Parsers.FLOAT),
        "Fossil Essence per scrap" to EditTextCalcWidget(x, y, width, 25, Component.literal("Fossil Essence per scrap"), Parsers.FLOAT),
        "First Chisel Gemstone" to DropDownCalcWidget(x, y, width, 25, Component.literal("First Chisel Gemstone"), listOf("None", "Aquamarine", "Peridot", "Citrine", "Onyx"), default = "Citrine"),
        "Second Chisel Gemstone" to DropDownCalcWidget(x, y, width, 25, Component.literal("Second Chisel Gemstone"), listOf("None", "Aquamarine", "Peridot", "Citrine", "Onyx")),
        "Third Chisel Gemstone" to DropDownCalcWidget(x, y, width, 25, Component.literal("Third Chisel Gemstone"), listOf("None", "Aquamarine", "Peridot", "Citrine", "Onyx")),
        ),
) {

    override fun extractWidgetRenderState(context: GuiGraphicsExtractor) { val mouseX = context.mouseX(); val mouseY = context.mouseY(); val partialTick = context.partialTicks();
        if (CalcContext(widgets).getBoolean("Buying Suspicious Scrap")) {
            widgets["Suspicious Scrap Price"]?.hidden = false
            widgets["Suspicious Scrap per hour"]?.hidden = true
            widgets["Fossil Essence per scrap"]?.hidden = true
        } else {
            widgets["Suspicious Scrap Price"]?.hidden = true
            widgets["Suspicious Scrap per hour"]?.hidden = false
            widgets["Fossil Essence per scrap"]?.hidden = false
        }

        super.extractWidgetRenderState(context)
    }
    override fun getOutput(): String {

        val context = CalcContext(widgets)
        val vincent = when(context.getString("Vincent Dye Buff")) {
            "1x" -> 1f
            "2x" -> 2f
            "3x" -> 3f
            else -> 1f
        }
        val buyingScrap = context.getBoolean("Buying Suspicious Scrap")
        val scrapPrice = context.getFloat("Suspicious Scrap Price")
        val scrapPerHour = context.getFloat("Suspicious Scrap per hour")
        val excavationPerHour = context.getFloat("Excavations per hour")
        var essencePerScrap = context.getFloat("Fossil Essence per scrap")
        if (essencePerScrap > 100f) essencePerScrap = 100f
        val gemstones = listOf(
            context.getString("First Chisel Gemstone"),
            context.getString("Second Chisel Gemstone"),
            context.getString("Third Chisel Gemstone"))
        val aquamarines = gemstones.count { it == "Aquamarine" }
        val peridots = gemstones.count { it == "Peridot" }
        val citrines = gemstones.count { it == "Citrine" }
        val onyxes = gemstones.count { it == "Onyx" }
        val prehistorian = ProfileStorage.lastPlayedProfile()?.dyeData[Dye.FOSSIL]?.statistics["Prehistorian Perk Level"]?.asInt() ?: 0

        // Rough estimation
        val dropsPerScrap = 11.5f + onyxes
        val clicksPerScrap = 22 + aquamarines + 2

        val scrap = Dye.FOSSIL.getDropRate("Excavator") /
                (1f + prehistorian / 100f) /
                vincent /
                (if (citrines > 0f) dropsPerScrap else (clicksPerScrap / 54f * dropsPerScrap))

        val scrapGrind = scrap / if (!buyingScrap) 100f / (100f - essencePerScrap) else 1f

        if (excavationPerHour == 0f || (scrapPerHour == 0f && !buyingScrap)) {
            return "Invalid Input"
        }
        val result = if (buyingScrap) {
            scrap / excavationPerHour
        } else {
            scrap / excavationPerHour + scrapGrind / scrapPerHour
        }

        return DecimalFormat("#,###.##").format(result) +
                " hours and " +
                DecimalFormat("#,###.##").format(scrapGrind) +
                " scrap" +
                if (buyingScrap) " and " + DecimalFormat("#,###.##").format(scrap * scrapPrice) + " coins" else ""
    }
}
