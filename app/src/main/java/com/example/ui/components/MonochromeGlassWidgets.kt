package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.math.TradeCalculator
import com.example.core.model.*
import com.example.ui.glass.HeroLiquidGlassCard
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.TabularMonoStyle
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Crisp 60-tick radial win-rate gauge inspired by monochrome Liquid Glass analytics dashboards.
 */
@Composable
fun SegmentedWinRateGauge(
    winRatePct: Double?,
    size: Dp = 94.dp,
    modifier: Modifier = Modifier
) {
    val pct = (winRatePct ?: 0.0).coerceIn(0.0, 100.0)
    val animFraction by animateFloatAsState(
        targetValue = (pct / 100.0).toFloat(),
        animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessLow),
        label = "tickGauge"
    )
    val labelText = if (winRatePct == null) "—" else "${pct.roundToInt()}%"

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tickCount = 48
            val activeTicks = (tickCount * animFraction).roundToInt()
            val outerR = this.size.minDimension / 2f - 2.dp.toPx()
            val innerR = outerR - 8.5.dp.toPx()
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f

            for (i in 0 until tickCount) {
                val angleRad = ((-90.0 + i * (360.0 / tickCount)) * PI / 180.0)
                val cosA = cos(angleRad).toFloat()
                val sinA = sin(angleRad).toFloat()
                val isLit = i < activeTicks
                drawLine(
                    color = if (isLit) Color(0xFFF3F5F8) else Color.White.copy(alpha = 0.14f),
                    start = Offset(cx + innerR * cosA, cy + innerR * sinA),
                    end = Offset(cx + outerR * cosA, cy + outerR * sinA),
                    strokeWidth = if (isLit) 2.2.dp.toPx() else 1.7.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = labelText,
                style = TabularMonoStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                color = Color.White
            )
            Text(
                text = "win rate",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = Color.White.copy(alpha = 0.56f)
            )
        }
    }
}

/**
 * Monochrome frosted capsule bar comparing Wins vs Losses (e.g. 8W white pill vs 8L smoked track).
 */
@Composable
fun WinsLossesCapsuleBar(
    wins: Int,
    losses: Int,
    modifier: Modifier = Modifier
) {
    val total = (wins + losses).coerceAtLeast(1)
    val winFrac by animateFloatAsState(
        targetValue = (wins.toFloat() / total.toFloat()).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "wlBar"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(17.dp))
    ) {
        if (winFrac > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(winFrac.coerceAtLeast(0.16f))
                    .clip(RoundedCornerShape(17.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFFFFFFFF), Color(0xFFC8CED8))
                        )
                    )
            )
        }
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${wins}W",
                style = TabularMonoStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                color = if (winFrac >= 0.16f) Color(0xFF0A0C10) else Color.White
            )
            Text(
                text = "${losses}L",
                style = TabularMonoStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                color = if (winFrac > 0.88f) Color(0xFF0A0C10) else Color.White
            )
        }
    }
}

/**
 * Horizontal Avg Win RR slider indicator (0 -> 1R -> 2R -> 3R) with glowing white knob.
 */
@Composable
fun RrSliderBar(
    avgWinR: Double,
    modifier: Modifier = Modifier
) {
    val frac by animateFloatAsState(
        targetValue = (avgWinR.toFloat() / 3f).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "rrThumb"
    )
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.12f))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFFECEFF4))
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                val x = (size.width * frac).coerceIn(6.dp.toPx(), size.width - 6.dp.toPx())
                val y = size.height / 2f
                drawCircle(color = Color.White.copy(alpha = 0.25f), radius = 9.dp.toPx(), center = Offset(x, y))
                drawCircle(color = Color.White, radius = 5.5.dp.toPx(), center = Offset(x, y))
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("0", "1R", "2R", "3R").forEach { lbl ->
                Text(lbl, style = TabularMonoStyle.copy(fontSize = 9.sp), color = Color.White.copy(alpha = 0.48f))
            }
        }
    }
}

/**
 * Dual frosted capsule bars comparing Average Win vs Average Loss USD.
 */
@Composable
fun AvgWinLossBars(
    avgWinUsd: Double,
    avgLossUsd: Double,
    modifier: Modifier = Modifier
) {
    val winAbs = abs(avgWinUsd)
    val lossAbs = abs(avgLossUsd)
    val maxVal = maxOf(winAbs, lossAbs, 1.0)
    val winFrac = (winAbs / maxVal).toFloat().coerceIn(0.18f, 1f)
    val lossFrac = (lossAbs / maxVal).toFloat().coerceIn(0.18f, 1f)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Win bar (frosted bright white pill)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.08f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(if (winAbs > 0) winFrac else 0f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFC8CED8))))
            )
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Win", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = if (winAbs > 0) Color(0xFF0A0C10) else Color.White)
                Text(
                    TradeCalculator.formatUsd(winAbs, showSign = false),
                    style = TabularMonoStyle.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Bold),
                    color = if (winAbs > 0 && winFrac > 0.72f) Color(0xFF0A0C10) else Color.White
                )
            }
        }
        // Loss bar (smoked charcoal capsule)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.06f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(if (lossAbs > 0) lossFrac else 0f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF474B54), Color(0xFF2B2E35))))
            )
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Loss", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                Text(
                    TradeCalculator.formatUsd(lossAbs, showSign = false),
                    style = TabularMonoStyle.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
        }
    }
}

/**
 * Sleek "This Week" vertical capsule bar chart matching the monochrome Liquid Glass design.
 */
@Composable
fun ThisWeekBarsCard(
    trades: List<TradeRecord>,
    settings: TradingSettings,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val today = remember { LocalDate.now() }
    val monday = remember(today) { today.with(DayOfWeek.MONDAY) }
    val weekDates = remember(monday) { (0..4).map { monday.plusDays(it.toLong()) } }
    val weekTrades = remember(trades, monday) {
        val start = monday.toString()
        val end = monday.plusDays(6).toString()
        trades.filter { !it.isDeleted && it.date in start..end }
    }
    val weekPnl = weekTrades.sumOf { it.pnl }
    val w = weekTrades.count { TradeCalculator.computeResult(it, settings) == TradeResult.WIN }
    val l = weekTrades.count { TradeCalculator.computeResult(it, settings) == TradeResult.LOSS }
    val wr = if (w + l > 0) (w.toDouble() / (w + l)) * 100.0 else null
    val dailyMap = remember(weekTrades) {
        weekTrades.groupBy { it.date.take(10) }.mapValues { (_, list) -> list.sumOf { it.pnl } }
    }
    val maxAbs = maxOf(dailyMap.values.maxOfOrNull { abs(it) } ?: 1.0, 1.0)

    HeroLiquidGlassCard(cornerRadius = 22.dp, modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("This week", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                Text(
                    "${monday.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)} ${monday.dayOfMonth} to today",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )
            }
            Text(
                TradeCalculator.formatUsd(weekPnl),
                style = TabularMonoStyle.copy(fontSize = 28.sp, fontWeight = FontWeight.Bold),
                color = Color.White
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactPillBadge("Trades", "${weekTrades.size}")
                CompactPillBadge("Win rate", if (wr == null) "—" else "${wr.roundToInt()}%")
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(108.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.Bottom
            ) {
                val letters = listOf("M", "T", "W", "T", "F")
                weekDates.forEachIndexed { idx, date ->
                    val pnl = dailyMap[date.toString()] ?: 0.0
                    val hasTrade = dailyMap.containsKey(date.toString())
                    val barFrac = if (!hasTrade) 0f else (abs(pnl) / maxAbs).toFloat().coerceIn(0.24f, 1f)
                    val isToday = date == today
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (hasTrade) TradeCalculator.formatUsd(pnl) else "",
                            style = TabularMonoStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold),
                            color = if (pnl >= 0) Color.White else Color.White.copy(alpha = 0.65f),
                            maxLines = 1
                        )
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(64.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.06f)),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            if (barFrac > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(barFrac)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (pnl >= 0) {
                                                Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFBAC2CE)))
                                            } else {
                                                Brush.verticalGradient(listOf(Color(0xFF9EA5B2), Color(0xFF686E78)))
                                            }
                                        )
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                letters[idx],
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isToday) Color.White else palette.textMuted
                            )
                            if (isToday) {
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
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
fun CompactPillBadge(label: String, value: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .border(0.6.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (label.isNotBlank()) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Color.White.copy(alpha = 0.56f))
        }
        Text(value, style = TabularMonoStyle.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold), color = Color.White)
    }
}

private data class RadarAxis(
    val label: String,
    val score: Int,
    val explanation: String
)

/**
 * Interactive 5-axis Liquid Score Radar matching the monochrome pentagonal radar dashboard.
 */
@Composable
fun LiquidScoreRadarCard(
    analytics: AnalyticsSnapshot,
    settings: TradingSettings,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val core = analytics.core
    val risk = analytics.riskLab

    val axes = remember(core, risk, settings) {
        val avgW = abs(core.avgWinUsd)
        val avgL = abs(core.avgLossUsd)
        val ratio = if (avgL > 0.01) avgW / avgL else 1.0
        val breakEvenWr = 100.0 / (1.0 + ratio)
        val wrVal = core.exBeWinRate ?: 0.0
        val wrScore = if (core.totalTrades == 0) 0 else {
            (40.0 + ((wrVal - breakEvenWr) / (100.0 - breakEvenWr).coerceAtLeast(1.0)) * 60.0)
                .roundToInt().coerceIn(0, 100)
        }
        val pfVal = core.profitFactor ?: if (core.grossProfit > 0) 3.0 else 0.0
        val pfScore = if (core.totalTrades == 0) 0 else ((pfVal / 2.2) * 100.0).roundToInt().coerceIn(0, 100)
        val rScore = if (core.totalTrades == 0) 0 else (40.0 + core.avgR * 60.0).roundToInt().coerceIn(0, 100)
        val consVal = risk.consistencyScorePct
        val consScore = when {
            core.totalTrades == 0 || core.netPnl <= 0 -> 0
            consVal == null -> 0
            consVal <= risk.consistencyCapPct -> 100
            else -> ((risk.consistencyCapPct / consVal.coerceAtLeast(1.0)) * 100.0).roundToInt().coerceIn(0, 100)
        }
        val discScore = if (core.totalTrades == 0) 0 else {
            ((core.planAdherencePct * 0.6) + (core.trade1CompliancePct * 0.4)).roundToInt().coerceIn(0, 100)
        }
        listOf(
            RadarAxis(
                "Win rate", wrScore,
                "You won ${core.wins} of ${core.wins + core.losses} decided trades (${wrVal.roundToInt()}%). Break-even is ${breakEvenWr.roundToInt()}% at ${String.format(Locale.US, "%.1f", ratio)}x win/loss ratio."
            ),
            RadarAxis(
                "Profit factor", pfScore,
                "Gross profit vs gross loss is PF ${TradeCalculator.formatPf(core.profitFactor)}. PF 1.0 breaks even; above 2.0 approaches a full 100."
            ),
            RadarAxis(
                "Avg R", rScore,
                "Your average return per trade is ${TradeCalculator.formatR(core.avgR)}. Positive expectancy lifts your score above the 40 baseline."
            ),
            RadarAxis(
                "Consistency", consScore,
                if (consVal == null) "Consistency activates once net P&L is positive and stays beneath your ${risk.consistencyCapPct.toInt()}% best-day cap."
                else "Your best day accounts for ${String.format(Locale.US, "%.1f", consVal)}% of net profit against a ${risk.consistencyCapPct.toInt()}% target cap."
            ),
            RadarAxis(
                "Discipline", discScore,
                "Plan adherence is ${core.planAdherencePct.roundToInt()}% and Trade #1 charter compliance is ${core.trade1CompliancePct.roundToInt()}%."
            )
        )
    }

    val overall = remember(axes) { if (axes.isEmpty()) 0 else axes.map { it.score }.average().roundToInt() }
    var selectedIdx by remember { mutableIntStateOf(0) }
    val selected = axes[selectedIdx]

    HeroLiquidGlassCard(cornerRadius = 22.dp, modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column {
                    Text("LIQUID SCORE", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    Text("All time • ${core.totalTrades} trades", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                }
                Text(
                    "$overall",
                    style = TabularMonoStyle.copy(fontSize = 32.sp, fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }

            // Pentagon radar chart + clickable labels
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .size(164.dp)
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val radius = size.minDimension / 2f - 4.dp.toPx()

                    fun pointAt(axis: Int, fraction: Float): Offset {
                        val angle = (-90.0 + axis * 72.0) * PI / 180.0
                        return Offset(cx + radius * fraction * cos(angle).toFloat(), cy + radius * fraction * sin(angle).toFloat())
                    }

                    // Concentric pentagon web
                    for (ring in listOf(0.25f, 0.5f, 0.75f, 1f)) {
                        val poly = Path().apply {
                            for (i in 0..4) {
                                val p = pointAt(i, ring)
                                if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                            }
                            close()
                        }
                        drawPath(poly, color = Color.White.copy(alpha = 0.08f), style = Stroke(width = 0.9.dp.toPx()))
                    }
                    // Spokes
                    for (i in 0..4) {
                        drawLine(Color.White.copy(alpha = 0.07f), Offset(cx, cy), pointAt(i, 1f), strokeWidth = 0.8.dp.toPx())
                    }

                    // Active score polygon
                    val scorePath = Path().apply {
                        axes.forEachIndexed { i, axis ->
                            val frac = (axis.score / 100f).coerceIn(0.04f, 1f)
                            val p = pointAt(i, frac)
                            if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                        }
                        close()
                    }
                    drawPath(scorePath, color = Color.White.copy(alpha = 0.14f))
                    drawPath(scorePath, color = Color.White.copy(alpha = 0.86f), style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round))

                    // Selected vertex glowing dot
                    val activeFrac = (selected.score / 100f).coerceIn(0.04f, 1f)
                    val activePt = pointAt(selectedIdx, activeFrac)
                    drawCircle(color = Color.White.copy(alpha = 0.25f), radius = 10.dp.toPx(), center = activePt)
                    drawCircle(color = Color.White, radius = 4.2.dp.toPx(), center = activePt)
                }

                // Tappable axis labels anchored cleanly around the pentagon
                RadarLabel("Win rate", selectedIdx == 0, { selectedIdx = 0 }, Modifier.align(Alignment.TopCenter))
                RadarLabel("Profit factor", selectedIdx == 1, { selectedIdx = 1 }, Modifier.align(Alignment.TopEnd).padding(top = 56.dp))
                RadarLabel("Avg R", selectedIdx == 2, { selectedIdx = 2 }, Modifier.align(Alignment.BottomEnd).padding(bottom = 14.dp, end = 16.dp))
                RadarLabel("Consistency", selectedIdx == 3, { selectedIdx = 3 }, Modifier.align(Alignment.BottomStart).padding(bottom = 14.dp, start = 4.dp))
                RadarLabel("Discipline", selectedIdx == 4, { selectedIdx = 4 }, Modifier.align(Alignment.TopStart).padding(top = 56.dp))
            }

            // Explanation block
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(selected.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                    Text("${selected.score}", style = TabularMonoStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold), color = Color.White)
                }
                Text(selected.explanation, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }

            // 5 bottom quick score columns
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                axes.forEachIndexed { idx, ax ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { selectedIdx = idx }
                            )
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            "${ax.score}",
                            style = TabularMonoStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                            color = if (idx == selectedIdx) Color.White else Color.White.copy(alpha = 0.56f)
                        )
                        Text(
                            ax.label.split(" ").first(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = if (idx == selectedIdx) Color.White else palette.textMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RadarLabel(label: String, active: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 10.5.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
        ),
        color = if (active) Color.White else Color.White.copy(alpha = 0.56f),
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 6.dp, vertical = 4.dp)
    )
}

private enum class CalendarUnit(val label: String) { USD("$"), R("R"), PCT("%") }

/**
 * Rebuilt Monochrome Dark Liquid-Glass P&L Calendar:
 * - Zero bright opaque gray empty boxes!
 * - Frosted bright white-silver winning tiles with crisp dark P&L + mini win-rate intensity bar
 * - Sleek smoked slate losing tiles with crisp white P&L
 * - Borderless subtle weekend dates & crisp white outline on today
 * - Interactive $ / R / % unit switcher & month stepper
 */
@Composable
fun MonochromePnlCalendarCard(
    calendarMonth: YearMonth,
    calendarWeeks: List<CalendarWeekRow>,
    settings: TradingSettings,
    onShiftMonth: (Long) -> Unit,
    onDayClick: (CalendarDaySummary) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    var unit by remember { mutableStateOf(CalendarUnit.USD) }
    val todayStr = remember { LocalDate.now().toString() }
    val allDays = remember(calendarWeeks) { calendarWeeks.flatMap { it.days }.filterNotNull() }
    val monthNet = allDays.sumOf { it.pnl }
    val tradingDays = allDays.count { it.tradeCount > 0 }
    val maxAbsDay = remember(allDays) { allDays.maxOfOrNull { abs(it.pnl) }?.coerceAtLeast(1.0) ?: 1.0 }
    val riskBase = settings.riskPerTradeUsd.takeIf { it > 0 } ?: 20.0
    val acctBase = settings.accountSize.takeIf { it > 0 } ?: 5000.0

    fun formatValue(pnl: Double): String = when (unit) {
        CalendarUnit.USD -> {
            val v = pnl.roundToInt()
            if (v > 0) "+$v" else if (v < 0) "$v" else "0"
        }
        CalendarUnit.R -> {
            val r = pnl / riskBase
            if (abs(r) < 0.05) "0R" else String.format(Locale.US, "%+.1fR", r)
        }
        CalendarUnit.PCT -> {
            val p = (pnl / acctBase) * 100.0
            if (abs(p) < 0.05) "0%" else String.format(Locale.US, "%+.1f%%", p)
        }
    }

    HeroLiquidGlassCard(cornerRadius = 22.dp, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header: title + net month + unit segmented toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("P&L Calendar", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(
                        TradeCalculator.formatUsd(monthNet),
                        style = TabularMonoStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                        color = if (monthNet >= 0) Color.White else Color.White.copy(alpha = 0.68f)
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.07f))
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    CalendarUnit.entries.forEach { u ->
                        val active = unit == u
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) Color(0xFF282B31) else Color.Transparent)
                                .border(if (active) 0.7.dp else 0.dp, if (active) Color.White.copy(alpha = 0.28f) else Color.Transparent, RoundedCornerShape(8.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { unit = u }
                                )
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                u.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Medium),
                                color = if (active) Color.White else palette.textMuted
                            )
                        }
                    }
                }
            }

            // Month switcher row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${calendarMonth.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)} ${calendarMonth.year}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(0.6.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                ) {
                    IconButton(onClick = { onShiftMonth(-1) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onShiftMonth(1) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Weekday Headers (M T W T F S S)
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                    Text(
                        text = d,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = palette.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Calendar Weeks
            calendarWeeks.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    week.days.forEachIndexed { dayIdx, day ->
                        val isWeekend = dayIdx >= 5
                        if (day == null) {
                            Spacer(modifier = Modifier.weight(1f).height(52.dp))
                        } else {
                            val isToday = day.date == todayStr
                            val hasTrades = day.tradeCount > 0
                            val isWin = hasTrades && day.pnl > settings.breakevenThreshold
                            val isLoss = hasTrades && day.pnl < -settings.breakevenThreshold
                            val wrPct = if (day.wins + day.losses > 0) ((day.wins * 100f) / (day.wins + day.losses)).roundToInt() else 0
                            val barLen = (abs(day.pnl) / maxAbsDay).toFloat().coerceIn(0.18f, 1f)

                            val cellBrush: Brush = when {
                                isWin -> Brush.verticalGradient(listOf(Color(0xFFECEEF2), Color(0xFFCFD4DC)))
                                isLoss -> Brush.verticalGradient(listOf(Color(0xFF42454D), Color(0xFF2B2D33)))
                                hasTrades -> Brush.verticalGradient(listOf(Color(0xFF262930), Color(0xFF1A1C21)))
                                isWeekend -> Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                                else -> Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.045f), Color.White.copy(alpha = 0.025f)))
                            }
                            val borderColor = when {
                                isToday -> Color.White
                                isWin -> Color.White.copy(alpha = 0.90f)
                                isLoss -> Color.White.copy(alpha = 0.16f)
                                hasTrades -> Color.White.copy(alpha = 0.14f)
                                isWeekend -> Color.Transparent
                                else -> Color.White.copy(alpha = 0.07f)
                            }
                            val dayTextColor = when {
                                isWin -> Color(0xFF121418).copy(alpha = 0.72f)
                                isToday -> Color.White
                                isWeekend -> palette.textMuted.copy(alpha = 0.7f)
                                hasTrades -> Color.White.copy(alpha = 0.78f)
                                else -> palette.textMuted
                            }
                            val pnlTextColor = if (isWin) Color(0xFF0A0C10) else Color.White

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(cellBrush)
                                    .border(if (isToday) 1.5.dp else 0.7.dp, borderColor, RoundedCornerShape(10.dp))
                                    .clickable(enabled = hasTrades) { onDayClick(day) }
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${day.dayOfMonth}",
                                    style = TabularMonoStyle.copy(
                                        fontSize = 9.sp,
                                        fontWeight = if (isToday || isWin) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = dayTextColor,
                                    modifier = Modifier.align(Alignment.TopStart)
                                )
                                if (hasTrades) {
                                    Text(
                                        text = formatValue(day.pnl),
                                        style = TabularMonoStyle.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                                        color = pnlTextColor,
                                        maxLines = 1,
                                        modifier = Modifier.align(Alignment.Center)
                                    )
                                    // Mini intensity bar + win-rate readout
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .align(Alignment.BottomCenter),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(3.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(if (isWin) Color.Black.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.14f))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxHeight()
                                                    .fillMaxWidth(barLen)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(if (isWin) Color(0xFF0A0C10) else Color.White.copy(alpha = 0.85f))
                                            )
                                        }
                                        Text(
                                            "$wrPct%",
                                            style = TabularMonoStyle.copy(fontSize = 6.5.sp, fontWeight = FontWeight.SemiBold),
                                            color = if (isWin) Color(0xFF0A0C10).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.65f),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Caption
            Text(
                "$tradingDays trading days this month • bar length scales vs the month's biggest day",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = palette.textMuted
            )
        }
    }
}
