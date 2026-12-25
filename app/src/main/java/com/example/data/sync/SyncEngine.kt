package com.example.data.sync

import com.example.core.math.TradeCalculator
import com.example.core.model.*
import com.example.data.cloud.DriveAuthResult
import com.example.data.cloud.GoogleAuthManager
import com.example.data.cloud.GoogleDriveClient
import com.example.data.local.*
import com.example.data.obsidian.ObsidianVaultManager
import com.example.data.obsidian.ObsidianYamlCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.json.JSONObject

class SyncEngine(
    private val db: GlassEdgeDatabase,
    private val prefsRepo: PreferencesRepository,
    private val chartStorage: ChartStorageManager,
    private val obsidianManager: ObsidianVaultManager,
    private val authManager: GoogleAuthManager,
    private val driveClient: GoogleDriveClient
) {

    private val _status = MutableStateFlow(SyncStatusState())
    val status: StateFlow<SyncStatusState> = _status.asStateFlow()

    suspend fun syncAll(manual: Boolean = false): String = withContext(Dispatchers.IO) {
        val prefs = prefsRepo.preferencesFlow.first()
        val messages = mutableListOf<String>()

        // 1. Always pull latest Obsidian first (if connected)
        if (!prefs.obsidianTreeUri.isNullOrBlank()) {
            val obsResult = syncWithObsidian(prefs.obsidianTreeUri, prefs.obsidianReadOnly)
            messages.add(obsResult)
        }

        // 2. Then sync with Google Drive (if signed in)
        if (!prefs.googleAccountEmail.isNullOrBlank()) {
            val driveResult = syncWithGoogleDrive()
            messages.add(driveResult)
        }

        val pendingCount = db.approvalQueueDao().getPendingSnapshot().size
        val summary = if (messages.isEmpty()) {
            "Local only (offline-first ready)"
        } else {
            messages.joinToString(" • ")
        }
        _status.update {
            it.copy(
                driveConnected = !prefs.googleAccountEmail.isNullOrBlank(),
                obsidianConnected = !prefs.obsidianTreeUri.isNullOrBlank(),
                obsidianReadOnly = prefs.obsidianReadOnly,
                pendingApprovalCount = pendingCount,
                lastMessage = summary
            )
        }
        summary
    }

    suspend fun syncWithObsidian(treeUri: String, readOnly: Boolean): String = withContext(Dispatchers.IO) {
        _status.update { it.copy(obsidianSyncing = true, obsidianLastError = null) }
        return@withContext try {
            val scan = obsidianManager.scanVault(treeUri, chartStorage.chartsDir)
            val localTrades = db.tradeDao().getAllTradesSnapshot().map { it.toModel() }
            val localActive = localTrades.filter { !it.isDeleted && !it.isDemo }
            val localSettings = db.settingsDao().getSettings()?.toModel() ?: TradingSettings()
            val localReviews = db.weeklyReviewDao().getAllReviewsSnapshot().map { it.toModel() }.filter { !it.isDeleted && !it.isDemo }

            // Surface any *.sync-conflict-*.md files in Approval Queue (never count in metrics!)
            scan.syncConflictFiles.forEach { (relPath, raw) ->
                val item = ApprovalQueueItem(
                    id = "syncconf-${TradeCalculator.sha256(relPath).take(10)}",
                    gateType = ApprovalGateType.SYNC_CONFLICT_FILE,
                    entityType = "trade",
                    entityId = relPath,
                    title = "Syncthing Conflict File",
                    summary = "Detected $relPath — excluded from metrics until you review it.",
                    obsidianPath = relPath,
                    obsidianRawContent = raw
                )
                db.approvalQueueDao().upsertItem(item.toEntity())
            }

            // Gate 2: Surface blank or unparseable files (never silently wipe Room data!)
            scan.blankOrCorruptFiles.forEach { (relPath, raw) ->
                val matchingLocal = localActive.find { it.obsidianRelativePath == relPath }
                val item = ApprovalQueueItem(
                    id = "corrupt-${TradeCalculator.sha256(relPath).take(10)}",
                    gateType = ApprovalGateType.BLANK_OR_CORRUPTED_FILE,
                    entityType = "trade",
                    entityId = matchingLocal?.id ?: relPath,
                    title = "Blank or Unparseable Vault File",
                    summary = "$relPath could not be parsed safely. Room copy preserved.",
                    obsidianPath = relPath,
                    localPayloadJson = matchingLocal?.let { JsonCodec.tradeAdapter.toJson(it) },
                    obsidianRawContent = raw
                )
                db.approvalQueueDao().upsertItem(item.toEntity())
            }

            // Gate 1: Empty Obsidian Vault / Empty `02 - Trading/` Gate
            if (scan.isEmptyTradingFolder && localActive.isNotEmpty() && !readOnly) {
                val rulesDoc = db.strategyDocDao().getDoc("rules")?.toModel()
                val setupsDoc = db.strategyDocDao().getDoc("setups")?.toModel()
                val attachCount = localActive.flatMap { it.chartAttachments }.distinct().size
                val summary = buildString {
                    append("Will create 02 - Trading/ containing:\n")
                    append("• Trading Settings.md\n")
                    if (rulesDoc != null) append("• Strategy Rules.md\n")
                    if (setupsDoc != null) append("• Trade Setups.md\n")
                    append("• ${localActive.size} trade logs\n")
                    if (localReviews.isNotEmpty()) append("• ${localReviews.size} weekly reviews\n")
                    if (attachCount > 0) append("• $attachCount chart images in 99 - System/Attachments/")
                }
                db.approvalQueueDao().upsertItem(
                    ApprovalQueueItem(
                        id = "empty-vault-init",
                        gateType = ApprovalGateType.EMPTY_OBSIDIAN_INIT,
                        entityType = "vault",
                        entityId = treeUri,
                        title = "Initialize Empty Obsidian Trading Folder?",
                        summary = summary,
                        obsidianPath = "02 - Trading/"
                    ).toEntity()
                )
                prefsRepo.updateSyncTimestamps(obsidianMs = System.currentTimeMillis())
                _status.update { it.copy(obsidianSyncing = false) }
                return@withContext "Obsidian folder empty — awaiting your approval"
            }

            // Pull settings if newer / changed
            scan.settings?.let { remoteSettings ->
                val localHash = localSettings.lastSyncedHash
                if (localHash == null || remoteSettings.lastSyncedHash != localHash) {
                    db.settingsDao().upsertSettings(remoteSettings.toEntity())
                }
            }

            // Pull Strategy Rules & Trade Setups
            scan.rulesDoc?.let { doc -> db.strategyDocDao().upsertDoc(doc.toEntity()) }
            scan.setupsDoc?.let { doc -> db.strategyDocDao().upsertDoc(doc.toEntity()) }

            // Pull Weekly Reviews
            scan.reviews.forEach { rev -> db.weeklyReviewDao().upsertReview(rev.toEntity()) }

            // Gate 3: 3-Way Trade Merge
            var imported = 0
            var conflicts = 0
            val activeSettings = scan.settings ?: localSettings

            scan.trades.forEach { obsTrade ->
                val existing = localTrades.find {
                    it.id == obsTrade.id || (it.obsidianRelativePath != null && it.obsidianRelativePath == obsTrade.obsidianRelativePath)
                }
                when {
                    existing == null -> {
                        db.tradeDao().upsertTrade(obsTrade.copy(provenance = SyncProvenance.OBSIDIAN).toEntity())
                        imported++
                    }
                    existing.lastSyncedHash == obsTrade.lastSyncedHash -> {
                        // Remote unchanged — if local was edited since sync and not readOnly, push later
                    }
                    existing.updatedAtMs <= existing.lastSyncedModifiedMs || existing.lastSyncedHash == null -> {
                        // Only Obsidian changed — safe import
                        db.tradeDao().upsertTrade(
                            obsTrade.copy(
                                id = existing.id,
                                provenance = SyncProvenance.SYNCED_ALL,
                                hasConflict = false
                            ).toEntity()
                        )
                        imported++
                    }
                    else -> {
                        // Both Local and Obsidian changed -> Queue 3-Way Diff Conflict!
                        val diffs = computeDiffs(existing, obsTrade)
                        if (diffs.isEmpty()) {
                            db.tradeDao().upsertTrade(
                                obsTrade.copy(id = existing.id, hasConflict = false, provenance = SyncProvenance.SYNCED_ALL).toEntity()
                            )
                        } else {
                            conflicts++
                            db.tradeDao().upsertTrade(existing.copy(hasConflict = true, provenance = SyncProvenance.CONFLICT).toEntity())
                            db.approvalQueueDao().upsertItem(
                                ApprovalQueueItem(
                                    id = "conflict-${existing.id}",
                                    gateType = ApprovalGateType.THREE_WAY_CONFLICT,
                                    entityType = "trade",
                                    entityId = existing.id,
                                    title = "Edit Conflict: ${existing.symbol} (${existing.date})",
                                    summary = "${diffs.size} field(s) differ between GlassEdge and Obsidian.",
                                    obsidianPath = obsTrade.obsidianRelativePath,
                                    localPayloadJson = JsonCodec.tradeAdapter.toJson(existing),
                                    obsidianRawContent = ObsidianYamlCodec.serializeTrade(obsTrade, activeSettings),
                                    diffPreview = diffs
                                ).toEntity()
                            )
                        }
                    }
                }
            }

            // Detect missing previously-synced Obsidian files (Gate 2)
            val obsPaths = scan.trades.mapNotNull { it.obsidianRelativePath }.toSet()
            localActive.filter { it.obsidianRelativePath != null && it.obsidianRelativePath !in obsPaths && !it.hasConflict }
                .forEach { missingLocal ->
                    db.approvalQueueDao().upsertItem(
                        ApprovalQueueItem(
                            id = "missing-${missingLocal.id}",
                            gateType = ApprovalGateType.MISSING_REMOTE_FILE,
                            entityType = "trade",
                            entityId = missingLocal.id,
                            title = "Missing Obsidian Note: ${missingLocal.symbol} (${missingLocal.date})",
                            summary = "File disappeared from Obsidian (${missingLocal.obsidianRelativePath}). Room copy preserved.",
                            obsidianPath = missingLocal.obsidianRelativePath,
                            localPayloadJson = JsonCodec.tradeAdapter.toJson(missingLocal)
                        ).toEntity()
                    )
                }

            // Push local-only / newly edited trades to Obsidian (only when NOT readOnly and NO conflict)
            var pushed = 0
            if (!readOnly && !scan.isEmptyTradingFolder) {
                val updatedLocals = db.tradeDao().getAllTradesSnapshot().map { it.toModel() }
                    .filter { !it.isDeleted && !it.isDemo && !it.hasConflict }
                updatedLocals.forEach { t ->
                    val needsPush = t.obsidianRelativePath == null || t.updatedAtMs > t.lastSyncedModifiedMs + 1500
                    if (needsPush) {
                        // Push attached images first
                        t.chartAttachments.forEach { fileName ->
                            val f = chartStorage.getChartFile(fileName)
                            if (f.exists()) obsidianManager.copyAttachmentToVault(treeUri, f)
                        }
                        val written = obsidianManager.writeTrade(treeUri, t, activeSettings)
                        if (written != null) {
                            val now = System.currentTimeMillis()
                            db.tradeDao().upsertTrade(
                                t.copy(
                                    obsidianRelativePath = written.first,
                                    obsidianFileName = written.first.substringAfterLast("/"),
                                    lastSyncedHash = written.second,
                                    lastSyncedModifiedMs = now,
                                    provenance = SyncProvenance.SYNCED_ALL
                                ).toEntity()
                            )
                            pushed++
                        }
                    }
                }
            }

            prefsRepo.updateSyncTimestamps(obsidianMs = System.currentTimeMillis())
            _status.update { it.copy(obsidianSyncing = false) }
            "Obsidian: $imported pulled, $pushed pushed" + if (conflicts > 0) ", $conflicts conflicts" else ""
        } catch (e: Exception) {
            _status.update {
                it.copy(
                    obsidianSyncing = false,
                    obsidianLastError = e.localizedMessage ?: "Obsidian sync error"
                )
            }
            "Obsidian error: ${e.localizedMessage}"
        }
    }

    suspend fun approveEmptyVaultInitialization(treeUri: String): String = withContext(Dispatchers.IO) {
        val localTrades = db.tradeDao().getAllTradesSnapshot().map { it.toModel() }.filter { !it.isDeleted && !it.isDemo }
        val settings = db.settingsDao().getSettings()?.toModel() ?: TradingSettings()
        val reviews = db.weeklyReviewDao().getAllReviewsSnapshot().map { it.toModel() }.filter { !it.isDeleted && !it.isDemo }
        val rulesDoc = db.strategyDocDao().getDoc("rules")?.toModel()
        val setupsDoc = db.strategyDocDao().getDoc("setups")?.toModel()

        obsidianManager.writeSettings(treeUri, settings)
        rulesDoc?.let { obsidianManager.writeStrategyDoc(treeUri, it) }
        setupsDoc?.let { obsidianManager.writeStrategyDoc(treeUri, it) }
        reviews.forEach { obsidianManager.writeWeeklyReview(treeUri, it) }

        var writtenCount = 0
        localTrades.forEach { t ->
            t.chartAttachments.forEach { name ->
                val f = chartStorage.getChartFile(name)
                if (f.exists()) obsidianManager.copyAttachmentToVault(treeUri, f)
            }
            val written = obsidianManager.writeTrade(treeUri, t, settings)
            if (written != null) {
                val now = System.currentTimeMillis()
                db.tradeDao().upsertTrade(
                    t.copy(
                        obsidianRelativePath = written.first,
                        obsidianFileName = written.first.substringAfterLast("/"),
                        lastSyncedHash = written.second,
                        lastSyncedModifiedMs = now,
                        provenance = SyncProvenance.SYNCED_ALL
                    ).toEntity()
                )
                writtenCount++
            }
        }
        db.approvalQueueDao().clearByEntityAndGate(treeUri, ApprovalGateType.EMPTY_OBSIDIAN_INIT.name)
        prefsRepo.setObsidianReadOnly(false)
        prefsRepo.updateSyncTimestamps(obsidianMs = System.currentTimeMillis())
        "Initialized Obsidian folder with $writtenCount trades"
    }

    suspend fun syncWithGoogleDrive(): String = withContext(Dispatchers.IO) {
        _status.update { it.copy(driveSyncing = true, driveLastError = null) }
        return@withContext when (val auth = authManager.authorizeDriveFileScope()) {
            is DriveAuthResult.NeedsResolution -> {
                _status.update { it.copy(driveSyncing = false, driveLastError = "Drive permission needed in Sync Center") }
                "Drive consent required"
            }
            is DriveAuthResult.Error -> {
                _status.update { it.copy(driveSyncing = false, driveLastError = auth.message) }
                "Drive: ${auth.message}"
            }
            is DriveAuthResult.Success -> {
                runCatching {
                    val token = auth.accessToken
                    val rootId = driveClient.ensureGlassEdgeFolder(token).getOrThrow()
                    val tradesFolderId = driveClient.ensureSubFolder(token, "trades", rootId).getOrThrow()
                    val reviewsFolderId = driveClient.ensureSubFolder(token, "reviews", rootId).getOrThrow()
                    val attachFolderId = driveClient.ensureSubFolder(token, "attachments", rootId).getOrThrow()
                    prefsRepo.setDriveFolderId(rootId)

                    val existingRootFiles = driveClient.listChildren(token, rootId).getOrDefault(emptyList())
                        .associateBy { it.name }
                    val existingTrades = driveClient.listChildren(token, tradesFolderId).getOrDefault(emptyList())
                        .associateBy { it.name }
                    val existingReviews = driveClient.listChildren(token, reviewsFolderId).getOrDefault(emptyList())
                        .associateBy { it.name }
                    val existingAttach = driveClient.listChildren(token, attachFolderId).getOrDefault(emptyList())
                        .associateBy { it.name }

                    val localSettings = db.settingsDao().getSettings()?.toModel() ?: TradingSettings()
                    val localTrades = db.tradeDao().getAllTradesSnapshot().map { it.toModel() }.filter { !it.isDemo }
                    val localReviews = db.weeklyReviewDao().getAllReviewsSnapshot().map { it.toModel() }.filter { !it.isDemo }

                    // Upload settings.json
                    driveClient.upsertFile(
                        token, rootId, "settings.json", "application/json",
                        JsonCodec.settingsAdapter.toJson(localSettings).toByteArray(Charsets.UTF_8),
                        existingRootFiles["settings.json"]?.id
                    )

                    // Pull remote trades missing or newer
                    val localById = localTrades.associateBy { it.id }
                    existingTrades.forEach { (name, item) ->
                        val bytes = driveClient.downloadFileBytes(token, item.id).getOrNull() ?: return@forEach
                        val remoteTrade = runCatching {
                            JsonCodec.tradeAdapter.fromJson(String(bytes, Charsets.UTF_8))
                        }.getOrNull() ?: return@forEach
                        val local = localById[remoteTrade.id]
                        if (local == null || remoteTrade.updatedAtMs > local.updatedAtMs) {
                            db.tradeDao().upsertTrade(remoteTrade.copy(provenance = SyncProvenance.GOOGLE_DRIVE).toEntity())
                        }
                    }

                    // Push local trades
                    val manifestEntries = JSONObject()
                    localTrades.forEach { t ->
                        val fileName = "${t.id}.json"
                        val jsonBytes = JsonCodec.tradeAdapter.toJson(t).toByteArray(Charsets.UTF_8)
                        manifestEntries.put(
                            t.id,
                            JSONObject().apply {
                                put("updatedAtMs", t.updatedAtMs)
                                put("hash", TradeCalculator.sha256Bytes(jsonBytes))
                                put("deleted", t.isDeleted)
                            }
                        )
                        driveClient.upsertFile(
                            token, tradesFolderId, fileName, "application/json",
                            jsonBytes, existingTrades[fileName]?.id
                        )
                    }

                    // Push reviews
                    localReviews.forEach { r ->
                        val fileName = "${r.id}.json"
                        driveClient.upsertFile(
                            token, reviewsFolderId, fileName, "application/json",
                            JsonCodec.reviewAdapter.toJson(r).toByteArray(Charsets.UTF_8),
                            existingReviews[fileName]?.id
                        )
                    }

                    // Push attachments missing on Drive
                    chartStorage.chartsDir.listFiles()?.forEach { file ->
                        if (file.isFile && !existingAttach.containsKey(file.name)) {
                            driveClient.upsertFile(
                                token, attachFolderId, file.name, "image/webp", file.readBytes(), null
                            )
                        }
                    }

                    // Upload rules.md & setups.md
                    db.strategyDocDao().getDoc("rules")?.toModel()?.let { doc ->
                        driveClient.upsertFile(
                            token, rootId, "rules.md", "text/markdown",
                            doc.bodyMarkdown.toByteArray(Charsets.UTF_8), existingRootFiles["rules.md"]?.id
                        )
                    }
                    db.strategyDocDao().getDoc("setups")?.toModel()?.let { doc ->
                        driveClient.upsertFile(
                            token, rootId, "setups.md", "text/markdown",
                            doc.bodyMarkdown.toByteArray(Charsets.UTF_8), existingRootFiles["setups.md"]?.id
                        )
                    }

                    // Upload manifest.json
                    val manifest = JSONObject().apply {
                        put("version", 1)
                        put("syncedAtMs", System.currentTimeMillis())
                        put("trades", manifestEntries)
                    }
                    driveClient.upsertFile(
                        token, rootId, "manifest.json", "application/json",
                        manifest.toString(2).toByteArray(Charsets.UTF_8),
                        existingRootFiles["manifest.json"]?.id
                    )

                    prefsRepo.updateSyncTimestamps(driveMs = System.currentTimeMillis())
                    _status.update { it.copy(driveSyncing = false) }
                    "Drive synced (${localTrades.count { !it.isDeleted }} trades)"
                }.getOrElse { err ->
                    _status.update {
                        it.copy(driveSyncing = false, driveLastError = err.localizedMessage ?: "Drive sync failed")
                    }
                    "Drive error: ${err.localizedMessage}"
                }
            }
        }
    }

    suspend fun resolveConflict(item: ApprovalQueueItem, resolution: String): String = withContext(Dispatchers.IO) {
        val prefs = prefsRepo.preferencesFlow.first()
        val treeUri = prefs.obsidianTreeUri
        val settings = db.settingsDao().getSettings()?.toModel() ?: TradingSettings()

        when (item.gateType) {
            ApprovalGateType.EMPTY_OBSIDIAN_INIT -> {
                when (resolution) {
                    "APPROVE" -> if (treeUri != null) return@withContext approveEmptyVaultInitialization(treeUri)
                    "READ_ONLY" -> prefsRepo.setObsidianReadOnly(true)
                }
                db.approvalQueueDao().markResolved(item.id)
                "Approval updated"
            }
            ApprovalGateType.THREE_WAY_CONFLICT -> {
                val localTrade = item.localPayloadJson?.let { runCatching { JsonCodec.tradeAdapter.fromJson(it) }.getOrNull() }
                val obsTrade = item.obsidianRawContent?.let {
                    ObsidianYamlCodec.parseTrade(it, item.obsidianPath.orEmpty(), item.obsidianPath?.substringAfterLast("/") ?: "", System.currentTimeMillis(), localTrade?.id)
                }
                when (resolution) {
                    "KEEP_LOCAL" -> if (localTrade != null) {
                        val cleaned = localTrade.copy(hasConflict = false, updatedAtMs = System.currentTimeMillis(), provenance = SyncProvenance.LOCAL)
                        db.tradeDao().upsertTrade(cleaned.toEntity())
                        if (treeUri != null && !prefs.obsidianReadOnly) {
                            obsidianManager.writeTrade(treeUri, cleaned, settings)
                        }
                    }
                    "KEEP_OBSIDIAN" -> if (obsTrade != null) {
                        db.tradeDao().upsertTrade(
                            obsTrade.copy(hasConflict = false, provenance = SyncProvenance.SYNCED_ALL).toEntity()
                        )
                    }
                    "SAVE_COPY" -> if (obsTrade != null && localTrade != null) {
                        db.tradeDao().upsertTrade(localTrade.copy(hasConflict = false).toEntity())
                        db.tradeDao().upsertTrade(
                            obsTrade.copy(id = java.util.UUID.randomUUID().toString(), obsidianRelativePath = null, hasConflict = false, provenance = SyncProvenance.LOCAL).toEntity()
                        )
                    }
                }
                db.approvalQueueDao().markResolved(item.id)
                "Conflict resolved"
            }
            ApprovalGateType.BLANK_OR_CORRUPTED_FILE, ApprovalGateType.MISSING_REMOTE_FILE -> {
                val localTrade = item.localPayloadJson?.let { runCatching { JsonCodec.tradeAdapter.fromJson(it) }.getOrNull() }
                when (resolution) {
                    "RESTORE" -> if (localTrade != null && treeUri != null && !prefs.obsidianReadOnly) {
                        obsidianManager.writeTrade(treeUri, localTrade, settings)
                    }
                    "DELETE" -> if (localTrade != null) {
                        db.tradeDao().softDeleteTrade(localTrade.id, System.currentTimeMillis())
                        if (treeUri != null && localTrade.obsidianRelativePath != null) {
                            obsidianManager.moveToTrash(treeUri, localTrade.obsidianRelativePath)
                        }
                    }
                }
                db.approvalQueueDao().markResolved(item.id)
                "Handled safely"
            }
            ApprovalGateType.SYNC_CONFLICT_FILE -> {
                if (resolution == "DELETE" && treeUri != null && item.obsidianPath != null) {
                    obsidianManager.moveToTrash(treeUri, item.obsidianPath)
                }
                db.approvalQueueDao().markResolved(item.id)
                "Conflict file resolved"
            }
        }
    }

    private fun computeDiffs(local: TradeRecord, remote: TradeRecord): List<FieldDiff> {
        val diffs = mutableListOf<FieldDiff>()
        if (local.pnl != remote.pnl) diffs.add(FieldDiff("P&L ($)", "${local.pnl}", "${remote.pnl}"))
        if (local.direction != remote.direction) diffs.add(FieldDiff("Direction", local.direction.label, remote.direction.label))
        if (local.grade != remote.grade) diffs.add(FieldDiff("Grade", local.grade?.label ?: "—", remote.grade?.label ?: "—"))
        if (local.followedPlan != remote.followedPlan) diffs.add(FieldDiff("Followed Plan", "${local.followedPlan}", "${remote.followedPlan}"))
        if (local.notesMarkdown.trim() != remote.notesMarkdown.trim()) diffs.add(FieldDiff("Notes", local.notesMarkdown.take(60), remote.notesMarkdown.take(60)))
        if (local.confluences != remote.confluences) diffs.add(FieldDiff("Confluences", local.confluences.joinToString(), remote.confluences.joinToString()))
        if (local.mistakes != remote.mistakes) diffs.add(FieldDiff("Mistakes", local.mistakes.joinToString(), remote.mistakes.joinToString()))
        return diffs
    }
}
