package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Glossy beveled neon-rimmed pill button styled for the redesigned Marstan main menu.
 */
@Composable
fun GlossyNeonPillButton(
    label: String,
    icon: ImageVector,
    borderAccent: Color,
    iconTint: Color,
    secondaryAccent: Color = borderAccent,
    showDot: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.955f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 540f),
        label = "pill_press_scale"
    )
    val rimColor by animateColorAsState(
        targetValue = borderAccent.copy(alpha = if (pressed) 1f else 0.92f),
        animationSpec = tween(120),
        label = "pill_rim_color"
    )
    val shape = RoundedCornerShape(50)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (pressed) 5.dp else 13.dp,
                shape = shape,
                ambientColor = borderAccent.copy(alpha = 0.55f),
                spotColor = secondaryAccent.copy(alpha = 0.65f)
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        borderAccent.copy(alpha = if (pressed) 0.42f else 0.28f),
                        Color(0xFF09142F).copy(alpha = 0.95f),
                        Color(0xFF050A1C).copy(alpha = 0.97f),
                        secondaryAccent.copy(alpha = 0.22f)
                    )
                )
            )
            .border(
                width = if (pressed) 2.2.dp else 1.8.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        rimColor,
                        Color.White.copy(alpha = 0.86f),
                        secondaryAccent.copy(alpha = 0.95f),
                        rimColor
                    )
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick
            )
    ) {
        // Glossy top glass reflection streak
        Box(
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .height(10.dp)
                .align(Alignment.TopCenter)
                .padding(top = 2.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.28f),
                            Color.White.copy(alpha = 0.03f)
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textDirection = TextDirection.Rtl
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(iconTint.copy(alpha = 0.36f), Color.Transparent)
                            )
                        )
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        if (showDot) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = (-6).dp, y = 4.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF3B5C))
                    .border(1.2.dp, Color.White, CircleShape)
            )
        }
    }
}

/**
 * Glossy circular neon top-bar icon button with optional red alert badge (!).
 */
@Composable
fun GlossyCircleIconButton(
    icon: ImageVector,
    iconTint: Color,
    ringColor: Color,
    contentDescription: String,
    testTag: String,
    showAlertBadge: Boolean = false,
    size: Dp = 40.dp,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 560f),
        label = "circle_btn_scale"
    )
    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    ambientColor = ringColor.copy(alpha = 0.65f),
                    spotColor = ringColor.copy(alpha = 0.7f)
                )
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1A2D66),
                            Color(0xFF0A122C),
                            Color(0xFF04091A)
                        )
                    )
                )
                .border(
                    width = 1.8.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF7CF4FF),
                            ringColor,
                            Color(0xFF7C3AED)
                        )
                    ),
                    shape = CircleShape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(size * 0.54f)
            )
        }
        if (showAlertBadge) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF2442))
                    .border(1.2.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "!",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 10.sp
                )
            }
        }
    }
}

/**
 * Crisp layered 3D golden coin icon with embossed "$" mark and glossy rim reflection.
 */
@Composable
fun GoldenCoinGraphic(modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier = modifier) {
        val r = size.minDimension * 0.5f
        val c = Offset(size.width * 0.5f, size.height * 0.5f)
        // Outer glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFFC845).copy(alpha = 0.45f), Color.Transparent),
                center = c,
                radius = r * 1.15f
            ),
            radius = r * 1.15f,
            center = c
        )
        // Dark bronze side rim
        drawCircle(
            color = Color(0xFFB45309),
            radius = r * 0.94f,
            center = Offset(c.x, c.y + r * 0.06f)
        )
        // Metallic gold body
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFF3A1), Color(0xFFFFC42E), Color(0xFFF59E0B), Color(0xFFD97706)),
                start = Offset(c.x - r * 0.7f, c.y - r * 0.8f),
                end = Offset(c.x + r * 0.7f, c.y + r * 0.8f)
            ),
            radius = r * 0.92f,
            center = c
        )
        // Inner embossed ring
        drawCircle(
            color = Color(0xFF92400E).copy(alpha = 0.5f),
            radius = r * 0.72f,
            center = c,
            style = Stroke(width = r * 0.09f)
        )
        drawCircle(
            color = Color(0xFFFFF8C5).copy(alpha = 0.85f),
            radius = r * 0.70f,
            center = Offset(c.x - r * 0.02f, c.y - r * 0.02f),
            style = Stroke(width = r * 0.05f)
        )
        // Crisp "$" glyph
        val textLayout = measurer.measure(
            text = "$",
            style = TextStyle(
                color = Color(0xFFFFFCE0),
                fontSize = (r * 1.05f).toSp(),
                fontWeight = FontWeight.Black
            )
        )
        drawText(
            textLayoutResult = textLayout,
            topLeft = Offset(
                x = c.x - textLayout.size.width * 0.5f,
                y = c.y - textLayout.size.height * 0.52f
            )
        )
        // Specular top-left highlight arc
        drawCircle(
            color = Color.White.copy(alpha = 0.45f),
            radius = r * 0.16f,
            center = Offset(c.x - r * 0.36f, c.y - r * 0.38f)
        )
    }
}

/**
 * Stylized 3D golden royal crown with glowing jewels.
 */
@Composable
fun GoldenCrownGraphic(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.12f, h * 0.78f)
            lineTo(w * 0.06f, h * 0.28f)
            lineTo(w * 0.32f, h * 0.52f)
            lineTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.68f, h * 0.52f)
            lineTo(w * 0.94f, h * 0.28f)
            lineTo(w * 0.88f, h * 0.78f)
            close()
        }
        // Soft gold glow underneath
        drawPath(
            path = path,
            color = Color(0xFFFFB703).copy(alpha = 0.45f),
            style = Stroke(width = w * 0.12f, join = StrokeJoin.Round)
        )
        // Main gold fill
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFFF7B2), Color(0xFFFFC82E), Color(0xFFE07A00))
            )
        )
        // Rim outline
        drawPath(
            path = path,
            color = Color(0xFF78350F),
            style = Stroke(width = w * 0.04f, join = StrokeJoin.Round)
        )
        // Base band
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFFD97706), Color(0xFFFFF3A1), Color(0xFFB45309))
            ),
            topLeft = Offset(w * 0.11f, h * 0.74f),
            size = Size(w * 0.78f, h * 0.16f),
            cornerRadius = CornerRadius(h * 0.07f)
        )
        // Tip pearls
        drawCircle(Color(0xFFFFFCE0), w * 0.065f, Offset(w * 0.06f, h * 0.26f))
        drawCircle(Color(0xFFFFFCE0), w * 0.075f, Offset(w * 0.50f, h * 0.12f))
        drawCircle(Color(0xFFFFFCE0), w * 0.065f, Offset(w * 0.94f, h * 0.26f))
        // Tiny center ruby jewel
        drawCircle(Color(0xFFFF4D6D), w * 0.052f, Offset(w * 0.50f, h * 0.62f))
    }
}

/**
 * Hero golden 3D Persian title "مارستان" with tilted crown, neon cyan orbital ring, and tagline.
 */
@Composable
fun MarstanHeroLogo(
    titleSize: TextUnit = 54.sp,
    modifier: Modifier = Modifier
) {
    val pulse = rememberInfiniteTransition(label = "hero_logo_pulse")
    val glowAlpha by pulse.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.90f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_glow_alpha"
    )
    val measurer = rememberTextMeasurer()
    val appName = stringResource(R.string.app_name)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
        ) {
            // Neon cyan & violet orbital energy swoosh behind logo
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
            ) {
                val w = size.width
                val h = size.height
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF00D4FF).copy(alpha = 0.30f * glowAlpha),
                            Color(0xFF7C3AED).copy(alpha = 0.14f * glowAlpha),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset(w * 0.04f, h * 0.04f),
                    size = Size(w * 0.92f, h * 0.92f)
                )
                val swoosh = Path().apply {
                    moveTo(w * 0.05f, h * 0.72f)
                    cubicTo(w * 0.25f, h * 0.98f, w * 0.78f, h * 0.96f, w * 0.94f, h * 0.46f)
                }
                drawPath(
                    path = swoosh,
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Color(0xFF00E5FF), Color(0xFFA855F7), Color.Transparent)
                    ),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Layered 3D golden Persian title "مارستان"
            Box(contentAlignment = Alignment.Center) {
                // Thick dark outline / depth shadow layer
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                ) {
                    val baseStyle = TextStyle(
                        fontSize = titleSize,
                        fontWeight = FontWeight.Black,
                        textDirection = TextDirection.Rtl
                    )
                    val layout = measurer.measure(appName, style = baseStyle)
                    val x = (size.width - layout.size.width) * 0.5f
                    val y = (size.height - layout.size.height) * 0.52f

                    // Deep drop shadow
                    drawText(
                        textLayoutResult = layout,
                        color = Color(0xFF1A0700).copy(alpha = 0.85f),
                        topLeft = Offset(x, y + 6.dp.toPx())
                    )
                    // Dark amber extruded 3D rim
                    drawText(
                        textLayoutResult = measurer.measure(
                            appName,
                            style = baseStyle.copy(
                                color = Color(0xFF782800),
                                drawStyle = Stroke(width = 8.dp.toPx(), join = StrokeJoin.Round)
                            )
                        ),
                        topLeft = Offset(x, y + 2.dp.toPx())
                    )
                    // Neon amber outer halo
                    drawText(
                        textLayoutResult = measurer.measure(
                            appName,
                            style = baseStyle.copy(
                                color = Color(0xFFFFB703).copy(alpha = 0.5f * glowAlpha),
                                drawStyle = Stroke(width = 12.dp.toPx(), join = StrokeJoin.Round)
                            )
                        ),
                        topLeft = Offset(x, y)
                    )
                    // Glossy bright gold fill
                    drawText(
                        textLayoutResult = measurer.measure(
                            appName,
                            style = baseStyle.copy(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFFFFFBE0),
                                        Color(0xFFFFDC4D),
                                        Color(0xFFFFA800),
                                        Color(0xFFD96B00)
                                    )
                                )
                            )
                        ),
                        topLeft = Offset(x, y)
                    )
                }

                // Tilted golden crown perched on upper-right edge of the logo
                GoldenCrownGraphic(
                    modifier = Modifier
                        .size(46.dp)
                        .align(Alignment.TopEnd)
                        .offset(x = (-18).dp, y = (-12).dp)
                        .graphicsLayer { rotationZ = 14f }
                )
            }
        }

        // Tagline flanked by glowing golden tapered lines
        Row(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .offset(y = (-6).dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color(0xFFFFC845))
                        )
                    )
            )
            Text(
                text = stringResource(R.string.menu_hero_tagline),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textDirection = TextDirection.Rtl
                ),
                color = Color(0xFFFFD866),
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFFFFC845), Color.Transparent)
                        )
                    )
            )
        }
    }
}

/**
 * Lightweight animated floating neon orbs giving the illustrated arena backdrop living energy.
 */
@Composable
fun AnimatedMenuParticles(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "menu_particles")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "menu_particle_phase"
    )
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val orbs = arrayOf(
            // (baseX, baseY, radius, colorHex, speedMult, phaseOffset)
            floatArrayOf(0.32f, 0.20f, 5.5f, 0f, 1f, 0.2f),
            floatArrayOf(0.55f, 0.34f, 6.0f, 1f, 1.3f, 1.1f),
            floatArrayOf(0.24f, 0.48f, 4.5f, 2f, 0.9f, 2.3f),
            floatArrayOf(0.58f, 0.62f, 6.5f, 0f, 1.2f, 3.0f),
            floatArrayOf(0.11f, 0.86f, 5.0f, 1f, 1.1f, 4.1f),
            floatArrayOf(0.60f, 0.82f, 4.0f, 3f, 1.4f, 5.0f),
            floatArrayOf(0.46f, 0.14f, 4.0f, 2f, 0.8f, 2.0f),
            floatArrayOf(0.95f, 0.72f, 5.0f, 0f, 1.1f, 1.7f)
        )
        val colors = arrayOf(
            Color(0xFFFF38D1),
            Color(0xFF22D3EE),
            Color(0xFFFFC845),
            Color(0xFF00F5A0)
        )
        for (orb in orbs) {
            val t = phase * orb[4] + orb[5]
            val cx = w * orb[0] + sin(t) * 14f
            val cy = h * orb[1] + cos(t * 0.85f) * 10f
            val c = colors[orb[3].toInt()]
            val alpha = 0.45f + 0.35f * (0.5f + 0.5f * sin(t * 1.4f))
            val r = orb[2].dp.toPx()
            drawCircle(
                color = c.copy(alpha = alpha * 0.42f),
                radius = r * 2.4f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = c.copy(alpha = alpha),
                radius = r,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color.White.copy(alpha = alpha * 0.85f),
                radius = r * 0.36f,
                center = Offset(cx - r * 0.25f, cy - r * 0.25f)
            )
        }
    }
}
