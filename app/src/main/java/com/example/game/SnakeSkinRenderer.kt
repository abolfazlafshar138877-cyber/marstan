package com.example.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Procedural per-skin body segment texture and recognizable head renderer
 * for MARSTAN's 15 detailed reference skins plus existing accessories.
 * Keeps GameRenderer modular and ensures smooth 60 FPS Canvas rendering.
 */
object SnakeSkinRenderer {

    fun drawSegmentTexture(
        scope: DrawScope,
        skin: SnakeSkin,
        index: Int,
        total: Int,
        sx: Float,
        sy: Float,
        r: Float,
        angle: Float,
        timeSec: Float,
        alpha: Float,
        quality: com.example.data.GraphicsQuality
    ) {
        if (quality == com.example.data.GraphicsQuality.LOW) return
        val perpX = -sin(angle)
        val perpY = cos(angle)

        when (skin.pattern) {
            SkinPattern.COSMIC_STARS -> {
                if (index % 2 == 0) {
                    val ox = cos(index * 1.9f) * r * 0.42f
                    val oy = sin(index * 2.3f) * r * 0.42f
                    val twinkle = 0.55f + 0.45f * sin(timeSec * 4.5f + index * 1.3f)
                    val starColor = if (index % 4 == 0) Color(0xFF67E8F9) else Color.White
                    scope.drawCircle(starColor.copy(alpha = twinkle * alpha), (r * 0.16f).coerceAtLeast(1.2f), Offset(sx + ox, sy + oy))
                }
            }
            SkinPattern.TOXIC_SPOTS -> {
                if (index % 3 == 1) {
                    scope.drawCircle(Color(0xFFBEF264).copy(alpha = 0.85f * alpha), r * 0.28f, Offset(sx + sin(index * 1.7f) * r * 0.35f, sy + cos(index * 1.3f) * r * 0.35f))
                }
            }
            SkinPattern.HEART_SPOTS -> {
                if (index % 3 == 0) {
                    scope.drawCircle(Color(0xFFFFE4EF).copy(alpha = 0.72f * alpha), r * 0.26f, Offset(sx + sin(index * 2f) * r * 0.28f, sy - r * 0.18f))
                }
            }
            SkinPattern.CYBER_CIRCUIT -> {
                if (index % 2 == 0) {
                    scope.drawCircle(Color(0xFF00F0FF).copy(alpha = 0.85f * alpha), r * 0.2f, Offset(sx, sy), style = Stroke((r * 0.14f).coerceAtLeast(1f)))
                }
                if (index % 5 == 0) {
                    scope.drawCircle(Color(0xFFFF2A85).copy(alpha = 0.9f * alpha), r * 0.16f, Offset(sx + r * 0.32f, sy))
                }
            }
            SkinPattern.ELECTRIC_BOLT -> {
                if (index % 3 == 0) {
                    val pulse = abs(sin(timeSec * 8f + index))
                    if (pulse > 0.35f) {
                        val p = Path().apply {
                            moveTo(sx - r * 0.4f, sy - r * 0.22f)
                            lineTo(sx, sy + r * 0.08f)
                            lineTo(sx + r * 0.38f, sy - r * 0.15f)
                        }
                        scope.drawPath(p, Color(0xFFE0F2FE).copy(alpha = pulse * alpha), style = Stroke((r * 0.16f).coerceAtLeast(1.1f)))
                    }
                }
            }
            SkinPattern.ICE_FACET -> {
                if (index % 2 == 0) {
                    drawDiamond(scope, sx, sy, r * 0.55f, Color.White.copy(alpha = 0.28f * alpha))
                }
            }
            SkinPattern.FUR_TUFT -> {
                // Soft fluffy side fur tufts matching White Cat, Golden Lion, Cute Dog, Pink Cat
                val tuftColor = Color(skin.colors.first()).copy(alpha = 0.92f * alpha)
                val tuftLen = r * 1.24f
                for (side in floatArrayOf(-1f, 1f)) {
                    val tipX = sx + perpX * tuftLen * side - cos(angle) * r * 0.25f
                    val tipY = sy + perpY * tuftLen * side - sin(angle) * r * 0.25f
                    val p = Path().apply {
                        moveTo(sx + perpX * r * 0.72f * side, sy + perpY * r * 0.72f * side)
                        lineTo(tipX, tipY)
                        lineTo(sx + perpX * r * 0.52f * side - cos(angle) * r * 0.46f, sy + perpY * r * 0.52f * side - sin(angle) * r * 0.46f)
                        close()
                    }
                    scope.drawPath(p, tuftColor)
                }
            }
            SkinPattern.NINJA_SHURIKEN -> {
                // Metallic silver shuriken star emblem along sleek black ninja body
                if (index % 2 == 0 && index > 0) {
                    val sr = r * 0.54f
                    val p = Path().apply {
                        moveTo(sx, sy - sr)
                        lineTo(sx + sr * 0.28f, sy - sr * 0.28f)
                        lineTo(sx + sr, sy)
                        lineTo(sx + sr * 0.28f, sy + sr * 0.28f)
                        lineTo(sx, sy + sr)
                        lineTo(sx - sr * 0.28f, sy + sr * 0.28f)
                        lineTo(sx - sr, sy)
                        lineTo(sx - sr * 0.28f, sy - sr * 0.28f)
                        close()
                    }
                    scope.drawPath(p, Color(0xFFCBD5E1).copy(alpha = 0.9f * alpha))
                    scope.drawCircle(Color(0xFF0F172A).copy(alpha = alpha), sr * 0.20f, Offset(sx, sy))
                }
            }
            SkinPattern.ARMOR_GOLD_RING -> {
                // Dark blue armored bands separated by thin metallic bronze-gold rings
                if (index % 3 == 0 && index > 0) {
                    scope.drawLine(
                        color = Color(0xFFE0A84E).copy(alpha = 0.95f * alpha),
                        start = Offset(sx - perpX * r * 0.92f, sy - perpY * r * 0.92f),
                        end = Offset(sx + perpX * r * 0.92f, sy + perpY * r * 0.92f),
                        strokeWidth = (r * 0.22f).coerceAtLeast(1.8f)
                    )
                }
            }
            SkinPattern.ZOMBIE_STITCH -> {
                // Crimson splatter & creepy stitched ridges along sage zombie body
                if (index % 2 == 0 && index > 0) {
                    scope.drawLine(
                        color = Color(0xFF7F1D1D).copy(alpha = 0.88f * alpha),
                        start = Offset(sx - perpX * r * 0.72f, sy - perpY * r * 0.72f),
                        end = Offset(sx + perpX * r * 0.72f, sy + perpY * r * 0.72f),
                        strokeWidth = (r * 0.20f).coerceAtLeast(1.4f)
                    )
                    scope.drawCircle(Color(0xFF991B1B).copy(alpha = 0.85f * alpha), r * 0.22f, Offset(sx + perpX * r * 0.45f, sy + perpY * r * 0.45f))
                }
            }
            SkinPattern.HEX_CRYSTAL -> {
                // Translucent layered hexagonal ice crystal scales
                drawDiamond(scope, sx, sy, r * 0.82f, Color(0xFFE0E7FF).copy(alpha = 0.34f * alpha))
                drawDiamondStroke(scope, sx, sy, r * 0.82f, Color(0xFFFFFFFF).copy(alpha = 0.58f * alpha))
            }
            SkinPattern.DRAGON_SPIKES -> {
                // Crimson volcanic dorsal spines protruding along both edges
                if (index % 2 == 1 && index > 0) {
                    for (side in floatArrayOf(-1f, 1f)) {
                        val bx = sx + perpX * r * 0.78f * side
                        val by = sy + perpY * r * 0.78f * side
                        val tipX = sx + perpX * r * 1.48f * side - cos(angle) * r * 0.25f
                        val tipY = sy + perpY * r * 1.48f * side - sin(angle) * r * 0.25f
                        val sp = Path().apply {
                            moveTo(bx - cos(angle) * r * 0.25f, by - sin(angle) * r * 0.25f)
                            lineTo(tipX, tipY)
                            lineTo(bx + cos(angle) * r * 0.25f, by + sin(angle) * r * 0.25f)
                            close()
                        }
                        scope.drawPath(sp, Color(0xFFDC2626).copy(alpha = 0.95f * alpha))
                    }
                    // Center volcanic magma ridge
                    scope.drawCircle(Color(0xFFEF4444).copy(alpha = 0.55f * alpha), r * 0.24f, Offset(sx, sy))
                }
            }
            SkinPattern.ROBOT_SEGMENTS -> {
                // Dark slate steel seam ring + glowing cyan LED dot
                if (index % 2 == 0 && index > 0) {
                    scope.drawLine(
                        color = Color(0xFF1E293B).copy(alpha = 0.88f * alpha),
                        start = Offset(sx - perpX * r * 0.90f, sy - perpY * r * 0.90f),
                        end = Offset(sx + perpX * r * 0.90f, sy + perpY * r * 0.90f),
                        strokeWidth = (r * 0.20f).coerceAtLeast(1.6f)
                    )
                }
                if (index % 4 == 0) {
                    scope.drawCircle(Color(0xFF38BDF8).copy(alpha = 0.9f * alpha), r * 0.16f, Offset(sx, sy))
                }
            }
            SkinPattern.CROC_SCUTES -> {
                // Tan lateral osteoderm spikes + square olive dorsal scute
                if (index % 2 == 1 && index > 0) {
                    for (side in floatArrayOf(-1f, 1f)) {
                        val tipX = sx + perpX * r * 1.32f * side
                        val tipY = sy + perpY * r * 1.32f * side
                        val p = Path().apply {
                            moveTo(sx + perpX * r * 0.72f * side - cos(angle) * r * 0.2f, sy + perpY * r * 0.72f * side - sin(angle) * r * 0.2f)
                            lineTo(tipX, tipY)
                            lineTo(sx + perpX * r * 0.72f * side + cos(angle) * r * 0.2f, sy + perpY * r * 0.72f * side + sin(angle) * r * 0.2f)
                            close()
                        }
                        scope.drawPath(p, Color(0xFFD6C39A).copy(alpha = 0.92f * alpha))
                    }
                }
                drawDiamond(scope, sx, sy, r * 0.50f, Color(0xFF365314).copy(alpha = 0.35f * alpha))
            }
            SkinPattern.RAINBOW_BEADS -> {
                // Crisp glossy candy sphere shine
                scope.drawCircle(Color.White.copy(alpha = 0.42f * alpha), r * 0.34f, Offset(sx - r * 0.26f, sy - r * 0.28f))
            }
            SkinPattern.COW_SPOTS -> {
                // Organic black cow patches on crisp white body
                val m = index % 5
                if (m == 1 || m == 3) {
                    val ox = (if (m == 1) -0.34f else 0.32f) * r * perpX
                    val oy = (if (m == 1) -0.34f else 0.32f) * r * perpY
                    scope.drawCircle(Color(0xFF1F242B).copy(alpha = 0.94f * alpha), r * 0.48f, Offset(sx + ox, sy + oy))
                }
            }
            SkinPattern.GHOST_MIST -> {
                // Frosty pale inner cloud glow
                if (index % 2 == 0) {
                    scope.drawCircle(Color(0xFFE0F2FE).copy(alpha = 0.25f * alpha), r * 0.72f, Offset(sx, sy))
                }
                if (index == total - 1) {
                    scope.drawCircle(Color(0xFFE0F2FE).copy(alpha = 0.35f * alpha), r * 0.95f, Offset(sx, sy))
                }
            }
            else -> {
                SnakeSkinRendererExtra.drawSegmentTexture(scope, skin, index, total, sx, sy, r, angle, timeSec, alpha, quality)
            }
        }
    }

    /**
     * Draws the recognizable head accessory/face details for the skin.
     * Returns true if the helper rendered custom eyes itself (so caller skips default eyes).
     */
    fun drawHead(
        scope: DrawScope,
        skin: SnakeSkin,
        cx: Float,
        cy: Float,
        angle: Float,
        headRadius: Float,
        alpha: Float
    ): Boolean {
        val fwdX = cos(angle)
        val fwdY = sin(angle)
        val perpX = -fwdY
        val perpY = fwdX

        when (skin.headAccessory) {
            HeadAccessory.NONE -> return false
            HeadAccessory.CROWN -> {
                val base = Offset(cx - fwdX * headRadius * 0.32f, cy - fwdY * headRadius * 0.32f)
                val cw = headRadius * 0.62f; val ch = headRadius * 0.58f
                val path = Path().apply {
                    moveTo(base.x - perpX * cw, base.y - perpY * cw)
                    lineTo(base.x - perpX * cw * 0.72f - fwdX * ch, base.y - perpY * cw * 0.72f - fwdY * ch)
                    lineTo(base.x - perpX * cw * 0.3f - fwdX * ch * 0.42f, base.y - perpY * cw * 0.3f - fwdY * ch * 0.42f)
                    lineTo(base.x - fwdX * ch * 1.18f, base.y - fwdY * ch * 1.18f)
                    lineTo(base.x + perpX * cw * 0.3f - fwdX * ch * 0.42f, base.y + perpY * cw * 0.3f - fwdY * ch * 0.42f)
                    lineTo(base.x + perpX * cw * 0.72f - fwdX * ch, base.y + perpY * cw * 0.72f - fwdY * ch)
                    lineTo(base.x + perpX * cw, base.y + perpY * cw)
                    close()
                }
                scope.drawPath(path, Color(0xFFFFD166).copy(alpha = alpha))
                scope.drawPath(path, Color(0xFFB45309).copy(alpha = alpha), style = Stroke((headRadius * 0.09f).coerceAtLeast(1f)))
                scope.drawCircle(Color(0xFFFF3864).copy(alpha = alpha), headRadius * 0.11f, Offset(base.x - fwdX * ch * 0.45f, base.y - fwdY * ch * 0.45f))
                return false
            }
            HeadAccessory.PANDA_EARS -> {
                for (side in floatArrayOf(-1f, 1f)) {
                    val ex = cx - fwdX * headRadius * 0.42f + perpX * headRadius * 0.72f * side
                    val ey = cy - fwdY * headRadius * 0.42f + perpY * headRadius * 0.72f * side
                    scope.drawCircle(Color(0xFF18181B).copy(alpha = alpha), headRadius * 0.38f, Offset(ex, ey))
                    scope.drawCircle(Color(0xFF3F3F46).copy(alpha = 0.6f * alpha), headRadius * 0.18f, Offset(ex, ey))
                }
                return false
            }
            HeadAccessory.TIGER_EARS -> {
                drawPointedEars(scope, cx, cy, fwdX, fwdY, perpX, perpY, headRadius, Color(0xFFFF8C1A).copy(alpha = alpha), Color(0xFF1F1410).copy(alpha = alpha), 0.76f, 0.46f)
                return false
            }
            HeadAccessory.WHITE_CAT -> {
                drawPointedEars(scope, cx, cy, fwdX, fwdY, perpX, perpY, headRadius, Color(0xFFFFFFFF).copy(alpha = alpha), Color(0xFFFFB7C5).copy(alpha = alpha), 0.78f, 0.56f)
                scope.drawCircle(Color(0xFFFFFFFF).copy(alpha = alpha), headRadius * 1.06f, Offset(cx, cy))
                scope.drawCircle(Color(0x4464748B).copy(alpha = 0.3f * alpha), headRadius * 1.06f, Offset(cx, cy), style = Stroke(1.3f))
                drawSymmetricEyes(scope, cx, cy, fwdX, fwdY, perpX, perpY, headRadius, Color(0xFFFFFFFF), Color(0xFF475569), 0.36f, 0.42f, 0.30f, 0.10f, alpha)
                // Pink cat nose
                scope.drawCircle(Color(0xFFFF9BB0).copy(alpha = alpha), headRadius * 0.14f, Offset(cx + fwdX * headRadius * 0.68f, cy + fwdY * headRadius * 0.68f))
                return true
            }
            HeadAccessory.GOLDEN_LION -> {
                // Scalloped brown lion mane ring behind golden face
                val maneCenterX = cx - fwdX * headRadius * 0.18f
                val maneCenterY = cy - fwdY * headRadius * 0.18f
                for (k in 0 until 10) {
                    val a = angle + k * (Math.PI.toFloat() * 2f / 10f)
                    scope.drawCircle(Color(0xFF8C4A1C).copy(alpha = alpha), headRadius * 0.54f, Offset(maneCenterX + cos(a) * headRadius * 0.76f, maneCenterY + sin(a) * headRadius * 0.76f))
                }
                scope.drawCircle(Color(0xFFF0BE59).copy(alpha = alpha), headRadius * 0.96f, Offset(cx, cy))
                drawSymmetricEyes(scope, cx, cy, fwdX, fwdY, perpX, perpY, headRadius, Color(0xFFFFFBEB), Color(0xFF451A03), 0.32f, 0.38f, 0.25f, 0.58f, alpha)
                // Lion snout & dark nose
                scope.drawCircle(Color(0xFFFFE4A8).copy(alpha = alpha), headRadius * 0.30f, Offset(cx + fwdX * headRadius * 0.56f, cy + fwdY * headRadius * 0.56f))
                scope.drawCircle(Color(0xFF451A03).copy(alpha = alpha), headRadius * 0.16f, Offset(cx + fwdX * headRadius * 0.72f, cy + fwdY * headRadius * 0.72f))
                return true
            }
            HeadAccessory.TIGER_BEAST -> {
                for (side in floatArrayOf(-1f, 1f)) {
                    val ex = cx - fwdX * headRadius * 0.35f + perpX * headRadius * 0.72f * side
                    val ey = cy - fwdY * headRadius * 0.35f + perpY * headRadius * 0.72f * side
                    scope.drawCircle(Color(0xFFF9942D).copy(alpha = alpha), headRadius * 0.34f, Offset(ex, ey))
                    scope.drawCircle(Color(0xFF1F1612).copy(alpha = alpha), headRadius * 0.17f, Offset(ex, ey))
                }
                scope.drawCircle(Color(0xFFF9942D).copy(alpha = alpha), headRadius * 1.02f, Offset(cx, cy))
                // Bold forehead tiger stripes
                for (s in floatArrayOf(-0.28f, 0f, 0.28f)) {
                    scope.drawLine(Color(0xFF1F1612).copy(alpha = alpha), Offset(cx - fwdX * headRadius * 0.5f + perpX * headRadius * s, cy - fwdY * headRadius * 0.5f + perpY * headRadius * s), Offset(cx - fwdX * headRadius * 0.1f + perpX * headRadius * (s * 0.4f), cy - fwdY * headRadius * 0.1f + perpY * headRadius * (s * 0.4f)), (headRadius * 0.13f).coerceAtLeast(1.4f))
                }
                drawSymmetricEyes(scope, cx, cy, fwdX, fwdY, perpX, perpY, headRadius, Color(0xFFFFE066), Color(0xFF111111), 0.34f, 0.40f, 0.24f, 0.6f, alpha)
                scope.drawCircle(Color(0xFFFFF3E0).copy(alpha = alpha), headRadius * 0.24f, Offset(cx + fwdX * headRadius * 0.65f, cy + fwdY * headRadius * 0.65f))
                scope.drawCircle(Color(0xFF1F1612).copy(alpha = alpha), headRadius * 0.12f, Offset(cx + fwdX * headRadius * 0.78f, cy + fwdY * headRadius * 0.78f))
                return true
            }
            HeadAccessory.CUTE_DOG -> {
                drawPointedEars(scope, cx, cy, fwdX, fwdY, perpX, perpY, headRadius, Color(0xFFE39448).copy(alpha = alpha), Color(0xFFFFE9CF).copy(alpha = alpha), 0.80f, 0.58f)
                scope.drawCircle(Color(0xFFF3B36C).copy(alpha = alpha), headRadius * 1.02f, Offset(cx, cy))
                // Cream corgi muzzle mask
                scope.drawCircle(Color(0xFFFFF3E0).copy(alpha = alpha), headRadius * 0.46f, Offset(cx + fwdX * headRadius * 0.42f, cy + fwdY * headRadius * 0.42f))
                drawSymmetricEyes(scope, cx, cy, fwdX, fwdY, perpX, perpY, headRadius, Color(0xFF1E1B18), Color(0xFFFFFFFF), 0.30f, 0.40f, 0.20f, 0.45f, alpha)
                scope.drawCircle(Color(0xFF2B211B).copy(alpha = alpha), headRadius * 0.16f, Offset(cx + fwdX * headRadius * 0.66f, cy + fwdY * headRadius * 0.66f))
                // Happy pink tongue tip
                scope.drawCircle(Color(0xFFFB7185).copy(alpha = alpha), headRadius * 0.14f, Offset(cx + fwdX * headRadius * 0.86f, cy + fwdY * headRadius * 0.86f))
                return true
            }
            HeadAccessory.BLACK_NINJA -> {
                // Sleek angular viper-ninja hood + glowing yellow slit eyes
                val p = Path().apply {
                    moveTo(cx + fwdX * headRadius * 1.28f, cy + fwdY * headRadius * 1.28f)
                    lineTo(cx + perpX * headRadius * 0.96f - fwdX * headRadius * 0.15f, cy + perpY * headRadius * 0.96f - fwdY * headRadius * 0.15f)
                    lineTo(cx - fwdX * headRadius * 0.92f, cy - fwdY * headRadius * 0.92f)
                    lineTo(cx - perpX * headRadius * 0.96f - fwdX * headRadius * 0.15f, cy - perpY * headRadius * 0.96f - fwdY * headRadius * 0.15f)
                    close()
                }
                scope.drawPath(p, Color(0xFF16181D).copy(alpha = alpha))
                scope.drawPath(p, Color(0xFF94A3B8).copy(alpha = 0.65f * alpha), style = Stroke(1.5f))
                // Bronze collar trim
                scope.drawLine(Color(0xFFD99B38).copy(alpha = alpha), Offset(cx - fwdX * headRadius * 0.62f - perpX * headRadius * 0.55f, cy - fwdY * headRadius * 0.62f - perpY * headRadius * 0.55f), Offset(cx - fwdX * headRadius * 0.62f + perpX * headRadius * 0.55f, cy - fwdY * headRadius * 0.62f + perpY * headRadius * 0.55f), (headRadius * 0.16f).coerceAtLeast(1.6f))
                drawSymmetricEyes(scope, cx, cy, fwdX, fwdY, perpX, perpY, headRadius, Color(0xFFFACC15), Color(0xFF09090B), 0.34f, 0.42f, 0.22f, 0.3f, alpha)
                return true
            }
            HeadAccessory.BLUE_WARRIOR -> {
                scope.drawCircle(Color(0xFF1E2D45).copy(alpha = alpha), headRadius * 1.04f, Offset(cx, cy))
                // Golden warrior forehead band
                scope.drawLine(Color(0xFFD99B38).copy(alpha = alpha), Offset(cx + fwdX * headRadius * 0.10f - perpX * headRadius * 0.90f, cy + fwdY * headRadius * 0.10f - perpY * headRadius * 0.90f), Offset(cx + fwdX * headRadius * 0.10f + perpX * headRadius * 0.90f, cy + fwdY * headRadius * 0.10f + perpY * headRadius * 0.90f), (headRadius * 0.22f).coerceAtLeast(2f))
                // Eye visor slit
                scope.drawLine(Color(0xFF0F172A).copy(alpha = alpha), Offset(cx + fwdX * headRadius * 0.38f - perpX * headRadius * 0.72f, cy + fwdY * headRadius * 0.38f - perpY * headRadius * 0.72f), Offset(cx + fwdX * headRadius * 0.38f + perpX * headRadius * 0.72f, cy + fwdY * headRadius * 0.38f + perpY * headRadius * 0.72f), (headRadius * 0.38f).coerceAtLeast(3f))
                drawSymmetricEyes(scope, cx, cy, fwdX, fwdY, perpX, perpY, headRadius, Color(0xFFD9F99D), Color(0xFF0F172A), 0.38f, 0.36f, 0.18f, 0.4f, alpha)
                return true
            }
            HeadAccessory.ZOMBIE_HEAD -> {
                scope.drawCircle(Color(0xFF7FA697).copy(alpha = alpha), headRadius * 1.02f, Offset(cx, cy))
                // Blood smudge & bulging asymmetric yellow googly eyes
                scope.drawCircle(Color(0xFF7F1D1D).copy(alpha = 0.72f * alpha), headRadius * 0.32f, Offset(cx - fwdX * headRadius * 0.45f, cy - fwdY * headRadius * 0.45f))
                for (side in floatArrayOf(-1f, 1f)) {
                    val eR = headRadius * (if (side < 0) 0.42f else 0.34f)
                    val ex = cx + fwdX * headRadius * 0.42f + perpX * headRadius * 0.48f * side
                    val ey = cy + fwdY * headRadius * 0.42f + perpY * headRadius * 0.48f * side
                    scope.drawCircle(Color(0xFFFEF08A).copy(alpha = alpha), eR, Offset(ex, ey))
                    scope.drawCircle(Color(0xFF991B1B).copy(alpha = alpha), eR * 0.85f, Offset(ex, ey), style = Stroke(1.3f))
                    scope.drawCircle(Color(0xFF7F1D1D).copy(alpha = alpha), eR * 0.30f, Offset(ex + fwdX * eR * 0.25f, ey + fwdY * eR * 0.25f))
                }
                // Exposed tiny teeth along front jaw
                for (t in floatArrayOf(-0.28f, 0f, 0.28f)) {
                    scope.drawCircle(Color(0xFFFEFCE8).copy(alpha = alpha), headRadius * 0.10f, Offset(cx + fwdX * headRadius * 0.90f + perpX * headRadius * t, cy + fwdY * headRadius * 0.90f + perpY * headRadius * t))
                }
                return true
            }
            HeadAccessory.ICE_CRYSTAL_HEAD -> {
                // Sharp faceted crystalline crown & front horn spike
                val p = Path().apply {
                    moveTo(cx + fwdX * headRadius * 1.48f, cy + fwdY * headRadius * 1.48f)
                    lineTo(cx + perpX * headRadius * 1.05f - fwdX * headRadius * 0.22f, cy + perpY * headRadius * 1.05f - fwdY * headRadius * 0.22f)
                    lineTo(cx - fwdX * headRadius * 0.85f, cy - fwdY * headRadius * 0.85f)
                    lineTo(cx - perpX * headRadius * 1.05f - fwdX * headRadius * 0.22f, cy - perpY * headRadius * 1.05f - fwdY * headRadius * 0.22f)
                    close()
                }
                scope.drawPath(p, Color(0xFFC4B5FD).copy(alpha = alpha))
                scope.drawPath(p, Color(0xFFFFFFFF).copy(alpha = 0.9f * alpha), style = Stroke(1.6f))
                drawSymmetricEyes(scope, cx, cy, fwdX, fwdY, perpX, perpY, headRadius, Color(0xFFFFFFFF), Color(0xFF4F46E5), 0.34f, 0.40f, 0.20f, 0.3f, alpha)
                return true
            }
            HeadAccessory.FIRE_DRAGON_HEAD -> {
                // Curved dark-brown dragon horns flanking crimson head
                for (side in floatArrayOf(-1f, 1f)) {
                    val hp = Path().apply {
                        moveTo(cx - fwdX * headRadius * 0.15f + perpX * headRadius * 0.60f * side, cy - fwdY * headRadius * 0.15f + perpY * headRadius * 0.60f * side)
                        lineTo(cx - fwdX * headRadius * 0.72f + perpX * headRadius * 1.42f * side, cy - fwdY * headRadius * 0.72f + perpY * headRadius * 1.42f * side)
                        lineTo(cx - fwdX * headRadius * 0.55f + perpX * headRadius * 0.65f * side, cy - fwdY * headRadius * 0.55f + perpY * headRadius * 0.65f * side)
                        close()
                    }
                    scope.drawPath(hp, Color(0xFF4A2511).copy(alpha = alpha))
                }
                val headPath = Path().apply {
                    moveTo(cx + fwdX * headRadius * 1.32f, cy + fwdY * headRadius * 1.32f)
                    lineTo(cx + perpX * headRadius * 0.96f - fwdX * headRadius * 0.25f, cy + perpY * headRadius * 0.96f - fwdY * headRadius * 0.25f)
                    lineTo(cx - fwdX * headRadius * 0.92f, cy - fwdY * headRadius * 0.92f)
                    lineTo(cx - perpX * headRadius * 0.96f - fwdX * headRadius * 0.25f, cy - perpY * headRadius * 0.96f - fwdY * headRadius * 0.25f)
                    close()
                }
                scope.drawPath(headPath, Color(0xFFDC2626).copy(alpha = alpha))
                scope.drawPath(headPath, Color(0xFFFDE047).copy(alpha = 0.65f * alpha), style = Stroke(1.3f))
                drawSymmetricEyes(scope, cx, cy, fwdX, fwdY, perpX, perpY, headRadius, Color(0xFFFDE047), Color(0xFFB91C1C), 0.36f, 0.42f, 0.22f, 0.4f, alpha)
                return true
            }
            HeadAccessory.PINK_CAT -> {
                drawPointedEars(scope, cx, cy, fwdX, fwdY, perpX, perpY, headRadius, Color(0xFFF472B6).copy(alpha = alpha), Color(0xFFC026D3).copy(alpha = alpha), 0.78f, 0.56f)
                scope.drawCircle(Color(0xFFF9A8D4).copy(alpha = alpha), headRadius * 1.04f, Offset(cx, cy))
                drawSymmetricEyes(scope, cx, cy, fwdX, fwdY, perpX, perpY, headRadius, Color(0xFFFFFFFF), Color(0xFF1E1B4B), 0.34f, 0.40f, 0.26f, 0.58f, alpha)
                scope.drawCircle(Color(0xFFBE185D).copy(alpha = alpha), headRadius * 0.13f, Offset(cx + fwdX * headRadius * 0.68f, cy + fwdY * headRadius * 0.68f))
                return true
            }
            HeadAccessory.ROBOT_HEAD -> {
                scope.drawCircle(Color(0xFFE0F2FE).copy(alpha = alpha), headRadius * 1.04f, Offset(cx, cy))
                scope.drawCircle(Color(0xFF1E3A5F).copy(alpha = alpha), headRadius * 1.04f, Offset(cx, cy), style = Stroke(1.8f))
                // Dark blue visor mask
                scope.drawCircle(Color(0xFF0F2942).copy(alpha = alpha), headRadius * 0.70f, Offset(cx + fwdX * headRadius * 0.24f, cy + fwdY * headRadius * 0.24f))
                // Glowing cyan LED eyes + tiny antenna dome
                drawSymmetricEyes(scope, cx, cy, fwdX, fwdY, perpX, perpY, headRadius, Color(0xFF38BDF8), Color(0xFFFFFFFF), 0.34f, 0.36f, 0.22f, 0.45f, alpha)
                scope.drawCircle(Color(0xFF00F0FF).copy(alpha = alpha), headRadius * 0.16f, Offset(cx - fwdX * headRadius * 0.55f, cy - fwdY * headRadius * 0.55f))
                return true
            }
            HeadAccessory.CROCODILE_HEAD -> {
                // Elongated olive-green snout with cream osteoderms
                val p = Path().apply {
                    moveTo(cx + fwdX * headRadius * 1.46f, cy + fwdY * headRadius * 1.46f)
                    lineTo(cx + perpX * headRadius * 0.88f + fwdX * headRadius * 0.15f, cy + perpY * headRadius * 0.88f + fwdY * headRadius * 0.15f)
                    lineTo(cx + perpX * headRadius * 0.96f - fwdX * headRadius * 0.75f, cy + perpY * headRadius * 0.96f - fwdY * headRadius * 0.75f)
                    lineTo(cx - perpX * headRadius * 0.96f - fwdX * headRadius * 0.75f, cy - perpY * headRadius * 0.96f - fwdY * headRadius * 0.75f)
                    lineTo(cx - perpX * headRadius * 0.88f + fwdX * headRadius * 0.15f, cy - perpY * headRadius * 0.88f + fwdY * headRadius * 0.15f)
                    close()
                }
                scope.drawPath(p, Color(0xFF4F7A38).copy(alpha = alpha))
                scope.drawPath(p, Color(0xFF365314).copy(alpha = alpha), style = Stroke(1.5f))
                drawSymmetricEyes(scope, cx, cy, fwdX, fwdY, perpX, perpY, headRadius, Color(0xFFFACC15), Color(0xFF14532D), 0.12f, 0.50f, 0.22f, 0.5f, alpha)
                for (side in floatArrayOf(-1f, 1f)) {
                    scope.drawCircle(Color(0xFF1A2E05).copy(alpha = alpha), headRadius * 0.09f, Offset(cx + fwdX * headRadius * 1.05f + perpX * headRadius * 0.22f * side, cy + fwdY * headRadius * 1.05f + perpY * headRadius * 0.22f * side))
                }
                return true
            }
            HeadAccessory.RAINBOW_HEAD -> {
                // Bright glossy red sphere head with huge cute anime eyes
                scope.drawCircle(Color(0xFFE60012).copy(alpha = alpha), headRadius * 1.05f, Offset(cx, cy))
                scope.drawCircle(Color.White.copy(alpha = 0.35f * alpha), headRadius * 0.34f, Offset(cx - fwdX * headRadius * 0.3f, cy - fwdY * headRadius * 0.3f))
                drawSymmetricEyes(scope, cx, cy, fwdX, fwdY, perpX, perpY, headRadius, Color(0xFFFFFFFF), Color(0xFF09090B), 0.30f, 0.44f, 0.40f, 0.65f, alpha)
                return true
            }
            HeadAccessory.COW_HEAD -> {
                // Floppy spotted cow ears + cream head + pink snout muzzle
                for (side in floatArrayOf(-1f, 1f)) {
                    val ex = cx - fwdX * headRadius * 0.18f + perpX * headRadius * 1.04f * side
                    val ey = cy - fwdY * headRadius * 0.18f + perpY * headRadius * 1.04f * side
                    scope.drawCircle(if (side < 0) Color(0xFF1F242B).copy(alpha = alpha) else Color(0xFFF8FAFC).copy(alpha = alpha), headRadius * 0.34f, Offset(ex, ey))
                    scope.drawCircle(Color(0xFF334155).copy(alpha = 0.5f * alpha), headRadius * 0.34f, Offset(ex, ey), style = Stroke(1.2f))
                }
                scope.drawCircle(Color(0xFFF8FAFC).copy(alpha = alpha), headRadius * 1.02f, Offset(cx, cy))
                // Black spot over one ear
                scope.drawCircle(Color(0xFF1F242B).copy(alpha = alpha), headRadius * 0.36f, Offset(cx - fwdX * headRadius * 0.25f - perpX * headRadius * 0.42f, cy - fwdY * headRadius * 0.25f - perpY * headRadius * 0.42f))
                // Pink snout muzzle
                scope.drawCircle(Color(0xFFFBCFE8).copy(alpha = alpha), headRadius * 0.48f, Offset(cx + fwdX * headRadius * 0.58f, cy + fwdY * headRadius * 0.58f))
                for (side in floatArrayOf(-1f, 1f)) {
                    scope.drawCircle(Color(0xFF9D174D).copy(alpha = alpha), headRadius * 0.08f, Offset(cx + fwdX * headRadius * 0.68f + perpX * headRadius * 0.18f * side, cy + fwdY * headRadius * 0.68f + perpY * headRadius * 0.18f * side))
                }
                drawSymmetricEyes(scope, cx, cy, fwdX, fwdY, perpX, perpY, headRadius, Color(0xFF0F172A), Color(0xFFFFFFFF), 0.18f, 0.42f, 0.16f, 0.4f, alpha)
                return true
            }
            HeadAccessory.ICE_CREATURE_HEAD -> {
                // Misty round frost ghost head + hollow dark eyes + jagged ice grin
                scope.drawCircle(Color(0xFFD8E9F0).copy(alpha = 0.96f * alpha), headRadius * 1.08f, Offset(cx, cy))
                scope.drawCircle(Color(0xFFE0F2FE).copy(alpha = 0.85f * alpha), headRadius * 1.08f, Offset(cx, cy), style = Stroke(2f))
                drawSymmetricEyes(scope, cx, cy, fwdX, fwdY, perpX, perpY, headRadius, Color(0xFF334155), Color(0xFFE0F2FE), 0.25f, 0.40f, 0.24f, 0.35f, alpha)
                // Jagged spectral mouth
                val mp = Path().apply {
                    moveTo(cx + fwdX * headRadius * 0.62f - perpX * headRadius * 0.32f, cy + fwdY * headRadius * 0.62f - perpY * headRadius * 0.32f)
                    lineTo(cx + fwdX * headRadius * 0.72f - perpX * headRadius * 0.12f, cy + fwdY * headRadius * 0.72f - perpY * headRadius * 0.12f)
                    lineTo(cx + fwdX * headRadius * 0.56f, cy + fwdY * headRadius * 0.56f)
                    lineTo(cx + fwdX * headRadius * 0.72f + perpX * headRadius * 0.12f, cy + fwdY * headRadius * 0.72f + perpY * headRadius * 0.12f)
                    lineTo(cx + fwdX * headRadius * 0.62f + perpX * headRadius * 0.32f, cy + fwdY * headRadius * 0.62f + perpY * headRadius * 0.32f)
                }
                scope.drawPath(mp, Color(0xFF334155).copy(alpha = alpha), style = Stroke((headRadius * 0.10f).coerceAtLeast(1.2f)))
                return true
            }
            else -> return SnakeSkinRendererExtra.drawHead(scope, skin, cx, cy, angle, headRadius, alpha) ?: false
        }
    }

    private fun drawPointedEars(
        scope: DrawScope, cx: Float, cy: Float, fwdX: Float, fwdY: Float, perpX: Float, perpY: Float,
        headRadius: Float, outerColor: Color, innerColor: Color, distFactor: Float, sizeFactor: Float
    ) {
        val earDist = headRadius * distFactor
        val earSize = headRadius * sizeFactor
        for (side in floatArrayOf(-1f, 1f)) {
            val bx = cx - fwdX * headRadius * 0.20f + perpX * earDist * side
            val by = cy - fwdY * headRadius * 0.20f + perpY * earDist * side
            val tipX = bx - fwdX * earSize * 0.85f + perpX * earSize * 0.36f * side
            val tipY = by - fwdY * earSize * 0.85f + perpY * earSize * 0.36f * side
            val p = Path().apply {
                moveTo(bx - perpX * earSize * 0.45f, by - perpY * earSize * 0.45f)
                lineTo(tipX, tipY)
                lineTo(bx + perpX * earSize * 0.45f, by + perpY * earSize * 0.45f)
                close()
            }
            scope.drawPath(p, outerColor)
            val ip = Path().apply {
                moveTo(bx - perpX * earSize * 0.22f, by - perpY * earSize * 0.22f)
                lineTo((bx + tipX) * 0.5f, (by + tipY) * 0.5f)
                lineTo(bx + perpX * earSize * 0.22f, by + perpY * earSize * 0.22f)
                close()
            }
            scope.drawPath(ip, innerColor)
        }
    }

    private fun drawSymmetricEyes(
        scope: DrawScope, cx: Float, cy: Float, fwdX: Float, fwdY: Float, perpX: Float, perpY: Float,
        headRadius: Float, eyeCol: Color, pupilCol: Color,
        fwdRatio: Float, sideRatio: Float, eyeRRatio: Float, pupilRRatio: Float, alpha: Float
    ) {
        val eyeR = headRadius * eyeRRatio
        val pupilR = eyeR * pupilRRatio
        for (side in floatArrayOf(-1f, 1f)) {
            val ex = cx + fwdX * headRadius * fwdRatio + perpX * headRadius * sideRatio * side
            val ey = cy + fwdY * headRadius * fwdRatio + perpY * headRadius * sideRatio * side
            scope.drawCircle(eyeCol.copy(alpha = alpha), eyeR, Offset(ex, ey))
            scope.drawCircle(Color(0x33000000).copy(alpha = 0.25f * alpha), eyeR, Offset(ex, ey), style = Stroke(1f))
            scope.drawCircle(pupilCol.copy(alpha = alpha), pupilR, Offset(ex + fwdX * eyeR * 0.16f, ey + fwdY * eyeR * 0.16f))
            scope.drawCircle(Color.White.copy(alpha = 0.9f * alpha), pupilR * 0.36f, Offset(ex + fwdX * eyeR * 0.1f - perpX * pupilR * 0.2f, ey + fwdY * eyeR * 0.1f - perpY * pupilR * 0.2f))
        }
    }

    private fun drawDiamond(scope: DrawScope, sx: Float, sy: Float, r: Float, color: Color) {
        val p = Path().apply {
            moveTo(sx, sy - r)
            lineTo(sx + r * 0.85f, sy)
            lineTo(sx, sy + r)
            lineTo(sx - r * 0.85f, sy)
            close()
        }
        scope.drawPath(p, color)
    }

    private fun drawDiamondStroke(scope: DrawScope, sx: Float, sy: Float, r: Float, color: Color) {
        val p = Path().apply {
            moveTo(sx, sy - r)
            lineTo(sx + r * 0.85f, sy)
            lineTo(sx, sy + r)
            lineTo(sx - r * 0.85f, sy)
            close()
        }
        scope.drawPath(p, color, style = Stroke(1.2f))
    }
}
