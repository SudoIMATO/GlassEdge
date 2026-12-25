package com.example.core.math

import com.example.core.model.*
import kotlin.math.abs

object ConfluenceLabEngine {

    private data class TaggedFactor(val category: String, val name: String)

    fun compute(
        trades: List<TradeRecord>,
        settings: TradingSettings,
        aliasNormalization: Boolean
    ): ConfluenceLabReport {
        if (trades.isEmpty()) return ConfluenceLabReport()

        val earlyFallback = trades.size < 15
        val effectiveMin = if (earlyFallback) 1 else settings.minComboSample.coerceAtLeast(1)
        val baselineWr = AnalyticsEngine.computeExBeWr(trades, settings)

        // Precompute factor tags per trade
        val tradeFactors: List<Pair<TradeRecord, List<TaggedFactor>>> = trades.map { t ->
            val list = mutableListOf<TaggedFactor>()
            t.confluences.forEach {
                val n = TradeCalculator.normalizeFactorAlias(it, aliasNormalization)
                if (n.isNotBlank()) list.add(TaggedFactor("HTF", n))
            }
            t.confirmations.forEach {
                val n = TradeCalculator.normalizeFactorAlias(it, aliasNormalization)
                if (n.isNotBlank()) list.add(TaggedFactor("CONF", n))
            }
            t.bonus.forEach {
                val n = TradeCalculator.normalizeFactorAlias(it, aliasNormalization)
                if (n.isNotBlank()) list.add(TaggedFactor("BONUS", n))
            }
            t.liquidityTarget.forEach {
                val n = TradeCalculator.normalizeFactorAlias(it, aliasNormalization)
                if (n.isNotBlank()) list.add(TaggedFactor("LIQ", n))
            }
            t to list.distinctBy { it.name.lowercase() }
        }

        val singlesMap = mutableMapOf<String, Pair<MutableList<TaggedFactor>, MutableList<TradeRecord>>>()
        val pairsMap = mutableMapOf<String, Pair<List<TaggedFactor>, MutableList<TradeRecord>>>()
        val tripletsMap = mutableMapOf<String, Pair<List<TaggedFactor>, MutableList<TradeRecord>>>()
        val quadsMap = mutableMapOf<String, Pair<List<TaggedFactor>, MutableList<TradeRecord>>>()
        val exactMap = mutableMapOf<String, Pair<List<TaggedFactor>, MutableList<TradeRecord>>>()

        tradeFactors.forEach { (trade, factors) ->
            // Cap per-trade combination explosion to keep computation blazing fast
            val coreFactors = factors.sortedBy { it.name }.take(8)
            coreFactors.forEach { f ->
                singlesMap.getOrPut(f.name) { mutableListOf(f) to mutableListOf() }.second.add(trade)
            }
            generateCombos(coreFactors, 2).forEach { combo ->
                val key = combo.joinToString(" + ") { it.name }
                pairsMap.getOrPut(key) { combo to mutableListOf() }.second.add(trade)
            }
            generateCombos(coreFactors, 3).forEach { combo ->
                val key = combo.joinToString(" + ") { it.name }
                tripletsMap.getOrPut(key) { combo to mutableListOf() }.second.add(trade)
            }
            generateCombos(coreFactors, 4).forEach { combo ->
                val key = combo.joinToString(" + ") { it.name }
                quadsMap.getOrPut(key) { combo to mutableListOf() }.second.add(trade)
            }
            if (factors.isNotEmpty()) {
                val sortedAll = factors.sortedBy { "${it.category}:${it.name}" }
                val key = sortedAll.joinToString(" + ") { it.name }
                exactMap.getOrPut(key) { sortedAll to mutableListOf() }.second.add(trade)
            }
        }

        fun toComboList(
            source: Map<String, Pair<List<TaggedFactor>, List<TradeRecord>>>,
            size: Int,
            minSample: Int
        ): List<ConfluenceCombo> {
            return source.entries
                .filter { it.value.second.size >= minSample }
                .map { (key, value) ->
                    val (factors, list) = value
                    val w = list.count { TradeCalculator.computeResult(it, settings) == TradeResult.WIN }
                    val l = list.count { TradeCalculator.computeResult(it, settings) == TradeResult.LOSS }
                    val be = list.size - w - l
                    val wr = if (w + l > 0) (w.toDouble() / (w + l)) * 100.0 else null
                    val lift = if (wr != null && baselineWr != null) wr - baselineWr else null
                    val net = list.sumOf { it.pnl }
                    val gp = list.filter { it.pnl > 0 }.sumOf { it.pnl }
                    val gl = list.filter { it.pnl < 0 }.sumOf { it.pnl }
                    val pf = when {
                        abs(gl) > 0.0001 -> gp / abs(gl)
                        gp > 0.0 -> null
                        else -> 0.0
                    }
                    val avgR = list.map { TradeCalculator.computeRealizedRr(it, settings) }.average()
                    val cats = factors.map { it.category }.distinct()
                    val hasHtf = factors.any { it.category == "HTF" }
                    val hasConf = factors.any { it.category == "CONF" }
                    val hasBonusOrSweep = factors.any { it.category == "BONUS" || TradeCalculator.isSweepFactor(it.name) }
                    val structured = size == 3 && hasHtf && hasConf && hasBonusOrSweep
                    val confidence = when {
                        list.size >= 10 -> ConfidenceLevel.HIGH
                        list.size >= 4 -> ConfidenceLevel.BUILDING
                        else -> ConfidenceLevel.EARLY
                    }
                    ConfluenceCombo(
                        key = key,
                        size = size,
                        factors = factors.map { it.name },
                        categories = factors.map { it.category },
                        isStructuredModelTriplet = structured,
                        count = list.size,
                        wins = w,
                        losses = l,
                        breakEvens = be,
                        exBeWinRate = wr,
                        edgeLiftPct = lift,
                        avgR = avgR,
                        expectancyUsd = net / list.size,
                        expectancyR = avgR,
                        profitFactor = pf,
                        netPnl = net,
                        confidence = confidence
                    )
                }
                .sortedWith(
                    compareByDescending<ConfluenceCombo> { it.exBeWinRate ?: -1.0 }
                        .thenByDescending { it.netPnl }
                        .thenByDescending { it.count }
                )
        }

        val singles = toComboList(singlesMap.mapValues { it.value.first.toList() to it.value.second }, 1, effectiveMin)
        val pairs = toComboList(pairsMap, 2, effectiveMin)
        val triplets = toComboList(tripletsMap, 3, effectiveMin)
        val structuredTriplets = triplets.filter { it.isStructuredModelTriplet }
        val quads = toComboList(quadsMap, 4, effectiveMin)
        val exactStacks = toComboList(exactMap, 0, 1)

        // Golden A+ stacks (3x/4x with strong WR & positive PnL)
        val golden = (triplets + quads)
            .filter { (it.exBeWinRate ?: 0.0) >= 60.0 && it.netPnl > 0.0 }
            .sortedWith(compareByDescending<ConfluenceCombo> { it.isStructuredModelTriplet }.thenByDescending { it.netPnl })
            .take(5)

        // Trap/Leak combos (2x/3x with negative PnL)
        val traps = (pairs + triplets)
            .filter { it.netPnl < 0.0 && (it.exBeWinRate ?: 100.0) <= 45.0 }
            .sortedBy { it.netPnl }
            .take(5)

        // Ablation Study (With vs Without)
        val allDistinctFactors = singlesMap.keys.toList()
        val ablation = allDistinctFactors.mapNotNull { factorName ->
            val withTrades = tradeFactors.filter { (_, f) -> f.any { it.name == factorName } }.map { it.first }
            val withoutTrades = tradeFactors.filter { (_, f) -> f.none { it.name == factorName } }.map { it.first }
            if (withTrades.size < effectiveMin || withoutTrades.isEmpty()) return@mapNotNull null
            val cat = singlesMap[factorName]?.first?.firstOrNull()?.category ?: "HTF"
            val wWr = AnalyticsEngine.computeExBeWr(withTrades, settings)
            val woWr = AnalyticsEngine.computeExBeWr(withoutTrades, settings)
            AblationRow(
                factor = factorName,
                category = cat,
                withCount = withTrades.size,
                withWr = wWr,
                withAvgR = withTrades.map { TradeCalculator.computeRealizedRr(it, settings) }.average(),
                withoutCount = withoutTrades.size,
                withoutWr = woWr,
                withoutAvgR = withoutTrades.map { TradeCalculator.computeRealizedRr(it, settings) }.average(),
                liftWrPct = if (wWr != null && woWr != null) wWr - woWr else null
            )
        }.sortedByDescending { it.liftWrPct ?: -999.0 }

        val biggestBooster = ablation.firstOrNull { (it.liftWrPct ?: 0.0) > 0.0 }
        val worstKiller = ablation.lastOrNull { (it.liftWrPct ?: 0.0) < 0.0 }

        // Stack size curve
        val stackStats = listOf(1..2, 3..3, 4..4, 5..20).map { range ->
            val subset = tradeFactors.filter { it.second.size in range }.map { it.first }
            val label = when (range.first) {
                1 -> "1–2 factors"
                3 -> "3 factors"
                4 -> "4 factors"
                else -> "5+ factors"
            }
            StackSizeStat(
                stackSizeLabel = label,
                count = subset.size,
                winRate = AnalyticsEngine.computeExBeWr(subset, settings),
                netPnl = subset.sumOf { it.pnl },
                avgR = if (subset.isNotEmpty()) subset.map { TradeCalculator.computeRealizedRr(it, settings) }.average() else 0.0
            )
        }

        // Top 10 2-Factor Synergy Matrix
        val top10Factors = singles.take(10).map { it.factors.first() }
        val synergyCells = mutableListOf<SynergyCell>()
        for (row in top10Factors) {
            for (col in top10Factors) {
                val subset = tradeFactors.filter { (_, f) ->
                    val names = f.map { it.name }.toSet()
                    if (row == col) row in names else row in names && col in names
                }.map { it.first }
                synergyCells.add(
                    SynergyCell(
                        rowFactor = row,
                        colFactor = col,
                        count = subset.size,
                        winRate = if (subset.isNotEmpty()) AnalyticsEngine.computeExBeWr(subset, settings) else null,
                        netPnl = subset.sumOf { it.pnl }
                    )
                )
            }
        }

        val bestThree = structuredTriplets.firstOrNull() ?: triplets.firstOrNull()

        return ConfluenceLabReport(
            effectiveMinSample = effectiveMin,
            earlySampleFallbackActive = earlyFallback,
            baselineWr = baselineWr,
            goldenStacks = golden,
            trapCombos = traps,
            biggestBooster = biggestBooster,
            worstKiller = worstKiller,
            singles = singles,
            pairs = pairs,
            triplets = triplets,
            structuredTriplets = structuredTriplets,
            quads = quads,
            exactStacks = exactStacks,
            ablationRows = ablation,
            stackSizeStats = stackStats,
            synergyFactors = top10Factors,
            synergyMatrix = synergyCells,
            bestThreeStack = bestThree
        )
    }

    private fun <T> generateCombos(items: List<T>, k: Int): List<List<T>> {
        if (k <= 0 || items.size < k) return emptyList()
        val result = mutableListOf<List<T>>()
        fun backtrack(start: Int, current: MutableList<T>) {
            if (current.size == k) {
                result.add(current.toList())
                return
            }
            val remaining = k - current.size
            for (i in start..(items.size - remaining)) {
                current.add(items[i])
                backtrack(i + 1, current)
                current.removeAt(current.lastIndex)
            }
        }
        backtrack(0, mutableListOf())
        return result
    }
}
