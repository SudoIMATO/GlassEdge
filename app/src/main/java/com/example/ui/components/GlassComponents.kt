package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.model.ExecutionGrade
import com.example.ui.glass.LocalLiquidClock
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.SemanticColors
import com.example.ui.theme.TabularMonoStyle
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun GlassEdgeLogo(
    size: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    val clock = LocalLiquidClock.current
    Box(
        modifier = modifier
            .size(size)
            .drawBehind {
                val t = if (clock.isBalancedOrFull) clock.timeSeconds.value else 0f
                val pulse = 0.20f + 0.10f * sin(t * 1.4f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = pulse),
                            SemanticColors.Win.copy(alpha = pulse * 0.35f),
                            Color.Transparent
                        )
                    ),
                    radius = this.size.maxDimension * 0.72f
                )
            }
            .clip(RoundedCornerShape(size * 0.26f)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.glassedge_logo),
            contentDescription = stringResource(R.string.cd_app_logo),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun StatusPulseDot(
    color: Color,
    size: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    val clock = LocalLiquidClock.current
    Canvas(modifier = modifier.size(size * 2.2f)) {
        val t = if (clock.isFullLiquid) clock.timeSeconds.value else 0.5f
        val wave = (0.5f + 0.5f * sin(t * 2.4f))
        val innerR = size.toPx() * 0.5f
        drawCircle(
            color = color.copy(alpha = 0.18f + 0.22f * wave),
            radius = innerR * (1.25f + 0.75f * wave)
        )
        drawCircle(color = color, radius = innerR)
    }
}

@Composable
fun GradeBadge(
    grade: ExecutionGrade?,
    modifier: Modifier = Modifier
) {
    val clock = LocalLiquidClock.current
    val palette = LocalGlassPalette.current
    val label = grade?.label ?: "—"
    val isAPlus = grade == ExecutionGrade.A_PLUS
    val bgColor = when (grade) {
        ExecutionGrade.A_PLUS -> Color.White.copy(alpha = 0.18f)
        ExecutionGrade.A -> SemanticColors.Win.copy(alpha = 0.18f)
        ExecutionGrade.B -> Color.White.copy(alpha = 0.12f)
        ExecutionGrade.C -> SemanticColors.Warning.copy(alpha = 0.18f)
        ExecutionGrade.F -> SemanticColors.Loss.copy(alpha = 0.18f)
        null -> Color.White.copy(alpha = 0.08f)
    }
    val textColor = when (grade) {
        ExecutionGrade.A_PLUS -> SemanticColors.GradeAPlusEnd
        ExecutionGrade.A -> SemanticColors.Win
        ExecutionGrade.B -> palette.textPrimary
        ExecutionGrade.C -> SemanticColors.Warning
        ExecutionGrade.F -> SemanticColors.Loss
        null -> palette.textMuted
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .drawBehind {
                if (isAPlus) {
                    val t = if (clock.isBalancedOrFull) clock.timeSeconds.value else 0f
                    val shift = ((t * 0.45f) % 1f) * size.width * 2f - size.width * 0.5f
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.18f),
                                SemanticColors.GradeAPlusEnd.copy(alpha = 0.34f),
                                Color.White.copy(alpha = 0.14f)
                            ),
                            start = Offset(shift, 0f),
                            end = Offset(shift + size.width * 0.9f, size.height)
                        )
                    )
                } else {
                    drawRect(bgColor)
                }
            }
            .border(
                width = 0.75.dp,
                color = textColor.copy(alpha = if (isAPlus) 0.65f else 0.35f),
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            ),
            color = textColor
        )
    }
}

@Composable
fun CategoryBadge(
    category: String,
    text: String,
    modifier: Modifier = Modifier
) {
    val color = when (category.uppercase()) {
        "HTF" -> SemanticColors.HtfColor
        "CONF" -> SemanticColors.ConfColor
        "BONUS" -> SemanticColors.BonusColor
        "LIQ" -> SemanticColors.LiqColor
        else -> LocalGlassPalette.current.accentSecondary
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(color.copy(alpha = 0.12f))
            .border(0.75.dp, color.copy(alpha = 0.34f), RoundedCornerShape(9.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = category.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                color = color
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = LocalGlassPalette.current.textPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun LiquidChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    leadingIcon: ImageVector? = null
) {
    val palette = LocalGlassPalette.current
    val active = accentColor ?: Color.White
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "chipScale"
    )
    val bg = if (selected) active.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f)
    val border = if (selected) active.copy(alpha = 0.62f) else Color.White.copy(alpha = 0.16f)
    val textColor = if (selected) Color.White else palette.textSecondary

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(0.9.dp, border, RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null, // global water-drop ripple handles feedback!
                onClick = onClick
            )
            .padding(horizontal = 13.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) active else palette.textSecondary,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                color = textColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun LiquidProgressRing(
    progress: Float,
    centerTitle: String,
    centerSubtitle: String,
    ringSize: Dp = 84.dp,
    accentColor: Color = SemanticColors.Win,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val clock = LocalLiquidClock.current
    val animProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessLow),
        label = "ringProgress"
    )

    Box(modifier = modifier.size(ringSize), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 6.5.dp.toPx()
            val inset = stroke / 2f + 2f
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            val t = if (clock.isFullLiquid) clock.timeSeconds.value else 0f

            // Crystal track ring
            drawArc(
                color = Color.White.copy(alpha = 0.14f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )

            // Liquid wave shimmer inside ring
            if (animProgress > 0.01f) {
                val fillRadius = (size.minDimension / 2f) - stroke - 3f
                val waterY = center.y + fillRadius - (fillRadius * 2f * animProgress)
                val wavePath = Path().apply {
                    moveTo(0f, size.height)
                    val steps = 24
                    for (i in 0..steps) {
                        val x = (i.toFloat() / steps) * size.width
                        val wave = sin((x / size.width) * 2f * PI + t * 2.2f).toFloat() * 3.2f
                        lineTo(x, waterY + wave)
                    }
                    lineTo(size.width, size.height)
                    close()
                }
                val clipCircle = Path().apply {
                    addOval(androidx.compose.ui.geometry.Rect(center = center, radius = fillRadius))
                }
                drawContext.canvas.save()
                drawContext.canvas.clipPath(clipCircle)
                drawPath(
                    path = wavePath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.28f),
                            accentColor.copy(alpha = 0.08f)
                        ),
                        startY = waterY,
                        endY = size.height
                    )
                )
                drawContext.canvas.restore()
            }

            // Crisp optical arc
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(accentColor, Color.White.copy(alpha = 0.9f), accentColor)
                ),
                startAngle = -90f,
                sweepAngle = 360f * animProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerTitle,
                style = TabularMonoStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            Text(
                text = centerSubtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = palette.textSecondary
            )
        }
    }
}

@Composable
fun RollingMetricText(
    value: Double,
    formatter: (Double) -> String,
    color: Color,
    fontSize: TextUnit = 20.sp,
    fontWeight: FontWeight = FontWeight.Bold,
    modifier: Modifier = Modifier
) {
    val animated by animateFloatAsState(
        targetValue = value.toFloat(),
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "rollingNum"
    )
    Text(
        text = formatter(animated.toDouble()),
        style = TabularMonoStyle.copy(fontSize = fontSize, fontWeight = fontWeight),
        color = color,
        maxLines = 1,
        modifier = modifier
    )
}

@Composable
fun AnimatedEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val clock = LocalLiquidClock.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.size(92.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val t = if (clock.isFullLiquid) clock.timeSeconds.value else 0.5f
                for (ring in 0..2) {
                    val phase = ((t * 0.35f + ring * 0.33f) % 1f)
                    val r = size.minDimension * (0.28f + phase * 0.24f)
                    drawCircle(
                        color = Color.White.copy(alpha = (1f - phase) * 0.28f),
                        radius = r,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(0.9.dp, Color.White.copy(alpha = 0.24f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(4.dp))
            LiquidChip(
                label = actionLabel,
                selected = true,
                onClick = onAction,
                accentColor = Color.White
            )
        }
    }
}
