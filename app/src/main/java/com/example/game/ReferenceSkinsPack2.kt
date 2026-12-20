package com.example.game

import com.example.data.SkinAbility
import com.example.data.SkinRarity

/**
 * The 19 additional unique snake character skins recreated procedurally
 * from the second attached reference sheet (`20261219_180730_2778cc81.jpg`).
 * Together with the 15 skins from Image 1, all 34 reference skins follow the agreed pricing tiers:
 * - Common: 300–500 coins
 * - Rare: 700–1,200 coins
 * - Epic: 1,500–2,200 coins
 * - Legendary: 2,800–3,500 coins
 */
object ReferenceSkinsPack2 {
    val ALL: List<SnakeSkin> = listOf(
        // Row 1 (5)
        SnakeSkin(
            id = "cosmic_axolotl_snake",
            nameFa = "اکسولوتل کیهانی",
            rarity = SkinRarity.LEGENDARY,
            price = 3400,
            pattern = SkinPattern.COSMIC_AXOLOTL_AURA,
            colors = intArrayOf(0xFF1E3A8A.toInt(), 0xFF7C3AED.toInt(), 0xFFEC4899.toInt(), 0xFF22D3EE.toInt()),
            glowColor = 0xFFEC4899.toInt(),
            eyeColor = 0xFFFFFFFF.toInt(),
            pupilColor = 0xFF0F172A.toInt(),
            outlineColor = 0x9938BDF8.toInt(),
            ability = SkinAbility.RAINBOW_FEAST,
            headAccessory = HeadAccessory.COSMIC_AXOLOTL,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "emerald_heart_worm",
            nameFa = "کرم عاشق سبز",
            rarity = SkinRarity.COMMON,
            price = 350,
            pattern = SkinPattern.GLOSSY_BEAD,
            colors = intArrayOf(0xFF00C97E.toInt(), 0xFF059669.toInt()),
            glowColor = 0xFF00F5A0.toInt(),
            eyeColor = 0xFFEF4444.toInt(),
            pupilColor = 0xFF991B1B.toInt(),
            outlineColor = 0x55064E3B,
            ability = SkinAbility.FOOD_PULL,
            headAccessory = HeadAccessory.HEART_EYES_WORM,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "shadow_googly_worm",
            nameFa = "کرم شب‌تاب خاکستری",
            rarity = SkinRarity.COMMON,
            price = 300,
            pattern = SkinPattern.GLOSSY_BEAD,
            colors = intArrayOf(0xFF3F3F46.toInt(), 0xFF18181B.toInt()),
            glowColor = 0xFFA1A1AA.toInt(),
            eyeColor = 0xFFFEF08A.toInt(),
            pupilColor = 0xFF09090B.toInt(),
            outlineColor = 0x6609090B,
            ability = SkinAbility.SHADOW_STEALTH,
            headAccessory = HeadAccessory.GOOGLY_EYES_WORM,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "cyan_angry_worm",
            nameFa = "کرم آبی خشمگین",
            rarity = SkinRarity.COMMON,
            price = 400,
            pattern = SkinPattern.GLOSSY_BEAD,
            colors = intArrayOf(0xFF38BDF8.toInt(), 0xFF0284C7.toInt()),
            glowColor = 0xFF22D3EE.toInt(),
            eyeColor = 0xFFEF4444.toInt(),
            pupilColor = 0xFF1E293B.toInt(),
            outlineColor = 0x660C4A6E,
            ability = SkinAbility.ELECTRIC_BURST,
            headAccessory = HeadAccessory.ANGRY_EYES_WORM,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "lime_bigeye_worm",
            nameFa = "کرم لیمویی چشم‌درشت",
            rarity = SkinRarity.COMMON,
            price = 450,
            pattern = SkinPattern.GLOSSY_BEAD,
            colors = intArrayOf(0xFFA3E635.toInt(), 0xFF65A30D.toInt()),
            glowColor = 0xFFBEF264.toInt(),
            eyeColor = 0xFFFFFFFF.toInt(),
            pupilColor = 0xFF14532D.toInt(),
            outlineColor = 0x55365314,
            ability = SkinAbility.COIN_PULL,
            headAccessory = HeadAccessory.BIG_EYES_WORM,
            isReferenceSkin = true
        ),

        // Row 2 (5)
        SnakeSkin(
            id = "flame_black_cat_snake",
            nameFa = "گربه آتشین شب",
            rarity = SkinRarity.EPIC,
            price = 1900,
            pattern = SkinPattern.DARK_FLAME_PLUME,
            colors = intArrayOf(0xFF0F172A.toInt(), 0xFF1E293B.toInt(), 0xFFFB923C.toInt()),
            glowColor = 0xFFF97316.toInt(),
            eyeColor = 0xFFFDE047.toInt(),
            pupilColor = 0xFF0F172A.toInt(),
            outlineColor = 0x8838BDF8.toInt(),
            ability = SkinAbility.FIRE_DASH,
            headAccessory = HeadAccessory.FLAME_BLACK_CAT,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "cyber_masked_cat_snake",
            nameFa = "گربه نقاب‌دار سایبری",
            rarity = SkinRarity.RARE,
            price = 1050,
            pattern = SkinPattern.CYBER_ARMOR_PINK,
            colors = intArrayOf(0xFF1F1624.toInt(), 0xFFF472B6.toInt(), 0xFF2DD4BF.toInt()),
            glowColor = 0xFFF472B6.toInt(),
            eyeColor = 0xFF2DD4BF.toInt(),
            pupilColor = 0xFF09090B.toInt(),
            outlineColor = 0x88F472B6.toInt(),
            ability = SkinAbility.SHADOW_STEALTH,
            headAccessory = HeadAccessory.CYBER_MASKED_CAT,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "takoyaki_octopus_snake",
            nameFa = "هشت‌پای تاکویاکی",
            rarity = SkinRarity.RARE,
            price = 950,
            pattern = SkinPattern.TAKOYAKI_SKEWER,
            colors = intArrayOf(0xFFE09F3E.toInt(), 0xFF78350F.toInt(), 0xFFFEF3C7.toInt()),
            glowColor = 0xFFFB923C.toInt(),
            eyeColor = 0xFFFFFFFF.toInt(),
            pupilColor = 0xFF431407.toInt(),
            outlineColor = 0x7778350F,
            ability = SkinAbility.RAINBOW_FEAST,
            headAccessory = HeadAccessory.TAKOYAKI_OCTOPUS,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "storm_husky_snake",
            nameFa = "هاسکی طوفان",
            rarity = SkinRarity.EPIC,
            price = 1700,
            pattern = SkinPattern.LIGHTNING_FUR,
            colors = intArrayOf(0xFF475569.toInt(), 0xFF94A3B8.toInt(), 0xFFFFFFFF.toInt()),
            glowColor = 0xFF7DD3FC.toInt(),
            eyeColor = 0xFF0F172A.toInt(),
            pupilColor = 0xFFFFFFFF.toInt(),
            outlineColor = 0x77E2E8F0,
            ability = SkinAbility.ELECTRIC_BURST,
            headAccessory = HeadAccessory.STORM_HUSKY,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "kitsune_white_fox_snake",
            nameFa = "کیتسونه برفی",
            rarity = SkinRarity.LEGENDARY,
            price = 3200,
            pattern = SkinPattern.KITSUNE_SWIRLS,
            colors = intArrayOf(0xFFF8FAFC.toInt(), 0xFFFBCFE8.toInt(), 0xFF67E8F9.toInt()),
            glowColor = 0xFFF472B6.toInt(),
            eyeColor = 0xFF0F172A.toInt(),
            pupilColor = 0xFF67E8F9.toInt(),
            outlineColor = 0x77FBCFE8,
            ability = SkinAbility.ICE_NOVA,
            headAccessory = HeadAccessory.KITSUNE_FOX,
            isReferenceSkin = true
        ),

        // Row 3 (5)
        SnakeSkin(
            id = "royal_red_mouse_snake",
            nameFa = "موش سلطنتی سرخ",
            rarity = SkinRarity.EPIC,
            price = 2100,
            pattern = SkinPattern.IMPERIAL_LANTERN_SCALES,
            colors = intArrayOf(0xFFB91C1C.toInt(), 0xFFFBBF24.toInt(), 0xFF7F1D1D.toInt()),
            glowColor = 0xFFFBBF24.toInt(),
            eyeColor = 0xFF1E293B.toInt(),
            pupilColor = 0xFFFFFFFF.toInt(),
            outlineColor = 0xAAFFD166.toInt(),
            ability = SkinAbility.COIN_BONUS,
            headAccessory = HeadAccessory.ROYAL_RED_MOUSE,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "warrior_boar_snake",
            nameFa = "گراز جنگجو",
            rarity = SkinRarity.RARE,
            price = 1150,
            pattern = SkinPattern.FRETWORK_ARMOR,
            colors = intArrayOf(0xFFC81E1E.toInt(), 0xFFF59E0B.toInt(), 0xFF78350F.toInt()),
            glowColor = 0xFFF59E0B.toInt(),
            eyeColor = 0xFFFEF08A.toInt(),
            pupilColor = 0xFF1C1917.toInt(),
            outlineColor = 0x88FBBF24.toInt(),
            ability = SkinAbility.PANDA_SHIELD,
            headAccessory = HeadAccessory.WARRIOR_BOAR,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "pixel_blue_cobra_snake",
            nameFa = "کبرای پیکسلی آبی",
            rarity = SkinRarity.RARE,
            price = 850,
            pattern = SkinPattern.PIXEL_DIAMOND_GRID,
            colors = intArrayOf(0xFF1D4ED8.toInt(), 0xFF38BDF8.toInt(), 0xFF1E3A8A.toInt()),
            glowColor = 0xFF38BDF8.toInt(),
            eyeColor = 0xFFFDE047.toInt(),
            pupilColor = 0xFF0F172A.toInt(),
            outlineColor = 0xAA0C4A6E.toInt(),
            ability = SkinAbility.ELECTRIC_BURST,
            headAccessory = HeadAccessory.PIXEL_COBRA,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "neon_lightbeam_snake",
            nameFa = "پرتوی نور نئونی",
            rarity = SkinRarity.LEGENDARY,
            price = 2900,
            pattern = SkinPattern.NEON_ENERGY_BEAM,
            colors = intArrayOf(0xFFE0F7FA.toInt(), 0xFF22D3EE.toInt(), 0xFF0284C7.toInt()),
            glowColor = 0xFF00F0FF.toInt(),
            eyeColor = 0xFF67E8F9.toInt(),
            pupilColor = 0xFFFFFFFF.toInt(),
            outlineColor = 0xAA22D3EE.toInt(),
            ability = SkinAbility.ELECTRIC_BURST,
            headAccessory = HeadAccessory.NEON_LIGHTBEAM,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "synthwave_car_snake",
            nameFa = "ماشین سرعت سینت‌ویو",
            rarity = SkinRarity.LEGENDARY,
            price = 3100,
            pattern = SkinPattern.SYNTHWAVE_RIBBON,
            colors = intArrayOf(0xFFFF2A85.toInt(), 0xFFA855F7.toInt(), 0xFF22D3EE.toInt()),
            glowColor = 0xFFFF2A85.toInt(),
            eyeColor = 0xFFFDE047.toInt(),
            pupilColor = 0xFFFFFFFF.toInt(),
            outlineColor = 0x8838BDF8.toInt(),
            ability = SkinAbility.FIRE_DASH,
            headAccessory = HeadAccessory.SYNTHWAVE_CAR,
            isReferenceSkin = true
        ),

        // Row 4 (4)
        SnakeSkin(
            id = "fluffy_panda_snake",
            nameFa = "پاندای پشمالو",
            rarity = SkinRarity.RARE,
            price = 750,
            pattern = SkinPattern.FLUFFY_CLOUD_PUFF,
            colors = intArrayOf(0xFFF8FAFC.toInt(), 0xFF18181B.toInt()),
            glowColor = 0xFFE2E8F0.toInt(),
            eyeColor = 0xFF18181B.toInt(),
            pupilColor = 0xFFFFFFFF.toInt(),
            outlineColor = 0x4464748B,
            ability = SkinAbility.PANDA_SHIELD,
            headAccessory = HeadAccessory.FLUFFY_PANDA,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "solar_phoenix_snake",
            nameFa = "ققنوس خورشیدی",
            rarity = SkinRarity.EPIC,
            price = 2200,
            pattern = SkinPattern.PHOENIX_FLAMES,
            colors = intArrayOf(0xFFFACC15.toInt(), 0xFFF97316.toInt(), 0xFFDC2626.toInt()),
            glowColor = 0xFFF97316.toInt(),
            eyeColor = 0xFFFEF08A.toInt(),
            pupilColor = 0xFF7C2D12.toInt(),
            outlineColor = 0x88EA580C.toInt(),
            ability = SkinAbility.FIRE_DASH,
            headAccessory = HeadAccessory.SOLAR_PHOENIX,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "tropical_macaw_snake",
            nameFa = "طوطی آمازون",
            rarity = SkinRarity.EPIC,
            price = 1800,
            pattern = SkinPattern.MACAW_FEATHERS,
            colors = intArrayOf(0xFFEF4444.toInt(), 0xFF22C55E.toInt(), 0xFF2563EB.toInt(), 0xFFF59E0B.toInt()),
            glowColor = 0xFF22C55E.toInt(),
            eyeColor = 0xFFFFFFFF.toInt(),
            pupilColor = 0xFF0F172A.toInt(),
            outlineColor = 0x660F172A,
            ability = SkinAbility.RAINBOW_FEAST,
            headAccessory = HeadAccessory.TROPICAL_MACAW,
            isReferenceSkin = true
        ),
        SnakeSkin(
            id = "fluffy_bunny_snake",
            nameFa = "خرگوش پشمالو",
            rarity = SkinRarity.COMMON,
            price = 500,
            pattern = SkinPattern.FLUFFY_CLOUD_PUFF,
            colors = intArrayOf(0xFFFFFFFF.toInt(), 0xFFFCE7F3.toInt()),
            glowColor = 0xFFFBCFE8.toInt(),
            eyeColor = 0xFF1E293B.toInt(),
            pupilColor = 0xFFFFFFFF.toInt(),
            outlineColor = 0x4494A3B8,
            ability = SkinAbility.COIN_PULL,
            headAccessory = HeadAccessory.FLUFFY_BUNNY,
            isReferenceSkin = true
        )
    )
}
