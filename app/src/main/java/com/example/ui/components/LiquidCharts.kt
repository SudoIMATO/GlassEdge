package com.example.ui.components

import android.graphics.PathMeasure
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
import kotlin.math.sin

/**
 * Silky monochrome iPhone Liquid Glass cumulative P&L curve with crisp horizontal gridlines,
 * subtle Y-axis & date labels, monotone cubic Hermite spline, and PathMeasure travelling droplet.
 */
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

    val values = points.map { it.actualEquity }
    val minVal = min(0.0, values.minOrNull() ?: 0.0)
    val maxVal = max(10.0, values.maxOrNull() ?: 10.0)
    val midVal = (maxVal + minVal) * 0.5
    val firstDate = points.firstOrNull { it.date.isNotBlank() }?.date?.takeLast(5) ?: ""
    val midDate = points.getOrNull(points.size / 2)?.date?.takeLast(5) ?: ""
    val lastDate = points.lastOrNull()?.date?.takeLast(5) ?: ""

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            // Subtle Y-axis labels on left
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    TradeCalculator.formatUsd(maxVal, showSign = false),
                    style = TabularMonoStyle.copy(fontSize = 9.sp),
                    color = Color.White.copy(alpha = 0.42f)
                )
                Text(
                    TradeCalculator.formatUsd(if (minVal < 0 && maxVal > 0) 0.0 else midVal, showSign = false),
                    style = TabularMonoStyle.copy(fontSize = 9.sp),
                    color = Color.White.copy(alpha = 0.42f)
                )
                Text(
                    TradeCalculator.formatUsd(minVal, showSign = false),
                    style = TabularMonoStyle.copy(fontSize = 9.sp),
                    color = Color.White.copy(alpha = 0.42f)
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 38.dp)
            ) {
                val rawRange = (maxVal - minVal).coerceAtLeast(1.0)
                val padTop = 8.dp.toPx()
                val padBot = 6.dp.toPx()
                val usableH = (size.height - padTop - padBot).coerceAtLeast(1f)
                val stepX = size.width / (points.size - 1).coerceAtLeast(1)

                fun yFor(v: Double): Float = padTop + usableH - (((v - minVal) / rawRange).toFloat() * usableH)

                // Crisp faint horizontal gridlines
                for (g in 0..2) {
                    val gy = padTop + usableH * (g / 2f)
                    drawLine(
                        color = Color.White.copy(alpha = 0.07f),
                        start = Offset(0f, gy),
                        end = Offset(size.width, gy),
                        strokeWidth = 0.8.dp.toPx()
                    )
                }

                // Zero baseline
                val zeroY = yFor(0.0)
                drawLine(
                    color = Color.White.copy(alpha = 0.16f),
                    start = Offset(0f, zeroY),
                    end = Offset(size.width, zeroY),
                    strokeWidth = 0.9.dp.toPx()
                )

                val coords = points.mapIndexed { i, p ->
                    Offset(i * stepX, yFor(p.actualEquity))
                }
                val path = buildMonotoneCubicPath(coords)
                val fill = Path().apply {
                    addPath(path)
                    lineTo(coords.last().x, zeroY.coerceIn(padTop, size.height))
                    lineTo(coords.first().x, zeroY.coerceIn(padTop, size.height))
                    close()
                }

                // Sleek monochrome frosted area fill
                drawPath(
                    fill,
                    brush = Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = 0.18f),
                        0.55f to Color.White.copy(alpha = 0.04f),
                        1.0f to Color.White.copy(alpha = 0.10f)
                    )
                )
                // Soft outer glass halo
                drawPath(
                    path,
                    color = Color.White.copy(alpha = 0.16f),
                    style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Crisp luminous monochrome curve
                drawPath(
                    path,
                    color = Color(0xFFECEFF4),
                    style = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Smooth PathMeasure travelling droplet along exact spline length
                val t = if (clock.isFullLiquid) clock.timeSeconds.value else 0.99f
                val pos = FloatArray(2)
                val pm = PathMeasure(path.asAndroidPath(), false)
                val totalLen = pm.length
                if (totalLen > 0f) {
                    val frac = (t * 0.20f) % 1f
                    pm.getPosTan(totalLen * frac, pos, null)
                    val glider = Offset(pos[0], pos[1])
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0.20f), Color.Transparent),
                            center = glider,
                            radius = 11.dp.toPx()
                        ),
                        radius = 11.dp.toPx(),
                        center = glider
                    )
                    drawCircle(color = Color.White, radius = 2.4.dp.toPx(), center = glider)
                }

                // Breathing live endpoint dot
                val last = coords.last()
                val pulse = 0.5f + 0.5f * sin(t * 2.5f)
                drawCircle(color = Color.White.copy(alpha = 0.18f + 0.22f * pulse), radius = (5.5f + 3.5f * pulse).dp.toPx(), center = last)
                drawCircle(color = Color.White, radius = 3.2.dp.toPx(), center = last)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 38.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(firstDate, style = TabularMonoStyle.copy(fontSize = 9.sp), color = Color.White.copy(alpha = 0.40f))
            Text(midDate, style = TabularMonoStyle.copy(fontSize = 9.sp), color = Color.White.copy(alpha = 0.40f))
            Text(lastDate, style = TabularMonoStyle.copy(fontSize = 9.sp), color = Color.White.copy(alpha = 0.40f))
        }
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
        animationSpec = tween(durationMillis = 650),
        label = "eqDraw"
    )

    Column(modifier = modifier) {
        val activePoint = selectedIdx?.let { points.getOrNull(it) } ?: points.lastOrNull()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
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
                        style = TabularMonoStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                        color = if ((activePoint?.actualEquity ?: 0.0) >= 0) SemanticColors.Win else SemanticColors.Loss
                    )
                    Text(
                        text = "Plan ${TradeCalculator.formatUsd(activePoint?.planFollowedEquity ?: 0.0)}",
                        style = TabularMonoStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
            }
            if (selectedIdx != null) {
                Text(
                    text = "Reset",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textPrimary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 9.dp, vertical = 4.dp)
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
                .height(215.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        val idx = ((offset.x / size.width) * (points.size - 1)).roundToInt()
                            .coerceIn(0, points.lastIndex)
                        selectedIdx = idx
                    }
                }
                .pointerInput(points) {
                    detectHorizontalDragGestures(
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
            val padY = 16.dp.toPx()
            val chartH = size.height - padY * 2
            val stepX = size.width / (points.size - 1).coerceAtLeast(1)

            fun yFor(v: Double): Float = padY + chartH - (((v - minVal) / range).toFloat() * chartH)

            // Crisp faint horizontal gridlines
            for (g in 0..3) {
                val gy = padY + chartH * (g / 3f)
                drawLine(
                    color = Color.White.copy(alpha = 0.06f),
                    start = Offset(0f, gy),
                    end = Offset(size.width, gy),
                    strokeWidth = 0.8.dp.toPx()
                )
            }

            // Zero baseline
            val zeroY = yFor(0.0)
            drawLine(
                color = Color.White.copy(alpha = 0.22f),
                start = Offset(0f, zeroY),
                end = Offset(size.width, zeroY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
            )

            // Plan-followed curve (frosted silver dashed monotone spline)
            val planCoords = points.mapIndexed { i, p -> Offset(i * stepX, yFor(p.planFollowedEquity)) }
            val planPath = buildMonotoneCubicPath(planCoords)
            drawPath(
                planPath,
                color = Color.White.copy(alpha = 0.65f),
                style = Stroke(
                    width = 1.8.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                )
            )

            // Actual equity monotone spline + soft halo + area gradient
            val actualCoords = points.mapIndexed { i, p -> Offset(i * stepX, yFor(p.actualEquity)) }
            val actualPath = buildMonotoneCubicPath(actualCoords)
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
                    0.0f to eqColor.copy(alpha = 0.26f * drawProgress),
                    0.75f to eqColor.copy(alpha = 0.04f * drawProgress),
                    1.0f to Color.Transparent
                )
            )
            drawPath(
                actualPath,
                color = eqColor.copy(alpha = 0.20f),
                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
            )
            val t = if (clock.isFullLiquid) clock.timeSeconds.value else 0f
            val glintX = ((t * 0.20f) % 1.2f) * size.width
            drawPath(
                actualPath,
                brush = Brush.linearGradient(
                    colors = listOf(eqColor, Color.White, eqColor),
                    start = Offset(glintX - 150f, 0f),
                    end = Offset(glintX + 150f, 0f)
                ),
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Crosshair
            selectedIdx?.let { idx ->
                val p = actualCoords[idx]
                drawLine(
                    color = Color.White.copy(alpha = 0.38f),
                    start = Offset(p.x, 0f),
                    end = Offset(p.x, size.height),
                    strokeWidth = 1.dp.toPx()
                )
                drawCircle(color = eqColor, radius = 6.dp.toPx(), center = p)
                drawCircle(color = Color.White, radius = 2.8.dp.toPx(), center = p)
                drawCircle(color = Color.White.copy(alpha = 0.85f), radius = 4.dp.toPx(), center = planCoords[idx])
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
                Offset(i * stepX, ratio * (size.height * 0.84f) + 8f)
            }
            val path = buildMonotoneCubicPath(coords)
            val area = Path().apply {
                moveTo(0f, 8f)
                addPath(path)
                lineTo(size.width, 8f)
                close()
            }
            drawLine(
                color = Color.White.copy(alpha = 0.22f),
                start = Offset(0f, 8f),
                end = Offset(size.width, 8f),
                strokeWidth = 1.dp.toPx()
            )
            drawPath(
                area,
                brush = Brush.verticalGradient(
                    colors = listOf(SemanticColors.Loss.copy(alpha = 0.06f), SemanticColors.Loss.copy(alpha = 0.36f))
                )
            )
            drawPath(path, color = SemanticColors.Loss, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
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
                Text("10-trade", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
            }
        }
        Canvas(modifier = Modifier.fillMaxWidth().height(135.dp)) {
            val stepX = size.width / (points.size - 1).coerceAtLeast(1)
            val y50 = size.height * 0.5f
            drawLine(
                color = Color.White.copy(alpha = 0.18f),
                start = Offset(0f, y50),
                end = Offset(size.width, y50),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
            )

            val coords5 = points.mapIndexedNotNull { i, p ->
                p.wr5?.let { Offset(i * stepX, size.height - ((it / 100.0).toFloat() * (size.height - 16f) + 8f)) }
            }
            if (coords5.size >= 2) {
                drawPath(buildMonotoneCubicPath(coords5), color = SemanticColors.ConfColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
            }

            val coords10 = points.mapIndexedNotNull { i, p ->
                p.wr10?.let { Offset(i * stepX, size.height - ((it / 100.0).toFloat() * (size.height - 16f) + 8f)) }
            }
            if (coords10.size >= 2) {
                drawPath(buildMonotoneCubicPath(coords10), color = Color.White.copy(alpha = 0.88f), style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round))
            }
        }
    }
}

@Composable
fun MfeMaeBar(
    maeR: Double?,
    mfeR: Double?,
    maeRaw: Double? = null,
    mfeRaw: Double? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val maeVal = maeR?.takeIf { it.isFinite() }?.let { abs(it) }
    val mfeVal = mfeR?.takeIf { it.isFinite() }?.let { abs(it) }
    val maxScale = max(1.5, max(maeVal ?: 0.0, mfeVal ?: 0.0))

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = "MAER ${TradeCalculator.formatMaeR(maeVal)}",
                    style = TabularMonoStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    color = if (maeVal != null) SemanticColors.Loss else palette.textMuted
                )
                if (maeRaw != null && maeRaw.isFinite()) {
                    Text(
                        text = "MAE ${String.format(java.util.Locale.US, "%.2f", abs(maeRaw))}",
                        style = TabularMonoStyle.copy(fontSize = 9.5.sp),
                        color = palette.textMuted
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "MFER ${TradeCalculator.formatMfeR(mfeVal)}",
                    style = TabularMonoStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    color = if (mfeVal != null) SemanticColors.Win else palette.textMuted
                )
                if (mfeRaw != null && mfeRaw.isFinite()) {
                    Text(
                        text = "MFE ${String.format(java.util.Locale.US, "%.2f", abs(mfeRaw))}",
                        style = TabularMonoStyle.copy(fontSize = 9.5.sp),
                        color = palette.textMuted
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color.White.copy(alpha = 0.08f)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val leftFraction = ((maeVal ?: 0.0) / maxScale).toFloat().coerceIn(0f, 1f)
            val rightFraction = ((mfeVal ?: 0.0) / maxScale).toFloat().coerceIn(0f, 1f)
            Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterEnd) {
                if (leftFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(leftFraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(topStart = 5.dp, bottomStart = 5.dp))
                            .background(SemanticColors.Loss.copy(alpha = 0.90f))
                    )
                }
            }
            Box(modifier = Modifier.width(2.dp).fillMaxHeight().background(Color.White.copy(alpha = 0.85f)))
            Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
                if (rightFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(rightFraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(topEnd = 5.dp, bottomEnd = 5.dp))
                            .background(Color(0xFFECEFF4))
                    )
                }
            }
        }
        if (maeVal == null && mfeVal == null) {
            Text(
                text = "Tap Edit to log MAE / MFE excursions",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = palette.textMuted
            )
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
                    val intensity = ((abs(cell?.netPnl ?: 0.0) / maxAbs).toFloat()).coerceIn(0.18f, 0.9f)
                    val bg = when {
                        cell == null || cell.count == 0 -> Color.White.copy(alpha = 0.05f)
                        cell.netPnl > 0 -> SemanticColors.Win.copy(alpha = intensity * 0.50f)
                        cell.netPnl < 0 -> SemanticColors.Loss.copy(alpha = intensity * 0.50f)
                        else -> Color.White.copy(alpha = 0.14f)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(bg)
                            .border(0.6.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(9.dp)),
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

/**
 * Fritsch–Carlson Monotone Cubic Hermite Spline.
 * Guarantees silky C1-continuous curves with ZERO overshoot, ZERO kinks, and ZERO flat humps!
 */
private fun buildMonotoneCubicPath(coords: List<Offset>): Path {
    val path = Path()
    val n = coords.size
    if (n == 0) return path
    path.moveTo(coords[0].x, coords[0].y)
    if (n == 1) return path
    if (n == 2) {
        path.lineTo(coords[1].x, coords[1].y)
        return path
    }

    val dx = FloatArray(n - 1)
    val dy = FloatArray(n - 1)
    val m = FloatArray(n - 1)
    for (i in 0 until n - 1) {
        dx[i] = (coords[i + 1].x - coords[i].x).coerceAtLeast(0.001f)
        dy[i] = coords[i + 1].y - coords[i].y
        m[i] = dy[i] / dx[i]
    }

    val tangents = FloatArray(n)
    tangents[0] = m[0]
    tangents[n - 1] = m[n - 2]
    for (i in 1 until n - 1) {
        if (m[i - 1] * m[i] <= 0f) {
            tangents[i] = 0f
        } else {
            tangents[i] = (m[i - 1] + m[i]) * 0.5f
        }
    }

    // Enforce monotonicity so curve never overshoots data extrema
    for (i in 0 until n - 1) {
        if (abs(m[i]) < 1e-6f) {
            tangents[i] = 0f
            tangents[i + 1] = 0f
        } else {
            val a = tangents[i] / m[i]
            val b = tangents[i + 1] / m[i]
            val s = a * a + b * b
            if (s > 9f) {
                val t = 3f / kotlin.math.sqrt(s)
                tangents[i] = t * a * m[i]
                tangents[i + 1] = t * b * m[i]
            }
        }
    }

    for (i in 0 until n - 1) {
        val h = dx[i]
        val c1 = Offset(coords[i].x + h / 3f, coords[i].y + tangents[i] * h / 3f)
        val c2 = Offset(coords[i + 1].x - h / 3f, coords[i + 1].y - tangents[i + 1] * h / 3f)
        path.cubicTo(c1.x, c1.y, c2.x, c2.y, coords[i + 1].x, coords[i + 1].y)
    }
    return path
}
