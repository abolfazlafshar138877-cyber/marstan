package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PersianFormat
import com.example.game.SnakeSkins
import com.example.ui.MarstanUiState
import com.example.ui.components.MarstanTopBar
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaDeep
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LeaderboardScreen(
    state: MarstanUiState,
    onRefreshOnline: () -> Unit,
    onClearRecords: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var selectedTab by remember { mutableIntStateOf(0) } // 0=local, 1=global, 2=weekly
    var showConfirmClear by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0E1733), ArenaDeep)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MarstanTopBar(title = stringResource(R.string.records_title), onBack = onBack)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = { Text(stringResource(R.string.records_tab_local)) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NeonEmerald, selectedLabelColor = ArenaDeep)
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1; onRefreshOnline() },
                    label = { Text(stringResource(R.string.records_tab_global)) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NeonCyan, selectedLabelColor = ArenaDeep)
                )
                FilterChip(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2; onRefreshOnline() },
                    label = { Text(stringResource(R.string.records_tab_weekly)) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RoyalGold, selectedLabelColor = ArenaDeep)
                )

                if (selectedTab == 0 && state.history.isNotEmpty()) {
                    TextButton(onClick = { showConfirmClear = true }, modifier = Modifier.testTag("clear_records_button")) {
                        Icon(Icons.Rounded.DeleteOutline, null, tint = DangerCrimson, modifier = Modifier.size(18.dp))
                    }
                } else if (selectedTab != 0) {
                    TextButton(onClick = onRefreshOnline, modifier = Modifier.testTag("refresh_online_records_button")) {
                        Icon(Icons.Rounded.Refresh, null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        if (selectedTab == 0) {
            // Local cumulative summary row
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RecordSummaryCard(stringResource(R.string.records_best_score), PersianFormat.number(state.playerStats.highestScore), RoyalGold, Modifier.weight(1f))
                RecordSummaryCard(stringResource(R.string.records_best_length), PersianFormat.number(state.playerStats.longestSnake), NeonEmerald, Modifier.weight(1f))
                RecordSummaryCard(stringResource(R.string.records_games_played), PersianFormat.rawNumber(state.playerStats.totalMatches), NeonCyan, Modifier.weight(1f))
                RecordSummaryCard(stringResource(R.string.profile_victories), PersianFormat.rawNumber(state.playerStats.totalVictories), RoyalGold, Modifier.weight(1f))
                RecordSummaryCard(stringResource(R.string.profile_total_kills), PersianFormat.rawNumber(state.playerStats.totalEliminations), DangerCrimson, Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (state.history.isEmpty()) {
                EmptyStateBox(stringResource(R.string.records_empty_title), stringResource(R.string.records_empty_hint), false)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(state.history, key = { _, e -> e.id }) { idx, entry ->
                        val skin = SnakeSkins.byId(entry.skinId)
                        LeaderboardRowCard(
                            rank = idx + 1,
                            name = entry.nickname,
                            subtitle = "${stringResource(R.string.hud_length)}: ${PersianFormat.number(entry.maxLength)} • ${stringResource(R.string.hud_rank)}: ${PersianFormat.rawNumber(entry.rank)}",
                            score = entry.score,
                            accent = Color(skin.primaryColor)
                        )
                    }
                }
            }
        } else {
            val onlineList = if (selectedTab == 1) state.globalLeaderboard else state.weeklyLeaderboard
            if (onlineList.isEmpty()) {
                EmptyStateBox(
                    title = stringResource(if (selectedTab == 1) R.string.records_tab_global else R.string.records_tab_weekly),
                    hint = stringResource(R.string.records_online_empty),
                    isOnline = true
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(onlineList, key = { i, e -> "${e.nickname}_${e.score}_$i" }) { _, entry ->
                        val skin = SnakeSkins.byId(entry.skinId)
                        LeaderboardRowCard(
                            rank = entry.rank,
                            name = entry.nickname,
                            subtitle = "${stringResource(R.string.hud_length)}: ${PersianFormat.number(entry.maxLength)} • ${stringResource(R.string.hud_kills)}: ${PersianFormat.rawNumber(entry.kills)}",
                            score = entry.score,
                            accent = Color(skin.primaryColor)
                        )
                    }
                }
            }
        }
    }

    if (showConfirmClear) {
        AlertDialog(
            onDismissRequest = { showConfirmClear = false },
            containerColor = ArenaSurface,
            title = { Text(stringResource(R.string.settings_reset_confirm_title), color = TextPrimary) },
            text = { Text(stringResource(R.string.settings_reset_confirm_msg), color = TextSecondary) },
            confirmButton = { TextButton(onClick = { showConfirmClear = false; onClearRecords() }) { Text(stringResource(R.string.action_confirm), color = DangerCrimson) } },
            dismissButton = { TextButton(onClick = { showConfirmClear = false }) { Text(stringResource(R.string.action_cancel), color = TextPrimary) } }
        )
    }
}

@Composable
private fun LeaderboardRowCard(rank: Int, name: String, subtitle: String, score: Int, accent: Color) {
    val isTop = rank == 1
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ArenaSurface)
            .border(1.dp, if (isTop) RoyalGold.copy(alpha = 0.55f) else ArenaBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(32.dp).clip(CircleShape).background(if (isTop) RoyalGold.copy(alpha = 0.22f) else accent.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            if (isTop) Icon(Icons.Rounded.EmojiEvents, null, tint = RoyalGold, modifier = Modifier.size(17.dp))
            else Text(PersianFormat.rawNumber(rank), style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
        Text(PersianFormat.number(score), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = if (isTop) RoyalGold else NeonEmerald)
    }
}

@Composable
private fun EmptyStateBox(title: String, hint: String, isOnline: Boolean) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(if (isOnline) Icons.Rounded.Public else Icons.Rounded.SportsEsports, null, tint = TextSecondary.copy(alpha = 0.6f), modifier = Modifier.size(48.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(4.dp))
            Text(hint, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun RecordSummaryCard(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ArenaSurface)
            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = accent, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
    }
}
