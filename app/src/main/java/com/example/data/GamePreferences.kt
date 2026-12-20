package com.example.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class GamePreferences(context: Context) {
    private val appContext: Context = context.applicationContext ?: context
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadNickname(): String {
        val saved = prefs.getString(KEY_NICKNAME, null)?.trim()
        return if (saved.isNullOrEmpty()) DEFAULT_NICKNAME else saved
    }

    fun saveNickname(name: String) {
        val cleaned = name.trim().take(16).ifEmpty { DEFAULT_NICKNAME }
        prefs.edit().putString(KEY_NICKNAME, cleaned).apply()
    }

    @Synchronized
    fun loadCoins(): Int = prefs.getInt(KEY_COINS, INITIAL_COINS).coerceAtLeast(0)

    @Synchronized
    fun addCoins(amount: Int): Int {
        if (amount <= 0) return loadCoins()
        val updated = (loadCoins().toLong() + amount.toLong()).coerceAtMost(999_999_999L).toInt()
        prefs.edit().putInt(KEY_COINS, updated).apply()
        return updated
    }

    @Synchronized
    fun setCoinsFromServer(serverCoins: Int): Int {
        val safe = serverCoins.coerceAtLeast(0)
        prefs.edit().putInt(KEY_COINS, safe).apply()
        return safe
    }

    @Synchronized
    fun loadUnlockedSkins(): Set<String> {
        val stored = prefs.getStringSet(KEY_UNLOCKED_SKINS, null)
        val set = HashSet<String>()
        // Only the 4 original starter skins are free and unlocked automatically.
        // All previously owned/purchased skins stored on disk are strictly preserved.
        set.addAll(FREE_STARTER_SKIN_IDS)
        if (stored != null) set.addAll(stored)
        return set
    }

    @Synchronized
    fun purchaseSkin(skinId: String, price: Int): Boolean {
        if (skinId.isBlank() || price < 0) return false
        val unlocked = loadUnlockedSkins().toMutableSet()
        if (unlocked.contains(skinId)) return false // prevent buying an already-owned skin
        val balance = loadCoins()
        if (balance < price) return false // strict balance guard

        unlocked.add(skinId)
        val newBalance = balance - price
        return prefs.edit()
            .putInt(KEY_COINS, newBalance)
            .putStringSet(KEY_UNLOCKED_SKINS, unlocked)
            .putString(KEY_SKIN_ID, skinId)
            .commit()
    }

    @Synchronized
    fun unlockSkinFromServer(skinId: String) {
        val unlocked = loadUnlockedSkins().toMutableSet()
        if (unlocked.add(skinId)) {
            prefs.edit().putStringSet(KEY_UNLOCKED_SKINS, unlocked).apply()
        }
    }

    fun loadSelectedSkinId(): String {
        val selected = prefs.getString(KEY_SKIN_ID, DEFAULT_SKIN_ID) ?: DEFAULT_SKIN_ID
        return if (loadUnlockedSkins().contains(selected)) selected else DEFAULT_SKIN_ID
    }

    fun saveSelectedSkinId(skinId: String) {
        if (loadUnlockedSkins().contains(skinId)) {
            prefs.edit().putString(KEY_SKIN_ID, skinId).apply()
        }
    }

    // --- Verified In-App Purchase Ledger (deduplicated strictly by orderId) ---
    @Synchronized
    fun recordVerifiedCoinPurchase(orderId: String, productId: String, coins: Int, priceToman: Int): Boolean {
        if (orderId.isBlank() || coins <= 0) return false
        val history = loadPurchaseHistory().toMutableList()
        if (history.any { it.orderId == orderId }) return false // anti-duplicate guard
        history.add(0, PurchaseRecord(orderId, productId, coins, priceToman, System.currentTimeMillis(), true))
        val arr = JSONArray()
        history.take(50).forEach { r ->
            arr.put(JSONObject().apply {
                put("orderId", r.orderId)
                put("productId", r.productId)
                put("coins", r.coins)
                put("priceToman", r.priceToman)
                put("timestampMs", r.timestampMs)
                put("verified", r.verified)
            })
        }
        prefs.edit().putString(KEY_PURCHASES, arr.toString()).apply()
        addCoins(coins)
        return true
    }

    fun loadPurchaseHistory(): List<PurchaseRecord> {
        val raw = prefs.getString(KEY_PURCHASES, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                PurchaseRecord(
                    orderId = o.optString("orderId"),
                    productId = o.optString("productId"),
                    coins = o.optInt("coins", 0),
                    priceToman = o.optInt("priceToman", 0),
                    timestampMs = o.optLong("timestampMs", 0L),
                    verified = o.optBoolean("verified", false)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    // --- Daily Login Reward Calendar (1..7 streak, single claim per UTC/server date) ---
    fun todayKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    private fun yesterdayKey(todayUtc: String): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val parsed = sdf.parse(todayUtc) ?: return ""
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            cal.time = parsed
            cal.add(Calendar.DAY_OF_YEAR, -1)
            sdf.format(cal.time)
        } catch (_: Exception) {
            ""
        }
    }

    fun loadDailyRewardStreak(): Int = prefs.getInt(KEY_DAILY_STREAK, 0).coerceIn(0, 7)

    fun canClaimDailyReward(dateKeyOverride: String? = null): Boolean {
        val today = dateKeyOverride ?: todayKey()
        return prefs.getString(KEY_DAILY_LAST_DAY, null) != today
    }

    fun nextDailyRewardDay(dateKeyOverride: String? = null): Int {
        val today = dateKeyOverride ?: todayKey()
        val lastDay = prefs.getString(KEY_DAILY_LAST_DAY, null)
        val currentStreak = loadDailyRewardStreak()
        if (lastDay == today) return currentStreak.coerceIn(1, 7)
        val yest = yesterdayKey(today)
        return if (lastDay == yest && currentStreak in 1..6) currentStreak + 1 else 1
    }

    @Synchronized
    fun claimDailyLoginReward(dateKeyOverride: String? = null): Int {
        val today = dateKeyOverride ?: todayKey()
        if (prefs.getString(KEY_DAILY_LAST_DAY, null) == today) return 0 // strict single-claim guard
        val rewardDay = nextDailyRewardDay(today)
        val reward = ShopCatalog.dailyRewardCalendar.find { it.day == rewardDay }?.coins ?: 100
        prefs.edit()
            .putString(KEY_DAILY_LAST_DAY, today)
            .putInt(KEY_DAILY_STREAK, rewardDay)
            .apply()
        addCoins(reward)
        if (rewardDay == 7) {
            unlockSkinFromServer("tiger_orange")
        }
        return reward
    }

    // --- Seasonal Events Claim Guard ---
    fun loadClaimedEvents(): Set<String> = prefs.getStringSet(KEY_CLAIMED_EVENTS, emptySet())?.toSet() ?: emptySet()

    @Synchronized
    fun claimSeasonalEvent(eventId: String, requiredScore: Int, rewardCoins: Int, rewardSkinId: String): Boolean {
        if (loadBestScore() < requiredScore) return false
        val claimed = loadClaimedEvents().toMutableSet()
        if (claimed.contains(eventId)) return false
        claimed.add(eventId)
        prefs.edit().putStringSet(KEY_CLAIMED_EVENTS, claimed).apply()
        addCoins(rewardCoins)
        unlockSkinFromServer(rewardSkinId)
        return true
    }

    // --- Settings ---
    private fun detectDefaultGraphicsQuality(): GraphicsQuality {
        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
        val isLowRam = am?.isLowRamDevice == true
        val memClass = am?.memoryClass ?: 256
        val cores = Runtime.getRuntime().availableProcessors()
        return when {
            isLowRam || memClass <= 128 || cores <= 2 -> GraphicsQuality.LOW
            memClass < 256 || cores <= 4 -> GraphicsQuality.MEDIUM
            else -> GraphicsQuality.HIGH
        }
    }

    fun loadSettings(): GameSettings {
        val defaultQuality = detectDefaultGraphicsQuality()
        val storedQuality = prefs.getString(KEY_GRAPHICS, null)
        val quality = GraphicsQuality.entries.find { it.name == storedQuality } ?: defaultQuality
        val perf = PerformanceMode.entries.find { it.name == prefs.getString(KEY_PERFORMANCE, PerformanceMode.HIGH_FPS.name) } ?: PerformanceMode.HIGH_FPS
        val control = ControlMode.entries.find { it.name == prefs.getString(KEY_CONTROL_MODE, ControlMode.BOTH.name) } ?: ControlMode.BOTH
        val lang = AppLanguage.entries.find { it.name == prefs.getString(KEY_LANGUAGE, AppLanguage.FA.name) } ?: AppLanguage.FA
        return GameSettings(
            masterMuted = prefs.getBoolean(KEY_MASTER_MUTED, false),
            soundEnabled = prefs.getBoolean(KEY_SOUND, true),
            soundVolume = prefs.getFloat(KEY_SOUND_VOLUME, 0.85f).coerceIn(0f, 1f),
            musicEnabled = prefs.getBoolean(KEY_MUSIC, true),
            musicVolume = prefs.getFloat(KEY_MUSIC_VOLUME, 0.55f).coerceIn(0f, 1f),
            vibrationEnabled = prefs.getBoolean(KEY_VIBRATION, true),
            graphicsQuality = quality,
            performanceMode = perf,
            controlSensitivity = prefs.getFloat(KEY_SENSITIVITY, 0.72f).coerceIn(0.3f, 1.0f),
            controlMode = control,
            language = lang,
            serverUrl = prefs.getString(KEY_SERVER_URL, "") ?: ""
        )
    }

    fun saveSettings(settings: GameSettings) {
        prefs.edit()
            .putBoolean(KEY_MASTER_MUTED, settings.masterMuted)
            .putBoolean(KEY_SOUND, settings.soundEnabled)
            .putFloat(KEY_SOUND_VOLUME, settings.soundVolume.coerceIn(0f, 1f))
            .putBoolean(KEY_MUSIC, settings.musicEnabled)
            .putFloat(KEY_MUSIC_VOLUME, settings.musicVolume.coerceIn(0f, 1f))
            .putBoolean(KEY_VIBRATION, settings.vibrationEnabled)
            .putString(KEY_GRAPHICS, settings.graphicsQuality.name)
            .putString(KEY_PERFORMANCE, settings.performanceMode.name)
            .putFloat(KEY_SENSITIVITY, settings.controlSensitivity.coerceIn(0.3f, 1.0f))
            .putString(KEY_CONTROL_MODE, settings.controlMode.name)
            .putString(KEY_LANGUAGE, settings.language.name)
            .putString(KEY_SERVER_URL, settings.serverUrl.trim().take(200))
            .commit()
    }

    // --- Daily Missions ---
    private fun baseDailyMissions(): List<DailyMission> = listOf(
        DailyMission("m_food_100", MissionType.EAT_FOOD, "جمع‌آوری ۱۰۰ غذا", 100, 140),
        DailyMission("m_play_3", MissionType.PLAY_MATCHES, "انجام ۳ بازی کامل", 3, 120),
        DailyMission("m_len_500", MissionType.REACH_LENGTH, "رسیدن به طول ۵۰۰ مار", 500, 260),
        DailyMission("m_score_5000", MissionType.REACH_SCORE, "کسب ۵٬۰۰۰ امتیاز در یک بازی", 5000, 350),
        DailyMission("m_survive_300", MissionType.SURVIVE_SECONDS, "زنده ماندن به مدت ۵ دقیقه", 300, 180),
        DailyMission("m_coins_300", MissionType.COLLECT_COINS, "جمع‌آوری ۳۰۰ سکه", 300, 160),
        DailyMission("m_kills_3", MissionType.ELIMINATE_SNAKES, "حذف ۳ مار رقیب", 3, 220)
    )

    @Synchronized
    fun loadDailyMissions(dateKeyOverride: String? = null): List<DailyMission> {
        val activeDay = dateKeyOverride ?: todayKey()
        val storedDay = prefs.getString(KEY_MISSIONS_DAY, null)
        val defaults = baseDailyMissions()
        if (storedDay != activeDay) {
            saveDailyMissions(activeDay, defaults)
            return defaults
        }
        val raw = prefs.getString(KEY_MISSIONS_JSON, null) ?: return defaults
        return try {
            val arr = JSONArray(raw)
            val progressMap = HashMap<String, Pair<Int, Boolean>>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                progressMap[obj.optString("id")] = Pair(obj.optInt("progress", 0), obj.optBoolean("claimed", false))
            }
            defaults.map { m ->
                val saved = progressMap[m.id]
                if (saved != null) m.copy(progress = saved.first.coerceIn(0, m.target), claimed = saved.second) else m
            }
        } catch (_: Exception) {
            defaults
        }
    }

    @Synchronized
    fun recordMatchMissionProgress(
        foodEaten: Int, bestScoreInRun: Int, survivedSec: Int,
        coinsCollected: Int, eliminations: Int, maxLengthInRun: Int = 0,
        matchesPlayedDelta: Int = 1, dateKeyOverride: String? = null
    ): Int {
        val day = dateKeyOverride ?: todayKey()
        val current = loadDailyMissions(day)
        var newlyCompletedCount = 0
        val updated = current.map { m ->
            val wasDone = m.completed
            val next = when (m.type) {
                MissionType.EAT_FOOD -> m.progress + foodEaten.coerceAtLeast(0)
                MissionType.REACH_SCORE -> maxOf(m.progress, bestScoreInRun.coerceAtLeast(0))
                MissionType.SURVIVE_SECONDS -> m.progress + survivedSec.coerceAtLeast(0)
                MissionType.COLLECT_COINS -> m.progress + coinsCollected.coerceAtLeast(0)
                MissionType.ELIMINATE_SNAKES -> m.progress + eliminations.coerceAtLeast(0)
                MissionType.PLAY_MATCHES -> m.progress + matchesPlayedDelta.coerceAtLeast(0)
                MissionType.REACH_LENGTH -> maxOf(m.progress, maxLengthInRun.coerceAtLeast(0))
            }.coerceIn(0, m.target)
            if (!wasDone && next >= m.target) newlyCompletedCount++
            m.copy(progress = next)
        }
        saveDailyMissions(day, updated)
        return newlyCompletedCount
    }

    @Synchronized
    fun claimMissionReward(missionId: String, dateKeyOverride: String? = null): Int {
        val day = dateKeyOverride ?: todayKey()
        val current = loadDailyMissions(day)
        val target = current.find { it.id == missionId } ?: return 0
        if (!target.completed || target.claimed) return 0
        saveDailyMissions(day, current.map { if (it.id == missionId) it.copy(claimed = true) else it })
        addCoins(target.rewardCoins)
        return target.rewardCoins
    }

    private fun saveDailyMissions(day: String, list: List<DailyMission>) {
        val arr = JSONArray()
        for (m in list) {
            arr.put(JSONObject().apply {
                put("id", m.id); put("progress", m.progress); put("claimed", m.claimed)
            })
        }
        prefs.edit().putString(KEY_MISSIONS_DAY, day).putString(KEY_MISSIONS_JSON, arr.toString()).commit()
    }

    // --- Cumulative Player Statistics & Duplicate-Guarded Match Recording ---
    fun loadPlayerStats(): PlayerStats {
        val raw = prefs.getString(KEY_PLAYER_STATS_JSON, null)
        val fallbackBestScore = loadBestScore()
        val fallbackBestLen = loadBestLength()
        val fallbackMatches = loadGamesPlayed()
        if (raw.isNullOrBlank()) {
            return PlayerStats(
                totalMatches = fallbackMatches,
                totalVictories = loadHistory().count { it.rank == 1 },
                highestScore = fallbackBestScore,
                longestSnake = fallbackBestLen,
                totalFoodCollected = 0,
                totalCoinsEarned = 0,
                totalScoreAccumulated = loadHistory().sumOf { it.score.toLong() },
                totalEliminations = 0
            )
        }
        return try {
            val o = JSONObject(raw)
            PlayerStats(
                totalMatches = maxOf(o.optInt("totalMatches", 0), fallbackMatches),
                totalVictories = o.optInt("totalVictories", 0).coerceAtLeast(0),
                highestScore = maxOf(o.optInt("highestScore", 0), fallbackBestScore),
                longestSnake = maxOf(o.optInt("longestSnake", 0), fallbackBestLen),
                totalFoodCollected = o.optInt("totalFoodCollected", 0).coerceAtLeast(0),
                totalCoinsEarned = o.optInt("totalCoinsEarned", 0).coerceAtLeast(0),
                totalScoreAccumulated = o.optLong("totalScoreAccumulated", 0L).coerceAtLeast(0L),
                totalEliminations = o.optInt("totalEliminations", 0).coerceAtLeast(0)
            )
        } catch (_: Exception) {
            PlayerStats(totalMatches = fallbackMatches, highestScore = fallbackBestScore, longestSnake = fallbackBestLen)
        }
    }

    private fun savePlayerStats(stats: PlayerStats) {
        val o = JSONObject().apply {
            put("totalMatches", stats.totalMatches)
            put("totalVictories", stats.totalVictories)
            put("highestScore", stats.highestScore)
            put("longestSnake", stats.longestSnake)
            put("totalFoodCollected", stats.totalFoodCollected)
            put("totalCoinsEarned", stats.totalCoinsEarned)
            put("totalScoreAccumulated", stats.totalScoreAccumulated)
            put("totalEliminations", stats.totalEliminations)
        }
        prefs.edit().putString(KEY_PLAYER_STATS_JSON, o.toString()).commit()
    }

    @Synchronized
    fun hasSubmittedMatch(matchId: String): Boolean {
        if (matchId.isBlank()) return false
        val raw = prefs.getStringSet(KEY_SUBMITTED_MATCH_IDS, emptySet()) ?: emptySet()
        return raw.contains(matchId)
    }

    @Synchronized
    fun recordMatchStatsOnce(
        matchId: String,
        score: Int,
        maxLength: Int,
        rank: Int,
        coinsEarned: Int,
        foodCollected: Int,
        eliminations: Int
    ): Int {
        if (matchId.isNotBlank() && hasSubmittedMatch(matchId)) return 0
        val beforeUnlocked = loadAchievements().count { it.unlocked }
        val prev = loadPlayerStats()
        val updated = prev.copy(
            totalMatches = prev.totalMatches + 1,
            totalVictories = prev.totalVictories + if (rank == 1) 1 else 0,
            highestScore = maxOf(prev.highestScore, score.coerceAtLeast(0)),
            longestSnake = maxOf(prev.longestSnake, maxLength.coerceAtLeast(0)),
            totalFoodCollected = (prev.totalFoodCollected.toLong() + foodCollected.coerceAtLeast(0)).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            totalCoinsEarned = (prev.totalCoinsEarned.toLong() + coinsEarned.coerceAtLeast(0)).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            totalScoreAccumulated = prev.totalScoreAccumulated + score.coerceAtLeast(0).toLong(),
            totalEliminations = (prev.totalEliminations.toLong() + eliminations.coerceAtLeast(0)).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        )
        savePlayerStats(updated)
        if (matchId.isNotBlank()) {
            val ids = (prefs.getStringSet(KEY_SUBMITTED_MATCH_IDS, emptySet()) ?: emptySet()).toMutableSet()
            ids.add(matchId)
            val trimmed = if (ids.size > 100) ids.toList().takeLast(100).toSet() else ids
            prefs.edit().putStringSet(KEY_SUBMITTED_MATCH_IDS, trimmed).commit()
        }
        val afterUnlocked = loadAchievements().count { it.unlocked }
        return (afterUnlocked - beforeUnlocked).coerceAtLeast(0)
    }

    // --- Permanent Achievements System ---
    fun loadClaimedAchievements(): Set<String> =
        prefs.getStringSet(KEY_CLAIMED_ACHIEVEMENTS, emptySet())?.toSet() ?: emptySet()

    fun loadAchievements(): List<Achievement> {
        val stats = loadPlayerStats()
        val claimed = loadClaimedAchievements()
        val defs = listOf(
            Achievement("ach_first_match", "اولین بازی", "اولین مسابقه خود را به پایان برسانید", 1, 100, stats.totalMatches),
            Achievement("ach_first_victory", "اولین پیروزی", "در یک مسابقه به رتبه اول برسید", 1, 200, stats.totalVictories),
            Achievement("ach_len_500", "مار عظیم", "طول مار را به ۵۰۰ برسانید", 500, 250, stats.longestSnake),
            Achievement("ach_len_1000", "غول مارستان", "طول مار را به ۱٬۰۰۰ برسانید", 1000, 500, stats.longestSnake),
            Achievement("ach_food_1000", "اشتهای بی‌نهایت", "مجموعاً ۱٬۰۰۰ غذا جمع‌آوری کنید", 1000, 300, stats.totalFoodCollected),
            Achievement("ach_matches_100", "کهنه‌کار میدان", "۱۰۰ مسابقه کامل انجام دهید", 100, 600, stats.totalMatches),
            Achievement("ach_points_100k", "اسطوره امتیاز", "مجموعاً ۱۰۰٬۰۰۰ امتیاز کسب کنید", 100_000, 1000, stats.totalScoreAccumulated.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()),
            Achievement("ach_kills_10", "شکارچی ماهر", "مجموعاً ۱۰ مار رقیب را حذف کنید", 10, 250, stats.totalEliminations)
        )
        return defs.map { it.copy(claimed = claimed.contains(it.id)) }
    }

    @Synchronized
    fun claimAchievementReward(achievementId: String): Int {
        val target = loadAchievements().find { it.id == achievementId } ?: return 0
        if (!target.unlocked || target.claimed) return 0
        val claimed = loadClaimedAchievements().toMutableSet()
        if (!claimed.add(achievementId)) return 0
        prefs.edit().putStringSet(KEY_CLAIMED_ACHIEVEMENTS, claimed).commit()
        addCoins(target.rewardCoins)
        return target.rewardCoins
    }

    // --- High Scores ---
    fun loadBestScore(): Int = prefs.getInt(KEY_BEST_SCORE, 0)
    fun loadBestLength(): Int = prefs.getInt(KEY_BEST_LENGTH, 0)
    fun loadGamesPlayed(): Int = prefs.getInt(KEY_GAMES_PLAYED, 0)

    fun loadHistory(): List<HighScoreEntry> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                HighScoreEntry(
                    obj.optLong("id", i.toLong()), obj.optString("nickname", DEFAULT_NICKNAME),
                    obj.optInt("score", 0), obj.optInt("maxLength", 0),
                    obj.optInt("rank", 1), obj.optString("skinId", DEFAULT_SKIN_ID),
                    obj.optLong("timestampMs", 0L)
                )
            }.sortedByDescending { it.score }
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun recordGameResult(nickname: String, score: Int, maxLength: Int, rank: Int, skinId: String): Boolean {
        val prevBest = loadBestScore()
        val prevBestLength = loadBestLength()
        val gamesPlayed = loadGamesPlayed() + 1
        val isNewRecord = score > prevBest && score > 0
        val current = loadHistory().toMutableList()
        current.add(HighScoreEntry(System.currentTimeMillis(), nickname, score, maxLength, rank, skinId, System.currentTimeMillis()))
        val json = JSONArray()
        current.sortedByDescending { it.score }.take(20).forEach { e ->
            json.put(JSONObject().apply {
                put("id", e.id); put("nickname", e.nickname); put("score", e.score)
                put("maxLength", e.maxLength); put("rank", e.rank)
                put("skinId", e.skinId); put("timestampMs", e.timestampMs)
            })
        }
        prefs.edit()
            .putInt(KEY_BEST_SCORE, maxOf(prevBest, score))
            .putInt(KEY_BEST_LENGTH, maxOf(prevBestLength, maxLength))
            .putInt(KEY_GAMES_PLAYED, gamesPlayed)
            .putString(KEY_HISTORY, json.toString())
            .apply()
        return isNewRecord
    }

    fun clearRecordsOnly() {
        prefs.edit().remove(KEY_BEST_SCORE).remove(KEY_BEST_LENGTH).remove(KEY_GAMES_PLAYED).remove(KEY_HISTORY).apply()
    }

    companion object {
        private const val PREFS_NAME = "marstan_local_prefs"
        private const val KEY_NICKNAME = "nickname"
        private const val KEY_COINS = "coins_balance"
        private const val KEY_UNLOCKED_SKINS = "unlocked_skin_ids"
        private const val KEY_SKIN_ID = "selected_skin_id"
        private const val KEY_PURCHASES = "verified_purchase_ledger"
        private const val KEY_DAILY_LAST_DAY = "daily_reward_last_day"
        private const val KEY_DAILY_STREAK = "daily_reward_streak"
        private const val KEY_CLAIMED_EVENTS = "claimed_seasonal_events"
        private const val KEY_MASTER_MUTED = "audio_master_muted"
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_SOUND_VOLUME = "sound_volume"
        private const val KEY_MUSIC = "music_enabled"
        private const val KEY_MUSIC_VOLUME = "music_volume"
        private const val KEY_VIBRATION = "vibration_enabled"
        private const val KEY_GRAPHICS = "graphics_quality"
        private const val KEY_PERFORMANCE = "performance_mode"
        private const val KEY_SENSITIVITY = "control_sensitivity"
        private const val KEY_CONTROL_MODE = "control_mode"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_SERVER_URL = "online_server_url"
        private const val KEY_MISSIONS_DAY = "daily_missions_day"
        private const val KEY_MISSIONS_JSON = "daily_missions_json"
        private const val KEY_PLAYER_STATS_JSON = "player_cumulative_stats_json"
        private const val KEY_CLAIMED_ACHIEVEMENTS = "claimed_achievement_ids"
        private const val KEY_SUBMITTED_MATCH_IDS = "submitted_match_ids"
        private const val KEY_BEST_SCORE = "best_score"
        private const val KEY_BEST_LENGTH = "best_length"
        private const val KEY_GAMES_PLAYED = "games_played"
        private const val KEY_HISTORY = "score_history"
        const val DEFAULT_NICKNAME = "بازیکن"
        const val DEFAULT_SKIN_ID = "persian_emerald"
        const val INITIAL_COINS = 300

        /** The 4 original free starter skins that remain unlocked for every player. */
        val FREE_STARTER_SKIN_IDS: Set<String> = setOf(
            DEFAULT_SKIN_ID,
            "red_white_candy",
            "rainbow_classic",
            "romantic_pink"
        )

        /** All 34 reference skins (15 from Image 1 + 19 from Image 2) in the permanent catalog. */
        val NEW_REFERENCE_SKIN_IDS: Set<String> = setOf(
            // Image 1 (15)
            "white_cat_snake",
            "golden_lion_snake",
            "tiger_beast_snake",
            "cute_dog_snake",
            "black_ninja_snake",
            "blue_warrior_snake",
            "zombie_snake",
            "ice_crystal_snake",
            "fire_dragon_snake",
            "pink_cat_snake",
            "robotic_snake",
            "green_crocodile_snake",
            "rainbow_beads_snake",
            "cow_snake",
            "ice_creature_snake",
            // Image 2 (19)
            "cosmic_axolotl_snake",
            "emerald_heart_worm",
            "shadow_googly_worm",
            "cyan_angry_worm",
            "lime_bigeye_worm",
            "flame_black_cat_snake",
            "cyber_masked_cat_snake",
            "takoyaki_octopus_snake",
            "storm_husky_snake",
            "kitsune_white_fox_snake",
            "royal_red_mouse_snake",
            "warrior_boar_snake",
            "pixel_blue_cobra_snake",
            "neon_lightbeam_snake",
            "synthwave_car_snake",
            "fluffy_panda_snake",
            "solar_phoenix_snake",
            "tropical_macaw_snake",
            "fluffy_bunny_snake"
        )
    }
}
