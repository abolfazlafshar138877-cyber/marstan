package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppScreen
import com.example.game.GameEngine
import com.example.game.GameRenderer
import com.example.game.SnakeSkins
import com.example.ui.MarstanUiState
import com.example.ui.components.GoldenCrownGraphic
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.min

private const val REF_ASPECT = 1672f / 941f

/**
 * Main Menu preserving the exact user-provided reference artwork (with the stray extra diamond
 * dot above "ن" cleanly removed so "مارستان" reads correctly and sharply).
 *
 * Every button, icon, card, and arrow is wired to a real, pixel-locked interactive hit target
 * with ripple + neon press feedback, and dynamic fields (nickname, level/XP, coins, alert badge,
 * and live equipped skin preview) update from real game state.
 */
@Composable
fun MainMenuScreen(
    state: MarstanUiState,
    engine: GameEngine,
    renderer: GameRenderer,
    onNicknameChange: (String) -> Unit,
    onEquipOwnedSkin: (String) -> Unit = {},
    onStartOffline: () -> Unit,
    onNavigate: (AppScreen) -> Unit
) {
    // Preserve ViewModel screen contract parameters cleanly
    val unusedEngine = engine
    val unusedNick = onNicknameChange

    val selectedSkin = remember(state.selectedSkinId) { SnakeSkins.byId(state.selectedSkinId) }
    val ownedSkins = remember(state.unlockedSkins) {
        val list = SnakeSkins.ALL.filter { state.unlockedSkins.contains(it.id) }
        if (list.isEmpty()) listOf(selectedSkin) else list
    }
    val pendingMissionRewards = remember(state.missions) {
        state.missions.count { it.completed && !it.claimed }
    }
    val pendingAchievementRewards = remember(state.achievements) {
        state.achievements.count { it.unlocked && !it.claimed }
    }
    val hasAlert = state.canClaimDailyReward || pendingMissionRewards > 0 || pendingAchievementRewards > 0

    val playerLevel = remember(state.playerStats.totalScoreAccumulated, state.gamesPlayed) {
        1 + (state.playerStats.totalScoreAccumulated / 500L).toInt() + (state.gamesPlayed / 4)
    }
    val xpProgress = remember(state.playerStats.totalScoreAccumulated) {
        ((state.playerStats.totalScoreAccumulated % 500L) / 500f).coerceIn(0.10f, 1f)
    }
    val formattedCoins = remember(state.coins) {
        NumberFormat.getIntegerInstance(Locale.US).format(state.coins)
    }

    var previewTime by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    previewTime += ((now - last) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
                }
                last = now
            }
        }
    }

    val cycleSkin: (Int) -> Unit = { delta ->
        if (ownedSkins.size > 1) {
            val idx = ownedSkins.indexOfFirst { it.id == selectedSkin.id }.takeIf { it >= 0 } ?: 0
            val nextIdx = (idx + delta + ownedSkins.size) % ownedSkins.size
            onEquipOwnedSkin(ownedSkins[nextIdx].id)
        } else {
            onNavigate(AppScreen.SKIN_SELECT)
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF010410)),
            contentAlignment = Alignment.Center
        ) {
            val density = LocalDensity.current
            val containerW = constraints.maxWidth.toFloat()
            val containerH = constraints.maxHeight.toFloat()
            val scale = min(containerW / 1672f, containerH / 941f)
            val artWpx = 1672f * scale
            val artHpx = 941f * scale
            val artW = with(density) { artWpx.toDp() }
            val artH = with(density) { artHpx.toDp() }
            val textScale = (artH.value / 360f).coerceIn(0.78f, 1.35f)

            // Exact pixel-locked 16:9 menu canvas matching every detail of the reference image
            Box(
                modifier = Modifier
                    .width(artW)
                    .height(artH)
            ) {
                // Original reference artwork (exact lighting, glow, snakes, icons, buttons, crown, textures)
                // Only the stray extra diamond dot above "ن" in "مارستان" was cleaned so the spelling is exact.
                Image(
                    painter = painterResource(id = R.drawable.img_marstan_menu_ref),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.FillBounds
                )

                // ===== Dynamic Real Data Slot 1: Player Name, Level & XP Bar inside exact profile pill =====
                Box(
                    modifier = regionModifier(artW, artH, 0.118f, 0.036f, 0.285f, 0.146f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color(0xFF071130), Color(0xFF050C25), Color(0xFF040A1E))
                            )
                        )
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = state.nickname,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = (13.5f * textScale).sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textDirection = TextDirection.Rtl
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            GoldenCrownGraphic(modifier = Modifier.size((16f * textScale).dp))
                        }
                        Spacer(modifier = Modifier.height((1.5f * textScale).dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.menu_level_label, playerLevel),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = (9.5f * textScale).sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color(0xFFE2E8F0),
                                maxLines = 1
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height((6.5f * textScale).dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xFF0F172A))
                                    .border(0.7.dp, Color(0xFF475569), RoundedCornerShape(50))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(xpProgress)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(Color(0xFFFFD149), Color(0xFFF59E0B), Color(0xFFFEF08A))
                                            )
                                        )
                                )
                            }
                        }
                    }
                }

                // ===== Dynamic Real Data Slot 2: Live Coin Balance inside exact coin pill =====
                Box(
                    modifier = regionModifier(artW, artH, 0.415f, 0.032f, 0.506f, 0.098f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF060E27)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = formattedCoins,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = (14.5f * textScale).sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = Color.White,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }

                // ===== Dynamic Real Data Slot 3: Hide Bell "!" badge when no rewards/missions are pending =====
                if (!hasAlert) {
                    Box(
                        modifier = regionModifier(artW, artH, 0.971f, 0.008f, 0.996f, 0.056f)
                            .clip(CircleShape)
                            .background(Color(0xFF020718))
                    )
                }

                // ===== Dynamic Real Data Slot 4: Live Equipped Skin Preview inside exact "پوست فعلی" card =====
                Row(
                    modifier = regionModifier(artW, artH, 0.702f, 0.630f, 0.922f, 0.742f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color(0xFF030B23), Color(0xFF051336), Color(0xFF030B23))
                            )
                        )
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight()
                    ) {
                        renderer.drawSkinPreview(this, selectedSkin, previewTime, isLargeHero = false)
                    }
                    Column(
                        modifier = Modifier.weight(0.9f),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = stringResource(R.string.menu_current_skin),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = (9.5f * textScale).sp,
                                fontWeight = FontWeight.Bold,
                                textDirection = TextDirection.Rtl
                            ),
                            color = Color(0xFFF1F5F9),
                            maxLines = 1
                        )
                        Text(
                            text = selectedSkin.nameFa,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = (11.5f * textScale).sp,
                                fontWeight = FontWeight.ExtraBold,
                                textDirection = TextDirection.Rtl
                            ),
                            color = Color(0xFF38F2FF),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // ===== PIXEL-LOCKED INTERACTIVE HIT TARGETS WITH RIPPLE + NEON PRESS GLOW =====

                // Top-left Profile Card -> PROFILE
                InteractiveHotspot(
                    modifier = regionModifier(artW, artH, 0.020f, 0.014f, 0.308f, 0.168f),
                    shape = RoundedCornerShape(50),
                    glowColor = Color(0xFF38BDF8),
                    testTag = "menu_profile_button",
                    onClick = { onNavigate(AppScreen.PROFILE) }
                )

                // Top-center Coin Balance Pill (+ Shop) -> SHOP
                InteractiveHotspot(
                    modifier = regionModifier(artW, artH, 0.356f, 0.018f, 0.556f, 0.114f),
                    shape = RoundedCornerShape(50),
                    glowColor = Color(0xFF4ADE80),
                    testTag = "menu_coins_badge",
                    onClick = { onNavigate(AppScreen.SHOP) }
                )

                // Top-right 4 Circular Buttons
                InteractiveHotspot(
                    modifier = regionModifier(artW, artH, 0.748f, 0.018f, 0.806f, 0.116f),
                    shape = CircleShape,
                    glowColor = Color(0xFFFFD149),
                    testTag = "menu_records_top_button",
                    onClick = { onNavigate(AppScreen.BEST_SCORES) }
                )
                InteractiveHotspot(
                    modifier = regionModifier(artW, artH, 0.813f, 0.018f, 0.871f, 0.116f),
                    shape = CircleShape,
                    glowColor = Color(0xFF60A5FA),
                    testTag = "menu_events_button",
                    onClick = { onNavigate(AppScreen.SEASONAL_EVENTS) }
                )
                InteractiveHotspot(
                    modifier = regionModifier(artW, artH, 0.878f, 0.018f, 0.936f, 0.116f),
                    shape = CircleShape,
                    glowColor = Color(0xFF93C5FD),
                    testTag = "menu_settings_top_button",
                    onClick = { onNavigate(AppScreen.SETTINGS) }
                )
                InteractiveHotspot(
                    modifier = regionModifier(artW, artH, 0.943f, 0.018f, 0.996f, 0.116f),
                    shape = CircleShape,
                    glowColor = Color(0xFFFFC845),
                    testTag = "menu_missions_button",
                    onClick = { onNavigate(AppScreen.DAILY_MISSIONS) }
                )

                // Main Green "شروع بازی" Button -> OFFLINE DIRECTLY (never opens online matchmaking!)
                InteractiveHotspot(
                    modifier = regionModifier(artW, artH, 0.096f, 0.285f, 0.474f, 0.480f),
                    shape = RoundedCornerShape(50),
                    glowColor = Color(0xFF00FF66),
                    testTag = "start_game_button",
                    onClick = onStartOffline
                )

                // Nested Dark-Emerald "بازی آنلاین" Pill (sibling placed ON TOP) -> ONLINE_LOBBY
                InteractiveHotspot(
                    modifier = regionModifier(artW, artH, 0.200f, 0.418f, 0.384f, 0.485f),
                    shape = RoundedCornerShape(50),
                    glowColor = Color(0xFF4ADE80),
                    testTag = "menu_online_button",
                    onClick = { onNavigate(AppScreen.ONLINE_LOBBY) }
                )

                // 2x3 Neon Pill Grid
                InteractiveHotspot(
                    modifier = regionModifier(artW, artH, 0.042f, 0.506f, 0.286f, 0.610f),
                    shape = RoundedCornerShape(50),
                    glowColor = Color(0xFF38BDF8),
                    testTag = "menu_offline_button",
                    onClick = onStartOffline
                )
                InteractiveHotspot(
                    modifier = regionModifier(artW, artH, 0.300f, 0.506f, 0.544f, 0.610f),
                    shape = RoundedCornerShape(50),
                    glowColor = Color(0xFFD946EF),
                    testTag = "menu_skins_button",
                    onClick = { onNavigate(AppScreen.SKIN_SELECT) }
                )
                InteractiveHotspot(
                    modifier = regionModifier(artW, artH, 0.042f, 0.626f, 0.286f, 0.730f),
                    shape = RoundedCornerShape(50),
                    glowColor = Color(0xFFF59E0B),
                    testTag = "menu_shop_button",
                    onClick = { onNavigate(AppScreen.SHOP) }
                )
                InteractiveHotspot(
                    modifier = regionModifier(artW, artH, 0.300f, 0.626f, 0.544f, 0.730f),
                    shape = RoundedCornerShape(50),
                    glowColor = Color(0xFF10B981),
                    testTag = "menu_achievements_button",
                    onClick = { onNavigate(AppScreen.ACHIEVEMENTS) }
                )
                InteractiveHotspot(
                    modifier = regionModifier(artW, artH, 0.042f, 0.748f, 0.286f, 0.852f),
                    shape = RoundedCornerShape(50),
                    glowColor = Color(0xFFA855F7),
                    testTag = "menu_records_button",
                    onClick = { onNavigate(AppScreen.BEST_SCORES) }
                )
                InteractiveHotspot(
                    modifier = regionModifier(artW, artH, 0.300f, 0.748f, 0.544f, 0.852f),
                    shape = RoundedCornerShape(50),
                    glowColor = Color(0xFF22D3EE),
                    testTag = "menu_settings_button",
                    onClick = { onNavigate(AppScreen.SETTINGS) }
                )

                // Bottom Online Rank Banner -> ONLINE_LOBBY
                InteractiveHotspot(
                    modifier = regionModifier(artW, artH, 0.136f, 0.880f, 0.460f, 0.976f),
                    shape = RoundedCornerShape(50),
                    glowColor = Color(0xFF38BDF8),
                    testTag = "menu_online_banner",
                    onClick = { onNavigate(AppScreen.ONLINE_LOBBY) }
                )

                // Current Skin Card: "<" Prev | Center (open SKIN_SELECT) | ">" Next
                InteractiveHotspot(
                    modifier = regionModifier(artW, artH, 0.648f, 0.614f, 0.704f, 0.758f),
                    shape = CircleShape,
                    glowColor = Color(0xFF38F2FF),
                    testTag = "menu_skin_prev_button",
                    onClick = { cycleSkin(-1) }
                )
                InteractiveHotspot(
                    modifier = regionModifier(artW, artH, 0.704f, 0.614f, 0.922f, 0.758f),
                    shape = RoundedCornerShape(20.dp),
                    glowColor = Color(0xFF22D3EE),
                    testTag = "menu_skin_preview_chip",
                    onClick = { onNavigate(AppScreen.SKIN_SELECT) }
                )
                InteractiveHotspot(
                    modifier = regionModifier(artW, artH, 0.922f, 0.614f, 0.978f, 0.758f),
                    shape = CircleShape,
                    glowColor = Color(0xFF38F2FF),
                    testTag = "menu_skin_next_button",
                    onClick = { cycleSkin(1) }
                )

                // Bottom-right Daily Reward Card -> DAILY_REWARDS
                InteractiveHotspot(
                    modifier = regionModifier(artW, artH, 0.648f, 0.786f, 0.978f, 0.934f),
                    shape = RoundedCornerShape(22.dp),
                    glowColor = Color(0xFFFFC845),
                    testTag = "menu_daily_rewards_button",
                    onClick = { onNavigate(AppScreen.DAILY_REWARDS) }
                )
            }
        }
    }
}

private fun regionModifier(
    artW: Dp,
    artH: Dp,
    x1: Float,
    y1: Float,
    x2: Float,
    y2: Float
): Modifier = Modifier
    .offset(x = artW * x1, y = artH * y1)
    .width(artW * (x2 - x1))
    .height(artH * (y2 - y1))

/**
 * Transparent clickable hit-target locked to a reference region.
 * Completely invisible at rest so the original artwork pixels remain untouched,
 * and shows a subtle neon rim glow + ripple feedback on touch.
 */
@Composable
private fun InteractiveHotspot(
    modifier: Modifier,
    shape: Shape,
    glowColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val overlayAlpha by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = tween(durationMillis = if (pressed) 60 else 160),
        label = "hotspot_press_$testTag"
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(glowColor.copy(alpha = 0.16f * overlayAlpha))
            .border(
                width = if (pressed) 2.dp else 0.dp,
                color = glowColor.copy(alpha = 0.78f * overlayAlpha),
                shape = shape
            )
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .testTag(testTag)
    )
}
