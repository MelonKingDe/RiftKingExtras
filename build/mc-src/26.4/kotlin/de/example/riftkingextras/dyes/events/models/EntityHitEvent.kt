package de.example.riftkingextras.dyes.events.models

import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.Level
import net.minecraft.world.phys.EntityHitResult

/**
 * Called when a player hits an entity.
 * @param player The player who hit the entity.
 * @param world The world where the entity was hit.
 * @param hand The hand used to hit the entity.
 * @param entity The entity that as hit.
 * @param hitResult The result of the hit.
 */
data class EntityHitEvent (
    val player: Player,
    val world: Level,
    private val hand: InteractionHand,
    val entity: Entity,
    private val hitResult: EntityHitResult?
)
