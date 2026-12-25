package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.updater.ReleaseInfo
import com.example.data.updater.UpdateUiState
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.SemanticColors
import com.example.ui.theme.TabularMonoStyle

@Composable
fun GitHubUpdateDialog(
    state: UpdateUiState,
    onDismiss: () -> Unit,
    onOpenInBrowser: (ReleaseInfo) -> Unit
) {
    val palette = LocalGlassPalette.current
    when (state) {
        is UpdateUiState.UpdateAvailable -> {
            val r = state.release
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = androidx.compose.ui.graphics.Color(0xEE0D1015),
                icon = {
                    Icon(Icons.Rounded.NewReleases, contentDescription = null, tint = SemanticColors.Win)
                },
                title = {
                    Text("Update Available (${r.tagName})", color = palette.textPrimary)
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "v${state.currentVersion} → v${r.versionClean}",
                            style = TabularMonoStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                            color = SemanticColors.Win
                        )
                        if (r.apkAssetName != null) {
                            val sizeMb = r.apkSizeBytes / (1024f * 1024f)
                            Text(
                                "Asset: ${r.apkAssetName}" + if (sizeMb > 0.1f) String.format(" (%.1f MB)", sizeMb) else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accentTertiary
                            )
                        }
                        Text(
                            r.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Text(
                            "Opens GitHub Releases in your browser so you stay Play Creator Program compliant.",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = palette.textMuted
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { onOpenInBrowser(r) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentPrimary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (r.apkDownloadUrl != null) "Download APK" else "Open Release")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text("Later", color = palette.textSecondary)
                    }
                }
            )
        }
        is UpdateUiState.UpToDate -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = androidx.compose.ui.graphics.Color(0xEE0D1015),
                title = { Text("You're Up to Date", color = palette.textPrimary) },
                text = { Text("GlassEdge v${state.currentVersion} is the latest release.", color = palette.textSecondary) },
                confirmButton = {
                    TextButton(onClick = onDismiss) { Text("OK", color = palette.accentTertiary) }
                }
            )
        }
        is UpdateUiState.Error -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = androidx.compose.ui.graphics.Color(0xEE0D1015),
                title = { Text("Update Check Failed", color = palette.textPrimary) },
                text = { Text(state.message, color = palette.textSecondary) },
                confirmButton = {
                    TextButton(onClick = onDismiss) { Text("Close", color = palette.accentTertiary) }
                }
            )
        }
        else -> Unit
    }
}
