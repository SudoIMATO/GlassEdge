package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.ui.components.GlassEdgeLogo
import com.example.ui.glass.HeroLiquidGlassCard
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.SemanticColors

@Composable
fun OnboardingScreen(
    onConnectObsidian: () -> Unit,
    onSignInGoogle: () -> Unit,
    onStartDemo: () -> Unit,
    onStartEmpty: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 32.dp)
            .testTag("onboarding_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(Modifier.height(12.dp))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GlassEdgeLogo(size = 112.dp)
            Text(
                text = "GlassEdge",
                style = MaterialTheme.typography.displayLarge,
                color = palette.textPrimary
            )
            Text(
                text = "Liquid-glass trading journal with Confluence Lab, Google Drive sync, and safe Obsidian Vault integration.",
                style = MaterialTheme.typography.bodyLarge,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HeroLiquidGlassCard(
                cornerRadius = 18.dp,
                accentTint = palette.accentPrimary,
                onClick = onConnectObsidian
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = palette.accentTertiary, modifier = Modifier.size(28.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Connect Obsidian Vault", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text("Import 02 - Trading/ & attachments via SAF", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = palette.textSecondary)
                }
            }

            HeroLiquidGlassCard(
                cornerRadius = 18.dp,
                accentTint = SemanticColors.ConfColor,
                onClick = onSignInGoogle
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(Icons.Rounded.CloudSync, contentDescription = null, tint = SemanticColors.ConfColor, modifier = Modifier.size(28.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Sign in with Google", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text("Direct cloud backup for trades, strategies & reviews", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = palette.textSecondary)
                }
            }

            Button(
                onClick = onStartDemo,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accentPrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("start_demo_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Try Demo (15 Sample Trades)", fontWeight = FontWeight.Bold)
            }

            TextButton(
                onClick = onStartEmpty,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("start_empty_button")
            ) {
                Text("Start Fresh (Empty Journal)", color = palette.textSecondary, fontSize = 14.sp)
            }

            Text(
                text = "v${BuildConfig.VERSION_NAME} • Offline-First • Zero Data Loss",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
