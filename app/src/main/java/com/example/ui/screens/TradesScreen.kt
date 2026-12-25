package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.math.TradeCalculator
import com.example.core.model.*
import com.example.ui.TradesFilterState
import com.example.ui.components.AnimatedEmptyState
import com.example.ui.components.GradeBadge
import com.example.ui.components.LiquidChip
import com.example.ui.glass.HeroLiquidGlassCard
import com.example.ui.glass.SmokedGlassRowCard
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.SemanticColors
import com.example.ui.theme.TabularMonoStyle
import java.io.File

@Composable
fun TradesScreen(
    trades: List<TradeRecord>,
    settings: TradingSettings,
    filterState: TradesFilterState,
    chartFileProvider: (String) -> File,
    onUpdateFilter: ((TradesFilterState) -> TradesFilterState) -> Unit,
    onResetFilters: () -> Unit,
    onOpenDetail: (String) -> Unit,
    onQuickLog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    var showFilters by remember { mutableStateOf(false) }

    val filteredTrades = remember(trades, settings, filterState) {
        val base = trades.filter { t ->
            val res = TradeCalculator.computeResult(t, settings)
            val matchesView = when (filterState.viewMode) {
                TradesViewMode.WINS -> res == TradeResult.WIN
                TradesViewMode.LOSSES -> res == TradeResult.LOSS
                TradesViewMode.BREAK_EVEN -> res == TradeResult.BE
                TradesViewMode.NEEDS_REVIEW -> t.needsReview
                TradesViewMode.A_PLUS_LIBRARY -> res == TradeResult.WIN &&
                    t.followedPlan == true &&
                    (t.grade == ExecutionGrade.A_PLUS || t.grade == ExecutionGrade.A)
                TradesViewMode.MISTAKE_AUDIT -> res == TradeResult.LOSS ||
                    t.followedPlan == false ||
                    t.mistakes.isNotEmpty() ||
                    t.tradeNumber > settings.maxTradesPerDay
                else -> true
            }
            val matchesDir = filterState.directionFilter == null || t.direction == filterState.directionFilter
            val matchesGrade = filterState.gradeFilter == null || t.grade == filterState.gradeFilter
            val matchesRes = filterState.resultFilter == null || res == filterState.resultFilter
            val matchesSess = filterState.sessionFilter == null || t.session.equals(filterState.sessionFilter, true)
            val q = filterState.searchQuery.trim()
            val matchesSearch = q.isEmpty() ||
                t.symbol.contains(q, true) ||
                t.notesMarkdown.contains(q, true) ||
                t.playbook.any { it.contains(q, true) } ||
                t.confluences.any { it.contains(q, true) } ||
                t.mistakes.any { it.contains(q, true) } ||
                t.date.contains(q, true)
            matchesView && matchesDir && matchesGrade && matchesRes && matchesSess && matchesSearch
        }
        if (filterState.sortDescending) {
            base.sortedWith(compareByDescending<TradeRecord> { it.date }.thenByDescending { it.entryTime })
        } else {
            base.sortedWith(compareBy<TradeRecord> { it.date }.thenBy { it.entryTime })
        }
    }

    val grouped: Map<String, List<TradeRecord>> = remember(filteredTrades, filterState.viewMode) {
        when (filterState.viewMode) {
            TradesViewMode.BY_GRADE -> filteredTrades.groupBy { it.grade?.label ?: "Ungraded" }
            TradesViewMode.BY_DIRECTION -> filteredTrades.groupBy { it.direction.label }
            TradesViewMode.BY_WEEKDAY -> filteredTrades.groupBy { TradeCalculator.computeWeekday(it.date) }
            TradesViewMode.BY_ENTRY_HOUR -> filteredTrades.groupBy { TradeCalculator.computeEntryHour(it.entryTime) }
            TradesViewMode.BY_HOLD_TIME -> filteredTrades.groupBy {
                TradeCalculator.computeHoldBucket(TradeCalculator.computeHoldTimeMinutes(it.entryTime, it.exitTime))
            }
            TradesViewMode.BY_PLAYBOOK -> filteredTrades.groupBy { it.playbook.firstOrNull() ?: "Unassigned" }
            else -> emptyMap()
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("trades_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header + Search + Filter toggle
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Journal & Gallery", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                        Text(
                            "${filteredTrades.size} of ${trades.size} trades • ${filterState.viewMode.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                    Row {
                        IconButton(onClick = { onUpdateFilter { it.copy(sortDescending = !it.sortDescending) } }) {
                            Icon(
                                if (filterState.sortDescending) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                                contentDescription = "Toggle sort order",
                                tint = palette.textPrimary
                            )
                        }
                        IconButton(onClick = { showFilters = !showFilters }) {
                            Icon(
                                Icons.Rounded.Tune,
                                contentDescription = "Toggle filters",
                                tint = if (showFilters) palette.accentSecondary else palette.textPrimary
                            )
                        }
                    }
                }

                // Prominent Quick Log / Log Trade glass pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroLiquidGlassCard(
                        cornerRadius = 22.dp,
                        onClick = onQuickLog,
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Quick Log", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = androidx.compose.ui.graphics.Color.White)
                        }
                    }
                    HeroLiquidGlassCard(
                        cornerRadius = 22.dp,
                        onClick = onQuickLog,
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Log Trade", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = androidx.compose.ui.graphics.Color.White)
                        }
                    }
                }

                // Sleek 2x2 Monochrome Performance Summary Grid
                val coreSummary = remember(trades, settings) {
                    com.example.core.math.AnalyticsEngine.computeCoreMetrics(trades.filter { !it.isDeleted }, settings)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HeroLiquidGlassCard(cornerRadius = 20.dp, modifier = Modifier.weight(1f).height(118.dp)) {
                        Column(
                            Modifier.fillMaxSize().padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total P&L", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            Text(
                                TradeCalculator.formatUsd(coreSummary.netPnl),
                                style = TabularMonoStyle.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                                color = androidx.compose.ui.graphics.Color.White,
                                maxLines = 1
                            )
                            com.example.ui.components.WinsLossesCapsuleBar(wins = coreSummary.wins, losses = coreSummary.losses)
                        }
                    }
                    HeroLiquidGlassCard(cornerRadius = 20.dp, modifier = Modifier.weight(1f).height(118.dp)) {
                        Row(
                            Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            com.example.ui.components.SegmentedWinRateGauge(winRatePct = coreSummary.exBeWinRate, size = 72.dp)
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    coreSummary.exBeWinRate?.let { "${it.toInt()}%" } ?: "—",
                                    style = TabularMonoStyle.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                                    color = androidx.compose.ui.graphics.Color.White
                                )
                                Text("${coreSummary.totalTrades} trades", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HeroLiquidGlassCard(cornerRadius = 20.dp, modifier = Modifier.weight(1f).height(114.dp)) {
                        Column(
                            Modifier.fillMaxSize().padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Avg win RR", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                com.example.ui.components.CompactPillBadge("PF", TradeCalculator.formatPf(coreSummary.profitFactor))
                            }
                            Text(
                                TradeCalculator.formatR(coreSummary.avgWinR, showSign = false),
                                style = TabularMonoStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                                color = androidx.compose.ui.graphics.Color.White
                            )
                            com.example.ui.components.RrSliderBar(avgWinR = coreSummary.avgWinR)
                        }
                    }
                    HeroLiquidGlassCard(cornerRadius = 20.dp, modifier = Modifier.weight(1f).height(114.dp)) {
                        Column(
                            Modifier.fillMaxSize().padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Avg win / loss", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            com.example.ui.components.AvgWinLossBars(avgWinUsd = coreSummary.avgWinUsd, avgLossUsd = coreSummary.avgLossUsd)
                        }
                    }
                }

                // Live Search Field (fixed dark translucent background — zero white wash!)
                OutlinedTextField(
                    value = filterState.searchQuery,
                    onValueChange = { q -> onUpdateFilter { it.copy(searchQuery = q) } },
                    placeholder = { Text("Search symbol, note, playbook, confluence...", color = palette.textMuted) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.textSecondary) },
                    trailingIcon = {
                        if (filterState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onUpdateFilter { it.copy(searchQuery = "") } }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = palette.textSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.55f),
                        unfocusedBorderColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.14f),
                        focusedContainerColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.09f),
                        unfocusedContainerColor = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.05f),
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trades_search_input")
                )
            }
        }

        // All 14 Obsidian Trades.base View Pills
        item(key = "view_pills") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(TradesViewMode.entries, key = { it.name }) { mode ->
                    LiquidChip(
                        label = mode.label,
                        selected = filterState.viewMode == mode,
                        onClick = { onUpdateFilter { it.copy(viewMode = mode) } }
                    )
                }
            }
        }

        // Collapsible filter chips
        item(key = "filters") {
            AnimatedVisibility(visible = showFilters) {
                HeroLiquidGlassCard(cornerRadius = 18.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Filters", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            TextButton(onClick = onResetFilters) {
                                Text("Reset All", color = palette.accentTertiary)
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(TradeDirection.entries) { dir ->
                                LiquidChip(
                                    label = dir.label,
                                    selected = filterState.directionFilter == dir,
                                    onClick = {
                                        onUpdateFilter { it.copy(directionFilter = if (it.directionFilter == dir) null else dir) }
                                    }
                                )
                            }
                            items(TradeResult.entries) { res ->
                                LiquidChip(
                                    label = res.label,
                                    selected = filterState.resultFilter == res,
                                    accentColor = when (res) {
                                        TradeResult.WIN -> SemanticColors.Win
                                        TradeResult.LOSS -> SemanticColors.Loss
                                        TradeResult.BE -> SemanticColors.BreakEven
                                    },
                                    onClick = {
                                        onUpdateFilter { it.copy(resultFilter = if (it.resultFilter == res) null else res) }
                                    }
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(ExecutionGrade.entries) { grade ->
                                LiquidChip(
                                    label = grade.label,
                                    selected = filterState.gradeFilter == grade,
                                    onClick = {
                                        onUpdateFilter { it.copy(gradeFilter = if (it.gradeFilter == grade) null else grade) }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (filteredTrades.isEmpty()) {
            item(key = "empty") {
                AnimatedEmptyState(
                    icon = Icons.Rounded.FilterListOff,
                    title = "No matching trades",
                    subtitle = "Try another view or log a new setup to build your database.",
                    actionLabel = "Log Trade",
                    onAction = onQuickLog
                )
            }
        } else if (filterState.viewMode == TradesViewMode.CHART_GALLERY) {
            items(filteredTrades, key = { "gal-${it.id}" }) { trade ->
                GalleryTradeCard(
                    trade = trade,
                    settings = settings,
                    chartFileProvider = chartFileProvider,
                    onClick = { onOpenDetail(trade.id) }
                )
            }
        } else if (grouped.isNotEmpty()) {
            grouped.forEach { (groupTitle, itemsInGroup) ->
                item(key = "grp-$groupTitle") {
                    val net = itemsInGroup.sumOf { it.pnl }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "$groupTitle (${itemsInGroup.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.accentTertiary
                        )
                        Text(
                            TradeCalculator.formatUsd(net),
                            style = TabularMonoStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                            color = if (net >= 0) SemanticColors.Win else SemanticColors.Loss
                        )
                    }
                }
                items(itemsInGroup, key = { "gitem-$groupTitle-${it.id}" }) { t ->
                    CompactTradeRow(trade = t, settings = settings, onClick = { onOpenDetail(t.id) })
                }
            }
        } else {
            items(filteredTrades, key = { "row-${it.id}" }) { t ->
                CompactTradeRow(trade = t, settings = settings, onClick = { onOpenDetail(t.id) })
            }
        }
    }
}

@Composable
private fun GalleryTradeCard(
    trade: TradeRecord,
    settings: TradingSettings,
    chartFileProvider: (String) -> File,
    onClick: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val result = TradeCalculator.computeResult(trade, settings)
    val resColor = when (result) {
        TradeResult.WIN -> SemanticColors.Win
        TradeResult.LOSS -> SemanticColors.Loss
        TradeResult.BE -> SemanticColors.BreakEven
    }
    val localChart = trade.chartAttachments.firstOrNull()?.let { chartFileProvider(it) }?.takeIf { it.exists() }
    val model: Any? = localChart ?: trade.backupChartUrls.firstOrNull()

    SmokedGlassRowCard(onClick = onClick, cornerRadius = 18.dp) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(palette.canvas),
                contentAlignment = Alignment.Center
            ) {
                if (model != null) {
                    AsyncImage(
                        model = model,
                        contentDescription = "Chart for ${trade.symbol} on ${trade.date}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.ImageNotSupported, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(30.dp))
                        Text("No chart attached", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.canvas.copy(alpha = 0.78f))
                        .border(0.8.dp, resColor.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        TradeCalculator.formatUsd(trade.pnl),
                        style = TabularMonoStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                        color = resColor
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${trade.symbol} ${trade.direction.label}", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                        GradeBadge(trade.grade)
                    }
                    Text(
                        "${trade.date} • ${trade.confluences.take(2).joinToString(" + ").ifBlank { trade.strategy }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    TradeCalculator.formatR(TradeCalculator.computeRealizedRr(trade, settings)),
                    style = TabularMonoStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                    color = palette.accentTertiary
                )
            }
        }
    }
}
