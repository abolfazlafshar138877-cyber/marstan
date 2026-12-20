package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ControlMode
import com.example.data.GameMode
import com.example.data.GameOverStats
import com.example.data.HudSnapshot
import com.example.data.PersianFormat
import com.example.data.SkinAbility
import com.example.game.GameEngine
import com.example.game.GameRenderer
import com.example.ui.MarstanUiState
import com.example.ui.components.MarstanWorldCanvas
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaDeep
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.BoostAmber
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.atan2
import kotlin.math.hypot

@Composable
fun GamePlayScreen(
    state: MarstanUiState,
    engine: GameEngine,
    renderer: GameRenderer,
    onHudTick: () -> Unit,
    onTogglePause: () -> Unit,
    onActivateAbility: () -> Unit,
    onActivateFoodMagnet: () -> Unit,
    onRestart: () -> Unit,
    onViewRecords: () -> Unit,
    onReturnToMenu: () -> Unit
) {
    val hud = state.hud
    val controlMode = state.settings.controlMode
    val showJoystick = controlMode == ControlMode.JOYSTICK || controlMode == ControlMode.BOTH
    val allowTouchFollow = controlMode == ControlMode.TOUCH_FOLLOW || controlMode == ControlMode.BOTH

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var fullLeaderboardOpen by remember { mutableStateOf(false) }
    var boostPressed by remember { mutableStateOf(false) }

    LaunchedEffect(hud.gameOverStats) {
        if (hud.gameOverStats != null) {
            fullLeaderboardOpen = false
            boostPressed = false
            engine.setBoosting(false)
            engine.clearSteering()
        }
    }

    BackHandler {
        when {
            fullLeaderboardOpen -> fullLeaderboardOpen = false
            hud.gameOverStats != null -> onReturnToMenu()
            else -> onTogglePause()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(ArenaDeep)) {
        // Full-bleed live arena + touch-follow steering
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { canvasSize = it }
                .pointerInput(allowTouchFollow, hud.isPaused, hud.gameOverStats, fullLeaderboardOpen) {
                    if (!allowTouchFollow || hud.isPaused || hud.gameOverStats != null || fullLeaderboardOpen) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        val cx = canvasSize.width * 0.5f
                        val cy = canvasSize.height * 0.5f
                        if (hypot(down.position.x - cx, down.position.y - cy) > 18f) {
                            engine.setSteeringAngle(atan2(down.position.y - cy, down.position.x - cx))
                        }
                        drag(down.id) { change ->
                            val dx = change.position.x - cx
                            val dy = change.position.y - cy
                            if (hypot(dx, dy) > 14f) engine.setSteeringAngle(atan2(dy, dx))
                        }
                        engine.clearSteering()
                    }
                }
        ) {
            MarstanWorldCanvas(
                engine = engine,
                renderer = renderer,
                performanceMode = state.settings.performanceMode,
                showMinimap = false,
                showNameplates = true,
                onHudTick = onHudTick
            )
        }

        // Physical LTR HUD anchoring:
        // TOP-LEFT: compact stats + compact minimap radar + active power-ups
        // TOP-RIGHT: pause + compact TOP-5 live match leaderboard (hidden on match end)
        // BOTTOM-LEFT: BOOST button (80dp) + Special Ability button (66dp), side-by-side
        // BOTTOM-RIGHT: translucent neon movement joystick (116dp)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(
                        modifier = Modifier.align(Alignment.TopStart),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CompactStatsHud(hud = hud)
                        if (hud.gameOverStats == null) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Canvas(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .testTag("hud_minimap_radar")
                                ) {
                                    renderer.drawMinimapAt(
                                        scope = this,
                                        engine = engine,
                                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                                        mapR = size.minDimension * 0.46f
                                    )
                                }
                                if (hud.activePowerUps.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        hud.activePowerUps.forEach { ap ->
                                            val c = Color(ap.type.colorArgb)
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(ArenaSurface.copy(alpha = 0.78f))
                                                    .border(1.dp, c.copy(alpha = 0.8f), RoundedCornerShape(50))
                                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${stringResource(ap.type.labelRes)} ${PersianFormat.rawNumber(ap.remainingSec.toInt() + 1)}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                                    color = c
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // TOP RIGHT: Pause + Ultra-Compact Top-5 Live Match Leaderboard
                if (hud.gameOverStats == null) {
                    Row(
                        modifier = Modifier.align(Alignment.TopEnd),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        IconButton(
                            onClick = onTogglePause,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(ArenaSurface.copy(alpha = 0.68f))
                                .border(1.dp, ArenaBorder.copy(alpha = 0.75f), CircleShape)
                                .testTag("hud_pause_button")
                        ) {
                            Icon(Icons.Rounded.Pause, contentDescription = stringResource(R.string.hud_pause), tint = TextPrimary)
                        }

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            CompactTopFiveLeaderboard(
                                hud = hud,
                                onExpand = { fullLeaderboardOpen = true }
                            )
                        }
                    }
                }

                // Active gameplay multitouch controls:
                // BOTTOM-LEFT: BOOST (80dp) + Special Ability (66dp)
                // BOTTOM-RIGHT: Movement Joystick (116dp)
                if (hud.gameOverStats == null && !hud.isPaused && !fullLeaderboardOpen) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 10.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        BoostHoldButton(
                            isPressed = boostPressed,
                            modifier = Modifier.testTag("hud_boost_button"),
                            onBoostStateChange = { holding ->
                                boostPressed = holding
                                engine.setBoosting(holding)
                            }
                        )
                        if (hud.mode == GameMode.OFFLINE && hud.ability != SkinAbility.NONE && !hud.ability.isPassive) {
                            AbilityActionButton(
                                ability = hud.ability,
                                cooldownSec = hud.abilityCooldownSec,
                                activeSec = hud.abilityActiveSec,
                                onActivate = onActivateAbility
                            )
                        }
                        FoodMagnetActionButton(
                            activeSec = hud.foodMagnetActiveSec,
                            cooldownSec = hud.foodMagnetCooldownSec,
                            maxCooldownSec = engine.foodMagnetCooldownSec,
                            onActivate = onActivateFoodMagnet
                        )
                    }

                    if (showJoystick) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 10.dp, bottom = 6.dp)
                        ) {
                            VirtualJoystick(
                                modifier = Modifier.testTag("hud_right_joystick"),
                                onAngleChanged = { angle ->
                                    if (angle != null) engine.setSteeringAngle(angle) else engine.clearSteering()
                                }
                            )
                        }
                    }
                }
            }
        }

        // Expanded Full Leaderboard Overlay
        AnimatedVisibility(visible = fullLeaderboardOpen, enter = fadeIn(), exit = fadeOut()) {
            FullLeaderboardOverlay(hud = hud, onDismiss = { fullLeaderboardOpen = false })
        }

        // Pause Overlay
        AnimatedVisibility(visible = hud.isPaused && hud.gameOverStats == null, enter = fadeIn(), exit = fadeOut()) {
            PauseOverlay(onResume = onTogglePause, onRestart = onRestart, onMainMenu = onReturnToMenu)
        }

        // Landscape Game Over Overlay
        AnimatedVisibility(visible = hud.gameOverStats != null, enter = fadeIn() + scaleIn(initialScale = 0.90f), exit = fadeOut()) {
            hud.gameOverStats?.let { stats ->
                GameOverOverlay(
                    stats = stats,
                    onPlayAgain = onRestart,
                    onViewRecords = onViewRecords,
                    onMainMenu = onReturnToMenu
                )
            }
        }
    }
}

@Composable
private fun CompactStatsHud(hud: HudSnapshot) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ArenaSurface.copy(alpha = 0.65f))
            .border(1.dp, ArenaBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HudMiniStat(stringResource(R.string.hud_score), PersianFormat.number(hud.score), NeonEmerald)
        HudMiniStat(stringResource(R.string.hud_length), PersianFormat.number(hud.length), NeonCyan)
        HudMiniStat(stringResource(R.string.hud_rank), "${PersianFormat.rawNumber(hud.rank)}/${PersianFormat.rawNumber(hud.totalSnakes)}", RoyalGold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.MonetizationOn, null, tint = RoyalGold, modifier = Modifier.size(13.dp))
            Spacer(modifier = Modifier.width(2.dp))
            Text(PersianFormat.rawNumber(hud.sessionCoins), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = RoyalGold)
        }
        if (hud.mode == GameMode.ONLINE) {
            Text(
                text = if (hud.pingMs > 0) "${PersianFormat.rawNumber(hud.pingMs)}ms" else stringResource(R.string.hud_online_badge),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = NeonCyan
            )
        }
    }
}

@Composable
private fun HudMiniStat(label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Text("$label:", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = TextSecondary)
        Text(value, style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold), color = color)
    }
}

@Composable
private fun CompactTopFiveLeaderboard(hud: HudSnapshot, onExpand: () -> Unit) {
    Column(
        modifier = Modifier
            .widthIn(min = 126.dp, max = 148.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ArenaSurface.copy(alpha = 0.56f))
            .border(1.dp, ArenaBorder.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
            .clickable(onClick = onExpand)
            .padding(horizontal = 8.dp, vertical = 5.dp)
            .testTag("compact_leaderboard_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.EmojiEvents, null, tint = RoyalGold, modifier = Modifier.size(12.dp))
                Spacer(modifier = Modifier.width(3.dp))
                Text(stringResource(R.string.hud_leaderboard), style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = TextPrimary)
            }
            Icon(Icons.Rounded.OpenInFull, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(12.dp))
        }
        Spacer(modifier = Modifier.height(2.dp))
        hud.topFive.forEach { entry ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (entry.isPlayer) NeonEmerald.copy(alpha = 0.25f) else Color.Transparent)
                    .padding(horizontal = 2.dp, vertical = 0.5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${PersianFormat.rawNumber(entry.rank)}. ${entry.name}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = if (entry.isPlayer) FontWeight.Bold else FontWeight.Normal),
                    color = if (entry.isPlayer) NeonEmerald else TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = PersianFormat.rawNumber(entry.score),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold),
                    color = if (entry.isPlayer) NeonEmerald else Color(entry.accentArgb)
                )
            }
        }
    }
}

@Composable
private fun FullLeaderboardOverlay(hud: HudSnapshot, onDismiss: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().background(ArenaDeep.copy(alpha = 0.72f)).clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(0.65f)
                .clip(RoundedCornerShape(24.dp))
                .background(ArenaSurface)
                .border(1.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
                .padding(16.dp)
                .clickable(enabled = false) {}
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.hud_full_leaderboard), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close), tint = TextSecondary)
                }
            }
            LazyColumn(modifier = Modifier.height(210.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(hud.fullLeaderboard, key = { it.id }) { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (entry.isPlayer) NeonEmerald.copy(alpha = 0.2f) else ArenaDeep.copy(alpha = 0.4f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${PersianFormat.rawNumber(entry.rank)}. ${entry.name}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (entry.isPlayer) NeonEmerald else TextPrimary
                        )
                        Text(PersianFormat.number(entry.score), style = MaterialTheme.typography.labelLarge, color = RoyalGold)
                    }
                }
            }
        }
    }
}

@Composable
private fun VirtualJoystick(modifier: Modifier = Modifier, onAngleChanged: (Float?) -> Unit) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var isActive by remember { mutableStateOf(false) }
    val maxRadiusPx = 118f
    Box(
        modifier = modifier
            .size(116.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val updateKnob: (Offset) -> Unit = { pos ->
                        val dx = pos.x - cx
                        val dy = pos.y - cy
                        val dist = hypot(dx, dy)
                        val clamped = minOf(dist, maxRadiusPx)
                        val angle = atan2(dy, dx)
                        knobOffset = if (dist > 6f) Offset(kotlin.math.cos(angle) * clamped, kotlin.math.sin(angle) * clamped) else Offset.Zero
                        if (dist > 9f) onAngleChanged(angle)
                    }
                    isActive = true
                    down.consume()
                    updateKnob(down.position)
                    drag(down.id) { change ->
                        change.consume()
                        updateKnob(change.position)
                    }
                    isActive = false
                    knobOffset = Offset.Zero
                    onAngleChanged(null)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.48f
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            // Translucent neon base disc + soft outer glow
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0x5212264A), Color(0x3A070F24)),
                    center = center,
                    radius = r
                ),
                radius = r,
                center = center
            )
            drawCircle(
                color = if (isActive) NeonCyan.copy(alpha = 0.85f) else NeonCyan.copy(alpha = 0.52f),
                radius = r,
                center = center,
                style = Stroke(width = if (isActive) 3.0f else 2.2f)
            )
            drawCircle(
                color = NeonEmerald.copy(alpha = if (isActive) 0.34f else 0.16f),
                radius = r * 0.62f,
                center = center,
                style = Stroke(width = 1.4f)
            )
            // Subtle 4-way directional ticks
            for (k in 0 until 4) {
                val a = k * (Math.PI.toFloat() * 0.5f)
                val ix = center.x + kotlin.math.cos(a) * r * 0.78f
                val iy = center.y + kotlin.math.sin(a) * r * 0.78f
                val ox = center.x + kotlin.math.cos(a) * r * 0.90f
                val oy = center.y + kotlin.math.sin(a) * r * 0.90f
                drawLine(NeonCyan.copy(alpha = 0.45f), Offset(ix, iy), Offset(ox, oy), strokeWidth = 2f)
            }
            // Translucent glowing thumb knob
            val kp = Offset(
                center.x + (knobOffset.x / maxRadiusPx) * (r * 0.52f),
                center.y + (knobOffset.y / maxRadiusPx) * (r * 0.52f)
            )
            drawCircle(NeonEmerald.copy(alpha = if (isActive) 0.42f else 0.25f), r * 0.40f, kp)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFE6FFF6), NeonEmerald, Color(0xFF059669)),
                    center = Offset(kp.x - r * 0.08f, kp.y - r * 0.08f),
                    radius = r * 0.30f
                ),
                radius = r * 0.29f,
                center = kp
            )
            drawCircle(Color.White.copy(alpha = 0.65f), r * 0.29f, kp, style = Stroke(width = 1.6f))
        }
    }
}

@Composable
private fun AbilityActionButton(
    ability: SkinAbility,
    cooldownSec: Float,
    activeSec: Float,
    onActivate: () -> Unit
) {
    val accent = Color(ability.accentHex)
    val ready = cooldownSec <= 0f
    val isActive = activeSec > 0f
    val sweepFraction = if (ability.cooldownSec > 0f) (1f - (cooldownSec / ability.cooldownSec)).coerceIn(0f, 1f) else 1f

    Box(
        modifier = Modifier
            .size(66.dp)
            .clip(CircleShape)
            .background(if (ready) accent.copy(alpha = 0.30f) else ArenaSurface.copy(alpha = 0.78f))
            .clickable(enabled = ready, onClick = onActivate)
            .testTag("hud_ability_button"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(ArenaBorder.copy(alpha = 0.55f), size.minDimension * 0.46f, style = Stroke(4f))
            drawArc(
                color = if (isActive) Color.White else accent,
                startAngle = -90f,
                sweepAngle = sweepFraction * 360f,
                useCenter = false,
                style = Stroke(width = 4.5f)
            )
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = ability.titleFa, tint = if (ready || isActive) Color.White else TextSecondary, modifier = Modifier.size(20.dp))
                Text(
                    text = if (isActive) PersianFormat.rawNumber(activeSec.toInt() + 1)
                    else if (ready) stringResource(R.string.hud_ability)
                    else PersianFormat.rawNumber(cooldownSec.toInt() + 1),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold),
                    color = if (ready || isActive) Color.White else TextSecondary
                )
            }
        }
    }
}

@Composable
private fun FoodMagnetActionButton(
    activeSec: Float,
    cooldownSec: Float,
    maxCooldownSec: Float,
    onActivate: () -> Unit
) {
    val accent = NeonEmerald
    val isActive = activeSec > 0f
    val ready = cooldownSec <= 0f && !isActive
    val sweepFraction = when {
        isActive -> (activeSec / 7f).coerceIn(0f, 1f)
        maxCooldownSec > 0f -> (1f - (cooldownSec / maxCooldownSec)).coerceIn(0f, 1f)
        else -> 1f
    }

    Box(
        modifier = Modifier
            .size(62.dp)
            .clip(CircleShape)
            .background(
                when {
                    isActive -> accent.copy(alpha = 0.42f)
                    ready -> accent.copy(alpha = 0.24f)
                    else -> ArenaSurface.copy(alpha = 0.78f)
                }
            )
            .clickable(enabled = ready, onClick = onActivate)
            .testTag("hud_food_magnet_button"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(ArenaBorder.copy(alpha = 0.52f), size.minDimension * 0.45f, style = Stroke(4f))
            drawArc(
                color = if (isActive) Color.White else accent,
                startAngle = -90f,
                sweepAngle = sweepFraction * 360f,
                useCenter = false,
                style = Stroke(width = if (isActive) 5f else 4f)
            )
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.TrackChanges,
                    contentDescription = stringResource(R.string.hud_food_magnet_desc),
                    tint = if (ready || isActive) Color.White else TextSecondary,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = if (isActive) PersianFormat.rawNumber(activeSec.toInt() + 1)
                    else if (ready) stringResource(R.string.hud_food_magnet)
                    else PersianFormat.rawNumber(cooldownSec.toInt() + 1),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                    color = if (ready || isActive) Color.White else TextSecondary
                )
            }
        }
    }
}

@Composable
private fun BoostHoldButton(isPressed: Boolean, modifier: Modifier = Modifier, onBoostStateChange: (Boolean) -> Unit) {
    val activeBrush = Brush.radialGradient(
        colors = if (isPressed) listOf(RoyalGold, BoostAmber, DangerCrimson)
        else listOf(BoostAmber.copy(alpha = 0.90f), Color(0xFFB44C12).copy(alpha = 0.86f))
    )
    Box(
        modifier = modifier
            .size(80.dp)
            .scale(if (isPressed) 0.92f else 1f)
            .shadow(if (isPressed) 22.dp else 10.dp, CircleShape, ambientColor = BoostAmber, spotColor = if (isPressed) RoyalGold else BoostAmber)
            .clip(CircleShape)
            .background(activeBrush)
            .border(if (isPressed) 3.dp else 2.dp, if (isPressed) Color.White else RoyalGold.copy(alpha = 0.78f), CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    down.consume()
                    onBoostStateChange(true)
                    waitForUpOrCancellation()
                    onBoostStateChange(false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.Bolt, contentDescription = stringResource(R.string.hud_boost), tint = Color.White, modifier = Modifier.size(30.dp))
                Text(stringResource(R.string.hud_boost), style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, fontWeight = FontWeight.ExtraBold), color = Color.White)
            }
        }
    }
}

@Composable
private fun PauseOverlay(onResume: () -> Unit, onRestart: () -> Unit, onMainMenu: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(ArenaDeep.copy(alpha = 0.74f)), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth(0.58f)
                .clip(RoundedCornerShape(26.dp))
                .background(ArenaSurface)
                .border(1.5.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(26.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(stringResource(R.string.pause_title), style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onResume,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_resume_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = ArenaDeep)
            ) {
                Icon(Icons.Rounded.PlayArrow, null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.pause_resume), style = MaterialTheme.typography.labelLarge)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onRestart, modifier = Modifier.weight(1f).height(46.dp).testTag("pause_restart_button"), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Rounded.Refresh, null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.pause_restart), color = NeonCyan, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(onClick = onMainMenu, modifier = Modifier.weight(1f).height(46.dp).testTag("pause_home_button"), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Rounded.Home, null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.pause_home), color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun GameOverOverlay(
    stats: GameOverStats,
    onPlayAgain: () -> Unit,
    onViewRecords: () -> Unit,
    onMainMenu: () -> Unit
) {
    ExactGameOverOverlay(
        stats = stats,
        onPlayAgain = onPlayAgain,
        onViewRecords = onViewRecords,
        onMainMenu = onMainMenu
    )
}
