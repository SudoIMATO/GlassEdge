package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.model.TradeRecord
import com.example.core.model.TradesViewMode
import com.example.ui.GlassEdgeViewModel
import com.example.ui.components.GitHubUpdateDialog
import com.example.ui.glass.AmbientLiquidBackground
import com.example.ui.glass.FloatingGlassCapsule
import com.example.ui.glass.ProvideLiquidClock
import com.example.ui.screens.*
import com.example.ui.theme.GlassEdgeTheme
import com.example.ui.theme.LocalGlassPalette
import kotlinx.coroutines.flow.collectLatest

private enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    TRADES("Trades", Icons.Rounded.CandlestickChart),
    ANALYTICS("Analytics", Icons.Rounded.Insights),
    PLAYBOOK("Playbook", Icons.Rounded.MenuBook)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as GlassEdgeApplication
        val factory = GlassEdgeViewModel.Factory(app.container.repository, app.container.updateChecker)

        setContent {
            val vm: GlassEdgeViewModel = viewModel(factory = factory)
            val prefs by vm.preferences.collectAsStateWithLifecycle()

            GlassEdgeTheme(themeId = prefs.themeId) {
                ProvideLiquidClock(
                    motionMode = prefs.motionMode,
                    blurIntensity = prefs.blurIntensity,
                    specularIntensity = prefs.specularIntensity,
                    orbSpeed = prefs.orbSpeed
                ) {
                    GlassEdgeRoot(vm = vm)
                }
            }
        }
    }
}

@Composable
private fun GlassEdgeRoot(vm: GlassEdgeViewModel) {
    val context = LocalContext.current
    val activity = context as? Activity
    val palette = LocalGlassPalette.current
    val prefs by vm.preferences.collectAsStateWithLifecycle()
    val trades by vm.trades.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val reviews by vm.reviews.collectAsStateWithLifecycle()
    val docs by vm.strategyDocs.collectAsStateWithLifecycle()
    val approvals by vm.pendingApprovals.collectAsStateWithLifecycle()
    val syncStatus by vm.syncStatus.collectAsStateWithLifecycle()
    val analytics by vm.analytics.collectAsStateWithLifecycle()
    val calendarMonth by vm.calendarMonth.collectAsStateWithLifecycle()
    val calendarWeeks by vm.calendarWeeks.collectAsStateWithLifecycle()
    val filterState by vm.filterState.collectAsStateWithLifecycle()
    val updateState by vm.updateState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        vm.snackbarMessage.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    // SAF Obsidian Vault Folder Picker
    val vaultPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            vm.onObsidianFolderPicked(context, uri)
        }
    }

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var analyticsInitialTab by remember { mutableStateOf(AnalyticsTab.CURVES) }
    var detailTradeId by remember { mutableStateOf<String?>(null) }
    var showSyncCenter by remember { mutableStateOf(false) }
    var quickLogVisible by remember { mutableStateOf(false) }
    var editingTrade by remember { mutableStateOf<TradeRecord?>(null) }

    AmbientLiquidBackground(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (!prefs.onboardingCompleted) {
                    OnboardingScreen(
                        onConnectObsidian = { vaultPicker.launch(null) },
                        onSignInGoogle = {
                            vm.startFreshEmpty()
                            showSyncCenter = true
                        },
                        onStartDemo = { vm.startFreshDemo() },
                        onStartEmpty = { vm.startFreshEmpty() }
                    )
                } else {
                    when {
                        showSyncCenter -> {
                            SyncCenterScreen(
                                prefs = prefs,
                                syncStatus = syncStatus,
                                pendingApprovals = approvals,
                                onBack = { showSyncCenter = false },
                                onPickObsidianVault = { vaultPicker.launch(null) },
                                onUnlinkObsidian = { vm.unlinkObsidianVault() },
                                onToggleObsidianReadOnly = { vm.setObsidianReadOnly(it) },
                                onSignInGoogle = { clientId ->
                                    if (activity != null) vm.signInWithGoogle(activity, clientId)
                                },
                                onSignOutGoogle = { vm.signOutGoogle(context) },
                                onSyncNow = { vm.triggerSyncNow() },
                                onToggleAutoSync = { vm.setAutoSync(it) },
                                onToggleExportReports = { vm.setExportReports(it) },
                                onResolveApproval = { item, res -> vm.resolveApproval(item, res) },
                                onSelectTheme = { vm.setTheme(it) },
                                onSelectMotionMode = { vm.setMotionMode(it) },
                                onBlurChange = { vm.setBlurIntensity(it) },
                                onSpecularChange = { vm.setSpecularIntensity(it) },
                                onOrbSpeedChange = { vm.setOrbSpeed(it) },
                                onExportBackup = { vm.exportAndShareBackup(context) },
                                onCheckUpdates = { vm.checkForUpdatesManual() },
                                onClearDemoData = { vm.clearDemoData() }
                            )
                        }
                        detailTradeId != null -> {
                            val t = trades.find { it.id == detailTradeId }
                            if (t != null) {
                                TradeDetailScreen(
                                    trade = t,
                                    settings = settings,
                                    chartFileProvider = vm::chartFile,
                                    onBack = { detailTradeId = null },
                                    onEdit = {
                                        editingTrade = it
                                        quickLogVisible = true
                                    },
                                    onDuplicate = {
                                        vm.duplicateTrade(it) { copy -> detailTradeId = copy.id }
                                    },
                                    onDelete = { toDel, trash ->
                                        vm.deleteTrade(toDel, trash)
                                        detailTradeId = null
                                    },
                                    onSaveNotes = { vm.saveTrade(it, syncNow = true) }
                                )
                            } else {
                                detailTradeId = null
                            }
                        }
                        else -> {
                            Crossfade(
                                targetState = currentTab,
                                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                                label = "tabCrossfade"
                            ) { tab ->
                                when (tab) {
                                    MainTab.HOME -> HomeScreen(
                                        settings = settings,
                                        analytics = analytics,
                                        recentTrades = trades,
                                        calendarMonth = calendarMonth,
                                        calendarWeeks = calendarWeeks,
                                        syncStatus = syncStatus,
                                        onShiftMonth = vm::shiftCalendarMonth,
                                        onSyncNow = vm::triggerSyncNow,
                                        onOpenSyncCenter = { showSyncCenter = true },
                                        onOpenConfluenceLab = {
                                            analyticsInitialTab = AnalyticsTab.CONFLUENCE_LAB
                                            currentTab = MainTab.ANALYTICS
                                        },
                                        onOpenTradeDetail = { detailTradeId = it },
                                        onOpenNeedsReview = {
                                            vm.updateFilter { it.copy(viewMode = TradesViewMode.NEEDS_REVIEW) }
                                            currentTab = MainTab.TRADES
                                        },
                                        onQuickLog = {
                                            editingTrade = null
                                            quickLogVisible = true
                                        }
                                    )
                                    MainTab.TRADES -> TradesScreen(
                                        trades = trades,
                                        settings = settings,
                                        filterState = filterState,
                                        chartFileProvider = vm::chartFile,
                                        onUpdateFilter = vm::updateFilter,
                                        onResetFilters = vm::resetFilters,
                                        onOpenDetail = { detailTradeId = it },
                                        onQuickLog = {
                                            editingTrade = null
                                            quickLogVisible = true
                                        }
                                    )
                                    MainTab.ANALYTICS -> AnalyticsScreen(
                                        analytics = analytics,
                                        settings = settings,
                                        aliasNormalization = prefs.aliasNormalizationEnabled,
                                        initialTab = analyticsInitialTab,
                                        onToggleAliasNorm = vm::setAliasNormalization,
                                        onOpenTradeDetail = { detailTradeId = it }
                                    )
                                    MainTab.PLAYBOOK -> PlaybookScreen(
                                        settings = settings,
                                        trades = trades,
                                        reviews = reviews,
                                        strategyDocs = docs,
                                        checkedRuleIndices = prefs.checkedRuleIndices,
                                        onToggleChecklist = vm::toggleChecklist,
                                        onResetChecklist = vm::resetChecklist,
                                        onSaveSettings = vm::saveSettings,
                                        onSaveReview = vm::saveWeeklyReview,
                                        onSaveDoc = vm::saveStrategyDoc,
                                        onOpenSyncCenter = { showSyncCenter = true }
                                    )
                                }
                            }
                        }
                    }

                    // Floating Liquid Glass 5-Tab Bottom Navigation Capsule
                    if (!showSyncCenter && detailTradeId == null) {
                        FloatingGlassBottomBar(
                            currentTab = currentTab,
                            onSelectTab = {
                                if (it == MainTab.ANALYTICS) analyticsInitialTab = AnalyticsTab.CURVES
                                currentTab = it
                            },
                            onQuickLog = {
                                editingTrade = null
                                quickLogVisible = true
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }

    if (quickLogVisible) {
        QuickLogSheet(
            initialTrade = editingTrade,
            settings = settings,
            onDismiss = {
                quickLogVisible = false
                editingTrade = null
            },
            onSave = { trade, syncNow ->
                vm.saveTrade(trade, syncNow)
                quickLogVisible = false
                editingTrade = null
            },
            onImportChart = { uri, slot, id -> vm.importChartUri(uri, slot, id) }
        )
    }

    GitHubUpdateDialog(
        state = updateState,
        onDismiss = vm::dismissUpdateDialog,
        onOpenInBrowser = { rel -> vm.openUpdateInBrowser(context, rel) }
    )
}

@Composable
private fun FloatingGlassBottomBar(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    onQuickLog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val haptics = LocalHapticFeedback.current

    FloatingGlassCapsule(
        cornerRadius = 30.dp,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .height(66.dp)
            .testTag("floating_bottom_nav")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            NavCapsuleItem(MainTab.HOME, currentTab == MainTab.HOME, { onSelectTab(MainTab.HOME) }, Modifier.weight(1f))
            NavCapsuleItem(MainTab.TRADES, currentTab == MainTab.TRADES, { onSelectTab(MainTab.TRADES) }, Modifier.weight(1f))

            // Central Morphing "+ Log" Liquid Pill
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(palette.accentPrimary)
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onQuickLog()
                    }
                    .testTag("fab_quick_log"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Quick Log Trade",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }

            NavCapsuleItem(MainTab.ANALYTICS, currentTab == MainTab.ANALYTICS, { onSelectTab(MainTab.ANALYTICS) }, Modifier.weight(1f))
            NavCapsuleItem(MainTab.PLAYBOOK, currentTab == MainTab.PLAYBOOK, { onSelectTab(MainTab.PLAYBOOK) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun NavCapsuleItem(
    tab: MainTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalGlassPalette.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val tint = if (selected) palette.accentTertiary else palette.textSecondary

    Column(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) palette.accentPrimary.copy(alpha = 0.22f) else Color.Transparent)
            .clickable(interactionSource = interactionSource, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag("nav_${tab.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(imageVector = tab.icon, contentDescription = tab.label, tint = tint, modifier = Modifier.size(21.dp))
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = tint,
            maxLines = 1
        )
    }
}
