package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.core.model.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

internal object JsonCodec {
    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val stringListType = Types.newParameterizedType(List::class.java, String::class.java)
    private val stringMapType = Types.newParameterizedType(Map::class.java, String::class.java, String::class.java)
    private val diffListType = Types.newParameterizedType(List::class.java, FieldDiff::class.java)

    private val listAdapter = moshi.adapter<List<String>>(stringListType)
    private val mapAdapter = moshi.adapter<Map<String, String>>(stringMapType)
    private val diffAdapter = moshi.adapter<List<FieldDiff>>(diffListType)
    val tradeAdapter = moshi.adapter(TradeRecord::class.java)
    val settingsAdapter = moshi.adapter(TradingSettings::class.java)
    val reviewAdapter = moshi.adapter(WeeklyReview::class.java)

    fun listToJson(list: List<String>): String = listAdapter.toJson(list)
    fun jsonToList(json: String): List<String> = try {
        listAdapter.fromJson(json).orEmpty()
    } catch (_: Exception) {
        emptyList()
    }

    fun mapToJson(map: Map<String, String>): String = mapAdapter.toJson(map)
    fun jsonToMap(json: String): Map<String, String> = try {
        mapAdapter.fromJson(json).orEmpty()
    } catch (_: Exception) {
        emptyMap()
    }

    fun diffsToJson(list: List<FieldDiff>): String = diffAdapter.toJson(list)
    fun jsonToDiffs(json: String): List<FieldDiff> = try {
        diffAdapter.fromJson(json).orEmpty()
    } catch (_: Exception) {
        emptyList()
    }
}

@Entity(tableName = "trades")
data class TradeEntity(
    @PrimaryKey val id: String,
    val symbol: String,
    val date: String,
    val assetClass: String,
    val tradeType: String,
    val direction: String,
    val session: String,
    val strategy: String,
    val followedPlan: Boolean?,
    val account: String,
    val tagsJson: String,
    val entryPrice: Double?,
    val exitPrice: Double?,
    val stopLoss: Double?,
    val stopLossUnit: String,
    val target: Double?,
    val pnl: Double,
    val sizeQty: Double?,
    val plannedRr: Double,
    val realizedRr: Double?,
    val entryTime: String,
    val exitTime: String,
    val timezone: String,
    val mae: Double?,
    val mfe: Double?,
    val maeR: Double?,
    val mfeR: Double?,
    val tradeNumber: Int,
    val movedToBe: Boolean,
    val beImpact: String,
    val postLossEntry: Boolean,
    val resultOverride: String?,
    val grade: String?,
    val playbookJson: String,
    val confluencesJson: String,
    val confirmationsJson: String,
    val bonusJson: String,
    val liquidityTargetJson: String,
    val mistakesJson: String,
    val positiveEmotionsJson: String,
    val negativeEmotionsJson: String,
    val chartAttachmentsJson: String,
    val backupChartUrlsJson: String,
    val notesMarkdown: String,
    val partialsSummary: String,
    val isDraft: Boolean,
    val isDemo: Boolean,
    val isDeleted: Boolean,
    val obsidianRelativePath: String?,
    val obsidianFileName: String?,
    val lastSyncedHash: String?,
    val lastSyncedModifiedMs: Long,
    val updatedAtMs: Long,
    val provenance: String,
    val hasConflict: Boolean,
    val unknownFrontmatterJson: String
)

fun TradeRecord.toEntity(): TradeEntity = TradeEntity(
    id = id,
    symbol = symbol,
    date = date,
    assetClass = assetClass,
    tradeType = tradeType,
    direction = direction.name,
    session = session,
    strategy = strategy,
    followedPlan = followedPlan,
    account = account,
    tagsJson = JsonCodec.listToJson(tags),
    entryPrice = entryPrice,
    exitPrice = exitPrice,
    stopLoss = stopLoss,
    stopLossUnit = stopLossUnit.name,
    target = target,
    pnl = pnl,
    sizeQty = sizeQty,
    plannedRr = plannedRr,
    realizedRr = realizedRr,
    entryTime = entryTime,
    exitTime = exitTime,
    timezone = timezone,
    mae = mae,
    mfe = mfe,
    maeR = maeR,
    mfeR = mfeR,
    tradeNumber = tradeNumber,
    movedToBe = movedToBe,
    beImpact = beImpact.name,
    postLossEntry = postLossEntry,
    resultOverride = resultOverride?.name,
    grade = grade?.name,
    playbookJson = JsonCodec.listToJson(playbook),
    confluencesJson = JsonCodec.listToJson(confluences),
    confirmationsJson = JsonCodec.listToJson(confirmations),
    bonusJson = JsonCodec.listToJson(bonus),
    liquidityTargetJson = JsonCodec.listToJson(liquidityTarget),
    mistakesJson = JsonCodec.listToJson(mistakes),
    positiveEmotionsJson = JsonCodec.listToJson(positiveEmotions),
    negativeEmotionsJson = JsonCodec.listToJson(negativeEmotions),
    chartAttachmentsJson = JsonCodec.listToJson(chartAttachments),
    backupChartUrlsJson = JsonCodec.listToJson(backupChartUrls),
    notesMarkdown = notesMarkdown,
    partialsSummary = partialsSummary,
    isDraft = isDraft,
    isDemo = isDemo,
    isDeleted = isDeleted,
    obsidianRelativePath = obsidianRelativePath,
    obsidianFileName = obsidianFileName,
    lastSyncedHash = lastSyncedHash,
    lastSyncedModifiedMs = lastSyncedModifiedMs,
    updatedAtMs = updatedAtMs,
    provenance = provenance.name,
    hasConflict = hasConflict,
    unknownFrontmatterJson = JsonCodec.mapToJson(unknownFrontmatter)
)

fun TradeEntity.toModel(): TradeRecord = TradeRecord(
    id = id,
    symbol = symbol,
    date = date,
    assetClass = assetClass,
    tradeType = tradeType,
    direction = runCatching { TradeDirection.valueOf(direction) }.getOrDefault(TradeDirection.LONG),
    session = session,
    strategy = strategy,
    followedPlan = followedPlan,
    account = account,
    tags = JsonCodec.jsonToList(tagsJson),
    entryPrice = entryPrice,
    exitPrice = exitPrice,
    stopLoss = stopLoss,
    stopLossUnit = runCatching { StopLossUnit.valueOf(stopLossUnit) }.getOrDefault(StopLossUnit.POINTS),
    target = target,
    pnl = pnl,
    sizeQty = sizeQty,
    plannedRr = plannedRr,
    realizedRr = realizedRr,
    entryTime = entryTime,
    exitTime = exitTime,
    timezone = timezone,
    mae = mae,
    mfe = mfe,
    maeR = maeR,
    mfeR = mfeR,
    tradeNumber = tradeNumber,
    movedToBe = movedToBe,
    beImpact = runCatching { BeImpact.valueOf(beImpact) }.getOrDefault(BeImpact.NA),
    postLossEntry = postLossEntry,
    resultOverride = resultOverride?.let { runCatching { TradeResult.valueOf(it) }.getOrNull() },
    grade = grade?.let { runCatching { ExecutionGrade.valueOf(it) }.getOrNull() },
    playbook = JsonCodec.jsonToList(playbookJson),
    confluences = JsonCodec.jsonToList(confluencesJson),
    confirmations = JsonCodec.jsonToList(confirmationsJson),
    bonus = JsonCodec.jsonToList(bonusJson),
    liquidityTarget = JsonCodec.jsonToList(liquidityTargetJson),
    mistakes = JsonCodec.jsonToList(mistakesJson),
    positiveEmotions = JsonCodec.jsonToList(positiveEmotionsJson),
    negativeEmotions = JsonCodec.jsonToList(negativeEmotionsJson),
    chartAttachments = JsonCodec.jsonToList(chartAttachmentsJson),
    backupChartUrls = JsonCodec.jsonToList(backupChartUrlsJson),
    notesMarkdown = notesMarkdown,
    partialsSummary = partialsSummary,
    isDraft = isDraft,
    isDemo = isDemo,
    isDeleted = isDeleted,
    obsidianRelativePath = obsidianRelativePath,
    obsidianFileName = obsidianFileName,
    lastSyncedHash = lastSyncedHash,
    lastSyncedModifiedMs = lastSyncedModifiedMs,
    updatedAtMs = updatedAtMs,
    provenance = runCatching { SyncProvenance.valueOf(provenance) }.getOrDefault(SyncProvenance.LOCAL),
    hasConflict = hasConflict,
    unknownFrontmatter = JsonCodec.jsonToMap(unknownFrontmatterJson)
)

@Entity(tableName = "trading_settings")
data class SettingsEntity(
    @PrimaryKey val id: String = "default",
    val breakevenThreshold: Double,
    val accountName: String,
    val accountSize: Double,
    val riskPerTradeUsd: Double,
    val profitTargetUsd: Double,
    val maxDailyLossUsd: Double,
    val maxDrawdownUsd: Double,
    val consistencyCapPct: Double,
    val minComboSample: Int,
    val maxTradesPerDay: Int,
    val defaultSymbol: String,
    val defaultStrategy: String,
    val defaultSession: String,
    val defaultTimezone: String,
    val updatedAtMs: Long,
    val obsidianPath: String,
    val lastSyncedHash: String?,
    val unknownFrontmatterJson: String
)

fun TradingSettings.toEntity(): SettingsEntity = SettingsEntity(
    id = id,
    breakevenThreshold = breakevenThreshold,
    accountName = accountName,
    accountSize = accountSize,
    riskPerTradeUsd = riskPerTradeUsd,
    profitTargetUsd = profitTargetUsd,
    maxDailyLossUsd = maxDailyLossUsd,
    maxDrawdownUsd = maxDrawdownUsd,
    consistencyCapPct = consistencyCapPct,
    minComboSample = minComboSample,
    maxTradesPerDay = maxTradesPerDay,
    defaultSymbol = defaultSymbol,
    defaultStrategy = defaultStrategy,
    defaultSession = defaultSession,
    defaultTimezone = defaultTimezone,
    updatedAtMs = updatedAtMs,
    obsidianPath = obsidianPath,
    lastSyncedHash = lastSyncedHash,
    unknownFrontmatterJson = JsonCodec.mapToJson(unknownFrontmatter)
)

fun SettingsEntity.toModel(): TradingSettings = TradingSettings(
    id = id,
    breakevenThreshold = breakevenThreshold,
    accountName = accountName,
    accountSize = accountSize,
    riskPerTradeUsd = riskPerTradeUsd,
    profitTargetUsd = profitTargetUsd,
    maxDailyLossUsd = maxDailyLossUsd,
    maxDrawdownUsd = maxDrawdownUsd,
    consistencyCapPct = consistencyCapPct,
    minComboSample = minComboSample,
    maxTradesPerDay = maxTradesPerDay,
    defaultSymbol = defaultSymbol,
    defaultStrategy = defaultStrategy,
    defaultSession = defaultSession,
    defaultTimezone = defaultTimezone,
    updatedAtMs = updatedAtMs,
    obsidianPath = obsidianPath,
    lastSyncedHash = lastSyncedHash,
    unknownFrontmatter = JsonCodec.jsonToMap(unknownFrontmatterJson)
)

@Entity(tableName = "weekly_reviews")
data class WeeklyReviewEntity(
    @PrimaryKey val id: String,
    val title: String,
    val weekStart: String,
    val weekEnd: String,
    val bodyMarkdown: String,
    val keyLesson: String,
    val focusNextWeek: String,
    val disciplineScore: Int,
    val isDemo: Boolean,
    val isDeleted: Boolean,
    val obsidianRelativePath: String?,
    val lastSyncedHash: String?,
    val updatedAtMs: Long,
    val unknownFrontmatterJson: String
)

fun WeeklyReview.toEntity(): WeeklyReviewEntity = WeeklyReviewEntity(
    id = id,
    title = title,
    weekStart = weekStart,
    weekEnd = weekEnd,
    bodyMarkdown = bodyMarkdown,
    keyLesson = keyLesson,
    focusNextWeek = focusNextWeek,
    disciplineScore = disciplineScore,
    isDemo = isDemo,
    isDeleted = isDeleted,
    obsidianRelativePath = obsidianRelativePath,
    lastSyncedHash = lastSyncedHash,
    updatedAtMs = updatedAtMs,
    unknownFrontmatterJson = JsonCodec.mapToJson(unknownFrontmatter)
)

fun WeeklyReviewEntity.toModel(): WeeklyReview = WeeklyReview(
    id = id,
    title = title,
    weekStart = weekStart,
    weekEnd = weekEnd,
    bodyMarkdown = bodyMarkdown,
    keyLesson = keyLesson,
    focusNextWeek = focusNextWeek,
    disciplineScore = disciplineScore,
    isDemo = isDemo,
    isDeleted = isDeleted,
    obsidianRelativePath = obsidianRelativePath,
    lastSyncedHash = lastSyncedHash,
    updatedAtMs = updatedAtMs,
    unknownFrontmatter = JsonCodec.jsonToMap(unknownFrontmatterJson)
)

@Entity(tableName = "strategy_docs")
data class StrategyDocEntity(
    @PrimaryKey val docKey: String,
    val title: String,
    val bodyMarkdown: String,
    val obsidianPath: String,
    val lastSyncedHash: String?,
    val updatedAtMs: Long,
    val frontmatterExtrasJson: String
)

fun StrategyDoc.toEntity(): StrategyDocEntity = StrategyDocEntity(
    docKey = docKey,
    title = title,
    bodyMarkdown = bodyMarkdown,
    obsidianPath = obsidianPath,
    lastSyncedHash = lastSyncedHash,
    updatedAtMs = updatedAtMs,
    frontmatterExtrasJson = JsonCodec.mapToJson(frontmatterExtras)
)

fun StrategyDocEntity.toModel(): StrategyDoc = StrategyDoc(
    docKey = docKey,
    title = title,
    bodyMarkdown = bodyMarkdown,
    obsidianPath = obsidianPath,
    lastSyncedHash = lastSyncedHash,
    updatedAtMs = updatedAtMs,
    frontmatterExtras = JsonCodec.jsonToMap(frontmatterExtrasJson)
)

@Entity(tableName = "approval_queue")
data class ApprovalQueueEntity(
    @PrimaryKey val id: String,
    val gateType: String,
    val entityType: String,
    val entityId: String,
    val title: String,
    val summary: String,
    val obsidianPath: String?,
    val localPayloadJson: String?,
    val obsidianRawContent: String?,
    val diffPreviewJson: String,
    val createdAtMs: Long,
    val resolved: Boolean
)

fun ApprovalQueueItem.toEntity(): ApprovalQueueEntity = ApprovalQueueEntity(
    id = id,
    gateType = gateType.name,
    entityType = entityType,
    entityId = entityId,
    title = title,
    summary = summary,
    obsidianPath = obsidianPath,
    localPayloadJson = localPayloadJson,
    obsidianRawContent = obsidianRawContent,
    diffPreviewJson = JsonCodec.diffsToJson(diffPreview),
    createdAtMs = createdAtMs,
    resolved = resolved
)

fun ApprovalQueueEntity.toModel(): ApprovalQueueItem = ApprovalQueueItem(
    id = id,
    gateType = runCatching { ApprovalGateType.valueOf(gateType) }.getOrDefault(ApprovalGateType.THREE_WAY_CONFLICT),
    entityType = entityType,
    entityId = entityId,
    title = title,
    summary = summary,
    obsidianPath = obsidianPath,
    localPayloadJson = localPayloadJson,
    obsidianRawContent = obsidianRawContent,
    diffPreview = JsonCodec.jsonToDiffs(diffPreviewJson),
    createdAtMs = createdAtMs,
    resolved = resolved
)
