package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.core.math.TradeCalculator
import com.example.core.model.TradeRecord
import com.example.core.model.TradeResult
import com.example.core.model.TradingSettings
import com.example.ui.components.CategoryBadge
import com.example.ui.components.GradeBadge
import com.example.ui.components.LiquidChip
import com.example.ui.components.MfeMaeBar
import com.example.ui.components.RichMarkdownView
import com.example.ui.glass.HeroLiquidGlassCard
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.SemanticColors
import com.example.ui.theme.TabularMonoStyle
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TradeDetailScreen(
    trade: TradeRecord,
    settings: TradingSettings,
    chartFileProvider: (String) -> File,
    onBack: () -> Unit,
    onEdit: (TradeRecord) -> Unit,
    onDuplicate: (TradeRecord) -> Unit,
    onDelete: (TradeRecord, Boolean) -> Unit,
    onSaveNotes: (TradeRecord) -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = LocalGlassPalette.current
    val result = TradeCalculator.computeResult(trade, settings)
    val resColor = when (result) {
        TradeResult.WIN -> SemanticColors.Win
        TradeResult.LOSS -> SemanticColors.Loss
        TradeResult.BE -> SemanticColors.BreakEven
    }
    var fullScreenImage by remember { mutableStateOf<Any?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var moveToTrash by remember { mutableStateOf(true) }
    var editingNotes by remember { mutableStateOf(false) }
    var notesDraft by remember(trade.id, trade.notesMarkdown) { mutableStateOf(trade.notesMarkdown) }

    val imageSources: List<Any> = remember(trade.chartAttachments, trade.backupChartUrls) {
        val locals = trade.chartAttachments.mapNotNull { chartFileProvider(it).takeIf(File::exists) }
        if (locals.isNotEmpty()) locals else trade.backupChartUrls
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("trade_detail_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Action Bar
        item(key = "topbar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = { onEdit(trade) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit trade", tint = palette.accentTertiary)
                    }
                    IconButton(onClick = { onDuplicate(trade) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate trade", tint = palette.textSecondary)
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete trade", tint = SemanticColors.Loss)
                    }
                }
            }
        }

        // Hero P&L Header
        item(key = "hero") {
            HeroLiquidGlassCard(cornerRadius = 22.dp, accentTint = resColor) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "${trade.symbol} • ${trade.direction.label}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                "${trade.date} • ${trade.entryTime.take(5)}–${trade.exitTime.take(5)} EST • Trade #${trade.tradeNumber}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        GradeBadge(trade.grade)
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            TradeCalculator.formatUsd(trade.pnl),
                            style = TabularMonoStyle.copy(fontSize = 32.sp, fontWeight = FontWeight.Bold),
                            color = resColor
                        )
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                TradeCalculator.formatR(TradeCalculator.computeRealizedRr(trade, settings)),
                                style = TabularMonoStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
                                color = palette.accentTertiary
                            )
                            Text(
                                text = "Sync: ${trade.provenance.label}" + if (trade.hasConflict) " ⚠" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (trade.hasConflict) SemanticColors.Warning else palette.textMuted
                            )
                        }
                    }
                    if (trade.hasConflict) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(SemanticColors.WarningSoft)
                                .padding(10.dp)
                        ) {
                            Text(
                                "This trade has a pending 3-way sync conflict. Open Sync & Vault Center to resolve.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.Warning
                            )
                        }
                    }
                }
            }
        }

        // Chart Gallery / Carousel
        if (imageSources.isNotEmpty()) {
            item(key = "charts") {
                HeroLiquidGlassCard(cornerRadius = 18.dp) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Charts (tap to pinch-zoom)", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        imageSources.forEachIndexed { idx, src ->
                            AsyncImage(
                                model = src,
                                contentDescription = "Trade chart ${idx + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { fullScreenImage = src }
                            )
                        }
                    }
                }
            }
        }

        // Metrics Strip + MFE/MAE Bar
        item(key = "metrics") {
            HeroLiquidGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        DetailMiniStat("Entry", trade.entryPrice?.toString() ?: "—")
                        DetailMiniStat("Exit", trade.exitPrice?.toString() ?: "—")
                        DetailMiniStat("SL (${trade.stopLossUnit.label})", trade.stopLoss?.toString() ?: "—")
                        DetailMiniStat("Hold", "${TradeCalculator.computeHoldTimeMinutes(trade.entryTime, trade.exitTime)}m")
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        DetailMiniStat("Session", trade.session)
                        DetailMiniStat("Followed Plan", when (trade.followedPlan) { true -> "Yes"; false -> "No"; null -> "—" })
                        DetailMiniStat("Moved BE", if (trade.movedToBe) trade.beImpact.label else "No")
                        DetailMiniStat("Size", trade.sizeQty?.toString() ?: "—")
                    }
                    MfeMaeBar(
                        maeR = TradeCalculator.effectiveMaeR(trade, settings),
                        mfeR = TradeCalculator.effectiveMfeR(trade, settings),
                        maeRaw = trade.mae,
                        mfeRaw = trade.mfe
                    )
                }
            }
        }

        // Taxonomy Badges
        item(key = "badges") {
            HeroLiquidGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("CONFLUENCE STACK", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        trade.confluences.forEach { CategoryBadge("HTF", it) }
                        trade.confirmations.forEach { CategoryBadge("CONF", it) }
                        trade.bonus.forEach { CategoryBadge("BONUS", it) }
                        trade.liquidityTarget.forEach { CategoryBadge("LIQ", it) }
                    }
                    if (trade.playbook.isNotEmpty()) {
                        Text("Playbook: ${trade.playbook.joinToString(" • ")}", style = MaterialTheme.typography.bodySmall, color = palette.accentTertiary)
                    }
                    if (trade.positiveEmotions.isNotEmpty() || trade.negativeEmotions.isNotEmpty()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (trade.positiveEmotions.isNotEmpty()) {
                                Text("+: ${trade.positiveEmotions.joinToString()}", style = MaterialTheme.typography.bodySmall, color = SemanticColors.Win, modifier = Modifier.weight(1f))
                            }
                            if (trade.negativeEmotions.isNotEmpty()) {
                                Text("-: ${trade.negativeEmotions.joinToString()}", style = MaterialTheme.typography.bodySmall, color = SemanticColors.Loss, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    if (trade.mistakes.isNotEmpty()) {
                        Text("Mistakes: ${trade.mistakes.joinToString()}", style = MaterialTheme.typography.bodySmall, color = SemanticColors.Warning)
                    }
                }
            }
        }

        // Execution Notes
        item(key = "notes") {
            HeroLiquidGlassCard(cornerRadius = 18.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("EXECUTION NOTES", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        TextButton(onClick = {
                            if (editingNotes) {
                                onSaveNotes(trade.copy(notesMarkdown = notesDraft))
                            }
                            editingNotes = !editingNotes
                        }) {
                            Text(if (editingNotes) "Save" else "Edit", color = palette.accentTertiary)
                        }
                    }
                    if (editingNotes) {
                        OutlinedTextField(
                            value = notesDraft,
                            onValueChange = { notesDraft = it },
                            minLines = 4,
                            maxLines = 12,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accentPrimary,
                                unfocusedBorderColor = palette.glassBorder,
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary
                            )
                        )
                    } else {
                        RichMarkdownView(
                            markdown = trade.notesMarkdown,
                            chartFileProvider = chartFileProvider,
                            onImageClick = { fullScreenImage = it },
                            emptyText = "No execution notes logged yet."
                        )
                    }
                }
            }
        }
    }

    // Pinch-Zoom Full-Screen Viewer
    fullScreenImage?.let { imgModel ->
        var scale by remember { mutableFloatStateOf(1f) }
        var offsetX by remember { mutableFloatStateOf(0f) }
        var offsetY by remember { mutableFloatStateOf(0f) }
        Dialog(
            onDismissRequest = { fullScreenImage = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.96f))
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 5f)
                            if (scale > 1f) {
                                offsetX += pan.x
                                offsetY += pan.y
                            } else {
                                offsetX = 0f; offsetY = 0f
                            }
                        }
                    }
            ) {
                AsyncImage(
                    model = imgModel,
                    contentDescription = "Zoomable trade chart",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offsetX
                            translationY = offsetY
                        }
                )
                IconButton(
                    onClick = { fullScreenImage = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 40.dp, end = 16.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close viewer", tint = Color.White)
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = Color(0xEE0D1015),
            title = { Text("Delete Trade?", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("This removes ${trade.symbol} (${trade.date}) from your journal.", color = palette.textSecondary)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = moveToTrash, onCheckedChange = { moveToTrash = it })
                        Text("Move Obsidian file to .trash/ instead of hard delete", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete(trade, moveToTrash)
                }) { Text("Delete", color = SemanticColors.Loss) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel", color = palette.textSecondary) }
            }
        )
    }
}

@Composable
private fun DetailMiniStat(label: String, value: String) {
    val palette = LocalGlassPalette.current
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = palette.textMuted)
        Text(value, style = TabularMonoStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = palette.textPrimary)
    }
}
