package com.example.data.cloud

import android.content.Context
import com.example.R
import com.example.core.model.*
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

data class CloudSyncSummary(
    val pushedTrades: Int = 0,
    val pulledTrades: List<TradeRecord> = emptyList(),
    val pulledReviews: List<WeeklyReview> = emptyList(),
    val pulledDocs: List<StrategyDoc> = emptyList(),
    val pulledSettings: TradingSettings? = null
)

class FirestoreJournalRepository(context: Context) {

    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.getString(R.string.firestore_database_id)
    )

    private fun requireUserId(): String =
        Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to sync with cloud storage.")

    private fun userDocRef(uid: String) = db.collection("users").document(uid)
    private fun tradesCol(uid: String) = userDocRef(uid).collection("trades")
    private fun reviewsCol(uid: String) = userDocRef(uid).collection("reviews")
    private fun docsCol(uid: String) = userDocRef(uid).collection("docs")
    private fun settingsCol(uid: String) = userDocRef(uid).collection("settings")

    suspend fun upsertUserProfile(user: FirebaseUser): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val ref = userDocRef(user.uid)
            val snap = ref.get().await()
            val payload = hashMapOf<String, Any?>(
                "email" to (user.email ?: ""),
                "displayName" to (user.displayName ?: ""),
                "photoUrl" to user.photoUrl?.toString(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!snap.exists()) {
                payload["uid"] = user.uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload.filterValues { it != null }).await()
            } else {
                ref.update(payload.filterValues { it != null } as Map<String, Any>).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path))
        }
    }

    suspend fun upsertTrade(trade: TradeRecord): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$uid/trades/${trade.id}"
        return try {
            val ref = tradesCol(uid).document(trade.id)
            val snap = ref.get().await()
            val map = tradeToMap(trade)
            if (!snap.exists()) {
                map["createdAt"] = FieldValue.serverTimestamp()
                ref.set(map).await()
            } else {
                ref.set(map, SetOptions.merge()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path))
        }
    }

    suspend fun deleteTrade(tradeId: String): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$uid/trades/$tradeId"
        return try {
            tradesCol(uid).document(tradeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, path))
        }
    }

    suspend fun upsertReview(review: WeeklyReview): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$uid/reviews/${review.id}"
        return try {
            val ref = reviewsCol(uid).document(review.id)
            val snap = ref.get().await()
            val map = hashMapOf<String, Any?>(
                "title" to review.title.ifBlank { "Weekly Review" },
                "weekStart" to review.weekStart,
                "weekEnd" to review.weekEnd,
                "bodyMarkdown" to review.bodyMarkdown,
                "keyLesson" to review.keyLesson,
                "focusNextWeek" to review.focusNextWeek,
                "disciplineScore" to review.disciplineScore.coerceIn(0, 10),
                "isDemo" to review.isDemo,
                "isDeleted" to review.isDeleted,
                "updatedAtMs" to review.updatedAtMs,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }.toMutableMap()
            if (!snap.exists()) {
                map["createdAt"] = FieldValue.serverTimestamp()
                ref.set(map).await()
            } else {
                ref.set(map, SetOptions.merge()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path))
        }
    }

    suspend fun upsertStrategyDoc(doc: StrategyDoc): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$uid/docs/${doc.docKey}"
        return try {
            val ref = docsCol(uid).document(doc.docKey)
            val snap = ref.get().await()
            val map = hashMapOf<String, Any?>(
                "docKey" to doc.docKey,
                "title" to doc.title,
                "bodyMarkdown" to doc.bodyMarkdown,
                "obsidianPath" to doc.obsidianPath,
                "updatedAtMs" to doc.updatedAtMs,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }.toMutableMap()
            if (!snap.exists()) {
                map["createdAt"] = FieldValue.serverTimestamp()
                ref.set(map).await()
            } else {
                ref.set(map, SetOptions.merge()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path))
        }
    }

    suspend fun upsertSettings(settings: TradingSettings): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$uid/settings/${settings.id}"
        return try {
            val ref = settingsCol(uid).document(settings.id)
            val snap = ref.get().await()
            val map = hashMapOf<String, Any?>(
                "accountName" to settings.accountName.ifBlank { "Main Account" },
                "breakevenThreshold" to settings.breakevenThreshold,
                "accountSize" to settings.accountSize,
                "riskPerTradeUsd" to settings.riskPerTradeUsd,
                "profitTargetUsd" to settings.profitTargetUsd,
                "maxDailyLossUsd" to settings.maxDailyLossUsd,
                "maxDrawdownUsd" to settings.maxDrawdownUsd,
                "consistencyCapPct" to settings.consistencyCapPct,
                "minComboSample" to settings.minComboSample,
                "maxTradesPerDay" to settings.maxTradesPerDay,
                "defaultSymbol" to settings.defaultSymbol,
                "defaultStrategy" to settings.defaultStrategy,
                "defaultSession" to settings.defaultSession,
                "defaultTimezone" to settings.defaultTimezone,
                "updatedAtMs" to settings.updatedAtMs,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }.toMutableMap()
            if (!snap.exists()) {
                map["createdAt"] = FieldValue.serverTimestamp()
                ref.set(map).await()
            } else {
                ref.set(map, SetOptions.merge()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path))
        }
    }

    suspend fun syncBidirectional(
        localTrades: List<TradeRecord>,
        localReviews: List<WeeklyReview>,
        localDocs: List<StrategyDoc>,
        localSettings: TradingSettings
    ): Result<CloudSyncSummary> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        return try {
            // Pull remote snapshots
            val remoteTradesSnap = tradesCol(uid).get().await()
            val remoteTrades = remoteTradesSnap.documents.mapNotNull { docToTrade(it.id, it.data) }
            val remoteTradeMap = remoteTrades.associateBy { it.id }

            var pushedTrades = 0
            for (local in localTrades.filter { !it.isDemo }) {
                val remote = remoteTradeMap[local.id]
                if (remote == null || local.updatedAtMs > remote.updatedAtMs) {
                    upsertTrade(local).getOrThrow()
                    pushedTrades++
                }
            }
            val localTradeMap = localTrades.associateBy { it.id }
            val pulledTrades = remoteTrades.filter { remote ->
                val local = localTradeMap[remote.id]
                local == null || remote.updatedAtMs > local.updatedAtMs
            }

            // Reviews
            val remoteReviews = reviewsCol(uid).get().await().documents.mapNotNull { d ->
                val data = d.data ?: return@mapNotNull null
                WeeklyReview(
                    id = d.id,
                    title = data["title"] as? String ?: "Weekly Review",
                    weekStart = data["weekStart"] as? String ?: "",
                    weekEnd = data["weekEnd"] as? String ?: "",
                    bodyMarkdown = data["bodyMarkdown"] as? String ?: "",
                    keyLesson = data["keyLesson"] as? String ?: "",
                    focusNextWeek = data["focusNextWeek"] as? String ?: "",
                    disciplineScore = (data["disciplineScore"] as? Number)?.toInt() ?: 8,
                    isDemo = data["isDemo"] as? Boolean ?: false,
                    isDeleted = data["isDeleted"] as? Boolean ?: false,
                    updatedAtMs = (data["updatedAtMs"] as? Number)?.toLong() ?: 0L
                )
            }
            val remoteReviewMap = remoteReviews.associateBy { it.id }
            for (rev in localReviews.filter { !it.isDemo }) {
                val remote = remoteReviewMap[rev.id]
                if (remote == null || rev.updatedAtMs > remote.updatedAtMs) {
                    upsertReview(rev)
                }
            }
            val localReviewMap = localReviews.associateBy { it.id }
            val pulledReviews = remoteReviews.filter { r ->
                val local = localReviewMap[r.id]
                local == null || r.updatedAtMs > local.updatedAtMs
            }

            // Strategy docs
            val remoteDocs = docsCol(uid).get().await().documents.mapNotNull { d ->
                val data = d.data ?: return@mapNotNull null
                StrategyDoc(
                    docKey = data["docKey"] as? String ?: d.id,
                    title = data["title"] as? String ?: d.id,
                    bodyMarkdown = data["bodyMarkdown"] as? String ?: "",
                    obsidianPath = data["obsidianPath"] as? String ?: "02 - Trading/${d.id}.md",
                    updatedAtMs = (data["updatedAtMs"] as? Number)?.toLong() ?: 0L
                )
            }
            val remoteDocMap = remoteDocs.associateBy { it.docKey }
            for (doc in localDocs) {
                val remote = remoteDocMap[doc.docKey]
                if (remote == null || doc.updatedAtMs > remote.updatedAtMs) {
                    upsertStrategyDoc(doc)
                }
            }
            val localDocMap = localDocs.associateBy { it.docKey }
            val pulledDocs = remoteDocs.filter { r ->
                val local = localDocMap[r.docKey]
                local == null || r.updatedAtMs > local.updatedAtMs
            }

            // Settings
            val remoteSettingsDoc = settingsCol(uid).document(localSettings.id).get().await()
            val remoteSettings = remoteSettingsDoc.data?.let { data ->
                TradingSettings(
                    id = localSettings.id,
                    accountName = data["accountName"] as? String ?: localSettings.accountName,
                    breakevenThreshold = (data["breakevenThreshold"] as? Number)?.toDouble() ?: localSettings.breakevenThreshold,
                    accountSize = (data["accountSize"] as? Number)?.toDouble() ?: localSettings.accountSize,
                    riskPerTradeUsd = (data["riskPerTradeUsd"] as? Number)?.toDouble() ?: localSettings.riskPerTradeUsd,
                    profitTargetUsd = (data["profitTargetUsd"] as? Number)?.toDouble() ?: localSettings.profitTargetUsd,
                    maxDailyLossUsd = (data["maxDailyLossUsd"] as? Number)?.toDouble() ?: localSettings.maxDailyLossUsd,
                    maxDrawdownUsd = (data["maxDrawdownUsd"] as? Number)?.toDouble() ?: localSettings.maxDrawdownUsd,
                    consistencyCapPct = (data["consistencyCapPct"] as? Number)?.toDouble() ?: localSettings.consistencyCapPct,
                    minComboSample = (data["minComboSample"] as? Number)?.toInt() ?: localSettings.minComboSample,
                    maxTradesPerDay = (data["maxTradesPerDay"] as? Number)?.toInt() ?: localSettings.maxTradesPerDay,
                    defaultSymbol = data["defaultSymbol"] as? String ?: localSettings.defaultSymbol,
                    defaultStrategy = data["defaultStrategy"] as? String ?: localSettings.defaultStrategy,
                    defaultSession = data["defaultSession"] as? String ?: localSettings.defaultSession,
                    defaultTimezone = data["defaultTimezone"] as? String ?: localSettings.defaultTimezone,
                    updatedAtMs = (data["updatedAtMs"] as? Number)?.toLong() ?: 0L
                )
            }
            val pulledSettings = if (remoteSettings != null && remoteSettings.updatedAtMs > localSettings.updatedAtMs) {
                remoteSettings
            } else {
                upsertSettings(localSettings)
                null
            }

            Result.success(
                CloudSyncSummary(
                    pushedTrades = pushedTrades,
                    pulledTrades = pulledTrades,
                    pulledReviews = pulledReviews,
                    pulledDocs = pulledDocs,
                    pulledSettings = pulledSettings
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "users/$uid"))
        }
    }

    private fun tradeToMap(t: TradeRecord): MutableMap<String, Any> {
        val raw = hashMapOf<String, Any?>(
            "symbol" to t.symbol.ifBlank { "NAS100" },
            "date" to t.date.ifBlank { "2026-12-25" },
            "assetClass" to t.assetClass,
            "tradeType" to t.tradeType,
            "direction" to t.direction.name,
            "session" to t.session,
            "strategy" to t.strategy,
            "followedPlan" to t.followedPlan,
            "account" to t.account,
            "tags" to t.tags,
            "entryPrice" to t.entryPrice,
            "exitPrice" to t.exitPrice,
            "stopLoss" to t.stopLoss,
            "stopLossUnit" to t.stopLossUnit.name,
            "target" to t.target,
            "pnl" to t.pnl,
            "sizeQty" to t.sizeQty,
            "plannedRr" to t.plannedRr,
            "realizedRr" to t.realizedRr,
            "entryTime" to t.entryTime,
            "exitTime" to t.exitTime,
            "timezone" to t.timezone,
            "mae" to t.mae,
            "mfe" to t.mfe,
            "maeR" to t.maeR,
            "mfeR" to t.mfeR,
            "tradeNumber" to t.tradeNumber,
            "movedToBe" to t.movedToBe,
            "beImpact" to t.beImpact.name,
            "postLossEntry" to t.postLossEntry,
            "resultOverride" to t.resultOverride?.name,
            "grade" to t.grade?.name,
            "playbook" to t.playbook,
            "confluences" to t.confluences,
            "confirmations" to t.confirmations,
            "bonus" to t.bonus,
            "liquidityTarget" to t.liquidityTarget,
            "mistakes" to t.mistakes,
            "positiveEmotions" to t.positiveEmotions,
            "negativeEmotions" to t.negativeEmotions,
            "chartAttachments" to t.chartAttachments,
            "backupChartUrls" to t.backupChartUrls,
            "notesMarkdown" to t.notesMarkdown,
            "partialsSummary" to t.partialsSummary,
            "isDraft" to t.isDraft,
            "isDemo" to t.isDemo,
            "isDeleted" to t.isDeleted,
            "updatedAtMs" to t.updatedAtMs,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return raw.filterValues { it != null }.mapValues { it.value!! }.toMutableMap()
    }

    @Suppress("UNCHECKED_CAST")
    private fun docToTrade(id: String, data: Map<String, Any>?): TradeRecord? {
        if (data == null) return null
        val dir = when ((data["direction"] as? String)?.uppercase()) {
            "SHORT" -> TradeDirection.SHORT
            else -> TradeDirection.LONG
        }
        val slUnit = when ((data["stopLossUnit"] as? String)?.uppercase()) {
            "PRICE" -> StopLossUnit.PRICE
            else -> StopLossUnit.POINTS
        }
        val beImpact = when ((data["beImpact"] as? String)?.uppercase()) {
            "SAVED" -> BeImpact.SAVED
            "COST" -> BeImpact.COST
            else -> BeImpact.NA
        }
        val grade = (data["grade"] as? String)?.let { g ->
            runCatching { ExecutionGrade.valueOf(g) }.getOrNull()
        }
        val resOverride = (data["resultOverride"] as? String)?.let { r ->
            runCatching { TradeResult.valueOf(r) }.getOrNull()
        }
        fun strList(key: String): List<String> =
            (data[key] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()

        return TradeRecord(
            id = id,
            symbol = data["symbol"] as? String ?: "NAS100",
            date = data["date"] as? String ?: "2026-12-25",
            assetClass = data["assetClass"] as? String ?: "Futures",
            tradeType = data["tradeType"] as? String ?: "Day Trade",
            direction = dir,
            session = data["session"] as? String ?: "NY AM",
            strategy = data["strategy"] as? String ?: "PO3 + LRL",
            followedPlan = data["followedPlan"] as? Boolean,
            account = data["account"] as? String ?: "FundedNext Eval 1",
            tags = strList("tags").ifEmpty { listOf("trade") },
            entryPrice = (data["entryPrice"] as? Number)?.toDouble(),
            exitPrice = (data["exitPrice"] as? Number)?.toDouble(),
            stopLoss = (data["stopLoss"] as? Number)?.toDouble(),
            stopLossUnit = slUnit,
            target = (data["target"] as? Number)?.toDouble(),
            pnl = (data["pnl"] as? Number)?.toDouble() ?: 0.0,
            sizeQty = (data["sizeQty"] as? Number)?.toDouble(),
            plannedRr = (data["plannedRr"] as? Number)?.toDouble() ?: 1.0,
            realizedRr = (data["realizedRr"] as? Number)?.toDouble(),
            entryTime = data["entryTime"] as? String ?: "09:35:00",
            exitTime = data["exitTime"] as? String ?: "09:50:00",
            timezone = data["timezone"] as? String ?: "New York (UTC-5)",
            mae = (data["mae"] as? Number)?.toDouble(),
            mfe = (data["mfe"] as? Number)?.toDouble(),
            maeR = (data["maeR"] as? Number)?.toDouble(),
            mfeR = (data["mfeR"] as? Number)?.toDouble(),
            tradeNumber = (data["tradeNumber"] as? Number)?.toInt() ?: 1,
            movedToBe = data["movedToBe"] as? Boolean ?: false,
            beImpact = beImpact,
            postLossEntry = data["postLossEntry"] as? Boolean ?: false,
            resultOverride = resOverride,
            grade = grade,
            playbook = strList("playbook"),
            confluences = strList("confluences"),
            confirmations = strList("confirmations"),
            bonus = strList("bonus"),
            liquidityTarget = strList("liquidityTarget"),
            mistakes = strList("mistakes"),
            positiveEmotions = strList("positiveEmotions"),
            negativeEmotions = strList("negativeEmotions"),
            chartAttachments = strList("chartAttachments"),
            backupChartUrls = strList("backupChartUrls"),
            notesMarkdown = data["notesMarkdown"] as? String ?: "",
            partialsSummary = data["partialsSummary"] as? String ?: "",
            isDraft = data["isDraft"] as? Boolean ?: false,
            isDemo = data["isDemo"] as? Boolean ?: false,
            isDeleted = data["isDeleted"] as? Boolean ?: false,
            updatedAtMs = (data["updatedAtMs"] as? Number)?.toLong() ?: 0L,
            provenance = SyncProvenance.SYNCED_ALL
        )
    }
}
