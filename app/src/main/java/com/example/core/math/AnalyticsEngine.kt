package com.example.core.math

import com.example.core.model.*
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.max

object AnalyticsEngine {

    private val weekdayLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    private val holdBucketOrder = listOf("< 5 min", "5–15 min", "15–60 min", "60+ min")
    private val killzoneOrder = listOf(
        "Pre-NY/London 00:00-08:29",
        "NY Pre-Open 08:30-09:29",
        "NY Equity Open 09:30-09:59",
        "NY AM Mid 10:00-11:29",
        "Post-NY AM 11:30+"
    )

    fun computeFullSnapshot(
        allTrades: List<TradeRecord>,
        settings: TradingSettings,
        aliasNormalization: Boolean
    ): AnalyticsSnapshot {
        val activeTrades = allTrades.filter { !it.isDeleted }
            .sortedWith(compareBy({ it.date }, { TradeCalculator.formatTimeQuoted(it.entryTime) }))

        val core = computeCoreMetrics(activeTrades, settings)
        val (equityCurve, drawdownCurve, maxDdObserved) = computeCurves(activeTrades, settings)
        val rollingEdge = computeRollingEdge(activeTrades, settings)
        val riskLab = computeRiskLab(activeTrades, settings, core, maxDdObserved)
        val confluenceLab = ConfluenceLabEngine.compute(activeTrades, settings, aliasNormalization)

        val byStrategy = computeBuckets(activeTrades, settings) { listOf(it.strategy.ifBlank { "Unspecified" }) }
        val byPlaybook = computeBuckets(activeTrades, settings) { it.playbook.ifEmpty { listOf("Unassigned") } }
        val byTradeType = computeBuckets(activeTrades, settings) { listOf(it.tradeType.ifBlank { "Day Trade" }) }
        val byDirection = computeBuckets(activeTrades, settings) { listOf(it.direction.label) }
        val byGrade = computeBuckets(activeTrades, settings) { listOf(it.grade?.label ?: "Ungraded") }
            .sortedByDescending { label ->
                when (label.label) {
                    "A+" -> 5; "A" -> 4; "B" -> 3; "C" -> 2; "F" -> 1; else -> 0
                }
            }
        val bySession = computeBuckets(activeTrades, settings) { listOf(it.session.ifBlank { "No session" }) }
        val byKillzone = computeBuckets(activeTrades, settings) { listOf(TradeCalculator.computeNyKillzone(it.entryTime)) }
            .sortedBy { stat -> killzoneOrder.indexOf(stat.label).takeIf { it >= 0 } ?: 99 }
        val byHoldBucket = computeBuckets(activeTrades, settings) {
            listOf(TradeCalculator.computeHoldBucket(TradeCalculator.computeHoldTimeMinutes(it.entryTime, it.exitTime)))
        }.sortedBy { stat -> holdBucketOrder.indexOf(stat.label).takeIf { it >= 0 } ?: 99 }

        val byFactor = computeFactorBuckets(activeTrades, settings, aliasNormalization)
        val byPositiveEmotion = computeBuckets(activeTrades, settings) { it.positiveEmotions }
        val byNegativeEmotion = computeBuckets(activeTrades, settings) { it.negativeEmotions }
        val heatmap = computeHourWeekdayHeatmap(activeTrades, settings)

        val lastEquity = equityCurve.lastOrNull()
        val planFinal = lastEquity?.planFollowedEquity ?: 0.0
        val disciplineDelta = planFinal - (lastEquity?.actualEquity ?: 0.0)

        return AnalyticsSnapshot(
            core = core,
            equityCurve = equityCurve,
            drawdownCurve = drawdownCurve,
            rollingEdge = rollingEdge,
            riskLab = riskLab,
            byStrategy = byStrategy,
            byPlaybook = byPlaybook,
            byTradeType = byTradeType,
            byDirection = byDirection,
            byGrade = byGrade,
            bySession = bySession,
            byKillzone = byKillzone,
            byHoldBucket = byHoldBucket,
            byFactor = byFactor,
            byPositiveEmotion = byPositiveEmotion,
            byNegativeEmotion = byNegativeEmotion,
            hourWeekdayMatrix = heatmap,
            confluenceLab = confluenceLab,
            activeDisciplineDeltaUsd = disciplineDelta,
            planFollowedEquityFinal = planFinal
        )
    }

    fun computeCoreMetrics(trades: List<TradeRecord>, settings: TradingSettings): CoreMetrics {
        if (trades.isEmpty()) return CoreMetrics()
        val sorted = trades.sortedWith(compareBy({ it.date }, { TradeCalculator.formatTimeQuoted(it.entryTime) }))
        var wins = 0; var losses = 0; var bes = 0
        var grossProfit = 0.0; var grossLoss = 0.0
        var winUsdSum = 0.0; var lossUsdSum = 0.0
        var winRSum = 0.0; var lossRSum = 0.0
        var totalR = 0.0; var totalHold = 0L
        var planFollowedCount = 0; var trade1Count = 0
        var reviewCount = 0

        var maxWinStreak = 0; var maxLossStreak = 0
        var runningWin = 0; var runningLoss = 0
        var lastResult: TradeResult? = null
        var curCount = 0

        sorted.forEach { t ->
            val res = TradeCalculator.computeResult(t, settings)
            val r = TradeCalculator.computeRealizedRr(t, settings)
            totalR += r
            totalHold += TradeCalculator.computeHoldTimeMinutes(t.entryTime, t.exitTime)
            if (t.followedPlan == true) planFollowedCount++
            if (t.tradeNumber <= settings.maxTradesPerDay) trade1Count++
            if (t.needsReview) reviewCount++

            when (res) {
                TradeResult.WIN -> {
                    wins++
                    grossProfit += t.pnl
                    winUsdSum += t.pnl
                    winRSum += r
                    runningWin++; runningLoss = 0
                    if (runningWin > maxWinStreak) maxWinStreak = runningWin
                    curCount = if (lastResult == TradeResult.WIN) curCount + 1 else 1
                    lastResult = TradeResult.WIN
                }
                TradeResult.LOSS -> {
                    losses++
                    grossLoss += t.pnl
                    lossUsdSum += t.pnl
                    lossRSum += r
                    runningLoss++; runningWin = 0
                    if (runningLoss > maxLossStreak) maxLossStreak = runningLoss
                    curCount = if (lastResult == TradeResult.LOSS) curCount + 1 else 1
                    lastResult = TradeResult.LOSS
                }
                TradeResult.BE -> {
                    bes++
                    if (t.pnl > 0) grossProfit += t.pnl else grossLoss += t.pnl
                    curCount = if (lastResult == TradeResult.BE) curCount + 1 else 1
                    lastResult = TradeResult.BE
                }
            }
        }

        val total = sorted.size
        val netPnl = sorted.sumOf { it.pnl }
        val exBeDenom = wins + losses
        val exBeWr = if (exBeDenom > 0) (wins.toDouble() / exBeDenom) * 100.0 else null
        val strictWr = (wins.toDouble() / total) * 100.0
        val pf = when {
            abs(grossLoss) > 0.0001 -> grossProfit / abs(grossLoss)
            grossProfit > 0.0 -> null // ∞
            else -> 0.0
        }
        val streakLabel = when (lastResult) {
            TradeResult.WIN -> "${curCount}W"
            TradeResult.LOSS -> "${curCount}L"
            TradeResult.BE -> "${curCount}BE"
            null -> "—"
        }

        return CoreMetrics(
            totalTrades = total,
            wins = wins,
            losses = losses,
            breakEvens = bes,
            exBeWinRate = exBeWr,
            strictWinRate = strictWr,
            netPnl = netPnl,
            grossProfit = grossProfit,
            grossLoss = grossLoss,
            profitFactor = pf,
            avgWinUsd = if (wins > 0) winUsdSum / wins else 0.0,
            avgLossUsd = if (losses > 0) lossUsdSum / losses else 0.0,
            avgWinR = if (wins > 0) winRSum / wins else 0.0,
            avgLossR = if (losses > 0) lossRSum / losses else 0.0,
            avgR = totalR / total,
            expectancyUsd = netPnl / total,
            avgHoldMin = totalHold.toDouble() / total,
            planAdherencePct = (planFollowedCount.toDouble() / total) * 100.0,
            trade1CompliancePct = (trade1Count.toDouble() / total) * 100.0,
            currentStreakLabel = streakLabel,
            currentStreakCount = curCount,
            currentStreakType = lastResult,
            maxWinStreak = maxWinStreak,
            maxLossStreak = maxLossStreak,
            needsReviewCount = reviewCount
        )
    }

    private fun computeCurves(
        sorted: List<TradeRecord>,
        settings: TradingSettings
    ): Triple<List<EquityPoint>, List<DrawdownPoint>, Double> {
        val eqList = mutableListOf<EquityPoint>()
        val ddList = mutableListOf<DrawdownPoint>()
        var actual = 0.0
        var planOnly = 0.0
        var peak = 0.0
        var maxDd = 0.0

        eqList.add(EquityPoint(0, "Start", sorted.firstOrNull()?.date ?: "", 0.0, 0.0, 0.0))
        ddList.add(DrawdownPoint(0, "Start", 0.0))

        sorted.forEachIndexed { idx, t ->
            actual += t.pnl
            if (TradeCalculator.isPlanCompliant(t, settings)) {
                planOnly += t.pnl
            }
            if (actual > peak) peak = actual
            val dd = actual - peak // <= 0
            if (abs(dd) > maxDd) maxDd = abs(dd)
            val lbl = "#${idx + 1}"
            eqList.add(EquityPoint(idx + 1, lbl, t.date, actual, planOnly, t.pnl))
            ddList.add(DrawdownPoint(idx + 1, lbl, dd))
        }
        return Triple(eqList, ddList, maxDd)
    }

    private fun computeRollingEdge(
        sorted: List<TradeRecord>,
        settings: TradingSettings
    ): List<RollingEdgePoint> {
        if (sorted.isEmpty()) return emptyList()
        return sorted.indices.map { i ->
            val w5 = sorted.subList(max(0, i - 4), i + 1)
            val w10 = sorted.subList(max(0, i - 9), i + 1)
            RollingEdgePoint(
                index = i + 1,
                label = "#${i + 1}",
                wr5 = computeExBeWr(w5, settings),
                wr10 = if (i >= 4) computeExBeWr(w10, settings) else null
            )
        }
    }

    private fun computeRiskLab(
        sorted: List<TradeRecord>,
        settings: TradingSettings,
        core: CoreMetrics,
        maxDdObserved: Double
    ): RiskLabMetrics {
        val dailyPnl = sorted.groupBy { it.date }.mapValues { (_, list) -> list.sumOf { it.pnl } }
        val worstDay = dailyPnl.values.minOrNull()?.coerceAtMost(0.0) ?: 0.0
        val bestDay = dailyPnl.values.maxOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val netPnl = core.netPnl
        val capPct = settings.consistencyCapPct.coerceAtLeast(1.0)
        val capFraction = capPct / 100.0

        val consistencyPct = if (netPnl > 0.0 && bestDay > 0.0) {
            (bestDay / netPnl) * 100.0
        } else null
        val satisfied = consistencyPct != null && consistencyPct <= capPct
        val additionalNeeded = when {
            bestDay <= 0.0 -> 0.0
            netPnl <= 0.0 -> (bestDay / capFraction) - netPnl
            consistencyPct != null && consistencyPct > capPct -> (bestDay / capFraction) - netPnl
            else -> 0.0
        }.coerceAtLeast(0.0)

        // Simulated RR What-If using effective (derived + normalized) MFE-R
        val mfeTrades = sorted.mapNotNull { t ->
            TradeCalculator.effectiveMfeR(t, settings)?.let { t to it }
        }
        val rrTargets = listOf(1.0, 1.25, 1.5, 2.0)
        val simRows = rrTargets.map { target ->
            var w = 0; var l = 0; var netR = 0.0; var movedBe = 0
            mfeTrades.forEach { (t, mfe) ->
                if (t.movedToBe) movedBe++
                if (mfe >= target) {
                    w++
                    netR += target
                } else {
                    l++
                    netR -= 1.0
                }
            }
            val n = mfeTrades.size
            SimulatedRrRow(
                targetR = target,
                wins = w,
                losses = l,
                winRate = if (n > 0) (w.toDouble() / n) * 100.0 else 0.0,
                netR = netR,
                netUsd = netR * settings.riskPerTradeUsd,
                expectancyR = if (n > 0) netR / n else 0.0,
                sampleCount = n,
                totalCount = sorted.size,
                movedToBeCount = movedBe
            )
        }

        val winMaeRs = sorted
            .filter { TradeCalculator.computeResult(it, settings) == TradeResult.WIN }
            .mapNotNull { TradeCalculator.effectiveMaeR(it, settings) }
        val lossBeMfeRs = sorted
            .filter { TradeCalculator.computeResult(it, settings) != TradeResult.WIN }
            .mapNotNull { TradeCalculator.effectiveMfeR(it, settings) }
        val reached075 = mfeTrades.count { (_, mfe) -> mfe >= 0.75 }

        // BE audit
        val beTrades = sorted.filter { it.movedToBe }
        val beSaved = beTrades.count { it.beImpact == BeImpact.SAVED }
        val beCost = beTrades.count { it.beImpact == BeImpact.COST }
        val beNetR = (beSaved * 1.0) - (beCost * 1.0)
        val beNetUsd = beNetR * settings.riskPerTradeUsd

        // Charter Enforcement
        val t1 = sorted.filter { it.tradeNumber <= settings.maxTradesPerDay }
        val t2 = sorted.filter { it.tradeNumber > settings.maxTradesPerDay }
        val charter = CharterAudit(
            trade1Count = t1.size,
            trade1NetPnl = t1.sumOf { it.pnl },
            trade1Wr = computeExBeWr(t1, settings),
            trade2PlusCount = t2.size,
            trade2PlusNetPnl = t2.sumOf { it.pnl },
            trade2PlusWr = computeExBeWr(t2, settings)
        )

        // Streak & Tilt Matrix
        val afterWin = mutableListOf<TradeRecord>()
        val afterLoss = mutableListOf<TradeRecord>()
        val afterBe = mutableListOf<TradeRecord>()
        for (i in 1 until sorted.size) {
            when (TradeCalculator.computeResult(sorted[i - 1], settings)) {
                TradeResult.WIN -> afterWin.add(sorted[i])
                TradeResult.LOSS -> afterLoss.add(sorted[i])
                TradeResult.BE -> afterBe.add(sorted[i])
            }
        }
        val tiltRows = listOf(
            toTiltRow("After WIN", afterWin, settings),
            toTiltRow("After LOSS", afterLoss, settings),
            toTiltRow("After BE", afterBe, settings)
        )

        val grossLossAbs = abs(core.grossLoss).coerceAtLeast(1.0)
        val mistakeBoard = computeBuckets(sorted, settings) { it.mistakes }
            .map { b -> b.copy(grossLossSharePct = (abs(minOf(0.0, b.netPnl)) / grossLossAbs) * 100.0) }
            .sortedBy { it.netPnl }
        val negEmoBoard = computeBuckets(sorted, settings) { it.negativeEmotions }
            .map { b -> b.copy(grossLossSharePct = (abs(minOf(0.0, b.netPnl)) / grossLossAbs) * 100.0) }
            .sortedBy { it.netPnl }

        // Data Hygiene Audit
        val hygiene = sorted.mapNotNull { t ->
            val issues = mutableListOf<String>()
            if (TradeCalculator.effectiveMfeR(t, settings) == null || TradeCalculator.effectiveMaeR(t, settings) == null) {
                issues.add("Missing MAER/MFER")
            }
            if (t.grade == null) issues.add("Missing grade")
            if (t.positiveEmotions.isEmpty() && t.negativeEmotions.isEmpty()) issues.add("Missing emotions")
            if (t.notesMarkdown.isBlank()) issues.add("Empty notes")
            if (t.chartAttachments.isEmpty()) issues.add("No chart screenshot")
            if (TradeCalculator.isOffSessionTime(t.entryTime)) issues.add("Off-session entry (${t.entryTime.take(5)})")
            if (issues.isEmpty()) null else DataHygieneIssue(t.id, "${t.symbol} ${t.direction.label}", t.date, issues)
        }

        val targetPct = if (settings.profitTargetUsd > 0) {
            ((netPnl / settings.profitTargetUsd) * 100.0).coerceIn(-100.0, 200.0)
        } else 0.0

        return RiskLabMetrics(
            targetProgressUsd = netPnl,
            targetUsd = settings.profitTargetUsd,
            targetProgressPct = targetPct,
            worstDayPnl = worstDay,
            maxDailyLossUsd = settings.maxDailyLossUsd,
            maxDrawdownObserved = maxDdObserved,
            maxDrawdownLimit = settings.maxDrawdownUsd,
            drawdownBufferLeft = (settings.maxDrawdownUsd - maxDdObserved).coerceAtLeast(0.0),
            bestDayPnl = bestDay,
            consistencyScorePct = consistencyPct,
            consistencyCapPct = capPct,
            consistencySatisfied = satisfied,
            additionalProfitNeededForConsistency = additionalNeeded,
            simulatedRrRows = simRows,
            avgMaeRWin = if (winMaeRs.isNotEmpty()) winMaeRs.average() else null,
            avgMfeRLossBe = if (lossBeMfeRs.isNotEmpty()) lossBeMfeRs.average() else null,
            countReached075R = reached075,
            mfeSampleCount = mfeTrades.size,
            movedToBeCount = beTrades.size,
            beSavedCount = beSaved,
            beCostCount = beCost,
            beNetUsdImpact = beNetUsd,
            beNetRImpact = beNetR,
            charterAudit = charter,
            tiltMatrix = tiltRows,
            mistakeLeaderboard = mistakeBoard,
            negativeEmotionLeaderboard = negEmoBoard,
            dataHygieneIssues = hygiene
        )
    }

    private fun toTiltRow(condition: String, list: List<TradeRecord>, settings: TradingSettings): TiltRow {
        val w = list.count { TradeCalculator.computeResult(it, settings) == TradeResult.WIN }
        val l = list.count { TradeCalculator.computeResult(it, settings) == TradeResult.LOSS }
        return TiltRow(
            condition = condition,
            count = list.size,
            wins = w,
            losses = l,
            winRate = if (w + l > 0) (w.toDouble() / (w + l)) * 100.0 else null,
            netPnl = list.sumOf { it.pnl },
            avgR = if (list.isNotEmpty()) list.map { TradeCalculator.computeRealizedRr(it, settings) }.average() else 0.0
        )
    }

    fun computeExBeWr(trades: List<TradeRecord>, settings: TradingSettings): Double? {
        val w = trades.count { TradeCalculator.computeResult(it, settings) == TradeResult.WIN }
        val l = trades.count { TradeCalculator.computeResult(it, settings) == TradeResult.LOSS }
        return if (w + l > 0) (w.toDouble() / (w + l)) * 100.0 else null
    }

    private fun computeBuckets(
        trades: List<TradeRecord>,
        settings: TradingSettings,
        extractor: (TradeRecord) -> List<String>
    ): List<BucketStat> {
        val map = mutableMapOf<String, MutableList<TradeRecord>>()
        trades.forEach { t ->
            extractor(t).map { it.trim() }.filter { it.isNotEmpty() }.distinct().forEach { key ->
                map.getOrPut(key) { mutableListOf() }.add(t)
            }
        }
        return map.entries.map { (label, list) ->
            val w = list.count { TradeCalculator.computeResult(it, settings) == TradeResult.WIN }
            val l = list.count { TradeCalculator.computeResult(it, settings) == TradeResult.LOSS }
            val be = list.size - w - l
            BucketStat(
                label = label,
                count = list.size,
                wins = w,
                losses = l,
                breakEvens = be,
                exBeWinRate = if (w + l > 0) (w.toDouble() / (w + l)) * 100.0 else null,
                netPnl = list.sumOf { it.pnl },
                avgR = list.map { TradeCalculator.computeRealizedRr(it, settings) }.average()
            )
        }.sortedByDescending { it.netPnl }
    }

    private fun computeFactorBuckets(
        trades: List<TradeRecord>,
        settings: TradingSettings,
        aliasNorm: Boolean
    ): List<BucketStat> {
        val map = mutableMapOf<Pair<String, String>, MutableList<TradeRecord>>()
        trades.forEach { t ->
            val tagged = buildList {
                t.confluences.forEach { add("HTF" to TradeCalculator.normalizeFactorAlias(it, aliasNorm)) }
                t.confirmations.forEach { add("CONF" to TradeCalculator.normalizeFactorAlias(it, aliasNorm)) }
                t.bonus.forEach { add("BONUS" to TradeCalculator.normalizeFactorAlias(it, aliasNorm)) }
                t.liquidityTarget.forEach { add("LIQ" to TradeCalculator.normalizeFactorAlias(it, aliasNorm)) }
            }.distinct()
            tagged.forEach { pair ->
                map.getOrPut(pair) { mutableListOf() }.add(t)
            }
        }
        return map.entries.map { (pair, list) ->
            val w = list.count { TradeCalculator.computeResult(it, settings) == TradeResult.WIN }
            val l = list.count { TradeCalculator.computeResult(it, settings) == TradeResult.LOSS }
            BucketStat(
                label = pair.second,
                category = pair.first,
                count = list.size,
                wins = w,
                losses = l,
                breakEvens = list.size - w - l,
                exBeWinRate = if (w + l > 0) (w.toDouble() / (w + l)) * 100.0 else null,
                netPnl = list.sumOf { it.pnl },
                avgR = list.map { TradeCalculator.computeRealizedRr(it, settings) }.average()
            )
        }.sortedWith(compareByDescending<BucketStat> { it.exBeWinRate ?: -1.0 }.thenByDescending { it.netPnl })
    }

    private fun computeHourWeekdayHeatmap(
        trades: List<TradeRecord>,
        settings: TradingSettings
    ): List<HeatmapCell> {
        val hours = trades.map { TradeCalculator.computeEntryHourInt(it.entryTime) }
            .distinct().sorted().ifEmpty { listOf(8, 9, 10, 11) }
        val result = mutableListOf<HeatmapCell>()
        for (h in hours) {
            for (wd in 0..4) {
                val cellTrades = trades.filter {
                    TradeCalculator.computeWeekdayIndex(it.date) == wd &&
                        TradeCalculator.computeEntryHourInt(it.entryTime) == h
                }
                result.add(
                    HeatmapCell(
                        weekdayIndex = wd,
                        weekdayLabel = weekdayLabels[wd],
                        hour = h,
                        hourLabel = String.format("%02d:00", h),
                        count = cellTrades.size,
                        netPnl = cellTrades.sumOf { it.pnl },
                        winRate = if (cellTrades.isEmpty()) null else computeExBeWr(cellTrades, settings)
                    )
                )
            }
        }
        return result
    }

    fun buildCalendarWeeks(
        yearMonth: YearMonth,
        trades: List<TradeRecord>,
        settings: TradingSettings
    ): List<CalendarWeekRow> {
        val byDate = trades.filter { !it.isDeleted }.groupBy { it.date.take(10) }
        val firstDay = yearMonth.atDay(1)
        val daysInMonth = yearMonth.lengthOfMonth()
        val leadingEmpty = firstDay.dayOfWeek.value - 1 // Mon=0..Sun=6
        val weeks = mutableListOf<CalendarWeekRow>()

        val cells = MutableList<CalendarDaySummary?>(leadingEmpty) { null }
        for (d in 1..daysInMonth) {
            val dateStr = LocalDate.of(yearMonth.year, yearMonth.month, d).toString()
            val dayTrades = byDate[dateStr].orEmpty()
            val w = dayTrades.count { TradeCalculator.computeResult(it, settings) == TradeResult.WIN }
            val l = dayTrades.count { TradeCalculator.computeResult(it, settings) == TradeResult.LOSS }
            cells.add(
                CalendarDaySummary(
                    date = dateStr,
                    dayOfMonth = d,
                    pnl = dayTrades.sumOf { it.pnl },
                    tradeCount = dayTrades.size,
                    wins = w,
                    losses = l,
                    breakEvens = dayTrades.size - w - l,
                    trades = dayTrades
                )
            )
        }
        while (cells.size % 7 != 0) cells.add(null)

        cells.chunked(7).forEachIndexed { idx, row ->
            val pnl = row.filterNotNull().sumOf { it.pnl }
            val cnt = row.filterNotNull().sumOf { it.tradeCount }
            weeks.add(CalendarWeekRow(idx, row, pnl, cnt))
        }
        return weeks
    }
}
