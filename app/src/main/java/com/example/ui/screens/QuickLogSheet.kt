package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.model.*
import com.example.ui.components.LiquidChip
import com.example.ui.glass.HeroLiquidGlassCard
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.SemanticColors
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickLogSheet(
    initialTrade: TradeRecord?,
    settings: TradingSettings,
    onDismiss: () -> Unit,
    onSave: (TradeRecord, Boolean) -> Unit,
    onImportChart: suspend (Uri, String, String) -> String?
) {
    val palette = LocalGlassPalette.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val nowNy = remember { ZonedDateTime.now(ZoneId.of("America/New_York")) }
    val tradeId = remember(initialTrade) { initialTrade?.id ?: UUID.randomUUID().toString() }

    var symbol by remember { mutableStateOf(initialTrade?.symbol ?: settings.defaultSymbol) }
    var date by remember { mutableStateOf(initialTrade?.date ?: LocalDate.now().toString()) }
    var entryTime by remember { mutableStateOf(initialTrade?.entryTime ?: nowNy.format(DateTimeFormatter.ofPattern("HH:mm:ss"))) }
    var exitTime by remember { mutableStateOf(initialTrade?.exitTime ?: nowNy.plusMinutes(15).format(DateTimeFormatter.ofPattern("HH:mm:ss"))) }
    var direction by remember { mutableStateOf(initialTrade?.direction ?: TradeDirection.LONG) }
    var pnlText by remember { mutableStateOf(initialTrade?.pnl?.toString() ?: "") }
    var entryPrice by remember { mutableStateOf(initialTrade?.entryPrice?.toString() ?: "") }
    var exitPrice by remember { mutableStateOf(initialTrade?.exitPrice?.toString() ?: "") }
    var stopLoss by remember { mutableStateOf(initialTrade?.stopLoss?.toString() ?: "") }
    var stopLossUnit by remember { mutableStateOf(initialTrade?.stopLossUnit ?: StopLossUnit.POINTS) }
    var target by remember { mutableStateOf(initialTrade?.target?.toString() ?: "") }
    var sizeQty by remember { mutableStateOf(initialTrade?.sizeQty?.toString() ?: "1") }
    var mae by remember { mutableStateOf(initialTrade?.mae?.let { kotlin.math.abs(it).toString() } ?: "") }
    var mfe by remember { mutableStateOf(initialTrade?.mfe?.let { kotlin.math.abs(it).toString() } ?: "") }
    var maeR by remember { mutableStateOf(initialTrade?.let { com.example.core.math.TradeCalculator.effectiveMaeR(it, settings) }?.let { String.format(java.util.Locale.US, "%.2f", it) } ?: "") }
    var mfeR by remember { mutableStateOf(initialTrade?.let { com.example.core.math.TradeCalculator.effectiveMfeR(it, settings) }?.let { String.format(java.util.Locale.US, "%.2f", it) } ?: "") }
    var tradeNumber by remember { mutableStateOf((initialTrade?.tradeNumber ?: 1).toString()) }
    var followedPlan by remember { mutableStateOf(initialTrade?.followedPlan ?: true) }
    var grade by remember { mutableStateOf(initialTrade?.grade ?: ExecutionGrade.A) }
    var movedToBe by remember { mutableStateOf(initialTrade?.movedToBe ?: false) }
    var beImpact by remember { mutableStateOf(initialTrade?.beImpact ?: BeImpact.NA) }
    var notes by remember { mutableStateOf(initialTrade?.notesMarkdown ?: "") }

    var playbook by remember { mutableStateOf(initialTrade?.playbook?.toSet() ?: emptySet()) }
    var confluences by remember { mutableStateOf(initialTrade?.confluences?.toSet() ?: emptySet()) }
    var confirmations by remember { mutableStateOf(initialTrade?.confirmations?.toSet() ?: emptySet()) }
    var bonus by remember { mutableStateOf(initialTrade?.bonus?.toSet() ?: emptySet()) }
    var liqTarget by remember { mutableStateOf(initialTrade?.liquidityTarget?.toSet() ?: emptySet()) }
    var mistakes by remember { mutableStateOf(initialTrade?.mistakes?.toSet() ?: emptySet()) }
    var posEmo by remember { mutableStateOf(initialTrade?.positiveEmotions?.toSet() ?: emptySet()) }
    var negEmo by remember { mutableStateOf(initialTrade?.negativeEmotions?.toSet() ?: emptySet()) }
    var attachments by remember { mutableStateOf(initialTrade?.chartAttachments ?: emptyList()) }
    var activeSlot by remember { mutableStateOf("Entry") }
    var customTagDialogFor by remember { mutableStateOf<String?>(null) }
    var customTagInput by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val savedName = onImportChart(uri, activeSlot, tradeId)
                if (savedName != null) {
                    attachments = (attachments + savedName).distinct().take(3)
                }
            }
        }
    }

    fun buildRecord(isDraft: Boolean): TradeRecord {
        val pnlVal = pnlText.toDoubleOrNull() ?: 0.0
        val risk = settings.riskPerTradeUsd.takeIf { it > 0 } ?: 20.0
        return (initialTrade ?: TradeRecord(id = tradeId)).copy(
            symbol = symbol.ifBlank { "NAS100" },
            date = date.trim().take(10),
            entryTime = entryTime.trim(),
            exitTime = exitTime.trim(),
            direction = direction,
            pnl = pnlVal,
            entryPrice = entryPrice.toDoubleOrNull(),
            exitPrice = exitPrice.toDoubleOrNull(),
            stopLoss = stopLoss.toDoubleOrNull(),
            stopLossUnit = stopLossUnit,
            target = target.toDoubleOrNull(),
            sizeQty = sizeQty.toDoubleOrNull() ?: 1.0,
            realizedRr = pnlVal / risk,
            mae = mae.toDoubleOrNull()?.let { kotlin.math.abs(it) },
            mfe = mfe.toDoubleOrNull()?.let { kotlin.math.abs(it) },
            maeR = maeR.toDoubleOrNull()?.let { kotlin.math.abs(it) }
                ?: com.example.core.math.TradeCalculator.computeExcursionR(
                    rawExcursion = mae.toDoubleOrNull(),
                    entryPrice = entryPrice.toDoubleOrNull(),
                    stopLoss = stopLoss.toDoubleOrNull(),
                    stopLossUnit = stopLossUnit,
                    riskPerTradeUsd = settings.riskPerTradeUsd
                ),
            mfeR = mfeR.toDoubleOrNull()?.let { kotlin.math.abs(it) }
                ?: com.example.core.math.TradeCalculator.computeExcursionR(
                    rawExcursion = mfe.toDoubleOrNull(),
                    entryPrice = entryPrice.toDoubleOrNull(),
                    stopLoss = stopLoss.toDoubleOrNull(),
                    stopLossUnit = stopLossUnit,
                    riskPerTradeUsd = settings.riskPerTradeUsd
                ),
            tradeNumber = tradeNumber.toIntOrNull()?.coerceAtLeast(1) ?: 1,
            followedPlan = followedPlan,
            grade = grade,
            movedToBe = movedToBe,
            beImpact = if (movedToBe) beImpact else BeImpact.NA,
            playbook = playbook.toList(),
            confluences = confluences.toList(),
            confirmations = confirmations.toList(),
            bonus = bonus.toList(),
            liquidityTarget = liqTarget.toList(),
            mistakes = mistakes.toList(),
            positiveEmotions = posEmo.toList(),
            negativeEmotions = negEmo.toList(),
            chartAttachments = attachments,
            notesMarkdown = notes,
            isDraft = isDraft,
            account = settings.accountName,
            strategy = settings.defaultStrategy
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.canvas.copy(alpha = 0.72f))
                .testTag("quick_log_sheet"),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.94f)
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(Color(0xF50B0E13))
                    .border(
                        width = 0.8.dp,
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                    )
                    .imePadding()
            ) {
                // Pinned Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 8.dp, top = 14.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (initialTrade == null) "Log Trade" else "Edit Trade",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close sheet", tint = palette.textSecondary)
                    }
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                // Smooth deterministic scrollable body (no LazyColumn height-estimation jumps!)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Direction + P&L + Date/Time
                    HeroLiquidGlassCard(cornerRadius = 18.dp) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidChip(
                                label = "Long",
                                selected = direction == TradeDirection.LONG,
                                accentColor = SemanticColors.Win,
                                onClick = { direction = TradeDirection.LONG },
                                modifier = Modifier.weight(1f)
                            )
                            LiquidChip(
                                label = "Short",
                                selected = direction == TradeDirection.SHORT,
                                accentColor = SemanticColors.Loss,
                                onClick = { direction = TradeDirection.SHORT },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassField(symbol, { symbol = it.uppercase() }, "Symbol", Modifier.weight(1f))
                            GlassField(pnlText, { pnlText = it }, "P&L ($)", Modifier.weight(1f), numeric = true)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassField(date, { date = it }, "Date (YYYY-MM-DD)", Modifier.weight(1.3f))
                            GlassField(tradeNumber, { tradeNumber = it }, "Trade #", Modifier.weight(0.7f), numeric = true)
                        }
                        val tNum = tradeNumber.toIntOrNull() ?: 1
                        if (tNum > settings.maxTradesPerDay) {
                            Text(
                                "⚠ Charter alert: exceeds max ${settings.maxTradesPerDay} trade/day rule.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.Warning
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassField(entryTime, { entryTime = it }, "Entry Time (NY)", Modifier.weight(1f))
                            GlassField(exitTime, { exitTime = it }, "Exit Time (NY)", Modifier.weight(1f))
                        }
                }
            }

            // Execution Prices + Points vs Price Toggle + MFE/MAE
            HeroLiquidGlassCard(cornerRadius = 18.dp) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("STOP LOSS UNIT", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StopLossUnit.entries.forEach { u ->
                                    LiquidChip(u.label, stopLossUnit == u, { stopLossUnit = u })
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassField(entryPrice, { entryPrice = it }, "Entry", Modifier.weight(1f), numeric = true)
                            GlassField(exitPrice, { exitPrice = it }, "Exit", Modifier.weight(1f), numeric = true)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassField(stopLoss, { stopLoss = it }, "SL (${stopLossUnit.label})", Modifier.weight(1f), numeric = true)
                            GlassField(target, { target = it }, "TP", Modifier.weight(1f), numeric = true)
                            GlassField(sizeQty, { sizeQty = it }, "Qty", Modifier.weight(0.7f), numeric = true)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassField(mae, { rawVal ->
                                mae = rawVal
                                val derived = com.example.core.math.TradeCalculator.computeExcursionR(
                                    rawExcursion = rawVal.toDoubleOrNull(),
                                    entryPrice = entryPrice.toDoubleOrNull(),
                                    stopLoss = stopLoss.toDoubleOrNull(),
                                    stopLossUnit = stopLossUnit,
                                    riskPerTradeUsd = settings.riskPerTradeUsd
                                )
                                if (derived != null) {
                                    maeR = String.format(java.util.Locale.US, "%.2f", derived)
                                }
                            }, "MAE (${stopLossUnit.label})", Modifier.weight(1f), numeric = true)
                            GlassField(mfe, { rawVal ->
                                mfe = rawVal
                                val derived = com.example.core.math.TradeCalculator.computeExcursionR(
                                    rawExcursion = rawVal.toDoubleOrNull(),
                                    entryPrice = entryPrice.toDoubleOrNull(),
                                    stopLoss = stopLoss.toDoubleOrNull(),
                                    stopLossUnit = stopLossUnit,
                                    riskPerTradeUsd = settings.riskPerTradeUsd
                                )
                                if (derived != null) {
                                    mfeR = String.format(java.util.Locale.US, "%.2f", derived)
                                }
                            }, "MFE (${stopLossUnit.label})", Modifier.weight(1f), numeric = true)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassField(maeR, { maeR = it }, "MAER (R)", Modifier.weight(1f), numeric = true)
                            GlassField(mfeR, { mfeR = it }, "MFER (R)", Modifier.weight(1f), numeric = true)
                        }
                        Text(
                            text = "Enter MAE/MFE to auto-compute MAER & MFER from SL (or enter R-multiples directly).",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = palette.textMuted
                        )
                }
            }

            // Grade, Plan & BE Controls
            HeroLiquidGlassCard(cornerRadius = 18.dp) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("EXECUTION GRADE", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ExecutionGrade.entries.forEach { g ->
                                LiquidChip(g.label, grade == g, { grade = g }, Modifier.weight(1f))
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Followed Plan?", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Switch(checked = followedPlan, onCheckedChange = { followedPlan = it })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Moved to Break-Even?", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Switch(checked = movedToBe, onCheckedChange = { movedToBe = it })
                        }
                        if (movedToBe) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BeImpact.entries.forEach { imp ->
                                    LiquidChip(imp.label, beImpact == imp, { beImpact = imp })
                                }
                            }
                        }
                }
            }

            // Taxonomy Chip Groups
            HeroLiquidGlassCard(cornerRadius = 18.dp) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        TagSelectorSection("Playbook", TaxonomyDefaults.playbooks, playbook, palette.accentPrimary,
                            onToggle = { t -> playbook = playbook.toggle(t) },
                            onAddCustom = { customTagDialogFor = "Playbook" })
                        TagSelectorSection("HTF Confluences", TaxonomyDefaults.confluences, confluences, SemanticColors.HtfColor,
                            onToggle = { t -> confluences = confluences.toggle(t) },
                            onAddCustom = { customTagDialogFor = "HTF" })
                        TagSelectorSection("Confirmations", TaxonomyDefaults.confirmations, confirmations, SemanticColors.ConfColor,
                            onToggle = { t -> confirmations = confirmations.toggle(t) },
                            onAddCustom = { customTagDialogFor = "CONF" })
                        TagSelectorSection("Bonus", TaxonomyDefaults.bonus, bonus, SemanticColors.BonusColor,
                            onToggle = { t -> bonus = bonus.toggle(t) },
                            onAddCustom = { customTagDialogFor = "BONUS" })
                        TagSelectorSection("Liquidity Target", TaxonomyDefaults.liquidityTargets, liqTarget, SemanticColors.LiqColor,
                            onToggle = { t -> liqTarget = liqTarget.toggle(t) },
                            onAddCustom = { customTagDialogFor = "LIQ" })
                        TagSelectorSection("Mistakes", TaxonomyDefaults.mistakes, mistakes, SemanticColors.Warning,
                            onToggle = { t -> mistakes = mistakes.toggle(t) },
                            onAddCustom = { customTagDialogFor = "Mistake" })
                        TagSelectorSection("Positive Emotions", TaxonomyDefaults.positiveEmotions, posEmo, SemanticColors.Win,
                            onToggle = { t -> posEmo = posEmo.toggle(t) },
                            onAddCustom = { customTagDialogFor = "PosEmo" })
                        TagSelectorSection("Negative Emotions", TaxonomyDefaults.negativeEmotions, negEmo, SemanticColors.Loss,
                            onToggle = { t -> negEmo = negEmo.toggle(t) },
                            onAddCustom = { customTagDialogFor = "NegEmo" })
                }
            }

            // Chart Screenshot Slots (Photo Picker -> .webp)
            HeroLiquidGlassCard(cornerRadius = 18.dp) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ATTACH CHARTS (COMPRESSED TO .WEBP)", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Before", "Entry", "After").forEach { slot ->
                                LiquidChip(
                                    label = slot,
                                    selected = attachments.any { it.contains(slot, true) },
                                    leadingIcon = Icons.Rounded.AddPhotoAlternate,
                                    onClick = {
                                        activeSlot = slot
                                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        if (attachments.isNotEmpty()) {
                            Text("${attachments.size} chart(s) attached: ${attachments.joinToString()}", style = MaterialTheme.typography.bodySmall, color = SemanticColors.Win)
                        }
                }
            }

            // Notes
            OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Execution Notes") },
                    minLines = 3,
                    maxLines = 8,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accentPrimary,
                        unfocusedBorderColor = palette.glassBorder,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    )
            )

            Spacer(Modifier.height(8.dp))
                } // end scrollable form column

                // Pinned Bottom Actions (always accessible above navigation bar!)
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xF80B0E13))
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onSave(buildRecord(isDraft = true), false) },
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Save Draft", color = palette.textPrimary)
                    }
                    Button(
                        onClick = { onSave(buildRecord(isDraft = false), true) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentPrimary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.weight(1f).height(50.dp).testTag("save_trade_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Save & Sync", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    customTagDialogFor?.let { cat ->
        AlertDialog(
            onDismissRequest = { customTagDialogFor = null },
            containerColor = androidx.compose.ui.graphics.Color(0xEE0D1015),
            title = { Text("Add Custom $cat Tag", color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = customTagInput,
                    onValueChange = { customTagInput = it },
                    singleLine = true,
                    placeholder = { Text("Enter tag name") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val v = customTagInput.trim()
                    if (v.isNotEmpty()) {
                        when (cat) {
                            "Playbook" -> playbook = playbook + v
                            "HTF" -> confluences = confluences + v
                            "CONF" -> confirmations = confirmations + v
                            "BONUS" -> bonus = bonus + v
                            "LIQ" -> liqTarget = liqTarget + v
                            "Mistake" -> mistakes = mistakes + v
                            "PosEmo" -> posEmo = posEmo + v
                            "NegEmo" -> negEmo = negEmo + v
                        }
                    }
                    customTagInput = ""
                    customTagDialogFor = null
                }) { Text("Add", color = palette.accentTertiary) }
            },
            dismissButton = {
                TextButton(onClick = { customTagDialogFor = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagSelectorSection(
    title: String,
    defaults: List<String>,
    selected: Set<String>,
    accent: androidx.compose.ui.graphics.Color,
    onToggle: (String) -> Unit,
    onAddCustom: () -> Unit
) {
    val palette = LocalGlassPalette.current
    val allTags = remember(defaults, selected) { (defaults + selected).distinct() }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = palette.textSecondary)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            allTags.forEach { tag ->
                LiquidChip(
                    label = tag,
                    selected = tag in selected,
                    accentColor = accent,
                    onClick = { onToggle(tag) }
                )
            }
            LiquidChip(
                label = "+ Custom",
                selected = false,
                onClick = onAddCustom,
                leadingIcon = Icons.Rounded.Add
            )
        }
    }
}

@Composable
private fun GlassField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    numeric: Boolean = false
) {
    val palette = LocalGlassPalette.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1, fontSize = 11.sp) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = if (numeric) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default,
        modifier = modifier,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = palette.accentPrimary,
            unfocusedBorderColor = palette.glassBorder.copy(alpha = 0.5f),
            focusedTextColor = palette.textPrimary,
            unfocusedTextColor = palette.textPrimary
        )
    )
}

private fun <T> Set<T>.toggle(item: T): Set<T> = if (item in this) this - item else this + item
