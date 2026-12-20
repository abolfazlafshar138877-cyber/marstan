package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val MarstanColorScheme = darkColorScheme(
    primary = NeonEmerald,
    onPrimary = ArenaDeep,
    primaryContainer = NeonEmeraldDark,
    onPrimaryContainer = TextPrimary,
    secondary = NeonCyan,
    onSecondary = ArenaDeep,
    secondaryContainer = ArenaSurfaceHigh,
    onSecondaryContainer = TextPrimary,
    tertiary = RoyalGold,
    onTertiary = ArenaDeep,
    background = ArenaDeep,
    onBackground = TextPrimary,
    surface = ArenaSurface,
    onSurface = TextPrimary,
    surfaceVariant = ArenaSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    outline = ArenaBorder,
    error = DangerCrimson,
    onError = TextPrimary
)

private val MarstanShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MarstanTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = MarstanColorScheme,
            typography = MarstanTypography,
            shapes = MarstanShapes,
            content = content
        )
    }
}
