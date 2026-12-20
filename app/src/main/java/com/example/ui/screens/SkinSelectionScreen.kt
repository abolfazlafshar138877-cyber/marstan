package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PersianFormat
import com.example.data.SkinAbility
import com.example.data.SkinRarity
import com.example.game.GameRenderer
import com.example.game.SkinVisualEffects
import com.example.game.SnakeSkins
import com.example.ui.MarstanUiState
import com.example.ui.components.MarstanTopBar
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaDeep
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceHigh
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private enum class SkinFilter {
    ALL, OWNED, COMMON, RARE, EPIC, LEGENDARY
}

/**
 * Dedicated Snake Skin Selection screen (`انتخاب پوسته مار`):
 * EXCLUSIVELY for viewing, selecting, and purchasing snake skins with IN-GAME coins.
 * Contains NO coin packages, NO Iranian Toman prices, and NO real-money payment UI.
 */
@Composable
fun SkinSelectionScreen(
    state: MarstanUiState,
    renderer: GameRenderer,
    onEquipOwnedSkin: (String) -> Unit,
    onBuySkin: (String) -> Boolean,
    onClearMessage: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var previewSkinId by remember(state.selectedSkinId) { mutableStateOf(state.selectedSkinId) }
    var activeFilter by remember { mutableStateOf(SkinFilter.ALL) }
    var showConfirmBuyDialog by remember { mutableStateOf(false) }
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

    val ownedCount = remember(state.unlockedSkins) {
        SnakeSkins.ALL.count { state.unlockedSkins.contains(it.id) }
    }
    val filteredSkins = remember(activeFilter, state.unlockedSkins) {
        SnakeSkins.ALL.filter { skin ->
            when (activeFilter) {
                SkinFilter.ALL -> true
                SkinFilter.OWNED -> state.unlockedSkins.contains(skin.id)
                SkinFilter.COMMON -> skin.rarity == SkinRarity.COMMON
                SkinFilter.RARE -> skin.rarity == SkinRarity.RARE
                SkinFilter.EPIC -> skin.rarity == SkinRarity.EPIC
                SkinFilter.LEGENDARY -> skin.rarity == SkinRarity.LEGENDARY
            }
        }
    }

    val previewSkin = remember(previewSkinId) { SnakeSkins.byId(previewSkinId) }
    val isPreviewOwned = state.unlockedSkins.contains(previewSkinId)
    val isPreviewSelected = previewSkinId == state.selectedSkinId && isPreviewOwned
    val canAffordPreview = state.coins >= previewSkin.price
    val shortfall = (previewSkin.price - state.coins).coerceAtLeast(0)

    if (showConfirmBuyDialog && !isPreviewOwned) {
        val balanceAfter = (state.coins - previewSkin.price).coerceAtLeast(0)
        AlertDialog(
            onDismissRequest = { showConfirmBuyDialog = false },
            containerColor = ArenaSurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.MonetizationOn,
                    contentDescription = null,
                    tint = RoyalGold,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.skin_confirm_buy_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(
                            R.string.skin_confirm_buy_desc,
                            previewSkin.nameFa,
                            PersianFormat.number(previewSkin.price)
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = stringResource(
                            R.string.skin_balance_after,
                            PersianFormat.number(balanceAfter)
                        ),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (canAffordPreview) RoyalGold else DangerCrimson
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmBuyDialog = false
                        onBuySkin(previewSkin.id)
                    },
                    enabled = canAffordPreview,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("skin_confirm_buy_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalGold,
                        contentColor = ArenaDeep
                    )
                ) {
                    Text(
                        text = stringResource(R.string.skin_confirm_buy_action),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showConfirmBuyDialog = false },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("skin_cancel_buy_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = TextSecondary
                    )
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0E1733), ArenaDeep)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Header: Title + Owned counter + Live coin balance badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MarstanTopBar(title = stringResource(R.string.skins_title), onBack = onBack)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ArenaSurface)
                        .border(1.2.dp, RoyalGold.copy(alpha = 0.72f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("skins_coin_balance_badge"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MonetizationOn,
                        contentDescription = stringResource(R.string.shop_coin_balance),
                        tint = RoyalGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = PersianFormat.number(state.coins),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = RoyalGold
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ArenaSurface)
                        .border(1.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("skins_owned_count_badge")
                ) {
                    Text(
                        text = "${PersianFormat.rawNumber(ownedCount)} / ${PersianFormat.rawNumber(SnakeSkins.ALL.size)}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = NeonCyan
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Left Pane: Live preview + permanent price + status + Equip/Buy button
            val heroBorderColor by animateColorAsState(
                targetValue = if (isPreviewOwned) Color(previewSkin.rarity.colorHex).copy(alpha = 0.84f)
                else RoyalGold.copy(alpha = 0.56f),
                animationSpec = tween(220),
                label = "hero_preview_border"
            )
            val heroGlowColor by animateColorAsState(
                targetValue = Color(previewSkin.glowColor),
                animationSpec = tween(260),
                label = "hero_preview_glow"
            )
            val heroShape = RoundedCornerShape(22.dp)
            Box(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight()
                    .shadow(14.dp, heroShape, ambientColor = heroGlowColor.copy(alpha = 0.25f), spotColor = heroBorderColor.copy(alpha = 0.35f))
                    .clip(heroShape)
                    .background(
                        Brush.radialGradient(
                            listOf(heroGlowColor.copy(alpha = 0.28f), ArenaSurface)
                        )
                    )
                    .border(
                        width = 1.6.dp,
                        color = heroBorderColor,
                        shape = heroShape
                    )
                    .padding(14.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = previewSkin.nameFa,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(previewSkin.rarity.labelRes),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(previewSkin.rarity.colorHex)
                            )
                        }
                        when {
                            isPreviewSelected -> {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(NeonEmerald.copy(alpha = 0.16f))
                                        .border(1.dp, NeonEmerald.copy(alpha = 0.65f), RoundedCornerShape(50))
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = stringResource(R.string.shop_selected),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = NeonEmerald
                                    )
                                }
                            }
                            previewSkin.price == 0 -> {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(NeonCyan.copy(alpha = 0.16f))
                                        .border(1.dp, NeonCyan.copy(alpha = 0.6f), RoundedCornerShape(50))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.skin_free),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = NeonCyan
                                    )
                                }
                            }
                            isPreviewOwned -> {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(NeonEmerald.copy(alpha = 0.14f))
                                        .border(1.dp, NeonEmerald.copy(alpha = 0.5f), RoundedCornerShape(50))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.shop_owned),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = NeonEmerald
                                    )
                                }
                            }
                            else -> {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(ArenaDeep.copy(alpha = 0.88f))
                                        .border(1.dp, RoyalGold.copy(alpha = 0.65f), RoundedCornerShape(50))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                        .testTag("skin_preview_price_badge"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "${PersianFormat.number(previewSkin.price)} ${stringResource(R.string.hud_coins)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = RoyalGold
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            renderer.drawSkinPreview(this, previewSkin, animTime, isLargeHero = true)
                        }
                    }

                    val effectConfig = remember(previewSkin.id) { SkinVisualEffects.effectConfigFor(previewSkin) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 5.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(effectConfig.primaryColor).copy(alpha = 0.14f))
                            .border(1.dp, Color(effectConfig.primaryColor).copy(alpha = 0.48f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("skin_effect_badge"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color(effectConfig.primaryColor),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${stringResource(R.string.skin_effect_label)}: ${effectConfig.labelFa}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.5.sp),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    AbilityInfoBadge(ability = previewSkin.ability)

                    AnimatedVisibility(visible = !state.shopMessage.isNullOrBlank()) {
                        val isError = state.shopMessage?.contains("کافی") == true
                        Text(
                            text = state.shopMessage.orEmpty(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isError) DangerCrimson else NeonEmerald,
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .testTag("skin_purchase_feedback_text")
                        )
                    }

                    if (!isPreviewOwned && !canAffordPreview) {
                        Text(
                            text = stringResource(R.string.skin_shortfall, PersianFormat.number(shortfall)),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = DangerCrimson,
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .testTag("skin_shortfall_text")
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    val actionInteraction = remember { MutableInteractionSource() }
                    val actionPressed by actionInteraction.collectIsPressedAsState()
                    val actionEnabled = !isPreviewSelected && (isPreviewOwned || canAffordPreview)
                    val actionScale by animateFloatAsState(
                        targetValue = if (actionPressed && actionEnabled) 0.965f else 1f,
                        animationSpec = spring(dampingRatio = 0.65f, stiffness = 520f),
                        label = "skin_action_scale"
                    )
                    Button(
                        onClick = {
                            when {
                                isPreviewOwned && !isPreviewSelected -> onEquipOwnedSkin(previewSkinId)
                                !isPreviewOwned && canAffordPreview -> showConfirmBuyDialog = true
                                !isPreviewOwned && !canAffordPreview -> onBuySkin(previewSkinId)
                            }
                        },
                        enabled = actionEnabled,
                        interactionSource = actionInteraction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .graphicsLayer {
                                scaleX = actionScale
                                scaleY = actionScale
                            }
                            .testTag(if (isPreviewOwned) "skin_select_equip_button" else "skin_buy_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isPreviewOwned) NeonEmerald else RoyalGold,
                            contentColor = ArenaDeep,
                            disabledContainerColor = if (isPreviewSelected) NeonEmerald.copy(alpha = 0.22f) else ArenaSurfaceHigh,
                            disabledContentColor = if (isPreviewSelected) NeonEmerald else TextSecondary
                        )
                    ) {
                        when {
                            isPreviewSelected -> {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    stringResource(R.string.shop_selected),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            isPreviewOwned -> {
                                Text(
                                    stringResource(R.string.skin_select_this_snake),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                                )
                            }
                            canAffordPreview -> {
                                Icon(Icons.Rounded.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    stringResource(R.string.skin_buy_with_coins, PersianFormat.number(previewSkin.price)),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            else -> {
                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    stringResource(R.string.skin_buy_with_coins, PersianFormat.number(previewSkin.price)),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Right Pane: Filter chips + All 66 skins grid with permanent price labels
            Column(
                modifier = Modifier
                    .weight(1.3f)
                    .fillMaxHeight()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = activeFilter == SkinFilter.ALL,
                        onClick = { activeFilter = SkinFilter.ALL },
                        label = { Text(stringResource(R.string.shop_filter_all), style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NeonCyan, selectedLabelColor = ArenaDeep),
                        modifier = Modifier.testTag("skin_filter_all")
                    )
                    FilterChip(
                        selected = activeFilter == SkinFilter.OWNED,
                        onClick = { activeFilter = SkinFilter.OWNED },
                        label = { Text(stringResource(R.string.shop_filter_owned), style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NeonEmerald, selectedLabelColor = ArenaDeep),
                        modifier = Modifier.testTag("skin_filter_owned")
                    )
                    listOf(
                        SkinFilter.COMMON to SkinRarity.COMMON,
                        SkinFilter.RARE to SkinRarity.RARE,
                        SkinFilter.EPIC to SkinRarity.EPIC,
                        SkinFilter.LEGENDARY to SkinRarity.LEGENDARY
                    ).forEach { (filter, rarity) ->
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { activeFilter = filter },
                            label = { Text(stringResource(rarity.labelRes), style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(rarity.colorHex),
                                selectedLabelColor = ArenaDeep
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 114.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredSkins, key = { it.id }) { skin ->
                        val owned = state.unlockedSkins.contains(skin.id)
                        val equipped = owned && skin.id == state.selectedSkinId
                        val previewed = skin.id == previewSkinId

                        val cardInteraction = remember { MutableInteractionSource() }
                        val cardPressed by cardInteraction.collectIsPressedAsState()
                        val cardScale by animateFloatAsState(
                            targetValue = when {
                                cardPressed -> 0.955f
                                previewed -> 1.03f
                                else -> 1f
                            },
                            animationSpec = spring(dampingRatio = 0.68f, stiffness = 520f),
                            label = "skin_card_scale_${skin.id}"
                        )
                        val cardBorderColor by animateColorAsState(
                            targetValue = when {
                                previewed -> if (owned) Color(skin.rarity.colorHex) else RoyalGold.copy(alpha = 0.92f)
                                equipped -> NeonEmerald.copy(alpha = 0.84f)
                                else -> ArenaBorder
                            },
                            animationSpec = tween(160),
                            label = "skin_card_border_${skin.id}"
                        )
                        val cardBgColor by animateColorAsState(
                            targetValue = when {
                                previewed -> ArenaSurfaceHigh
                                owned -> ArenaSurface
                                else -> ArenaSurface.copy(alpha = 0.78f)
                            },
                            animationSpec = tween(160),
                            label = "skin_card_bg_${skin.id}"
                        )
                        val cardShape = RoundedCornerShape(16.dp)

                        Box(
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = cardScale
                                    scaleY = cardScale
                                }
                                .then(
                                    if (previewed || equipped) {
                                        Modifier.shadow(
                                            elevation = if (previewed) 10.dp else 6.dp,
                                            shape = cardShape,
                                            ambientColor = cardBorderColor.copy(alpha = 0.35f),
                                            spotColor = cardBorderColor.copy(alpha = 0.45f)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clip(cardShape)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            if (previewed) Color(skin.glowColor).copy(alpha = 0.16f) else cardBgColor,
                                            cardBgColor
                                        )
                                    )
                                )
                                .border(
                                    width = if (previewed) 2.dp else 1.dp,
                                    color = cardBorderColor,
                                    shape = cardShape
                                )
                                .clickable(
                                    interactionSource = cardInteraction,
                                    indication = LocalIndication.current
                                ) {
                                    previewSkinId = skin.id
                                    onClearMessage()
                                }
                                .padding(8.dp)
                                .testTag("skin_card_${skin.id}")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp)
                                            .alpha(if (owned) 1f else 0.86f)
                                    ) {
                                        renderer.drawSkinPreview(this, skin, animTime, isLargeHero = false)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .align(Alignment.TopEnd)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    equipped -> NeonEmerald
                                                    !owned -> ArenaDeep.copy(alpha = 0.9f)
                                                    else -> Color.Transparent
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when {
                                            equipped -> Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = stringResource(R.string.shop_selected),
                                                tint = ArenaDeep,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            !owned -> Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = stringResource(R.string.skin_locked),
                                                tint = RoyalGold.copy(alpha = 0.9f),
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                    // Subtle rarity dot on top-start corner
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .align(Alignment.TopStart)
                                            .clip(CircleShape)
                                            .background(Color(skin.rarity.colorHex))
                                    )
                                }

                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = skin.nameFa,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    ),
                                    color = if (owned) TextPrimary else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))

                                when {
                                    equipped -> {
                                        Text(
                                            text = stringResource(R.string.shop_selected),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = NeonEmerald
                                        )
                                    }
                                    owned && skin.price == 0 -> {
                                        Text(
                                            text = stringResource(R.string.skin_free),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = NeonCyan
                                        )
                                    }
                                    owned -> {
                                        Text(
                                            text = stringResource(R.string.shop_owned),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = NeonEmerald.copy(alpha = 0.9f)
                                        )
                                    }
                                    else -> {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            modifier = Modifier.testTag("skin_price_${skin.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.MonetizationOn,
                                                contentDescription = null,
                                                tint = RoyalGold,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = PersianFormat.number(skin.price),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                ),
                                                color = RoyalGold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AbilityInfoBadge(ability: SkinAbility) {
    val accent = Color(ability.accentHex)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = ability.titleFa,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1
            )
            Text(
                text = ability.descFa,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!ability.isPassive) {
            Text(
                text = "${PersianFormat.rawNumber(ability.cooldownSec.toInt())}ث",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                color = NeonCyan
            )
        } else if (ability != SkinAbility.NONE) {
            Text(
                text = stringResource(R.string.hud_passive),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = accent
            )
        }
    }
}
