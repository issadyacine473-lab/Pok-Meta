package com.example.engine

enum class TurnOrderOutcome {
    FIRST_ACTS_FIRST,
    SECOND_ACTS_FIRST,
    SPEED_TIE
}

data class TurnActor(
    val effectiveSpeed: Int,
    val movePriority: Int = 0
)

/**
 * Deterministic turn-order resolver respecting Pokémon priority brackets first
 * (+5..-7 regardless of Trick Room) and Trick Room speed inversion inside identical brackets.
 */
object TurnOrderEngine {

    fun resolveOrder(
        first: TurnActor,
        second: TurnActor,
        trickRoomActive: Boolean
    ): TurnOrderOutcome {
        if (first.movePriority != second.movePriority) {
            return if (first.movePriority > second.movePriority) {
                TurnOrderOutcome.FIRST_ACTS_FIRST
            } else {
                TurnOrderOutcome.SECOND_ACTS_FIRST
            }
        }
        if (first.effectiveSpeed == second.effectiveSpeed) {
            return TurnOrderOutcome.SPEED_TIE
        }
        val firstFaster = if (trickRoomActive) {
            first.effectiveSpeed < second.effectiveSpeed
        } else {
            first.effectiveSpeed > second.effectiveSpeed
        }
        return if (firstFaster) TurnOrderOutcome.FIRST_ACTS_FIRST else TurnOrderOutcome.SECOND_ACTS_FIRST
    }

    fun firstActsBeforeSecond(
        firstSpeed: Int,
        secondSpeed: Int,
        trickRoomActive: Boolean,
        firstPriority: Int = 0,
        secondPriority: Int = 0
    ): Boolean = resolveOrder(
        TurnActor(firstSpeed, firstPriority),
        TurnActor(secondSpeed, secondPriority),
        trickRoomActive
    ) == TurnOrderOutcome.FIRST_ACTS_FIRST
}
