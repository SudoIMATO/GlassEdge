package com.example.core.model

import androidx.compose.runtime.Immutable
import java.util.UUID

enum class TradeDirection(val label: String) {
    LONG("Long"),
    SHORT("Short");

    companion object {
        fun fromString(raw: String?): TradeDirection =
            if (raw.equals("Short", ignoreCase = true)) SHORT else LONG
    }
}

enum class TradeResult(val label: String) {
    WIN("WIN"),
    LOSS("LOSS"),
    BE("BE");

    companion object {
        fun fromString(raw: String?): TradeResult? = when (raw?.trim()?.uppercase()) {
            "WIN", "W" -> WIN
            "LOSS", "L" -> LOSS
            "BE", "BREAKEVEN", "BREAK-EVEN" -> BE
            else -> null
        }
    }
}

enum class ExecutionGrade(val label: String, val rank: Int) {
    A_PLUS("A+", 5),
    A("A", 4),
    B("B", 3),
    C("C", 2),
    F("F", 1);

    companion object {
        fun fromString(raw: String?): ExecutionGrade? = when (raw?.trim()?.uppercase()) {
            "A+" -> A_PLUS
            "A" -> A
            "B" -> B
            "C" -> C
            "F" -> F
            else -> null
        }
    }
}

enum class BeImpact(val label: String) {
    SAVED("Saved"),
    COST("Cost"),
    NA("N/A");

    companion object {
        fun fromString(raw: String?): BeImpact = when (raw?.trim()?.lowercase()) {
            "saved" -> SAVED
            "cost" -> COST
            else -> NA
        }
    }
}

enum class StopLossUnit(val label: String) {
    POINTS("Points"),
    PRICE("Price")
}

enum class GlassThemeId(val displayName: String, val subtitle: String) {
    OBSIDIAN_AMOLED("Obsidian AMOLED", "Pure black & deep violet prism"),
    MIDNIGHT_PRISM("Midnight Prism", "Indigo glass with cyan refraction"),
    EMERALD_VAULT("Emerald Vault", "Deep jade smoked glass"),
    GRAPHITE_SMOKED("Graphite Smoked", "Monochrome silver specular")
}

enum class MotionMode(val displayName: String, val description: String) {
    FULL_LIQUID("Full Liquid", "Continuous ambient orbs, shimmer & waves"),
    BALANCED("Balanced", "Hero glass & interactions animated"),
    BATTERY_SAVER("Battery Saver", "Static smoked glass, minimal GPU load")
}

enum class SyncProvenance(val label: String) {
    LOCAL("Local"),
    GOOGLE_DRIVE("Google Drive"),
    OBSIDIAN("Obsidian"),
    SYNCED_ALL("Synced"),
    CONFLICT("Conflict")
}

enum class ApprovalGateType {
    EMPTY_OBSIDIAN_INIT,
    BLANK_OR_CORRUPTED_FILE,
    MISSING_REMOTE_FILE,
    THREE_WAY_CONFLICT,
    SYNC_CONFLICT_FILE
}

enum class TradesViewMode(val label: String) {
    ALL("All Trades"),
    BY_GRADE("By Grade"),
    BY_DIRECTION("By Direction"),
    BY_WEEKDAY("By Weekday"),
    BY_ENTRY_HOUR("By Entry Hour"),
    BY_HOLD_TIME("By Hold Time"),
    BY_PLAYBOOK("By Playbook"),
    WINS("Wins"),
    LOSSES("Losses"),
    BREAK_EVEN("Break-Even"),
    NEEDS_REVIEW("Needs Review"),
    CHART_GALLERY("Chart Gallery"),
    A_PLUS_LIBRARY("A+ Playbook Library"),
    MISTAKE_AUDIT("Mistake & Violation Audit")
}

@Immutable
data class TradeRecord(
    val id: String = UUID.randomUUID().toString(),
    val symbol: String = "NAS100",
    val date: String = "2026-12-25", // YYYY-MM-DD
    val assetClass: String = "Futures",
    val tradeType: String = "Day Trade",
    val direction: TradeDirection = TradeDirection.LONG,
    val session: String = "NY AM",
    val strategy: String = "PO3 + LRL",
    val followedPlan: Boolean? = true,
    val account: String = "FundedNext Eval 1",
    val tags: List<String> = listOf("trade"),
    val entryPrice: Double? = null,
    val exitPrice: Double? = null,
    val stopLoss: Double? = null,
    val stopLossUnit: StopLossUnit = StopLossUnit.POINTS,
    val target: Double? = null,
    val pnl: Double = 0.0,
    val sizeQty: Double? = 1.0,
    val plannedRr: Double = 1.0,
    val realizedRr: Double? = null,
    val entryTime: String = "09:35:00", // HH:MM:SS
    val exitTime: String = "09:50:00",  // HH:MM:SS
    val timezone: String = "New York (UTC-5)",
    val mae: Double? = null,
    val mfe: Double? = null,
    val maeR: Double? = null,
    val mfeR: Double? = null,
    val tradeNumber: Int = 1,
    val movedToBe: Boolean = false,
    val beImpact: BeImpact = BeImpact.NA,
    val postLossEntry: Boolean = false,
    val resultOverride: TradeResult? = null,
    val grade: ExecutionGrade? = null,
    val playbook: List<String> = emptyList(),
    val confluences: List<String> = emptyList(),     // HTF
    val confirmations: List<String> = emptyList(),   // CONF
    val bonus: List<String> = emptyList(),           // BONUS
    val liquidityTarget: List<String> = emptyList(), // LIQ
    val mistakes: List<String> = emptyList(),
    val positiveEmotions: List<String> = emptyList(),
    val negativeEmotions: List<String> = emptyList(),
    val chartAttachments: List<String> = emptyList(), // e.g., ["trade-20261225-entry.webp"]
    val backupChartUrls: List<String> = emptyList(),
    val notesMarkdown: String = "",
    val partialsSummary: String = "",
    val isDraft: Boolean = false,
    val isDemo: Boolean = false,
    val isDeleted: Boolean = false,
    // Sync metadata
    val obsidianRelativePath: String? = null,
    val obsidianFileName: String? = null,
    val lastSyncedHash: String? = null,
    val lastSyncedModifiedMs: Long = 0L,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val provenance: SyncProvenance = SyncProvenance.LOCAL,
    val hasConflict: Boolean = false,
    // Preserved unknown YAML keys on round-trip
    val unknownFrontmatter: Map<String, String> = emptyMap()
) {
    val needsReview: Boolean
        get() = isDraft || grade == null || followedPlan == null ||
            (positiveEmotions.isEmpty() && negativeEmotions.isEmpty()) ||
            notesMarkdown.isBlank() || chartAttachments.isEmpty()
}

@Immutable
data class TradingSettings(
    val id: String = "default",
    val breakevenThreshold: Double = 2.0,
    val accountName: String = "FundedNext Eval 1",
    val accountSize: Double = 5000.0,
    val riskPerTradeUsd: Double = 20.0,
    val profitTargetUsd: Double = 400.0,
    val maxDailyLossUsd: Double = 250.0,
    val maxDrawdownUsd: Double = 500.0,
    val consistencyCapPct: Double = 40.0,
    val minComboSample: Int = 2,
    val maxTradesPerDay: Int = 1,
    val defaultSymbol: String = "NAS100",
    val defaultStrategy: String = "PO3 + LRL",
    val defaultSession: String = "NY AM",
    val defaultTimezone: String = "New York (UTC-5)",
    val updatedAtMs: Long = System.currentTimeMillis(),
    val obsidianPath: String = "02 - Trading/Trading Settings.md",
    val lastSyncedHash: String? = null,
    val unknownFrontmatter: Map<String, String> = emptyMap()
)

@Immutable
data class WeeklyReview(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val weekStart: String = "", // YYYY-MM-DD
    val weekEnd: String = "",   // YYYY-MM-DD
    val bodyMarkdown: String = "",
    val keyLesson: String = "",
    val focusNextWeek: String = "",
    val disciplineScore: Int = 8,
    val isDemo: Boolean = false,
    val isDeleted: Boolean = false,
    val obsidianRelativePath: String? = null,
    val lastSyncedHash: String? = null,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val unknownFrontmatter: Map<String, String> = emptyMap()
)

@Immutable
data class StrategyDoc(
    val docKey: String, // "rules" or "setups"
    val title: String,
    val bodyMarkdown: String,
    val obsidianPath: String,
    val lastSyncedHash: String? = null,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val frontmatterExtras: Map<String, String> = emptyMap()
)

@Immutable
data class ApprovalQueueItem(
    val id: String = UUID.randomUUID().toString(),
    val gateType: ApprovalGateType,
    val entityType: String, // "trade", "settings", "rules", "setups", "review", "vault"
    val entityId: String,
    val title: String,
    val summary: String,
    val obsidianPath: String? = null,
    val localPayloadJson: String? = null,
    val obsidianRawContent: String? = null,
    val diffPreview: List<FieldDiff> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis(),
    val resolved: Boolean = false
)

@Immutable
data class FieldDiff(
    val fieldName: String,
    val localValue: String,
    val obsidianValue: String
)

@Immutable
data class AppPreferences(
    val onboardingCompleted: Boolean = false,
    val themeId: GlassThemeId = GlassThemeId.OBSIDIAN_AMOLED,
    val motionMode: MotionMode = MotionMode.FULL_LIQUID,
    val blurIntensity: Float = 0.8f,
    val specularIntensity: Float = 0.72f,
    val orbSpeed: Float = 0.65f,
    val aliasNormalizationEnabled: Boolean = true,
    val autoSyncEnabled: Boolean = true,
    val exportMarkdownReports: Boolean = false,
    val obsidianReadOnly: Boolean = false,
    val obsidianTreeUri: String? = null,
    val obsidianFolderName: String? = null,
    val googleAccountEmail: String? = null,
    val googleAccountName: String? = null,
    val googleDriveFolderId: String? = null,
    val lastObsidianSyncMs: Long = 0L,
    val lastDriveSyncMs: Long = 0L,
    val checklistDate: String = "",
    val checkedRuleIndices: Set<Int> = emptySet()
)

@Immutable
data class SyncStatusState(
    val driveConnected: Boolean = false,
    val driveSyncing: Boolean = false,
    val driveLastError: String? = null,
    val obsidianConnected: Boolean = false,
    val obsidianReadOnly: Boolean = false,
    val obsidianSyncing: Boolean = false,
    val obsidianLastError: String? = null,
    val pendingApprovalCount: Int = 0,
    val lastMessage: String? = null
)

object TaxonomyDefaults {
    val sessions = listOf("NY AM", "London", "NY PM", "Asia", "No session")
    val playbooks = listOf(
        "15M Pullback", "5M Continuation", "15M Continuation",
        "Daily", "Reversal", "Continuation", "Retracement", "Manipulation"
    )
    val confluences = listOf(
        "Daily FVG", "4H FVG", "1H FVG", "30M IFVG", "15M FVG", "5M FVG", "FVG",
        "liquidity sweep of 8:30 AM low", "liquidity sweep of 8:30 AM high",
        "Liquidity sweep", "Order block", "Breaker", "Equilibrium", "Imbalance"
    )
    val confirmations = listOf(
        "iFVG", "Break LRL", "Market structure shift", "Retest", "Rejection"
    )
    val bonus = listOf("SMT", "CISD", "Displacement")
    val liquidityTargets = listOf(
        "15FVG", "DAILY FVG", "1H FVG", "30M FVG", "4H FVG",
        "London high", "ASIA high", "DATA HIGH 8:30 OPEN",
        "REQH", "REQL", "Equal highs", "Equal lows",
        "Major high", "Major low", "Session liquidity"
    )
    val mistakes = listOf(
        "Chased entry", "No LRL", "Liquidity already swept", "Early exit",
        "Overtraded", "Counter-trend", "Entered before 8:30 sweep",
        "Ignored opposing 15M FVG"
    )
    val positiveEmotions = listOf(
        "Patient", "Disciplined", "Focused", "Calm",
        "Confident", "Rule-Following", "Selective", "Prepared"
    )
    val negativeEmotions = listOf(
        "Fomo", "Revenge", "Overconfident", "Impatient", "Fearful",
        "Greedy", "Distracted", "Frustrated", "Anxious", "Not Sure"
    )
    val defaultPreTradeChecklist = listOf(
        "Inside NY AM Killzone (08:30–11:30 EST) & no red-folder news in 5 min",
        "Daily & 1H/15M bias aligned with clear draw on liquidity",
        "Liquidity sweep confirmed (8:30 high/low, London, Asia, or REQH/REQL)",
        "PO3 manipulation phase completed cleanly before entry",
        "Entry trigger printed: iFVG / Break LRL / MSS on execution TF",
        "Fixed risk <= \$20 (or account limit) and Trade #1 of the day",
        "1:1 RR target clears before major opposing HTF FVG",
        "Mindset calm, patient, zero FOMO or urge to recover prior loss"
    )
    val nonNegotiableRules = listOf(
        "Max 1 trade per day during evaluation unless explicitly waived by weekly review.",
        "Only execute inside the NY AM window (08:30–11:30 EST) on NAS100.",
        "Never enter before the 8:30 AM data liquidity sweep or session sweep resolves.",
        "Risk fixed dollar amount per trade (\$20 default); never widen stop loss.",
        "Require minimum 1 HTF confluence + 1 confirmation trigger before clicking.",
        "No moving to Break-Even prematurely unless structure clearly invalidates.",
        "Log every trade with entry screenshot, emotions, grade, and MFE/MAE in R.",
        "Accept losses immediately — zero revenge trading or re-entries after tilt.",
        "Respect the 40% FundedNext consistency rule; prioritize steady A/A+ setups."
    )
    val standDownTriggers = listOf(
        "2 consecutive losing days or hitting daily loss threshold",
        "FOMO, frustration, revenge urge, or sleep deprivation",
        "Major unscheduled macro shock or abnormal spread/slippage",
        "Missed the clean PO3 manipulation & expansion — wait for tomorrow"
    )
}
