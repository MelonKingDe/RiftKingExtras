package de.example.riftkingextras.dyes.events

import de.example.riftkingextras.dyes.DyeAddons.Companion.mc
import de.example.riftkingextras.dyes.events.models.PacketReceivedEvent
import de.example.riftkingextras.dyes.events.models.ServerBlockChangeEvent
import de.example.riftkingextras.dyes.events.models.ServerTickEvent
import net.minecraft.network.protocol.common.ClientboundPingPacket
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket

object PacketHandler {

    private var totalServerTicks = 0
    private var lastPingParameter = 0

    fun init() {
        EventBus.subscribe(PacketReceivedEvent::class, ::onPacket)
    }

    private fun onPacket(event: PacketReceivedEvent) {
        when (val packet = event.packet) {
            is ClientboundBlockUpdatePacket -> {
                val oldState = mc.level?.getBlockState(packet.pos) ?: return
                EventBus.publish(ServerBlockChangeEvent(packet.pos, oldState, packet.blockState))
            }

            is ClientboundSectionBlocksUpdatePacket -> {
                packet.runUpdates { pos, state ->
                    val oldState = mc.level?.getBlockState(pos) ?: return@runUpdates
                    EventBus.publish(ServerBlockChangeEvent(pos, oldState, state))
                }
            }

            is ClientboundPingPacket -> {
                if (lastPingParameter == packet.id) return
                lastPingParameter = packet.id

                EventBus.publish(ServerTickEvent(++totalServerTicks))
            }
        }
    }
}
