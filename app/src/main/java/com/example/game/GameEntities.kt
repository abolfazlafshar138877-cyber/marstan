package com.example.game

import com.example.data.PowerUpType
import com.example.data.SpecialFoodType
import kotlin.math.PI

/**
 * Contract for feeding local player steering/boost inputs.
 * Used identically for offline engine and real server-authoritative WebSocket multiplayer.
 */
interface PlayerInputSink {
    fun setSteeringAngle(angleRad: Float)
    fun clearSteering()
    fun setBoosting(boosting: Boolean)
}

class FoodParticle {
    var active: Boolean = false
    var x: Float = 0f
    var y: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f
    var radius: Float = 6f
    var value: Int = 1
    var colorArgb: Int = 0xFFFFFFFF.toInt()
    var pulsePhase: Float = 0f
    var isDeathOrb: Boolean = false
    var specialType: SpecialFoodType = SpecialFoodType.NONE
    var age: Float = 0f
}

class CoinOrb {
    var active: Boolean = false
    var x: Float = 0f
    var y: Float = 0f
    var value: Int = 5
    var spinPhase: Float = 0f
}

class PowerUpOrb {
    var active: Boolean = false
    var x: Float = 0f
    var y: Float = 0f
    var type: PowerUpType = PowerUpType.SHIELD
    var pulsePhase: Float = 0f
}

class SparkParticle {
    var active: Boolean = false
    var x: Float = 0f
    var y: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f
    var life: Float = 0f
    var maxLife: Float = 0.5f
    var size: Float = 4f
    var colorArgb: Int = 0xFFFFFFFF.toInt()
}

class FloatingText {
    var active: Boolean = false
    var x: Float = 0f
    var y: Float = 0f
    var text: String = ""
    var colorArgb: Int = 0xFFFFC845.toInt()
    var life: Float = 0f
    var maxLife: Float = 0.9f
}

class ShockwaveRing {
    var active: Boolean = false
    var x: Float = 0f
    var y: Float = 0f
    var startRadius: Float = 10f
    var endRadius: Float = 90f
    var life: Float = 0f
    var maxLife: Float = 0.45f
    var strokeWidth: Float = 4f
    var colorArgb: Int = 0xFF00F5A0.toInt()
}

class Snake(
    val id: Int,
    var name: String,
    var skin: SnakeSkin,
    val isPlayer: Boolean,
    maxCapacity: Int = 1200
) {
    val segX = FloatArray(maxCapacity)
    val segY = FloatArray(maxCapacity)
    var segCount: Int = 0

    // Visual-only interpolation targets for smooth 60 FPS online multiplayer (zero physics impact)
    val targetSegX = FloatArray(maxCapacity)
    val targetSegY = FloatArray(maxCapacity)
    var targetHeadX: Float = 0f
    var targetHeadY: Float = 0f
    var serverTargetAngle: Float = 0f
    var hasServerTarget: Boolean = false

    var headX: Float = 0f
    var headY: Float = 0f
    var angle: Float = 0f
    var targetAngle: Float = 0f
    var speed: Float = 205f

    var alive: Boolean = true
    var score: Float = 0f
    var maxLengthReached: Int = 0
    var targetLength: Float = 22f

    var isBoosting: Boolean = false
    var boostGlow: Float = 0f
    var boostDropAccum: Float = 0f
    var eatPulse: Float = 0f
    var blinkTimer: Float = 2.5f
    var blinkAmount: Float = 0f

    // Power-up remaining durations (seconds)
    var shieldTimer: Float = 0f
    var coinMagnetTimer: Float = 0f
    var turboTimer: Float = 0f
    var foodMagnetTimer: Float = 0f
    var invisibilityTimer: Float = 0f
    var slowTimer: Float = 0f

    // Balanced skin ability & temporary Food Magnet state (seconds)
    var abilityActiveTimer: Float = 0f
    var abilityCooldownTimer: Float = 0f
    var foodMagnetCooldownTimer: Float = 0f

    // Tracking last attacker / elimination helper
    var lastAttackerId: Int = -1

    // AI brain fields
    var aiPersonality: Float = 0.5f
    var aiDecisionTimer: Float = 0f
    var aiDesiredAngle: Float = 0f
    var aiBoostTimer: Float = 0f
    var respawnTimer: Float = 0f

    val displayLength: Int get() = targetLength.toInt().coerceAtLeast(MIN_SEGMENTS)
    val displayScore: Int get() = score.toInt()

    val radius: Float
        get() {
            val growth = (targetLength - MIN_SEGMENTS).coerceAtLeast(0f)
            return (13.5f + kotlin.math.sqrt(growth) * 0.92f).coerceAtMost(36f)
        }

    val segmentSpacing: Float
        get() = (radius * 0.42f).coerceIn(5.2f, 13.5f)

    fun hasShield(): Boolean = shieldTimer > 0f
    fun hasCoinMagnet(): Boolean = coinMagnetTimer > 0f
    fun hasTurbo(): Boolean = turboTimer > 0f
    fun hasFoodMagnet(): Boolean = foodMagnetTimer > 0f
    fun isInvisible(): Boolean = invisibilityTimer > 0f
    fun isSlowed(): Boolean = slowTimer > 0f

    fun spawnAt(x: Float, y: Float, initialAngle: Float, initialSegments: Int) {
        headX = x
        headY = y
        angle = initialAngle
        targetAngle = initialAngle
        aiDesiredAngle = initialAngle
        targetLength = initialSegments.toFloat()
        score = ((initialSegments - MIN_SEGMENTS).coerceAtLeast(0) * 3).toFloat()
        maxLengthReached = initialSegments
        alive = true
        isBoosting = false
        boostGlow = 0f
        boostDropAccum = 0f
        eatPulse = 0f
        respawnTimer = 0f
        shieldTimer = 2.0f // short fair spawn protection!
        coinMagnetTimer = 0f
        turboTimer = 0f
        foodMagnetTimer = 0f
        invisibilityTimer = 0f
        slowTimer = 0f
        abilityActiveTimer = 0f
        abilityCooldownTimer = 0f
        foodMagnetCooldownTimer = 0f
        lastAttackerId = -1

        val clamped = initialSegments.coerceIn(MIN_SEGMENTS, segX.size)
        segCount = clamped
        val sp = segmentSpacing
        val backX = -kotlin.math.cos(initialAngle)
        val backY = -kotlin.math.sin(initialAngle)
        for (i in 0 until clamped) {
            segX[i] = x + backX * sp * i
            segY[i] = y + backY * sp * i
            targetSegX[i] = segX[i]
            targetSegY[i] = segY[i]
        }
        targetHeadX = x
        targetHeadY = y
        serverTargetAngle = initialAngle
        hasServerTarget = false
    }

    fun advanceSpine() {
        segX[0] = headX
        segY[0] = headY

        val desiredCount = targetLength.toInt().coerceIn(MIN_SEGMENTS, segX.size)
        while (segCount < desiredCount) {
            val lastIdx = (segCount - 1).coerceAtLeast(0)
            segX[segCount] = segX[lastIdx]
            segY[segCount] = segY[lastIdx]
            segCount++
        }
        if (segCount > desiredCount) segCount = desiredCount

        val spacing = segmentSpacing
        for (i in 1 until segCount) {
            val px = segX[i - 1]
            val py = segY[i - 1]
            val cx = segX[i]
            val cy = segY[i]
            val dx = cx - px
            val dy = cy - py
            val distSq = dx * dx + dy * dy
            if (distSq > spacing * spacing && distSq > 0.0001f) {
                val dist = kotlin.math.sqrt(distSq)
                val ratio = spacing / dist
                segX[i] = px + dx * ratio
                segY[i] = py + dy * ratio
            }
        }
        if (segCount > maxLengthReached) maxLengthReached = segCount
    }

    companion object {
        const val MIN_SEGMENTS = 14
        const val TWO_PI = (PI * 2.0).toFloat()
    }
}

fun normalizeAngle(a: Float): Float {
    var r = a
    val twoPi = Snake.TWO_PI
    while (r > Math.PI) r -= twoPi
    while (r < -Math.PI) r += twoPi
    return r
}
