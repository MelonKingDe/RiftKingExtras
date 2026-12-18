package de.example.riftkingextras.dyes.utils

import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.events.EventBus
import de.example.riftkingextras.dyes.events.models.ClientTickEvent
import de.example.riftkingextras.dyes.gui.overlay.MoveOverlaysScreen
import de.example.riftkingextras.dyes.utils.extensions.openScreen
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper
import net.minecraft.client.KeyMapping
import net.minecraft.resources.Identifier

object KeyBindUtils {

    private val keybindCallbacks = mutableListOf<Pair<KeyMapping, () -> Unit>>()
    private val DYEADDONS_CATEGORY = KeyMapping.Category(Identifier.fromNamespaceAndPath("dyeaddons", "keybinds"))
    private var keybindsRegistered = false

    fun init() {
        registerAllKeyBinds()
        EventBus.subscribe(ClientTickEvent::class, ::onTick)
    }

    private fun registerAllKeyBinds() {
        if (keybindsRegistered) return

        registerKeyBind("key.dyeaddons.moveOverlays", InputUtils.unboundKey()) {
            mc.execute { mc.openScreen(MoveOverlaysScreen()) }
        }

        keybindsRegistered = true
    }

    private fun registerKeyBind(id: String, keyCode: Int = InputUtils.unboundKey(), callback: () -> Unit): KeyMapping {
        val keyBinding = KeyMapping(
            id,
            InputUtils.keyType(),
            keyCode,
            DYEADDONS_CATEGORY
        )
        KeyMappingHelper.registerKeyMapping(keyBinding)
        keybindCallbacks.add(keyBinding to callback)
        return keyBinding
    }

    private fun onTick(@Suppress("UNUSED_PARAMETER") event: ClientTickEvent) {
        keybindCallbacks.forEach { (keyBinding, callback) ->
            if (keyBinding.consumeClick()) {
                callback()
            }
        }
    }
}
