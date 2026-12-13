package com.example.engine

import com.example.data.RegulationRuleset
import com.example.model.StatusCondition
import com.example.model.TerrainCondition
import com.example.model.WeatherCondition

/**
 * Immutable competitive battle state passed consistently across SpeedEngine, TurnOrderEngine,
 * DamageCalculationEngine, ThreatAndRecommenderEngine, and replacement simulations.
 */
data class BattleContext(
    val isDoubles: Boolean = true,
    val level: Int = 50,
    val useStatPoints: Boolean = false,
    val userTailwind: Boolean = false,
    val opponentTailwind: Boolean = false,
    val trickRoomActive: Boolean = false,
    val weather: WeatherCondition = WeatherCondition.NONE,
    val terrain: TerrainCondition = TerrainCondition.NONE,
    val userReflect: Boolean = false,
    val userLightScreen: Boolean = false,
    val opponentReflect: Boolean = false,
    val opponentLightScreen: Boolean = false,
    val userStatus: StatusCondition = StatusCondition.NONE,
    val opponentStatus: StatusCondition = StatusCondition.NONE,
    val userSpeedStage: Int = 0,
    val opponentSpeedStage: Int = 0
) {
    companion object {
        fun fromRegulation(
            regulation: RegulationRuleset,
            userTailwind: Boolean = false,
            trickRoomActive: Boolean = false,
            weather: WeatherCondition = WeatherCondition.NONE,
            terrain: TerrainCondition = TerrainCondition.NONE,
            opponentTailwind: Boolean = false
        ): BattleContext = BattleContext(
            isDoubles = regulation.isDoubles,
            level = regulation.defaultLevel,
            useStatPoints = regulation.useStatPoints,
            userTailwind = userTailwind,
            opponentTailwind = opponentTailwind,
            trickRoomActive = trickRoomActive,
            weather = weather,
            terrain = terrain
        )
    }
}
