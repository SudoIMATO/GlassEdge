package com.example.ui.screens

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
import java.util.Locale

enum class AnalyticsTab(val label: String) {
    CURVES("Curves"),
    RISK_LAB("Risk Lab"),
    BREAKDOWN("Breakdown"),
    CONFLUENCE_LAB("Confluence Lab")
}

@Composable
fun AnalyticsScreen(
    analytics: AnalyticsSnapshot,
    settings: TradingSettings,
    aliasNormalization: Boolean,
    initialTab: AnalyticsTab = AnalyticsTab.CURVES,
    onToggleAliasNorm: (Boolean) -> Unit,
    onOpenTradeDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("analytics_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Analytics & Edge Lab", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AnalyticsTab.entries) { tab ->
                        LiquidChip(
                            label = tab.label,
                            selected = activeTab == tab,
                            onClick = { activeTab = tab }
                        )
                    }
                }
            }
        }

        when (activeTab) {
            AnalyticsTab.CURVES -> {
                item(key = "eq_curve") {
                    HeroLiquidGlassCard(cornerRadius = 20.dp) {
                        Column(Modifier.padding(14.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("DUAL EQUITY CURVE", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                val delta = analytics.activeDisciplineDeltaUsd
                                Text(
                                    "Discipline Δ ${TradeCalculator.formatUsd(delta)}",
                                    style = TabularMonoStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                    color = if (delta > 0) SemanticColors.Warning else SemanticColors.Win
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            DualEquityCurveChart(points = analytics.equityCurve)
                        }
                    }
                }
                item(key = "dd_curve") {
                    HeroLiquidGlassCard(cornerRadius = 20.dp) {
                        DrawdownAreaChart(points = analytics.drawdownCurve, modifier = Modifier.padding(14.dp))
                    }
                }
                item(key = "rolling_edge") {
                    HeroLiquidGlassCard(cornerRadius = 20.dp) {
                        RollingEdgeChart(points = analytics.rollingEdge, modifier = Modifier.padding(14.dp))
                    }
                }
            }

            AnalyticsTab.RISK_LAB -> {
                val r = analytics.riskLab
                item(key = "prop_monitor") {
                    HeroLiquidGlassCard(cornerRadius = 20.dp) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("PROP FIRM RISK MONITOR", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                                LiquidProgressRing(
                                    progress = (r.targetProgressPct / 100.0).toFloat(),
                                    centerTitle = "${r.targetProgressPct.toInt()}%",
                                    centerSubtitle = "Target",
                                    ringSize = 78.dp,
                                    accentColor = SemanticColors.Win
                                )
                                LiquidProgressRing(
                                    progress = (r.drawdownBufferLeft / r.maxDrawdownLimit.coerceAtLeast(1.0)).toFloat(),
                                    centerTitle = TradeCalculator.formatUsd(r.drawdownBufferLeft, false),
                                    centerSubtitle = "DD Left",
                                    ringSize = 78.dp,
                                    accentColor = palette.accentSecondary
                                )
                            }
                            MetricRow("Worst Day vs Daily Limit", "${TradeCalculator.formatUsd(r.worstDayPnl)} / -${TradeCalculator.formatUsd(r.maxDailyLossUsd, false)}", SemanticColors.Loss)
                            MetricRow("Best Day", TradeCalculator.formatUsd(r.bestDayPnl), SemanticColors.Win)
                            val consText = when {
                                r.consistencyScorePct == null -> "N/A (net P&L <= 0)"
                                else -> String.format(Locale.US, "%.1f%% (cap %.0f%%)", r.consistencyScorePct, r.consistencyCapPct)
                            }
                            MetricRow("Consistency Score", consText, if (r.consistencySatisfied) SemanticColors.Win else SemanticColors.Warning)
                            if (r.additionalProfitNeededForConsistency > 0.5) {
                                Text(
                                    "Need ${TradeCalculator.formatUsd(r.additionalProfitNeededForConsistency, false)} additional profit to satisfy the ${r.consistencyCapPct.toInt()}% cap.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SemanticColors.Warning
                                )
                            }
                        }
                    }
                }

                item(key = "sim_rr") {
                    HeroLiquidGlassCard(cornerRadius = 20.dp) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("SIMULATED RR WHAT-IF (MFE-BASED)", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            Text(
                                "Sample coverage: ${r.mfeSampleCount}/${analytics.core.totalTrades} trades • ${r.movedToBeCount} moved to BE caveat",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                            r.simulatedRrRows.forEach { row ->
                                Row(
                                    Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("1:${row.targetR}", style = TabularMonoStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold), color = palette.textPrimary, modifier = Modifier.width(58.dp))
                                    Text("${row.wins}W/${row.losses}L", style = TabularMonoStyle.copy(fontSize = 12.sp), color = palette.textSecondary)
                                    Text(TradeCalculator.formatPct(row.winRate), style = TabularMonoStyle.copy(fontSize = 12.sp), color = palette.accentTertiary)
                                    Text(TradeCalculator.formatR(row.netR), style = TabularMonoStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold), color = if (row.netR >= 0) SemanticColors.Win else SemanticColors.Loss)
                                }
                            }
                        }
                    }
                }

                item(key = "be_charter") {
                    HeroLiquidGlassCard(cornerRadius = 20.dp) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("BE RULE & EXCURSION AUDIT", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            MetricRow("Avg MAE on Wins", TradeCalculator.formatR(r.avgMaeRWin, false), SemanticColors.Loss)
                            MetricRow("Avg MFE on Loss/BE", TradeCalculator.formatR(r.avgMfeRLossBe, false), SemanticColors.Win)
                            MetricRow("Trades reaching ≥ 0.75R", "${r.countReached075R} / ${r.mfeSampleCount}", palette.accentTertiary)
                            MetricRow("BE Saved vs Cost", "${r.beSavedCount} Saved / ${r.beCostCount} Cost (${TradeCalculator.formatUsd(r.beNetUsdImpact)})", if (r.beNetUsdImpact >= 0) SemanticColors.Win else SemanticColors.Loss)
                            HorizontalDivider(color = palette.glassBorder.copy(alpha = 0.25f))
                            Text("CHARTER ENFORCEMENT", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            MetricRow("Trade #1 (${r.charterAudit.trade1Count})", "${TradeCalculator.formatPct(r.charterAudit.trade1Wr)} • ${TradeCalculator.formatUsd(r.charterAudit.trade1NetPnl)}", SemanticColors.Win)
                            MetricRow("Trade #2+ (${r.charterAudit.trade2PlusCount})", "${TradeCalculator.formatPct(r.charterAudit.trade2PlusWr)} • ${TradeCalculator.formatUsd(r.charterAudit.trade2PlusNetPnl)}", SemanticColors.Warning)
                        }
                    }
                }

                item(key = "tilt_matrix") {
                    HeroLiquidGlassCard(cornerRadius = 20.dp) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("STREAK & TILT MATRIX", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            r.tiltMatrix.forEach { row ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(row.condition, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.weight(1f))
                                    Text("N=${row.count}", style = TabularMonoStyle.copy(fontSize = 12.sp), color = palette.textSecondary, modifier = Modifier.width(48.dp))
                                    Text(TradeCalculator.formatPct(row.winRate), style = TabularMonoStyle.copy(fontSize = 12.sp), color = palette.accentTertiary, modifier = Modifier.width(58.dp))
                                    Text(TradeCalculator.formatUsd(row.netPnl), style = TabularMonoStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold), color = if (row.netPnl >= 0) SemanticColors.Win else SemanticColors.Loss)
                                }
                            }
                        }
                    }
                }

                if (r.mistakeLeaderboard.isNotEmpty() || r.negativeEmotionLeaderboard.isNotEmpty()) {
                    item(key = "cost_of_mistakes") {
                        HeroLiquidGlassCard(cornerRadius = 20.dp) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("COST OF MISTAKES & EMOTIONS", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                r.mistakeLeaderboard.take(5).forEach { b ->
                                    MetricRow("${b.label} (${b.count})", "${TradeCalculator.formatUsd(b.netPnl)} (${b.grossLossSharePct.toInt()}% loss)", SemanticColors.Warning)
                                }
                                r.negativeEmotionLeaderboard.take(4).forEach { b ->
                                    MetricRow("${b.label} (${b.count})", "${TradeCalculator.formatUsd(b.netPnl)} (${b.grossLossSharePct.toInt()}% loss)", SemanticColors.Loss)
                                }
                            }
                        }
                    }
                }

                if (r.dataHygieneIssues.isNotEmpty()) {
                    item(key = "hygiene") {
                        HeroLiquidGlassCard(cornerRadius = 20.dp, accentTint = SemanticColors.Warning) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("DATA HYGIENE AUDIT (${r.dataHygieneIssues.size})", style = MaterialTheme.typography.labelSmall, color = SemanticColors.Warning)
                                r.dataHygieneIssues.take(8).forEach { issue ->
                                    SmokedGlassRowCard(onClick = { onOpenTradeDetail(issue.tradeId) }) {
                                        Column(Modifier.fillMaxWidth().padding(10.dp)) {
                                            Text("${issue.title} • ${issue.date}", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                            Text(issue.issues.joinToString(" • "), style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AnalyticsTab.BREAKDOWN -> {
                item(key = "heatmap") {
                    HeroLiquidGlassCard(cornerRadius = 20.dp) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("HOUR × WEEKDAY P&L HEATMAP", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            HourWeekdayHeatmap(cells = analytics.hourWeekdayMatrix)
                        }
                    }
                }
                item(key = "killzone") { BucketCard("NY Killzone Clock", analytics.byKillzone) }
                item(key = "playbook") { BucketCard("Playbook Setup", analytics.byPlaybook) }
                item(key = "grade") { BucketCard("Execution Grade", analytics.byGrade) }
                item(key = "direction") { BucketCard("Direction", analytics.byDirection) }
                item(key = "hold") { BucketCard("Hold Duration Buckets", analytics.byHoldBucket) }
                item(key = "session") { BucketCard("Sessions Ranked", analytics.bySession) }
                item(key = "factors") { BucketCard("Individual Factor Attribution", analytics.byFactor, showCategory = true) }
                item(key = "pos_emo") { BucketCard("Positive Emotions", analytics.byPositiveEmotion) }
                item(key = "neg_emo") { BucketCard("Negative Emotions", analytics.byNegativeEmotion) }
            }

            AnalyticsTab.CONFLUENCE_LAB -> {
                val lab = analytics.confluenceLab
                item(key = "lab_controls") {
                    HeroLiquidGlassCard(cornerRadius = 20.dp) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text("CONFLUENCE LAB", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                    Text(
                                        if (lab.earlySampleFallbackActive) "Early Sample mode (min N=1 while < 15 trades)"
                                        else "Min combo sample: N ≥ ${lab.effectiveMinSample}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (lab.earlySampleFallbackActive) SemanticColors.Warning else palette.textMuted
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Alias Norm", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                    Spacer(Modifier.width(4.dp))
                                    Switch(checked = aliasNormalization, onCheckedChange = onToggleAliasNorm)
                                }
                            }
                            lab.biggestBooster?.let { b ->
                                MetricRow("Biggest Booster", "${b.factor} (${TradeCalculator.formatPct(b.liftWrPct)} lift)", SemanticColors.Win)
                            }
                            lab.worstKiller?.let { k ->
                                MetricRow("Worst Killer", "${k.factor} (${TradeCalculator.formatPct(k.liftWrPct)} lift)", SemanticColors.Loss)
                            }
                        }
                    }
                }

                if (lab.goldenStacks.isNotEmpty()) {
                    item(key = "golden_header") {
                        Text("Golden A+ Stacks", style = MaterialTheme.typography.titleMedium, color = SemanticColors.GradeAPlusEnd)
                    }
                    items(lab.goldenStacks, key = { "gold-${it.key}" }) { combo ->
                        ComboCard(combo, accent = SemanticColors.Win)
                    }
                }

                if (lab.trapCombos.isNotEmpty()) {
                    item(key = "traps_header") {
                        Text("Trap / Leak Combos", style = MaterialTheme.typography.titleMedium, color = SemanticColors.Loss)
                    }
                    items(lab.trapCombos, key = { "trap-${it.key}" }) { combo ->
                        ComboCard(combo, accent = SemanticColors.Loss)
                    }
                }

                if (lab.structuredTriplets.isNotEmpty()) {
                    item(key = "struct_header") {
                        Text("Structured Model Triplets (HTF + CONF + BONUS/Sweep)", style = MaterialTheme.typography.titleSmall, color = palette.accentTertiary)
                    }
                    items(lab.structuredTriplets.take(8), key = { "st-${it.key}" }) { combo ->
                        ComboCard(combo, accent = SemanticColors.HtfColor)
                    }
                }

                if (lab.ablationRows.isNotEmpty()) {
                    item(key = "ablation") {
                        HeroLiquidGlassCard(cornerRadius = 18.dp) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("WITH VS WITHOUT ABLATION STUDY", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                lab.ablationRows.take(10).forEach { row ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(row.factor, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1.3f))
                                        Text(TradeCalculator.formatPct(row.withWr), style = TabularMonoStyle.copy(fontSize = 11.sp), color = SemanticColors.Win, modifier = Modifier.width(50.dp))
                                        Text(TradeCalculator.formatPct(row.withoutWr), style = TabularMonoStyle.copy(fontSize = 11.sp), color = palette.textMuted, modifier = Modifier.width(50.dp))
                                        val lift = row.liftWrPct ?: 0.0
                                        Text(
                                            "${if (lift >= 0) "+" else ""}${String.format(Locale.US, "%.0f", lift)}%",
                                            style = TabularMonoStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                            color = if (lift >= 0) SemanticColors.Win else SemanticColors.Loss
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (lab.stackSizeStats.isNotEmpty()) {
                    item(key = "stack_size") {
                        HeroLiquidGlassCard(cornerRadius = 18.dp) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("STACK SIZE PERFORMANCE", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                lab.stackSizeStats.forEach { st ->
                                    MetricRow("${st.stackSizeLabel} (N=${st.count})", "${TradeCalculator.formatPct(st.winRate)} • ${TradeCalculator.formatUsd(st.netPnl)}", if (st.netPnl >= 0) SemanticColors.Win else SemanticColors.Loss)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BucketCard(title: String, rows: List<BucketStat>, showCategory: Boolean = false) {
    val palette = LocalGlassPalette.current
    HeroLiquidGlassCard(cornerRadius = 18.dp) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title.uppercase(), style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            if (rows.isEmpty()) {
                Text("No records yet", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
            } else {
                rows.take(12).forEach { b ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(Modifier.weight(1.3f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (showCategory && b.category.isNotBlank()) {
                                Text(
                                    b.category,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                    color = palette.accentSecondary
                                )
                            }
                            Text(b.label, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text("${b.wins}W/${b.losses}L", style = TabularMonoStyle.copy(fontSize = 11.sp), color = palette.textSecondary, modifier = Modifier.width(56.dp))
                        Text(TradeCalculator.formatPct(b.exBeWinRate), style = TabularMonoStyle.copy(fontSize = 11.sp), color = palette.accentTertiary, modifier = Modifier.width(52.dp))
                        Text(TradeCalculator.formatUsd(b.netPnl), style = TabularMonoStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold), color = if (b.netPnl >= 0) SemanticColors.Win else SemanticColors.Loss)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ComboCard(combo: ConfluenceCombo, accent: Color) {
    val palette = LocalGlassPalette.current
    SmokedGlassRowCard(borderAccent = accent) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    combo.confidence.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
                Text(
                    "N=${combo.count} • ${TradeCalculator.formatPct(combo.exBeWinRate)} • ${TradeCalculator.formatUsd(combo.netPnl)}",
                    style = TabularMonoStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                    color = if (combo.netPnl >= 0) SemanticColors.Win else SemanticColors.Loss
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                combo.factors.zip(combo.categories).forEach { (factor, cat) ->
                    CategoryBadge(cat, factor)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                val liftStr = combo.edgeLiftPct?.let { "${if (it >= 0) "+" else ""}${String.format(Locale.US, "%.1f", it)}% Δ WR" } ?: "—"
                Text(liftStr, style = TabularMonoStyle.copy(fontSize = 11.sp), color = if ((combo.edgeLiftPct ?: 0.0) >= 0) SemanticColors.Win else SemanticColors.Loss)
                Text("Avg ${TradeCalculator.formatR(combo.avgR)}", style = TabularMonoStyle.copy(fontSize = 11.sp), color = palette.textSecondary)
                Text("PF ${TradeCalculator.formatPf(combo.profitFactor)}", style = TabularMonoStyle.copy(fontSize = 11.sp), color = palette.accentTertiary)
            }
        }
    }
}

@Composable
private fun MetricRow(label: String, value: String, valueColor: Color) {
    val palette = LocalGlassPalette.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, modifier = Modifier.weight(1f))
        Text(value, style = TabularMonoStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold), color = valueColor)
    }
}
