package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PersianFormat
import com.example.data.ShopCatalog
import com.example.ui.MarstanUiState
import com.example.ui.components.MarstanTopBar
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaDeep
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceHigh
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * 7-Day Daily Login Rewards Calendar screen (`تقویم جوایز روزانه`) in full landscape.
 * Day 1: 100, Day 2: 150, Day 3: 200, Day 4: 300, Day 5: 400, Day 6: 500, Day 7: 1,000 + special skin.
 */
@Composable
fun DailyRewardsScreen(
    state: MarstanUiState,
    onClaim: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val canClaim = state.canClaimDailyReward
    val activeDay = state.nextDailyRewardDay
    val streak = state.dailyRewardStreak

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0E1733), ArenaDeep)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MarstanTopBar(title = stringResource(R.string.daily_rewards_title), onBack = onBack)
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
                Text(PersianFormat.number(state.coins), style = MaterialTheme.typography.labelLarge, color = RoyalGold)
            }
        }

        Text(
            text = stringResource(R.string.daily_rewards_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 7-day horizontal landscape row
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ShopCatalog.dailyRewardCalendar.forEach { dayItem ->
                val isClaimed = if (canClaim) dayItem.day < activeDay else dayItem.day <= streak
                val isToday = dayItem.day == activeDay && canClaim
                val isDay7 = dayItem.day == 7

                Box(
                    modifier = Modifier
                        .weight(if (isDay7) 1.35f else 1f)
                        .height(if (isToday) 182.dp else 166.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            when {
                                isToday -> Brush.verticalGradient(listOf(RoyalGold.copy(alpha = 0.28f), ArenaSurfaceHigh))
                                isClaimed -> Brush.verticalGradient(listOf(NeonEmerald.copy(alpha = 0.16f), ArenaSurface))
                                else -> Brush.verticalGradient(listOf(ArenaSurfaceHigh, ArenaSurface))
                            }
                        )
                        .border(
                            width = if (isToday) 2.dp else 1.dp,
                            color = when {
                                isToday -> RoyalGold
                                isClaimed -> NeonEmerald.copy(alpha = 0.7f)
                                isDay7 -> RoyalGold.copy(alpha = 0.55f)
                                else -> ArenaBorder
                            },
                            shape = RoundedCornerShape(18.dp)
                        )
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "روز ${PersianFormat.rawNumber(dayItem.day)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isToday) RoyalGold else TextPrimary
                        )
                        Icon(
                            imageVector = if (isClaimed) Icons.Rounded.CheckCircle else Icons.Rounded.CardGiftcard,
                            contentDescription = null,
                            tint = when {
                                isClaimed -> NeonEmerald
                                isToday || isDay7 -> RoyalGold
                                else -> TextSecondary
                            },
                            modifier = Modifier.size(if (isDay7) 36.dp else 30.dp)
                        )
                        Text(
                            text = "+${PersianFormat.number(dayItem.coins)}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (isClaimed) NeonEmerald else RoyalGold
                        )
                        Text(
                            text = dayItem.specialLabelFa ?: if (isClaimed) "دریافت شد" else "سکه",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (isDay7) RoyalGold else TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = onClaim,
            enabled = canClaim,
            modifier = Modifier
                .fillMaxWidth(0.5f)
                .height(50.dp)
                .align(Alignment.CenterHorizontally)
                .testTag("daily_reward_claim_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = ArenaDeep)
        ) {
            Text(
                text = if (canClaim) stringResource(R.string.daily_rewards_claim) else stringResource(R.string.daily_rewards_claimed_today),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}
