package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PersianFormat
import com.example.game.GameRenderer
import com.example.game.SnakeSkins
import com.example.ui.MarstanUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.MarstanTopBar
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaDeep
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ProfileScreen(
    state: MarstanUiState,
    renderer: GameRenderer,
    onNicknameChange: (String) -> Unit,
    onOpenSkins: () -> Unit,
    onOpenAchievements: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val focusManager = LocalFocusManager.current
    val selectedSkin = remember(state.selectedSkinId) { SnakeSkins.byId(state.selectedSkinId) }
    val stats = state.playerStats
    val unlockedAchievements = remember(state.achievements) { state.achievements.count { it.unlocked } }

    var previewTime by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) previewTime += ((now - last) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
                last = now
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0E1733), ArenaDeep)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MarstanTopBar(title = stringResource(R.string.profile_title), onBack = onBack)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ArenaSurface)
                        .border(1.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Public, null, tint = NeonCyan, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (state.playerGlobalRank != null) {
                            "${stringResource(R.string.profile_global_rank)}: ${PersianFormat.rawNumber(state.playerGlobalRank)}"
                        } else {
                            stringResource(R.string.profile_global_rank_offline)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = NeonCyan
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Column 1: Player Name + Live Skin Hero Preview + Quick Actions
            GlassCard(modifier = Modifier.weight(0.95f).fillMaxHeight()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedTextField(
                        value = state.nickname,
                        onValueChange = onNicknameChange,
                        modifier = Modifier.fillMaxWidth().testTag("profile_nickname_input"),
                        singleLine = true,
                        label = { Text(stringResource(R.string.nickname_label), style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = { Icon(Icons.Rounded.Person, null, tint = NeonEmerald, modifier = Modifier.size(18.dp)) },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonEmerald,
                            unfocusedBorderColor = ArenaBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedLabelColor = NeonEmerald,
                            unfocusedLabelColor = TextSecondary,
                            cursorColor = NeonEmerald,
                            focusedContainerColor = ArenaDeep.copy(alpha = 0.7f),
                            unfocusedContainerColor = ArenaDeep.copy(alpha = 0.5f)
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 8.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(ArenaDeep.copy(alpha = 0.72f))
                            .border(1.dp, Color(selectedSkin.glowColor).copy(alpha = 0.55f), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                            Canvas(modifier = Modifier.fillMaxWidth().height(84.dp)) {
                                renderer.drawSkinPreview(this, selectedSkin, previewTime, isLargeHero = true)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = selectedSkin.nameFa,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            Text(
                                text = stringResource(selectedSkin.rarity.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(selectedSkin.rarity.colorHex)
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onOpenSkins,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("profile_open_skins_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Palette, null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.menu_select_skin), style = MaterialTheme.typography.labelSmall, color = NeonCyan, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenAchievements,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("profile_open_achievements_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.MilitaryTech, null, tint = RoyalGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${PersianFormat.rawNumber(unlockedAchievements)}/${PersianFormat.rawNumber(state.achievements.size)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalGold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Column 2: 2x4 Real Cumulative Player Statistics Grid
            Column(
                modifier = Modifier.weight(1.35f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProfileStatCard(Icons.Rounded.SportsEsports, stringResource(R.string.records_games_played), PersianFormat.number(stats.totalMatches), NeonCyan, Modifier.weight(1f).fillMaxHeight())
                    ProfileStatCard(Icons.Rounded.EmojiEvents, stringResource(R.string.profile_victories), PersianFormat.number(stats.totalVictories), RoyalGold, Modifier.weight(1f).fillMaxHeight())
                    ProfileStatCard(Icons.Rounded.Whatshot, stringResource(R.string.records_best_score), PersianFormat.number(stats.highestScore), NeonEmerald, Modifier.weight(1f).fillMaxHeight())
                }
                Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProfileStatCard(Icons.Rounded.Straighten, stringResource(R.string.records_best_length), PersianFormat.number(stats.longestSnake), NeonCyan, Modifier.weight(1f).fillMaxHeight())
                    ProfileStatCard(Icons.Rounded.Fastfood, stringResource(R.string.profile_total_food), PersianFormat.number(stats.totalFoodCollected), PlasmaViolet, Modifier.weight(1f).fillMaxHeight())
                    ProfileStatCard(Icons.Rounded.MonetizationOn, stringResource(R.string.profile_total_coins), PersianFormat.number(stats.totalCoinsEarned), RoyalGold, Modifier.weight(1f).fillMaxHeight())
                }
                Row(modifier = Modifier.fillMaxWidth().weight(0.85f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ProfileStatCard(Icons.Rounded.MilitaryTech, stringResource(R.string.profile_total_kills), PersianFormat.number(stats.totalEliminations), DangerCrimson, Modifier.weight(1f).fillMaxHeight())
                    ProfileStatCard(
                        icon = Icons.Rounded.Public,
                        label = stringResource(R.string.profile_total_score),
                        value = PersianFormat.number(stats.totalScoreAccumulated.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()),
                        accent = NeonEmerald,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileStatCard(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(ArenaSurface)
            .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, fontWeight = FontWeight.ExtraBold),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
