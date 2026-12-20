package com.example.game

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.GraphicsQuality
import com.example.data.PowerUpType
import com.example.data.SpecialFoodType
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Premium MARSTAN Canvas renderer:
 * - Rich dark neon cosmic arena with dual-scale geometric sectors & subtle ambient lighting pools
 * - Glossy, gap-free snakes with soft drop shadows, boost light ribbon trails, and expressive heads
 * - Tiered glowing food orbs (normal / big gem / luminous death pearls) with smooth bob/pulse animation
 * - Shockwave rings & directional speed spark streaks
 * - Compact bottom-left minimap (keeping bottom-right clear for right-thumb joystick & BOOST)
 */
class GameRenderer(context: Context) {

    private val persianTypeface: Typeface? = try {
        ResourcesCompat.getFont(context, R.font.vazirmatn)
    } catch (_: Exception) {
        null
    }

    private val nameTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(238, 243, 246, 255)
        textAlign = Paint.Align.CENTER
        typeface = persianTypeface
        setShadowLayer(6f, 0f, 2f, android.graphics.Color.argb(210, 4, 8, 20))
    }

    private val playerNameTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(255, 255, 255, 255)
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(persianTypeface, Typeface.BOLD)
        setShadowLayer(9f, 0f, 2f, android.graphics.Color.argb(230, 0, 229, 160))
    }

    private val floatTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(persianTypeface, Typeface.BOLD)
        setShadowLayer(8f, 0f, 2f, android.graphics.Color.argb(235, 0, 0, 0))
    }

    private val bgCenter = Color(0xFF101F44)
    private val bgDeep = Color(0xFF080E21)
    private val bgOuter = Color(0xFF040712)
    private val gridMinor = Color(0xFF14244C)
    private val gridMajor = Color(0xFF1E3770)
    private val gridDot = Color(0xFF2B4D96)
    private val boundaryRed = Color(0xFFFF3864)
    private val coinGold = Color(0xFFFFC845)

    // Pre-allocated nameplate collision-avoidance buffers (zero GC per frame)
    private val maxNameplates = 40
    private val plateLeft = FloatArray(maxNameplates)
    private val plateTop = FloatArray(maxNameplates)
    private val plateRight = FloatArray(maxNameplates)
    private val plateBottom = FloatArray(maxNameplates)
    private val magnetDashEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
    private val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val pillBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }

    fun drawWorld(
        scope: DrawScope,
        engine: GameEngine,
        showMinimap: Boolean,
        showNameplates: Boolean
    ) {
        val w = scope.size.width
        val h = scope.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f

        val shakeX = if (engine.screenShake > 0.1f) (Random.nextFloat() - 0.5f) * engine.screenShake else 0f
        val shakeY = if (engine.screenShake > 0.1f) (Random.nextFloat() - 0.5f) * engine.screenShake else 0f

        val camX = engine.camX + shakeX
        val camY = engine.camY + shakeY
        val zoom = engine.camZoom
        val quality = engine.graphicsQuality

        val worldHalfW = (cx / zoom) + 110f
        val worldHalfH = (cy / zoom) + 110f

        // 1. Rich dark neon arena backdrop + subtle moving atmospheric light pools
        scope.drawRect(
            brush = Brush.radialGradient(
                colors = listOf(bgCenter, bgDeep, bgOuter),
                center = Offset(cx, cy),
                radius = maxOf(w, h) * 0.78f
            )
        )
        if (quality != GraphicsQuality.LOW) {
            drawAmbientLightingPools(scope, camX, camY, w, h, engine.worldTimeSec)
        }

        // 2. Dual-scale geometric grid + subtle parallax depth dust
        drawArenaGrid(scope, camX, camY, zoom, cx, cy, w, h, quality)
        if (quality != GraphicsQuality.LOW) {
            drawParallaxStars(scope, camX, camY, w, h, engine.worldTimeSec, quality)
        }

        // 3. Far-away boundary ring (only visible near edge of huge 8500-radius world)
        if (hypot(camX, camY) > engine.arenaRadius - maxOf(worldHalfW, worldHalfH) - 650f) {
            drawArenaBoundary(scope, engine.arenaRadius, camX, camY, zoom, cx, cy, engine.worldTimeSec)
        }

        // 4. Expanding shockwave rings (below collectibles & snakes for clean depth)
        if (quality != GraphicsQuality.LOW) {
            drawShockwaves(scope, engine, camX, camY, zoom, cx, cy, worldHalfW, worldHalfH)
        }

        // 5. Tiered glowing food particles
        drawFood(scope, engine, camX, camY, zoom, cx, cy, worldHalfW, worldHalfH, engine.worldTimeSec, quality)

        // 6. Golden Coin Orbs
        drawCoins(scope, engine, camX, camY, zoom, cx, cy, worldHalfW, worldHalfH)

        // 7. Special Power-Up Orbs
        drawPowerUps(scope, engine, camX, camY, zoom, cx, cy, worldHalfW, worldHalfH)

        // 7b. Active Food Magnet attraction range & gentle pull lines (rendered beneath snakes for clarity)
        for (i in engine.snakes.indices) {
            val s = engine.snakes[i]
            if (!s.alive || !s.hasFoodMagnet()) continue
            drawFoodMagnetField(scope, engine, s, engine.worldTimeSec, camX, camY, zoom, cx, cy, worldHalfW, worldHalfH, quality)
        }

        // 8. Snakes (other snakes first, player on top)
        for (i in engine.snakes.indices) {
            val s = engine.snakes[i]
            if (!s.alive || s.isPlayer) continue
            drawSnake(scope, s, engine.worldTimeSec, camX, camY, zoom, cx, cy, worldHalfW, worldHalfH, quality)
        }
        val player = engine.getPlayer()
        if (player != null && player.alive) {
            drawSnake(scope, player, engine.worldTimeSec, camX, camY, zoom, cx, cy, worldHalfW, worldHalfH, quality)
        }

        // 9. Sparks & boost speed streaks on top for crisp tactile feedback
        if (quality != GraphicsQuality.LOW) {
            drawSparks(scope, engine, camX, camY, zoom, cx, cy, worldHalfW, worldHalfH, quality)
        }

        // 9b. Dedicated anti-overlap player nameplates pass (always crisp above snakes & effects)
        if (showNameplates && !engine.isDemoMode) {
            drawAllNameplates(scope, engine, camX, camY, zoom, cx, cy, worldHalfW, worldHalfH, w, h)
        }

        // 10. Floating reward labels
        drawFloatingTexts(scope, engine, camX, camY, zoom, cx, cy)

        // 11. Subtle compact minimap radar in bottom-left (keeps bottom-right clear for joystick!)
        if (showMinimap && !engine.isDemoMode) {
            drawMinimap(scope, engine, w, h)
        }
    }

    private fun drawAmbientLightingPools(scope: DrawScope, camX: Float, camY: Float, w: Float, h: Float, timeSec: Float) {
        val driftX = sin(timeSec * 0.11f) * 90f - (camX * 0.045f) % 280f
        val driftY = cos(timeSec * 0.08f) * 65f - (camY * 0.045f) % 280f
        val p1 = Offset(w * 0.22f + driftX * 0.22f, h * 0.28f + driftY * 0.22f)
        val p2 = Offset(w * 0.78f - driftX * 0.22f, h * 0.72f - driftY * 0.22f)
        val p3 = Offset(w * 0.52f + driftY * 0.16f, h * 0.16f - driftX * 0.12f)
        val r = maxOf(w, h) * 0.42f
        scope.drawCircle(
            brush = Brush.radialGradient(listOf(Color(0x1800E5A0), Color.Transparent), p1, r),
            radius = r,
            center = p1
        )
        scope.drawCircle(
            brush = Brush.radialGradient(listOf(Color(0x1822D3EE), Color.Transparent), p2, r),
            radius = r,
            center = p2
        )
        scope.drawCircle(
            brush = Brush.radialGradient(listOf(Color(0x127C3AED), Color.Transparent), p3, r * 0.78f),
            radius = r * 0.78f,
            center = p3
        )
    }

    private fun drawArenaGrid(
        scope: DrawScope, camX: Float, camY: Float, zoom: Float,
        cx: Float, cy: Float, w: Float, h: Float, quality: GraphicsQuality
    ) {
        val spacing = 92f
        val majorStep = spacing * 4f
        val startX = floor((camX - cx / zoom) / spacing) * spacing
        val startY = floor((camY - cy / zoom) / spacing) * spacing
        val rightW = camX + cx / zoom
        val bottomW = camY + cy / zoom
        val minorW = (1.0f * zoom).coerceIn(0.65f, 1.4f)
        val majorW = (1.8f * zoom).coerceIn(1.0f, 2.2f)

        var x = startX
        while (x <= rightW + spacing) {
            val sx = (x - camX) * zoom + cx
            val isMajor = abs((x % majorStep)) < 1f
            scope.drawLine(if (isMajor) gridMajor else gridMinor, Offset(sx, 0f), Offset(sx, h), if (isMajor) majorW else minorW)
            x += spacing
        }
        var y = startY
        while (y <= bottomW + spacing) {
            val sy = (y - camY) * zoom + cy
            val isMajor = abs((y % majorStep)) < 1f
            scope.drawLine(if (isMajor) gridMajor else gridMinor, Offset(0f, sy), Offset(w, sy), if (isMajor) majorW else minorW)
            y += spacing
        }
        if (quality != GraphicsQuality.LOW && zoom > 0.46f) {
            val dotR = (2.1f * zoom).coerceIn(1.2f, 2.8f)
            val majorDotR = (3.3f * zoom).coerceIn(1.8f, 4.2f)
            var ix = startX
            while (ix <= rightW + spacing) {
                val sx = (ix - camX) * zoom + cx
                val isMajX = abs((ix % majorStep)) < 1f
                var iy = startY
                while (iy <= bottomW + spacing) {
                    val sy = (iy - camY) * zoom + cy
                    val isMajY = abs((iy % majorStep)) < 1f
                    if (isMajX && isMajY) {
                        val arm = majorDotR * 2.5f
                        scope.drawCircle(Color(0x4022D3EE), majorDotR * 2.4f, Offset(sx, sy))
                        if (quality == GraphicsQuality.HIGH) {
                            scope.drawLine(Color(0x6622D3EE), Offset(sx - arm, sy), Offset(sx + arm, sy), strokeWidth = 1.2f)
                            scope.drawLine(Color(0x6622D3EE), Offset(sx, sy - arm), Offset(sx, sy + arm), strokeWidth = 1.2f)
                        }
                        scope.drawCircle(Color(0xC267E8F9), majorDotR * 0.78f, Offset(sx, sy))
                    } else if (quality == GraphicsQuality.HIGH) {
                        scope.drawCircle(gridDot, dotR, Offset(sx, sy))
                    }
                    iy += spacing
                }
                ix += spacing
            }
        }
    }

    private fun drawParallaxStars(scope: DrawScope, camX: Float, camY: Float, w: Float, h: Float, timeSec: Float, quality: GraphicsQuality) {
        // Distant plane (slow drift for deep navy spatial parallax)
        val farTile = 320f
        val fox = ((-camX * 0.08f) % farTile + farTile) % farTile
        val foy = ((-camY * 0.08f) % farTile + farTile) % farTile
        val twinkleA = 0.68f + 0.32f * sin(timeSec * 1.45f)
        var fx = fox - farTile
        while (fx < w + farTile) {
            var fy = foy - farTile
            while (fy < h + farTile) {
                scope.drawCircle(Color(0x2867E8F9).copy(alpha = 0.16f * twinkleA), 1.3f, Offset(fx + 96f, fy + 148f))
                if (quality == GraphicsQuality.HIGH) {
                    scope.drawCircle(Color(0x2000E5A0), 1.1f, Offset(fx + 244f, fy + 64f))
                }
                fy += farTile
            }
            fx += farTile
        }

        // Mid plane (subtle ambient neon dust)
        val tile = 260f
        val ox = ((-camX * 0.16f) % tile + tile) % tile
        val oy = ((-camY * 0.16f) % tile + tile) % tile
        val twinkleB = 0.72f + 0.28f * cos(timeSec * 1.9f)
        var x = ox - tile
        while (x < w + tile) {
            var y = oy - tile
            while (y < h + tile) {
                scope.drawCircle(Color(0x3670A5FF).copy(alpha = 0.24f * twinkleB), 2.0f, Offset(x + 56f, y + 74f))
                scope.drawCircle(Color(0x3000E5A0), 1.5f, Offset(x + 188f, y + 196f))
                if (quality == GraphicsQuality.HIGH) {
                    scope.drawCircle(Color(0x28A78BFA), 1.35f, Offset(x + 132f, y + 40f))
                }
                y += tile
            }
            x += tile
        }
    }

    private fun drawArenaBoundary(
        scope: DrawScope, arenaRadius: Float, camX: Float, camY: Float,
        zoom: Float, cx: Float, cy: Float, timeSec: Float
    ) {
        val sx = -camX * zoom + cx
        val sy = -camY * zoom + cy
        val sr = arenaRadius * zoom
        val pulse = 0.70f + 0.30f * sin(timeSec * 4.2f)
        // Outer danger zone ambient wash
        scope.drawCircle(boundaryRed.copy(alpha = 0.13f * pulse), sr + 48f * zoom, Offset(sx, sy), style = Stroke(92f * zoom))
        // Subtle dashed inner warning guide
        scope.drawCircle(boundaryRed.copy(alpha = 0.34f * pulse), sr - 26f * zoom, Offset(sx, sy), style = Stroke((2.6f * zoom).coerceAtLeast(1.4f), pathEffect = magnetDashEffect))
        // Primary neon plasma wall + crisp core highlight
        scope.drawCircle(boundaryRed.copy(alpha = 0.42f * pulse), sr, Offset(sx, sy), style = Stroke((15f * zoom).coerceAtLeast(6f)))
        scope.drawCircle(boundaryRed.copy(alpha = 0.94f), sr, Offset(sx, sy), style = Stroke((5.5f * zoom).coerceAtLeast(2.6f)))
        scope.drawCircle(Color(0xFFFFD6DF).copy(alpha = 0.65f * pulse), sr, Offset(sx, sy), style = Stroke((1.8f * zoom).coerceAtLeast(1f)))
    }

    private fun drawShockwaves(
        scope: DrawScope, engine: GameEngine, camX: Float, camY: Float, zoom: Float,
        cx: Float, cy: Float, halfW: Float, halfH: Float
    ) {
        for (rw in engine.shockwavePool) {
            if (!rw.active) continue
            val dx = rw.x - camX; val dy = rw.y - camY
            if (abs(dx) > halfW + rw.endRadius || abs(dy) > halfH + rw.endRadius) continue
            val t = (rw.life / rw.maxLife).coerceIn(0f, 1f)
            val ease = 1f - (1f - t) * (1f - t)
            val r = (rw.startRadius + (rw.endRadius - rw.startRadius) * ease) * zoom
            val alpha = (1f - t) * 0.78f
            scope.drawCircle(
                color = Color(rw.colorArgb).copy(alpha = alpha),
                radius = r,
                center = Offset(dx * zoom + cx, dy * zoom + cy),
                style = Stroke(width = (rw.strokeWidth * zoom * (1f - t * 0.55f)).coerceAtLeast(1.2f))
            )
        }
    }

    private fun drawFood(
        scope: DrawScope, engine: GameEngine, camX: Float, camY: Float, zoom: Float,
        cx: Float, cy: Float, halfW: Float, halfH: Float, timeSec: Float, quality: GraphicsQuality
    ) {
        for (f in engine.foodPool) {
            if (!f.active) continue
            val dx = f.x - camX; val dy = f.y - camY
            if (abs(dx) > halfW || abs(dy) > halfH) continue

            // Gentle floating bob animation
            val bobY = if (quality != GraphicsQuality.LOW) sin(timeSec * 2.6f + f.pulsePhase) * 2.2f else 0f
            val sx = dx * zoom + cx
            val sy = (dy + bobY) * zoom + cy
            val pulse = 1f + sin(f.pulsePhase) * (if (f.isDeathOrb) 0.17f else if (f.value >= 3) 0.14f else 0.09f)
            val r = f.radius * zoom * pulse
            val baseColor = Color(f.colorArgb)

            when {
                f.specialType != SpecialFoodType.NONE -> {
                    when (f.specialType) {
                        SpecialFoodType.GOLDEN -> {
                            scope.drawCircle(Color(0x40FFD700), r * 2.8f, Offset(sx, sy))
                            scope.drawCircle(Color(0xFFFFD700), r * 1.08f, Offset(sx, sy))
                            scope.drawCircle(Color(0xFFFFF8DC), r * 0.68f, Offset(sx, sy), style = Stroke((1.8f * zoom).coerceAtLeast(1.1f)))
                            scope.drawCircle(Color.White, r * 0.30f, Offset(sx - r * 0.22f, sy - r * 0.22f))
                        }
                        SpecialFoodType.RARE -> {
                            scope.drawCircle(Color(0x4022D3EE), r * 2.8f, Offset(sx, sy))
                            scope.drawCircle(Color(0xFF0E7490), r * 1.05f, Offset(sx, sy))
                            scope.drawCircle(Color(0xFF67E8F9), r * 1.05f, Offset(sx, sy), style = Stroke((2.2f * zoom).coerceAtLeast(1.3f)))
                            val ox = sx + cos(f.pulsePhase * 2.2f) * r * 1.45f
                            val oy = sy + sin(f.pulsePhase * 2.2f) * r * 1.45f
                            scope.drawCircle(Color(0xFFFFD166), (2.8f * zoom).coerceAtLeast(1.8f), Offset(ox, oy))
                            scope.drawCircle(Color.White, r * 0.36f, Offset(sx, sy))
                        }
                        SpecialFoodType.ENERGY -> {
                            scope.drawCircle(Color(0x45A855F7), r * 3.0f, Offset(sx, sy))
                            scope.drawCircle(Color(0xFFA855F7), r * 1.05f, Offset(sx, sy))
                            scope.drawCircle(Color(0xFFFFD166), r * 0.72f, Offset(sx, sy), style = Stroke((2.0f * zoom).coerceAtLeast(1.2f)))
                            scope.drawCircle(Color.White, r * 0.32f, Offset(sx, sy))
                        }
                        SpecialFoodType.BONUS -> {
                            val hueShift = sin(timeSec * 4.5f + f.pulsePhase)
                            val rimCol = if (hueShift >= 0f) Color(0xFF00F5A0) else Color(0xFFFFD166)
                            scope.drawCircle(Color(0x48FF4DA6), r * 3.1f, Offset(sx, sy))
                            scope.drawCircle(Color(0xFFFF4DA6), r * 1.12f, Offset(sx, sy))
                            scope.drawCircle(rimCol, r * 1.32f, Offset(sx, sy), style = Stroke((1.8f * zoom).coerceAtLeast(1.1f)))
                            scope.drawCircle(Color.White, r * 0.38f, Offset(sx - r * 0.16f, sy - r * 0.16f))
                        }
                        SpecialFoodType.NONE -> Unit
                    }
                }
                f.isDeathOrb -> {
                    // Luminous multi-ring energy pearl dropped by eliminated snakes
                    if (quality != GraphicsQuality.LOW) {
                        scope.drawCircle(baseColor.copy(alpha = 0.28f), r * 2.9f, Offset(sx, sy))
                        scope.drawCircle(baseColor.copy(alpha = 0.45f), r * 1.75f, Offset(sx, sy))
                    }
                    scope.drawCircle(baseColor, r, Offset(sx, sy))
                    scope.drawCircle(Color.White.copy(alpha = 0.85f), r * 0.62f, Offset(sx, sy), style = Stroke((1.4f * zoom).coerceAtLeast(0.9f)))
                    scope.drawCircle(Color.White.copy(alpha = 0.90f), r * 0.34f, Offset(sx - r * 0.18f, sy - r * 0.18f))
                }
                f.value >= 3 -> {
                    // High-value radiant gem orb with orbiting sparkle
                    if (quality != GraphicsQuality.LOW) {
                        scope.drawCircle(baseColor.copy(alpha = 0.26f), r * 2.6f, Offset(sx, sy))
                        scope.drawCircle(baseColor.copy(alpha = 0.42f), r * 1.55f, Offset(sx, sy))
                    }
                    scope.drawCircle(baseColor, r, Offset(sx, sy))
                    if (quality == GraphicsQuality.HIGH) {
                        scope.drawCircle(Color.White.copy(alpha = 0.82f), r * 0.46f, Offset(sx - r * 0.2f, sy - r * 0.2f))
                        val ox = sx + cos(f.pulsePhase * 1.8f) * (r * 1.45f)
                        val oy = sy + sin(f.pulsePhase * 1.8f) * (r * 1.45f)
                        scope.drawCircle(Color.White.copy(alpha = 0.72f), (1.8f * zoom).coerceAtLeast(1.1f), Offset(ox, oy))
                    }
                }
                else -> {
                    // Crisp glowing normal food dot
                    if (quality != GraphicsQuality.LOW) {
                        scope.drawCircle(baseColor.copy(alpha = 0.20f), r * 2.2f, Offset(sx, sy))
                    }
                    scope.drawCircle(baseColor, r, Offset(sx, sy))
                    if (quality == GraphicsQuality.HIGH) {
                        scope.drawCircle(Color.White.copy(alpha = 0.68f), r * 0.38f, Offset(sx - r * 0.2f, sy - r * 0.2f))
                    }
                }
            }
        }
    }

    private fun drawCoins(
        scope: DrawScope, engine: GameEngine, camX: Float, camY: Float, zoom: Float,
        cx: Float, cy: Float, halfW: Float, halfH: Float
    ) {
        for (c in engine.coinPool) {
            if (!c.active) continue
            val dx = c.x - camX; val dy = c.y - camY
            if (abs(dx) > halfW || abs(dy) > halfH) continue
            val sx = dx * zoom + cx; val sy = dy * zoom + cy
            val r = (if (c.value >= 10) 11.8f else 9.2f) * zoom
            val pulse = 1f + sin(c.spinPhase) * 0.12f
            scope.drawCircle(coinGold.copy(alpha = 0.28f), r * 2.2f * pulse, Offset(sx, sy))
            scope.drawCircle(coinGold, r, Offset(sx, sy))
            scope.drawCircle(Color(0xFFFFF3C4), r * 0.68f, Offset(sx, sy), style = Stroke(width = (1.6f * zoom).coerceAtLeast(1f)))
            scope.drawCircle(Color(0xFFB45309), r * 0.28f, Offset(sx, sy))
            scope.drawCircle(Color.White.copy(alpha = 0.65f), r * 0.22f, Offset(sx - r * 0.25f, sy - r * 0.28f))
        }
    }

    private fun drawPowerUps(
        scope: DrawScope, engine: GameEngine, camX: Float, camY: Float, zoom: Float,
        cx: Float, cy: Float, halfW: Float, halfH: Float
    ) {
        for (p in engine.powerUpPool) {
            if (!p.active) continue
            val dx = p.x - camX; val dy = p.y - camY
            if (abs(dx) > halfW || abs(dy) > halfH) continue
            val sx = dx * zoom + cx; val sy = dy * zoom + cy
            val color = Color(p.type.colorArgb)
            val pulse = 1f + sin(p.pulsePhase) * 0.14f
            val r = 17.5f * zoom * pulse

            scope.drawCircle(color.copy(alpha = 0.28f), r * 2.25f, Offset(sx, sy))
            scope.drawCircle(Color(0xEE0B132B), r, Offset(sx, sy))
            scope.drawCircle(color, r, Offset(sx, sy), style = Stroke(width = (2.8f * zoom).coerceAtLeast(1.8f)))
            scope.drawCircle(color.copy(alpha = 0.92f), r * 0.44f, Offset(sx, sy))
            val ox = sx + cos(p.pulsePhase * 1.5f) * (r * 1.28f)
            val oy = sy + sin(p.pulsePhase * 1.5f) * (r * 1.28f)
            scope.drawCircle(Color.White, (3.2f * zoom).coerceAtLeast(2f), Offset(ox, oy))
        }
    }

    private fun drawSparks(
        scope: DrawScope, engine: GameEngine, camX: Float, camY: Float, zoom: Float,
        cx: Float, cy: Float, halfW: Float, halfH: Float, quality: GraphicsQuality
    ) {
        for (sp in engine.sparkPool) {
            if (!sp.active) continue
            val dx = sp.x - camX; val dy = sp.y - camY
            if (abs(dx) > halfW || abs(dy) > halfH) continue
            val t = (sp.life / sp.maxLife).coerceIn(0f, 1f)
            val alpha = (1f - t) * 0.92f
            val sx = dx * zoom + cx
            val sy = dy * zoom + cy
            val col = Color(sp.colorArgb).copy(alpha = alpha)
            val spdSq = sp.vx * sp.vx + sp.vy * sp.vy
            if (quality == GraphicsQuality.HIGH && spdSq > 3600f) {
                val tx = sx - sp.vx * 0.028f * zoom
                val ty = sy - sp.vy * 0.028f * zoom
                scope.drawLine(col, Offset(tx, ty), Offset(sx, sy), strokeWidth = (sp.size * zoom * (1f - t * 0.35f)).coerceAtLeast(1.4f), cap = StrokeCap.Round)
            } else {
                scope.drawCircle(col, sp.size * zoom * (1f - t * 0.45f), Offset(sx, sy))
            }
        }
    }

    private fun drawFoodMagnetField(
        scope: DrawScope, engine: GameEngine, snake: Snake, timeSec: Float,
        camX: Float, camY: Float, zoom: Float, cx: Float, cy: Float,
        halfW: Float, halfH: Float, quality: GraphicsQuality
    ) {
        val magnetWorldR = snake.radius + engine.foodMagnetRadius
        if (abs(snake.headX - camX) > halfW + magnetWorldR || abs(snake.headY - camY) > halfH + magnetWorldR) return

        val hx = (snake.headX - camX) * zoom + cx
        val hy = (snake.headY - camY) * zoom + cy
        val rPx = magnetWorldR * zoom
        val accent = Color(PowerUpType.FOOD_MAGNET.colorArgb)
        val fadeInOut = snake.foodMagnetTimer.coerceIn(0f, 1.2f) / 1.2f
        val pulse = 0.84f + 0.16f * sin(timeSec * 5.2f)

        // Soft translucent magnetic field interior
        scope.drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.14f * fadeInOut), accent.copy(alpha = 0.04f * fadeInOut), Color.Transparent),
                center = Offset(hx, hy),
                radius = rPx
            ),
            radius = rPx,
            center = Offset(hx, hy)
        )
        // Outer attraction boundary ring (clearly shows active magnet range)
        scope.drawCircle(
            color = accent.copy(alpha = 0.68f * fadeInOut * pulse),
            radius = rPx,
            center = Offset(hx, hy),
            style = Stroke(width = (2.6f * zoom).coerceIn(1.5f, 3.2f), pathEffect = magnetDashEffect)
        )
        // Inward contracting wave ring
        if (quality != GraphicsQuality.LOW) {
            val waveFrac = 1f - ((timeSec * 0.9f) % 1f)
            scope.drawCircle(
                color = accent.copy(alpha = (1f - abs(waveFrac * 2f - 1f)) * 0.42f * fadeInOut),
                radius = (snake.radius * zoom) + (rPx - snake.radius * zoom) * waveFrac,
                center = Offset(hx, hy),
                style = Stroke(width = (1.6f * zoom).coerceIn(1f, 2.2f))
            )
            // Subtle pull lines to nearby attracted food orbs (capped for crisp performance)
            val maxLines = if (quality == GraphicsQuality.HIGH) 14 else 7
            var drawn = 0
            val rSq = magnetWorldR * magnetWorldR
            for (f in engine.foodPool) {
                if (!f.active) continue
                val fdx = f.x - snake.headX
                val fdy = f.y - snake.headY
                val dSq = fdx * fdx + fdy * fdy
                if (dSq <= rSq && dSq > snake.radius * snake.radius) {
                    val fx = (f.x - camX) * zoom + cx
                    val fy = (f.y - camY) * zoom + cy
                    scope.drawLine(
                        color = accent.copy(alpha = 0.24f * fadeInOut),
                        start = Offset(fx, fy),
                        end = Offset(hx, hy),
                        strokeWidth = (1.4f * zoom).coerceIn(0.9f, 2f),
                        cap = StrokeCap.Round
                    )
                    drawn++
                    if (drawn >= maxLines) break
                }
            }
        }
    }

    private fun drawAllNameplates(
        scope: DrawScope, engine: GameEngine, camX: Float, camY: Float, zoom: Float,
        cx: Float, cy: Float, halfW: Float, halfH: Float, viewW: Float, viewH: Float
    ) {
        var placedCount = 0
        // Draw local player first (highest priority, never hidden by overlap), then other alive snakes
        for (pass in 0..1) {
            for (i in engine.snakes.indices) {
                val s = engine.snakes[i]
                if (!s.alive || s.name.isEmpty()) continue
                if (pass == 0 && !s.isPlayer) continue
                if (pass == 1 && s.isPlayer) continue
                if (s.isInvisible() && !s.isPlayer) continue
                if (abs(s.headX - camX) > halfW + 90f || abs(s.headY - camY) > halfH + 90f) continue
                if (placedCount >= maxNameplates) return

                val headSX = (s.headX - camX) * zoom + cx
                val headSY = (s.headY - camY) * zoom + cy
                val baseRadius = s.radius * zoom
                val paint = if (s.isPlayer) playerNameTextPaint else nameTextPaint
                val textSize = (if (s.isPlayer) 23f else 19f) * zoom.coerceIn(0.68f, 1.05f)
                paint.textSize = textSize

                val textW = paint.measureText(s.name)
                val padX = 10f * zoom.coerceIn(0.75f, 1.15f)
                val pillW = textW + padX * 2f
                val pillH = textSize + 10f * zoom.coerceIn(0.7f, 1.15f)

                // Dynamically shift label slightly higher when moving upward so head/eyes stay unobstructed
                val upwardAvoid = if (sin(s.angle) < -0.25f) baseRadius * 0.32f else 0f
                var centerX = headSX.coerceIn(pillW * 0.5f + 6f, (viewW - pillW * 0.5f - 6f).coerceAtLeast(pillW * 0.5f + 6f))
                var bottomY = headSY - baseRadius - 10f * zoom - upwardAvoid
                var topY = bottomY - pillH
                var leftX = centerX - pillW * 0.5f
                var rightX = centerX + pillW * 0.5f

                // Prevent excessive overlapping between adjacent player nameplates
                var collides = false
                for (attempt in 0..3) {
                    collides = false
                    for (j in 0 until placedCount) {
                        if (leftX < plateRight[j] + 4f && rightX > plateLeft[j] - 4f &&
                            topY < plateBottom[j] + 3f && bottomY > plateTop[j] - 3f
                        ) {
                            collides = true
                            break
                        }
                    }
                    if (!collides) break
                    // Nudge upward cleanly on collision
                    val shift = pillH + 4f
                    topY -= shift
                    bottomY -= shift
                }
                if (collides && !s.isPlayer) continue
                if (topY < 4f) {
                    val pushDown = 4f - topY
                    topY += pushDown
                    bottomY += pushDown
                }

                plateLeft[placedCount] = leftX
                plateTop[placedCount] = topY
                plateRight[placedCount] = rightX
                plateBottom[placedCount] = bottomY
                placedCount++

                val alpha = if (s.isPlayer) 182 else 142
                val cornerR = pillH * 0.45f
                val baselineY = bottomY - (pillH - textSize) * 0.5f - paint.fontMetrics.descent * 0.35f

                scope.drawIntoCanvas { canvas ->
                    val nc = canvas.nativeCanvas
                    pillBgPaint.color = android.graphics.Color.argb(alpha, 8, 15, 34)
                    nc.drawRoundRect(leftX, topY, rightX, bottomY, cornerR, cornerR, pillBgPaint)
                    if (s.isPlayer) {
                        pillBorderPaint.color = android.graphics.Color.argb(200, 0, 245, 160)
                        nc.drawRoundRect(leftX, topY, rightX, bottomY, cornerR, cornerR, pillBorderPaint)
                    } else {
                        pillBorderPaint.color = android.graphics.Color.argb(80, 148, 163, 184)
                        nc.drawRoundRect(leftX, topY, rightX, bottomY, cornerR, cornerR, pillBorderPaint)
                    }
                    nc.drawText(s.name, centerX, baselineY, paint)
                }
            }
        }
    }

    private fun drawSnake(
        scope: DrawScope, snake: Snake, timeSec: Float, camX: Float, camY: Float, zoom: Float,
        cx: Float, cy: Float, worldHalfW: Float, worldHalfH: Float, quality: GraphicsQuality
    ) {
        val count = snake.segCount
        if (count <= 0) return

        val headIn = abs(snake.headX - camX) < worldHalfW + 340f && abs(snake.headY - camY) < worldHalfH + 340f
        if (!headIn) {
            val mid = count / 2; val tail = count - 1
            val midIn = abs(snake.segX[mid] - camX) < worldHalfW + 260f && abs(snake.segY[mid] - camY) < worldHalfH + 260f
            val tailIn = abs(snake.segX[tail] - camX) < worldHalfW + 260f && abs(snake.segY[tail] - camY) < worldHalfH + 260f
            if (!midIn && !tailIn) return
        }

        val skin = snake.skin
        val glowCol = Color(skin.glowColor)
        val baseRadius = snake.radius * zoom
        val boostGlow = snake.boostGlow
        val isBoosted = boostGlow > 0.08f || snake.hasTurbo()
        val auraColor = if (snake.hasTurbo()) Color(PowerUpType.TURBO_SURGE.colorArgb) else glowCol
        val step = if (quality == GraphicsQuality.LOW && count > 80) 2 else 1
        val stealthAlpha = when {
            snake.isInvisible() && snake.isPlayer -> 0.42f
            snake.isInvisible() -> 0.14f
            else -> 1f
        }

        // Smooth boost light ribbon trail behind tail
        if (isBoosted && count >= 3 && quality != GraphicsQuality.LOW) {
            val tailIdx = count - 1
            val prevIdx = (count - 3).coerceAtLeast(0)
            val tailAng = atan2(snake.segY[tailIdx] - snake.segY[prevIdx], snake.segX[tailIdx] - snake.segX[prevIdx])
            val tSX = (snake.segX[tailIdx] - camX) * zoom + cx
            val tSY = (snake.segY[tailIdx] - camY) * zoom + cy
            val trailLen = baseRadius * (2.6f + boostGlow * 2.2f)
            val endX = tSX + cos(tailAng) * trailLen
            val endY = tSY + sin(tailAng) * trailLen
            scope.drawLine(
                brush = Brush.linearGradient(
                    listOf(auraColor.copy(alpha = 0.44f * stealthAlpha), Color.Transparent),
                    start = Offset(tSX, tSY),
                    end = Offset(endX, endY)
                ),
                start = Offset(tSX, tSY),
                end = Offset(endX, endY),
                strokeWidth = baseRadius * 1.12f,
                cap = StrokeCap.Round
            )
        }

        // Unique purely-cosmetic movement-following skin visual effect (zero gameplay advantage)
        SkinVisualEffects.drawSnakeEffect(
            scope = scope,
            snake = snake,
            timeSec = timeSec,
            camX = camX,
            camY = camY,
            zoom = zoom,
            cx = cx,
            cy = cy,
            worldHalfW = worldHalfW,
            worldHalfH = worldHalfH,
            quality = quality,
            stealthAlpha = stealthAlpha
        )

        // Pass 1: Soft ambient shadow beneath snake for grounded 3D depth
        if (quality != GraphicsQuality.LOW) {
            val shadowOffY = (baseRadius * 0.28f).coerceAtLeast(2f)
            val shadowStep = if (quality == GraphicsQuality.HIGH) 2 else 3
            var si = count - 1
            while (si >= 0) {
                val dx = snake.segX[si] - camX; val dy = snake.segY[si] - camY
                if (abs(dx) <= worldHalfW + 60f && abs(dy) <= worldHalfH + 60f) {
                    val progress = if (count <= 1) 0f else si.toFloat() / (count - 1).toFloat()
                    val taper = if (progress > 0.86f) 1f - ((progress - 0.86f) / 0.14f) * 0.34f else 1f - progress * 0.08f
                    scope.drawCircle(
                        color = Color(0xFF02040B).copy(alpha = 0.30f * stealthAlpha),
                        radius = baseRadius * taper * 1.06f,
                        center = Offset(dx * zoom + cx, dy * zoom + cy + shadowOffY)
                    )
                }
                si -= shadowStep
            }
        }

        // Pass 1b: Subtle skin-tinted neon rim aura beneath body (controlled intensity, zero bloom clutter)
        if (quality != GraphicsQuality.LOW) {
            val auraStep = if (quality == GraphicsQuality.HIGH) 2 else 3
            val baseGlowAlpha = (if (snake.isPlayer) 0.15f else 0.09f) + boostGlow * 0.11f
            var gi = count - 1
            while (gi >= 0) {
                val dx = snake.segX[gi] - camX; val dy = snake.segY[gi] - camY
                if (abs(dx) <= worldHalfW + 75f && abs(dy) <= worldHalfH + 75f) {
                    val progress = if (count <= 1) 0f else gi.toFloat() / (count - 1).toFloat()
                    val taper = if (progress > 0.86f) 1f - ((progress - 0.86f) / 0.14f) * 0.34f else 1f - progress * 0.08f
                    val pulse = if (isBoosted) 1f + sin((timeSec * 14f - gi * 0.35f).toDouble()).toFloat() * 0.12f else 1f
                    scope.drawCircle(
                        color = auraColor.copy(alpha = baseGlowAlpha * stealthAlpha),
                        radius = baseRadius * taper * (if (isBoosted) 1.62f else 1.38f) * pulse,
                        center = Offset(dx * zoom + cx, dy * zoom + cy)
                    )
                }
                gi -= auraStep
            }
        }

        // Pass 2: Smooth glossy segments + continuous rounded bend connector + 3D shading + textures
        var i = count - 1
        while (i >= 0) {
            val dx = snake.segX[i] - camX; val dy = snake.segY[i] - camY
            if (abs(dx) <= worldHalfW + 65f && abs(dy) <= worldHalfH + 65f) {
                val sx = dx * zoom + cx; val sy = dy * zoom + cy
                val progress = if (count <= 1) 0f else i.toFloat() / (count - 1).toFloat()
                val taper = if (progress > 0.86f) 1f - ((progress - 0.86f) / 0.14f) * 0.34f else 1f - progress * 0.08f
                val eatScale = if (i < 5) 1f + snake.eatPulse * 0.12f * (1f - i / 5f) else 1f
                val r = baseRadius * taper * eatScale

                val segColor = Color(skin.segmentColor(i, count, timeSec)).copy(alpha = stealthAlpha)
                val segAngle = if (i > 0) atan2(snake.segY[i - 1] - snake.segY[i], snake.segX[i - 1] - snake.segX[i]) else snake.angle

                // Continuous gap-free rounded connector between adjacent segments (eliminates disconnected bends)
                if (i > 0 && quality != GraphicsQuality.LOW) {
                    val nx = (snake.segX[i - 1] - camX) * zoom + cx
                    val ny = (snake.segY[i - 1] - camY) * zoom + cy
                    val segDistSq = (nx - sx) * (nx - sx) + (ny - sy) * (ny - sy)
                    if (segDistSq > (r * 0.25f) * (r * 0.25f)) {
                        scope.drawLine(
                            color = segColor,
                            start = Offset(sx, sy),
                            end = Offset(nx, ny),
                            strokeWidth = r * 1.94f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Core glossy segment
                scope.drawCircle(segColor, r, Offset(sx, sy))

                // Subtle 3D cylindrical underside depth shade
                if (quality != GraphicsQuality.LOW) {
                    scope.drawCircle(
                        Color(0xFF030712).copy(alpha = 0.20f * stealthAlpha),
                        r * 0.78f,
                        Offset(sx + r * 0.10f, sy + r * 0.16f)
                    )
                    scope.drawCircle(segColor.copy(alpha = 0.92f * stealthAlpha), r * 0.86f, Offset(sx - r * 0.05f, sy - r * 0.06f))
                }

                SnakeSkinRenderer.drawSegmentTexture(scope, skin, i, count, sx, sy, r, segAngle, timeSec, stealthAlpha, quality)

                // Crisp skin-responsive outline (subtle neon lift for local player)
                val baseOutline = Color(skin.outlineColor)
                scope.drawCircle(
                    color = baseOutline.copy(alpha = (baseOutline.alpha * 0.85f).coerceIn(0.18f, 0.72f) * stealthAlpha),
                    radius = r,
                    center = Offset(sx, sy),
                    style = Stroke((1.25f * zoom).coerceAtLeast(0.75f))
                )
                // Glossy top specular sheen & crisp secondary rim glint
                if (quality != GraphicsQuality.LOW && i % 2 == 0) {
                    scope.drawCircle(
                        Color.White.copy(alpha = (if (boostGlow > 0.2f) 0.36f else 0.23f) * stealthAlpha),
                        r * 0.42f,
                        Offset(sx - r * 0.24f, sy - r * 0.26f)
                    )
                    if (quality == GraphicsQuality.HIGH) {
                        scope.drawCircle(
                            Color.White.copy(alpha = 0.18f * stealthAlpha),
                            r * 0.19f,
                            Offset(sx - r * 0.34f, sy - r * 0.36f)
                        )
                    }
                }
            }
            i -= step
        }

        // Pass 3: Expressive head + active power-up auras + boost flash + crisp Persian nameplate
        val headSX = (snake.headX - camX) * zoom + cx
        val headSY = (snake.headY - camY) * zoom + cy
        if (abs(snake.headX - camX) <= worldHalfW + 90f && abs(snake.headY - camY) <= worldHalfH + 90f) {
            if (isBoosted && quality != GraphicsQuality.LOW) {
                scope.drawCircle(
                    auraColor.copy(alpha = 0.22f * boostGlow * stealthAlpha),
                    baseRadius * (1.72f + sin(timeSec * 18f) * 0.08f),
                    Offset(headSX, headSY)
                )
            }
            if (snake.hasShield()) {
                val sr = baseRadius * (1.88f + sin(timeSec * 7f) * 0.08f)
                scope.drawCircle(Color(0x2822D3EE), sr, Offset(headSX, headSY))
                scope.drawCircle(Color(0xCC22D3EE), sr, Offset(headSX, headSY), style = Stroke((2.6f * zoom).coerceAtLeast(1.8f)))
            }
            if (snake.isSlowed()) {
                scope.drawCircle(Color(0x4438BDF8), baseRadius * 1.5f, Offset(headSX, headSY))
                scope.drawCircle(Color(0xCC7DD3FC), baseRadius * 1.5f, Offset(headSX, headSY), style = Stroke(2f))
            }
            if (snake.hasCoinMagnet()) {
                scope.drawCircle(coinGold.copy(alpha = 0.45f), baseRadius * (2.2f + (timeSec % 1f) * 0.8f), Offset(headSX, headSY), style = Stroke(2f))
            }
            if (snake.hasFoodMagnet()) {
                scope.drawCircle(Color(0x6600F5A0), baseRadius * (1.85f + ((timeSec + 0.5f) % 1f) * 0.55f), Offset(headSX, headSY), style = Stroke(2.2f))
            }

            val headR = baseRadius * (1f + snake.eatPulse * 0.10f)
            // Distinctive head halo & crisp neck-collar ring so head always stands out cleanly
            if (quality != GraphicsQuality.LOW) {
                scope.drawCircle(
                    color = auraColor.copy(alpha = (0.20f + boostGlow * 0.12f) * stealthAlpha),
                    radius = headR * 1.48f,
                    center = Offset(headSX, headSY)
                )
                scope.drawCircle(
                    color = Color.White.copy(alpha = 0.26f * stealthAlpha),
                    radius = headR * 1.04f,
                    center = Offset(headSX, headSY),
                    style = Stroke((1.6f * zoom).coerceAtLeast(1f))
                )
            }
            val customEyesDrawn = SnakeSkinRenderer.drawHead(scope, skin, headSX, headSY, snake.angle, headR, stealthAlpha)
            if (!customEyesDrawn) {
                drawSnakeEyes(
                    scope, headSX, headSY, snake.angle, snake.targetAngle, headR,
                    Color(skin.eyeColor).copy(alpha = stealthAlpha),
                    Color(skin.pupilColor).copy(alpha = stealthAlpha),
                    snake.blinkAmount, skin.headAccessory == HeadAccessory.PANDA_EARS, stealthAlpha
                )
            }
        }
    }

    private fun drawSnakeEyes(
        scope: DrawScope, cx: Float, cy: Float, angle: Float, lookAngle: Float,
        headRadius: Float, eyeColor: Color, pupilColor: Color, blinkAmount: Float,
        pandaPatches: Boolean = false, alpha: Float = 1f
    ) {
        val fwdX = cos(angle); val fwdY = sin(angle)
        val perpX = -fwdY; val perpY = fwdX
        val eyeForward = headRadius * 0.38f; val eyeSide = headRadius * 0.44f
        val eyeR = headRadius * 0.34f; val pupilR = eyeR * 0.56f
        val diff = normalizeAngle(lookAngle - angle).coerceIn(-0.6f, 0.6f)
        val pAngle = angle + diff
        val pShiftX = cos(pAngle) * eyeR * 0.34f; val pShiftY = sin(pAngle) * eyeR * 0.34f
        val scaleY = (1f - blinkAmount * 0.85f).coerceIn(0.15f, 1f)

        for (side in floatArrayOf(-1f, 1f)) {
            val ex = cx + fwdX * eyeForward + perpX * eyeSide * side
            val ey = cy + fwdY * eyeForward + perpY * eyeSide * side
            if (pandaPatches) {
                scope.drawCircle(Color(0xFF18181B).copy(alpha = alpha), eyeR * 1.38f, Offset(ex, ey))
            }
            if (scaleY > 0.4f) {
                scope.drawCircle(eyeColor, eyeR, Offset(ex, ey))
                scope.drawCircle(Color(0x33000000).copy(alpha = 0.2f * alpha), eyeR, Offset(ex, ey), style = Stroke((eyeR * 0.14f).coerceAtLeast(1f)))
                scope.drawCircle(pupilColor, pupilR, Offset(ex + pShiftX, ey + pShiftY))
                scope.drawCircle(Color.White.copy(alpha = alpha), pupilR * 0.36f, Offset(ex + pShiftX - pupilR * 0.25f, ey + pShiftY - pupilR * 0.28f))
            } else {
                scope.drawLine(pupilColor, Offset(ex - eyeR * 0.7f, ey), Offset(ex + eyeR * 0.7f, ey), (eyeR * 0.28f).coerceAtLeast(2f))
            }
        }
    }

    private fun drawFloatingTexts(scope: DrawScope, engine: GameEngine, camX: Float, camY: Float, zoom: Float, cx: Float, cy: Float) {
        for (ft in engine.floatingTextPool) {
            if (!ft.active) continue
            val t = (ft.life / ft.maxLife).coerceIn(0f, 1f)
            val alpha = ((1f - t) * 255).toInt().coerceIn(0, 255)
            val sx = (ft.x - camX) * zoom + cx
            val sy = (ft.y - camY) * zoom + cy
            floatTextPaint.color = android.graphics.Color.argb(
                alpha,
                android.graphics.Color.red(ft.colorArgb),
                android.graphics.Color.green(ft.colorArgb),
                android.graphics.Color.blue(ft.colorArgb)
            )
            floatTextPaint.textSize = (28f * zoom).coerceIn(22f, 34f)
            scope.drawIntoCanvas { canvas ->
                canvas.nativeCanvas.drawText(ft.text, sx, sy, floatTextPaint)
            }
        }
    }

    /** Compact radar helper rendered inside GamePlayScreen top-left so bottom-left & bottom-right stay clear for controls. */
    fun drawMinimapAt(scope: DrawScope, engine: GameEngine, center: Offset, mapR: Float) {
        scope.drawCircle(Color(0x9E0A1228), mapR, center)
        scope.drawCircle(Color(0x7022D3EE), mapR, center, style = Stroke(1.8f))
        scope.drawCircle(Color(0x2822D3EE), mapR * 0.52f, center, style = Stroke(1f))
        val inv = (mapR - 5f) / engine.arenaRadius.coerceAtLeast(1f)
        for (s in engine.snakes) {
            if (!s.alive) continue
            val mx = center.x + s.headX * inv
            val my = center.y + s.headY * inv
            if (s.isPlayer) {
                scope.drawCircle(Color(0xFF00F5A0), 4.0f, Offset(mx, my))
                scope.drawCircle(Color.White, 1.8f, Offset(mx, my))
            } else {
                scope.drawCircle(Color(s.skin.primaryColor).copy(alpha = 0.72f), 2.0f, Offset(mx, my))
            }
        }
    }

    private fun drawMinimap(scope: DrawScope, engine: GameEngine, w: Float, h: Float) {
        val mapR = (minOf(w, h) * 0.105f).coerceIn(32f, 44f)
        drawMinimapAt(scope, engine, Offset(mapR + 18f, mapR + 18f), mapR)
    }

    fun drawSkinPreview(scope: DrawScope, skin: SnakeSkin, timeSec: Float, isLargeHero: Boolean) {
        val w = scope.size.width; val h = scope.size.height
        val segCount = if (isLargeHero) 24 else 12
        val baseR = if (isLargeHero) (minOf(w, h) * 0.19f).coerceIn(13f, 25f) else (minOf(w, h) * 0.22f).coerceIn(7f, 14f)
        val span = w * (if (isLargeHero) 0.74f else 0.72f)
        val startX = w * 0.5f + span * 0.40f
        val cy = h * 0.52f
        val amp = h * (if (isLargeHero) 0.20f else 0.18f)

        // Studio showcase spotlight & rotating neon halo behind hero preview snake (locked & unlocked!)
        if (isLargeHero) {
            val glow = Color(skin.glowColor)
            val center = Offset(w * 0.5f, cy)
            val haloR = minOf(w, h) * 0.46f
            scope.drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glow.copy(alpha = 0.20f), glow.copy(alpha = 0.05f), Color.Transparent),
                    center = center,
                    radius = haloR * 1.4f
                ),
                radius = haloR * 1.4f,
                center = center
            )
            scope.drawCircle(
                color = glow.copy(alpha = 0.28f),
                radius = haloR,
                center = center,
                style = Stroke(width = 1.6f, pathEffect = magnetDashEffect)
            )
            val orbitAng = timeSec * 1.1f
            scope.drawCircle(
                color = Color.White.copy(alpha = 0.65f),
                radius = 3.2f,
                center = Offset(center.x + cos(orbitAng) * haloR, center.y + sin(orbitAng) * haloR)
            )
            scope.drawCircle(
                color = glow.copy(alpha = 0.85f),
                radius = 2.6f,
                center = Offset(center.x - cos(orbitAng) * haloR, center.y - sin(orbitAng) * haloR)
            )
        }

        // Showcase each skin's unique visual effect in previews (locked & unlocked!)
        SkinVisualEffects.drawPreviewEffect(
            scope = scope,
            skin = skin,
            timeSec = timeSec,
            isLargeHero = isLargeHero,
            startX = startX,
            span = span,
            cy = cy,
            amp = amp,
            baseR = baseR
        )

        var headX = startX; var headY = cy; var prevX = startX; var prevY = cy
        for (i in segCount - 1 downTo 0) {
            val t = i.toFloat() / (segCount - 1).coerceAtLeast(1)
            val x = startX - t * span
            val y = cy + sin((t * 4.4f - timeSec * 3.2f).toDouble()).toFloat() * amp
            val tNext = (i - 1).coerceAtLeast(0).toFloat() / (segCount - 1).coerceAtLeast(1)
            val xNext = startX - tNext * span
            val yNext = cy + sin((tNext * 4.4f - timeSec * 3.2f).toDouble()).toFloat() * amp
            val segAngle = if (i > 0) atan2(yNext - y, xNext - x) else 0f
            val taper = if (t > 0.72f) 1f - ((t - 0.72f) / 0.28f) * 0.36f else 1f - t * 0.08f
            val r = baseR * taper
            val segCol = Color(skin.segmentColor(i, segCount, timeSec))
            if (isLargeHero && i % 2 == 0) {
                scope.drawCircle(Color(skin.glowColor).copy(alpha = 0.24f), r * 1.56f, Offset(x, y))
            }
            // Gap-free rounded connector in preview for silky smooth curves
            if (i > 0) {
                scope.drawLine(segCol, Offset(x, y), Offset(xNext, yNext), strokeWidth = r * 1.92f, cap = StrokeCap.Round)
            }
            scope.drawCircle(segCol, r, Offset(x, y))
            SnakeSkinRenderer.drawSegmentTexture(scope, skin, i, segCount, x, y, r, segAngle, timeSec, 1f, if (isLargeHero) GraphicsQuality.HIGH else GraphicsQuality.MEDIUM)
            scope.drawCircle(Color(skin.outlineColor), r, Offset(x, y), style = Stroke(1.25f))
            if (i % 2 == 0) scope.drawCircle(Color.White.copy(alpha = 0.26f), r * 0.38f, Offset(x - r * 0.22f, y - r * 0.24f))
            if (i == 1) { prevX = x; prevY = y }
            if (i == 0) { headX = x; headY = y }
        }
        val headAngle = atan2(headY - prevY, headX - prevX)
        if (isLargeHero) {
            scope.drawCircle(Color(skin.glowColor).copy(alpha = 0.28f), baseR * 1.46f, Offset(headX, headY))
        }
        val customEyesDrawn = SnakeSkinRenderer.drawHead(scope, skin, headX, headY, headAngle, baseR, 1f)
        if (!customEyesDrawn) {
            drawSnakeEyes(scope, headX, headY, headAngle, headAngle, baseR, Color(skin.eyeColor), Color(skin.pupilColor), 0f, skin.headAccessory == HeadAccessory.PANDA_EARS, 1f)
        }
    }
}
