package com.example

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppScreen
import com.example.ui.MarstanViewModel
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.DailyMissionsScreen
import com.example.ui.screens.DailyRewardsScreen
import com.example.ui.screens.GamePlayScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.OnlineLobbyScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SeasonalEventsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.screens.SkinSelectionScreen
import com.example.ui.theme.ArenaDeep
import com.example.ui.theme.MarstanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(ArenaDeep.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(ArenaDeep.toArgb())
        )
        setContent {
            MarstanTheme {
                val vm: MarstanViewModel = viewModel()
                val state by vm.uiState.collectAsStateWithLifecycle()
                val lifecycleOwner = LocalLifecycleOwner.current

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_PAUSE) {
                            vm.setPaused(true)
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                Box(modifier = Modifier.fillMaxSize().background(ArenaDeep)) {
                    AnimatedContent(
                        targetState = state.currentScreen,
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(240)) + scaleIn(
                                initialScale = 0.97f,
                                animationSpec = tween(240)
                            )) togetherWith fadeOut(animationSpec = tween(180))
                        },
                        label = "marstan_screen_transition"
                    ) { screen ->
                        when (screen) {
                            AppScreen.MAIN_MENU -> MainMenuScreen(
                                state = state,
                                engine = vm.gameEngine,
                                renderer = vm.gameRenderer,
                                onNicknameChange = vm::updateNickname,
                                onEquipOwnedSkin = vm::equipOwnedSkin,
                                onStartOffline = vm::startOfflineGame,
                                onNavigate = vm::navigateTo
                            )

                            AppScreen.ONLINE_LOBBY -> OnlineLobbyScreen(
                                state = state,
                                onConnect = vm::connectOnline,
                                onDisconnect = vm::disconnectOnline,
                                onQuickMatch = vm::quickMatchOnline,
                                onCreateRoom = vm::createOnlineRoom,
                                onJoinRoom = vm::joinOnlineRoom,
                                onBack = { vm.navigateTo(AppScreen.MAIN_MENU) }
                            )

                            AppScreen.SHOP -> ShopScreen(
                                state = state,
                                onInitiateCoinPurchase = vm::initiateCoinPurchase,
                                onBack = { vm.navigateTo(AppScreen.MAIN_MENU) }
                            )

                            AppScreen.SKIN_SELECT -> SkinSelectionScreen(
                                state = state,
                                renderer = vm.gameRenderer,
                                onEquipOwnedSkin = vm::equipOwnedSkin,
                                onBuySkin = vm::buySkinWithCoins,
                                onClearMessage = vm::clearShopMessage,
                                onBack = { vm.navigateTo(AppScreen.MAIN_MENU) }
                            )

                            AppScreen.DAILY_REWARDS -> DailyRewardsScreen(
                                state = state,
                                onClaim = vm::claimDailyReward,
                                onBack = { vm.navigateTo(AppScreen.MAIN_MENU) }
                            )

                            AppScreen.DAILY_MISSIONS -> DailyMissionsScreen(
                                state = state,
                                onClaimMission = vm::claimMission,
                                onBack = { vm.navigateTo(AppScreen.MAIN_MENU) }
                            )

                            AppScreen.ACHIEVEMENTS -> AchievementsScreen(
                                state = state,
                                onClaimAchievement = vm::claimAchievement,
                                onBack = { vm.navigateTo(AppScreen.MAIN_MENU) }
                            )

                            AppScreen.PROFILE -> ProfileScreen(
                                state = state,
                                renderer = vm.gameRenderer,
                                onNicknameChange = vm::updateNickname,
                                onOpenSkins = { vm.navigateTo(AppScreen.SKIN_SELECT) },
                                onOpenAchievements = { vm.navigateTo(AppScreen.ACHIEVEMENTS) },
                                onBack = { vm.navigateTo(AppScreen.MAIN_MENU) }
                            )

                            AppScreen.SEASONAL_EVENTS -> SeasonalEventsScreen(
                                state = state,
                                renderer = vm.gameRenderer,
                                onClaimEvent = vm::claimSeasonalEvent,
                                onBack = { vm.navigateTo(AppScreen.MAIN_MENU) }
                            )

                            AppScreen.BEST_SCORES -> LeaderboardScreen(
                                state = state,
                                onRefreshOnline = vm::fetchOnlineLeaderboards,
                                onClearRecords = vm::clearAllRecords,
                                onBack = { vm.navigateTo(AppScreen.MAIN_MENU) }
                            )

                            AppScreen.SETTINGS -> SettingsScreen(
                                settings = state.settings,
                                onUpdateSettings = vm::updateSettings,
                                onClearRecords = vm::clearAllRecords,
                                onOpenAbout = { vm.navigateTo(AppScreen.ABOUT) },
                                onBack = { vm.navigateTo(AppScreen.MAIN_MENU) }
                            )

                            AppScreen.ABOUT -> AboutScreen(
                                onBack = { vm.navigateTo(AppScreen.MAIN_MENU) }
                            )

                            AppScreen.PLAYING -> GamePlayScreen(
                                state = state,
                                engine = vm.gameEngine,
                                renderer = vm.gameRenderer,
                                onHudTick = vm::pushHudSnapshot,
                                onTogglePause = vm::togglePause,
                                onActivateAbility = vm::activateAbility,
                                onActivateFoodMagnet = vm::activateFoodMagnet,
                                onRestart = vm::restartCurrentMatch,
                                onViewRecords = { vm.navigateTo(AppScreen.BEST_SCORES) },
                                onReturnToMenu = { vm.navigateTo(AppScreen.MAIN_MENU) }
                            )
                        }
                    }
                }
            }
        }
    }
}
