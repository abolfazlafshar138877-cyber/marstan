package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PerformanceMode
import com.example.game.GameEngine
import com.example.game.GameRenderer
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
 * Shared 60 FPS Canvas driver for both the animated menu world and active gameplay.
 */
@Composable
fun MarstanWorldCanvas(
    engine: GameEngine,
    renderer: GameRenderer,
    performanceMode: PerformanceMode,
    showMinimap: Boolean,
    showNameplates: Boolean,
    modifier: Modifier = Modifier,
    onHudTick: (() -> Unit)? = null
) {
    var frameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(engine, performanceMode) {
        var lastNanos = 0L
        var accumHudMs = 0f
        var accumFrameMs = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) {
                    lastNanos = now
                    return@withFrameNanos
                }
                val dtSec = ((now - lastNanos) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
                lastNanos = now
                accumFrameMs += dtSec * 1000f
                accumHudMs += dtSec * 1000f

                if (accumFrameMs >= performanceMode.targetFrameMs - 1f) {
                    val stepDt = (accumFrameMs / 1000f).coerceIn(0.001f, 0.05f)
                    accumFrameMs = 0f
                    engine.step(stepDt)
                    frameTick++
                }

                if (onHudTick != null && accumHudMs >= 100f) {
                    accumHudMs = 0f
                    onHudTick()
                }
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        // Read frameTick to trigger Canvas redraw only when the simulation advances
        if (frameTick >= 0L) {
            renderer.drawWorld(
                scope = this,
                engine = engine,
                showMinimap = showMinimap,
                showNameplates = showNameplates
            )
        }
    }
}

/**
 * Custom original glowing Persian emblem logo for مارستان.
 */
@Composable
fun MarstanBrandLogo(
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 58.dp else 86.dp)
                .shadow(
                    elevation = if (compact) 12.dp else 24.dp,
                    shape = CircleShape,
                    ambientColor = NeonEmerald,
                    spotColor = NeonEmerald
                )
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF142A4A), ArenaDeep)
                    )
                )
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(NeonEmerald, NeonCyan, RoyalGold)
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(if (compact) 10.dp else 14.dp)) {
                val w = size.width
                val h = size.height
                // Stylized coiled S-curve snake emblem
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w * 0.22f, h * 0.78f)
                    cubicTo(w * 0.85f, h * 0.90f, w * 0.88f, h * 0.50f, w * 0.50f, h * 0.48f)
                    cubicTo(w * 0.14f, h * 0.46f, w * 0.16f, h * 0.14f, w * 0.68f, h * 0.20f)
                }
                drawPath(
                    path = path,
                    brush = Brush.linearGradient(
                        colors = listOf(RoyalGold, NeonEmerald, NeonCyan)
                    ),
                    style = Stroke(width = w * 0.19f, cap = StrokeCap.Round)
                )
                // Head glow & eyes
                val hx = w * 0.68f
                val hy = h * 0.20f
                drawCircle(
                    color = NeonEmerald,
                    radius = w * 0.14f,
                    center = Offset(hx, hy)
                )
                drawCircle(
                    color = Color.White,
                    radius = w * 0.045f,
                    center = Offset(hx + w * 0.03f, hy - h * 0.04f)
                )
                drawCircle(
                    color = ArenaDeep,
                    radius = w * 0.023f,
                    center = Offset(hx + w * 0.042f, hy - h * 0.04f)
                )
                // Glowing food dot
                drawCircle(
                    color = RoyalGold,
                    radius = w * 0.065f,
                    center = Offset(w * 0.86f, h * 0.30f)
                )
            }
        }

        Spacer(modifier = Modifier.padding(top = if (compact) 4.dp else 10.dp))

        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = if (compact) 30.sp else 48.sp,
                fontWeight = FontWeight.ExtraBold,
                brush = Brush.linearGradient(
                    colors = listOf(NeonEmerald, Color(0xFF7CF9FF), RoyalGold)
                ),
                shadow = Shadow(
                    color = NeonEmerald.copy(alpha = 0.55f),
                    offset = Offset(0f, 4f),
                    blurRadius = 22f
                )
            )
        )

        if (!compact) {
            Text(
                text = stringResource(R.string.menu_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
fun MarstanTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .shadow(8.dp, CircleShape, ambientColor = NeonCyan.copy(alpha = 0.35f), spotColor = NeonCyan.copy(alpha = 0.35f))
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ArenaSurfaceHigh.copy(alpha = 0.95f),
                            ArenaSurface.copy(alpha = 0.90f)
                        )
                    )
                )
                .border(1.1.dp, NeonCyan.copy(alpha = 0.42f), CircleShape)
                .testTag("top_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = stringResource(R.string.action_back),
                tint = TextPrimary
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = TextPrimary
        )
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = ArenaBorder.copy(alpha = 0.85f),
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .shadow(10.dp, shape, ambientColor = Color.Black.copy(alpha = 0.35f), spotColor = borderColor.copy(alpha = 0.18f))
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ArenaSurfaceHigh.copy(alpha = 0.88f),
                        ArenaSurface.copy(alpha = 0.82f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.14f),
                        borderColor,
                        borderColor.copy(alpha = 0.45f)
                    )
                ),
                shape = shape
            )
    ) {
        content()
    }
}
