package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameOverStats
import com.example.data.PersianFormat
import com.example.ui.theme.RoyalGold
import kotlin.math.min

/**
 * Exact visual preservation of the Game Over reference screenshot (`1672 x 941`),
 * with ONLY the 7 statistic numbers replaced dynamically by actual completed-match values
 * and the optional "رکورد جدید!" badge hidden when the match did not set a new record.
 *
 * Row 1 (4 cards):
 *   1. سکه‌های دریافت شده
 *   2. طول نهایی مار
 *   3. امتیاز نهایی
 *   4. رتبه بازیکن
 * Row 2 (3 cards):
 *   5. شکار حریفان
 *   6. غذاهای جمع شده
 *   7. مدت بازی
 * Bottom Row (3 interactive buttons):
 *   - بازگشت به منو
 *   - مشاهده رتبه
 *   - بازی دوباره
 */
@Composable
internal fun ExactGameOverOverlay(
    stats: GameOverStats,
    onPlayAgain: () -> Unit,
    onViewRecords: () -> Unit,
    onMainMenu: () -> Unit
) {
    val labelCoins = stringResource(R.string.game_over_coins_earned)
    val labelLength = stringResource(R.string.game_over_max_length)
    val labelScore = stringResource(R.string.game_over_final_score)
    val labelRank = stringResource(R.string.game_over_final_rank)
    val labelKills = stringResource(R.string.game_over_eliminations)
    val labelFood = stringResource(R.string.game_over_food_collected)
    val labelDuration = stringResource(R.string.game_over_duration)

    val valueCoins = PersianFormat.number(stats.coinsEarned)
    val valueLength = PersianFormat.number(stats.maxLength)
    val valueScore = PersianFormat.number(stats.finalScore)
    val valueRank = "${PersianFormat.rawNumber(stats.finalRank)}/${PersianFormat.rawNumber(stats.totalSnakes)}"
    val valueKills = PersianFormat.rawNumber(stats.eliminations)
    val valueFood = PersianFormat.number(stats.foodCollected)
    val valueDuration = PersianFormat.secondsToClock(stats.durationSec)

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
            val artW = with(density) { (1672f * scale).toDp() }
            val artH = with(density) { (941f * scale).toDp() }
            val fontScale = (artH.value / 360f).coerceIn(0.80f, 1.35f)

            Box(
                modifier = Modifier
                    .width(artW)
                    .height(artH)
            ) {
                // Original reference screenshot artwork preserved pixel-for-pixel
                Image(
                    painter = painterResource(id = R.drawable.img_marstan_gameover_ref),
                    contentDescription = stringResource(R.string.game_over_title),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.FillBounds
                )

                // Hide baked "رکورد جدید!" badge when this session did NOT set a new record
                if (!stats.isNewRecord) {
                    Box(
                        modifier = gameOverRegion(artW, artH, 0.212f, 0.164f, 0.428f, 0.270f)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xFF050E2C), Color(0xFF02071A))
                                )
                            )
                    )
                }

                // ===== ROW 1 (4 REAL STATISTIC VALUES) =====

                // 1. سکه‌های دریافت شده
                LiveStatValueSlot(
                    value = valueCoins,
                    labelForA11y = labelCoins,
                    valueColor = Color(0xFFFFE14D),
                    bgColor = Color(0xFF000134),
                    fontSizeSp = (if (valueCoins.length >= 5) 14.5f else 17.5f) * fontScale,
                    testTag = "game_over_stat_coins",
                    modifier = gameOverRegion(artW, artH, 0.145f, 0.312f, 0.238f, 0.386f)
                )

                // 2. طول نهایی مار
                LiveStatValueSlot(
                    value = valueLength,
                    labelForA11y = labelLength,
                    valueColor = Color(0xFF5CE8FF),
                    bgColor = Color(0xFF000335),
                    fontSizeSp = (if (valueLength.length >= 5) 14.5f else 17.5f) * fontScale,
                    testTag = "game_over_stat_length",
                    modifier = gameOverRegion(artW, artH, 0.354f, 0.312f, 0.448f, 0.386f)
                )

                // 3. امتیاز نهایی
                LiveStatValueSlot(
                    value = valueScore,
                    labelForA11y = labelScore,
                    valueColor = Color(0xFFA6FF4D),
                    bgColor = Color(0xFF000825),
                    fontSizeSp = (if (valueScore.length >= 5) 14.5f else 17.5f) * fontScale,
                    testTag = "game_over_stat_score",
                    modifier = gameOverRegion(artW, artH, 0.556f, 0.312f, 0.658f, 0.386f)
                )

                // 4. رتبه بازیکن
                LiveStatValueSlot(
                    value = valueRank,
                    labelForA11y = labelRank,
                    valueColor = Color(0xFFFFE14D),
                    bgColor = Color(0xFF000129),
                    fontSizeSp = (if (valueRank.length >= 6) 13.5f else 16.5f) * fontScale,
                    testTag = "game_over_stat_rank",
                    modifier = gameOverRegion(artW, artH, 0.742f, 0.312f, 0.878f, 0.386f)
                )

                // ===== ROW 2 (3 REAL STATISTIC VALUES) =====

                // 5. شکار حریفان
                LiveStatValueSlot(
                    value = valueKills,
                    labelForA11y = labelKills,
                    valueColor = Color(0xFFFF6BFF),
                    bgColor = Color(0xFF000136),
                    fontSizeSp = 17.5f * fontScale,
                    testTag = "game_over_stat_kills",
                    modifier = gameOverRegion(artW, artH, 0.165f, 0.518f, 0.268f, 0.592f)
                )

                // 6. غذاهای جمع شده
                LiveStatValueSlot(
                    value = valueFood,
                    labelForA11y = labelFood,
                    valueColor = Color(0xFF8DFF38),
                    bgColor = Color(0xFF000829),
                    fontSizeSp = (if (valueFood.length >= 5) 14.5f else 17.5f) * fontScale,
                    testTag = "game_over_stat_food",
                    modifier = gameOverRegion(artW, artH, 0.425f, 0.518f, 0.542f, 0.592f)
                )

                // 7. مدت بازی
                LiveStatValueSlot(
                    value = valueDuration,
                    labelForA11y = labelDuration,
                    valueColor = Color(0xFF5CE8FF),
                    bgColor = Color(0xFF000B3B),
                    fontSizeSp = 17.0f * fontScale,
                    testTag = "game_over_stat_duration",
                    modifier = gameOverRegion(artW, artH, 0.695f, 0.518f, 0.818f, 0.592f)
                )

                // Optional subtle pills for newly completed missions / achievements beneath panel
                if (stats.completedMissionsCount > 0 || stats.newlyUnlockedAchievementsCount > 0) {
                    Row(
                        modifier = gameOverRegion(artW, artH, 0.18f, 0.892f, 0.82f, 0.968f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (stats.completedMissionsCount > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xFF1E103C).copy(alpha = 0.90f))
                                    .border(1.dp, Color(0xFFA78BFA), RoundedCornerShape(50))
                                    .padding(horizontal = 10.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${stringResource(R.string.game_over_missions_done)}: ${PersianFormat.rawNumber(stats.completedMissionsCount)}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = (9.5f * fontScale).sp,
                                        fontWeight = FontWeight.Bold,
                                        textDirection = TextDirection.Rtl
                                    ),
                                    color = Color(0xFFE9D5FF),
                                    maxLines = 1
                                )
                            }
                        }
                        if (stats.newlyUnlockedAchievementsCount > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xFF281A04).copy(alpha = 0.90f))
                                    .border(1.dp, RoyalGold, RoundedCornerShape(50))
                                    .padding(horizontal = 10.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${stringResource(R.string.game_over_achievements_unlocked)}: ${PersianFormat.rawNumber(stats.newlyUnlockedAchievementsCount)}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = (9.5f * fontScale).sp,
                                        fontWeight = FontWeight.Bold,
                                        textDirection = TextDirection.Rtl
                                    ),
                                    color = RoyalGold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // ===== BOTTOM ROW: 3 EXACT ACTION BUTTONS =====

                // Left: بازگشت به منو
                GameOverHotspot(
                    modifier = gameOverRegion(artW, artH, 0.094f, 0.694f, 0.360f, 0.844f),
                    shape = RoundedCornerShape(50),
                    glowColor = Color(0xFF38BDF8),
                    contentDesc = stringResource(R.string.game_over_main_menu),
                    testTag = "game_over_home_button",
                    onClick = onMainMenu
                )

                // Center: مشاهده رتبه
                GameOverHotspot(
                    modifier = gameOverRegion(artW, artH, 0.373f, 0.694f, 0.623f, 0.844f),
                    shape = RoundedCornerShape(50),
                    glowColor = Color(0xFFE879F9),
                    contentDesc = stringResource(R.string.game_over_view_records),
                    testTag = "game_over_records_button",
                    onClick = onViewRecords
                )

                // Right: بازی دوباره
                GameOverHotspot(
                    modifier = gameOverRegion(artW, artH, 0.635f, 0.694f, 0.908f, 0.844f),
                    shape = RoundedCornerShape(50),
                    glowColor = Color(0xFF00FF66),
                    contentDesc = stringResource(R.string.game_over_play_again),
                    testTag = "game_over_play_again_button",
                    onClick = onPlayAgain
                )
            }
        }
    }
}

private fun gameOverRegion(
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

@Composable
private fun LiveStatValueSlot(
    value: String,
    labelForA11y: String,
    valueColor: Color,
    bgColor: Color,
    fontSizeSp: Float,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .semantics { contentDescription = "$labelForA11y: $value" }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = fontSizeSp.sp,
                fontWeight = FontWeight.Black,
                textDirection = TextDirection.Ltr,
                shadow = Shadow(
                    color = valueColor.copy(alpha = 0.55f),
                    offset = Offset.Zero,
                    blurRadius = 10f
                )
            ),
            color = valueColor,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun GameOverHotspot(
    modifier: Modifier,
    shape: Shape,
    glowColor: Color,
    contentDesc: String,
    testTag: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val overlayAlpha by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = tween(durationMillis = if (pressed) 60 else 160),
        label = "gameover_hotspot_$testTag"
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(glowColor.copy(alpha = 0.16f * overlayAlpha))
            .then(
                if (pressed) {
                    Modifier.border(2.dp, glowColor.copy(alpha = 0.85f), shape)
                } else {
                    Modifier
                }
            )
            .semantics { contentDescription = contentDesc }
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onClick
            )
            .testTag(testTag)
    )
}
