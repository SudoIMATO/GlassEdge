package com.example.data

import android.net.Uri
import com.example.core.math.DemoDataGenerator
import com.example.core.model.*
import com.example.data.cloud.FirestoreJournalRepository
import com.example.data.local.*
import com.example.data.obsidian.ObsidianVaultManager
import com.example.data.sync.SyncEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.File

class GlassEdgeRepository(
    private val db: GlassEdgeDatabase,
    private val prefsRepo: PreferencesRepository,
    val chartStorage: ChartStorageManager,
    private val obsidianManager: ObsidianVaultManager,
    val syncEngine: SyncEngine,
    val firestoreRepo: FirestoreJournalRepository? = null
) {
    val tradesFlow: Flow<List<TradeRecord>> = db.tradeDao().observeActiveTrades()
        .map { list -> list.map { it.toModel() } }

    val settingsFlow: Flow<TradingSettings> = db.settingsDao().observeSettings()
        .map { it?.toModel() ?: TradingSettings() }

    val reviewsFlow: Flow<List<WeeklyReview>> = db.weeklyReviewDao().observeReviews()
        .map { list -> list.map { it.toModel() } }

    val strategyDocsFlow: Flow<List<StrategyDoc>> = db.strategyDocDao().observeDocs()
        .map { list -> list.map { it.toModel() } }

    val pendingApprovalsFlow: Flow<List<ApprovalQueueItem>> = db.approvalQueueDao().observePending()
        .map { list -> list.map { it.toModel() } }

    val preferencesFlow: Flow<AppPreferences> = prefsRepo.preferencesFlow

    val syncStatusFlow: Flow<SyncStatusState> = syncEngine.status

    fun observeTradeById(id: String): Flow<TradeRecord?> =
        db.tradeDao().observeTradeById(id).map { it?.toModel() }

    suspend fun ensureDefaultDocsSeeded() {
        if (db.settingsDao().getSettings() == null) {
            db.settingsDao().upsertSettings(TradingSettings().toEntity())
        }
        if (db.strategyDocDao().getDoc("rules") == null) {
            db.strategyDocDao().upsertDoc(DemoDataGenerator.defaultStrategyRules().toEntity())
        }
        if (db.strategyDocDao().getDoc("setups") == null) {
            db.strategyDocDao().upsertDoc(DemoDataGenerator.defaultTradeSetups().toEntity())
        }
    }

    suspend fun seedDemoData() {
        ensureDefaultDocsSeeded()
        db.tradeDao().upsertTrades(DemoDataGenerator.generateDemoTrades().map { it.toEntity() })
        DemoDataGenerator.generateDemoReviews().forEach {
            db.weeklyReviewDao().upsertReview(it.toEntity())
        }
        prefsRepo.setOnboardingCompleted(true)
    }

    suspend fun clearDemoData() {
        db.tradeDao().clearDemoTrades()
        db.weeklyReviewDao().clearDemoReviews()
    }

    suspend fun saveTrade(trade: TradeRecord, syncImmediately: Boolean = false) {
        val now = System.currentTimeMillis()
        val updated = trade.copy(updatedAtMs = now)
        db.tradeDao().upsertTrade(updated.toEntity())
        if (!updated.isDemo && Firebase.auth.currentUser != null) {
            firestoreRepo?.upsertTrade(updated)
        }
        if (syncImmediately) {
            val prefs = prefsRepo.preferencesFlow.first()
            if (prefs.autoSyncEnabled) {
                syncEngine.syncAll(manual = false)
            }
        }
    }

    suspend fun deleteTrade(trade: TradeRecord, moveObsidianToTrash: Boolean = true) {
        val now = System.currentTimeMillis()
        db.tradeDao().softDeleteTrade(trade.id, now)
        if (!trade.isDemo && Firebase.auth.currentUser != null) {
            firestoreRepo?.upsertTrade(trade.copy(isDeleted = true, updatedAtMs = now))
        }
        if (moveObsidianToTrash && trade.obsidianRelativePath != null) {
            val prefs = prefsRepo.preferencesFlow.first()
            val uri = prefs.obsidianTreeUri
            if (!uri.isNullOrBlank() && !prefs.obsidianReadOnly) {
                obsidianManager.moveToTrash(uri, trade.obsidianRelativePath)
            }
        }
    }

    suspend fun duplicateTrade(trade: TradeRecord): TradeRecord {
        val copy = trade.copy(
            id = java.util.UUID.randomUUID().toString(),
            obsidianRelativePath = null,
            obsidianFileName = null,
            lastSyncedHash = null,
            lastSyncedModifiedMs = 0L,
            updatedAtMs = System.currentTimeMillis(),
            provenance = SyncProvenance.LOCAL,
            hasConflict = false
        )
        db.tradeDao().upsertTrade(copy.toEntity())
        return copy
    }

    suspend fun saveSettings(settings: TradingSettings) {
        val updated = settings.copy(updatedAtMs = System.currentTimeMillis())
        db.settingsDao().upsertSettings(updated.toEntity())
        if (Firebase.auth.currentUser != null) {
            firestoreRepo?.upsertSettings(updated)
        }
        val prefs = prefsRepo.preferencesFlow.first()
        if (!prefs.obsidianTreeUri.isNullOrBlank() && !prefs.obsidianReadOnly) {
            obsidianManager.writeSettings(prefs.obsidianTreeUri, updated)
        }
    }

    suspend fun saveWeeklyReview(review: WeeklyReview) {
        val updated = review.copy(updatedAtMs = System.currentTimeMillis())
        db.weeklyReviewDao().upsertReview(updated.toEntity())
        if (!updated.isDemo && Firebase.auth.currentUser != null) {
            firestoreRepo?.upsertReview(updated)
        }
        val prefs = prefsRepo.preferencesFlow.first()
        if (!prefs.obsidianTreeUri.isNullOrBlank() && !prefs.obsidianReadOnly) {
            obsidianManager.writeWeeklyReview(prefs.obsidianTreeUri, updated)
        }
    }

    suspend fun saveStrategyDoc(doc: StrategyDoc) {
        val updated = doc.copy(updatedAtMs = System.currentTimeMillis())
        db.strategyDocDao().upsertDoc(updated.toEntity())
        if (Firebase.auth.currentUser != null) {
            firestoreRepo?.upsertStrategyDoc(updated)
        }
        val prefs = prefsRepo.preferencesFlow.first()
        if (!prefs.obsidianTreeUri.isNullOrBlank() && !prefs.obsidianReadOnly) {
            obsidianManager.writeStrategyDoc(prefs.obsidianTreeUri, updated)
        }
    }

    suspend fun syncWithFirebaseCloud(): Result<String> {
        val repo = firestoreRepo ?: return Result.failure(IllegalStateException("Cloud sync unavailable"))
        val localTrades = db.tradeDao().getAllTradesSnapshot().map { it.toModel() }
        val localReviews = db.weeklyReviewDao().getAllReviewsSnapshot().map { it.toModel() }
        val localDocs = db.strategyDocDao().observeDocs().first().map { it.toModel() }
        val localSettings = db.settingsDao().getSettings()?.toModel() ?: TradingSettings()

        val result = repo.syncBidirectional(localTrades, localReviews, localDocs, localSettings)
        return result.map { summary ->
            if (summary.pulledTrades.isNotEmpty()) {
                db.tradeDao().upsertTrades(summary.pulledTrades.map { it.toEntity() })
            }
            summary.pulledReviews.forEach { db.weeklyReviewDao().upsertReview(it.toEntity()) }
            summary.pulledDocs.forEach { db.strategyDocDao().upsertDoc(it.toEntity()) }
            summary.pulledSettings?.let { db.settingsDao().upsertSettings(it.toEntity()) }
            "Cloud synced • ↑${summary.pushedTrades} ↓${summary.pulledTrades.size} trades"
        }
    }

    suspend fun importChartFromUri(uri: Uri, slotName: String, tradeId: String): String? {
        val fileName = "trade-${tradeId.take(6)}-${slotName.lowercase()}-${System.currentTimeMillis() % 10000}.webp"
        val outFile = chartStorage.importAndCompressToWebp(uri, fileName) ?: return null
        val prefs = prefsRepo.preferencesFlow.first()
        if (!prefs.obsidianTreeUri.isNullOrBlank() && !prefs.obsidianReadOnly) {
            obsidianManager.copyAttachmentToVault(prefs.obsidianTreeUri, outFile)
        }
        return outFile.name
    }

    suspend fun exportZipBackup(): File {
        val trades = db.tradeDao().getAllTradesSnapshot().map { it.toModel() }.filter { !it.isDeleted }
        val settings = db.settingsDao().getSettings()?.toModel() ?: TradingSettings()
        val reviews = db.weeklyReviewDao().getAllReviewsSnapshot().map { it.toModel() }.filter { !it.isDeleted }
        val docs = db.strategyDocDao().observeDocs().first().map { it.toModel() }
        return chartStorage.exportBackupZip(trades, settings, reviews, docs)
    }

    // Preference wrappers
    suspend fun completeOnboarding() = prefsRepo.setOnboardingCompleted(true)
    suspend fun setTheme(id: GlassThemeId) = prefsRepo.setTheme(id)
    suspend fun setMotionMode(mode: MotionMode) = prefsRepo.setMotionMode(mode)
    suspend fun setBlurIntensity(v: Float) = prefsRepo.setBlurIntensity(v)
    suspend fun setSpecularIntensity(v: Float) = prefsRepo.setSpecularIntensity(v)
    suspend fun setOrbSpeed(v: Float) = prefsRepo.setOrbSpeed(v)
    suspend fun setAliasNormalization(enabled: Boolean) = prefsRepo.setAliasNormalization(enabled)
    suspend fun setAutoSync(enabled: Boolean) = prefsRepo.setAutoSync(enabled)
    suspend fun setExportMarkdownReports(enabled: Boolean) = prefsRepo.setExportMarkdownReports(enabled)
    suspend fun setObsidianVault(uri: String?, name: String?, readOnly: Boolean = false) =
        prefsRepo.setObsidianVault(uri, name, readOnly)
    suspend fun setObsidianReadOnly(ro: Boolean) = prefsRepo.setObsidianReadOnly(ro)
    suspend fun setGoogleAccount(email: String?, name: String?) = prefsRepo.setGoogleAccount(email, name)
    suspend fun toggleChecklistIndex(i: Int) = prefsRepo.toggleChecklistIndex(i)
    suspend fun resetChecklist() = prefsRepo.resetChecklist()
}
