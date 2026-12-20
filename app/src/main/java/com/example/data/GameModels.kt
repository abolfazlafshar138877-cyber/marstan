package com.example.data

enum class GraphicsQuality(val labelRes: Int) {
    LOW(com.example.R.string.quality_low),
    MEDIUM(com.example.R.string.quality_medium),
    HIGH(com.example.R.string.quality_high)
}

enum class PerformanceMode(val labelRes: Int, val targetFrameMs: Long) {
    ECO(com.example.R.string.perf_eco, 33L),           // 30 FPS
    BALANCED(com.example.R.string.perf_balanced, 20L), // 50 FPS
    HIGH_FPS(com.example.R.string.perf_high, 16L)      // 60 FPS
}

enum class ControlMode(val labelRes: Int) {
    TOUCH_FOLLOW(com.example.R.string.ctrl_touch),
    JOYSTICK(com.example.R.string.ctrl_joystick),
    BOTH(com.example.R.string.ctrl_both)
}

enum class AppLanguage(val code: String, val labelRes: Int) {
    FA("fa", com.example.R.string.lang_fa),
    EN("en", com.example.R.string.lang_en)
}

enum class SkinRarity(val labelRes: Int, val colorHex: Long) {
    COMMON(com.example.R.string.rarity_common, 0xFF94A3B8),
    RARE(com.example.R.string.rarity_rare, 0xFF22D3EE),
    EPIC(com.example.R.string.rarity_epic, 0xFFA855F7),
    LEGENDARY(com.example.R.string.rarity_legendary, 0xFFFFC845)
}

enum class SkinAbility(
    val titleFa: String,
    val descFa: String,
    val durationSec: Float,
    val cooldownSec: Float,
    val isPassive: Boolean,
    val accentHex: Long
) {
    NONE("بدون مهارت", "پوسته کلاسیک متعادل", 0f, 0f, true, 0xFF94A3B8),
    COIN_BONUS("بخت طلایی", "۱۵٪ سکه بیشتر از جوایز بازی", 0f, 0f, true, 0xFFFFC845),
    RAINBOW_FEAST("طعم رنگین‌کمان", "۱۰٪ امتیاز بیشتر از جمع‌آوری غذا", 0f, 0f, true, 0xFFFF3B6B),
    FIRE_DASH("شتاب آتشین", "افزایش موقت سرعت حرکت بدون کاهش طول", 4.0f, 18f, false, 0xFFFF6B35),
    ICE_NOVA("سرمای یخی", "کند کردن کوتاه حریفان نزدیک", 3.2f, 20f, false, 0xFF38BDF8),
    TOXIC_CLOUD("ابر سمی", "اثر کندکننده‌ی کوتاه روی نزدیک‌ترین حریف", 2.8f, 22f, false, 0xFF84CC16),
    FOOD_PULL("جاذبه کهکشانی", "جذب موقت غذاهای اطراف", 5.0f, 18f, false, 0xFFA855F7),
    SHADOW_STEALTH("گام سایه", "نیمه‌نامرئی شدن کوتاه در برابر حریفان", 3.5f, 22f, false, 0xFFEF4444),
    ELECTRIC_BURST("جهش الکتریکی", "جهش سرعت لحظه‌ای پرقدرت", 2.8f, 16f, false, 0xFF60A5FA),
    COIN_PULL("آهنربای زمردی", "جذب سکه‌های نزدیک با شعاع بیشتر", 6.0f, 18f, false, 0xFF22C55E),
    PANDA_SHIELD("سپر پاندا", "سپر محافظ موقت در برابر برخورد", 4.0f, 24f, false, 0xFFE2E8F0)
}

enum class PowerUpType(
    val labelRes: Int,
    val durationSec: Float,
    val colorArgb: Int
) {
    SHIELD(com.example.R.string.powerup_shield, 8f, 0xFF22D3EE.toInt()),
    COIN_MAGNET(com.example.R.string.powerup_coin_magnet, 10f, 0xFFFFC845.toInt()),
    TURBO_SURGE(com.example.R.string.powerup_turbo, 6f, 0xFFFF6B35.toInt()),
    FOOD_MAGNET(com.example.R.string.powerup_food_magnet, 9f, 0xFF00F5A0.toInt()),
    INVISIBILITY(com.example.R.string.powerup_invisibility, 7f, 0xFFA78BFA.toInt())
}

enum class MissionType {
    EAT_FOOD,
    REACH_SCORE,
    SURVIVE_SECONDS,
    COLLECT_COINS,
    ELIMINATE_SNAKES,
    PLAY_MATCHES,
    REACH_LENGTH
}

enum class SpecialFoodType {
    NONE,
    GOLDEN,  // Higher score
    RARE,    // Additional coins
    ENERGY,  // Temporary boost energy
    BONUS    // Special score & growth bonus
}

data class Achievement(
    val id: String,
    val titleFa: String,
    val descFa: String,
    val target: Int,
    val rewardCoins: Int,
    val progress: Int = 0,
    val claimed: Boolean = false
) {
    val unlocked: Boolean get() = progress >= target
    val progressFraction: Float get() = (progress.toFloat() / target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
}

data class PlayerStats(
    val totalMatches: Int = 0,
    val totalVictories: Int = 0,
    val highestScore: Int = 0,
    val longestSnake: Int = 0,
    val totalFoodCollected: Int = 0,
    val totalCoinsEarned: Int = 0,
    val totalScoreAccumulated: Long = 0L,
    val totalEliminations: Int = 0
)

data class DailyMission(
    val id: String,
    val type: MissionType,
    val titleFa: String,
    val target: Int,
    val rewardCoins: Int,
    val progress: Int = 0,
    val claimed: Boolean = false
) {
    val completed: Boolean get() = progress >= target
    val progressFraction: Float get() = (progress.toFloat() / target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
}

data class CoinPackage(
    val id: String,
    val productId: String,
    val titleFa: String,
    val coins: Int,
    val priceToman: Int,
    val badgeFa: String? = null,
    val stackLevel: Int = 1 // 1..4 visual size
)

data class DailyRewardDay(
    val day: Int,
    val coins: Int,
    val specialLabelFa: String? = null
)

data class SeasonalEvent(
    val id: String,
    val titleFa: String,
    val subtitleFa: String,
    val remainingDays: Int,
    val rewardSkinId: String,
    val rewardCoins: Int,
    val targetScore: Int,
    val accentHex: Long
)

data class PurchaseRecord(
    val orderId: String,
    val productId: String,
    val coins: Int,
    val priceToman: Int,
    val timestampMs: Long,
    val verified: Boolean
)

enum class GameMode {
    OFFLINE,
    ONLINE
}

enum class ConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    RECONNECTING,
    ERROR
}

enum class AppScreen {
    MAIN_MENU,
    ONLINE_LOBBY,
    SHOP,
    SKIN_SELECT,
    DAILY_REWARDS,
    DAILY_MISSIONS,
    ACHIEVEMENTS,
    PROFILE,
    SEASONAL_EVENTS,
    BEST_SCORES,
    SETTINGS,
    ABOUT,
    PLAYING
}

data class GameSettings(
    val masterMuted: Boolean = false,
    val soundEnabled: Boolean = true,
    val soundVolume: Float = 0.85f,
    val musicEnabled: Boolean = true,
    val musicVolume: Float = 0.55f,
    val vibrationEnabled: Boolean = true,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val performanceMode: PerformanceMode = PerformanceMode.HIGH_FPS,
    val controlSensitivity: Float = 0.72f,
    val controlMode: ControlMode = ControlMode.BOTH,
    val language: AppLanguage = AppLanguage.FA,
    val serverUrl: String = ""
)

data class HighScoreEntry(
    val id: Long,
    val nickname: String,
    val score: Int,
    val maxLength: Int,
    val rank: Int,
    val skinId: String,
    val timestampMs: Long
)

data class GlobalLeaderboardEntry(
    val rank: Int,
    val nickname: String,
    val score: Int,
    val maxLength: Int,
    val kills: Int,
    val skinId: String
)

data class LeaderboardEntry(
    val id: Int,
    val name: String,
    val score: Int,
    val rank: Int,
    val isPlayer: Boolean,
    val accentArgb: Int
)

data class ActivePowerUpUi(
    val type: PowerUpType,
    val remainingSec: Float
)

data class GameOverStats(
    val finalScore: Int,
    val maxLength: Int,
    val finalRank: Int,
    val coinsEarned: Int,
    val durationSec: Int = 0,
    val foodCollected: Int = 0,
    val eliminations: Int,
    val completedMissionsCount: Int,
    val newlyUnlockedAchievementsCount: Int = 0,
    val isNewRecord: Boolean,
    val totalSnakes: Int,
    val mode: GameMode = GameMode.OFFLINE
)

data class HudSnapshot(
    val mode: GameMode = GameMode.OFFLINE,
    val score: Int = 0,
    val length: Int = 20,
    val rank: Int = 1,
    val totalSnakes: Int = 31,
    val sessionCoins: Int = 0,
    val eliminations: Int = 0,
    val isBoosting: Boolean = false,
    val ability: SkinAbility = SkinAbility.NONE,
    val abilityCooldownSec: Float = 0f,
    val abilityActiveSec: Float = 0f,
    val foodMagnetActiveSec: Float = 0f,
    val foodMagnetCooldownSec: Float = 0f,
    val topFive: List<LeaderboardEntry> = emptyList(),
    val fullLeaderboard: List<LeaderboardEntry> = emptyList(),
    val activePowerUps: List<ActivePowerUpUi> = emptyList(),
    val isPaused: Boolean = false,
    val connectionStatus: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val roomCode: String = "",
    val pingMs: Int = 0,
    val gameOverStats: GameOverStats? = null
)

object ShopCatalog {
    val defaultCoinPackages: List<CoinPackage> = listOf(
        CoinPackage("pack_1000", "marstan_coins_1000", "بسته برنزی", 1000, 20000, null, 1),
        CoinPackage("pack_3000", "marstan_coins_3000", "بسته نقره‌ای", 3000, 45000, "محبوب", 2),
        CoinPackage("pack_7000", "marstan_coins_7000", "بسته طلایی", 7000, 85000, "پیشنهاد ویژه", 3),
        CoinPackage("pack_15000", "marstan_coins_15000", "بسته سلطنتی", 15000, 150000, "بیشترین ارزش", 4)
    )

    val dailyRewardCalendar: List<DailyRewardDay> = listOf(
        DailyRewardDay(1, 100),
        DailyRewardDay(2, 150),
        DailyRewardDay(3, 200),
        DailyRewardDay(4, 300),
        DailyRewardDay(5, 400),
        DailyRewardDay(6, 500),
        DailyRewardDay(7, 1000, "جایزه ویژه هفته")
    )

    fun currentSeasonalEvents(): List<SeasonalEvent> = listOf(
        SeasonalEvent(
            id = "ev_weekly",
            titleFa = "چالش هفتگی مارستان",
            subtitleFa = "در یک بازی به امتیاز ۶۰۰ برسید و سکه ویژه بگیرید",
            remainingDays = 5,
            rewardSkinId = "neon_cyber",
            rewardCoins = 350,
            targetScore = 600,
            accentHex = 0xFF22D3EE
        ),
        SeasonalEvent(
            id = "ev_nowruz",
            titleFa = "جشنواره نوروز باستانی",
            subtitleFa = "مأموریت بهاری برای باز کردن جوایز طلایی نوروز",
            remainingDays = 93,
            rewardSkinId = "persian_emerald",
            rewardCoins = 500,
            targetScore = 1000,
            accentHex = 0xFF00F5A0
        ),
        SeasonalEvent(
            id = "ev_yalda",
            titleFa = "رویداد شب یلدا",
            subtitleFa = "جمع‌آوری امتیاز در بلندترین شب سال",
            remainingDays = 3,
            rewardSkinId = "red_white_candy",
            rewardCoins = 400,
            targetScore = 750,
            accentHex = 0xFFFF4D6D
        ),
        SeasonalEvent(
            id = "ev_halloween",
            titleFa = "شب سایه‌ها (هالووین)",
            subtitleFa = "رقابت ویژه با پوسته‌ی سایه و جوایز محدود",
            remainingDays = 316,
            rewardSkinId = "shadow_void",
            rewardCoins = 450,
            targetScore = 900,
            accentHex = 0xFFA855F7
        )
    )
}

object PersianFormat {
    private val digits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    fun number(value: Int): String {
        val raw = value.coerceAtLeast(0).toString()
        val sb = StringBuilder(raw.length + raw.length / 3)
        var count = 0
        for (i in raw.length - 1 downTo 0) {
            val c = raw[i]
            if (c in '0'..'9') {
                if (count > 0 && count % 3 == 0) sb.append('٬')
                sb.append(digits[c - '0'])
                count++
            } else {
                sb.append(c)
            }
        }
        return sb.reverse().toString()
    }

    fun toman(value: Int): String = "${number(value)} تومان"

    fun rawNumber(value: Int): String {
        val raw = value.toString()
        val sb = StringBuilder(raw.length)
        for (c in raw) {
            if (c in '0'..'9') sb.append(digits[c - '0']) else sb.append(c)
        }
        return sb.toString()
    }

    fun percent(fraction: Float): String = "${rawNumber((fraction * 100f).toInt())}٪"

    fun secondsToClock(seconds: Int): String {
        val s = seconds.coerceAtLeast(0)
        val m = s / 60
        val r = s % 60
        val rs = if (r < 10) "۰${rawNumber(r)}" else rawNumber(r)
        return "${rawNumber(m)}:$rs"
    }
}
