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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalGlassPalette
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-screen pure AMOLED black canvas with subtle drifting cool silver/slate/emerald light wells
 * behind the crystal-clear Liquid Glass cards (zero purple glow!).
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
            val t = if (clock.isFullLiquid) clock.timeSeconds.value else 0.7f
            val w = size.width
            val h = size.height

            // Top-left cool silver moonlight refraction orb
            val o1 = Offset(
                x = w * (0.20f + 0.16f * sin(t * 0.34f)),
                y = h * (0.12f + 0.06f * cos(t * 0.25f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.orb1.copy(alpha = 0.75f), Color.Transparent),
                    center = o1,
                    radius = w * 0.78f
                ),
                center = o1,
                radius = w * 0.78f
            )

            // Center-right faint emerald/glass caustic pool
            val o2 = Offset(
                x = w * (0.85f + 0.12f * cos(t * 0.29f)),
                y = h * (0.44f + 0.10f * sin(t * 0.22f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.orb2.copy(alpha = 0.65f), Color.Transparent),
                    center = o2,
                    radius = w * 0.72f
                ),
                center = o2,
                radius = w * 0.72f
            )

            // Bottom subtle graphite mist orb so the floating bottom capsule refracts light cleanly
            val o3 = Offset(
                x = w * (0.38f + 0.18f * sin(t * 0.21f + 1.4f)),
                y = h * (0.88f + 0.06f * cos(t * 0.26f + 0.8f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.orb3.copy(alpha = 0.65f), Color.Transparent),
                    center = o3,
                    radius = w * 0.68f
                ),
                center = o3,
                radius = w * 0.68f
            )
        }
        content()
    }
}

/**
 * True iPhone Liquid Glass card:
 * - Ultra-clear translucent smoked glass body (shows background light & scrolling layers cleanly)
 * - Optical top-edge convex dome highlight
 * - Bright crisp hairline specular rim sweeping gently with LocalLiquidClock
 * - Water-physics press-scale squish when tapped
 */
@Composable
fun HeroLiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    accentTint: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalGlassPalette.current
    val clock = LocalLiquidClock.current
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.968f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "liquidPress"
    )
    val tint = accentTint ?: Color.White

    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null, // global water-drop ripple handles visual feedback!
            onClick = onClick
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
                // Crystal-clear dark smoked liquid glass fill
                val fillTop = Color.White.copy(alpha = 0.08f + clock.blurIntensity * 0.05f)
                val fillMid = Color(0xFF0A0C10).copy(alpha = 0.42f + clock.blurIntensity * 0.14f)
                val fillBot = Color(0xFF060709).copy(alpha = 0.56f)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        0.0f to fillTop,
                        0.28f to fillMid,
                        1.0f to fillBot
                    ),
                    cornerRadius = cr
                )

                // Optical convex lens dome glow on top edge
                val t = if (clock.isBalancedOrFull) clock.timeSeconds.value else 0.4f
                val domeX = size.width * (0.28f + 0.44f * (0.5f + 0.5f * sin(t * 0.45f)))
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tint.copy(alpha = 0.14f * clock.specularIntensity),
                            Color.Transparent
                        ),
                        center = Offset(domeX, 0f),
                        radius = size.width * 0.78f
                    ),
                    cornerRadius = cr
                )

                // Faint bottom internal bounce reflection
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        0.72f to Color.Transparent,
                        1.0f to Color.White.copy(alpha = 0.055f * clock.specularIntensity)
                    ),
                    cornerRadius = cr
                )
            }
            .drawWithContent {
                drawContent()
                val r = cornerRadius.toPx()
                val strokeW = 0.9.dp.toPx()
                val t = if (clock.isBalancedOrFull) clock.timeSeconds.value else 0f
                val shift = ((t * 0.18f) % 1f) * (size.width + size.height)
                val peakAlpha = (0.52f * clock.specularIntensity).coerceIn(0.14f, 0.72f)
                // Crisp optical glass rim with gentle travelling specular glint
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = peakAlpha * 0.85f),
                            Color.White.copy(alpha = 0.14f),
                            palette.specularHighlight.copy(alpha = peakAlpha * 0.55f),
                            Color.White.copy(alpha = 0.10f)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    ),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = strokeW)
                )
                // Secondary travelling bright crest along edge
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = peakAlpha * 0.7f),
                            Color.Transparent
                        ),
                        start = Offset(shift - size.width * 0.45f, 0f),
                        end = Offset(shift + size.width * 0.15f, size.height)
                    ),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = strokeW)
                )
            }
            .then(clickMod),
        content = content
    )
}

/**
 * Lightweight crystal-clear smoked row card for LazyColumn/LazyGrid.
 * Fast zero-blur draw pass -> locked 60/120 Hz scrolling.
 */
@Composable
fun SmokedGlassRowCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    borderAccent: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.978f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "rowLiquidPress"
    )

    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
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
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.085f),
                            Color(0xFF0A0C10).copy(alpha = 0.48f)
                        )
                    ),
                    cornerRadius = cr
                )
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            (borderAccent ?: Color.White).copy(alpha = if (borderAccent != null) 0.55f else 0.30f),
                            (borderAccent ?: Color.White).copy(alpha = 0.08f)
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    ),
                    topLeft = Offset(0.5f, 0.5f),
                    size = Size(size.width - 1f, size.height - 1f),
                    cornerRadius = cr,
                    style = Stroke(width = 0.85.dp.toPx())
                )
            }
            .then(clickMod),
        content = content
    )
}

/**
 * Floating iPhone Liquid Glass chrome capsule for bottom navigation bar & floating headers.
 * Crystal-clear transparency with bright top glass lip & soft internal refraction.
 */
@Composable
fun FloatingGlassCapsule(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 32.dp,
    scrollRefraction: Float = 0f,
    content: @Composable BoxScope.() -> Unit
) {
    val clock = LocalLiquidClock.current
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .clip(shape)
            .drawBehind {
                val r = cornerRadius.toPx()
                val cr = CornerRadius(r, r)
                val baseAlpha = (0.48f + scrollRefraction * 0.16f).coerceIn(0.42f, 0.72f)
                // Multi-stop optical capsule glass fill
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = 0.16f),
                        0.26f to Color(0xFF0E1117).copy(alpha = baseAlpha),
                        1.0f to Color(0xFF050608).copy(alpha = baseAlpha + 0.16f)
                    ),
                    cornerRadius = cr
                )
                // Subtle specular top lip
                val t = if (clock.isBalancedOrFull) clock.timeSeconds.value else 0f
                val glintX = size.width * (0.20f + 0.60f * (0.5f + 0.5f * sin(t * 0.35f)))
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.50f),
                            Color.White.copy(alpha = 0.14f),
                            Color.White.copy(alpha = 0.38f * clock.specularIntensity)
                        ),
                        start = Offset(glintX - 180f, 0f),
                        end = Offset(glintX + 180f, size.height)
                    ),
                    cornerRadius = cr,
                    style = Stroke(width = 1.dp.toPx())
                )
            },
        content = content
    )
}
