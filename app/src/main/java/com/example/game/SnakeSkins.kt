package com.example.game

import android.graphics.Color
import com.example.data.SkinAbility
import com.example.data.SkinRarity
import kotlin.math.abs

enum class HeadAccessory {
    NONE,
    CROWN,
    PANDA_EARS,
    TIGER_EARS,
    WHITE_CAT,
    GOLDEN_LION,
    TIGER_BEAST,
    CUTE_DOG,
    BLACK_NINJA,
    BLUE_WARRIOR,
    ZOMBIE_HEAD,
    ICE_CRYSTAL_HEAD,
    FIRE_DRAGON_HEAD,
    PINK_CAT,
    ROBOT_HEAD,
    CROCODILE_HEAD,
    RAINBOW_HEAD,
    COW_HEAD,
    ICE_CREATURE_HEAD,
    // 19 new reference skins (Image 2)
    COSMIC_AXOLOTL,
    HEART_EYES_WORM,
    GOOGLY_EYES_WORM,
    ANGRY_EYES_WORM,
    BIG_EYES_WORM,
    FLAME_BLACK_CAT,
    CYBER_MASKED_CAT,
    TAKOYAKI_OCTOPUS,
    STORM_HUSKY,
    KITSUNE_FOX,
    ROYAL_RED_MOUSE,
    WARRIOR_BOAR,
    PIXEL_COBRA,
    NEON_LIGHTBEAM,
    SYNTHWAVE_CAR,
    FLUFFY_PANDA,
    SOLAR_PHOENIX,
    TROPICAL_MACAW,
    FLUFFY_BUNNY
}

enum class SkinPattern {
    SOLID,
    RINGED,
    CANDY_STRIPE,
    GRADIENT,
    RAINBOW,
    DIAMOND,
    NEON_PULSE,
    STRIPE,
    GALAXY,
    COSMIC_STARS,
    ICE_FACET,
    TOXIC_SPOTS,
    HEART_SPOTS,
    CYBER_CIRCUIT,
    ELECTRIC_BOLT,
    MATRIX,
    FIRE,
    FUR_TUFT,
    NINJA_SHURIKEN,
    ARMOR_GOLD_RING,
    ZOMBIE_STITCH,
    HEX_CRYSTAL,
    DRAGON_SPIKES,
    ROBOT_SEGMENTS,
    CROC_SCUTES,
    RAINBOW_BEADS,
    COW_SPOTS,
    GHOST_MIST,
    // 19 new reference skin body textures (Image 2)
    COSMIC_AXOLOTL_AURA,
    GLOSSY_BEAD,
    DARK_FLAME_PLUME,
    CYBER_ARMOR_PINK,
    TAKOYAKI_SKEWER,
    LIGHTNING_FUR,
    KITSUNE_SWIRLS,
    IMPERIAL_LANTERN_SCALES,
    FRETWORK_ARMOR,
    PIXEL_DIAMOND_GRID,
    NEON_ENERGY_BEAM,
    SYNTHWAVE_RIBBON,
    FLUFFY_CLOUD_PUFF,
    PHOENIX_FLAMES,
    MACAW_FEATHERS
}

data class SnakeSkin(
    val id: String,
    val nameFa: String,
    val rarity: SkinRarity,
    val price: Int,
    val pattern: SkinPattern,
    val colors: IntArray,
    val glowColor: Int,
    val eyeColor: Int = Color.WHITE,
    val pupilColor: Int = 0xFF0A1024.toInt(),
    val outlineColor: Int = 0x55000000,
    val ability: SkinAbility = SkinAbility.NONE,
    val headAccessory: HeadAccessory = HeadAccessory.NONE,
    val isReferenceSkin: Boolean = false
) {
    fun segmentColor(index: Int, total: Int, timeSec: Float): Int {
        if (colors.isEmpty()) return 0xFF00E5A0.toInt()
        return when (pattern) {
            SkinPattern.SOLID -> colors[0]
            SkinPattern.RINGED -> colors[(index / 3) % colors.size]
            SkinPattern.CANDY_STRIPE -> colors[(index / 2) % colors.size]
            SkinPattern.STRIPE -> colors[(index % 2) % colors.size]
            SkinPattern.DIAMOND -> {
                val phase = (index + (timeSec * 3.2f).toInt()) % (colors.size * 2)
                val idx = if (phase < colors.size) phase else (colors.size * 2 - 1 - phase)
                colors[idx.coerceIn(0, colors.lastIndex)]
            }
            SkinPattern.GRADIENT -> {
                val t = if (total <= 1) 0f else (index.toFloat() / (total - 1).toFloat())
                samplePalette(colors, t)
            }
            SkinPattern.NEON_PULSE -> {
                val wave = ((index * 0.14f - timeSec * 1.5f) % 1f + 1f) % 1f
                samplePalette(colors, wave)
            }
            SkinPattern.RAINBOW -> {
                val wave = ((index * 0.068f - timeSec * 0.42f) % 1f + 1f) % 1f
                Color.HSVToColor(floatArrayOf(wave * 360f, 0.92f, 0.99f))
            }
            SkinPattern.GALAXY -> {
                val t = abs(kotlin.math.sin((index * 0.22f - timeSec * 0.85f).toDouble())).toFloat()
                samplePalette(colors, t)
            }
            SkinPattern.COSMIC_STARS -> {
                val t = abs(kotlin.math.sin((index * 0.16f - timeSec * 0.48f).toDouble())).toFloat()
                samplePalette(colors, t)
            }
            SkinPattern.ICE_FACET -> {
                val facet = ((index * 0.37f) % 1f + 1f) % 1f
                samplePalette(colors, (facet * 0.65f + abs(kotlin.math.sin(timeSec * 1.2 + index * 0.4)).toFloat() * 0.35f).coerceIn(0f, 1f))
            }
            SkinPattern.TOXIC_SPOTS -> {
                val mod = index % 4
                if (mod == 0) colors[0] else colors[1.coerceAtMost(colors.lastIndex)]
            }
            SkinPattern.HEART_SPOTS -> {
                val wave = abs(kotlin.math.sin((index * 0.42f).toDouble())).toFloat()
                if (wave > 0.72f) colors[1.coerceAtMost(colors.lastIndex)] else colors[0]
            }
            SkinPattern.CYBER_CIRCUIT -> {
                val mod = index % 5
                if (mod == 0 || mod == 3) colors[1.coerceAtMost(colors.lastIndex)] else colors[0]
            }
            SkinPattern.ELECTRIC_BOLT -> {
                val pulse = ((index * 0.23f - timeSec * 3.8f) % 1f + 1f) % 1f
                if (pulse > 0.80f) colors[colors.lastIndex] else samplePalette(colors, pulse * 0.65f)
            }
            SkinPattern.MATRIX -> {
                val wave = ((index * 0.19f - timeSec * 2.2f) % 1f + 1f) % 1f
                if (wave > 0.72f) colors[0] else colors[(index % 2 + 1).coerceAtMost(colors.lastIndex)]
            }
            SkinPattern.FIRE -> {
                val flicker = abs(kotlin.math.sin((index * 0.31f - timeSec * 5.2f).toDouble())).toFloat()
                val grad = if (total <= 1) 0f else (index.toFloat() / (total - 1).toFloat()) * 0.55f
                samplePalette(colors, (grad + flicker * 0.45f).coerceIn(0f, 1f))
            }
            SkinPattern.FUR_TUFT -> {
                val shade = (index % 3) * 0.14f
                samplePalette(colors, shade.coerceIn(0f, 1f))
            }
            SkinPattern.NINJA_SHURIKEN -> {
                if (index % 2 == 0) colors[0] else colors[1.coerceAtMost(colors.lastIndex)]
            }
            SkinPattern.ARMOR_GOLD_RING -> {
                if (index % 3 == 0) colors[1.coerceAtMost(colors.lastIndex)] else colors[0]
            }
            SkinPattern.ZOMBIE_STITCH -> {
                if (index % 3 == 0) colors[1.coerceAtMost(colors.lastIndex)] else colors[0]
            }
            SkinPattern.HEX_CRYSTAL -> {
                val shimmer = abs(kotlin.math.sin((index * 0.38f - timeSec * 1.6f).toDouble())).toFloat()
                samplePalette(colors, shimmer)
            }
            SkinPattern.DRAGON_SPIKES -> {
                val pulse = abs(kotlin.math.sin((index * 0.28f - timeSec * 2.5f).toDouble())).toFloat()
                if (index % 2 == 0) samplePalette(colors, pulse * 0.45f) else colors[0]
            }
            SkinPattern.ROBOT_SEGMENTS -> {
                if (index % 3 == 0) colors[1.coerceAtMost(colors.lastIndex)] else colors[0]
            }
            SkinPattern.CROC_SCUTES -> {
                if (index % 2 == 0) colors[0] else colors[1.coerceAtMost(colors.lastIndex)]
            }
            SkinPattern.RAINBOW_BEADS -> {
                colors[(index / 2) % colors.size]
            }
            SkinPattern.COW_SPOTS -> {
                val m = index % 7
                if (m == 2 || m == 5) colors[1.coerceAtMost(colors.lastIndex)] else colors[0]
            }
            SkinPattern.GHOST_MIST -> {
                val wave = abs(kotlin.math.sin((index * 0.20f - timeSec * 1.4f).toDouble())).toFloat()
                samplePalette(colors, wave)
            }
            SkinPattern.COSMIC_AXOLOTL_AURA -> {
                val t = abs(kotlin.math.sin((index * 0.16f - timeSec * 0.95f).toDouble())).toFloat()
                samplePalette(colors, t)
            }
            SkinPattern.GLOSSY_BEAD -> colors[0]
            SkinPattern.DARK_FLAME_PLUME -> {
                val wave = abs(kotlin.math.sin((index * 0.24f - timeSec * 1.6f).toDouble())).toFloat()
                samplePalette(colors, wave * 0.6f)
            }
            SkinPattern.CYBER_ARMOR_PINK -> {
                if (index % 3 == 0) colors[1.coerceAtMost(colors.lastIndex)] else colors[0]
            }
            SkinPattern.TAKOYAKI_SKEWER -> {
                if (index % 2 == 0) colors[0] else colors[1.coerceAtMost(colors.lastIndex)]
            }
            SkinPattern.LIGHTNING_FUR -> {
                if (index % 4 == 0) colors[1.coerceAtMost(colors.lastIndex)] else colors[0]
            }
            SkinPattern.KITSUNE_SWIRLS -> {
                val t = if (total <= 1) 0f else (index.toFloat() / (total - 1).toFloat())
                if (t > 0.88f) colors.last() else colors[0]
            }
            SkinPattern.IMPERIAL_LANTERN_SCALES -> {
                if (index % 2 == 0) colors[0] else colors[1.coerceAtMost(colors.lastIndex)]
            }
            SkinPattern.FRETWORK_ARMOR -> {
                if (index % 3 == 0) colors[1.coerceAtMost(colors.lastIndex)] else colors[0]
            }
            SkinPattern.PIXEL_DIAMOND_GRID -> {
                if (index % 2 == 0) colors[0] else colors[1.coerceAtMost(colors.lastIndex)]
            }
            SkinPattern.NEON_ENERGY_BEAM -> {
                val shimmer = abs(kotlin.math.sin((index * 0.12f - timeSec * 4.2f).toDouble())).toFloat()
                samplePalette(colors, shimmer * 0.35f)
            }
            SkinPattern.SYNTHWAVE_RIBBON -> {
                val wave = ((index * 0.08f - timeSec * 2.1f) % 1f + 1f) % 1f
                samplePalette(colors, wave)
            }
            SkinPattern.FLUFFY_CLOUD_PUFF -> colors[0]
            SkinPattern.PHOENIX_FLAMES -> {
                val flicker = abs(kotlin.math.sin((index * 0.30f - timeSec * 4.8f).toDouble())).toFloat()
                samplePalette(colors, flicker)
            }
            SkinPattern.MACAW_FEATHERS -> colors[(index / 2) % colors.size]
        }
    }

    val primaryColor: Int get() = colors.firstOrNull() ?: 0xFF00E5A0.toInt()
    val secondaryColor: Int get() = colors.getOrNull(1) ?: primaryColor

    private fun samplePalette(palette: IntArray, tRaw: Float): Int {
        if (palette.size == 1) return palette[0]
        val t = tRaw.coerceIn(0f, 1f)
        val scaled = t * (palette.size - 1)
        val i0 = scaled.toInt().coerceIn(0, palette.lastIndex)
        val i1 = (i0 + 1).coerceIn(0, palette.lastIndex)
        val frac = scaled - i0
        return lerpColor(palette[i0], palette[i1], frac)
    }

    override fun equals(other: Any?): Boolean = this === other || (other is SnakeSkin && id == other.id)
    override fun hashCode(): Int = id.hashCode()
}

fun lerpColor(c1: Int, c2: Int, t: Float): Int {
    val inv = 1f - t
    val a = (Color.alpha(c1) * inv + Color.alpha(c2) * t).toInt().coerceIn(0, 255)
    val r = (Color.red(c1) * inv + Color.red(c2) * t).toInt().coerceIn(0, 255)
    val g = (Color.green(c1) * inv + Color.green(c2) * t).toInt().coerceIn(0, 255)
    val b = (Color.blue(c1) * inv + Color.blue(c2) * t).toInt().coerceIn(0, 255)
    return Color.argb(a, r, g, b)
}

/**
 * 32 original procedural MARSTAN snake skins across 4 rarity tiers:
 * - 14 Reference-inspired skins (individually recreated procedurally from the provided reference sheet)
 * - 18 Additional original Persian & cosmic skins
 */
object SnakeSkins {
    val ALL: List<SnakeSkin> = listOf(
        // ============================================================
        // 4 FREE STARTER SKINS (available immediately in Skin Selection)
        // ============================================================
        SnakeSkin(
            id = "persian_emerald",
            nameFa = "زمرد مارستان",
            rarity = SkinRarity.COMMON,
            price = 0,
            pattern = SkinPattern.GRADIENT,
            colors = intArrayOf(0xFF00F5A0.toInt(), 0xFF00D9F5.toInt(), 0xFF007A78.toInt()),
            glowColor = 0xFF00E5A0.toInt(),
            ability = SkinAbility.NONE
        ),
        SnakeSkin(
            id = "rainbow_classic",
            nameFa = "رنگین‌کمانی",
            rarity = SkinRarity.COMMON,
            price = 0,
            pattern = SkinPattern.RAINBOW,
            colors = intArrayOf(
                0xFFFF2D55.toInt(), 0xFFFF9500.toInt(), 0xFFFFCC00.toInt(),
                0xFF34C759.toInt(), 0xFF00C7BE.toInt(), 0xFF007AFF.toInt(), 0xFFAF52DE.toInt()
            ),
            glowColor = 0xFFFFB800.toInt(),
            ability = SkinAbility.RAINBOW_FEAST,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "red_white_candy",
            nameFa = "سفید و قرمز",
            rarity = SkinRarity.COMMON,
            price = 0,
            pattern = SkinPattern.CANDY_STRIPE,
            colors = intArrayOf(0xFFE61C2E.toInt(), 0xFFF8FAFC.toInt()),
            glowColor = 0xFFFF4D6D.toInt(),
            outlineColor = 0x44880011,
            ability = SkinAbility.NONE,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "romantic_pink",
            nameFa = "عاشقانه",
            rarity = SkinRarity.COMMON,
            price = 0,
            pattern = SkinPattern.HEART_SPOTS,
            colors = intArrayOf(0xFFFF3E8E.toInt(), 0xFFFFD1E6.toInt()),
            glowColor = 0xFFFF66A8.toInt(),
            outlineColor = 0x44991144,
            ability = SkinAbility.NONE,
            isReferenceSkin = true
        ),

        // ============================================================
        // OTHER COMMON SKINS (معمولی) — 6 skins
        // ============================================================
        SnakeSkin(
            id = "tiger_orange",
            nameFa = "ببر",
            rarity = SkinRarity.COMMON,
            price = 440,
            pattern = SkinPattern.STRIPE,
            colors = intArrayOf(0xFFFF8C1A.toInt(), 0xFF1F1410.toInt()),
            glowColor = 0xFFFF9F1C.toInt(),
            eyeColor = 0xFFFFF7ED.toInt(),
            ability = SkinAbility.NONE,
            headAccessory = HeadAccessory.TIGER_EARS,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "panda_cute",
            nameFa = "پاندا",
            rarity = SkinRarity.COMMON,
            price = 480,
            pattern = SkinPattern.RINGED,
            colors = intArrayOf(0xFFF8FAFC.toInt(), 0xFF18181B.toInt()),
            glowColor = 0xFFE2E8F0.toInt(),
            eyeColor = 0xFFFFFFFF.toInt(),
            pupilColor = 0xFF09090B.toInt(),
            outlineColor = 0x66000000,
            ability = SkinAbility.PANDA_SHIELD,
            headAccessory = HeadAccessory.PANDA_EARS,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "turquoise_nishapur",
            nameFa = "فیروزه نیشابور",
            rarity = SkinRarity.COMMON,
            price = 300,
            pattern = SkinPattern.SOLID,
            colors = intArrayOf(0xFF1CCAD8.toInt(), 0xFF0E91A1.toInt()),
            glowColor = 0xFF22D3EE.toInt()
        ),
        SnakeSkin(
            id = "sapphire_solid",
            nameFa = "لاجورد آبی",
            rarity = SkinRarity.COMMON,
            price = 320,
            pattern = SkinPattern.SOLID,
            colors = intArrayOf(0xFF3B82F6.toInt(), 0xFF1D4ED8.toInt()),
            glowColor = 0xFF60A5FA.toInt()
        ),
        SnakeSkin(
            id = "saffron_solid",
            nameFa = "زعفرانی گرم",
            rarity = SkinRarity.COMMON,
            price = 360,
            pattern = SkinPattern.SOLID,
            colors = intArrayOf(0xFFFFB703.toInt(), 0xFFFB8500.toInt()),
            glowColor = 0xFFFFB703.toInt()
        ),
        SnakeSkin(
            id = "desert_sand",
            nameFa = "شن‌های کویر",
            rarity = SkinRarity.COMMON,
            price = 400,
            pattern = SkinPattern.STRIPE,
            colors = intArrayOf(0xFFFDE68A.toInt(), 0xFFD97706.toInt()),
            glowColor = 0xFFF59E0B.toInt()
        ),

        // ============================================================
        // RARE SKINS (کمیاب) — 8 skins
        // ============================================================
        SnakeSkin(
            id = "neon_green",
            nameFa = "نئون سبز",
            rarity = SkinRarity.RARE,
            price = 940,
            pattern = SkinPattern.RINGED,
            colors = intArrayOf(0xFF0A1412.toInt(), 0xFF22FF55.toInt(), 0xFF0A1412.toInt(), 0xFF10241A.toInt()),
            glowColor = 0xFF22FF55.toInt(),
            eyeColor = 0xFFD9FFE2.toInt(),
            pupilColor = 0xFF052E16.toInt(),
            outlineColor = 0x8822FF55.toInt(),
            ability = SkinAbility.COIN_PULL,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "shadow_void",
            nameFa = "سایه",
            rarity = SkinRarity.RARE,
            price = 1080,
            pattern = SkinPattern.GRADIENT,
            colors = intArrayOf(0xFF0B0B10.toInt(), 0xFF1B191E.toInt(), 0xFF050507.toInt()),
            glowColor = 0xFFEF4444.toInt(),
            eyeColor = 0xFFFF2D3D.toInt(),
            pupilColor = 0xFF220005.toInt(),
            outlineColor = 0x888C5A3C.toInt(),
            ability = SkinAbility.SHADOW_STEALTH,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "toxic_venom",
            nameFa = "سمی",
            rarity = SkinRarity.RARE,
            price = 1180,
            pattern = SkinPattern.TOXIC_SPOTS,
            colors = intArrayOf(0xFF1E261B.toInt(), 0xFF94FF1A.toInt()),
            glowColor = 0xFF84CC16.toInt(),
            eyeColor = 0xFFECFCCB.toInt(),
            pupilColor = 0xFF14532D.toInt(),
            outlineColor = 0x664D7C0F,
            ability = SkinAbility.TOXIC_CLOUD,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "mint_breeze",
            nameFa = "نسیم نعنایی",
            rarity = SkinRarity.RARE,
            price = 700,
            pattern = SkinPattern.GRADIENT,
            colors = intArrayOf(0xFFA7F3D0.toInt(), 0xFF34D399.toInt(), 0xFF059669.toInt()),
            glowColor = 0xFF34D399.toInt()
        ),
        SnakeSkin(
            id = "coral_viper",
            nameFa = "افعی مرجانی",
            rarity = SkinRarity.RARE,
            price = 760,
            pattern = SkinPattern.RINGED,
            colors = intArrayOf(0xFFFF595E.toInt(), 0xFFFFCA3A.toInt(), 0xFF192444.toInt()),
            glowColor = 0xFFFFCA3A.toInt()
        ),
        SnakeSkin(
            id = "sunset_mirage",
            nameFa = "غروب کویر",
            rarity = SkinRarity.RARE,
            price = 820,
            pattern = SkinPattern.GRADIENT,
            colors = intArrayOf(0xFFFF9A8B.toInt(), 0xFFFF6A88.toInt(), 0xFF7B2CBF.toInt()),
            glowColor = 0xFFFF6A88.toInt()
        ),
        SnakeSkin(
            id = "diamond_mint",
            nameFa = "الماس نعنایی",
            rarity = SkinRarity.RARE,
            price = 880,
            pattern = SkinPattern.DIAMOND,
            colors = intArrayOf(0xFFD9FFF5.toInt(), 0xFF34D399.toInt(), 0xFF065F46.toInt()),
            glowColor = 0xFF34D399.toInt()
        ),
        SnakeSkin(
            id = "jade_lotus",
            nameFa = "نیلوفر یشمی",
            rarity = SkinRarity.RARE,
            price = 1000,
            pattern = SkinPattern.DIAMOND,
            colors = intArrayOf(0xFF99F6E4.toInt(), 0xFF14B8A6.toInt(), 0xFF134E4A.toInt()),
            glowColor = 0xFF2DD4BF.toInt()
        ),

        // ============================================================
        // EPIC SKINS (حماسی) — 9 skins
        // ============================================================
        SnakeSkin(
            id = "cosmic_galaxy",
            nameFa = "کهکشانی",
            rarity = SkinRarity.EPIC,
            price = 1680,
            pattern = SkinPattern.COSMIC_STARS,
            colors = intArrayOf(0xFF13133A.toInt(), 0xFF4C1D95.toInt(), 0xFF9333EA.toInt(), 0xFF0E7490.toInt()),
            glowColor = 0xFFA855F7.toInt(),
            eyeColor = 0xFFE0F2FE.toInt(),
            ability = SkinAbility.FOOD_PULL,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "fire_inferno",
            nameFa = "آتشی",
            rarity = SkinRarity.EPIC,
            price = 1840,
            pattern = SkinPattern.FIRE,
            colors = intArrayOf(0xFFFFF59D.toInt(), 0xFFFF8C00.toInt(), 0xFFFF2414.toInt(), 0xFF5C060A.toInt()),
            glowColor = 0xFFFF6B35.toInt(),
            eyeColor = 0xFFFFF3B0.toInt(),
            pupilColor = 0xFF450A0A.toInt(),
            ability = SkinAbility.FIRE_DASH,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "ice_crystal",
            nameFa = "یخی",
            rarity = SkinRarity.EPIC,
            price = 1760,
            pattern = SkinPattern.ICE_FACET,
            colors = intArrayOf(0xFFE0F7FF.toInt(), 0xFF7DD3FC.toInt(), 0xFF0284C7.toInt()),
            glowColor = 0xFF38BDF8.toInt(),
            eyeColor = 0xFFFFFFFF.toInt(),
            pupilColor = 0xFF0C4A6E.toInt(),
            outlineColor = 0x88E0F2FE.toInt(),
            ability = SkinAbility.ICE_NOVA,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "cyber_mecha",
            nameFa = "سایبری",
            rarity = SkinRarity.EPIC,
            price = 2000,
            pattern = SkinPattern.CYBER_CIRCUIT,
            colors = intArrayOf(0xFF172033.toInt(), 0xFF00F0FF.toInt(), 0xFFFF2A85.toInt()),
            glowColor = 0xFF00F0FF.toInt(),
            eyeColor = 0xFFE0F2FE.toInt(),
            pupilColor = 0xFF082F49.toInt(),
            outlineColor = 0x8800F0FF.toInt(),
            ability = SkinAbility.ELECTRIC_BURST,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "electric_storm",
            nameFa = "الکتریکی",
            rarity = SkinRarity.EPIC,
            price = 2100,
            pattern = SkinPattern.ELECTRIC_BOLT,
            colors = intArrayOf(0xFF4C1D95.toInt(), 0xFF7C3AED.toInt(), 0xFF38BDF8.toInt(), 0xFFFFFFFF.toInt()),
            glowColor = 0xFF60A5FA.toInt(),
            eyeColor = 0xFFE0F2FE.toInt(),
            ability = SkinAbility.ELECTRIC_BURST,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "neon_cyber",
            nameFa = "نئون سایبری",
            rarity = SkinRarity.EPIC,
            price = 1500,
            pattern = SkinPattern.NEON_PULSE,
            colors = intArrayOf(0xFFFF2A85.toInt(), 0xFF7B2FF7.toInt(), 0xFF00F0FF.toInt()),
            glowColor = 0xFFFF2A85.toInt(),
            ability = SkinAbility.ELECTRIC_BURST
        ),
        SnakeSkin(
            id = "lava_core",
            nameFa = "گدازه آتشفشان",
            rarity = SkinRarity.EPIC,
            price = 1580,
            pattern = SkinPattern.FIRE,
            colors = intArrayOf(0xFFFFE66D.toInt(), 0xFFFF5722.toInt(), 0xFF3B0F1A.toInt()),
            glowColor = 0xFFFF5722.toInt(),
            ability = SkinAbility.FIRE_DASH
        ),
        SnakeSkin(
            id = "matrix_code",
            nameFa = "کد سایه سبز",
            rarity = SkinRarity.EPIC,
            price = 1920,
            pattern = SkinPattern.MATRIX,
            colors = intArrayOf(0xFF4ADE80.toInt(), 0xFF052E16.toInt(), 0xFF15803D.toInt()),
            glowColor = 0xFF22C55E.toInt(),
            ability = SkinAbility.COIN_PULL
        ),
        SnakeSkin(
            id = "blood_moon",
            nameFa = "ماه خونین",
            rarity = SkinRarity.EPIC,
            price = 2180,
            pattern = SkinPattern.GALAXY,
            colors = intArrayOf(0xFFEF4444.toInt(), 0xFF7F1D1D.toInt(), 0xFF1F0A0A.toInt(), 0xFFFCA5A5.toInt()),
            glowColor = 0xFFEF4444.toInt(),
            ability = SkinAbility.SHADOW_STEALTH
        ),

        // ============================================================
        // LEGENDARY SKINS (افسانه‌ای) — 5 skins
        // ============================================================
        SnakeSkin(
            id = "golden_royal",
            nameFa = "طلایی",
            rarity = SkinRarity.LEGENDARY,
            price = 2800,
            pattern = SkinPattern.GRADIENT,
            colors = intArrayOf(0xFFFFF3B0.toInt(), 0xFFFFC845.toInt(), 0xFFD97706.toInt(), 0xFFFFE082.toInt()),
            glowColor = 0xFFFFC845.toInt(),
            eyeColor = 0xFFFFFBEB.toInt(),
            pupilColor = 0xFF451A03.toInt(),
            outlineColor = 0x9978350F.toInt(),
            ability = SkinAbility.COIN_BONUS,
            headAccessory = HeadAccessory.CROWN,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "crystal_prism",
            nameFa = "کریستال الماس",
            rarity = SkinRarity.LEGENDARY,
            price = 2950,
            pattern = SkinPattern.ICE_FACET,
            colors = intArrayOf(0xFFFFFFFF.toInt(), 0xFFA5F3FC.toInt(), 0xFFDDD6FE.toInt(), 0xFFFBCFE8.toInt()),
            glowColor = 0xFFE0F2FE.toInt(),
            ability = SkinAbility.ICE_NOVA
        ),
        SnakeSkin(
            id = "solar_flare",
            nameFa = "فوران خورشید",
            rarity = SkinRarity.LEGENDARY,
            price = 3150,
            pattern = SkinPattern.FIRE,
            colors = intArrayOf(0xFFFFFFFF.toInt(), 0xFFFDE047.toInt(), 0xFFFB923C.toInt(), 0xFFDC2626.toInt()),
            glowColor = 0xFFFDE047.toInt(),
            ability = SkinAbility.FIRE_DASH
        ),
        SnakeSkin(
            id = "dragon_jade",
            nameFa = "اژدهای یشم و طلا",
            rarity = SkinRarity.LEGENDARY,
            price = 3350,
            pattern = SkinPattern.RINGED,
            colors = intArrayOf(0xFF10B981.toInt(), 0xFFFBBF24.toInt(), 0xFF064E3B.toInt()),
            glowColor = 0xFFFBBF24.toInt(),
            eyeColor = 0xFFFEF08A.toInt(),
            ability = SkinAbility.COIN_BONUS,
            headAccessory = HeadAccessory.CROWN
        ),
        SnakeSkin(
            id = "marstan_aurora",
            nameFa = "شفق افسانه‌ای",
            rarity = SkinRarity.LEGENDARY,
            price = 3500,
            pattern = SkinPattern.RAINBOW,
            colors = intArrayOf(0xFF00F5A0.toInt(), 0xFF00D9F5.toInt(), 0xFF9B6BFF.toInt(), 0xFFFF2A85.toInt(), 0xFFFFC845.toInt()),
            glowColor = 0xFF00F5A0.toInt(),
            ability = SkinAbility.RAINBOW_FEAST
        ),

        // ============================================================
        // 15 NEW REFERENCE SKINS (added alongside existing 32 = 47 total)
        // ============================================================
        // 1. White Cat Snake (Common: 300–500)
        SnakeSkin(
            id = "white_cat_snake",
            nameFa = "گربه سفید",
            rarity = SkinRarity.COMMON,
            price = 450,
            pattern = SkinPattern.FUR_TUFT,
            colors = intArrayOf(0xFFFDFDFD.toInt(), 0xFFE9EEF5.toInt(), 0xFFF5D5E0.toInt()),
            glowColor = 0xFFFFB7C5.toInt(),
            eyeColor = 0xFFFFFFFF.toInt(),
            pupilColor = 0xFF334155.toInt(),
            outlineColor = 0x4464748B,
            ability = SkinAbility.COIN_PULL,
            headAccessory = HeadAccessory.WHITE_CAT,
            isReferenceSkin = true
        ),
        // 2. Golden Lion Snake (Legendary: 2800–3500)
        SnakeSkin(
            id = "golden_lion_snake",
            nameFa = "شیر طلایی",
            rarity = SkinRarity.LEGENDARY,
            price = 2950,
            pattern = SkinPattern.FUR_TUFT,
            colors = intArrayOf(0xFFF0BE59.toInt(), 0xFFD99B38.toInt(), 0xFF8C531E.toInt()),
            glowColor = 0xFFFFC845.toInt(),
            eyeColor = 0xFFFFFBEB.toInt(),
            pupilColor = 0xFF451A03.toInt(),
            outlineColor = 0x6678350F,
            ability = SkinAbility.COIN_BONUS,
            headAccessory = HeadAccessory.GOLDEN_LION,
            isReferenceSkin = true
        ),
        // 3. Tiger Snake (Rare: 700–1200)
        SnakeSkin(
            id = "tiger_beast_snake",
            nameFa = "ببر جنگل",
            rarity = SkinRarity.RARE,
            price = 1100,
            pattern = SkinPattern.STRIPE,
            colors = intArrayOf(0xFFF9942D.toInt(), 0xFF1F1612.toInt()),
            glowColor = 0xFFFF9F1C.toInt(),
            eyeColor = 0xFFFFE066.toInt(),
            pupilColor = 0xFF111111.toInt(),
            outlineColor = 0x663B1D0A,
            ability = SkinAbility.FIRE_DASH,
            headAccessory = HeadAccessory.TIGER_BEAST,
            isReferenceSkin = true
        ),
        // 4. Cute Dog Snake (Common: 300–500)
        SnakeSkin(
            id = "cute_dog_snake",
            nameFa = "سگ بامزه",
            rarity = SkinRarity.COMMON,
            price = 350,
            pattern = SkinPattern.FUR_TUFT,
            colors = intArrayOf(0xFFF3B36C.toInt(), 0xFFE39448.toInt(), 0xFFFFE9CF.toInt()),
            glowColor = 0xFFFDBA74.toInt(),
            eyeColor = 0xFF1E1B18.toInt(),
            pupilColor = 0xFF000000.toInt(),
            outlineColor = 0x557C2D12,
            ability = SkinAbility.FOOD_PULL,
            headAccessory = HeadAccessory.CUTE_DOG,
            isReferenceSkin = true
        ),
        // 5. Black Ninja Snake (Epic: 1500–2200)
        SnakeSkin(
            id = "black_ninja_snake",
            nameFa = "نینجا سیاه",
            rarity = SkinRarity.EPIC,
            price = 1750,
            pattern = SkinPattern.NINJA_SHURIKEN,
            colors = intArrayOf(0xFF181B20.toInt(), 0xFF2E343D.toInt()),
            glowColor = 0xFFEAB308.toInt(),
            eyeColor = 0xFFFACC15.toInt(),
            pupilColor = 0xFF09090B.toInt(),
            outlineColor = 0x8894A3B8.toInt(),
            ability = SkinAbility.SHADOW_STEALTH,
            headAccessory = HeadAccessory.BLACK_NINJA,
            isReferenceSkin = true
        ),
        // 6. Dark Blue Warrior Snake (Rare: 700–1200)
        SnakeSkin(
            id = "blue_warrior_snake",
            nameFa = "جنگجوی سرمه‌ای",
            rarity = SkinRarity.RARE,
            price = 900,
            pattern = SkinPattern.ARMOR_GOLD_RING,
            colors = intArrayOf(0xFF22334C.toInt(), 0xFFD99B38.toInt()),
            glowColor = 0xFF38BDF8.toInt(),
            eyeColor = 0xFFD9F99D.toInt(),
            pupilColor = 0xFF0F172A.toInt(),
            outlineColor = 0x88B45309.toInt(),
            ability = SkinAbility.PANDA_SHIELD,
            headAccessory = HeadAccessory.BLUE_WARRIOR,
            isReferenceSkin = true
        ),
        // 7. Zombie Snake (Rare: 700–1200)
        SnakeSkin(
            id = "zombie_snake",
            nameFa = "مار زامبی",
            rarity = SkinRarity.RARE,
            price = 1000,
            pattern = SkinPattern.ZOMBIE_STITCH,
            colors = intArrayOf(0xFF7FA697.toInt(), 0xFF567367.toInt(), 0xFF7F1D1D.toInt()),
            glowColor = 0xFFEF4444.toInt(),
            eyeColor = 0xFFFEF08A.toInt(),
            pupilColor = 0xFF991B1B.toInt(),
            outlineColor = 0x661E293B,
            ability = SkinAbility.TOXIC_CLOUD,
            headAccessory = HeadAccessory.ZOMBIE_HEAD,
            isReferenceSkin = true
        ),
        // 8. Ice Crystal Snake (Legendary: 2800–3500)
        SnakeSkin(
            id = "ice_crystal_snake",
            nameFa = "کریستال یخی",
            rarity = SkinRarity.LEGENDARY,
            price = 3300,
            pattern = SkinPattern.HEX_CRYSTAL,
            colors = intArrayOf(0xFFC7D2FE.toInt(), 0xFF93C5FD.toInt(), 0xFFE0E7FF.toInt(), 0xFFA5B4FC.toInt()),
            glowColor = 0xFFA5B4FC.toInt(),
            eyeColor = 0xFFFFFFFF.toInt(),
            pupilColor = 0xFF4338CA.toInt(),
            outlineColor = 0xAAFFFFFF.toInt(),
            ability = SkinAbility.ICE_NOVA,
            headAccessory = HeadAccessory.ICE_CRYSTAL_HEAD,
            isReferenceSkin = true
        ),
        // 9. Fire Dragon Snake (Legendary: 2800–3500)
        SnakeSkin(
            id = "fire_dragon_snake",
            nameFa = "اژدهای آتشین",
            rarity = SkinRarity.LEGENDARY,
            price = 3500,
            pattern = SkinPattern.DRAGON_SPIKES,
            colors = intArrayOf(0xFF2B1B18.toInt(), 0xFFDC2626.toInt(), 0xFF7F1D1D.toInt()),
            glowColor = 0xFFFF3B1F.toInt(),
            eyeColor = 0xFFFDE047.toInt(),
            pupilColor = 0xFFB91C1C.toInt(),
            outlineColor = 0x88EF4444.toInt(),
            ability = SkinAbility.FIRE_DASH,
            headAccessory = HeadAccessory.FIRE_DRAGON_HEAD,
            isReferenceSkin = true
        ),
        // 10. Pink Cat Snake (Common: 300–500)
        SnakeSkin(
            id = "pink_cat_snake",
            nameFa = "گربه صورتی",
            rarity = SkinRarity.COMMON,
            price = 500,
            pattern = SkinPattern.FUR_TUFT,
            colors = intArrayOf(0xFFF9A8D4.toInt(), 0xFFF472B6.toInt(), 0xFFFCE7F3.toInt()),
            glowColor = 0xFFF472B6.toInt(),
            eyeColor = 0xFFFFFFFF.toInt(),
            pupilColor = 0xFF1E1B4B.toInt(),
            outlineColor = 0x55BE185D,
            ability = SkinAbility.RAINBOW_FEAST,
            headAccessory = HeadAccessory.PINK_CAT,
            isReferenceSkin = true
        ),
        // 11. Robotic Snake (Epic: 1500–2200)
        SnakeSkin(
            id = "robotic_snake",
            nameFa = "مار رباتیک",
            rarity = SkinRarity.EPIC,
            price = 2000,
            pattern = SkinPattern.ROBOT_SEGMENTS,
            colors = intArrayOf(0xFFE0F2FE.toInt(), 0xFF334155.toInt(), 0xFF38BDF8.toInt()),
            glowColor = 0xFF38BDF8.toInt(),
            eyeColor = 0xFF00F0FF.toInt(),
            pupilColor = 0xFFE0F2FE.toInt(),
            outlineColor = 0x991E3A5F.toInt(),
            ability = SkinAbility.ELECTRIC_BURST,
            headAccessory = HeadAccessory.ROBOT_HEAD,
            isReferenceSkin = true
        ),
        // 12. Green Crocodile Snake (Epic: 1500–2200)
        SnakeSkin(
            id = "green_crocodile_snake",
            nameFa = "تمساح سبز",
            rarity = SkinRarity.EPIC,
            price = 1600,
            pattern = SkinPattern.CROC_SCUTES,
            colors = intArrayOf(0xFF4F7A38.toInt(), 0xFF6B944A.toInt(), 0xFF365314.toInt()),
            glowColor = 0xFF84CC16.toInt(),
            eyeColor = 0xFFFACC15.toInt(),
            pupilColor = 0xFF14532D.toInt(),
            outlineColor = 0x88365314.toInt(),
            ability = SkinAbility.PANDA_SHIELD,
            headAccessory = HeadAccessory.CROCODILE_HEAD,
            isReferenceSkin = true
        ),
        // 13. Rainbow Snake (Rare: 700–1200)
        SnakeSkin(
            id = "rainbow_beads_snake",
            nameFa = "رنگین‌کمان کروی",
            rarity = SkinRarity.RARE,
            price = 800,
            pattern = SkinPattern.RAINBOW_BEADS,
            colors = intArrayOf(
                0xFFFFD600.toInt(), 0xFFFF8800.toInt(), 0xFFE60012.toInt(),
                0xFF9B26B6.toInt(), 0xFF2196F3.toInt(), 0xFF00E5FF.toInt(), 0xFF4CAF50.toInt()
            ),
            glowColor = 0xFFFFD600.toInt(),
            eyeColor = 0xFFFFFFFF.toInt(),
            pupilColor = 0xFF09090B.toInt(),
            outlineColor = 0x33000000,
            ability = SkinAbility.RAINBOW_FEAST,
            headAccessory = HeadAccessory.RAINBOW_HEAD,
            isReferenceSkin = true
        ),
        // 14. Cow Snake (Common: 300–500)
        SnakeSkin(
            id = "cow_snake",
            nameFa = "گاو شیری",
            rarity = SkinRarity.COMMON,
            price = 400,
            pattern = SkinPattern.COW_SPOTS,
            colors = intArrayOf(0xFFF8FAFC.toInt(), 0xFF1F242B.toInt()),
            glowColor = 0xFFE2E8F0.toInt(),
            eyeColor = 0xFFFFFFFF.toInt(),
            pupilColor = 0xFF0F172A.toInt(),
            outlineColor = 0x55334155,
            ability = SkinAbility.FOOD_PULL,
            headAccessory = HeadAccessory.COW_HEAD,
            isReferenceSkin = true
        ),
        // 15. Ice Creature Snake (Epic: 1500–2200)
        SnakeSkin(
            id = "ice_creature_snake",
            nameFa = "موجود یخی",
            rarity = SkinRarity.EPIC,
            price = 1650,
            pattern = SkinPattern.GHOST_MIST,
            colors = intArrayOf(0xFFD8E9F0.toInt(), 0xFF7D9BA8.toInt(), 0xFF4F6B7A.toInt()),
            glowColor = 0xFF93C5FD.toInt(),
            eyeColor = 0xFF1E293B.toInt(),
            pupilColor = 0xFFE0F2FE.toInt(),
            outlineColor = 0x77E0F2FE,
            ability = SkinAbility.ICE_NOVA,
            headAccessory = HeadAccessory.ICE_CREATURE_HEAD,
            isReferenceSkin = true
        )
    ) + ReferenceSkinsPack2.ALL

    fun byId(id: String): SnakeSkin = ALL.find { it.id == id } ?: ALL.first()
}
