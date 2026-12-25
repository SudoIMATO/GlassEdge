package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.math.TradeCalculator
import com.example.core.model.*
import com.example.ui.components.*
import com.example.ui.glass.HeroLiquidGlassCard
import com.example.ui.glass.SmokedGlassRowCard
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.SemanticColors
import com.example.ui.theme.TabularMonoStyle
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun HomeScreen(
    settings: TradingSettings,
    analytics: AnalyticsSnapshot,
    recentTrades: List<TradeRecord>,
    calendarMonth: YearMonth,
    calendarWeeks: List<CalendarWeekRow>,
    syncStatus: SyncStatusState,
    onShiftMonth: (Long) -> Unit,
    onSyncNow: () -> Unit,
    onOpenSyncCenter: () -> Unit,
    onOpenConfluenceLab: () -> Unit,
    onOpenTradeDetail: (String) -> Unit,
    onOpenNeedsReview: () -> Unit,
    onQuickLog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val core = analytics.core
    val risk = analytics.riskLab
    val nyAmLive = remember { TradeCalculator.isInsideNyAmSession() }
    var selectedDay by remember { mutableStateOf<CalendarDaySummary?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Account & Model Charter Header + Living Sync Pill
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    GlassEdgeLogo(size = 42.dp)
                    Column {
                        Text(
                            text = settings.accountName,
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${settings.defaultSymbol} • ${settings.defaultStrategy}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                            if (nyAmLive) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(SemanticColors.WinSoft)
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                ) {
                                    StatusPulseDot(color = SemanticColors.Win, size = 4.dp)
                                    Text(
                                        "NY AM",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = SemanticColors.Win
                                    )
                                }
                            }
                        }
                    }
                }
                // Living Sync Pill
                HeroLiquidGlassCard(
                    cornerRadius = 18.dp,
                    onClick = onOpenSyncCenter,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("home_sync_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        val dotColor = when {
                            syncStatus.pendingApprovalCount > 0 -> SemanticColors.Warning
                            syncStatus.driveSyncing || syncStatus.obsidianSyncing -> palette.accentSecondary
                            syncStatus.driveConnected || syncStatus.obsidianConnected -> SemanticColors.Win
                            else -> palette.textMuted
                        }
                        StatusPulseDot(color = dotColor, size = 5.dp)
                        Text(
                            text = when {
                                syncStatus.pendingApprovalCount > 0 -> "${syncStatus.pendingApprovalCount} Gate"
                                syncStatus.driveSyncing || syncStatus.obsidianSyncing -> "Syncing"
                                syncStatus.driveConnected && syncStatus.obsidianConnected -> "Dual Sync"
                                syncStatus.obsidianConnected -> "Obsidian"
                                syncStatus.driveConnected -> "Drive"
                                else -> "Offline"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }

        // 2x2 Glass Hero Cards
        item(key = "hero_grid_1") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Card 1: Prop Target Progress Ring
                HeroLiquidGlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .height(172.dp),
                    accentTint = if (core.netPnl >= 0) SemanticColors.Win else SemanticColors.Loss
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "PROP TARGET",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                        LiquidProgressRing(
                            progress = (risk.targetProgressPct / 100.0).toFloat(),
                            centerTitle = TradeCalculator.formatUsd(core.netPnl),
                            centerSubtitle = "/ ${TradeCalculator.formatUsd(settings.profitTargetUsd, false)}",
                            ringSize = 86.dp,
                            accentColor = if (core.netPnl >= 0) SemanticColors.Win else SemanticColors.Loss
                        )
                        Text(
                            text = "DD left ${TradeCalculator.formatUsd(risk.drawdownBufferLeft, false)}",
                            style = TabularMonoStyle.copy(fontSize = 11.sp),
                            color = palette.textSecondary
                        )
                    }
                }

                // Card 2: Streak & Charter Adherence
                HeroLiquidGlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .height(172.dp),
                    accentTint = palette.accentPrimary
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("CHARTER", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            val streakColor = when (core.currentStreakType) {
                                TradeResult.WIN -> SemanticColors.Win
                                TradeResult.LOSS -> SemanticColors.Loss
                                else -> SemanticColors.BreakEven
                            }
                            Text(
                                core.currentStreakLabel,
                                style = TabularMonoStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                color = streakColor,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(streakColor.copy(alpha = 0.16f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Plan Adh.", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                Text(
                                    TradeCalculator.formatPct(core.planAdherencePct),
                                    style = TabularMonoStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (core.planAdherencePct / 100.0).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = SemanticColors.Win,
                                trackColor = palette.glassBorder.copy(alpha = 0.25f)
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Trade #1", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                Text(
                                    TradeCalculator.formatPct(core.trade1CompliancePct),
                                    style = TabularMonoStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                    color = palette.accentTertiary
                                )
                            }
                        }
                        Text(
                            "Max ${settings.maxTradesPerDay}/day • 1:1 RR",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = palette.textMuted
                        )
                    }
                }
            }
        }

        item(key = "hero_grid_2") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val best3 = analytics.confluenceLab.bestThreeStack
                HeroLiquidGlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .height(142.dp),
                    onClick = onOpenConfluenceLab,
                    accentTint = SemanticColors.HtfColor
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("BEST 3x STACK", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        if (best3 != null) {
                            Text(
                                text = best3.factors.joinToString(" + "),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("N=${best3.count}", style = TabularMonoStyle.copy(fontSize = 11.sp), color = palette.textSecondary)
                                Text(
                                    TradeCalculator.formatPct(best3.exBeWinRate),
                                    style = TabularMonoStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                    color = SemanticColors.Win
                                )
                                Text(
                                    TradeCalculator.formatUsd(best3.netPnl),
                                    style = TabularMonoStyle.copy(fontSize = 11.sp),
                                    color = SemanticColors.Win
                                )
                            }
                        } else {
                            Text("Build 3+ factors to unlock stack discovery.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                        }
                    }
                }

                HeroLiquidGlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .height(142.dp),
                    onClick = onOpenConfluenceLab,
                    accentTint = SemanticColors.ConfColor
                ) {
                    val booster = analytics.confluenceLab.biggestBooster
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("CONFLUENCE LAB", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        Column {
                            Text(
                                text = booster?.factor ?: "No edge delta yet",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = booster?.liftWrPct?.let {
                                    "Top Booster ${if (it >= 0) "+" else ""}${String.format(Locale.US, "%.1f", it)}% WR"
                                } ?: "Tap to explore lab",
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.ConfColor
                            )
                        }
                        Text(
                            "${analytics.confluenceLab.goldenStacks.size} Golden • ${analytics.confluenceLab.trapCombos.size} Traps",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = palette.textMuted
                        )
                    }
                }
            }
        }

        // Performance Snapshot Strip
        item(key = "snapshot_strip") {
            HeroLiquidGlassCard(cornerRadius = 18.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SnapshotStat("Trades", "${core.wins}/${core.losses}/${core.breakEvens}", palette.textPrimary)
                    SnapshotStat("Ex-BE WR", TradeCalculator.formatPct(core.exBeWinRate), SemanticColors.Win)
                    SnapshotStat("Net P&L", TradeCalculator.formatUsd(core.netPnl), if (core.netPnl >= 0) SemanticColors.Win else SemanticColors.Loss)
                    SnapshotStat("PF", TradeCalculator.formatPf(core.profitFactor), palette.accentTertiary)
                    SnapshotStat("Avg R", TradeCalculator.formatR(core.avgR), palette.textPrimary)
                }
            }
        }

        // Equity Sparkline Card
        item(key = "sparkline") {
            HeroLiquidGlassCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("EQUITY TRAJECTORY", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        Text(
                            "Avg Hold ${core.avgHoldMin.toInt()}m",
                            style = TabularMonoStyle.copy(fontSize = 11.sp),
                            color = palette.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    EquitySparkline(
                        points = analytics.equityCurve,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                    )
                }
            }
        }

        // Interactive Month P&L Calendar
        item(key = "calendar") {
            HeroLiquidGlassCard(cornerRadius = 22.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onShiftMonth(-1) }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month", tint = palette.textPrimary)
                        }
                        Text(
                            text = "${calendarMonth.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)} ${calendarMonth.year}",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        IconButton(onClick = { onShiftMonth(1) }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month", tint = palette.textPrimary)
                        }
                    }

                    // Header row (M T W T F S S | Wk)
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("M", "T", "W", "T", "F", "S", "S", "Wk").forEach { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(if (d == "Wk") 1.25f else 1f)
                            )
                        }
                    }

                    calendarWeeks.forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            week.days.forEach { day ->
                                if (day == null) {
                                    Spacer(modifier = Modifier.weight(1f).height(38.dp))
                                } else {
                                    val bg = when {
                                        day.tradeCount == 0 -> palette.glassBase.copy(alpha = 0.35f)
                                        day.pnl > settings.breakevenThreshold -> SemanticColors.Win.copy(alpha = 0.28f)
                                        day.pnl < -settings.breakevenThreshold -> SemanticColors.Loss.copy(alpha = 0.28f)
                                        else -> SemanticColors.BreakEven.copy(alpha = 0.32f)
                                    }
                                    val borderCol = when {
                                        day.tradeCount == 0 -> Color.Transparent
                                        day.pnl > settings.breakevenThreshold -> SemanticColors.Win.copy(alpha = 0.6f)
                                        day.pnl < -settings.breakevenThreshold -> SemanticColors.Loss.copy(alpha = 0.6f)
                                        else -> SemanticColors.BreakEven.copy(alpha = 0.5f)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(bg)
                                            .border(0.8.dp, borderCol, RoundedCornerShape(9.dp))
                                            .clickable(enabled = day.tradeCount > 0) {
                                                selectedDay = day
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                "${day.dayOfMonth}",
                                                style = TabularMonoStyle.copy(fontSize = 10.sp),
                                                color = if (day.tradeCount > 0) palette.textPrimary else palette.textMuted
                                            )
                                            if (day.tradeCount > 0) {
                                                Text(
                                                    TradeCalculator.formatUsd(day.pnl, showSign = false),
                                                    style = TabularMonoStyle.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                                    color = if (day.pnl > 0) SemanticColors.Win else if (day.pnl < 0) SemanticColors.Loss else palette.textSecondary,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            // Weekly total cell
                            Box(
                                modifier = Modifier
                                    .weight(1.25f)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(palette.glassElevated.copy(alpha = 0.55f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (week.tradeCount == 0) "—" else TradeCalculator.formatUsd(week.weeklyPnl),
                                    style = TabularMonoStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold),
                                    color = when {
                                        week.tradeCount == 0 -> palette.textMuted
                                        week.weeklyPnl > 0 -> SemanticColors.Win
                                        week.weeklyPnl < 0 -> SemanticColors.Loss
                                        else -> palette.textSecondary
                                    },
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Needs Review Banner
        if (core.needsReviewCount > 0) {
            item(key = "needs_review") {
                SmokedGlassRowCard(
                    borderAccent = SemanticColors.Warning,
                    onClick = onOpenNeedsReview
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.RateReview, contentDescription = null, tint = SemanticColors.Warning)
                            Column {
                                Text("${core.needsReviewCount} trade(s) need review", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Text("Add missing grade, chart, emotions, or notes", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = palette.textSecondary)
                    }
                }
            }
        }

        // Recent Trades Header
        item(key = "recent_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recent Trades", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                LiquidChip(label = "Sync", selected = false, onClick = onSyncNow, leadingIcon = Icons.Rounded.Sync)
            }
        }

        if (recentTrades.isEmpty()) {
            item(key = "empty_home") {
                AnimatedEmptyState(
                    icon = Icons.Rounded.CandlestickChart,
                    title = "Your Journal Awaits",
                    subtitle = "Log your first NAS100 setup or link your Obsidian vault to import your history.",
                    actionLabel = "Log First Trade",
                    onAction = onQuickLog
                )
            }
        } else {
            items(recentTrades.take(5), key = { "home-${it.id}" }) { trade ->
                CompactTradeRow(
                    trade = trade,
                    settings = settings,
                    onClick = { onOpenTradeDetail(trade.id) }
                )
            }
        }
    }

    // Calendar Day Popover
    selectedDay?.let { day ->
        AlertDialog(
            onDismissRequest = { selectedDay = null },
            containerColor = palette.glassElevated,
            title = {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(day.date, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                    Text(
                        TradeCalculator.formatUsd(day.pnl),
                        style = TabularMonoStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                        color = if (day.pnl >= 0) SemanticColors.Win else SemanticColors.Loss
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    day.trades.forEach { t ->
                        CompactTradeRow(
                            trade = t,
                            settings = settings,
                            onClick = {
                                selectedDay = null
                                onOpenTradeDetail(t.id)
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedDay = null }) {
                    Text("Close", color = palette.accentTertiary)
                }
            }
        )
    }
}

@Composable
private fun SnapshotStat(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            style = TabularMonoStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
            color = valueColor,
            maxLines = 1
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = LocalGlassPalette.current.textMuted
        )
    }
}

@Composable
fun CompactTradeRow(
    trade: TradeRecord,
    settings: TradingSettings,
    onClick: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val result = TradeCalculator.computeResult(trade, settings)
    val resColor = when (result) {
        TradeResult.WIN -> SemanticColors.Win
        TradeResult.LOSS -> SemanticColors.Loss
        TradeResult.BE -> SemanticColors.BreakEven
    }
    SmokedGlassRowCard(onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(resColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (trade.direction == TradeDirection.LONG) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
                        contentDescription = trade.direction.label,
                        tint = resColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "${trade.symbol} ${trade.direction.label}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary
                        )
                        GradeBadge(trade.grade)
                        if (trade.isDemo) {
                            Text(
                                "DEMO",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                color = SemanticColors.Warning,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(SemanticColors.WarningSoft)
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(
                        "${trade.date} • ${trade.entryTime.take(5)} • ${trade.playbook.firstOrNull() ?: trade.strategy}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    TradeCalculator.formatUsd(trade.pnl),
                    style = TabularMonoStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    color = resColor
                )
                Text(
                    TradeCalculator.formatR(TradeCalculator.computeRealizedRr(trade, settings)),
                    style = TabularMonoStyle.copy(fontSize = 11.sp),
                    color = palette.textSecondary
                )
            }
        }
    }
}
