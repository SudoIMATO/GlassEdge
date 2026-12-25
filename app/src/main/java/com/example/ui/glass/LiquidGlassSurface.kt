package com.example.ui.glass

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalGlassPalette
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-screen continuously animated aurora mesh background.
 * Reads LocalLiquidClock strictly inside Canvas draw scope -> ZERO recompositions per frame.
 */
@Composable
fun AmbientLiquidBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val clock = LocalLiquidClock.current

    Box(modifier = modifier.background(palette.canvas)) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val t = if (clock.isFullLiquid) clock.timeSeconds.value else 0.8f
            val w = size.width
            val h = size.height

            // Soft aurora orb 1 (top-left drift)
            val o1 = Offset(
                x = w * (0.22f + 0.18f * sin(t * 0.42f)),
                y = h * (0.14f + 0.08f * cos(t * 0.31f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.orb1.copy(alpha = 0.52f), Color.Transparent),
                    center = o1,
                    radius = w * 0.72f
                ),
                center = o1,
                radius = w * 0.72f
            )

            // Soft aurora orb 2 (mid-right drift)
            val o2 = Offset(
                x = w * (0.82f + 0.15f * cos(t * 0.36f)),
                y = h * (0.48f + 0.11f * sin(t * 0.28f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.orb2.copy(alpha = 0.46f), Color.Transparent),
                    center = o2,
                    radius = w * 0.68f
                ),
                center = o2,
                radius = w * 0.68f
            )

            // Soft aurora orb 3 (bottom subtle emerald/caustic refraction)
            val o3 = Offset(
                x = w * (0.36f + 0.22f * sin(t * 0.26f + 1.6f)),
                y = h * (0.86f + 0.07f * cos(t * 0.33f + 0.8f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.orb3.copy(alpha = 0.34f), Color.Transparent),
                    center = o3,
                    radius = w * 0.62f
                ),
                center = o3,
                radius = w * 0.62f
            )
        }
        content()
    }
}

/**
 * Hero / Floating Chrome Liquid Glass card.
 * Features animated 1dp travelling specular rim sheen, inner caustic glow,
 * and damped spring press feedback with optional haptic tick.
 */
@Composable
fun HeroLiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    accentTint: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val clock = LocalLiquidClock.current
    val haptics = LocalHapticFeedback.current
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.972f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "glassPress"
    )
    val tint = accentTint ?: palette.accentPrimary

    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = ripple(color = palette.specularHighlight.copy(alpha = 0.25f)),
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
        )
    } else Modifier

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .drawBehind {
                val r = cornerRadius.toPx()
                val cr = CornerRadius(r, r)
                val alphaScale = 0.68f + (clock.blurIntensity * 0.28f)
                // Translucent layered dark glass body
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            palette.glassElevated.copy(alpha = alphaScale),
                            palette.glassBase.copy(alpha = alphaScale * 0.96f)
                        )
                    ),
                    cornerRadius = cr
                )
                // Soft inner top caustic highlight
                val t = if (clock.isBalancedOrFull) clock.timeSeconds.value else 0.5f
                val glintX = size.width * (0.25f + 0.5f * (0.5f + 0.5f * sin(t * 0.55f)))
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tint.copy(alpha = 0.14f * clock.specularIntensity),
                            Color.Transparent
                        ),
                        center = Offset(glintX, 0f),
                        radius = size.width * 0.85f
                    ),
                    cornerRadius = cr
                )
            }
            .drawWithContent {
                drawContent()
                val r = cornerRadius.toPx()
                val strokeWidth = 1.dp.toPx()
                val t = if (clock.isBalancedOrFull) clock.timeSeconds.value else 0.0f
                val shift = ((t * 0.22f) % 1f) * (size.width + size.height)
                val specAlpha = (0.34f * clock.specularIntensity).coerceIn(0.08f, 0.55f)
                // Living specular rim sweep
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            palette.glassBorder.copy(alpha = 0.35f),
                            palette.specularHighlight.copy(alpha = specAlpha),
                            palette.accentSecondary.copy(alpha = specAlpha * 0.5f),
                            palette.glassBorder.copy(alpha = 0.22f)
                        ),
                        start = Offset(shift - size.width * 0.6f, 0f),
                        end = Offset(shift + size.width * 0.35f, size.height)
                    ),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = strokeWidth)
                )
            }
            .then(clickMod),
        content = content
    )
}

/**
 * Lightweight "smoked liquid glass" surface for scrolling rows, gallery tiles, and tables.
 * NO live per-row blur -> guarantees silky 60/120 Hz scrolling performance.
 */
@Composable
fun SmokedGlassRowCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    borderAccent: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val clock = LocalLiquidClock.current
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.982f else 1f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
        label = "rowPress"
    )

    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = ripple(color = palette.accentPrimary.copy(alpha = 0.22f)),
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
        )
    } else Modifier

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .drawBehind {
                val r = cornerRadius.toPx()
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            palette.glassElevated.copy(alpha = 0.72f),
                            palette.glassBase.copy(alpha = 0.82f)
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    ),
                    cornerRadius = CornerRadius(r, r)
                )
                drawRoundRect(
                    color = (borderAccent ?: palette.glassBorder).copy(alpha = if (borderAccent != null) 0.42f else 0.55f),
                    topLeft = Offset(0.5f, 0.5f),
                    size = Size(size.width - 1f, size.height - 1f),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = 0.8.dp.toPx())
                )
                if (clock.isFullLiquid && borderAccent != null) {
                    val t = clock.timeSeconds.value
                    val pulse = 0.08f + 0.05f * sin(t * 1.4f)
                    drawRoundRect(
                        color = borderAccent.copy(alpha = pulse),
                        cornerRadius = CornerRadius(r, r)
                    )
                }
            }
            .then(clickMod),
        content = content
    )
}

/**
 * Floating chrome capsule used for bottom nav capsule, top header pills, and segmented bars.
 * Responds dynamically to scrollOffsetRatio for fluid scroll-linked refraction.
 */
@Composable
fun FloatingGlassCapsule(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 30.dp,
    scrollRefraction: Float = 0f, // 0..1 based on scroll depth
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val clock = LocalLiquidClock.current
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .clip(shape)
            .drawBehind {
                val r = cornerRadius.toPx()
                val cr = CornerRadius(r, r)
                val densityAlpha = (0.78f + scrollRefraction * 0.16f).coerceIn(0.65f, 0.96f)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            palette.glassElevated.copy(alpha = densityAlpha),
                            palette.glassBase.copy(alpha = (densityAlpha + 0.05f).coerceAtMost(0.98f))
                        )
                    ),
                    cornerRadius = cr
                )
                val t = if (clock.isBalancedOrFull) clock.timeSeconds.value else 0f
                val sweepX = size.width * (0.15f + 0.7f * (0.5f + 0.5f * sin(t * 0.45f)))
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            palette.glassBorder.copy(alpha = 0.45f),
                            palette.specularHighlight.copy(alpha = (0.28f + scrollRefraction * 0.18f) * clock.specularIntensity),
                            palette.glassBorder.copy(alpha = 0.35f)
                        ),
                        start = Offset(sweepX - 180f, 0f),
                        end = Offset(sweepX + 180f, size.height)
                    ),
                    cornerRadius = cr,
                    style = Stroke(width = 1.dp.toPx())
                )
            },
        content = content
    )
}
