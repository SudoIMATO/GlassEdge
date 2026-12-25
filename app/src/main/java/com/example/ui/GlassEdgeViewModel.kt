package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.math.AnalyticsEngine
import com.example.core.model.*
import com.example.data.GlassEdgeRepository
import com.example.data.cloud.FirebaseAuthHelper
import com.example.data.updater.GitHubUpdateChecker
import com.example.data.updater.ReleaseInfo
import com.example.data.updater.UpdateUiState
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.YearMonth

data class TradesFilterState(
    val viewMode: TradesViewMode = TradesViewMode.ALL,
    val searchQuery: String = "",
    val directionFilter: TradeDirection? = null,
    val gradeFilter: ExecutionGrade? = null,
    val resultFilter: TradeResult? = null,
    val sessionFilter: String? = null,
    val sortDescending: Boolean = true
)

class GlassEdgeViewModel(
    private val repository: GlassEdgeRepository,
    val updateChecker: GitHubUpdateChecker,
    private val firebaseAuth: FirebaseAuthHelper? = null
) : ViewModel() {

    val firebaseUser: StateFlow<FirebaseUser?> = (firebaseAuth?.authStateFlow ?: flowOf(null))
        .stateIn(viewModelScope, SharingStarted.Eagerly, firebaseAuth?.currentUser)

    private val _isSigningIn = MutableStateFlow(false)
    val isSigningIn: StateFlow<Boolean> = _isSigningIn.asStateFlow()

    val preferences: StateFlow<AppPreferences> = repository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppPreferences())

    val trades: StateFlow<List<TradeRecord>> = repository.tradesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<TradingSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TradingSettings())

    val reviews: StateFlow<List<WeeklyReview>> = repository.reviewsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val strategyDocs: StateFlow<List<StrategyDoc>> = repository.strategyDocsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingApprovals: StateFlow<List<ApprovalQueueItem>> = repository.pendingApprovalsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val syncStatus: StateFlow<SyncStatusState> = combine(
        repository.syncStatusFlow,
        preferences,
        pendingApprovals,
        firebaseUser
    ) { status, prefs, queue, user ->
        status.copy(
            driveConnected = user != null || !prefs.googleAccountEmail.isNullOrBlank(),
            obsidianConnected = !prefs.obsidianTreeUri.isNullOrBlank(),
            obsidianReadOnly = prefs.obsidianReadOnly,
            pendingApprovalCount = queue.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SyncStatusState())

    val updateState: StateFlow<UpdateUiState> = updateChecker.state

    // Off-main-thread analytics & Confluence Lab snapshot
    val analytics: StateFlow<AnalyticsSnapshot> = combine(
        trades,
        settings,
        preferences.map { it.aliasNormalizationEnabled }.distinctUntilChanged()
    ) { list, cfg, aliasNorm ->
        Triple(list, cfg, aliasNorm)
    }.mapLatest { (list, cfg, aliasNorm) ->
        withContext(Dispatchers.Default) {
            AnalyticsEngine.computeFullSnapshot(list, cfg, aliasNorm)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsSnapshot())

    private val _calendarMonth = MutableStateFlow(YearMonth.now())
    val calendarMonth: StateFlow<YearMonth> = _calendarMonth.asStateFlow()

    val calendarWeeks: StateFlow<List<CalendarWeekRow>> = combine(
        _calendarMonth,
        trades,
        settings
    ) { ym, list, cfg ->
        withContext(Dispatchers.Default) {
            AnalyticsEngine.buildCalendarWeeks(ym, list, cfg)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _filterState = MutableStateFlow(TradesFilterState())
    val filterState: StateFlow<TradesFilterState> = _filterState.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultDocsSeeded()
            // Auto-check GitHub Releases silently on launch
            updateChecker.checkForUpdates(silentIfUpToDate = true)
        }
    }

    fun chartFile(fileName: String): File = repository.chartStorage.getChartFile(fileName)

    // Onboarding actions
    fun startFreshEmpty() {
        viewModelScope.launch {
            repository.ensureDefaultDocsSeeded()
            repository.completeOnboarding()
        }
    }

    fun startFreshDemo() {
        viewModelScope.launch {
            repository.seedDemoData()
            _snackbarMessage.tryEmit("Loaded 15 clearly-tagged demo trades")
        }
    }

    fun clearDemoData() {
        viewModelScope.launch {
            repository.clearDemoData()
            _snackbarMessage.tryEmit("Cleared demo records")
        }
    }

    // Calendar navigation
    fun shiftCalendarMonth(delta: Long) {
        _calendarMonth.value = _calendarMonth.value.plusMonths(delta)
    }

    // Filters
    fun updateFilter(transform: (TradesFilterState) -> TradesFilterState) {
        _filterState.update(transform)
    }

    fun resetFilters() {
        _filterState.value = TradesFilterState()
    }

    // Trade CRUD
    fun saveTrade(trade: TradeRecord, syncNow: Boolean = true) {
        viewModelScope.launch {
            repository.saveTrade(trade, syncImmediately = syncNow)
            _snackbarMessage.tryEmit(if (trade.isDraft) "Saved draft (Needs Review)" else "Trade saved")
        }
    }

    fun deleteTrade(trade: TradeRecord, moveObsidianToTrash: Boolean = true) {
        viewModelScope.launch {
            repository.deleteTrade(trade, moveObsidianToTrash)
            _snackbarMessage.tryEmit("Trade removed safely")
        }
    }

    fun duplicateTrade(trade: TradeRecord, onCreated: (TradeRecord) -> Unit = {}) {
        viewModelScope.launch {
            val copy = repository.duplicateTrade(trade)
            _snackbarMessage.tryEmit("Trade duplicated")
            onCreated(copy)
        }
    }

    suspend fun importChartUri(uri: Uri, slot: String, tradeId: String): String? =
        repository.importChartFromUri(uri, slot, tradeId)

    // Settings, Reviews, Docs
    fun saveSettings(newSettings: TradingSettings) {
        viewModelScope.launch {
            repository.saveSettings(newSettings)
            _snackbarMessage.tryEmit("Settings updated — analytics recomputed")
        }
    }

    fun saveWeeklyReview(review: WeeklyReview) {
        viewModelScope.launch {
            repository.saveWeeklyReview(review)
            _snackbarMessage.tryEmit("Weekly review saved")
        }
    }

    fun saveStrategyDoc(doc: StrategyDoc) {
        viewModelScope.launch {
            repository.saveStrategyDoc(doc)
            _snackbarMessage.tryEmit("${doc.title} saved")
        }
    }

    // Theme & Glass Settings
    fun setTheme(id: GlassThemeId) = viewModelScope.launch { repository.setTheme(id) }
    fun setMotionMode(m: MotionMode) = viewModelScope.launch { repository.setMotionMode(m) }
    fun setBlurIntensity(v: Float) = viewModelScope.launch { repository.setBlurIntensity(v) }
    fun setSpecularIntensity(v: Float) = viewModelScope.launch { repository.setSpecularIntensity(v) }
    fun setOrbSpeed(v: Float) = viewModelScope.launch { repository.setOrbSpeed(v) }
    fun setAliasNormalization(on: Boolean) = viewModelScope.launch { repository.setAliasNormalization(on) }
    fun setAutoSync(on: Boolean) = viewModelScope.launch { repository.setAutoSync(on) }
    fun setExportReports(on: Boolean) = viewModelScope.launch { repository.setExportMarkdownReports(on) }
    fun setObsidianReadOnly(ro: Boolean) = viewModelScope.launch { repository.setObsidianReadOnly(ro) }
    fun toggleChecklist(i: Int) = viewModelScope.launch { repository.toggleChecklistIndex(i) }
    fun resetChecklist() = viewModelScope.launch { repository.resetChecklist() }

    // Sync & Obsidian Vault
    fun triggerSyncNow() {
        viewModelScope.launch {
            val messages = mutableListOf<String>()
            if (firebaseUser.value != null) {
                repository.syncWithFirebaseCloud()
                    .onSuccess { messages += it }
                    .onFailure { messages += "Cloud: ${it.localizedMessage ?: "error"}" }
            }
            val localMsg = repository.syncEngine.syncAll(manual = true)
            if (messages.isEmpty() || localMsg.isNotBlank()) messages += localMsg
            _snackbarMessage.tryEmit(messages.joinToString(" • "))
        }
    }

    fun onObsidianFolderPicked(context: Context, uri: Uri) {
        runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, flags)
        }
        val name = uri.lastPathSegment?.substringAfterLast(":")?.substringAfterLast("/") ?: "Obsidian Vault"
        viewModelScope.launch {
            repository.setObsidianVault(uri.toString(), name, readOnly = false)
            repository.completeOnboarding()
            val msg = repository.syncEngine.syncWithObsidian(uri.toString(), readOnly = false)
            _snackbarMessage.tryEmit("Vault linked • $msg")
        }
    }

    fun unlinkObsidianVault() {
        viewModelScope.launch {
            repository.setObsidianVault(null, null, false)
            _snackbarMessage.tryEmit("Obsidian vault unlinked (local data kept)")
        }
    }

    fun resolveApproval(item: ApprovalQueueItem, resolution: String) {
        viewModelScope.launch {
            val msg = repository.syncEngine.resolveConflict(item, resolution)
            _snackbarMessage.tryEmit(msg)
        }
    }

    // Direct Google Sign-In via Firebase Auth + Credential Manager
    fun attemptAutoSignIn(context: Context) {
        val helper = firebaseAuth ?: return
        viewModelScope.launch {
            helper.attemptAutoSignIn(context).onSuccess { user ->
                if (user != null) {
                    repository.setGoogleAccount(user.email, user.displayName)
                    repository.firestoreRepo?.upsertUserProfile(user)
                }
            }
        }
    }

    fun signInWithGoogle(context: Context) {
        val helper = firebaseAuth
        if (helper == null) {
            _snackbarMessage.tryEmit("Google Sign-In is unavailable in this build.")
            return
        }
        viewModelScope.launch {
            _isSigningIn.value = true
            try {
                helper.onGoogleSignInClicked(context).onSuccess { user ->
                    repository.setGoogleAccount(user.email, user.displayName)
                    repository.firestoreRepo?.upsertUserProfile(user)
                    repository.completeOnboarding()
                    val syncMsg = repository.syncWithFirebaseCloud()
                        .getOrElse { "Profile connected" }
                    _snackbarMessage.tryEmit("Signed in as ${user.email ?: user.displayName ?: "Google User"} • $syncMsg")
                }.onFailure { err ->
                    if (err !is androidx.credentials.exceptions.GetCredentialCancellationException) {
                        _snackbarMessage.tryEmit(err.localizedMessage ?: "Google Sign-In failed")
                    }
                }
            } finally {
                _isSigningIn.value = false
            }
        }
    }

    fun signOutGoogle(context: Context) {
        viewModelScope.launch {
            firebaseAuth?.signOut()
            val app = context.applicationContext as? com.example.GlassEdgeApplication
            app?.container?.authManager?.signOut()
            repository.setGoogleAccount(null, null)
            _snackbarMessage.tryEmit("Signed out of Google")
        }
    }

    // Export ZIP backup via FileProvider
    fun exportAndShareBackup(context: Context) {
        viewModelScope.launch {
            runCatching {
                val zip = repository.exportZipBackup()
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", zip)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/zip"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Share GlassEdge Backup"))
            }.onFailure {
                _snackbarMessage.tryEmit("Backup failed: ${it.localizedMessage}")
            }
        }
    }

    // GitHub Release Update Checker
    fun checkForUpdatesManual() {
        viewModelScope.launch {
            updateChecker.checkForUpdates(silentIfUpToDate = false)
        }
    }

    fun dismissUpdateDialog() = updateChecker.dismiss()
    fun openUpdateInBrowser(context: Context, release: ReleaseInfo) = updateChecker.openReleaseInBrowser(context, release)

    class Factory(
        private val repository: GlassEdgeRepository,
        private val updateChecker: GitHubUpdateChecker,
        private val firebaseAuth: FirebaseAuthHelper? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GlassEdgeViewModel(repository, updateChecker, firebaseAuth) as T
        }
    }
}
