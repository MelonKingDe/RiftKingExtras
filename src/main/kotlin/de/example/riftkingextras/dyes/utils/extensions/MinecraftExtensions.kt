package de.example.riftkingextras.dyes.utils.extensions

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement
import net.minecraft.client.DeltaTracker
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.components.ChatComponent
import net.minecraft.client.gui.screens.Screen

fun HudElement.renderElement(context: GuiGraphicsExtractor, deltaTracker: DeltaTracker) {
    extractRenderState(context, deltaTracker)
}

fun AbstractWidget.renderElement(context: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
    extractRenderState(context, mouseX, mouseY, partialTick)
}

fun Minecraft.currentScreen(): Screen? {
    return gui.screen()
}

fun Minecraft.openScreen(screen: Screen?) {
    gui.setScreen(screen)
}

val Minecraft.chatComponent: ChatComponent
    get() {
        return gui.hud.chat
    }

/**
 * 26.3 has different openUri and openPath
 */
fun openUriCompat(url: String) {
    net.minecraft.util.Util.getPlatform().openUri(url)

}

fun openPathCompat(path: java.nio.file.Path) {
    net.minecraft.util.Util.getPlatform().openUri(path.toUri().toString())

}