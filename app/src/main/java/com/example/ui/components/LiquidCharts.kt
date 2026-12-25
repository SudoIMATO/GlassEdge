package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.math.TradeCalculator
import com.example.core.model.DrawdownPoint
import com.example.core.model.EquityPoint
import com.example.core.model.HeatmapCell
import com.example.core.model.RollingEdgePoint
import com.example.ui.glass.LocalLiquidClock
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.SemanticColors
import com.example.ui.theme.TabularMonoStyle
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun EquitySparkline(
    points: List<EquityPoint>,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val clock = LocalLiquidClock.current
    if (points.size < 2) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text("Log trades to draw equity", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
        }
        return
    }
    val lineColor = if (points.last().actualEquity >= 0) SemanticColors.Win else SemanticColors.Loss
    Canvas(modifier = modifier) {
        val values = points.map { it.actualEquity }
        val minVal = min(0.0, values.minOrNull() ?: 0.0)
        val maxVal = max(10.0, values.maxOrNull() ?: 10.0)
        val range = (maxVal - minVal).coerceAtLeast(1.0)
        val stepX = size.width / (points.size - 1).coerceAtLeast(1)

        val coords = points.mapIndexed { i, p ->
            val x = i * stepX
            val y = size.height - (((p.actualEquity - minVal) / range).toFloat() * (size.height * 0.85f) + size.height * 0.08f)
            Offset(x, y)
        }
        val path = buildSmoothPath(coords)
        val fill = Path().apply {
            addPath(path)
            lineTo(coords.last().x, size.height)
            lineTo(coords.first().x, size.height)
            close()
        }
        drawPath(
            fill,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent)
            )
        )
        drawPath(path, color = lineColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))

        // Luminous travelling glint dot
        val t = if (clock.isFullLiquid) clock.timeSeconds.value else 0.9f
        val progress = (t * 0.28f) % 1f
        val idx = (progress * (coords.size - 1)).toInt().coerceIn(0, coords.lastIndex)
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = 3.2.dp.toPx(),
            center = coords[idx]
        )
        drawCircle(
            color = lineColor.copy(alpha = 0.35f),
            radius = 8.dp.toPx(),
            center = coords[idx]
        )
    }
}

@Composable
fun DualEquityCurveChart(
    points: List<EquityPoint>,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val clock = LocalLiquidClock.current
    var selectedIdx by remember(points) { mutableStateOf<Int?>(null) }
    val drawProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 700),
        label = "eqDraw"
    )

    Column(modifier = modifier) {
        val activePoint = selectedIdx?.let { points.getOrNull(it) } ?: points.lastOrNull()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = activePoint?.let { "${it.label} • ${it.date.ifBlank { "Baseline" }}" } ?: "No data",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Actual ${TradeCalculator.formatUsd(activePoint?.actualEquity ?: 0.0)}",
                        style = TabularMonoStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                        color = if ((activePoint?.actualEquity ?: 0.0) >= 0) SemanticColors.Win else SemanticColors.Loss
                    )
                    Text(
                        text = "Plan ${TradeCalculator.formatUsd(activePoint?.planFollowedEquity ?: 0.0)}",
                        style = TabularMonoStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        color = palette.accentSecondary
                    )
                }
            }
            if (selectedIdx != null) {
                Text(
                    text = "Reset",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accentTertiary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.glassElevated)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        if (points.size < 2) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Log at least 1 trade to view the equity curve.", color = palette.textMuted)
            }
            return@Column
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        val idx = ((offset.x / size.width) * (points.size - 1)).roundToInt()
                            .coerceIn(0, points.lastIndex)
                        selectedIdx = idx
                    }
                }
                .pointerInput(points) {
                    detectHorizontalDragGestures(
                        onDragEnd = { },
                        onHorizontalDrag = { change, _ ->
                            val idx = ((change.position.x / size.width) * (points.size - 1)).roundToInt()
                                .coerceIn(0, points.lastIndex)
                            selectedIdx = idx
                        }
                    )
                }
        ) {
            val allVals = points.flatMap { listOf(it.actualEquity, it.planFollowedEquity) }
            val minVal = min(0.0, allVals.minOrNull() ?: 0.0)
            val maxVal = max(20.0, allVals.maxOrNull() ?: 20.0)
            val range = (maxVal - minVal).coerceAtLeast(1.0)
            val padY = 18.dp.toPx()
            val chartH = size.height - padY * 2
            val stepX = size.width / (points.size - 1).coerceAtLeast(1)

            fun yFor(v: Double): Float = padY + chartH - (((v - minVal) / range).toFloat() * chartH)

            // Zero baseline dashed line
            val zeroY = yFor(0.0)
            drawLine(
                color = palette.glassBorder.copy(alpha = 0.5f),
                start = Offset(0f, zeroY),
                end = Offset(size.width, zeroY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
            )

            // Plan-followed curve (dashed violet)
            val planCoords = points.mapIndexed { i, p -> Offset(i * stepX, yFor(p.planFollowedEquity)) }
            val planPath = buildSmoothPath(planCoords)
            drawPath(
                planPath,
                color = palette.accentSecondary.copy(alpha = 0.85f),
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                )
            )

            // Actual equity curve + luminous area gradient
            val actualCoords = points.mapIndexed { i, p -> Offset(i * stepX, yFor(p.actualEquity)) }
            val actualPath = buildSmoothPath(actualCoords)
            val eqColor = if (points.last().actualEquity >= 0) SemanticColors.Win else SemanticColors.Loss
            val fillPath = Path().apply {
                addPath(actualPath)
                lineTo(actualCoords.last().x, size.height)
                lineTo(actualCoords.first().x, size.height)
                close()
            }
            drawPath(
                fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(eqColor.copy(alpha = 0.25f * drawProgress), Color.Transparent)
                )
            )
            val t = if (clock.isFullLiquid) clock.timeSeconds.value else 0f
            val glintX = ((t * 0.22f) % 1.2f) * size.width
            drawPath(
                actualPath,
                brush = Brush.linearGradient(
                    colors = listOf(eqColor, palette.specularHighlight, eqColor),
                    start = Offset(glintX - 160f, 0f),
                    end = Offset(glintX + 160f, 0f)
                ),
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
            )

            // Crosshair
            selectedIdx?.let { idx ->
                val p = actualCoords[idx]
                drawLine(
                    color = palette.specularHighlight.copy(alpha = 0.45f),
                    start = Offset(p.x, 0f),
                    end = Offset(p.x, size.height),
                    strokeWidth = 1.dp.toPx()
                )
                drawCircle(color = eqColor, radius = 5.5.dp.toPx(), center = p)
                drawCircle(color = Color.White, radius = 2.5.dp.toPx(), center = p)
                drawCircle(color = palette.accentSecondary, radius = 4.dp.toPx(), center = planCoords[idx])
            }
        }
    }
}

@Composable
fun DrawdownAreaChart(
    points: List<DrawdownPoint>,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    if (points.size < 2) {
        Box(modifier = modifier.height(140.dp), contentAlignment = Alignment.Center) {
            Text("No drawdown history yet.", color = palette.textMuted)
        }
        return
    }
    val minDd = points.minOfOrNull { it.drawdownUsd } ?: 0.0
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Underwater Drawdown ($)", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Text(
                "Max ${TradeCalculator.formatUsd(minDd)}",
                style = TabularMonoStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                color = if (minDd < -0.5) SemanticColors.Loss else SemanticColors.Win
            )
        }
        Canvas(modifier = Modifier.fillMaxWidth().height(130.dp)) {
            val worst = min(-10.0, minDd)
            val stepX = size.width / (points.size - 1).coerceAtLeast(1)
            val coords = points.mapIndexed { i, p ->
                val ratio = (p.drawdownUsd / worst).toFloat().coerceIn(0f, 1f)
                Offset(i * stepX, ratio * (size.height * 0.85f) + 8f)
            }
            val path = buildSmoothPath(coords)
            val area = Path().apply {
                moveTo(0f, 8f)
                coords.forEach { lineTo(it.x, it.y) }
                lineTo(size.width, 8f)
                close()
            }
            drawLine(
                color = palette.glassBorder.copy(alpha = 0.5f),
                start = Offset(0f, 8f),
                end = Offset(size.width, 8f),
                strokeWidth = 1.dp.toPx()
            )
            drawPath(
                area,
                brush = Brush.verticalGradient(
                    colors = listOf(SemanticColors.Loss.copy(alpha = 0.08f), SemanticColors.Loss.copy(alpha = 0.40f))
                )
            )
            drawPath(path, color = SemanticColors.Loss, style = Stroke(width = 2.dp.toPx()))
            val worstIdx = points.indexOfFirst { it.drawdownUsd == minDd }.coerceAtLeast(0)
            if (minDd < -0.5) {
                drawCircle(color = SemanticColors.Loss, radius = 4.5.dp.toPx(), center = coords[worstIdx])
                drawCircle(color = Color.White, radius = 2.dp.toPx(), center = coords[worstIdx])
            }
        }
    }
}

@Composable
fun RollingEdgeChart(
    points: List<RollingEdgePoint>,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    if (points.size < 2) {
        Box(modifier = modifier.height(140.dp), contentAlignment = Alignment.Center) {
            Text("Need 2+ trades for rolling edge.", color = palette.textMuted)
        }
        return
    }
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Rolling Ex-BE Win Rate", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("5-trade", style = MaterialTheme.typography.labelSmall, color = SemanticColors.ConfColor)
                Text("10-trade", style = MaterialTheme.typography.labelSmall, color = palette.accentSecondary)
            }
        }
        Canvas(modifier = Modifier.fillMaxWidth().height(135.dp)) {
            val stepX = size.width / (points.size - 1).coerceAtLeast(1)
            val y50 = size.height * 0.5f
            drawLine(
                color = palette.glassBorder.copy(alpha = 0.45f),
                start = Offset(0f, y50),
                end = Offset(size.width, y50),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
            )

            val coords5 = points.mapIndexedNotNull { i, p ->
                p.wr5?.let { Offset(i * stepX, size.height - ((it / 100.0).toFloat() * (size.height - 16f) + 8f)) }
            }
            if (coords5.size >= 2) {
                drawPath(buildSmoothPath(coords5), color = SemanticColors.ConfColor, style = Stroke(width = 2.dp.toPx()))
            }

            val coords10 = points.mapIndexedNotNull { i, p ->
                p.wr10?.let { Offset(i * stepX, size.height - ((it / 100.0).toFloat() * (size.height - 16f) + 8f)) }
            }
            if (coords10.size >= 2) {
                drawPath(buildSmoothPath(coords10), color = palette.accentSecondary, style = Stroke(width = 2.2.dp.toPx()))
            }
        }
    }
}

@Composable
fun MfeMaeBar(
    maeR: Double?,
    mfeR: Double?,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val maeVal = (maeR ?: 0.0).coerceAtLeast(0.0)
    val mfeVal = (mfeR ?: 0.0).coerceAtLeast(0.0)
    val maxScale = max(2.0, max(maeVal, mfeVal))

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                "MAE ${TradeCalculator.formatR(maeR, showSign = false)}",
                style = TabularMonoStyle.copy(fontSize = 11.sp),
                color = SemanticColors.Loss
            )
            Text(
                "MFE ${TradeCalculator.formatR(mfeR, showSign = false)}",
                style = TabularMonoStyle.copy(fontSize = 11.sp),
                color = SemanticColors.Win
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(palette.glassBase),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val leftFraction = (maeVal / maxScale).toFloat().coerceIn(0f, 1f)
            val rightFraction = (mfeVal / maxScale).toFloat().coerceIn(0f, 1f)
            Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterEnd) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(leftFraction)
                        .fillMaxHeight()
                        .background(SemanticColors.Loss.copy(alpha = 0.85f))
                )
            }
            Box(modifier = Modifier.width(2.dp).fillMaxHeight().background(palette.textPrimary.copy(alpha = 0.6f)))
            Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(rightFraction)
                        .fillMaxHeight()
                        .background(SemanticColors.Win.copy(alpha = 0.85f))
                )
            }
        }
    }
}

@Composable
fun HourWeekdayHeatmap(
    cells: List<HeatmapCell>,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val hours = cells.map { it.hourLabel }.distinct()
    val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri")
    val maxAbs = cells.maxOfOrNull { abs(it.netPnl) }?.coerceAtLeast(10.0) ?: 10.0

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.width(46.dp))
            days.forEach { d ->
                Text(
                    d,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        hours.forEach { h ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    h,
                    style = TabularMonoStyle.copy(fontSize = 10.sp),
                    color = palette.textSecondary,
                    modifier = Modifier.width(42.dp)
                )
                days.forEachIndexed { idx, _ ->
                    val cell = cells.find { it.hourLabel == h && it.weekdayIndex == idx }
                    val intensity = ((abs(cell?.netPnl ?: 0.0) / maxAbs).toFloat()).coerceIn(0.15f, 0.9f)
                    val bg = when {
                        cell == null || cell.count == 0 -> palette.glassBase.copy(alpha = 0.35f)
                        cell.netPnl > 0 -> SemanticColors.Win.copy(alpha = intensity * 0.55f)
                        cell.netPnl < 0 -> SemanticColors.Loss.copy(alpha = intensity * 0.55f)
                        else -> SemanticColors.BreakEven.copy(alpha = 0.32f)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(bg)
                            .border(0.6.dp, palette.glassBorder.copy(alpha = 0.25f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (cell != null && cell.count > 0) {
                            Text(
                                text = TradeCalculator.formatUsd(cell.netPnl, showSign = false),
                                style = TabularMonoStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildSmoothPath(coords: List<Offset>): Path {
    val path = Path()
    if (coords.isEmpty()) return path
    path.moveTo(coords[0].x, coords[0].y)
    for (i in 0 until coords.lastIndex) {
        val p0 = coords[i]
        val p1 = coords[i + 1]
        val cx = (p0.x + p1.x) / 2f
        path.cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
    }
    return path
}
