package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.math.TradeCalculator
import com.example.core.model.*
import com.example.ui.components.LiquidChip
import com.example.ui.components.RichMarkdownView
import com.example.ui.glass.HeroLiquidGlassCard
import com.example.ui.glass.SmokedGlassRowCard
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.SemanticColors
import com.example.ui.theme.TabularMonoStyle
import java.io.File
import java.time.LocalDate
import java.util.UUID

private enum class PlaybookTab(val label: String) {
    RULES("Rules"),
    SETUPS("Setups"),
    REVIEWS("Reviews"),
    CONFIG("Config")
}

@Composable
fun PlaybookScreen(
    settings: TradingSettings,
    trades: List<TradeRecord>,
    reviews: List<WeeklyReview>,
    strategyDocs: List<StrategyDoc>,
    checkedRuleIndices: Set<Int>,
    onToggleChecklist: (Int) -> Unit,
    onResetChecklist: () -> Unit,
    onSaveSettings: (TradingSettings) -> Unit,
    onSaveReview: (WeeklyReview) -> Unit,
    onSaveDoc: (StrategyDoc) -> Unit,
    onOpenSyncCenter: () -> Unit,
    chartFileProvider: ((String) -> File)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val haptics = LocalHapticFeedback.current
    var tab by remember { mutableStateOf(PlaybookTab.RULES) }
    var showNewReviewDialog by remember { mutableStateOf(false) }

    val rulesDoc = strategyDocs.find { it.docKey == "rules" }
    val setupsDoc = strategyDocs.find { it.docKey == "setups" }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("playbook_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Playbook & Rules", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                    LiquidChip(
                        label = "Sync & App",
                        selected = false,
                        leadingIcon = Icons.Rounded.Sync,
                        onClick = onOpenSyncCenter
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PlaybookTab.entries) { t ->
                        LiquidChip(t.label, tab == t, { tab = t })
                    }
                }
            }
        }

        when (tab) {
            PlaybookTab.RULES -> {
                item(key = "checklist") {
                    HeroLiquidGlassCard(cornerRadius = 20.dp, accentTint = SemanticColors.Win) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("DAILY PRE-TRADE CHECKLIST (${checkedRuleIndices.size}/${TaxonomyDefaults.defaultPreTradeChecklist.size})", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                TextButton(onClick = onResetChecklist) { Text("Reset", color = palette.accentTertiary) }
                            }
                            TaxonomyDefaults.defaultPreTradeChecklist.forEachIndexed { idx, rule ->
                                val checked = idx in checkedRuleIndices
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleChecklist(idx)
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(checked = checked, onCheckedChange = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        rule,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (checked) SemanticColors.Win else palette.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "non_neg") {
                    HeroLiquidGlassCard(cornerRadius = 20.dp) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("9 NON-NEGOTIABLE RULES", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            TaxonomyDefaults.nonNegotiableRules.forEachIndexed { i, r ->
                                Text("${i + 1}. $r", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                            }
                        }
                    }
                }

                item(key = "stand_down") {
                    HeroLiquidGlassCard(cornerRadius = 20.dp, accentTint = SemanticColors.Loss) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("IMMEDIATE STAND-DOWN TRIGGERS", style = MaterialTheme.typography.labelSmall, color = SemanticColors.Loss)
                            TaxonomyDefaults.standDownTriggers.forEach { trig ->
                                Text("• $trig", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                            }
                        }
                    }
                }

                if (rulesDoc != null) {
                    item(key = "rules_doc") {
                        EditableStrategyDocCard(
                            doc = rulesDoc,
                            onSave = onSaveDoc,
                            chartFileProvider = chartFileProvider
                        )
                    }
                }
            }

            PlaybookTab.SETUPS -> {
                item(key = "po3_cards") {
                    HeroLiquidGlassCard(cornerRadius = 20.dp) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("PO3 + LRL PLAYBOOK MODELS", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            TaxonomyDefaults.playbooks.forEach { name ->
                                SmokedGlassRowCard {
                                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(name, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                        Text("HTF → 8:30 Sweep → iFVG/LRL", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = palette.accentSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
                if (setupsDoc != null) {
                    item(key = "setups_doc") {
                        EditableStrategyDocCard(
                            doc = setupsDoc,
                            onSave = onSaveDoc,
                            chartFileProvider = chartFileProvider
                        )
                    }
                }
            }

            PlaybookTab.REVIEWS -> {
                item(key = "new_rev_btn") {
                    Button(
                        onClick = { showNewReviewDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentPrimary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("New Weekly Review")
                    }
                }
                items(reviews, key = { it.id }) { rev ->
                    val weekTrades = trades.filter {
                        (rev.weekStart.isBlank() || it.date >= rev.weekStart) &&
                            (rev.weekEnd.isBlank() || it.date <= rev.weekEnd)
                    }
                    val net = weekTrades.sumOf { it.pnl }
                    HeroLiquidGlassCard(cornerRadius = 18.dp) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(rev.title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, modifier = Modifier.weight(1f))
                                Text(
                                    TradeCalculator.formatUsd(net),
                                    style = TabularMonoStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                                    color = if (net >= 0) SemanticColors.Win else SemanticColors.Loss
                                )
                            }
                            Text("${rev.weekStart} → ${rev.weekEnd} • ${weekTrades.size} trades • Discipline ${rev.disciplineScore}/10", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            if (rev.keyLesson.isNotBlank()) {
                                Text("Lesson: ${rev.keyLesson}", style = MaterialTheme.typography.bodySmall, color = palette.accentTertiary)
                            }
                            if (rev.bodyMarkdown.isNotBlank()) {
                                RichMarkdownView(
                                    markdown = rev.bodyMarkdown,
                                    chartFileProvider = chartFileProvider,
                                    maxBlocks = 4
                                )
                            }
                        }
                    }
                }
            }

            PlaybookTab.CONFIG -> {
                item(key = "settings_form") {
                    TradingSettingsEditorCard(settings = settings, onSave = onSaveSettings)
                }
            }
        }
    }

    if (showNewReviewDialog) {
        var title by remember { mutableStateOf("Weekly Review — ${LocalDate.now()}") }
        var start by remember { mutableStateOf(LocalDate.now().minusDays(6).toString()) }
        var end by remember { mutableStateOf(LocalDate.now().toString()) }
        var lesson by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewReviewDialog = false },
            containerColor = androidx.compose.ui.graphics.Color(0xEE0D1015),
            title = { Text("Create Weekly Review", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(start, { start = it }, label = { Text("Start") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(end, { end = it }, label = { Text("End") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(lesson, { lesson = it }, label = { Text("Key Lesson") }, singleLine = true)
                    OutlinedTextField(body, { body = it }, label = { Text("Reflection") }, minLines = 3)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveReview(
                        WeeklyReview(
                            id = UUID.randomUUID().toString(),
                            title = title,
                            weekStart = start,
                            weekEnd = end,
                            keyLesson = lesson,
                            bodyMarkdown = body
                        )
                    )
                    showNewReviewDialog = false
                }) { Text("Save", color = palette.accentTertiary) }
            },
            dismissButton = {
                TextButton(onClick = { showNewReviewDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun EditableStrategyDocCard(
    doc: StrategyDoc,
    onSave: (StrategyDoc) -> Unit,
    chartFileProvider: ((String) -> File)? = null
) {
    val palette = LocalGlassPalette.current
    var editing by remember { mutableStateOf(false) }
    var draft by remember(doc.bodyMarkdown) { mutableStateOf(doc.bodyMarkdown) }

    HeroLiquidGlassCard(cornerRadius = 20.dp) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    doc.title.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp
                    ),
                    color = palette.textSecondary
                )
                TextButton(onClick = {
                    if (editing) onSave(doc.copy(bodyMarkdown = draft))
                    editing = !editing
                }) {
                    Text(if (editing) "Save" else "Edit", color = palette.accentTertiary)
                }
            }
            if (editing) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    minLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                RichMarkdownView(
                    markdown = doc.bodyMarkdown,
                    chartFileProvider = chartFileProvider
                )
            }
        }
    }
}

@Composable
private fun TradingSettingsEditorCard(settings: TradingSettings, onSave: (TradingSettings) -> Unit) {
    val palette = LocalGlassPalette.current
    var accountName by remember(settings) { mutableStateOf(settings.accountName) }
    var target by remember(settings) { mutableStateOf(settings.profitTargetUsd.toString()) }
    var risk by remember(settings) { mutableStateOf(settings.riskPerTradeUsd.toString()) }
    var maxDaily by remember(settings) { mutableStateOf(settings.maxDailyLossUsd.toString()) }
    var maxDd by remember(settings) { mutableStateOf(settings.maxDrawdownUsd.toString()) }
    var consistency by remember(settings) { mutableStateOf(settings.consistencyCapPct.toString()) }
    var beThreshold by remember(settings) { mutableStateOf(settings.breakevenThreshold.toString()) }
    var maxTrades by remember(settings) { mutableStateOf(settings.maxTradesPerDay.toString()) }
    var minCombo by remember(settings) { mutableStateOf(settings.minComboSample.toString()) }

    HeroLiquidGlassCard(cornerRadius = 20.dp) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("LIVE PROP FIRM & ENGINE CONFIG", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            OutlinedTextField(accountName, { accountName = it }, label = { Text("Account Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField(target, { target = it }, "Profit Target ($)", Modifier.weight(1f))
                NumField(risk, { risk = it }, "Risk / Trade ($)", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField(maxDaily, { maxDaily = it }, "Max Daily Loss ($)", Modifier.weight(1f))
                NumField(maxDd, { maxDd = it }, "Max Drawdown ($)", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField(consistency, { consistency = it }, "Consistency Cap %", Modifier.weight(1f))
                NumField(beThreshold, { beThreshold = it }, "BE Threshold ($)", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField(maxTrades, { maxTrades = it }, "Max Trades / Day", Modifier.weight(1f))
                NumField(minCombo, { minCombo = it }, "Min Combo N", Modifier.weight(1f))
            }
            Button(
                onClick = {
                    onSave(
                        settings.copy(
                            accountName = accountName.ifBlank { settings.accountName },
                            profitTargetUsd = target.toDoubleOrNull() ?: settings.profitTargetUsd,
                            riskPerTradeUsd = risk.toDoubleOrNull() ?: settings.riskPerTradeUsd,
                            maxDailyLossUsd = maxDaily.toDoubleOrNull() ?: settings.maxDailyLossUsd,
                            maxDrawdownUsd = maxDd.toDoubleOrNull() ?: settings.maxDrawdownUsd,
                            consistencyCapPct = consistency.toDoubleOrNull() ?: settings.consistencyCapPct,
                            breakevenThreshold = beThreshold.toDoubleOrNull() ?: settings.breakevenThreshold,
                            maxTradesPerDay = maxTrades.toIntOrNull()?.coerceAtLeast(1) ?: settings.maxTradesPerDay,
                            minComboSample = minCombo.toIntOrNull()?.coerceAtLeast(1) ?: settings.minComboSample
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accentPrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Save & Recompute Analytics", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun NumField(value: String, onValueChange: (String) -> Unit, label: String, modifier: Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 11.sp, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
    )
}
