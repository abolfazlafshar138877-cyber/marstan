package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.billing.MyketBillingManager
import com.example.billing.PurchaseState
import com.example.data.Achievement
import com.example.data.AppScreen
import com.example.data.CoinPackage
import com.example.data.DailyMission
import com.example.data.GameMode
import com.example.data.GamePreferences
import com.example.data.GameSettings
import com.example.data.GlobalLeaderboardEntry
import com.example.data.HighScoreEntry
import com.example.data.HudSnapshot
import com.example.data.PlayerStats
import com.example.data.PurchaseRecord
import com.example.data.SeasonalEvent
import com.example.data.ShopCatalog
import com.example.game.GameEngine
import com.example.game.GameRenderer
import com.example.game.SnakeSkins
import com.example.network.OnlineGameClient
import com.example.network.OnlineLobbyState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MarstanUiState(
    val currentScreen: AppScreen = AppScreen.MAIN_MENU,
    val nickname: String = GamePreferences.DEFAULT_NICKNAME,
    val coins: Int = GamePreferences.INITIAL_COINS,
    val unlockedSkins: Set<String> = setOf(GamePreferences.DEFAULT_SKIN_ID),
    val selectedSkinId: String = GamePreferences.DEFAULT_SKIN_ID,
    val settings: GameSettings = GameSettings(),
    val missions: List<DailyMission> = emptyList(),
    val achievements: List<Achievement> = emptyList(),
    val playerStats: PlayerStats = PlayerStats(),
    val playerGlobalRank: Int? = null,
    val bestScore: Int = 0,
    val bestLength: Int = 0,
    val gamesPlayed: Int = 0,
    val history: List<HighScoreEntry> = emptyList(),
    val globalLeaderboard: List<GlobalLeaderboardEntry> = emptyList(),
    val weeklyLeaderboard: List<GlobalLeaderboardEntry> = emptyList(),
    val leaderboardOnlineOk: Boolean = false,
    val leaderboardLoading: Boolean = false,
    val onlineLobby: OnlineLobbyState = OnlineLobbyState(),
    val shopMessage: String? = null,
    val dailyRewardStreak: Int = 0,
    val canClaimDailyReward: Boolean = false,
    val nextDailyRewardDay: Int = 1,
    val claimedEvents: Set<String> = emptySet(),
    val coinPackages: List<CoinPackage> = ShopCatalog.defaultCoinPackages,
    val purchaseHistory: List<PurchaseRecord> = emptyList(),
    val billingState: PurchaseState = PurchaseState.Disabled,
    val hud: HudSnapshot = HudSnapshot()
)

class MarstanViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = GamePreferences(application)
    val soundEngine = SoundEngine(application)
    val gameEngine = GameEngine(soundEngine)
    val gameRenderer = GameRenderer(application)

    private var lastServerDate: String? = null

    val onlineClient = OnlineGameClient(
        gameEngine = gameEngine,
        onServerEconomySync = { serverCoins, serverUnlocked, serverDate ->
            lastServerDate = serverDate.ifEmpty { null }
            prefs.setCoinsFromServer(serverCoins)
            serverUnlocked.forEach { prefs.unlockSkinFromServer(it) }
            _uiState.update {
                it.copy(
                    coins = prefs.loadCoins(),
                    unlockedSkins = prefs.loadUnlockedSkins(),
                    missions = prefs.loadDailyMissions(lastServerDate)
                )
            }
        }
    )

    val myketBillingManager = MyketBillingManager {
        val ws = _uiState.value.settings.serverUrl.trim()
        when {
            ws.startsWith("wss://") -> "https://" + ws.removePrefix("wss://").trimEnd('/')
            ws.startsWith("ws://") -> "http://" + ws.removePrefix("ws://").trimEnd('/')
            else -> null
        }
    }

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<MarstanUiState> = _uiState.asStateFlow()

    init {
        applySettingsToEngine(_uiState.value.settings)
        gameEngine.onOnlineInput = { angle, boosting ->
            onlineClient.sendInput(angle, boosting)
        }
        gameEngine.onOnlineActivateFoodMagnet = {
            onlineClient.sendActivateFoodMagnet()
        }
        gameEngine.onGameOver = { matchId, score, maxLength, rank, coinsEarned, foodEaten, survivedSec, eliminations, mode ->
            val state = _uiState.value
            val alreadySubmitted = prefs.hasSubmittedMatch(matchId)
            val isNewRecord = if (!alreadySubmitted) {
                prefs.recordGameResult(
                    nickname = state.nickname,
                    score = score,
                    maxLength = maxLength,
                    rank = rank,
                    skinId = state.selectedSkinId
                )
            } else {
                false
            }
            // Persist coins only from offline runs here; online coins come authoritatively from server
            if (!alreadySubmitted && mode == GameMode.OFFLINE && coinsEarned > 0) {
                prefs.addCoins(coinsEarned)
            }
            val newlyUnlockedAchievements = prefs.recordMatchStatsOnce(
                matchId = matchId,
                score = score,
                maxLength = maxLength,
                rank = rank,
                coinsEarned = coinsEarned,
                foodCollected = foodEaten,
                eliminations = eliminations
            )
            val newlyCompleted = if (!alreadySubmitted) {
                prefs.recordMatchMissionProgress(
                    foodEaten = foodEaten,
                    bestScoreInRun = score,
                    survivedSec = survivedSec,
                    coinsCollected = coinsEarned,
                    eliminations = eliminations,
                    maxLengthInRun = maxLength,
                    matchesPlayedDelta = 1,
                    dateKeyOverride = lastServerDate
                )
            } else {
                0
            }
            if (newlyUnlockedAchievements > 0) {
                soundEngine.playAchievement()
            } else if (newlyCompleted > 0) {
                soundEngine.playMissionComplete()
            }
            refreshProgression()
            Triple(isNewRecord, newlyCompleted, newlyUnlockedAchievements)
        }

        // Observe real WebSocket lobby state changes
        viewModelScope.launch {
            onlineClient.lobbyState.collect { lobby ->
                val enterGame = lobby.inMatch && _uiState.value.currentScreen == AppScreen.ONLINE_LOBBY
                _uiState.update {
                    it.copy(
                        onlineLobby = lobby,
                        currentScreen = if (enterGame) AppScreen.PLAYING else it.currentScreen
                    )
                }
            }
        }
        viewModelScope.launch {
            myketBillingManager.purchaseState.collect { bs ->
                _uiState.update { it.copy(billingState = bs) }
            }
        }
    }

    private fun loadInitialState(): MarstanUiState {
        return MarstanUiState(
            currentScreen = AppScreen.MAIN_MENU,
            nickname = prefs.loadNickname(),
            coins = prefs.loadCoins(),
            unlockedSkins = prefs.loadUnlockedSkins(),
            selectedSkinId = prefs.loadSelectedSkinId(),
            settings = prefs.loadSettings(),
            missions = prefs.loadDailyMissions(),
            achievements = prefs.loadAchievements(),
            playerStats = prefs.loadPlayerStats(),
            bestScore = prefs.loadBestScore(),
            bestLength = prefs.loadBestLength(),
            gamesPlayed = prefs.loadGamesPlayed(),
            history = prefs.loadHistory(),
            dailyRewardStreak = prefs.loadDailyRewardStreak(),
            canClaimDailyReward = prefs.canClaimDailyReward(),
            nextDailyRewardDay = prefs.nextDailyRewardDay(),
            claimedEvents = prefs.loadClaimedEvents(),
            purchaseHistory = prefs.loadPurchaseHistory(),
            billingState = myketBillingManager.purchaseState.value
        )
    }

    private fun applySettingsToEngine(settings: GameSettings) {
        soundEngine.masterMuted = settings.masterMuted
        soundEngine.soundEnabled = settings.soundEnabled
        soundEngine.soundVolume = settings.soundVolume
        soundEngine.musicEnabled = settings.musicEnabled
        soundEngine.musicVolume = settings.musicVolume
        soundEngine.vibrationEnabled = settings.vibrationEnabled
        gameEngine.graphicsQuality = settings.graphicsQuality
        gameEngine.controlSensitivity = settings.controlSensitivity
    }

    private fun refreshProgression() {
        _uiState.update {
            it.copy(
                coins = prefs.loadCoins(),
                unlockedSkins = prefs.loadUnlockedSkins(),
                selectedSkinId = prefs.loadSelectedSkinId(),
                missions = prefs.loadDailyMissions(lastServerDate),
                achievements = prefs.loadAchievements(),
                playerStats = prefs.loadPlayerStats(),
                bestScore = prefs.loadBestScore(),
                bestLength = prefs.loadBestLength(),
                gamesPlayed = prefs.loadGamesPlayed(),
                history = prefs.loadHistory(),
                dailyRewardStreak = prefs.loadDailyRewardStreak(),
                canClaimDailyReward = prefs.canClaimDailyReward(lastServerDate),
                nextDailyRewardDay = prefs.nextDailyRewardDay(lastServerDate),
                claimedEvents = prefs.loadClaimedEvents(),
                purchaseHistory = prefs.loadPurchaseHistory()
            )
        }
    }

    fun navigateTo(screen: AppScreen) {
        val prev = _uiState.value.currentScreen
        when {
            screen == AppScreen.MAIN_MENU && prev != AppScreen.MAIN_MENU && prev != AppScreen.PLAYING -> soundEngine.playMenuClose()
            screen != AppScreen.MAIN_MENU && screen != AppScreen.PLAYING && prev == AppScreen.MAIN_MENU -> soundEngine.playMenuOpen()
            else -> soundEngine.playButton()
        }
        if (screen == AppScreen.MAIN_MENU && prev == AppScreen.PLAYING) {
            if (gameEngine.gameMode == GameMode.ONLINE) {
                onlineClient.leaveMatch()
            }
            gameEngine.startMenuDemo()
        }
        if (screen == AppScreen.BEST_SCORES || screen == AppScreen.PROFILE) {
            fetchOnlineLeaderboards()
        }
        _uiState.update { it.copy(currentScreen = screen, shopMessage = null) }
    }

    fun updateNickname(name: String) {
        val filtered = name.take(16)
        _uiState.update { it.copy(nickname = filtered) }
        prefs.saveNickname(filtered)
    }

    fun buySkinWithCoins(skinId: String): Boolean {
        val skin = SnakeSkins.ALL.find { it.id == skinId } ?: return false
        val unlocked = prefs.loadUnlockedSkins()
        if (unlocked.contains(skinId)) {
            soundEngine.playPurchaseFailed()
            _uiState.update { it.copy(shopMessage = "این پوسته قبلاً خریداری شده است.") }
            return false
        }
        val balance = prefs.loadCoins()
        if (balance < skin.price) {
            soundEngine.playPurchaseFailed()
            soundEngine.vibrateLight()
            _uiState.update { it.copy(shopMessage = "سکه کافی نیست!") }
            return false
        }
        val success = prefs.purchaseSkin(skin.id, skin.price)
        return if (success) {
            soundEngine.playPurchaseSuccess()
            _uiState.update {
                it.copy(
                    coins = prefs.loadCoins(),
                    unlockedSkins = prefs.loadUnlockedSkins(),
                    selectedSkinId = skin.id,
                    shopMessage = "پوسته با موفقیت خریداری شد!"
                )
            }
            true
        } else {
            soundEngine.playPurchaseFailed()
            soundEngine.vibrateLight()
            _uiState.update { it.copy(shopMessage = "سکه کافی نیست!") }
            false
        }
    }

    fun selectOrBuySkin(skinId: String) {
        val skin = SnakeSkins.ALL.find { it.id == skinId } ?: return
        val unlocked = prefs.loadUnlockedSkins()
        if (unlocked.contains(skin.id)) {
            soundEngine.playButton()
            soundEngine.vibrateLight()
            prefs.saveSelectedSkinId(skin.id)
            _uiState.update { it.copy(selectedSkinId = skin.id, shopMessage = null) }
        } else {
            buySkinWithCoins(skin.id)
        }
    }

    fun clearShopMessage() {
        _uiState.update { it.copy(shopMessage = null) }
    }

    fun claimMission(missionId: String) {
        val earned = prefs.claimMissionReward(missionId, lastServerDate)
        if (earned > 0) {
            soundEngine.playMissionComplete()
            refreshProgression()
        }
    }

    fun claimAchievement(achievementId: String) {
        val earned = prefs.claimAchievementReward(achievementId)
        if (earned > 0) {
            soundEngine.playAchievement()
            refreshProgression()
        }
    }

    fun equipOwnedSkin(skinId: String) {
        if (!prefs.loadUnlockedSkins().contains(skinId)) return
        soundEngine.playButton()
        soundEngine.vibrateLight()
        prefs.saveSelectedSkinId(skinId)
        _uiState.update { it.copy(selectedSkinId = skinId) }
    }

    fun claimDailyReward() {
        val reward = prefs.claimDailyLoginReward(lastServerDate)
        if (reward > 0) {
            soundEngine.playMissionComplete()
            soundEngine.vibrateLight()
            refreshProgression()
        }
    }

    fun claimSeasonalEvent(event: SeasonalEvent) {
        val ok = prefs.claimSeasonalEvent(
            eventId = event.id,
            requiredScore = event.targetScore,
            rewardCoins = event.rewardCoins,
            rewardSkinId = event.rewardSkinId
        )
        if (ok) {
            soundEngine.playMissionComplete()
            soundEngine.vibrateLight()
            refreshProgression()
        }
    }

    fun initiateCoinPurchase(pack: CoinPackage) {
        myketBillingManager.startCoinPurchase(pack) { orderId, coins, priceToman ->
            if (prefs.recordVerifiedCoinPurchase(orderId, pack.productId, coins, priceToman)) {
                soundEngine.playMissionComplete()
                refreshProgression()
            }
        }
    }

    fun activateAbility() {
        if (gameEngine.activatePlayerAbility()) {
            soundEngine.vibrateLight()
            _uiState.update { it.copy(hud = gameEngine.buildHudSnapshot()) }
        }
    }

    fun activateFoodMagnet() {
        if (gameEngine.activateFoodMagnet()) {
            soundEngine.vibrateLight()
            _uiState.update { it.copy(hud = gameEngine.buildHudSnapshot()) }
        }
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        val updated = transform(_uiState.value.settings)
        prefs.saveSettings(updated)
        applySettingsToEngine(updated)
        _uiState.update { it.copy(settings = updated) }
    }

    fun startOfflineGame() {
        soundEngine.playButton()
        soundEngine.vibrateLight()
        if (gameEngine.gameMode == GameMode.ONLINE || _uiState.value.onlineLobby.inMatch) {
            onlineClient.leaveMatch()
        }
        val state = _uiState.value
        val cleanedName = state.nickname.trim().ifEmpty { GamePreferences.DEFAULT_NICKNAME }
        prefs.saveNickname(cleanedName)
        val skin = SnakeSkins.byId(state.selectedSkinId)
        gameEngine.startOfflineMatch(cleanedName, skin)
        _uiState.update {
            it.copy(
                nickname = cleanedName,
                currentScreen = AppScreen.PLAYING,
                hud = gameEngine.buildHudSnapshot()
            )
        }
    }

    fun restartCurrentMatch() {
        if (gameEngine.gameMode == GameMode.ONLINE) {
            onlineClient.requestQuickMatch()
        } else {
            startOfflineGame()
        }
    }

    fun connectOnline(url: String) {
        val state = _uiState.value
        updateSettings { it.copy(serverUrl = url.trim()) }
        onlineClient.connect(url.trim(), state.nickname, state.selectedSkinId)
    }

    fun disconnectOnline() {
        onlineClient.disconnect()
    }

    fun quickMatchOnline() {
        soundEngine.playButton()
        onlineClient.requestQuickMatch()
    }

    fun createOnlineRoom() {
        soundEngine.playButton()
        onlineClient.requestCreateRoom()
    }

    fun joinOnlineRoom(code: String) {
        soundEngine.playButton()
        onlineClient.requestJoinRoom(code)
    }

    fun fetchOnlineLeaderboards() {
        val url = _uiState.value.settings.serverUrl.trim()
        if (url.isEmpty()) {
            _uiState.update { it.copy(leaderboardOnlineOk = false, leaderboardLoading = false, playerGlobalRank = null) }
            return
        }
        _uiState.update { it.copy(leaderboardLoading = true) }
        onlineClient.fetchLeaderboard(url, "all") { list, ok ->
            val currentName = _uiState.value.nickname.trim()
            val matchedRank = if (ok && currentName.isNotEmpty()) {
                list.firstOrNull { it.nickname == currentName }?.rank
            } else {
                null
            }
            _uiState.update {
                it.copy(
                    globalLeaderboard = list,
                    playerGlobalRank = matchedRank,
                    leaderboardOnlineOk = ok,
                    leaderboardLoading = false
                )
            }
        }
        onlineClient.fetchLeaderboard(url, "weekly") { list, ok ->
            _uiState.update {
                it.copy(weeklyLeaderboard = list, leaderboardOnlineOk = it.leaderboardOnlineOk || ok)
            }
        }
    }

    fun togglePause() {
        soundEngine.playButton()
        gameEngine.isPaused = !gameEngine.isPaused
        _uiState.update { it.copy(hud = gameEngine.buildHudSnapshot()) }
    }

    fun setPaused(paused: Boolean) {
        if (_uiState.value.currentScreen == AppScreen.PLAYING &&
            gameEngine.gameMode == GameMode.OFFLINE &&
            gameEngine.gameOverStats == null
        ) {
            gameEngine.isPaused = paused
            _uiState.update { it.copy(hud = gameEngine.buildHudSnapshot()) }
        }
    }

    fun pushHudSnapshot() {
        _uiState.update { it.copy(hud = gameEngine.buildHudSnapshot()) }
    }

    fun clearAllRecords() {
        soundEngine.playButton()
        prefs.clearRecordsOnly()
        refreshProgression()
    }

    override fun onCleared() {
        super.onCleared()
        onlineClient.release()
        soundEngine.release()
    }
}
