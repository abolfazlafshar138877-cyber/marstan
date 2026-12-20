package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.billing.MyketBillingManager
import com.example.billing.PurchaseState
import com.example.data.CoinPackage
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

/**
 * Dedicated Coin Shop screen (`فروشگاه`):
 * EXCLUSIVELY for viewing and purchasing virtual coin packages in Iranian Tomans (تومان).
 * Contains NO snake skins, NO skin previews, NO skin selection controls, and NO developer/technical messages.
 */
@Composable
fun ShopScreen(
    state: MarstanUiState,
    onInitiateCoinPurchase: (CoinPackage) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val billingEnabled = MyketBillingManager.ENABLE_MYKET_BILLING

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF101936), ArenaDeep)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Header with title and current coin balance
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MarstanTopBar(title = stringResource(R.string.shop_title), onBack = onBack)

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(ArenaSurface)
                    .border(1.2.dp, RoyalGold.copy(alpha = 0.72f), RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 7.dp)
                    .testTag("shop_coin_balance_badge"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.MonetizationOn,
                    contentDescription = stringResource(R.string.shop_coin_balance),
                    tint = RoyalGold,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${stringResource(R.string.shop_coin_balance)}: ${PersianFormat.number(state.coins)}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = RoyalGold
                )
            }
        }

        // Main Landscape Content: 2x2 Coin Packages Grid + Purchase Info Panel
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Left/Main Column: Notice + 4 attractive coin packages
            Column(
                modifier = Modifier
                    .weight(1.52f)
                    .fillMaxHeight()
            ) {
                if (!billingEnabled) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(RoyalGold.copy(alpha = 0.12f))
                            .border(1.dp, RoyalGold.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("shop_payments_disabled_banner"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = RoyalGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.shop_payments_disabled_title),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = RoyalGold
                            )
                            Text(
                                text = stringResource(R.string.shop_payments_disabled_desc),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(NeonEmerald.copy(alpha = 0.12f))
                            .border(1.dp, NeonEmerald.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = NeonEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.shop_payments_ready_title),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = NeonEmerald
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(state.coinPackages, key = { it.id }) { pack ->
                        CoinPackageCard(
                            pack = pack,
                            enabled = billingEnabled,
                            onBuy = { onInitiateCoinPurchase(pack) }
                        )
                    }
                }
            }

            // Right Column: Friendly status & Purchase History
            Column(
                modifier = Modifier
                    .weight(0.72f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(20.dp))
                    .background(ArenaSurface)
                    .border(1.dp, ArenaBorder, RoundedCornerShape(20.dp))
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.shop_purchase_history),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                val statusLabel = when (val bs = state.billingState) {
                    PurchaseState.Disabled -> stringResource(R.string.shop_status_unavailable)
                    PurchaseState.Idle -> stringResource(R.string.shop_status_ready)
                    is PurchaseState.Connecting -> stringResource(R.string.shop_status_connecting)
                    is PurchaseState.Pending -> stringResource(R.string.shop_status_pending)
                    is PurchaseState.VerifiedSuccess -> "${stringResource(R.string.shop_status_success)} (+${PersianFormat.number(bs.coinsAdded)})"
                    is PurchaseState.Canceled -> stringResource(R.string.shop_status_canceled)
                    is PurchaseState.Failed -> stringResource(R.string.shop_status_unavailable)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ArenaDeep.copy(alpha = 0.6f))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (billingEnabled) NeonEmerald else RoyalGold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (state.purchaseHistory.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(ArenaSurfaceHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShoppingBag,
                                contentDescription = null,
                                tint = TextSecondary.copy(alpha = 0.7f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.shop_no_purchases),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(state.purchaseHistory, key = { it.orderId }) { rec ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ArenaDeep.copy(alpha = 0.65f))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "+${PersianFormat.number(rec.coins)} سکه",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = RoyalGold
                                )
                                Text(
                                    text = PersianFormat.toman(rec.priceToman),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonEmerald
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoinPackageCard(
    pack: CoinPackage,
    enabled: Boolean,
    onBuy: () -> Unit
) {
    val accent = when (pack.stackLevel) {
        1 -> Color(0xFFD97706)
        2 -> Color(0xFF94A3B8)
        3 -> RoyalGold
        else -> NeonCyan
    }

    val cardShape = RoundedCornerShape(20.dp)
    val isFeatured = pack.badgeFa != null
    val buyInteraction = remember { MutableInteractionSource() }
    val buyPressed by buyInteraction.collectIsPressedAsState()
    val buyScale by animateFloatAsState(
        targetValue = if (buyPressed && enabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 550f),
        label = "coin_buy_scale_${pack.id}"
    )

    Box(
        modifier = Modifier
            .shadow(
                elevation = if (isFeatured) 14.dp else 8.dp,
                shape = cardShape,
                ambientColor = if (isFeatured) accent.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.32f),
                spotColor = if (isFeatured) accent.copy(alpha = 0.42f) else accent.copy(alpha = 0.16f)
            )
            .clip(cardShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = if (isFeatured) 0.22f else 0.15f),
                        ArenaSurfaceHigh.copy(alpha = 0.95f),
                        ArenaSurface
                    )
                )
            )
            .border(
                width = if (isFeatured) 1.6.dp else 1.1.dp,
                brush = Brush.verticalGradient(
                    colors = if (isFeatured) {
                        listOf(Color.White.copy(alpha = 0.35f), accent.copy(alpha = 0.85f), accent.copy(alpha = 0.42f))
                    } else {
                        listOf(Color.White.copy(alpha = 0.16f), ArenaBorder, accent.copy(alpha = 0.24f))
                    }
                ),
                shape = cardShape
            )
            .padding(12.dp)
            .testTag("coin_pack_${pack.id}")
    ) {
        pack.badgeFa?.let { badge ->
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .shadow(6.dp, RoundedCornerShape(50), ambientColor = accent, spotColor = accent)
                    .clip(RoundedCornerShape(50))
                    .background(accent)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = ArenaDeep
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.radialGradient(
                                colors = listOf(accent.copy(alpha = 0.22f), ArenaDeep.copy(alpha = 0.72f))
                            )
                        )
                        .border(1.1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    CoinStackGraphic(level = pack.stackLevel, modifier = Modifier.size(54.dp))
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pack.titleFa,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${PersianFormat.number(pack.coins)} ${stringResource(R.string.hud_coins)}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp
                        ),
                        color = RoyalGold,
                        maxLines = 1
                    )
                }
            }

            Button(
                onClick = onBuy,
                enabled = enabled,
                interactionSource = buyInteraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .graphicsLayer {
                        scaleX = buyScale
                        scaleY = buyScale
                    }
                    .testTag("coin_pack_buy_${pack.id}"),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalGold,
                    contentColor = ArenaDeep,
                    disabledContainerColor = ArenaSurfaceHigh.copy(alpha = 0.85f),
                    disabledContentColor = TextSecondary
                )
            ) {
                Text(
                    text = PersianFormat.toman(pack.priceToman),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun CoinStackGraphic(level: Int, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val stacks = level.coerceIn(1, 4)
        val coinR = size.minDimension * 0.24f
        for (i in 0 until stacks) {
            val offsetX = (i - (stacks - 1) * 0.5f) * (coinR * 0.7f)
            val layers = 2 + i
            for (l in 0 until layers) {
                val cy = size.height * 0.76f - l * (coinR * 0.34f)
                drawCircle(Color(0xFFB45309), coinR, Offset(cx + offsetX, cy + 2f))
                drawCircle(RoyalGold, coinR, Offset(cx + offsetX, cy))
                drawCircle(Color(0xFFFFF3C4), coinR * 0.65f, Offset(cx + offsetX, cy), style = Stroke(1.4f))
            }
        }
    }
}
