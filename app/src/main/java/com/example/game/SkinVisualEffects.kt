package com.example.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.data.GraphicsQuality
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Purely cosmetic, lightweight, movement-following visual effect styles.
 * Guarantees zero gameplay advantages (no speed, radius, or hitbox changes)
 * and zero per-frame allocations inside the hot Canvas draw loop.
 */
enum class SkinEffectType {
    EMERALD_SHIMMER,
    RAINBOW_RIBBON,
    CANDY_SPARKLES,
    HEART_FLOATS,
    FIRE_EMBERS,
    DRAGON_FLAME,
    SOLAR_FLARE,
    PHOENIX_FEATHERS,
    ICE_SNOWFLAKES,
    CRYSTAL_SHARDS,
    FROST_MIST,
    ELECTRIC_SPARKS,
    CYBER_PIXELS,
    MATRIX_DROPS,
    NEON_STREAKS,
    SYNTHWAVE_PULSES,
    TOXIC_DROPLETS,
    ZOMBIE_SPORES,
    SWAMP_BUBBLES,
    GOLD_SPARKLES,
    ROYAL_SHIMMER,
    SAND_SWIRL,
    COSMIC_STARS,
    NEBULA_DUST,
    AURORA_WAVE,
    SHADOW_WISPS,
    BLOOD_EMBERS,
    PETAL_BLOSSOMS,
    FUR_FLUFF,
    PAW_GLINTS,
    WATER_BUBBLES,
    SHURIKEN_GLINTS,
    ARMOR_GLINTS,
    DIAMOND_GLINTS,
    EMERALD_LEAVES,
    TURQUOISE_RIPPLES,
    FEATHER_FLOATS,
    MILK_BUBBLES,
    STEAM_PUFFS,
    CONFETTI_BEADS
}

data class SkinEffectConfig(
    val type: SkinEffectType,
    val primaryColor: Int,
    val secondaryColor: Int,
    val labelFa: String,
    val intensity: Float,
    val seed: Int
)

object SkinVisualEffects {

    private val TWO_PI = (PI * 2.0).toFloat()

    // Explicit, unique cosmetic visual effect for EVERY SINGLE ONE of the 66 skins.
    private val configsById: Map<String, SkinEffectConfig> = mapOf(
        // === 4 FREE STARTER SKINS ===
        "persian_emerald" to cfg(SkinEffectType.EMERALD_SHIMMER, 0xFF00F5A0, 0xFF22D3EE, "درخشش زمردی", 0.95f, 101),
        "rainbow_classic" to cfg(SkinEffectType.RAINBOW_RIBBON, 0xFFFF2D55, 0xFFFFCC00, "ردپای رنگین‌کمان", 1.0f, 102),
        "red_white_candy" to cfg(SkinEffectType.CANDY_SPARKLES, 0xFFFF4D6D, 0xFFFFFFFF, "جرقه آب‌نباتی", 0.90f, 103),
        "romantic_pink" to cfg(SkinEffectType.HEART_FLOATS, 0xFFFF3E8E, 0xFFFFD1E6, "قلب‌های شناور", 1.0f, 104),

        // === 6 COMMON SKINS ===
        "tiger_orange" to cfg(SkinEffectType.PAW_GLINTS, 0xFFFF8C1A, 0xFFFFE066, "ردپای نارنجی ببر", 0.85f, 201),
        "panda_cute" to cfg(SkinEffectType.EMERALD_LEAVES, 0xFF86EFAC, 0xFFF8FAFC, "برگ‌های بامبو", 0.90f, 202),
        "turquoise_nishapur" to cfg(SkinEffectType.TURQUOISE_RIPPLES, 0xFF1CCAD8, 0xFFA5F3FC, "موج فیروزه", 0.88f, 203),
        "sapphire_solid" to cfg(SkinEffectType.WATER_BUBBLES, 0xFF3B82F6, 0xFFBFDBFE, "حباب‌های لاجوردی", 0.86f, 204),
        "saffron_solid" to cfg(SkinEffectType.PETAL_BLOSSOMS, 0xFFFFB703, 0xFFFDE68A, "گلبرگ زعفران", 0.88f, 205),
        "desert_sand" to cfg(SkinEffectType.SAND_SWIRL, 0xFFFDE68A, 0xFFD97706, "گردباد شن طلایی", 0.90f, 206),

        // === 8 RARE SKINS ===
        "neon_green" to cfg(SkinEffectType.NEON_STREAKS, 0xFF22FF55, 0xFFA7F3D0, "خطوط نئون سبز", 1.0f, 301),
        "shadow_void" to cfg(SkinEffectType.SHADOW_WISPS, 0xFFEF4444, 0xFF27272A, "مه تاریک سایه", 1.0f, 302),
        "toxic_venom" to cfg(SkinEffectType.TOXIC_DROPLETS, 0xFF94FF1A, 0xFF4D7C0F, "قطرات سمی", 1.0f, 303),
        "mint_breeze" to cfg(SkinEffectType.EMERALD_LEAVES, 0xFF34D399, 0xFFA7F3D0, "نسیم نعنایی", 0.92f, 304),
        "coral_viper" to cfg(SkinEffectType.FIRE_EMBERS, 0xFFFF595E, 0xFFFFCA3A, "شراره مرجانی", 0.94f, 305),
        "sunset_mirage" to cfg(SkinEffectType.PETAL_BLOSSOMS, 0xFFFF6A88, 0xFF9B6BFF, "غبار غروب", 0.95f, 306),
        "diamond_mint" to cfg(SkinEffectType.DIAMOND_GLINTS, 0xFFD9FFF5, 0xFF34D399, "تلالو الماس نعنایی", 0.98f, 307),
        "jade_lotus" to cfg(SkinEffectType.TURQUOISE_RIPPLES, 0xFF2DD4BF, 0xFF99F6E4, "موج نیلوفر یشمی", 0.94f, 308),

        // === 9 EPIC SKINS ===
        "cosmic_galaxy" to cfg(SkinEffectType.COSMIC_STARS, 0xFFA855F7, 0xFF67E8F9, "ستاره‌های کهکشان", 1.05f, 401),
        "fire_inferno" to cfg(SkinEffectType.FIRE_EMBERS, 0xFFFF8C00, 0xFFFFF59D, "اخگرهای آتشین", 1.08f, 402),
        "ice_crystal" to cfg(SkinEffectType.ICE_SNOWFLAKES, 0xFFE0F7FF, 0xFF38BDF8, "دانه‌های برف", 1.05f, 403),
        "cyber_mecha" to cfg(SkinEffectType.CYBER_PIXELS, 0xFF00F0FF, 0xFFFF2A85, "پیکسل‌های سایبری", 1.04f, 404),
        "electric_storm" to cfg(SkinEffectType.ELECTRIC_SPARKS, 0xFF60A5FA, 0xFFFFFFFF, "جرقه‌های الکتریکی", 1.08f, 405),
        "neon_cyber" to cfg(SkinEffectType.NEON_STREAKS, 0xFFFF2A85, 0xFF00F0FF, "خطوط لیزر نئون", 1.06f, 406),
        "lava_core" to cfg(SkinEffectType.DRAGON_FLAME, 0xFFFF5722, 0xFFFFE66D, "شراره گدازه", 1.06f, 407),
        "matrix_code" to cfg(SkinEffectType.MATRIX_DROPS, 0xFF4ADE80, 0xFF15803D, "بارش کد سبز", 1.04f, 408),
        "blood_moon" to cfg(SkinEffectType.BLOOD_EMBERS, 0xFFEF4444, 0xFFFCA5A5, "هاله ماه خونین", 1.05f, 409),

        // === 5 LEGENDARY SKINS ===
        "golden_royal" to cfg(SkinEffectType.GOLD_SPARKLES, 0xFFFFC845, 0xFFFFFBEB, "درخشش طلای سلطنتی", 1.12f, 501),
        "crystal_prism" to cfg(SkinEffectType.CRYSTAL_SHARDS, 0xFFFFFFFF, 0xFFFBCFE8, "منشور کریستالی", 1.10f, 502),
        "solar_flare" to cfg(SkinEffectType.SOLAR_FLARE, 0xFFFDE047, 0xFFFB923C, "فوران خورشیدی", 1.14f, 503),
        "dragon_jade" to cfg(SkinEffectType.ROYAL_SHIMMER, 0xFF10B981, 0xFFFBBF24, "تلالو اژدهای یشم", 1.12f, 504),
        "marstan_aurora" to cfg(SkinEffectType.AURORA_WAVE, 0xFF00F5A0, 0xFF9B6BFF, "موج شفق افسانه‌ای", 1.15f, 505),

        // === 15 IMAGE 1 REFERENCE SKINS ===
        "white_cat_snake" to cfg(SkinEffectType.FUR_FLUFF, 0xFFFFFFFF, 0xFFFFB7C5, "پرزهای نرم برفی", 0.90f, 601),
        "golden_lion_snake" to cfg(SkinEffectType.GOLD_SPARKLES, 0xFFF0BE59, 0xFFFFE58F, "درخشش یال طلایی", 1.10f, 602),
        "tiger_beast_snake" to cfg(SkinEffectType.FIRE_EMBERS, 0xFFF9942D, 0xFFFFD166, "شراره جنگل", 0.96f, 603),
        "cute_dog_snake" to cfg(SkinEffectType.PAW_GLINTS, 0xFFF3B36C, 0xFFFFE9CF, "ردپای دوست‌داشتنی", 0.88f, 604),
        "black_ninja_snake" to cfg(SkinEffectType.SHURIKEN_GLINTS, 0xFFE2E8F0, 0xFFEAB308, "برق شوریکن", 1.05f, 605),
        "blue_warrior_snake" to cfg(SkinEffectType.ARMOR_GLINTS, 0xFF38BDF8, 0xFFD99B38, "درخشش زره", 0.96f, 606),
        "zombie_snake" to cfg(SkinEffectType.ZOMBIE_SPORES, 0xFF7FA697, 0xFFEF4444, "هاگ‌های زامبی", 0.98f, 607),
        "ice_crystal_snake" to cfg(SkinEffectType.CRYSTAL_SHARDS, 0xFFC7D2FE, 0xFF93C5FD, "خرده‌کریستال یخی", 1.12f, 608),
        "fire_dragon_snake" to cfg(SkinEffectType.DRAGON_FLAME, 0xFFFF3B1F, 0xFFFDE047, "نفس اژدها", 1.16f, 609),
        "pink_cat_snake" to cfg(SkinEffectType.HEART_FLOATS, 0xFFF472B6, 0xFFFCE7F3, "قلب‌های صورتی", 0.92f, 610),
        "robotic_snake" to cfg(SkinEffectType.ELECTRIC_SPARKS, 0xFF00F0FF, 0xFF94A3B8, "جرقه‌های رباتیک", 1.04f, 611),
        "green_crocodile_snake" to cfg(SkinEffectType.SWAMP_BUBBLES, 0xFF84CC16, 0xFF4F7A38, "حباب‌های مرداب", 0.98f, 612),
        "rainbow_beads_snake" to cfg(SkinEffectType.CONFETTI_BEADS, 0xFFFFD600, 0xFF00E5FF, "پولک‌های رنگارنگ", 1.0f, 613),
        "cow_snake" to cfg(SkinEffectType.MILK_BUBBLES, 0xFFF8FAFC, 0xFF94A3B8, "حباب‌های شیری", 0.86f, 614),
        "ice_creature_snake" to cfg(SkinEffectType.FROST_MIST, 0xFFD8E9F0, 0xFF93C5FD, "مه یخ‌زده", 1.04f, 615),

        // === 19 IMAGE 2 REFERENCE SKINS ===
        "cosmic_axolotl_snake" to cfg(SkinEffectType.NEBULA_DUST, 0xFFEC4899, 0xFF22D3EE, "غبار سحابی کیهانی", 1.14f, 701),
        "emerald_heart_worm" to cfg(SkinEffectType.HEART_FLOATS, 0xFF00F5A0, 0xFFEF4444, "قلب‌های زمردی", 0.92f, 702),
        "shadow_googly_worm" to cfg(SkinEffectType.SHADOW_WISPS, 0xFFA1A1AA, 0xFFFEF08A, "ذرات سایه‌شب", 0.88f, 703),
        "cyan_angry_worm" to cfg(SkinEffectType.ELECTRIC_SPARKS, 0xFF38BDF8, 0xFFEF4444, "جرقه خشم آبی", 0.92f, 704),
        "lime_bigeye_worm" to cfg(SkinEffectType.TOXIC_DROPLETS, 0xFFA3E635, 0xFFBEF264, "قطره‌های لیمویی", 0.90f, 705),
        "flame_black_cat_snake" to cfg(SkinEffectType.DRAGON_FLAME, 0xFFFB923C, 0xFF38BDF8, "شعله کبود گربه", 1.06f, 706),
        "cyber_masked_cat_snake" to cfg(SkinEffectType.CYBER_PIXELS, 0xFFF472B6, 0xFF2DD4BF, "پیکسل نئون گربه", 1.0f, 707),
        "takoyaki_octopus_snake" to cfg(SkinEffectType.STEAM_PUFFS, 0xFFFEF3C7, 0xFFFB923C, "بخار داغ", 0.96f, 708),
        "storm_husky_snake" to cfg(SkinEffectType.ICE_SNOWFLAKES, 0xFF7DD3FC, 0xFFE2E8F0, "بوران طوفان", 1.04f, 709),
        "kitsune_white_fox_snake" to cfg(SkinEffectType.PETAL_BLOSSOMS, 0xFFFBCFE8, 0xFF67E8F9, "گلبرگ‌های کیتسونه", 1.12f, 710),
        "royal_red_mouse_snake" to cfg(SkinEffectType.ROYAL_SHIMMER, 0xFFDC2626, 0xFFFBBF24, "نور فانوس سلطنتی", 1.06f, 711),
        "warrior_boar_snake" to cfg(SkinEffectType.ARMOR_GLINTS, 0xFFF59E0B, 0xFFC81E1E, "شراره سپر جنگجو", 0.98f, 712),
        "pixel_blue_cobra_snake" to cfg(SkinEffectType.CYBER_PIXELS, 0xFF38BDF8, 0xFF1D4ED8, "پیکسل کبرای آبی", 1.0f, 713),
        "neon_lightbeam_snake" to cfg(SkinEffectType.NEON_STREAKS, 0xFF00F0FF, 0xFFE0F7FA, "پرتو نورانی", 1.14f, 714),
        "synthwave_car_snake" to cfg(SkinEffectType.SYNTHWAVE_PULSES, 0xFFFF2A85, 0xFFA855F7, "موج سرعت سینت‌ویو", 1.14f, 715),
        "fluffy_panda_snake" to cfg(SkinEffectType.FUR_FLUFF, 0xFFE2E8F0, 0xFF334155, "پرزهای پاندا", 0.92f, 716),
        "solar_phoenix_snake" to cfg(SkinEffectType.PHOENIX_FEATHERS, 0xFFF97316, 0xFFFACC15, "پرهای شعله‌ور ققنوس", 1.12f, 717),
        "tropical_macaw_snake" to cfg(SkinEffectType.FEATHER_FLOATS, 0xFF22C55E, 0xFFEF4444, "پرهای رنگی آمازون", 1.08f, 718),
        "fluffy_bunny_snake" to cfg(SkinEffectType.CANDY_SPARKLES, 0xFFFCE7F3, 0xFFFFFFFF, "درخشش پشمالو", 0.90f, 719)
    )

    private fun cfg(
        type: SkinEffectType,
        primaryColor: Long,
        secondaryColor: Long,
        labelFa: String,
        intensity: Float,
        seed: Int
    ): SkinEffectConfig = SkinEffectConfig(
        type = type,
        primaryColor = primaryColor.toInt(),
        secondaryColor = secondaryColor.toInt(),
        labelFa = labelFa,
        intensity = intensity,
        seed = seed
    )

    fun allConfiguredIds(): Set<String> = configsById.keys

    fun effectConfigFor(skin: SnakeSkin): SkinEffectConfig {
        configsById[skin.id]?.let { return it }
        return SkinEffectConfig(
            type = SkinEffectType.EMERALD_SHIMMER,
            primaryColor = skin.glowColor,
            secondaryColor = skin.secondaryColor,
            labelFa = "درخشش اختصاصی",
            intensity = 0.9f,
            seed = skin.id.hashCode()
        )
    }

    /**
     * Draws lightweight, movement-following cosmetic trail particles around a live snake.
     * Uses deterministic time/segment phases so particles smoothly trail behind in world space
     * with ZERO allocations and ZERO gameplay effects.
     */
    fun drawSnakeEffect(
        scope: DrawScope,
        snake: Snake,
        timeSec: Float,
        camX: Float,
        camY: Float,
        zoom: Float,
        cx: Float,
        cy: Float,
        worldHalfW: Float,
        worldHalfH: Float,
        quality: GraphicsQuality,
        stealthAlpha: Float
    ) {
        val count = snake.segCount
        if (count < 2 || stealthAlpha < 0.08f) return
        if (quality == GraphicsQuality.LOW && !snake.isPlayer) return

        val config = effectConfigFor(snake.skin)
        val baseR = snake.radius * zoom
        val particleBudget = when (quality) {
            GraphicsQuality.LOW -> 5
            GraphicsQuality.MEDIUM -> 9
            GraphicsQuality.HIGH -> if (snake.isPlayer) 16 else 11
        }
        val stride = (count / particleBudget).coerceAtLeast(1)
        val seedPhase = (config.seed and 0xFF) * 0.137f
        val primary = Color(config.primaryColor)
        val secondary = Color(config.secondaryColor)
        val sizeScale = (zoom * config.intensity).coerceIn(0.48f, 1.32f)

        var idx = 1
        var pNum = 0
        while (idx < count && pNum < particleBudget) {
            val wx = snake.segX[idx]
            val wy = snake.segY[idx]
            if (abs(wx - camX) <= worldHalfW + 85f && abs(wy - camY) <= worldHalfH + 85f) {
                val prevIdx = (idx - 1).coerceAtLeast(0)
                val segAng = atan2(snake.segY[prevIdx] - wy, snake.segX[prevIdx] - wx)
                val sx = (wx - camX) * zoom + cx
                val sy = (wy - camY) * zoom + cy

                val cycle = ((timeSec * 1.15f + pNum * 0.37f + seedPhase) % 1f + 1f) % 1f
                val side = if ((pNum + config.seed) % 2 == 0) 1f else -1f
                val perpX = -sin(segAng) * side
                val perpY = cos(segAng) * side
                val backX = -cos(segAng)
                val backY = -sin(segAng)
                val spread = baseR * (0.65f + cycle * 1.18f)
                val wobble = sin(timeSec * 4.2f + pNum * 1.9f + seedPhase) * baseR * 0.32f

                val px = sx + perpX * spread + backX * (cycle * baseR * 0.9f) + perpY * wobble * 0.35f
                val py = sy + perpY * spread + backY * (cycle * baseR * 0.9f) - perpX * wobble * 0.35f
                val fade = (sin(cycle * PI.toFloat()).coerceIn(0f, 1f)) * stealthAlpha * 0.88f

                if (fade > 0.06f) {
                    val col = if (pNum % 2 == 0) primary else secondary
                    drawParticleGlyph(
                        scope = scope,
                        type = config.type,
                        x = px,
                        y = py,
                        r = (4.2f + (pNum % 3) * 1.25f) * sizeScale * (0.65f + 0.55f * (1f - cycle)),
                        angle = segAng + timeSec * 2.1f + pNum,
                        color = col,
                        altColor = if (pNum % 2 == 0) secondary else primary,
                        alpha = fade,
                        cycle = cycle,
                        strokeScale = zoom.coerceIn(0.6f, 1.3f)
                    )
                }
            }
            idx += stride
            pNum++
        }
    }

    /**
     * Draws the exact same unique cosmetic effect around a Skin Selection preview snake
     * so locked and unlocked skins visibly showcase their signature trail before purchase.
     */
    fun drawPreviewEffect(
        scope: DrawScope,
        skin: SnakeSkin,
        timeSec: Float,
        isLargeHero: Boolean,
        startX: Float,
        span: Float,
        cy: Float,
        amp: Float,
        baseR: Float
    ) {
        val config = effectConfigFor(skin)
        val count = if (isLargeHero) 15 else 6
        val seedPhase = (config.seed and 0xFF) * 0.137f
        val primary = Color(config.primaryColor)
        val secondary = Color(config.secondaryColor)
        val sizeScale = (if (isLargeHero) 1.05f else 0.56f) * config.intensity

        for (pNum in 0 until count) {
            val t = (pNum + 0.5f) / count.toFloat()
            val x = startX - t * span
            val y = cy + sin((t * 4.4f - timeSec * 3.2f).toDouble()).toFloat() * amp
            val tNext = (t - 0.04f).coerceAtLeast(0f)
            val xNext = startX - tNext * span
            val yNext = cy + sin((tNext * 4.4f - timeSec * 3.2f).toDouble()).toFloat() * amp
            val segAng = atan2(yNext - y, xNext - x)

            val cycle = ((timeSec * 1.1f + pNum * 0.31f + seedPhase) % 1f + 1f) % 1f
            val side = if ((pNum + config.seed) % 2 == 0) 1f else -1f
            val perpX = -sin(segAng) * side
            val perpY = cos(segAng) * side
            val spread = baseR * (0.72f + cycle * (if (isLargeHero) 1.35f else 1.0f))
            val driftY = if (config.type == SkinEffectType.FIRE_EMBERS || config.type == SkinEffectType.HEART_FLOATS || config.type == SkinEffectType.STEAM_PUFFS) {
                -cycle * baseR * 0.85f
            } else {
                0f
            }
            val px = x + perpX * spread - cos(segAng) * cycle * baseR * 0.45f
            val py = y + perpY * spread + driftY
            val fade = sin(cycle * PI.toFloat()).coerceIn(0f, 1f) * (if (isLargeHero) 0.94f else 0.78f)
            if (fade <= 0.06f) continue

            val col = if (pNum % 2 == 0) primary else secondary
            drawParticleGlyph(
                scope = scope,
                type = config.type,
                x = px,
                y = py,
                r = (4.8f + (pNum % 3) * 1.2f) * sizeScale * (0.72f + 0.45f * (1f - cycle)),
                angle = segAng + timeSec * 2.2f + pNum,
                color = col,
                altColor = if (pNum % 2 == 0) secondary else primary,
                alpha = fade,
                cycle = cycle,
                strokeScale = if (isLargeHero) 1.1f else 0.65f
            )
        }
    }

    private fun drawParticleGlyph(
        scope: DrawScope,
        type: SkinEffectType,
        x: Float,
        y: Float,
        r: Float,
        angle: Float,
        color: Color,
        altColor: Color,
        alpha: Float,
        cycle: Float,
        strokeScale: Float
    ) {
        val c = color.copy(alpha = alpha)
        val a2 = altColor.copy(alpha = alpha * 0.9f)
        val thinStroke = (1.3f * strokeScale).coerceAtLeast(0.8f)

        when (type) {
            SkinEffectType.EMERALD_SHIMMER, SkinEffectType.CANDY_SPARKLES,
            SkinEffectType.GOLD_SPARKLES, SkinEffectType.ROYAL_SHIMMER,
            SkinEffectType.COSMIC_STARS, SkinEffectType.DIAMOND_GLINTS -> {
                // Crisp 4-point star glint + subtle core glow
                scope.drawCircle(color.copy(alpha = alpha * 0.25f), r * 1.35f, Offset(x, y))
                scope.drawLine(c, Offset(x - r, y), Offset(x + r, y), strokeWidth = thinStroke, cap = StrokeCap.Round)
                scope.drawLine(c, Offset(x, y - r), Offset(x, y + r), strokeWidth = thinStroke, cap = StrokeCap.Round)
                scope.drawCircle(Color.White.copy(alpha = alpha), r * 0.26f, Offset(x, y))
            }

            SkinEffectType.RAINBOW_RIBBON -> {
                val hue = ((cycle * 360f) + abs(angle) * 40f) % 360f
                val rc = Color.hsv(hue, 0.9f, 1f).copy(alpha = alpha)
                scope.drawCircle(rc.copy(alpha = alpha * 0.30f), r * 1.45f, Offset(x, y))
                scope.drawCircle(rc, r * 0.72f, Offset(x, y))
            }

            SkinEffectType.AURORA_WAVE -> {
                val len = r * 2.2f
                val dx = cos(angle) * len
                val dy = sin(angle) * len
                scope.drawLine(c.copy(alpha = alpha * 0.65f), Offset(x - dx, y - dy), Offset(x + dx, y + dy), strokeWidth = r * 0.78f, cap = StrokeCap.Round)
                scope.drawLine(a2.copy(alpha = alpha * 0.55f), Offset(x - dx * 0.6f, y - dy * 0.6f), Offset(x + dx * 0.6f, y + dy * 0.6f), strokeWidth = r * 0.36f, cap = StrokeCap.Round)
            }

            SkinEffectType.HEART_FLOATS -> {
                // Lightweight two-lobe heart silhouette using zero Path allocations
                val lobeR = r * 0.44f
                scope.drawCircle(c, lobeR, Offset(x - lobeR * 0.72f, y - lobeR * 0.35f))
                scope.drawCircle(c, lobeR, Offset(x + lobeR * 0.72f, y - lobeR * 0.35f))
                scope.drawCircle(c, lobeR * 0.85f, Offset(x, y + lobeR * 0.28f))
                scope.drawCircle(Color.White.copy(alpha = alpha * 0.65f), lobeR * 0.28f, Offset(x - lobeR * 0.8f, y - lobeR * 0.55f))
            }

            SkinEffectType.FIRE_EMBERS, SkinEffectType.DRAGON_FLAME,
            SkinEffectType.SOLAR_FLARE, SkinEffectType.BLOOD_EMBERS -> {
                val dx = cos(angle) * r * 1.1f
                val dy = sin(angle) * r * 1.1f
                scope.drawCircle(c.copy(alpha = alpha * 0.34f), r * 1.45f, Offset(x, y))
                scope.drawLine(c, Offset(x - dx, y - dy), Offset(x + dx * 0.5f, y + dy * 0.5f), strokeWidth = r * 0.72f, cap = StrokeCap.Round)
                scope.drawCircle(a2, r * 0.36f, Offset(x, y))
            }

            SkinEffectType.PHOENIX_FEATHERS, SkinEffectType.FEATHER_FLOATS -> {
                val dx = cos(angle) * r * 1.4f
                val dy = sin(angle) * r * 1.4f
                scope.drawLine(c, Offset(x - dx, y - dy), Offset(x + dx, y + dy), strokeWidth = r * 0.58f, cap = StrokeCap.Round)
                scope.drawLine(a2, Offset(x - dx * 0.7f, y - dy * 0.7f), Offset(x + dx * 0.9f, y + dy * 0.9f), strokeWidth = thinStroke * 0.85f, cap = StrokeCap.Round)
            }

            SkinEffectType.ICE_SNOWFLAKES -> {
                val d = r * 0.72f
                scope.drawLine(c, Offset(x - r, y), Offset(x + r, y), strokeWidth = thinStroke, cap = StrokeCap.Round)
                scope.drawLine(c, Offset(x, y - r), Offset(x, y + r), strokeWidth = thinStroke, cap = StrokeCap.Round)
                scope.drawLine(a2, Offset(x - d, y - d), Offset(x + d, y + d), strokeWidth = thinStroke * 0.85f, cap = StrokeCap.Round)
                scope.drawLine(a2, Offset(x - d, y + d), Offset(x + d, y - d), strokeWidth = thinStroke * 0.85f, cap = StrokeCap.Round)
            }

            SkinEffectType.CRYSTAL_SHARDS -> {
                val dx = cos(angle) * r * 1.25f
                val dy = sin(angle) * r * 1.25f
                val px = -sin(angle) * r * 0.45f
                val py = cos(angle) * r * 0.45f
                scope.drawLine(c, Offset(x - dx, y - dy), Offset(x + dx, y + dy), strokeWidth = r * 0.65f, cap = StrokeCap.Butt)
                scope.drawLine(a2, Offset(x - px, y - py), Offset(x + px, y + py), strokeWidth = thinStroke, cap = StrokeCap.Round)
            }

            SkinEffectType.FROST_MIST, SkinEffectType.SHADOW_WISPS,
            SkinEffectType.NEBULA_DUST, SkinEffectType.STEAM_PUFFS -> {
                scope.drawCircle(c.copy(alpha = alpha * 0.28f), r * 1.65f, Offset(x, y))
                scope.drawCircle(a2.copy(alpha = alpha * 0.36f), r * 0.88f, Offset(x + r * 0.25f, y - r * 0.2f))
            }

            SkinEffectType.ELECTRIC_SPARKS -> {
                val dx = cos(angle) * r * 1.1f
                val dy = sin(angle) * r * 1.1f
                val midX = x - sin(angle) * r * 0.52f
                val midY = y + cos(angle) * r * 0.52f
                scope.drawLine(c, Offset(x - dx, y - dy), Offset(midX, midY), strokeWidth = thinStroke * 1.15f, cap = StrokeCap.Round)
                scope.drawLine(a2, Offset(midX, midY), Offset(x + dx, y + dy), strokeWidth = thinStroke * 1.05f, cap = StrokeCap.Round)
            }

            SkinEffectType.CYBER_PIXELS -> {
                val side = r * 1.1f
                scope.drawRect(c, topLeft = Offset(x - side * 0.5f, y - side * 0.5f), size = Size(side, side))
                scope.drawRect(a2, topLeft = Offset(x + side * 0.15f, y - side * 0.65f), size = Size(side * 0.45f, side * 0.45f))
            }

            SkinEffectType.MATRIX_DROPS -> {
                val h = r * 2.1f
                scope.drawLine(c, Offset(x, y - h * 0.5f), Offset(x, y + h * 0.5f), strokeWidth = (r * 0.38f).coerceAtLeast(1.2f), cap = StrokeCap.Round)
                scope.drawCircle(Color.White.copy(alpha = alpha * 0.85f), r * 0.24f, Offset(x, y + h * 0.45f))
            }

            SkinEffectType.NEON_STREAKS, SkinEffectType.SYNTHWAVE_PULSES -> {
                val dx = cos(angle) * r * 1.85f
                val dy = sin(angle) * r * 1.85f
                scope.drawLine(c.copy(alpha = alpha * 0.38f), Offset(x - dx, y - dy), Offset(x + dx, y + dy), strokeWidth = r * 0.9f, cap = StrokeCap.Round)
                scope.drawLine(a2, Offset(x - dx * 0.75f, y - dy * 0.75f), Offset(x + dx * 0.75f, y + dy * 0.75f), strokeWidth = thinStroke, cap = StrokeCap.Round)
            }

            SkinEffectType.TOXIC_DROPLETS, SkinEffectType.ZOMBIE_SPORES -> {
                scope.drawCircle(c.copy(alpha = alpha * 0.32f), r * 1.15f, Offset(x, y))
                scope.drawCircle(c, r * 0.62f, Offset(x, y))
                scope.drawCircle(a2, r * 0.26f, Offset(x + r * 0.68f, y + r * 0.4f))
            }

            SkinEffectType.SWAMP_BUBBLES, SkinEffectType.WATER_BUBBLES,
            SkinEffectType.MILK_BUBBLES, SkinEffectType.TURQUOISE_RIPPLES -> {
                scope.drawCircle(c.copy(alpha = alpha * 0.18f), r * 0.92f, Offset(x, y))
                scope.drawCircle(c, r * 0.88f, Offset(x, y), style = Stroke(width = thinStroke))
                scope.drawCircle(Color.White.copy(alpha = alpha * 0.78f), r * 0.22f, Offset(x - r * 0.30f, y - r * 0.30f))
            }

            SkinEffectType.PETAL_BLOSSOMS, SkinEffectType.EMERALD_LEAVES -> {
                val dx = cos(angle) * r * 0.95f
                val dy = sin(angle) * r * 0.95f
                scope.drawCircle(c, r * 0.56f, Offset(x - dx * 0.28f, y - dy * 0.28f))
                scope.drawCircle(a2, r * 0.44f, Offset(x + dx * 0.38f, y + dy * 0.38f))
            }

            SkinEffectType.SAND_SWIRL -> {
                scope.drawCircle(c.copy(alpha = alpha * 0.55f), r * 0.58f, Offset(x, y))
                scope.drawCircle(a2.copy(alpha = alpha * 0.65f), r * 0.32f, Offset(x + r * 0.7f, y - r * 0.3f))
            }

            SkinEffectType.FUR_FLUFF -> {
                scope.drawCircle(c.copy(alpha = alpha * 0.52f), r * 0.78f, Offset(x, y))
                scope.drawCircle(a2.copy(alpha = alpha * 0.42f), r * 0.50f, Offset(x + r * 0.36f, y - r * 0.34f))
            }

            SkinEffectType.PAW_GLINTS -> {
                // Cute mini paw print (central pad + 3 toes)
                scope.drawCircle(c, r * 0.42f, Offset(x, y + r * 0.22f))
                scope.drawCircle(a2, r * 0.20f, Offset(x - r * 0.40f, y - r * 0.28f))
                scope.drawCircle(a2, r * 0.20f, Offset(x, y - r * 0.45f))
                scope.drawCircle(a2, r * 0.20f, Offset(x + r * 0.40f, y - r * 0.28f))
            }

            SkinEffectType.SHURIKEN_GLINTS -> {
                val dx = cos(angle) * r * 1.15f
                val dy = sin(angle) * r * 1.15f
                val px = -sin(angle) * r * 1.15f
                val py = cos(angle) * r * 1.15f
                scope.drawLine(c, Offset(x - dx, y - dy), Offset(x + dx, y + dy), strokeWidth = thinStroke * 1.25f, cap = StrokeCap.Round)
                scope.drawLine(c, Offset(x - px, y - py), Offset(x + px, y + py), strokeWidth = thinStroke * 1.25f, cap = StrokeCap.Round)
                scope.drawCircle(a2, r * 0.26f, Offset(x, y))
            }

            SkinEffectType.ARMOR_GLINTS -> {
                val d = r * 0.85f
                scope.drawLine(c, Offset(x - d, y - d * 0.4f), Offset(x, y + d * 0.8f), strokeWidth = thinStroke * 1.2f, cap = StrokeCap.Round)
                scope.drawLine(a2, Offset(x, y + d * 0.8f), Offset(x + d, y - d * 0.4f), strokeWidth = thinStroke * 1.2f, cap = StrokeCap.Round)
            }

            SkinEffectType.CONFETTI_BEADS -> {
                val hue = ((cycle * 300f) + x * 0.5f) % 360f
                val bc = Color.hsv(hue, 0.88f, 1f).copy(alpha = alpha)
                scope.drawCircle(bc, r * 0.62f, Offset(x, y))
                scope.drawCircle(Color.White.copy(alpha = alpha * 0.72f), r * 0.22f, Offset(x - r * 0.18f, y - r * 0.18f))
            }
        }
    }
}
