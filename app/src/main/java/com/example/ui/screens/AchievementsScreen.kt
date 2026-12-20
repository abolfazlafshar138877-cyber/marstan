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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PersianFormat
import com.example.ui.MarstanUiState
import com.example.ui.components.MarstanTopBar
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaDeep
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceHigh
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AchievementsScreen(
    state: MarstanUiState,
    onClaimAchievement: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val unlockedCount = state.achievements.count { it.unlocked }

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
            MarstanTopBar(title = stringResource(R.string.achievements_title), onBack = onBack)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ArenaSurface)
                        .border(1.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.MilitaryTech, null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${PersianFormat.rawNumber(unlockedCount)} / ${PersianFormat.rawNumber(state.achievements.size)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonCyan
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ArenaSurface)
                        .border(1.dp, RoyalGold.copy(alpha = 0.65f), RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.MonetizationOn, null, tint = RoyalGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = PersianFormat.number(state.coins),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = RoyalGold
                    )
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 270.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.achievements, key = { it.id }) { ach ->
                val accent = when {
                    ach.claimed -> NeonEmerald
                    ach.unlocked -> RoyalGold
                    else -> ArenaBorder
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (ach.unlocked) Color(0xFF152242) else ArenaSurface)
                        .border(1.2.dp, accent.copy(alpha = if (ach.unlocked) 0.85f else 0.7f), RoundedCornerShape(20.dp))
                        .padding(14.dp)
                        .testTag("achievement_card_${ach.id}")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (ach.unlocked) accent.copy(alpha = 0.22f) else ArenaSurfaceHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when {
                                        ach.claimed -> Icons.Rounded.CheckCircle
                                        ach.unlocked -> Icons.Rounded.MilitaryTech
                                        else -> Icons.Rounded.Lock
                                    },
                                    contentDescription = null,
                                    tint = if (ach.unlocked) accent else TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ach.titleFa,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (ach.unlocked) TextPrimary else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = ach.descFa,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(RoyalGold.copy(alpha = 0.16f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.MonetizationOn, null, tint = RoyalGold, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = PersianFormat.rawNumber(ach.rewardCoins),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RoyalGold
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { ach.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = if (ach.unlocked) RoyalGold else NeonCyan,
                            trackColor = ArenaSurfaceHigh
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${PersianFormat.number(ach.progress.coerceAtMost(ach.target))} / ${PersianFormat.number(ach.target)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Button(
                                onClick = { onClaimAchievement(ach.id) },
                                enabled = ach.unlocked && !ach.claimed,
                                modifier = Modifier.height(48.dp).testTag("claim_achievement_${ach.id}"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (ach.unlocked && !ach.claimed) RoyalGold else ArenaSurfaceHigh,
                                    contentColor = if (ach.unlocked && !ach.claimed) ArenaDeep else TextSecondary
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                            ) {
                                when {
                                    ach.claimed -> {
                                        Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(stringResource(R.string.missions_claimed), style = MaterialTheme.typography.labelSmall)
                                    }
                                    ach.unlocked -> Text(stringResource(R.string.missions_claim), style = MaterialTheme.typography.labelMedium)
                                    else -> Text(stringResource(R.string.achievements_locked), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
