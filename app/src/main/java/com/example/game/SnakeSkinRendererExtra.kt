package com.example.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.data.GraphicsQuality
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Procedural body segment textures and expressive heads for the 19 skins
 * in [ReferenceSkinsPack2] (`20261219_180730_2778cc81.jpg`).
 */
object SnakeSkinRendererExtra {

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
        quality: GraphicsQuality
    ): Boolean {
        val perpX = -sin(angle)
        val perpY = cos(angle)
        val fwdX = cos(angle)
        val fwdY = sin(angle)

        return when (skin.pattern) {
            SkinPattern.COSMIC_AXOLOTL_AURA -> {
                // Radiant wavy magenta/cyan edge aura + starry indigo center stripe
                if (quality != GraphicsQuality.LOW) {
                    val wave = sin(index * 0.45f - timeSec * 4f) * r * 0.16f
                    scope.drawCircle(Color(0xFFEC4899).copy(alpha = 0.55f * alpha), r * 1.24f + wave * 0.5f, Offset(sx, sy))
                    scope.drawCircle(Color(0xFF22D3EE).copy(alpha = 0.48f * alpha), r * 1.06f, Offset(sx, sy))
                }
                scope.drawCircle(Color(0xFF1E3A8A).copy(alpha = 0.92f * alpha), r * 0.72f, Offset(sx, sy))
                if (index % 2 == 0) {
                    val ox = cos(index * 2.1f) * r * 0.32f
                    val oy = sin(index * 1.7f) * r * 0.32f
                    val twinkle = 0.6f + 0.4f * sin(timeSec * 5f + index)
                    scope.drawCircle(Color.White.copy(alpha = twinkle * alpha), (r * 0.15f).coerceAtLeast(1.1f), Offset(sx + ox, sy + oy))
                }
                true
            }
            SkinPattern.GLOSSY_BEAD -> {
                // Plump glossy candy/worm bead highlight & soft shadow rim
                scope.drawCircle(Color(0x28000000).copy(alpha = 0.25f * alpha), r, Offset(sx, sy), style = Stroke((r * 0.13f).coerceAtLeast(1f)))
                scope.drawCircle(Color.White.copy(alpha = 0.42f * alpha), r * 0.36f, Offset(sx - r * 0.26f, sy - r * 0.28f))
                true
            }
            SkinPattern.DARK_FLAME_PLUME -> {
                // Feathered midnight flame wisps along sides
                for (side in floatArrayOf(-1f, 1f)) {
                    val p = Path().apply {
                        moveTo(sx + perpX * r * 0.62f * side, sy + perpY * r * 0.62f * side)
                        lineTo(sx + perpX * r * 1.32f * side - fwdX * r * 0.34f, sy + perpY * r * 1.32f * side - fwdY * r * 0.34f)
                        lineTo(sx + perpX * r * 0.42f * side - fwdX * r * 0.56f, sy + perpY * r * 0.42f * side - fwdY * r * 0.56f)
                        close()
                    }
                    scope.drawPath(p, Color(0xFF1E293B).copy(alpha = 0.92f * alpha))
                }
                if (index % 4 == 0 && quality == GraphicsQuality.HIGH) {
                    scope.drawCircle(Color(0xFF38BDF8).copy(alpha = 0.22f * alpha), r * 0.32f, Offset(sx, sy))
                }
                true
            }
            SkinPattern.CYBER_ARMOR_PINK -> {
                // Black armored plates with crisp neon magenta chevrons
                scope.drawCircle(Color(0xFF0F172A).copy(alpha = 0.94f * alpha), r * 0.88f, Offset(sx, sy))
                if (index % 2 == 0) {
                    scope.drawLine(
                        Color(0xFFF472B6).copy(alpha = 0.9f * alpha),
                        Offset(sx - perpX * r * 0.82f, sy - perpY * r * 0.82f),
                        Offset(sx + perpX * r * 0.82f, sy + perpY * r * 0.82f),
                        (r * 0.18f).coerceAtLeast(1.4f)
                    )
                }
                true
            }
            SkinPattern.TAKOYAKI_SKEWER -> {
                // Golden takoyaki ball with dark sauce glaze and crisp white mayo zigzag
                scope.drawCircle(Color(0xFFD97706).copy(alpha = 0.92f * alpha), r * 0.92f, Offset(sx, sy))
                scope.drawCircle(Color(0xFF78350F).copy(alpha = 0.82f * alpha), r * 0.62f, Offset(sx, sy))
                if (index % 2 == 0) {
                    val mayo = Path().apply {
                        moveTo(sx - perpX * r * 0.65f, sy - perpY * r * 0.65f)
                        lineTo(sx + fwdX * r * 0.22f, sy + fwdY * r * 0.22f)
                        lineTo(sx + perpX * r * 0.65f, sy + perpY * r * 0.65f)
                    }
                    scope.drawPath(mayo, Color(0xFFFFFBEB).copy(alpha = 0.92f * alpha), style = Stroke((r * 0.16f).coerceAtLeast(1.3f)))
                }
                true
            }
            SkinPattern.LIGHTNING_FUR -> {
                // Slate-blue fur tufts + sharp white lightning bolt down center
                for (side in floatArrayOf(-1f, 1f)) {
                    val p = Path().apply {
                        moveTo(sx + perpX * r * 0.7f * side, sy + perpY * r * 0.7f * side)
                        lineTo(sx + perpX * r * 1.18f * side - fwdX * r * 0.24f, sy + perpY * r * 1.18f * side - fwdY * r * 0.24f)
                        lineTo(sx + perpX * r * 0.55f * side - fwdX * r * 0.44f, sy + perpY * r * 0.55f * side - fwdY * r * 0.44f)
                        close()
                    }
                    scope.drawPath(p, Color(0xFF334155).copy(alpha = 0.9f * alpha))
                }
                if (index % 2 == 0) {
                    val bolt = Path().apply {
                        moveTo(sx - fwdX * r * 0.45f - perpX * r * 0.18f, sy - fwdY * r * 0.45f - perpY * r * 0.18f)
                        lineTo(sx + perpX * r * 0.24f, sy + perpY * r * 0.24f)
                        lineTo(sx + fwdX * r * 0.45f - perpX * r * 0.12f, sy + fwdY * r * 0.45f - perpY * r * 0.12f)
                    }
                    scope.drawPath(bolt, Color.White.copy(alpha = 0.95f * alpha), style = Stroke((r * 0.18f).coerceAtLeast(1.4f)))
                }
                true
            }
            SkinPattern.KITSUNE_SWIRLS -> {
                // Snowy fluffy tail + delicate pink flame swirls
                for (side in floatArrayOf(-1f, 1f)) {
                    val p = Path().apply {
                        moveTo(sx + perpX * r * 0.7f * side, sy + perpY * r * 0.7f * side)
                        lineTo(sx + perpX * r * 1.24f * side - fwdX * r * 0.22f, sy + perpY * r * 1.24f * side - fwdY * r * 0.22f)
                        lineTo(sx + perpX * r * 0.5f * side - fwdX * r * 0.48f, sy + perpY * r * 0.5f * side - fwdY * r * 0.48f)
                        close()
                    }
                    scope.drawPath(p, Color(0xFFFDF2F8).copy(alpha = 0.92f * alpha))
                }
                if (index % 3 == 1) {
                    val s = if ((index / 3) % 2 == 0) 1f else -1f
                    scope.drawCircle(Color(0xFFF472B6).copy(alpha = 0.78f * alpha), r * 0.28f, Offset(sx + perpX * r * 0.34f * s, sy + perpY * r * 0.34f * s), style = Stroke((r * 0.14f).coerceAtLeast(1.2f)))
                }
                if (index >= total - 3) {
                    scope.drawCircle(Color(0xFF67E8F9).copy(alpha = 0.5f * alpha), r * 1.15f, Offset(sx, sy))
                }
                true
            }
            SkinPattern.IMPERIAL_LANTERN_SCALES -> {
                // Ornate crimson scales trimmed with gleaming imperial gold arcs
                scope.drawCircle(Color(0xFFB91C1C).copy(alpha = 0.94f * alpha), r * 0.92f, Offset(sx, sy))
                scope.drawCircle(Color(0xFFFBBF24).copy(alpha = 0.92f * alpha), r * 0.88f, Offset(sx, sy), style = Stroke((r * 0.14f).coerceAtLeast(1.2f)))
                if (index % 2 == 0) {
                    scope.drawCircle(Color(0xFFFDE68A).copy(alpha = 0.85f * alpha), r * 0.22f, Offset(sx, sy))
                }
                true
            }
            SkinPattern.FRETWORK_ARMOR -> {
                // Red Chinese fretwork armor band with gold border
                scope.drawLine(
                    Color(0xFFF59E0B).copy(alpha = 0.95f * alpha),
                    Offset(sx - perpX * r * 0.92f, sy - perpY * r * 0.92f),
                    Offset(sx + perpX * r * 0.92f, sy + perpY * r * 0.92f),
                    (r * 0.24f).coerceAtLeast(1.8f)
                )
                if (index % 2 == 0) {
                    scope.drawCircle(Color(0xFF991B1B).copy(alpha = 0.9f * alpha), r * 0.42f, Offset(sx, sy), style = Stroke((r * 0.13f).coerceAtLeast(1f)))
                }
                true
            }
            SkinPattern.PIXEL_DIAMOND_GRID -> {
                // Retro 8-bit square pixel body + diamond center
                val deg = Math.toDegrees(angle.toDouble()).toFloat()
                scope.rotate(deg, Offset(sx, sy)) {
                    scope.drawRect(Color(0xFF1E3A8A).copy(alpha = 0.95f * alpha), Offset(sx - r * 0.92f, sy - r * 0.92f), Size(r * 1.84f, r * 1.84f))
                    scope.drawRect(Color(0xFF38BDF8).copy(alpha = 0.95f * alpha), Offset(sx - r * 0.62f, sy - r * 0.62f), Size(r * 1.24f, r * 1.24f))
                    if (index % 2 == 0) {
                        scope.drawRect(Color(0xFF0F172A).copy(alpha = 0.9f * alpha), Offset(sx - r * 0.28f, sy - r * 0.28f), Size(r * 0.56f, r * 0.56f))
                    }
                }
                true
            }
            SkinPattern.NEON_ENERGY_BEAM -> {
                // Seamless glowing cyan-to-white laser beam
                scope.drawCircle(Color(0xFF0284C7).copy(alpha = 0.36f * alpha), r * 1.48f, Offset(sx, sy))
                scope.drawCircle(Color(0xFF22D3EE).copy(alpha = 0.72f * alpha), r * 1.06f, Offset(sx, sy))
                scope.drawCircle(Color(0xFFFFFFFF).copy(alpha = 0.92f * alpha), r * 0.62f, Offset(sx, sy))
                true
            }
            SkinPattern.SYNTHWAVE_RIBBON -> {
                // Multi-lane neon synthwave speed-trail beam (cyan edge / purple mid / magenta core)
                scope.drawCircle(Color(0xFF22D3EE).copy(alpha = 0.55f * alpha), r * 1.18f, Offset(sx + perpX * r * 0.28f, sy + perpY * r * 0.28f))
                scope.drawCircle(Color(0xFFFF2A85).copy(alpha = 0.62f * alpha), r * 1.12f, Offset(sx - perpX * r * 0.26f, sy - perpY * r * 0.26f))
                scope.drawCircle(Color(0xFFC084FC).copy(alpha = 0.85f * alpha), r * 0.72f, Offset(sx, sy))
                true
            }
            SkinPattern.FLUFFY_CLOUD_PUFF -> {
                // Ultra-soft scalloped white puff cloud body
                for (side in floatArrayOf(-1f, 1f)) {
                    scope.drawCircle(Color(0xFFF8FAFC).copy(alpha = 0.95f * alpha), r * 0.66f, Offset(sx + perpX * r * 0.62f * side, sy + perpY * r * 0.62f * side))
                }
                scope.drawCircle(Color.White.copy(alpha = 0.98f * alpha), r * 0.92f, Offset(sx, sy))
                if (skin.headAccessory == HeadAccessory.FLUFFY_PANDA && index >= total - 2) {
                    scope.drawCircle(Color(0xFF18181B).copy(alpha = alpha), r * 0.42f, Offset(sx + perpX * r * 0.5f, sy + perpY * r * 0.5f))
                    scope.drawCircle(Color(0xFF18181B).copy(alpha = alpha), r * 0.42f, Offset(sx - perpX * r * 0.5f, sy - perpY * r * 0.5f))
                }
                true
            }
            SkinPattern.PHOENIX_FLAMES -> {
                // Sculpted golden-orange flame plumes along sides
                for (side in floatArrayOf(-1f, 1f)) {
                    val flicker = 1f + sin(timeSec * 10f + index * 0.9f) * 0.14f
                    val p = Path().apply {
                        moveTo(sx + perpX * r * 0.62f * side, sy + perpY * r * 0.62f * side)
                        lineTo(sx + perpX * r * 1.42f * side * flicker - fwdX * r * 0.35f, sy + perpY * r * 1.42f * side * flicker - fwdY * r * 0.35f)
                        lineTo(sx + perpX * r * 0.45f * side - fwdX * r * 0.62f, sy + perpY * r * 0.45f * side - fwdY * r * 0.62f)
                        close()
                    }
                    scope.drawPath(p, Color(0xFFF97316).copy(alpha = 0.88f * alpha))
                }
                scope.drawCircle(Color(0xFFFEF08A).copy(alpha = 0.55f * alpha), r * 0.55f, Offset(sx, sy))
                true
            }
            SkinPattern.MACAW_FEATHERS -> {
                // Layered colorful tropical parrot feathers
                val featherCol = Color(skin.colors[index % skin.colors.size]).copy(alpha = 0.95f * alpha)
                for (side in floatArrayOf(-1f, 1f)) {
                    val p = Path().apply {
                        moveTo(sx + perpX * r * 0.52f * side, sy + perpY * r * 0.52f * side)
                        lineTo(sx + perpX * r * 1.28f * side - fwdX * r * 0.25f, sy + perpY * r * 1.28f * side - fwdY * r * 0.25f)
                        lineTo(sx + perpX * r * 0.42f * side - fwdX * r * 0.58f, sy + perpY * r * 0.42f * side - fwdY * r * 0.58f)
                        close()
                    }
                    scope.drawPath(p, featherCol)
                }
                scope.drawCircle(Color(skin.colors[(index + 1) % skin.colors.size]).copy(alpha = 0.9f * alpha), r * 0.62f, Offset(sx, sy))
                true
            }
            else -> false
        }
    }

    /** Returns null if not handled here, or Boolean (whether custom eyes were drawn). */
    fun drawHead(
        scope: DrawScope,
        skin: SnakeSkin,
        cx: Float,
        cy: Float,
        angle: Float,
        r: Float,
        alpha: Float
    ): Boolean? {
        val fwdX = cos(angle)
        val fwdY = sin(angle)
        val perpX = -fwdY
        val perpY = fwdX

        return when (skin.headAccessory) {
            HeadAccessory.COSMIC_AXOLOTL -> {
                // Radiant multicolored axolotl gills + cute teal head
                val gillColors = listOf(Color(0xFFEC4899), Color(0xFFF97316), Color(0xFF38BDF8))
                for (side in floatArrayOf(-1f, 1f)) {
                    gillColors.forEachIndexed { gi, gc ->
                        val gAng = angle + side * (1.2f + gi * 0.42f)
                        val gx = cx + cos(gAng) * r * 1.48f
                        val gy = cy + sin(gAng) * r * 1.48f
                        scope.drawLine(gc.copy(alpha = alpha), Offset(cx + perpX * r * 0.6f * side, cy + perpY * r * 0.6f * side), Offset(gx, gy), (r * 0.24f).coerceAtLeast(2.2f))
                    }
                }
                scope.drawCircle(Color(0xFF2DD4BF).copy(alpha = alpha), r * 1.04f, Offset(cx, cy))
                drawEyes(scope, cx, cy, fwdX, fwdY, perpX, perpY, r, Color(0xFF0F172A), Color(0xFF67E8F9), 0.36f, 0.42f, 0.22f, 0.48f, alpha)
                scope.drawCircle(Color(0xFFF472B6).copy(alpha = 0.7f * alpha), r * 0.16f, Offset(cx + fwdX * r * 0.2f + perpX * r * 0.66f, cy + fwdY * r * 0.2f + perpY * r * 0.66f))
                scope.drawCircle(Color(0xFFF472B6).copy(alpha = 0.7f * alpha), r * 0.16f, Offset(cx + fwdX * r * 0.2f - perpX * r * 0.66f, cy + fwdY * r * 0.2f - perpY * r * 0.66f))
                true
            }
            HeadAccessory.HEART_EYES_WORM -> {
                scope.drawCircle(Color(0xFF00C97E).copy(alpha = alpha), r * 1.05f, Offset(cx, cy))
                for (side in floatArrayOf(-1f, 1f)) {
                    val ex = cx + fwdX * r * 0.42f + perpX * r * 0.44f * side
                    val ey = cy + fwdY * r * 0.42f + perpY * r * 0.44f * side
                    val hr = r * 0.32f
                    val hp = Path().apply {
                        moveTo(ex - fwdX * hr * 0.65f, ey - fwdY * hr * 0.65f)
                        lineTo(ex + perpX * hr * 0.85f + fwdX * hr * 0.35f, ey + perpY * hr * 0.85f + fwdY * hr * 0.35f)
                        lineTo(ex + fwdX * hr * 0.12f, ey + fwdY * hr * 0.12f)
                        lineTo(ex - perpX * hr * 0.85f + fwdX * hr * 0.35f, ey - perpY * hr * 0.85f + fwdY * hr * 0.35f)
                        close()
                    }
                    scope.drawPath(hp, Color(0xFFEF4444).copy(alpha = alpha))
                    scope.drawCircle(Color(0xFFEF4444).copy(alpha = alpha), hr * 0.50f, Offset(ex + perpX * hr * 0.42f + fwdX * hr * 0.42f, ey + perpY * hr * 0.42f + fwdY * hr * 0.42f))
                    scope.drawCircle(Color(0xFFEF4444).copy(alpha = alpha), hr * 0.50f, Offset(ex - perpX * hr * 0.42f + fwdX * hr * 0.42f, ey - perpY * hr * 0.42f + fwdY * hr * 0.42f))
                }
                true
            }
            HeadAccessory.GOOGLY_EYES_WORM -> {
                scope.drawCircle(Color(0xFF27272A).copy(alpha = alpha), r * 1.04f, Offset(cx, cy))
                drawEyes(scope, cx, cy, fwdX, fwdY, perpX, perpY, r, Color(0xFFFEF08A), Color(0xFF09090B), 0.38f, 0.44f, 0.38f, 0.42f, alpha)
                true
            }
            HeadAccessory.ANGRY_EYES_WORM -> {
                scope.drawCircle(Color(0xFF0EA5E9).copy(alpha = alpha), r * 1.04f, Offset(cx, cy))
                for (side in floatArrayOf(-1f, 1f)) {
                    val ex = cx + fwdX * r * 0.38f + perpX * r * 0.44f * side
                    val ey = cy + fwdY * r * 0.38f + perpY * r * 0.44f * side
                    scope.drawCircle(Color(0xFFDC2626).copy(alpha = alpha), r * 0.34f, Offset(ex, ey))
                    scope.drawCircle(Color(0xFF0F172A).copy(alpha = alpha), r * 0.20f, Offset(ex + fwdX * r * 0.08f, ey + fwdY * r * 0.08f))
                    // Angry slanted brow
                    scope.drawLine(Color(0xFF7F1D1D).copy(alpha = alpha), Offset(ex - perpX * r * 0.28f * side + fwdX * r * 0.2f, ey - perpY * r * 0.28f * side + fwdY * r * 0.2f), Offset(ex + perpX * r * 0.28f * side - fwdX * r * 0.12f, ey + perpY * r * 0.28f * side - fwdY * r * 0.12f), (r * 0.14f).coerceAtLeast(1.6f))
                }
                true
            }
            HeadAccessory.BIG_EYES_WORM -> {
                scope.drawCircle(Color(0xFFA3E635).copy(alpha = alpha), r * 1.04f, Offset(cx, cy))
                drawEyes(scope, cx, cy, fwdX, fwdY, perpX, perpY, r, Color.White, Color(0xFF14532D), 0.38f, 0.46f, 0.42f, 0.56f, alpha)
                true
            }
            HeadAccessory.FLAME_BLACK_CAT -> {
                drawEars(scope, cx, cy, fwdX, fwdY, perpX, perpY, r, Color(0xFFF97316).copy(alpha = alpha), Color(0xFFFDE047).copy(alpha = alpha), 0.78f, 0.62f)
                scope.drawCircle(Color(0xFF0F172A).copy(alpha = alpha), r * 1.05f, Offset(cx, cy))
                drawEyes(scope, cx, cy, fwdX, fwdY, perpX, perpY, r, Color(0xFFFACC15), Color(0xFF09090B), 0.34f, 0.42f, 0.26f, 0.42f, alpha)
                true
            }
            HeadAccessory.CYBER_MASKED_CAT -> {
                drawEars(scope, cx, cy, fwdX, fwdY, perpX, perpY, r, Color(0xFFF472B6).copy(alpha = alpha), Color(0xFF09090B).copy(alpha = alpha), 0.78f, 0.58f)
                scope.drawCircle(Color(0xFFF9A8D4).copy(alpha = alpha), r * 1.04f, Offset(cx, cy))
                // Black cyber mask band across eyes
                scope.drawLine(Color(0xFF0F172A).copy(alpha = alpha), Offset(cx + fwdX * r * 0.28f - perpX * r * 0.88f, cy + fwdY * r * 0.28f - perpY * r * 0.88f), Offset(cx + fwdX * r * 0.28f + perpX * r * 0.88f, cy + fwdY * r * 0.28f + perpY * r * 0.88f), (r * 0.54f).coerceAtLeast(4f))
                drawEyes(scope, cx, cy, fwdX, fwdY, perpX, perpY, r, Color(0xFF2DD4BF), Color(0xFF0F172A), 0.30f, 0.40f, 0.22f, 0.42f, alpha)
                true
            }
            HeadAccessory.TAKOYAKI_OCTOPUS -> {
                // Cute orange octopus head with tentacles and white sauce drizzle
                for (k in -2..2) {
                    val tx = cx + fwdX * r * 0.92f + perpX * r * 0.30f * k
                    val ty = cy + fwdY * r * 0.92f + perpY * r * 0.30f * k
                    scope.drawCircle(Color(0xFFEA580C).copy(alpha = alpha), r * 0.22f, Offset(tx, ty))
                }
                scope.drawCircle(Color(0xFFEA580C).copy(alpha = alpha), r * 1.02f, Offset(cx, cy))
                scope.drawCircle(Color(0xFFFEF3C7).copy(alpha = 0.85f * alpha), r * 0.34f, Offset(cx - fwdX * r * 0.32f, cy - fwdY * r * 0.32f))
                drawEyes(scope, cx, cy, fwdX, fwdY, perpX, perpY, r, Color.White, Color(0xFF431407), 0.32f, 0.40f, 0.24f, 0.55f, alpha)
                true
            }
            HeadAccessory.STORM_HUSKY -> {
                drawEars(scope, cx, cy, fwdX, fwdY, perpX, perpY, r, Color(0xFF475569).copy(alpha = alpha), Color(0xFFF1F5F9).copy(alpha = alpha), 0.78f, 0.58f)
                scope.drawCircle(Color(0xFF64748B).copy(alpha = alpha), r * 1.04f, Offset(cx, cy))
                scope.drawCircle(Color(0xFFF8FAFC).copy(alpha = alpha), r * 0.68f, Offset(cx + fwdX * r * 0.26f, cy + fwdY * r * 0.26f))
                drawEyes(scope, cx, cy, fwdX, fwdY, perpX, perpY, r, Color(0xFF0F172A), Color(0xFFFFFFFF), 0.30f, 0.38f, 0.18f, 0.45f, alpha)
                scope.drawCircle(Color(0xFF0F172A).copy(alpha = alpha), r * 0.14f, Offset(cx + fwdX * r * 0.68f, cy + fwdY * r * 0.68f))
                true
            }
            HeadAccessory.KITSUNE_FOX -> {
                drawEars(scope, cx, cy, fwdX, fwdY, perpX, perpY, r, Color(0xFFF8FAFC).copy(alpha = alpha), Color(0xFFF472B6).copy(alpha = alpha), 0.84f, 0.76f)
                scope.drawCircle(Color(0xFFFFFFFF).copy(alpha = alpha), r * 1.04f, Offset(cx, cy))
                // Crimson ribbon bow & gold bell
                scope.drawCircle(Color(0xFFEF4444).copy(alpha = alpha), r * 0.24f, Offset(cx - fwdX * r * 0.42f + perpX * r * 0.35f, cy - fwdY * r * 0.42f + perpY * r * 0.35f))
                scope.drawCircle(Color(0xFFEF4444).copy(alpha = alpha), r * 0.24f, Offset(cx - fwdX * r * 0.42f - perpX * r * 0.35f, cy - fwdY * r * 0.42f - perpY * r * 0.35f))
                scope.drawCircle(Color(0xFFFFD166).copy(alpha = alpha), r * 0.18f, Offset(cx - fwdX * r * 0.38f, cy - fwdY * r * 0.38f))
                drawEyes(scope, cx, cy, fwdX, fwdY, perpX, perpY, r, Color(0xFF0F172A), Color(0xFF67E8F9), 0.34f, 0.42f, 0.20f, 0.50f, alpha)
                true
            }
            HeadAccessory.ROYAL_RED_MOUSE -> {
                for (side in floatArrayOf(-1f, 1f)) {
                    scope.drawCircle(Color(0xFFFEE2E2).copy(alpha = alpha), r * 0.42f, Offset(cx - fwdX * r * 0.28f + perpX * r * 0.78f * side, cy - fwdY * r * 0.28f + perpY * r * 0.78f * side))
                    scope.drawCircle(Color(0xFFEF4444).copy(alpha = alpha), r * 0.24f, Offset(cx - fwdX * r * 0.28f + perpX * r * 0.78f * side, cy - fwdY * r * 0.28f + perpY * r * 0.78f * side))
                }
                scope.drawCircle(Color(0xFFF8FAFC).copy(alpha = alpha), r * 1.02f, Offset(cx, cy))
                // Imperial gold crown emblem
                scope.drawCircle(Color(0xFFFBBF24).copy(alpha = alpha), r * 0.32f, Offset(cx - fwdX * r * 0.36f, cy - fwdY * r * 0.36f))
                scope.drawCircle(Color(0xFFDC2626).copy(alpha = alpha), r * 0.16f, Offset(cx - fwdX * r * 0.36f, cy - fwdY * r * 0.36f))
                drawEyes(scope, cx, cy, fwdX, fwdY, perpX, perpY, r, Color(0xFF0F172A), Color(0xFFFFFFFF), 0.32f, 0.40f, 0.18f, 0.45f, alpha)
                scope.drawCircle(Color(0xFFDC2626).copy(alpha = alpha), r * 0.14f, Offset(cx + fwdX * r * 0.72f, cy + fwdY * r * 0.72f))
                true
            }
            HeadAccessory.WARRIOR_BOAR -> {
                // Ivory tusks protruding forward
                for (side in floatArrayOf(-1f, 1f)) {
                    val tp = Path().apply {
                        moveTo(cx + fwdX * r * 0.5f + perpX * r * 0.48f * side, cy + fwdY * r * 0.5f + perpY * r * 0.48f * side)
                        lineTo(cx + fwdX * r * 1.38f + perpX * r * 0.38f * side, cy + fwdY * r * 1.38f + perpY * r * 0.38f * side)
                        lineTo(cx + fwdX * r * 0.65f + perpX * r * 0.24f * side, cy + fwdY * r * 0.65f + perpY * r * 0.24f * side)
                        close()
                    }
                    scope.drawPath(tp, Color(0xFFFEF3C7).copy(alpha = alpha))
                }
                scope.drawCircle(Color(0xFF92400E).copy(alpha = alpha), r * 1.04f, Offset(cx, cy))
                // Dark warrior helmet brow
                scope.drawCircle(Color(0xFF1F2937).copy(alpha = alpha), r * 0.64f, Offset(cx - fwdX * r * 0.32f, cy - fwdY * r * 0.32f))
                drawEyes(scope, cx, cy, fwdX, fwdY, perpX, perpY, r, Color(0xFFFEF08A), Color(0xFF1C1917), 0.30f, 0.42f, 0.22f, 0.45f, alpha)
                true
            }
            HeadAccessory.PIXEL_COBRA -> {
                val deg = Math.toDegrees(angle.toDouble()).toFloat()
                scope.rotate(deg, Offset(cx, cy)) {
                    scope.drawRect(Color(0xFF1D4ED8).copy(alpha = alpha), Offset(cx - r, cy - r), Size(r * 2f, r * 2f))
                    scope.drawRect(Color(0xFF38BDF8).copy(alpha = alpha), Offset(cx - r * 0.7f, cy - r * 0.7f), Size(r * 1.4f, r * 1.4f))
                    scope.drawRect(Color(0xFFFDE047).copy(alpha = alpha), Offset(cx + r * 0.16f, cy - r * 0.56f), Size(r * 0.38f, r * 0.38f))
                    scope.drawRect(Color(0xFFFDE047).copy(alpha = alpha), Offset(cx + r * 0.16f, cy + r * 0.18f), Size(r * 0.38f, r * 0.38f))
                }
                true
            }
            HeadAccessory.NEON_LIGHTBEAM -> {
                // Futuristic dark-navy cyber visor emitter head
                val deg = Math.toDegrees(angle.toDouble()).toFloat()
                scope.rotate(deg, Offset(cx, cy)) {
                    scope.drawRoundRect(Color(0xFF0F172A).copy(alpha = alpha), Offset(cx - r * 1.15f, cy - r * 0.96f), Size(r * 2.3f, r * 1.92f), CornerRadius(r * 0.7f))
                    scope.drawRoundRect(Color(0xFF22D3EE).copy(alpha = alpha), Offset(cx - r * 1.15f, cy - r * 0.96f), Size(r * 2.3f, r * 1.92f), CornerRadius(r * 0.7f), style = Stroke(2f))
                    scope.drawCircle(Color(0xFF67E8F9).copy(alpha = alpha), r * 0.36f, Offset(cx + r * 0.35f, cy))
                }
                true
            }
            HeadAccessory.SYNTHWAVE_CAR -> {
                // Sleek top-down orange/purple sports car head
                val deg = Math.toDegrees(angle.toDouble()).toFloat()
                scope.rotate(deg, Offset(cx, cy)) {
                    scope.drawRoundRect(Color(0xFF3B0764).copy(alpha = alpha), Offset(cx - r * 1.25f, cy - r * 0.92f), Size(r * 2.5f, r * 1.84f), CornerRadius(r * 0.45f))
                    scope.drawRoundRect(Color(0xFFF97316).copy(alpha = alpha), Offset(cx - r * 0.85f, cy - r * 0.72f), Size(r * 1.95f, r * 1.44f), CornerRadius(r * 0.35f))
                    // Windshield
                    scope.drawRoundRect(Color(0xFF1E293B).copy(alpha = alpha), Offset(cx - r * 0.25f, cy - r * 0.56f), Size(r * 0.78f, r * 1.12f), CornerRadius(r * 0.2f))
                    // Glowing headlights
                    scope.drawCircle(Color(0xFFFEF08A).copy(alpha = alpha), r * 0.16f, Offset(cx + r * 1.04f, cy - r * 0.46f))
                    scope.drawCircle(Color(0xFFFEF08A).copy(alpha = alpha), r * 0.16f, Offset(cx + r * 1.04f, cy + r * 0.46f))
                }
                true
            }
            HeadAccessory.FLUFFY_PANDA -> {
                for (side in floatArrayOf(-1f, 1f)) {
                    scope.drawCircle(Color(0xFF18181B).copy(alpha = alpha), r * 0.40f, Offset(cx - fwdX * r * 0.42f + perpX * r * 0.74f * side, cy - fwdY * r * 0.42f + perpY * r * 0.74f * side))
                }
                scope.drawCircle(Color.White.copy(alpha = alpha), r * 1.06f, Offset(cx, cy))
                for (side in floatArrayOf(-1f, 1f)) {
                    val ex = cx + fwdX * r * 0.32f + perpX * r * 0.42f * side
                    val ey = cy + fwdY * r * 0.32f + perpY * r * 0.42f * side
                    scope.drawCircle(Color(0xFF18181B).copy(alpha = alpha), r * 0.30f, Offset(ex, ey))
                    scope.drawCircle(Color.White.copy(alpha = alpha), r * 0.10f, Offset(ex + fwdX * r * 0.08f, ey + fwdY * r * 0.08f))
                }
                scope.drawCircle(Color(0xFF18181B).copy(alpha = alpha), r * 0.13f, Offset(cx + fwdX * r * 0.68f, cy + fwdY * r * 0.68f))
                true
            }
            HeadAccessory.SOLAR_PHOENIX -> {
                val p = Path().apply {
                    moveTo(cx + fwdX * r * 1.50f, cy + fwdY * r * 1.50f)
                    lineTo(cx + perpX * r * 1.04f - fwdX * r * 0.2f, cy + perpY * r * 1.04f - fwdY * r * 0.2f)
                    lineTo(cx - fwdX * r * 0.92f, cy - fwdY * r * 0.92f)
                    lineTo(cx - perpX * r * 1.04f - fwdX * r * 0.2f, cy - perpY * r * 1.04f - fwdY * r * 0.2f)
                    close()
                }
                scope.drawPath(p, Color(0xFFEA580C).copy(alpha = alpha))
                scope.drawCircle(Color(0xFFFACC15).copy(alpha = 0.8f * alpha), r * 0.62f, Offset(cx, cy))
                drawEyes(scope, cx, cy, fwdX, fwdY, perpX, perpY, r, Color(0xFFFEF08A), Color(0xFF7C2D12), 0.32f, 0.38f, 0.22f, 0.45f, alpha)
                true
            }
            HeadAccessory.TROPICAL_MACAW -> {
                // Bright red parrot head + yellow beak + white cheek mask
                scope.drawCircle(Color(0xFFEF4444).copy(alpha = alpha), r * 1.04f, Offset(cx, cy))
                val beak = Path().apply {
                    moveTo(cx + fwdX * r * 1.48f, cy + fwdY * r * 1.48f)
                    lineTo(cx + fwdX * r * 0.56f + perpX * r * 0.36f, cy + fwdY * r * 0.56f + perpY * r * 0.36f)
                    lineTo(cx + fwdX * r * 0.56f - perpX * r * 0.36f, cy + fwdY * r * 0.56f - perpY * r * 0.36f)
                    close()
                }
                scope.drawPath(beak, Color(0xFFFACC15).copy(alpha = alpha))
                drawEyes(scope, cx, cy, fwdX, fwdY, perpX, perpY, r, Color.White, Color(0xFF0F172A), 0.28f, 0.46f, 0.28f, 0.46f, alpha)
                true
            }
            HeadAccessory.FLUFFY_BUNNY -> {
                // Long white bunny ears with pink centers
                for (side in floatArrayOf(-1f, 1f)) {
                    val ex = cx - fwdX * r * 0.68f + perpX * r * 0.46f * side
                    val ey = cy - fwdY * r * 0.68f + perpY * r * 0.46f * side
                    val deg = Math.toDegrees(angle.toDouble()).toFloat() + side * 14f
                    scope.rotate(deg, Offset(ex, ey)) {
                        scope.drawRoundRect(Color.White.copy(alpha = alpha), Offset(ex - r * 0.72f, ey - r * 0.26f), Size(r * 1.38f, r * 0.52f), CornerRadius(r * 0.28f))
                        scope.drawRoundRect(Color(0xFFFBCFE8).copy(alpha = alpha), Offset(ex - r * 0.54f, ey - r * 0.14f), Size(r * 0.98f, r * 0.28f), CornerRadius(r * 0.16f))
                    }
                }
                scope.drawCircle(Color.White.copy(alpha = alpha), r * 1.05f, Offset(cx, cy))
                drawEyes(scope, cx, cy, fwdX, fwdY, perpX, perpY, r, Color(0xFF1E293B), Color.White, 0.32f, 0.38f, 0.18f, 0.42f, alpha)
                scope.drawCircle(Color(0xFFF472B6).copy(alpha = alpha), r * 0.13f, Offset(cx + fwdX * r * 0.68f, cy + fwdY * r * 0.68f))
                true
            }
            else -> null
        }
    }

    private fun drawEars(
        scope: DrawScope, cx: Float, cy: Float, fwdX: Float, fwdY: Float, perpX: Float, perpY: Float,
        r: Float, outerColor: Color, innerColor: Color, distFactor: Float, sizeFactor: Float
    ) {
        val earDist = r * distFactor
        val earSize = r * sizeFactor
        for (side in floatArrayOf(-1f, 1f)) {
            val bx = cx - fwdX * r * 0.22f + perpX * earDist * side
            val by = cy - fwdY * r * 0.22f + perpY * earDist * side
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

    private fun drawEyes(
        scope: DrawScope, cx: Float, cy: Float, fwdX: Float, fwdY: Float, perpX: Float, perpY: Float,
        r: Float, eyeCol: Color, pupilCol: Color,
        fwdRatio: Float, sideRatio: Float, eyeRRatio: Float, pupilRRatio: Float, alpha: Float
    ) {
        val eyeR = r * eyeRRatio
        val pupilR = eyeR * pupilRRatio
        for (side in floatArrayOf(-1f, 1f)) {
            val ex = cx + fwdX * r * fwdRatio + perpX * r * sideRatio * side
            val ey = cy + fwdY * r * fwdRatio + perpY * r * sideRatio * side
            scope.drawCircle(eyeCol.copy(alpha = alpha), eyeR, Offset(ex, ey))
            scope.drawCircle(pupilCol.copy(alpha = alpha), pupilR, Offset(ex + fwdX * eyeR * 0.16f, ey + fwdY * eyeR * 0.16f))
            scope.drawCircle(Color.White.copy(alpha = 0.88f * alpha), pupilR * 0.34f, Offset(ex + fwdX * eyeR * 0.1f - perpX * pupilR * 0.2f, ey + fwdY * eyeR * 0.1f - perpY * pupilR * 0.2f))
        }
    }
}
