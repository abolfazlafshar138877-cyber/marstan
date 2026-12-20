package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PersianFormat
import com.example.data.SeasonalEvent
import com.example.data.ShopCatalog
import com.example.game.GameRenderer
import com.example.game.SnakeSkins
import com.example.ui.MarstanUiState
import com.example.ui.components.MarstanTopBar
import com.example.ui.theme.ArenaDeep
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceHigh
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Landscape Seasonal & Weekly Events screen (`رویدادهای فصلی و هفتگی`)
 * featuring Nowruz, Yalda Night, Halloween, and Weekly Challenge events.
 */
@Composable
fun SeasonalEventsScreen(
    state: MarstanUiState,
    renderer: GameRenderer,
    onClaimEvent: (SeasonalEvent) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val events = remember { ShopCatalog.currentSeasonalEvents() }
    var animTime by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) animTime += ((now - last) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
                last = now
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0E1733), ArenaDeep)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        MarstanTopBar(title = stringResource(R.string.events_title), onBack = onBack)
        Text(
            text = stringResource(R.string.events_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            items(events, key = { it.id }) { event ->
                val accent = Color(event.accentHex)
                val rewardSkin = remember(event.rewardSkinId) { SnakeSkins.byId(event.rewardSkinId) }
                val claimed = state.claimedEvents.contains(event.id)
                val progress = (state.bestScore.toFloat() / event.targetScore.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                val eligible = state.bestScore >= event.targetScore && !claimed

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.verticalGradient(listOf(ArenaSurfaceHigh, ArenaSurface)))
                        .border(1.3.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                        .padding(12.dp)
                        .testTag("event_card_${event.id}"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(event.titleFa, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Row(
                            modifier = Modifier.clip(RoundedCornerShape(50)).background(ArenaDeep.copy(alpha = 0.7f)).padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Schedule, null, tint = TextSecondary, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("${PersianFormat.rawNumber(event.remainingDays)} ${stringResource(R.string.events_days_left)}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = TextSecondary)
                        }
                    }

                    Text(event.subtitleFa, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 2)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.width(88.dp).height(42.dp).clip(RoundedCornerShape(10.dp)).background(ArenaDeep.copy(alpha = 0.6f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                                renderer.drawSkinPreview(this, rewardSkin, animTime, isLargeHero = false)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.MonetizationOn, null, tint = RoyalGold, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("+${PersianFormat.number(event.rewardCoins)} سکه", style = MaterialTheme.typography.labelMedium, color = RoyalGold)
                            }
                            Text("امتیاز: ${PersianFormat.number(state.bestScore)} / ${PersianFormat.number(event.targetScore)}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                                color = accent,
                                trackColor = ArenaDeep
                            )
                        }
                    }

                    Button(
                        onClick = { onClaimEvent(event) },
                        enabled = eligible,
                        modifier = Modifier.fillMaxWidth().height(40.dp).testTag("event_claim_${event.id}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (claimed) NeonEmerald.copy(alpha = 0.25f) else accent,
                            contentColor = if (claimed) NeonEmerald else ArenaDeep
                        )
                    ) {
                        if (claimed) {
                            Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.events_claimed), style = MaterialTheme.typography.labelMedium)
                        } else {
                            Text(stringResource(R.string.events_claim), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }
    }
}
