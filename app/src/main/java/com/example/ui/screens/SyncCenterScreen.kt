package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.core.model.*
import com.example.ui.components.LiquidChip
import com.example.ui.components.StatusPulseDot
import com.example.ui.glass.HeroLiquidGlassCard
import com.example.ui.glass.SmokedGlassRowCard
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.SemanticColors
import com.example.ui.theme.TabularMonoStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SyncCenterScreen(
    prefs: AppPreferences,
    syncStatus: SyncStatusState,
    pendingApprovals: List<ApprovalQueueItem>,
    onBack: () -> Unit,
    onPickObsidianVault: () -> Unit,
    onUnlinkObsidian: () -> Unit,
    onToggleObsidianReadOnly: (Boolean) -> Unit,
    onSignInGoogle: (String) -> Unit,
    onSignOutGoogle: () -> Unit,
    onSyncNow: () -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
    onToggleExportReports: (Boolean) -> Unit,
    onResolveApproval: (ApprovalQueueItem, String) -> Unit,
    onSelectTheme: (GlassThemeId) -> Unit,
    onSelectMotionMode: (MotionMode) -> Unit,
    onBlurChange: (Float) -> Unit,
    onSpecularChange: (Float) -> Unit,
    onOrbSpeedChange: (Float) -> Unit,
    onExportBackup: () -> Unit,
    onCheckUpdates: () -> Unit,
    onClearDemoData: () -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = LocalGlassPalette.current
    var showClientIdDialog by remember { mutableStateOf(false) }
    var webClientIdInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("sync_center_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "topbar") {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                    }
                    Text("Sync, Vault & Glass", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                }
                Text(
                    "v${BuildConfig.VERSION_NAME}",
                    style = TabularMonoStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                    color = palette.accentTertiary
                )
            }
        }

        // Pending Approval Queue (Mandatory Safety Gates)
        if (pendingApprovals.isNotEmpty()) {
            item(key = "approvals_header") {
                Text(
                    "PENDING APPROVAL QUEUE (${pendingApprovals.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = SemanticColors.Warning
                )
            }
            items(pendingApprovals, key = { it.id }) { item ->
                HeroLiquidGlassCard(cornerRadius = 18.dp, accentTint = SemanticColors.Warning) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                        Text(item.summary, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        if (item.diffPreview.isNotEmpty()) {
                            item.diffPreview.forEach { d ->
                                SmokedGlassRowCard(cornerRadius = 10.dp) {
                                    Column(Modifier.fillMaxWidth().padding(8.dp)) {
                                        Text(d.fieldName, style = MaterialTheme.typography.labelSmall, color = palette.accentTertiary)
                                        Text("GlassEdge: ${d.localValue}", style = MaterialTheme.typography.bodySmall, color = SemanticColors.Win)
                                        Text("Obsidian: ${d.obsidianValue}", style = MaterialTheme.typography.bodySmall, color = SemanticColors.ConfColor)
                                    }
                                }
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            when (item.gateType) {
                                ApprovalGateType.EMPTY_OBSIDIAN_INIT -> {
                                    LiquidChip("Approve & Write", true, { onResolveApproval(item, "APPROVE") }, accentColor = SemanticColors.Win)
                                    LiquidChip("Read-Only", false, { onResolveApproval(item, "READ_ONLY") })
                                    LiquidChip("Cancel", false, { onResolveApproval(item, "CANCEL") })
                                }
                                ApprovalGateType.THREE_WAY_CONFLICT -> {
                                    LiquidChip("Keep GlassEdge", true, { onResolveApproval(item, "KEEP_LOCAL") }, accentColor = SemanticColors.Win)
                                    LiquidChip("Keep Obsidian", false, { onResolveApproval(item, "KEEP_OBSIDIAN") })
                                    LiquidChip("Save Copy", false, { onResolveApproval(item, "SAVE_COPY") })
                                }
                                ApprovalGateType.BLANK_OR_CORRUPTED_FILE, ApprovalGateType.MISSING_REMOTE_FILE -> {
                                    LiquidChip("Restore to Obsidian", true, { onResolveApproval(item, "RESTORE") }, accentColor = SemanticColors.Win)
                                    LiquidChip("Move to Trash", false, { onResolveApproval(item, "DELETE") }, accentColor = SemanticColors.Loss)
                                }
                                ApprovalGateType.SYNC_CONFLICT_FILE -> {
                                    LiquidChip("Dismiss", false, { onResolveApproval(item, "DISMISS") })
                                    LiquidChip("Trash File", false, { onResolveApproval(item, "DELETE") }, accentColor = SemanticColors.Loss)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Google Drive Cloud Sync
        item(key = "drive") {
            HeroLiquidGlassCard(cornerRadius = 20.dp) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPulseDot(if (syncStatus.driveConnected) SemanticColors.Win else palette.textMuted, 5.dp)
                            Text("Google Drive Sync (drive.file)", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                        }
                        if (prefs.googleAccountEmail != null) {
                            TextButton(onClick = onSignOutGoogle) { Text("Sign Out", color = SemanticColors.Loss) }
                        }
                    }
                    Text(
                        prefs.googleAccountEmail?.let { "Connected: $it • Folder: GlassEdge/" }
                            ?: "Not signed in. Works 100% offline; connect Google Drive for cloud sync.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    syncStatus.driveLastError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = SemanticColors.Warning)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (prefs.googleAccountEmail == null) {
                            LiquidChip("Sign in with Google", true, { showClientIdDialog = true }, leadingIcon = Icons.Rounded.CloudQueue)
                        }
                        LiquidChip("Sync Now", prefs.googleAccountEmail != null, onSyncNow, leadingIcon = Icons.Rounded.Sync)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Auto-sync after edits", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                        Switch(checked = prefs.autoSyncEnabled, onCheckedChange = onToggleAutoSync)
                    }
                }
            }
        }

        // Obsidian SAF Vault Bridge
        item(key = "obsidian") {
            HeroLiquidGlassCard(cornerRadius = 20.dp) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPulseDot(if (syncStatus.obsidianConnected) SemanticColors.Win else palette.textMuted, 5.dp)
                            Text("Obsidian Vault Bridge (SAF)", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                        }
                        if (prefs.obsidianTreeUri != null) {
                            TextButton(onClick = onUnlinkObsidian) { Text("Unlink", color = SemanticColors.Loss) }
                        }
                    }
                    Text(
                        prefs.obsidianFolderName?.let { "Linked: $it (02 - Trading/ + 99 - System/Attachments/)" }
                            ?: "Optional bidirectional vault bridge compatible with Syncthing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    LiquidChip(
                        label = if (prefs.obsidianTreeUri == null) "Connect Obsidian Folder" else "Change Vault Folder",
                        selected = true,
                        onClick = onPickObsidianVault,
                        leadingIcon = Icons.Rounded.FolderOpen
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Read-Only Vault Mode", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                        Switch(checked = prefs.obsidianReadOnly, onCheckedChange = onToggleObsidianReadOnly)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Export Markdown Reports (PC script untouched when OFF)", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, modifier = Modifier.weight(1f))
                        Switch(checked = prefs.exportMarkdownReports, onCheckedChange = onToggleExportReports)
                    }
                }
            }
        }

        // Theme & Liquid Glass Engine Settings
        item(key = "glass_settings") {
            HeroLiquidGlassCard(cornerRadius = 20.dp) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("LIQUID GLASS THEME", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassThemeId.entries.forEach { t ->
                            LiquidChip(t.displayName, prefs.themeId == t, { onSelectTheme(t) })
                        }
                    }
                    Text("MOTION MODE", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MotionMode.entries.forEach { m ->
                            LiquidChip(m.displayName, prefs.motionMode == m, { onSelectMotionMode(m) })
                        }
                    }
                    GlassSliderRow("Glass Blur Density", prefs.blurIntensity, 0.2f..1f, onBlurChange)
                    GlassSliderRow("Specular Rim Sheen", prefs.specularIntensity, 0f..1f, onSpecularChange)
                    GlassSliderRow("Ambient Orb Speed", prefs.orbSpeed, 0.2f..1.4f, onOrbSpeedChange)
                }
            }
        }

        // Updates, Backup & Utilities
        item(key = "updates_backup") {
            HeroLiquidGlassCard(cornerRadius = 20.dp) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("UPDATES & BACKUP", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiquidChip(
                            label = "Check for Updates",
                            selected = true,
                            onClick = onCheckUpdates,
                            leadingIcon = Icons.Rounded.SystemUpdate,
                            modifier = Modifier.weight(1f).testTag("check_updates_button")
                        )
                        LiquidChip(
                            label = "Export ZIP",
                            selected = false,
                            onClick = onExportBackup,
                            leadingIcon = Icons.Rounded.Archive,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    TextButton(onClick = onClearDemoData) {
                        Text("Clear Demo Trades (if loaded)", color = SemanticColors.Warning)
                    }
                    Text(
                        "GlassEdge v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • SudoIMATO/GlassEdge",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
            }
        }
    }

    if (showClientIdDialog) {
        AlertDialog(
            onDismissRequest = { showClientIdDialog = false },
            containerColor = palette.glassElevated,
            title = { Text("Google OAuth Client ID", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Paste your Web OAuth 2.0 Client ID from Google Cloud Console (with Drive API enabled & SHA-1 configured).",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    OutlinedTextField(
                        value = webClientIdInput,
                        onValueChange = { webClientIdInput = it },
                        placeholder = { Text("xxxx.apps.googleusercontent.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showClientIdDialog = false
                    onSignInGoogle(webClientIdInput.trim())
                }) { Text("Continue", color = palette.accentTertiary) }
            },
            dismissButton = {
                TextButton(onClick = { showClientIdDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun GlassSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    val palette = LocalGlassPalette.current
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            Text("${(value * 100).toInt()}%", style = TabularMonoStyle.copy(fontSize = 11.sp), color = palette.accentTertiary)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}
