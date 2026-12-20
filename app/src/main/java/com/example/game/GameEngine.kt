package com.example.game

import com.example.audio.SoundEngine
import com.example.data.ActivePowerUpUi
import com.example.data.ConnectionStatus
import com.example.data.GameMode
import com.example.data.GameOverStats
import com.example.data.GraphicsQuality
import com.example.data.HudSnapshot
import com.example.data.LeaderboardEntry
import com.example.data.PowerUpType
import com.example.data.SkinAbility
import com.example.data.SpecialFoodType
import java.util.UUID
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Upgraded high-performance game engine for MARSTAN v2.0.
 * Features a MASSIVE 8500-radius continuous arena, object-pooled food/coins/power-ups/sparks,
 * 30 smart AI snakes in offline mode, coin economy & mission stat tracking, and clean
 * authoritative snapshot application for real WebSocket online multiplayer (zero fake bots!).
 */
class GameEngine(
    private val soundEngine: SoundEngine? = null
) : PlayerInputSink {

    // Vast continuous arena — players rarely encounter the outer boundary!
    var arenaRadius: Float = 8500f
    private val gridCellSize: Float = 180f
    private val aiClusterRadius: Float = 2400f

    // Mode
    var gameMode: GameMode = GameMode.OFFLINE
    var connectionStatus: ConnectionStatus = ConnectionStatus.DISCONNECTED
    var currentRoomCode: String = ""
    var pingMs: Int = 0

    // Pre-allocated pools (zero per-frame GC allocation)
    private val maxFood = 1400
    val foodPool: Array<FoodParticle> = Array(maxFood) { FoodParticle() }

    private val maxCoins = 180
    val coinPool: Array<CoinOrb> = Array(maxCoins) { CoinOrb() }

    private val maxPowerUps = 26
    val powerUpPool: Array<PowerUpOrb> = Array(maxPowerUps) { PowerUpOrb() }

    private val maxSparks = 220
    val sparkPool: Array<SparkParticle> = Array(maxSparks) { SparkParticle() }

    private val maxShockwaves = 16
    val shockwavePool: Array<ShockwaveRing> = Array(maxShockwaves) { ShockwaveRing() }

    private val maxTexts = 36
    val floatingTextPool: Array<FloatingText> = Array(maxTexts) { FloatingText() }

    // Snakes
    val snakes: MutableList<Snake> = ArrayList(34)
    private val aiCount = 30
    private var localOnlinePlayerId: Int = -1

    // Spatial hash
    private val segmentBuckets = HashMap<Long, MutableList<Long>>(768)
    private val bucketPool = ArrayDeque<MutableList<Long>>(768)

    // Camera
    var camX: Float = 0f
    var camY: Float = 0f
    var camZoom: Float = 0.92f
    var screenShake: Float = 0f

    // State
    var worldTimeSec: Float = 0f
    var isDemoMode: Boolean = true
    var isPaused: Boolean = false
    var gameOverStats: GameOverStats? = null
    var graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH
    var controlSensitivity: Float = 0.72f

    // Per-match economy & mission counters
    var currentMatchId: String = ""
    var sessionCoinsEarned: Int = 0
    var sessionFoodEaten: Int = 0
    var sessionEliminations: Int = 0
    var sessionSurvivedSec: Float = 0f
    private var lastSurvivalCoinSec: Int = 0
    private var lastScoreMilestone: Int = 0
    private var lastFoodCoinCounter: Int = 0
    private var lastGrowMilestone: Int = 22
    private var wasBoostingLastTick: Boolean = false

    // Configurable Food Magnet ability (purely food attraction — zero speed advantage!)
    var foodMagnetRadius: Float = 280f
    val foodMagnetDurationSec: Float = 7f
    val foodMagnetCooldownSec: Float = 20f

    // Inputs
    private var hasSteeringTarget = false
    private var desiredPlayerAngle = 0f
    private var playerBoostHeld = false
    var onOnlineInput: ((angleRad: Float, boosting: Boolean) -> Unit)? = null
    var onOnlineActivateFoodMagnet: (() -> Unit)? = null
    private var onlineInputSendAccum = 0f

    // Game-over persistence callback:
    // (matchId, score, maxLength, rank, coinsEarned, foodEaten, survivedSec, eliminations, mode)
    // -> Triple(isNewRecord, completedMissions, newlyUnlockedAchievements)
    var onGameOver: ((
        matchId: String,
        score: Int,
        maxLength: Int,
        rank: Int,
        coinsEarned: Int,
        foodEaten: Int,
        survivedSec: Int,
        eliminations: Int,
        mode: GameMode
    ) -> Triple<Boolean, Int, Int>)? = null

    private val sortedSnakesBuffer = ArrayList<Snake>(34)

    private val aiNames = listOf(
        "سهراب", "آرش", "کیان", "رستم", "شیرین", "فرهاد",
        "نیما", "سارا", "پارسا", "مریم", "دارا", "آناهیتا",
        "بهمن", "تیام", "ماهان", "پریا", "رادین", "کیانا",
        "سپهر", "النا", "یونس", "نگار", "حامد", "ترانه",
        "آرتین", "رها", "پدرام", "نازنین", "سروش", "هستی",
        "مهراد", "یگانه", "آوا", "دانیال", "سامیار", "بهار"
    )

    private val foodPalette = intArrayOf(
        0xFF00F5A0.toInt(),
        0xFF22D3EE.toInt(),
        0xFFFFD166.toInt(),
        0xFFFF4D6D.toInt(),
        0xFFA78BFA.toInt(),
        0xFFFF8C2B.toInt(),
        0xFF7CF29C.toInt(),
        0xFFF472B6.toInt(),
        0xFF60A5FA.toInt(),
        0xFFFFFFFF.toInt()
    )

    init {
        startMenuDemo()
    }

    override fun setSteeringAngle(angleRad: Float) {
        desiredPlayerAngle = angleRad
        hasSteeringTarget = true
    }

    override fun clearSteering() {
        hasSteeringTarget = false
    }

    override fun setBoosting(boosting: Boolean) {
        playerBoostHeld = boosting
    }

    fun startMenuDemo() {
        gameMode = GameMode.OFFLINE
        isDemoMode = true
        isPaused = false
        gameOverStats = null
        arenaRadius = 8500f
        clearPools()
        snakes.clear()

        for (i in 0 until 14) {
            val skin = SnakeSkins.ALL[(i * 2) % SnakeSkins.ALL.size]
            val s = Snake(i, aiNames[i % aiNames.size], skin, false, 300)
            val ang = Random.nextFloat() * Snake.TWO_PI
            val dist = 120f + Random.nextFloat() * 880f
            s.aiPersonality = Random.nextFloat()
            s.spawnAt(cos(ang) * dist, sin(ang) * dist, Random.nextFloat() * Snake.TWO_PI, 28 + Random.nextInt(48))
            s.shieldTimer = 0f
            snakes.add(s)
        }
        seedAmbientFoodNear(0f, 0f, 380, 1450f)
        camX = 0f
        camY = 0f
        camZoom = 0.72f
    }

    fun startOfflineMatch(playerName: String, playerSkin: SnakeSkin) {
        gameMode = GameMode.OFFLINE
        isDemoMode = false
        isPaused = false
        gameOverStats = null
        hasSteeringTarget = false
        playerBoostHeld = false
        arenaRadius = 8500f
        screenShake = 0f
        resetSessionCounters()
        clearPools()
        snakes.clear()

        val player = Snake(0, playerName.trim().ifEmpty { "بازیکن" }, playerSkin, true, 1200)
        player.spawnAt(0f, 0f, -PI.toFloat() * 0.5f, 22)
        snakes.add(player)

        for (i in 1..aiCount) {
            val ai = Snake(i, aiNames[i % aiNames.size], SnakeSkins.ALL[Random.nextInt(SnakeSkins.ALL.size)], false, 700)
            spawnAiNear(ai, 0f, 0f, minR = 420f, maxR = aiClusterRadius)
            snakes.add(ai)
        }

        seedAmbientFoodNear(0f, 0f, 760, aiClusterRadius * 1.15f)
        seedSpecialFoodNear(0f, 0f, 18, aiClusterRadius * 1.05f)
        seedCoinsNear(0f, 0f, 75, aiClusterRadius * 1.1f)
        seedPowerUpsNear(0f, 0f, 12, aiClusterRadius * 1.05f)
        camX = 0f
        camY = 0f
        camZoom = 0.96f
    }

    fun startOnlineSession(roomCode: String, serverArenaRadius: Float) {
        gameMode = GameMode.ONLINE
        isDemoMode = false
        isPaused = false
        gameOverStats = null
        currentRoomCode = roomCode
        arenaRadius = serverArenaRadius.coerceAtLeast(3000f)
        hasSteeringTarget = false
        playerBoostHeld = false
        screenShake = 0f
        resetSessionCounters()
        clearPools()
        snakes.clear()
        localOnlinePlayerId = -1
        camX = 0f
        camY = 0f
        camZoom = 0.90f
    }

    /**
     * Applies a real server-authoritative world snapshot in ONLINE mode.
     * NEVER spawns bots — renders strictly real human players reported by the server.
     */
    fun applyOnlineSnapshot(
        yourId: Int,
        serverSnakes: List<OnlineSnakeDto>,
        serverFood: List<OnlineFoodDto>,
        serverCoins: List<OnlineCoinDto>,
        serverPowerUps: List<OnlinePowerUpDto>,
        serverTimeSec: Float
    ) {
        if (gameMode != GameMode.ONLINE) return
        localOnlinePlayerId = yourId
        worldTimeSec = serverTimeSec

        val presentIds = HashSet<Int>(serverSnakes.size)
        for (dto in serverSnakes) {
            presentIds.add(dto.id)
            var existing = snakes.find { it.id == dto.id }
            val skin = SnakeSkins.byId(dto.skinId)
            if (existing == null) {
                existing = Snake(
                    id = dto.id,
                    name = dto.name,
                    skin = skin,
                    isPlayer = dto.id == yourId,
                    maxCapacity = 1000
                )
                snakes.add(existing)
            } else {
                existing.name = dto.name
                existing.skin = skin
            }
            val count = minOf(dto.segX.size, existing.segX.size)
            val isFirstSync = !existing.hasServerTarget || existing.segCount == 0 ||
                hypot(dto.headX - existing.headX, dto.headY - existing.headY) > 260f

            if (isFirstSync) {
                existing.headX = dto.headX
                existing.headY = dto.headY
                existing.angle = dto.angle
                existing.targetAngle = dto.angle
                for (i in 0 until count) {
                    existing.segX[i] = dto.segX[i]
                    existing.segY[i] = dto.segY[i]
                }
            }
            existing.targetHeadX = dto.headX
            existing.targetHeadY = dto.headY
            existing.serverTargetAngle = dto.angle
            for (i in 0 until count) {
                existing.targetSegX[i] = dto.segX[i]
                existing.targetSegY[i] = dto.segY[i]
            }
            if (existing.segCount < count) {
                for (i in existing.segCount until count) {
                    existing.segX[i] = dto.segX[i]
                    existing.segY[i] = dto.segY[i]
                }
            }
            existing.segCount = count
            existing.hasServerTarget = true

            existing.alive = dto.alive
            existing.score = dto.score.toFloat()
            existing.targetLength = dto.length.toFloat()
            existing.isBoosting = dto.boosting
            existing.shieldTimer = dto.shieldSec
            existing.coinMagnetTimer = dto.coinMagnetSec
            existing.turboTimer = dto.turboSec
            existing.foodMagnetTimer = dto.foodMagnetSec
            existing.foodMagnetCooldownTimer = dto.foodMagnetCooldownSec
            existing.invisibilityTimer = dto.invisibilitySec
            if (count > existing.maxLengthReached) existing.maxLengthReached = count
        }
        snakes.removeAll { !presentIds.contains(it.id) }

        // Sync food pool from server
        for (f in foodPool) f.active = false
        val fLimit = minOf(serverFood.size, foodPool.size)
        for (i in 0 until fLimit) {
            val dto = serverFood[i]
            val f = foodPool[i]
            f.active = true
            f.x = dto.x
            f.y = dto.y
            f.radius = dto.radius
            f.value = dto.value
            f.colorArgb = dto.colorArgb
            f.isDeathOrb = dto.isDeathOrb
            f.specialType = SpecialFoodType.NONE
            f.pulsePhase = worldTimeSec * 3f + i * 0.4f
        }

        // Sync coins from server
        for (c in coinPool) c.active = false
        val cLimit = minOf(serverCoins.size, coinPool.size)
        for (i in 0 until cLimit) {
            val dto = serverCoins[i]
            val c = coinPool[i]
            c.active = true
            c.x = dto.x
            c.y = dto.y
            c.value = dto.value
            c.spinPhase = worldTimeSec * 4.5f + i
        }

        // Sync power-ups from server
        for (p in powerUpPool) p.active = false
        val pLimit = minOf(serverPowerUps.size, powerUpPool.size)
        for (i in 0 until pLimit) {
            val dto = serverPowerUps[i]
            val p = powerUpPool[i]
            p.active = true
            p.x = dto.x
            p.y = dto.y
            p.type = PowerUpType.entries.find { it.name == dto.type } ?: PowerUpType.SHIELD
            p.pulsePhase = worldTimeSec * 3.8f + i
        }
    }

    fun applyOnlineGameOver(finalScore: Int, maxLength: Int, finalRank: Int, coinsEarned: Int, kills: Int) {
        if (gameOverStats != null) return
        soundEngine?.playDeath()
        soundEngine?.playMatchEnd()
        screenShake = 18f
        sessionCoinsEarned = coinsEarned
        sessionEliminations = kills
        val durationSec = sessionSurvivedSec.toInt()
        val result = onGameOver?.invoke(
            currentMatchId.ifEmpty { UUID.randomUUID().toString() },
            finalScore, maxLength, finalRank, coinsEarned, sessionFoodEaten,
            durationSec, kills, GameMode.ONLINE
        ) ?: Triple(false, 0, 0)
        gameOverStats = GameOverStats(
            finalScore = finalScore,
            maxLength = maxLength,
            finalRank = finalRank,
            coinsEarned = coinsEarned,
            durationSec = durationSec,
            foodCollected = sessionFoodEaten,
            eliminations = kills,
            completedMissionsCount = result.second,
            newlyUnlockedAchievementsCount = result.third,
            isNewRecord = result.first,
            totalSnakes = snakes.size.coerceAtLeast(1),
            mode = GameMode.ONLINE
        )
    }

    private fun resetSessionCounters() {
        currentMatchId = UUID.randomUUID().toString()
        sessionCoinsEarned = 0
        sessionFoodEaten = 0
        sessionEliminations = 0
        sessionSurvivedSec = 0f
        lastSurvivalCoinSec = 0
        lastScoreMilestone = 0
        lastFoodCoinCounter = 0
        lastGrowMilestone = 22
        wasBoostingLastTick = false
    }

    private fun spawnAiNear(ai: Snake, cx: Float, cy: Float, minR: Float, maxR: Float) {
        val ang = Random.nextFloat() * Snake.TWO_PI
        val dist = minR + sqrt(Random.nextFloat()) * (maxR - minR)
        val sx = (cx + cos(ang) * dist).coerceIn(-arenaRadius + 400f, arenaRadius - 400f)
        val sy = (cy + sin(ang) * dist).coerceIn(-arenaRadius + 400f, arenaRadius - 400f)
        val initialLen = when {
            Random.nextFloat() < 0.16f -> 72 + Random.nextInt(80)
            Random.nextFloat() < 0.45f -> 30 + Random.nextInt(40)
            else -> 16 + Random.nextInt(18)
        }
        ai.name = aiNames[Random.nextInt(aiNames.size)]
        ai.skin = SnakeSkins.ALL[Random.nextInt(SnakeSkins.ALL.size)]
        ai.aiPersonality = Random.nextFloat()
        ai.spawnAt(sx, sy, Random.nextFloat() * Snake.TWO_PI, initialLen)
        ai.shieldTimer = 1.0f
    }

    private fun clearPools() {
        for (f in foodPool) f.active = false
        for (c in coinPool) c.active = false
        for (p in powerUpPool) p.active = false
        for (sp in sparkPool) sp.active = false
        for (rw in shockwavePool) rw.active = false
        for (ft in floatingTextPool) ft.active = false
        clearSpatialBuckets()
    }

    private fun seedAmbientFoodNear(cx: Float, cy: Float, count: Int, spread: Float) {
        var spawned = 0
        for (f in foodPool) {
            if (!f.active) {
                val ang = Random.nextFloat() * Snake.TWO_PI
                val dist = sqrt(Random.nextFloat()) * spread
                val fx = (cx + cos(ang) * dist)
                val fy = (cy + sin(ang) * dist)
                if (hypot(fx, fy) < arenaRadius - 120f) {
                    val big = Random.nextFloat() < 0.16f
                    f.active = true
                    f.x = fx
                    f.y = fy
                    f.vx = 0f
                    f.vy = 0f
                    f.radius = if (big) 8.4f + Random.nextFloat() * 2.4f else 4.8f + Random.nextFloat() * 2.4f
                    f.value = if (big) 3 else 1
                    f.colorArgb = foodPalette[Random.nextInt(foodPalette.size)]
                    f.pulsePhase = Random.nextFloat() * Snake.TWO_PI
                    f.isDeathOrb = false
                    f.specialType = SpecialFoodType.NONE
                    f.age = 0f
                    spawned++
                    if (spawned >= count) break
                }
            }
        }
    }

    private fun seedSpecialFoodNear(cx: Float, cy: Float, count: Int, spread: Float) {
        var spawned = 0
        for (f in foodPool) {
            if (!f.active) {
                val ang = Random.nextFloat() * Snake.TWO_PI
                val dist = 200f + sqrt(Random.nextFloat()) * spread
                val fx = cx + cos(ang) * dist
                val fy = cy + sin(ang) * dist
                if (hypot(fx, fy) < arenaRadius - 180f) {
                    val roll = Random.nextFloat()
                    val special = when {
                        roll < 0.34f -> SpecialFoodType.GOLDEN
                        roll < 0.62f -> SpecialFoodType.RARE
                        roll < 0.84f -> SpecialFoodType.ENERGY
                        else -> SpecialFoodType.BONUS
                    }
                    f.active = true
                    f.x = fx
                    f.y = fy
                    f.vx = 0f
                    f.vy = 0f
                    f.isDeathOrb = false
                    f.specialType = special
                    f.pulsePhase = Random.nextFloat() * Snake.TWO_PI
                    f.age = 0f
                    when (special) {
                        SpecialFoodType.GOLDEN -> {
                            f.radius = 11.8f; f.value = 6; f.colorArgb = 0xFFFFD700.toInt()
                        }
                        SpecialFoodType.RARE -> {
                            f.radius = 11.2f; f.value = 4; f.colorArgb = 0xFF22D3EE.toInt()
                        }
                        SpecialFoodType.ENERGY -> {
                            f.radius = 11.4f; f.value = 3; f.colorArgb = 0xFFA855F7.toInt()
                        }
                        SpecialFoodType.BONUS -> {
                            f.radius = 12.6f; f.value = 8; f.colorArgb = 0xFFFF4DA6.toInt()
                        }
                        SpecialFoodType.NONE -> Unit
                    }
                    spawned++
                    if (spawned >= count) break
                }
            }
        }
    }

    private fun seedCoinsNear(cx: Float, cy: Float, count: Int, spread: Float) {
        var spawned = 0
        for (c in coinPool) {
            if (!c.active) {
                val ang = Random.nextFloat() * Snake.TWO_PI
                val dist = 120f + sqrt(Random.nextFloat()) * spread
                val x = cx + cos(ang) * dist
                val y = cy + sin(ang) * dist
                if (hypot(x, y) < arenaRadius - 140f) {
                    c.active = true
                    c.x = x
                    c.y = y
                    c.value = if (Random.nextFloat() < 0.22f) 10 else 5
                    c.spinPhase = Random.nextFloat() * Snake.TWO_PI
                    spawned++
                    if (spawned >= count) break
                }
            }
        }
    }

    private fun seedPowerUpsNear(cx: Float, cy: Float, count: Int, spread: Float) {
        var spawned = 0
        val types = PowerUpType.entries
        for (p in powerUpPool) {
            if (!p.active) {
                val ang = Random.nextFloat() * Snake.TWO_PI
                val dist = 280f + sqrt(Random.nextFloat()) * spread
                val x = cx + cos(ang) * dist
                val y = cy + sin(ang) * dist
                if (hypot(x, y) < arenaRadius - 200f) {
                    p.active = true
                    p.x = x
                    p.y = y
                    p.type = types[Random.nextInt(types.size)]
                    p.pulsePhase = Random.nextFloat() * Snake.TWO_PI
                    spawned++
                    if (spawned >= count) break
                }
            }
        }
    }

    private fun spawnFoodAt(x: Float, y: Float, colorArgb: Int, radius: Float, value: Int, isDeathOrb: Boolean, vx: Float = 0f, vy: Float = 0f) {
        for (f in foodPool) {
            if (!f.active) {
                f.active = true
                f.x = x; f.y = y; f.vx = vx; f.vy = vy
                f.radius = radius; f.value = value; f.colorArgb = colorArgb
                f.pulsePhase = Random.nextFloat() * Snake.TWO_PI
                f.isDeathOrb = isDeathOrb
                f.specialType = SpecialFoodType.NONE
                f.age = 0f
                return
            }
        }
    }

    private fun spawnSpark(x: Float, y: Float, colorArgb: Int, speedScale: Float = 1f) {
        if (graphicsQuality == GraphicsQuality.LOW) return
        for (sp in sparkPool) {
            if (!sp.active) {
                val ang = Random.nextFloat() * Snake.TWO_PI
                val spd = (45f + Random.nextFloat() * 155f) * speedScale
                sp.active = true
                sp.x = x; sp.y = y; sp.vx = cos(ang) * spd; sp.vy = sin(ang) * spd
                sp.life = 0f; sp.maxLife = 0.28f + Random.nextFloat() * 0.34f
                sp.size = 3f + Random.nextFloat() * 4.2f; sp.colorArgb = colorArgb
                return
            }
        }
    }

    private fun spawnDirectionalSpark(x: Float, y: Float, vx: Float, vy: Float, colorArgb: Int, size: Float = 3.5f, lifeSec: Float = 0.28f) {
        if (graphicsQuality == GraphicsQuality.LOW) return
        for (sp in sparkPool) {
            if (!sp.active) {
                sp.active = true
                sp.x = x; sp.y = y; sp.vx = vx; sp.vy = vy
                sp.life = 0f; sp.maxLife = lifeSec
                sp.size = size; sp.colorArgb = colorArgb
                return
            }
        }
    }

    private fun spawnShockwave(x: Float, y: Float, colorArgb: Int, startR: Float, endR: Float, duration: Float = 0.42f, stroke: Float = 4f) {
        if (graphicsQuality == GraphicsQuality.LOW) return
        for (rw in shockwavePool) {
            if (!rw.active) {
                rw.active = true
                rw.x = x; rw.y = y
                rw.startRadius = startR; rw.endRadius = endR
                rw.life = 0f; rw.maxLife = duration
                rw.strokeWidth = stroke; rw.colorArgb = colorArgb
                return
            }
        }
    }

    private fun spawnFloatingText(x: Float, y: Float, text: String, colorArgb: Int) {
        for (ft in floatingTextPool) {
            if (!ft.active) {
                ft.active = true
                ft.x = x; ft.y = y; ft.text = text; ft.colorArgb = colorArgb
                ft.life = 0f; ft.maxLife = 0.95f
                return
            }
        }
    }

    fun step(rawDt: Float) {
        if (isPaused) return
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        worldTimeSec += dt

        if (screenShake > 0f) {
            screenShake = (screenShake - dt * 28f).coerceAtLeast(0f)
        }

        // In ONLINE mode, server owns physics; we transmit inputs & smoothly interpolate visuals at 60 FPS!
        if (gameMode == GameMode.ONLINE) {
            onlineInputSendAccum += dt
            if (onlineInputSendAccum >= 0.05f) { // 20 Hz input stream
                onlineInputSendAccum = 0f
                val sendAngle = if (hasSteeringTarget) desiredPlayerAngle else (getPlayer()?.angle ?: 0f)
                onOnlineInput?.invoke(sendAngle, playerBoostHeld)
            }
            val interp = (dt * 14f).coerceIn(0.08f, 0.65f)
            val angInterp = (dt * 16f).coerceIn(0.10f, 0.72f)
            for (i in snakes.indices) {
                val s = snakes[i]
                if (!s.alive || !s.hasServerTarget) continue
                s.headX += (s.targetHeadX - s.headX) * interp
                s.headY += (s.targetHeadY - s.headY) * interp
                val aDiff = normalizeAngle(s.serverTargetAngle - s.angle)
                s.angle = normalizeAngle(s.angle + aDiff * angInterp)
                s.targetAngle = s.angle
                for (k in 0 until s.segCount) {
                    s.segX[k] += (s.targetSegX[k] - s.segX[k]) * interp
                    s.segY[k] += (s.targetSegY[k] - s.segY[k]) * interp
                }
                val tg = if (s.isBoosting || s.hasTurbo()) 1f else 0f
                s.boostGlow += (tg - s.boostGlow) * (dt * 10f).coerceAtMost(1f)
                if (s.eatPulse > 0f) s.eatPulse = (s.eatPulse - dt * 5f).coerceAtLeast(0f)
                updateBlink(s, dt)
            }
            updateSparksAndText(dt)
            updateCamera(dt)
            return
        }

        // --- OFFLINE / DEMO SIMULATION ---
        val player = getPlayer()
        if (!isDemoMode && player != null && player.alive) {
            sessionSurvivedSec += dt
            // Survival coin reward every 30s (deduplicated strictly by interval marker)
            val interval = (sessionSurvivedSec / 30f).toInt()
            if (interval > lastSurvivalCoinSec) {
                lastSurvivalCoinSec = interval
                awardSessionCoins(10, player.headX, player.headY - 40f, "+۱۰ سکه")
            }
            // Score milestone reward every 250 points
            val milestone = player.displayScore / 250
            if (milestone > lastScoreMilestone) {
                lastScoreMilestone = milestone
                awardSessionCoins(20, player.headX, player.headY - 58f, "+۲۰ سکه")
                soundEngine?.playCoin()
            }
        }

        rebuildSpatialGrid()

        for (i in snakes.indices) {
            val s = snakes[i]
            if (!s.alive) {
                if (!s.isPlayer) {
                    s.respawnTimer -= dt
                    if (s.respawnTimer <= 0f) {
                        val anchorX = player?.headX ?: 0f
                        val anchorY = player?.headY ?: 0f
                        spawnAiNear(s, anchorX, anchorY, minR = 880f, maxR = aiClusterRadius)
                    }
                }
                continue
            }
            // Decay power-up & ability timers
            if (s.shieldTimer > 0f) s.shieldTimer = (s.shieldTimer - dt).coerceAtLeast(0f)
            if (s.coinMagnetTimer > 0f) s.coinMagnetTimer = (s.coinMagnetTimer - dt).coerceAtLeast(0f)
            if (s.turboTimer > 0f) s.turboTimer = (s.turboTimer - dt).coerceAtLeast(0f)
            if (s.foodMagnetTimer > 0f) s.foodMagnetTimer = (s.foodMagnetTimer - dt).coerceAtLeast(0f)
            if (s.invisibilityTimer > 0f) s.invisibilityTimer = (s.invisibilityTimer - dt).coerceAtLeast(0f)
            if (s.slowTimer > 0f) s.slowTimer = (s.slowTimer - dt).coerceAtLeast(0f)
            if (s.abilityActiveTimer > 0f) s.abilityActiveTimer = (s.abilityActiveTimer - dt).coerceAtLeast(0f)
            if (s.abilityCooldownTimer > 0f) s.abilityCooldownTimer = (s.abilityCooldownTimer - dt).coerceAtLeast(0f)
            if (s.foodMagnetCooldownTimer > 0f) s.foodMagnetCooldownTimer = (s.foodMagnetCooldownTimer - dt).coerceAtLeast(0f)

            if (s.isPlayer) updatePlayerSnake(s, dt) else updateAiSnake(s, dt)
            moveSnake(s, dt)
        }

        checkCollisions()
        updateFood(dt)
        updateCoins(dt)
        updatePowerUps(dt)
        updateSparksAndText(dt)
        maintainWorldEntitiesAroundCamera()
        updateCamera(dt)
    }

    /**
     * Activates the temporary Food Magnet ability in offline OR online mode.
     * Strictly pulls nearby food items smoothly toward the snake without changing snake speed.
     */
    fun activateFoodMagnet(): Boolean {
        if (isDemoMode || isPaused) return false
        val player = getPlayer() ?: return false
        if (!player.alive) return false
        if (player.foodMagnetCooldownTimer > 0f || player.hasFoodMagnet()) return false

        if (gameMode == GameMode.ONLINE) {
            onOnlineActivateFoodMagnet?.invoke()
            soundEngine?.playPowerUp()
            return true
        }

        player.foodMagnetTimer = foodMagnetDurationSec
        player.foodMagnetCooldownTimer = foodMagnetCooldownSec
        soundEngine?.playPowerUp()
        spawnShockwave(player.headX, player.headY, PowerUpType.FOOD_MAGNET.colorArgb, player.radius, foodMagnetRadius * 0.55f, 0.42f, 3.6f)
        spawnFloatingText(player.headX, player.headY - 34f, "آهنربای غذا!", PowerUpType.FOOD_MAGNET.colorArgb)
        return true
    }

    /**
     * Activates the equipped skin's active balanced special ability in offline gameplay.
     */
    fun activatePlayerAbility(): Boolean {
        if (gameMode != GameMode.OFFLINE || isDemoMode || isPaused) return false
        val player = getPlayer() ?: return false
        if (!player.alive) return false
        val ability = player.skin.ability
        if (ability.isPassive || ability == SkinAbility.NONE) return false
        if (player.abilityCooldownTimer > 0f) return false

        player.abilityActiveTimer = ability.durationSec
        player.abilityCooldownTimer = ability.cooldownSec
        soundEngine?.playAbility()
        spawnSpark(player.headX, player.headY, ability.accentHex.toInt(), 1.6f)
        spawnFloatingText(player.headX, player.headY - 30f, ability.titleFa, ability.accentHex.toInt())

        when (ability) {
            SkinAbility.FIRE_DASH -> {
                player.turboTimer = maxOf(player.turboTimer, ability.durationSec)
            }
            SkinAbility.ELECTRIC_BURST -> {
                player.turboTimer = maxOf(player.turboTimer, ability.durationSec)
            }
            SkinAbility.ICE_NOVA -> {
                val rangeSq = 460f * 460f
                for (other in snakes) {
                    if (!other.alive || other.isPlayer) continue
                    val dx = other.headX - player.headX
                    val dy = other.headY - player.headY
                    if (dx * dx + dy * dy <= rangeSq) {
                        other.slowTimer = maxOf(other.slowTimer, ability.durationSec)
                        spawnSpark(other.headX, other.headY, 0xFF38BDF8.toInt(), 1.0f)
                    }
                }
            }
            SkinAbility.TOXIC_CLOUD -> {
                var closest: Snake? = null
                var closestDistSq = 540f * 540f
                for (other in snakes) {
                    if (!other.alive || other.isPlayer) continue
                    val dx = other.headX - player.headX
                    val dy = other.headY - player.headY
                    val dSq = dx * dx + dy * dy
                    if (dSq < closestDistSq) {
                        closestDistSq = dSq
                        closest = other
                    }
                }
                closest?.let {
                    it.slowTimer = maxOf(it.slowTimer, ability.durationSec)
                    spawnSpark(it.headX, it.headY, 0xFF84CC16.toInt(), 1.2f)
                }
            }
            SkinAbility.FOOD_PULL -> {
                player.foodMagnetTimer = maxOf(player.foodMagnetTimer, ability.durationSec)
            }
            SkinAbility.COIN_PULL -> {
                player.coinMagnetTimer = maxOf(player.coinMagnetTimer, ability.durationSec)
            }
            SkinAbility.SHADOW_STEALTH -> {
                player.invisibilityTimer = maxOf(player.invisibilityTimer, ability.durationSec)
            }
            SkinAbility.PANDA_SHIELD -> {
                player.shieldTimer = maxOf(player.shieldTimer, ability.durationSec)
            }
            else -> Unit
        }
        return true
    }

    private fun awardSessionCoins(amount: Int, x: Float, y: Float, label: String) {
        val player = getPlayer()
        val bonus = if (player != null && player.skin.ability == SkinAbility.COIN_BONUS) {
            kotlin.math.ceil(amount * 1.15f).toInt()
        } else {
            amount
        }
        sessionCoinsEarned += bonus
        spawnFloatingText(x, y, if (bonus > amount) "+${com.example.data.PersianFormat.rawNumber(bonus)}!" else label, 0xFFFFD166.toInt())
    }

    private fun updatePlayerSnake(s: Snake, dt: Float) {
        if (hasSteeringTarget) s.targetAngle = desiredPlayerAngle
        val canBoost = s.hasTurbo() || s.targetLength > Snake.MIN_SEGMENTS + 2f
        val nowBoosting = (playerBoostHeld || s.hasTurbo()) && canBoost
        if (nowBoosting && !wasBoostingLastTick) {
            soundEngine?.playBoostStart()
        }
        wasBoostingLastTick = nowBoosting
        s.isBoosting = nowBoosting
        if (s.isBoosting && !s.hasTurbo()) soundEngine?.playBoostTick()
        updateBlink(s, dt)
    }

    private fun updateAiSnake(s: Snake, dt: Float) {
        updateBlink(s, dt)
        s.aiDecisionTimer -= dt
        if (s.aiBoostTimer > 0f) s.aiBoostTimer -= dt

        val player = getPlayer()
        val distFromCenter = hypot(s.headX, s.headY)
        val softLimit = if (isDemoMode) 1150f else arenaRadius - 500f

        if (distFromCenter > softLimit) {
            s.aiDesiredAngle = atan2(-s.headY, -s.headX)
            s.aiDecisionTimer = 0.25f
            s.isBoosting = false
        } else if (!isDemoMode && player != null && hypot(s.headX - player.headX, s.headY - player.headY) > aiClusterRadius * 1.4f) {
            // Gently keep action around the player in the vast world!
            s.aiDesiredAngle = atan2(player.headY - s.headY, player.headX - s.headX)
            s.aiDecisionTimer = 0.6f
        } else if (s.aiDecisionTimer <= 0f) {
            s.aiDecisionTimer = 0.14f + Random.nextFloat() * 0.22f
            var avoidAngle = Float.NaN
            var dangerClosest = Float.MAX_VALUE
            val lookDist = 115f + s.radius * 3.8f
            val rays = floatArrayOf(0f, 0.42f, -0.42f, 0.85f, -0.85f)
            for (offset in rays) {
                val testA = s.angle + offset
                val tx = s.headX + cos(testA) * lookDist * 0.65f
                val ty = s.headY + sin(testA) * lookDist * 0.65f
                val hitDist = probeObstacleDistance(s, tx, ty, lookDist * 0.72f)
                if (hitDist < dangerClosest) {
                    dangerClosest = hitDist
                    avoidAngle = normalizeAngle(s.angle + if (offset >= 0f) -1.35f else 1.35f)
                }
            }
            if (!avoidAngle.isNaN() && dangerClosest < lookDist * 0.78f && !s.hasShield()) {
                s.aiDesiredAngle = avoidAngle
                if (s.aiPersonality > 0.52f && s.targetLength > 26f && dangerClosest < lookDist * 0.48f) {
                    s.aiBoostTimer = 0.42f
                }
            } else if (!isDemoMode) {
                val targetFood = findBestFoodForAi(s)
                if (targetFood != null) {
                    s.aiDesiredAngle = atan2(targetFood.y - s.headY, targetFood.x - s.headX)
                    val d = hypot(targetFood.x - s.headX, targetFood.y - s.headY)
                    if (targetFood.isDeathOrb && d in 80f..340f && s.targetLength > 24f && s.aiPersonality > 0.35f) {
                        s.aiBoostTimer = 0.4f
                    }
                } else {
                    s.aiDesiredAngle = normalizeAngle(s.angle + (Random.nextFloat() - 0.5f) * 0.85f)
                }
            } else {
                s.aiDesiredAngle = normalizeAngle(s.angle + (Random.nextFloat() - 0.5f) * 0.55f)
            }
        }
        s.targetAngle = s.aiDesiredAngle
        s.isBoosting = !isDemoMode && (s.aiBoostTimer > 0f || s.hasTurbo()) && s.targetLength > Snake.MIN_SEGMENTS + 5f
    }

    private fun updateBlink(s: Snake, dt: Float) {
        s.blinkTimer -= dt
        if (s.blinkTimer <= 0f) {
            s.blinkTimer = 2.8f + Random.nextFloat() * 3.5f
            s.blinkAmount = 1f
        } else if (s.blinkAmount > 0f) {
            s.blinkAmount = (s.blinkAmount - dt * 6.5f).coerceAtLeast(0f)
        }
    }

    private fun findBestFoodForAi(s: Snake): FoodParticle? {
        var best: FoodParticle? = null
        var bestScore = Float.NEGATIVE_INFINITY
        val searchRangeSq = (460f + s.radius * 4f) * (460f + s.radius * 4f)
        val stride = if (s.aiPersonality > 0.6f) 2 else 3
        var i = Random.nextInt(stride)
        while (i < foodPool.size) {
            val f = foodPool[i]
            if (f.active) {
                val dx = f.x - s.headX
                val dy = f.y - s.headY
                val dSq = dx * dx + dy * dy
                if (dSq < searchRangeSq) {
                    val weight = if (f.isDeathOrb) 4.4f else f.value.toFloat()
                    val candidateScore = weight / (sqrt(dSq) + 35f)
                    if (candidateScore > bestScore) {
                        bestScore = candidateScore
                        best = f
                    }
                }
            }
            i += stride
        }
        return best
    }

    private fun probeObstacleDistance(self: Snake, cx: Float, cy: Float, radius: Float): Float {
        val minBX = ((cx - radius) / gridCellSize).toInt()
        val maxBX = ((cx + radius) / gridCellSize).toInt()
        val minBY = ((cy - radius) / gridCellSize).toInt()
        val maxBY = ((cy + radius) / gridCellSize).toInt()
        var minDistSq = Float.MAX_VALUE
        for (bx in minBX..maxBX) {
            for (by in minBY..maxBY) {
                val bucket = segmentBuckets[packKey(bx, by)] ?: continue
                for (entry in bucket) {
                    val otherId = (entry ushr 32).toInt()
                    if (otherId == self.id) continue
                    val segIdx = (entry and 0xFFFFFFFFL).toInt()
                    val other = snakes.getOrNull(otherId) ?: continue
                    if (!other.alive || segIdx >= other.segCount) continue
                    val dx = other.segX[segIdx] - cx
                    val dy = other.segY[segIdx] - cy
                    val dSq = dx * dx + dy * dy
                    val safeR = other.radius + self.radius * 1.15f
                    if (dSq < safeR * safeR && dSq < minDistSq) minDistSq = dSq
                }
            }
        }
        return if (minDistSq < Float.MAX_VALUE) sqrt(minDistSq) else Float.MAX_VALUE
    }

    private fun moveSnake(s: Snake, dt: Float) {
        val sizeFactor = ((s.radius - 13.5f) / 22f).coerceIn(0f, 1f)
        val sensFactor = if (s.isPlayer) 0.72f + controlSensitivity * 0.68f else 1.0f
        val turnSpeed = (if (s.isBoosting) 4.2f else 5.0f - sizeFactor * 1.05f) * sensFactor

        val diff = normalizeAngle(s.targetAngle - s.angle)
        val maxTurn = turnSpeed * dt
        s.angle = normalizeAngle(s.angle + diff.coerceIn(-maxTurn, maxTurn))

        val baseSpeed = if (isDemoMode) 148f else 212f - sizeFactor * 12f
        val mult = when {
            s.hasTurbo() -> 2.18f
            s.isBoosting -> 1.90f
            else -> 1.0f
        }
        val slowMult = if (s.isSlowed()) 0.62f else 1.0f
        val targetSpeed = baseSpeed * mult * slowMult
        s.speed += (targetSpeed - s.speed) * (dt * 11f).coerceAtMost(1f)

        s.headX += cos(s.angle) * s.speed * dt
        s.headY += sin(s.angle) * s.speed * dt

        val targetGlow = if (s.isBoosting || s.hasTurbo()) 1f else 0f
        s.boostGlow += (targetGlow - s.boostGlow) * (dt * 10f).coerceAtMost(1f)
        if (s.eatPulse > 0f) s.eatPulse = (s.eatPulse - dt * 5f).coerceAtLeast(0f)

        // Turbo Surge power-up gives FREE boosting without consuming length!
        if (s.isBoosting && !s.hasTurbo() && s.targetLength > Snake.MIN_SEGMENTS + 1f) {
            val burn = 5.2f * dt
            s.targetLength = (s.targetLength - burn).coerceAtLeast(Snake.MIN_SEGMENTS.toFloat())
            s.score = (s.score - burn * 2.0f).coerceAtLeast(0f)
            s.boostDropAccum += dt
            if (s.boostDropAccum >= 0.14f) {
                s.boostDropAccum = 0f
                val tailIdx = (s.segCount - 1).coerceAtLeast(0)
                spawnFoodAt(
                    s.segX[tailIdx] + (Random.nextFloat() - 0.5f) * s.radius * 0.6f,
                    s.segY[tailIdx] + (Random.nextFloat() - 0.5f) * s.radius * 0.6f,
                    s.skin.glowColor, 5.2f, 1, false
                )
            }
        }

        // Subtle speed particles behind boosting snakes (gated by quality)
        if ((s.isBoosting || s.hasTurbo()) && graphicsQuality != GraphicsQuality.LOW) {
            val spawnChance = if (s.isPlayer) (if (graphicsQuality == GraphicsQuality.HIGH) 0.55f else 0.30f) else 0.12f
            if (Random.nextFloat() < spawnChance) {
                val tailIdx = (s.segCount - 1).coerceAtLeast(0)
                val backAng = s.angle + PI.toFloat() + (Random.nextFloat() - 0.5f) * 0.65f
                val spd = 65f + Random.nextFloat() * 110f
                val perpShift = (Random.nextFloat() - 0.5f) * s.radius * 1.1f
                val px = s.segX[tailIdx] - sin(s.angle) * perpShift
                val py = s.segY[tailIdx] + cos(s.angle) * perpShift
                spawnDirectionalSpark(
                    px, py, cos(backAng) * spd, sin(backAng) * spd,
                    if (s.hasTurbo()) PowerUpType.TURBO_SURGE.colorArgb else s.skin.glowColor,
                    size = 2.6f + Random.nextFloat() * 2.8f,
                    lifeSec = 0.24f + Random.nextFloat() * 0.18f
                )
            }
        }
        s.advanceSpine()
    }

    private fun checkCollisions() {
        if (isDemoMode) return
        for (i in snakes.indices) {
            val s = snakes[i]
            if (!s.alive) continue

            // Outer world boundary (placed very far out at 8500!)
            val distFromCenter = hypot(s.headX, s.headY)
            if (distFromCenter + s.radius * 0.6f >= arenaRadius) {
                killSnake(s, killerId = -1)
                continue
            }

            if (s.hasShield()) continue // Shield protects against enemy bodies!

            val checkR = s.radius + 38f
            val minBX = ((s.headX - checkR) / gridCellSize).toInt()
            val maxBX = ((s.headX + checkR) / gridCellSize).toInt()
            val minBY = ((s.headY - checkR) / gridCellSize).toInt()
            val maxBY = ((s.headY + checkR) / gridCellSize).toInt()

            var died = false
            outer@ for (bx in minBX..maxBX) {
                for (by in minBY..maxBY) {
                    val bucket = segmentBuckets[packKey(bx, by)] ?: continue
                    for (entry in bucket) {
                        val otherId = (entry ushr 32).toInt()
                        if (otherId == s.id) continue
                        val segIdx = (entry and 0xFFFFFFFFL).toInt()
                        val other = snakes.getOrNull(otherId) ?: continue
                        if (!other.alive || segIdx >= other.segCount) continue
                        val dx = s.headX - other.segX[segIdx]
                        val dy = s.headY - other.segY[segIdx]
                        val hitDist = s.radius * 0.66f + other.radius * 0.78f
                        if (dx * dx + dy * dy < hitDist * hitDist) {
                            killSnake(s, killerId = otherId)
                            died = true
                            break@outer
                        }
                    }
                }
            }
            if (died) continue
        }
    }

    private fun killSnake(s: Snake, killerId: Int) {
        if (!s.alive) return
        s.alive = false
        s.isBoosting = false

        // Award elimination bonus if player caused the crash!
        if (!s.isPlayer && killerId == 0) {
            sessionEliminations++
            awardSessionCoins(25, s.headX, s.headY - 24f, "+۲۵ شکار!")
            soundEngine?.playCoin()
        }

        // Satisfying shockwave burst & glowing explosion particles
        spawnShockwave(s.headX, s.headY, s.skin.glowColor, s.radius * 0.9f, s.radius * 5.2f, 0.48f, 5.5f)
        val step = (s.segCount / 40).coerceAtLeast(2)
        var i = 0
        while (i < s.segCount) {
            val sx = s.segX[i] + (Random.nextFloat() - 0.5f) * s.radius * 1.4f
            val sy = s.segY[i] + (Random.nextFloat() - 0.5f) * s.radius * 1.4f
            val orbColor = s.skin.segmentColor(i, s.segCount, worldTimeSec)
            val ang = Random.nextFloat() * Snake.TWO_PI
            val drift = 16f + Random.nextFloat() * 58f
            spawnFoodAt(sx, sy, orbColor, 8.8f + Random.nextFloat() * 3.8f, 4, true, cos(ang) * drift, sin(ang) * drift)
            if (i % (step * 2) == 0) {
                spawnSpark(sx, sy, orbColor, 1.45f)
                if (graphicsQuality == GraphicsQuality.HIGH) spawnSpark(sx, sy, 0xFFFFFFFF.toInt(), 1.1f)
            }
            i += step
        }

        if (s.isPlayer) {
            screenShake = 20f
            soundEngine?.playDeath()
            soundEngine?.playMatchEnd()
            val finalRank = computeRank(s.id)
            val durationSec = sessionSurvivedSec.toInt()
            val result = onGameOver?.invoke(
                currentMatchId.ifEmpty { UUID.randomUUID().toString() },
                s.displayScore,
                s.maxLengthReached,
                finalRank,
                sessionCoinsEarned,
                sessionFoodEaten,
                durationSec,
                sessionEliminations,
                GameMode.OFFLINE
            ) ?: Triple(false, 0, 0)
            gameOverStats = GameOverStats(
                finalScore = s.displayScore,
                maxLength = s.maxLengthReached,
                finalRank = finalRank,
                coinsEarned = sessionCoinsEarned,
                durationSec = durationSec,
                foodCollected = sessionFoodEaten,
                eliminations = sessionEliminations,
                completedMissionsCount = result.second,
                newlyUnlockedAchievementsCount = result.third,
                isNewRecord = result.first,
                totalSnakes = snakes.size,
                mode = GameMode.OFFLINE
            )
        } else {
            s.respawnTimer = 1.6f + Random.nextFloat() * 2.2f
        }
    }

    private fun updateFood(dt: Float) {
        for (f in foodPool) {
            if (!f.active) continue
            f.age += dt
            f.pulsePhase += dt * (if (f.isDeathOrb) 5.2f else 3.1f)
            if (f.vx != 0f || f.vy != 0f) {
                f.x += f.vx * dt; f.y += f.vy * dt
                val damp = (1f - dt * 3.6f).coerceAtLeast(0f)
                f.vx *= damp; f.vy *= damp
                if (kotlin.math.abs(f.vx) < 0.8f) f.vx = 0f
                if (kotlin.math.abs(f.vy) < 0.8f) f.vy = 0f
            }

            for (i in snakes.indices) {
                val s = snakes[i]
                if (!s.alive) continue
                val dx = s.headX - f.x
                val dy = s.headY - f.y
                val eatR = s.radius + f.radius * 0.9f
                val magnetR = if (s.hasFoodMagnet()) s.radius + foodMagnetRadius else s.radius * 3.2f + f.radius
                val dSq = dx * dx + dy * dy
                if (dSq <= eatR * eatR) {
                    val basePts = f.value * (if (f.isDeathOrb) 3.5f else 2.2f)
                    val scoreMult = if (s.skin.ability == SkinAbility.RAINBOW_FEAST) 1.10f else 1.0f
                    s.score += basePts * scoreMult
                    s.targetLength = (s.targetLength + f.value * 0.42f).coerceAtMost(1150f)
                    s.eatPulse = 1f
                    if (s.isPlayer) {
                        sessionFoodEaten++
                        lastFoodCoinCounter++
                        if (lastFoodCoinCounter >= 8) {
                            lastFoodCoinCounter = 0
                            sessionCoinsEarned += 2
                        }
                        if (f.specialType != SpecialFoodType.NONE) {
                            when (f.specialType) {
                                SpecialFoodType.GOLDEN -> {
                                    s.score += 28f * scoreMult
                                    s.targetLength = (s.targetLength + 2.5f).coerceAtMost(1150f)
                                    spawnFloatingText(f.x, f.y - 20f, "طلایی! +۲۸", 0xFFFFD700.toInt())
                                }
                                SpecialFoodType.RARE -> {
                                    awardSessionCoins(10, f.x, f.y - 20f, "کمیاب! +۱۰ سکه")
                                }
                                SpecialFoodType.ENERGY -> {
                                    s.turboTimer = maxOf(s.turboTimer, 4.0f)
                                    spawnFloatingText(f.x, f.y - 20f, "انرژی بوست!", 0xFFA855F7.toInt())
                                }
                                SpecialFoodType.BONUS -> {
                                    s.score += 36f * scoreMult
                                    s.targetLength = (s.targetLength + 5.0f).coerceAtMost(1150f)
                                    spawnFloatingText(f.x, f.y - 20f, "بونوس ویژه!", 0xFFFF4DA6.toInt())
                                }
                                SpecialFoodType.NONE -> Unit
                            }
                            soundEngine?.playSpecialFood(f.specialType)
                            repeat(4) { spawnSpark(f.x, f.y, f.colorArgb, 1.35f) }
                            spawnShockwave(f.x, f.y, f.colorArgb, f.radius * 0.9f, f.radius * 4.8f, 0.36f, 3.6f)
                        } else {
                            soundEngine?.playFood(isBig = f.isDeathOrb || f.value >= 3)
                            val sparkBurst = when {
                                f.isDeathOrb -> 6
                                f.value >= 3 -> 4
                                graphicsQuality == GraphicsQuality.HIGH -> 3
                                graphicsQuality == GraphicsQuality.MEDIUM -> 2
                                else -> 1
                            }
                            repeat(sparkBurst) {
                                spawnSpark(f.x, f.y, if (it == 0) 0xFFFFFFFF.toInt() else f.colorArgb, if (f.isDeathOrb) 1.15f else 0.72f)
                            }
                            if (f.isDeathOrb || f.value >= 3) {
                                spawnShockwave(f.x, f.y, f.colorArgb, f.radius * 0.75f, f.radius * 4.2f, 0.30f, 3.0f)
                                val gained = (basePts * scoreMult).toInt().coerceAtLeast(1)
                                spawnFloatingText(
                                    f.x,
                                    f.y - 16f,
                                    "+${com.example.data.PersianFormat.rawNumber(gained)}",
                                    f.colorArgb
                                )
                            } else if (graphicsQuality == GraphicsQuality.HIGH) {
                                spawnShockwave(f.x, f.y, f.colorArgb, f.radius * 0.6f, f.radius * 2.7f, 0.20f, 1.8f)
                            }
                        }
                        if (s.displayLength >= lastGrowMilestone + 15) {
                            lastGrowMilestone = s.displayLength
                            soundEngine?.playGrow()
                        }
                    } else if (f.specialType == SpecialFoodType.BONUS) {
                        s.score += 20f
                        s.targetLength = (s.targetLength + 3f).coerceAtMost(1150f)
                    } else if (f.specialType == SpecialFoodType.ENERGY) {
                        s.turboTimer = maxOf(s.turboTimer, 3.0f)
                    }
                    f.active = false
                    f.specialType = SpecialFoodType.NONE
                    break
                } else if (dSq <= magnetR * magnetR) {
                    val d = sqrt(dSq).coerceAtLeast(1f)
                    val pull = if (s.hasFoodMagnet()) {
                        520f * (1f - d / magnetR) + 125f
                    } else {
                        (if (s.isBoosting) 420f else 270f) * (1f - d / magnetR)
                    }
                    f.x += (dx / d) * pull * dt
                    f.y += (dy / d) * pull * dt
                }
            }
        }
    }

    private fun updateCoins(dt: Float) {
        for (c in coinPool) {
            if (!c.active) continue
            c.spinPhase += dt * 4.5f
            val player = getPlayer() ?: continue
            if (!player.alive) continue
            val dx = player.headX - c.x
            val dy = player.headY - c.y
            val eatR = player.radius + 18f
            val magR = if (player.hasCoinMagnet()) 320f + player.radius * 4f else player.radius * 3.5f + 24f
            val dSq = dx * dx + dy * dy
            if (dSq <= eatR * eatR) {
                awardSessionCoins(c.value, c.x, c.y - 16f, "+${com.example.data.PersianFormat.rawNumber(c.value)}")
                soundEngine?.playCoin()
                spawnSpark(c.x, c.y, 0xFFFFD166.toInt(), 0.95f)
                spawnSpark(c.x, c.y, 0xFFFFFFFF.toInt(), 0.75f)
                spawnShockwave(c.x, c.y, 0xFFFFC845.toInt(), 10f, 42f, 0.30f, 3f)
                c.active = false
            } else if (dSq <= magR * magR) {
                val d = sqrt(dSq).coerceAtLeast(1f)
                val pull = (if (player.hasCoinMagnet()) 650f else 310f) * (1f - d / magR)
                c.x += (dx / d) * pull * dt
                c.y += (dy / d) * pull * dt
            }
        }
    }

    private fun updatePowerUps(dt: Float) {
        for (p in powerUpPool) {
            if (!p.active) continue
            p.pulsePhase += dt * 3.8f
            val player = getPlayer() ?: continue
            if (!player.alive) continue
            val dx = player.headX - p.x
            val dy = player.headY - p.y
            val r = player.radius + 24f
            if (dx * dx + dy * dy <= r * r) {
                when (p.type) {
                    PowerUpType.SHIELD -> player.shieldTimer = p.type.durationSec
                    PowerUpType.COIN_MAGNET -> player.coinMagnetTimer = p.type.durationSec
                    PowerUpType.TURBO_SURGE -> player.turboTimer = p.type.durationSec
                    PowerUpType.FOOD_MAGNET -> player.foodMagnetTimer = p.type.durationSec
                    PowerUpType.INVISIBILITY -> player.invisibilityTimer = p.type.durationSec
                }
                soundEngine?.playPowerUp()
                repeat(3) { spawnSpark(p.x, p.y, p.type.colorArgb, 1.45f) }
                spawnShockwave(p.x, p.y, p.type.colorArgb, 14f, 76f, 0.42f, 4.2f)
                val text = when (p.type) {
                    PowerUpType.SHIELD -> "سپر فعال!"
                    PowerUpType.COIN_MAGNET -> "آهنربای سکه!"
                    PowerUpType.TURBO_SURGE -> "سرعت انفجاری!"
                    PowerUpType.FOOD_MAGNET -> "جذب غذا!"
                    PowerUpType.INVISIBILITY -> "نامرئی شدن!"
                }
                spawnFloatingText(p.x, p.y - 24f, text, p.type.colorArgb)
                p.active = false
            }
        }
    }

    private fun updateSparksAndText(dt: Float) {
        for (sp in sparkPool) {
            if (!sp.active) continue
            sp.life += dt
            if (sp.life >= sp.maxLife) { sp.active = false; continue }
            sp.x += sp.vx * dt; sp.y += sp.vy * dt
            val damp = (1f - dt * 3.0f).coerceAtLeast(0f)
            sp.vx *= damp; sp.vy *= damp
        }
        for (rw in shockwavePool) {
            if (!rw.active) continue
            rw.life += dt
            if (rw.life >= rw.maxLife) rw.active = false
        }
        for (ft in floatingTextPool) {
            if (!ft.active) continue
            ft.life += dt
            if (ft.life >= ft.maxLife) { ft.active = false; continue }
            ft.y -= 55f * dt
        }
    }

    private fun maintainWorldEntitiesAroundCamera() {
        val cx = camX
        val cy = camY
        val cullDist = if (isDemoMode) 1700f else aiClusterRadius * 1.45f
        val cullSq = cullDist * cullDist

        var foodNear = 0
        var specialNear = 0
        for (f in foodPool) {
            if (!f.active) continue
            val dx = f.x - cx; val dy = f.y - cy
            if (dx * dx + dy * dy > cullSq && !f.isDeathOrb) {
                f.active = false
                f.specialType = SpecialFoodType.NONE
            } else {
                foodNear++
                if (f.specialType != SpecialFoodType.NONE) specialNear++
            }
        }
        val desiredFood = if (isDemoMode) 360 else when (graphicsQuality) {
            GraphicsQuality.LOW -> 520
            GraphicsQuality.MEDIUM -> 680
            GraphicsQuality.HIGH -> 800
        }
        if (foodNear < desiredFood) {
            seedAmbientFoodNear(cx, cy, (desiredFood - foodNear).coerceAtMost(18), if (isDemoMode) 1400f else aiClusterRadius * 1.15f)
        }
        if (!isDemoMode && specialNear < 16) {
            seedSpecialFoodNear(cx, cy, (16 - specialNear).coerceAtMost(2), aiClusterRadius * 1.05f)
        }

        if (!isDemoMode) {
            var coinsNear = 0
            for (c in coinPool) {
                if (!c.active) continue
                val dx = c.x - cx; val dy = c.y - cy
                if (dx * dx + dy * dy > cullSq) c.active = false else coinsNear++
            }
            if (coinsNear < 65) seedCoinsNear(cx, cy, (65 - coinsNear).coerceAtMost(6), aiClusterRadius * 1.1f)

            var puNear = 0
            for (p in powerUpPool) {
                if (!p.active) continue
                val dx = p.x - cx; val dy = p.y - cy
                if (dx * dx + dy * dy > cullSq) p.active = false else puNear++
            }
            if (puNear < 10) seedPowerUpsNear(cx, cy, 1, aiClusterRadius)
        }
    }

    private fun updateCamera(dt: Float) {
        if (isDemoMode) {
            camX = sin(worldTimeSec * 0.13f) * 280f
            camY = cos(worldTimeSec * 0.10f) * 190f
            camZoom = 0.72f + sin(worldTimeSec * 0.16f) * 0.05f
            return
        }
        val player = getPlayer() ?: return
        if (player.alive) {
            val leadMag = if (player.isBoosting || player.hasTurbo()) 54f else 28f
            val leadX = cos(player.angle) * leadMag
            val leadY = sin(player.angle) * leadMag
            val smooth = (dt * (if (gameMode == GameMode.ONLINE) 7.5f else 6.5f)).coerceAtMost(1f)
            camX += (player.headX + leadX - camX) * smooth
            camY += (player.headY + leadY - camY) * smooth

            val growthRatio = ((player.targetLength - Snake.MIN_SEGMENTS) / 420f).coerceIn(0f, 1f)
            val boostOut = if (player.isBoosting || player.hasTurbo()) 0.045f else 0f
            // Bounded gradual zoom-out so even huge snakes never shrink excessively
            val targetZoom = (0.98f - growthRatio * 0.44f - boostOut).coerceIn(0.50f, 1.00f)
            camZoom += (targetZoom - camZoom) * (dt * 2.0f).coerceAtMost(1f)
        }
    }

    private fun clearSpatialBuckets() {
        for (list in segmentBuckets.values) { list.clear(); bucketPool.addLast(list) }
        segmentBuckets.clear()
    }

    private fun rebuildSpatialGrid() {
        clearSpatialBuckets()
        for (i in snakes.indices) {
            val s = snakes[i]
            if (!s.alive) continue
            var seg = 0
            while (seg < s.segCount) {
                val bx = (s.segX[seg] / gridCellSize).toInt()
                val by = (s.segY[seg] / gridCellSize).toInt()
                val list = segmentBuckets.getOrPut(packKey(bx, by)) {
                    if (bucketPool.isNotEmpty()) bucketPool.removeLast() else ArrayList(8)
                }
                list.add((s.id.toLong() shl 32) or (seg.toLong() and 0xFFFFFFFFL))
                seg += 2
            }
        }
    }

    private fun packKey(x: Int, y: Int): Long = (x.toLong() shl 32) xor (y.toLong() and 0xFFFFFFFFL)

    fun getPlayer(): Snake? = when (gameMode) {
        GameMode.OFFLINE -> snakes.firstOrNull { it.isPlayer }
        GameMode.ONLINE -> snakes.firstOrNull { it.id == localOnlinePlayerId }
    }

    private fun computeRank(snakeId: Int): Int {
        val targetScore = snakes.firstOrNull { it.id == snakeId }?.score ?: return snakes.size.coerceAtLeast(1)
        var rank = 1
        for (s in snakes) {
            if (s.alive && s.id != snakeId && s.score > targetScore) rank++
        }
        return rank
    }

    fun buildHudSnapshot(): HudSnapshot {
        sortedSnakesBuffer.clear()
        for (s in snakes) {
            if (s.alive || s.isPlayer) sortedSnakesBuffer.add(s)
        }
        sortedSnakesBuffer.sortByDescending { it.score }

        val fullList = ArrayList<LeaderboardEntry>(minOf(25, sortedSnakesBuffer.size))
        for (i in 0 until minOf(25, sortedSnakesBuffer.size)) {
            val s = sortedSnakesBuffer[i]
            fullList.add(
                LeaderboardEntry(s.id, s.name, s.displayScore, i + 1, s.isPlayer, s.skin.primaryColor)
            )
        }

        val player = getPlayer()
        val pRank = if (player != null) {
            val idx = sortedSnakesBuffer.indexOfFirst { it.id == player.id }
            if (idx >= 0) idx + 1 else snakes.size.coerceAtLeast(1)
        } else 1

        val activePUs = ArrayList<ActivePowerUpUi>(5)
        if (player != null && player.alive) {
            if (player.shieldTimer > 0f) activePUs.add(ActivePowerUpUi(PowerUpType.SHIELD, player.shieldTimer))
            if (player.coinMagnetTimer > 0f) activePUs.add(ActivePowerUpUi(PowerUpType.COIN_MAGNET, player.coinMagnetTimer))
            if (player.turboTimer > 0f) activePUs.add(ActivePowerUpUi(PowerUpType.TURBO_SURGE, player.turboTimer))
            if (player.foodMagnetTimer > 0f) activePUs.add(ActivePowerUpUi(PowerUpType.FOOD_MAGNET, player.foodMagnetTimer))
            if (player.invisibilityTimer > 0f) activePUs.add(ActivePowerUpUi(PowerUpType.INVISIBILITY, player.invisibilityTimer))
        }

        return HudSnapshot(
            mode = gameMode,
            score = player?.displayScore ?: 0,
            length = player?.displayLength ?: Snake.MIN_SEGMENTS,
            rank = pRank,
            totalSnakes = snakes.size.coerceAtLeast(1),
            sessionCoins = sessionCoinsEarned,
            eliminations = sessionEliminations,
            isBoosting = player?.isBoosting == true,
            ability = player?.skin?.ability ?: SkinAbility.NONE,
            abilityCooldownSec = player?.abilityCooldownTimer ?: 0f,
            abilityActiveSec = player?.abilityActiveTimer ?: 0f,
            foodMagnetActiveSec = player?.foodMagnetTimer ?: 0f,
            foodMagnetCooldownSec = player?.foodMagnetCooldownTimer ?: 0f,
            topFive = fullList.take(5),
            fullLeaderboard = fullList,
            activePowerUps = activePUs,
            isPaused = isPaused,
            connectionStatus = connectionStatus,
            roomCode = currentRoomCode,
            pingMs = pingMs,
            gameOverStats = gameOverStats
        )
    }
}

// Lightweight DTOs used for real server-authoritative WebSocket snapshots
data class OnlineSnakeDto(
    val id: Int,
    val name: String,
    val skinId: String,
    val alive: Boolean,
    val headX: Float,
    val headY: Float,
    val angle: Float,
    val score: Int,
    val length: Int,
    val boosting: Boolean,
    val shieldSec: Float,
    val coinMagnetSec: Float,
    val turboSec: Float,
    val foodMagnetSec: Float,
    val foodMagnetCooldownSec: Float = 0f,
    val invisibilitySec: Float = 0f,
    val segX: FloatArray,
    val segY: FloatArray
)

data class OnlineFoodDto(
    val x: Float, val y: Float, val radius: Float, val value: Int, val colorArgb: Int, val isDeathOrb: Boolean
)

data class OnlineCoinDto(val x: Float, val y: Float, val value: Int)
data class OnlinePowerUpDto(val x: Float, val y: Float, val type: String)
