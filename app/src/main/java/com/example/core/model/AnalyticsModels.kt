package com.example.core.model

import androidx.compose.runtime.Immutable

@Immutable
data class CoreMetrics(
    val totalTrades: Int = 0,
    val wins: Int = 0,
    val losses: Int = 0,
    val breakEvens: Int = 0,
    val exBeWinRate: Double? = null, // 0..100, null if W+L == 0
    val strictWinRate: Double = 0.0,
    val netPnl: Double = 0.0,
    val grossProfit: Double = 0.0,
    val grossLoss: Double = 0.0,
    val profitFactor: Double? = null, // null = ∞ when loss == 0 && profit > 0
    val avgWinUsd: Double = 0.0,
    val avgLossUsd: Double = 0.0,
    val avgWinR: Double = 0.0,
    val avgLossR: Double = 0.0,
    val avgR: Double = 0.0,
    val expectancyUsd: Double = 0.0,
    val avgHoldMin: Double = 0.0,
    val planAdherencePct: Double = 0.0,
    val trade1CompliancePct: Double = 0.0,
    val currentStreakLabel: String = "—",
    val currentStreakCount: Int = 0,
    val currentStreakType: TradeResult? = null,
    val maxWinStreak: Int = 0,
    val maxLossStreak: Int = 0,
    val needsReviewCount: Int = 0
)

@Immutable
data class EquityPoint(
    val index: Int,
    val label: String,
    val date: String,
    val actualEquity: Double,
    val planFollowedEquity: Double,
    val tradePnl: Double
)

@Immutable
data class DrawdownPoint(
    val index: Int,
    val label: String,
    val drawdownUsd: Double
)

@Immutable
data class RollingEdgePoint(
    val index: Int,
    val label: String,
    val wr5: Double?,
    val wr10: Double?
)

@Immutable
data class SimulatedRrRow(
    val targetR: Double,
    val wins: Int,
    val losses: Int,
    val winRate: Double,
    val netR: Double,
    val netUsd: Double,
    val expectancyR: Double,
    val sampleCount: Int,
    val totalCount: Int,
    val movedToBeCount: Int
)

@Immutable
data class CharterAudit(
    val trade1Count: Int = 0,
    val trade1NetPnl: Double = 0.0,
    val trade1Wr: Double? = null,
    val trade2PlusCount: Int = 0,
    val trade2PlusNetPnl: Double = 0.0,
    val trade2PlusWr: Double? = null
)

@Immutable
data class TiltRow(
    val condition: String,
    val count: Int,
    val wins: Int,
    val losses: Int,
    val winRate: Double?,
    val netPnl: Double,
    val avgR: Double
)

@Immutable
data class DataHygieneIssue(
    val tradeId: String,
    val title: String,
    val date: String,
    val issues: List<String>
)

@Immutable
data class RiskLabMetrics(
    val targetProgressUsd: Double = 0.0,
    val targetUsd: Double = 400.0,
    val targetProgressPct: Double = 0.0,
    val worstDayPnl: Double = 0.0,
    val maxDailyLossUsd: Double = 250.0,
    val maxDrawdownObserved: Double = 0.0,
    val maxDrawdownLimit: Double = 500.0,
    val drawdownBufferLeft: Double = 500.0,
    val bestDayPnl: Double = 0.0,
    val consistencyScorePct: Double? = null,
    val consistencyCapPct: Double = 40.0,
    val consistencySatisfied: Boolean = false,
    val additionalProfitNeededForConsistency: Double = 0.0,
    val simulatedRrRows: List<SimulatedRrRow> = emptyList(),
    val avgMaeRWin: Double? = null,
    val avgMfeRLossBe: Double? = null,
    val countReached075R: Int = 0,
    val mfeSampleCount: Int = 0,
    val movedToBeCount: Int = 0,
    val beSavedCount: Int = 0,
    val beCostCount: Int = 0,
    val beNetUsdImpact: Double = 0.0,
    val beNetRImpact: Double = 0.0,
    val charterAudit: CharterAudit = CharterAudit(),
    val tiltMatrix: List<TiltRow> = emptyList(),
    val mistakeLeaderboard: List<BucketStat> = emptyList(),
    val negativeEmotionLeaderboard: List<BucketStat> = emptyList(),
    val dataHygieneIssues: List<DataHygieneIssue> = emptyList()
)

@Immutable
data class BucketStat(
    val label: String,
    val category: String = "",
    val count: Int,
    val wins: Int,
    val losses: Int,
    val breakEvens: Int,
    val exBeWinRate: Double?,
    val netPnl: Double,
    val avgR: Double,
    val grossLossSharePct: Double = 0.0
)

@Immutable
data class HeatmapCell(
    val weekdayIndex: Int, // 0=Mon..6=Sun
    val weekdayLabel: String,
    val hour: Int,
    val hourLabel: String,
    val count: Int,
    val netPnl: Double,
    val winRate: Double?
)

enum class ConfidenceLevel(val label: String) {
    EARLY("Early"),
    BUILDING("Building"),
    HIGH("High")
}

@Immutable
data class ConfluenceCombo(
    val key: String,
    val size: Int, // 1, 2, 3, 4, or 0 for exact full-stack
    val factors: List<String>,
    val categories: List<String>, // HTF, CONF, BONUS, LIQ
    val isStructuredModelTriplet: Boolean = false,
    val count: Int,
    val wins: Int,
    val losses: Int,
    val breakEvens: Int,
    val exBeWinRate: Double?,
    val edgeLiftPct: Double?,
    val avgR: Double,
    val expectancyUsd: Double,
    val expectancyR: Double,
    val profitFactor: Double?,
    val netPnl: Double,
    val confidence: ConfidenceLevel
)

@Immutable
data class AblationRow(
    val factor: String,
    val category: String,
    val withCount: Int,
    val withWr: Double?,
    val withAvgR: Double,
    val withoutCount: Int,
    val withoutWr: Double?,
    val withoutAvgR: Double,
    val liftWrPct: Double?
)

@Immutable
data class SynergyCell(
    val rowFactor: String,
    val colFactor: String,
    val count: Int,
    val winRate: Double?,
    val netPnl: Double
)

@Immutable
data class StackSizeStat(
    val stackSizeLabel: String,
    val count: Int,
    val winRate: Double?,
    val netPnl: Double,
    val avgR: Double
)

@Immutable
data class ConfluenceLabReport(
    val effectiveMinSample: Int = 2,
    val earlySampleFallbackActive: Boolean = false,
    val baselineWr: Double? = null,
    val goldenStacks: List<ConfluenceCombo> = emptyList(),
    val trapCombos: List<ConfluenceCombo> = emptyList(),
    val biggestBooster: AblationRow? = null,
    val worstKiller: AblationRow? = null,
    val singles: List<ConfluenceCombo> = emptyList(),
    val pairs: List<ConfluenceCombo> = emptyList(),
    val triplets: List<ConfluenceCombo> = emptyList(),
    val structuredTriplets: List<ConfluenceCombo> = emptyList(),
    val quads: List<ConfluenceCombo> = emptyList(),
    val exactStacks: List<ConfluenceCombo> = emptyList(),
    val ablationRows: List<AblationRow> = emptyList(),
    val stackSizeStats: List<StackSizeStat> = emptyList(),
    val synergyFactors: List<String> = emptyList(),
    val synergyMatrix: List<SynergyCell> = emptyList(),
    val bestThreeStack: ConfluenceCombo? = null
)

@Immutable
data class CalendarDaySummary(
    val date: String,
    val dayOfMonth: Int,
    val pnl: Double,
    val tradeCount: Int,
    val wins: Int,
    val losses: Int,
    val breakEvens: Int,
    val trades: List<TradeRecord>
)

@Immutable
data class CalendarWeekRow(
    val weekIndex: Int,
    val days: List<CalendarDaySummary?>, // length 7, Mon..Sun
    val weeklyPnl: Double,
    val tradeCount: Int
)

@Immutable
data class AnalyticsSnapshot(
    val core: CoreMetrics = CoreMetrics(),
    val equityCurve: List<EquityPoint> = emptyList(),
    val drawdownCurve: List<DrawdownPoint> = emptyList(),
    val rollingEdge: List<RollingEdgePoint> = emptyList(),
    val riskLab: RiskLabMetrics = RiskLabMetrics(),
    val byStrategy: List<BucketStat> = emptyList(),
    val byPlaybook: List<BucketStat> = emptyList(),
    val byTradeType: List<BucketStat> = emptyList(),
    val byDirection: List<BucketStat> = emptyList(),
    val byGrade: List<BucketStat> = emptyList(),
    val bySession: List<BucketStat> = emptyList(),
    val byKillzone: List<BucketStat> = emptyList(),
    val byHoldBucket: List<BucketStat> = emptyList(),
    val byFactor: List<BucketStat> = emptyList(),
    val byPositiveEmotion: List<BucketStat> = emptyList(),
    val byNegativeEmotion: List<BucketStat> = emptyList(),
    val hourWeekdayMatrix: List<HeatmapCell> = emptyList(),
    val confluenceLab: ConfluenceLabReport = ConfluenceLabReport(),
    val activeDisciplineDeltaUsd: Double = 0.0,
    val planFollowedEquityFinal: Double = 0.0
)
