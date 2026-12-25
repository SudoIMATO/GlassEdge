package com.example.core.math

import com.example.core.model.*

/**
 * Generates clearly-tagged DEMO records ONLY when the user explicitly selects
 * "Start Fresh (Try Demo)" during onboarding. Never mixed with real trades.
 */
object DemoDataGenerator {

    fun generateDemoTrades(): List<TradeRecord> {
        val base = listOf(
            TradeRecord(
                id = "demo-01", date = "2026-12-01", entryTime = "09:34:00", exitTime = "09:49:00",
                direction = TradeDirection.LONG, pnl = 40.0, stopLoss = 60.0, maeR = 0.25, mfeR = 1.85,
                grade = ExecutionGrade.A_PLUS, followedPlan = true, tradeNumber = 1,
                playbook = listOf("15M Pullback"),
                confluences = listOf("Daily FVG", "15M FVG", "liquidity sweep of 8:30 AM low"),
                confirmations = listOf("iFVG", "Break LRL"),
                bonus = listOf("SMT", "Displacement"),
                liquidityTarget = listOf("London high"),
                positiveEmotions = listOf("Patient", "Disciplined", "Focused"),
                notesMarkdown = "## Execution Notes\nClean 8:30 AM sweep into Daily + 15M FVG. Entered on 1m iFVG with SMT divergence vs ES. Linked to [[2026-12-01]].",
                isDemo = true, provenance = SyncProvenance.LOCAL
            ),
            TradeRecord(
                id = "demo-02", date = "2026-12-02", entryTime = "09:42:00", exitTime = "09:51:00",
                direction = TradeDirection.SHORT, pnl = -20.0, stopLoss = 63.25, maeR = 1.0, mfeR = 0.45,
                grade = ExecutionGrade.B, followedPlan = true, tradeNumber = 1,
                playbook = listOf("5M Continuation"),
                confluences = listOf("1H FVG", "15M FVG"),
                confirmations = listOf("Retest"),
                bonus = emptyList(),
                liquidityTarget = listOf("Equal lows"),
                positiveEmotions = listOf("Calm"),
                negativeEmotions = listOf("Impatient"),
                mistakes = listOf("No LRL"),
                notesMarkdown = "Took short before clear LRL break. Opposing 15M demand held price.",
                isDemo = true, provenance = SyncProvenance.LOCAL
            ),
            TradeRecord(
                id = "demo-03", date = "2026-12-03", entryTime = "09:38:00", exitTime = "09:58:00",
                direction = TradeDirection.LONG, pnl = 40.0, stopLoss = 55.0, maeR = 0.18, mfeR = 2.1,
                grade = ExecutionGrade.A_PLUS, followedPlan = true, tradeNumber = 1,
                playbook = listOf("15M Continuation"),
                confluences = listOf("4H FVG", "15M FVG", "liquidity sweep of 8:30 AM low"),
                confirmations = listOf("iFVG", "Break LRL"),
                bonus = listOf("CISD", "Displacement"),
                liquidityTarget = listOf("DATA HIGH 8:30 OPEN"),
                positiveEmotions = listOf("Patient", "Confident", "Rule-Following"),
                notesMarkdown = "Textbook PO3 accumulation -> manipulation below 8:30 low -> sharp CISD & displacement.",
                isDemo = true, provenance = SyncProvenance.LOCAL
            ),
            TradeRecord(
                id = "demo-04", date = "2026-12-04", entryTime = "09:47:00", exitTime = "09:53:00",
                direction = TradeDirection.LONG, pnl = -20.0, stopLoss = 69.0, maeR = 1.0, mfeR = 0.3,
                grade = ExecutionGrade.C, followedPlan = false, tradeNumber = 1,
                playbook = listOf("Reversal"),
                confluences = listOf("5M FVG"),
                confirmations = listOf("Rejection"),
                liquidityTarget = listOf("DATA HIGH 8:30 OPEN"),
                mistakes = listOf("Liquidity already swept", "Chased entry"),
                negativeEmotions = listOf("Fomo"),
                notesMarkdown = "DATA HIGH was already taken prior to entry; chased the move into distribution.",
                isDemo = true, provenance = SyncProvenance.LOCAL
            ),
            TradeRecord(
                id = "demo-05", date = "2026-12-05", entryTime = "09:33:00", exitTime = "09:44:00",
                direction = TradeDirection.SHORT, pnl = 1.0, stopLoss = 58.0, maeR = 0.35, mfeR = 0.92,
                movedToBe = true, beImpact = BeImpact.COST,
                grade = ExecutionGrade.A, followedPlan = true, tradeNumber = 1,
                playbook = listOf("15M Pullback"),
                confluences = listOf("Daily FVG", "liquidity sweep of 8:30 AM high"),
                confirmations = listOf("iFVG", "Break LRL"),
                bonus = listOf("Displacement"),
                liquidityTarget = listOf("REQL"),
                positiveEmotions = listOf("Disciplined"),
                notesMarkdown = "Stopped at break-even right before TP hit. Re-evaluate premature BE trigger.",
                isDemo = true, provenance = SyncProvenance.LOCAL
            ),
            TradeRecord(
                id = "demo-06", date = "2026-12-08", entryTime = "09:51:00", exitTime = "10:14:00",
                direction = TradeDirection.LONG, pnl = 40.0, stopLoss = 52.0, maeR = 0.12, mfeR = 1.55,
                grade = ExecutionGrade.A_PLUS, followedPlan = true, tradeNumber = 1,
                playbook = listOf("15M Pullback"),
                confluences = listOf("15M FVG", "liquidity sweep of 8:30 AM low"),
                confirmations = listOf("iFVG", "Break LRL"),
                bonus = listOf("SMT"),
                liquidityTarget = listOf("ASIA high"),
                positiveEmotions = listOf("Patient", "Focused", "Selective"),
                notesMarkdown = "Waited patiently through the 09:30 whipsaw. Clean SMT with NQ holding higher low.",
                isDemo = true, provenance = SyncProvenance.LOCAL
            ),
            TradeRecord(
                id = "demo-07", date = "2026-12-09", entryTime = "10:08:00", exitTime = "10:25:00",
                direction = TradeDirection.SHORT, pnl = 40.0, stopLoss = 48.5, maeR = 0.22, mfeR = 1.65,
                grade = ExecutionGrade.A, followedPlan = true, tradeNumber = 1,
                playbook = listOf("Manipulation"),
                confluences = listOf("4H FVG", "liquidity sweep of 8:30 AM high"),
                confirmations = listOf("Market structure shift", "iFVG"),
                bonus = listOf("CISD"),
                liquidityTarget = listOf("Equal lows"),
                positiveEmotions = listOf("Calm", "Prepared"),
                notesMarkdown = "Sharp NY AM manipulation above 8:30 high into 4H bearish FVG.",
                isDemo = true, provenance = SyncProvenance.LOCAL
            ),
            TradeRecord(
                id = "demo-08", date = "2026-12-09", entryTime = "10:55:00", exitTime = "11:02:00",
                direction = TradeDirection.SHORT, pnl = -20.0, stopLoss = 44.0, maeR = 1.0, mfeR = 0.15,
                grade = ExecutionGrade.F, followedPlan = false, tradeNumber = 2,
                playbook = listOf("5M Continuation"),
                confluences = listOf("5M FVG"),
                confirmations = listOf("Retest"),
                liquidityTarget = listOf("Major low"),
                mistakes = listOf("Overtraded", "Chased entry"),
                negativeEmotions = listOf("Overconfident", "Greedy"),
                notesMarkdown = "Violated max 1 trade/day charter after winning Trade #1.",
                isDemo = true, provenance = SyncProvenance.LOCAL
            ),
            TradeRecord(
                id = "demo-09", date = "2026-12-10", entryTime = "09:36:00", exitTime = "09:48:00",
                direction = TradeDirection.LONG, pnl = 40.0, stopLoss = 57.5, maeR = 0.28, mfeR = 1.9,
                grade = ExecutionGrade.A_PLUS, followedPlan = true, tradeNumber = 1,
                playbook = listOf("15M Continuation"),
                confluences = listOf("Daily FVG", "15M FVG", "liquidity sweep of 8:30 AM low"),
                confirmations = listOf("iFVG", "Break LRL"),
                bonus = listOf("SMT", "Displacement"),
                liquidityTarget = listOf("London high"),
                positiveEmotions = listOf("Patient", "Disciplined", "Rule-Following"),
                notesMarkdown = "High-conviction continuation with full 3x confluence stack aligned.",
                isDemo = true, provenance = SyncProvenance.LOCAL
            ),
            TradeRecord(
                id = "demo-10", date = "2026-12-11", entryTime = "09:40:00", exitTime = "09:57:00",
                direction = TradeDirection.SHORT, pnl = 0.0, stopLoss = 61.0, maeR = 0.4, mfeR = 0.8,
                movedToBe = true, beImpact = BeImpact.SAVED,
                grade = ExecutionGrade.B, followedPlan = true, tradeNumber = 1,
                playbook = listOf("Retracement"),
                confluences = listOf("1H FVG", "Order block"),
                confirmations = listOf("Market structure shift"),
                liquidityTarget = listOf("15FVG"),
                positiveEmotions = listOf("Calm"),
                notesMarkdown = "BE stop saved full loss as buyers reclaimed 1H midpoint aggressively.",
                isDemo = true, provenance = SyncProvenance.LOCAL
            ),
            TradeRecord(
                id = "demo-11", date = "2026-12-12", entryTime = "08:52:00", exitTime = "09:08:00",
                direction = TradeDirection.LONG, pnl = -20.0, stopLoss = 66.0, maeR = 1.0, mfeR = 0.2,
                grade = ExecutionGrade.C, followedPlan = false, tradeNumber = 1,
                playbook = listOf("Reversal"),
                confluences = listOf("30M IFVG"),
                confirmations = listOf("Rejection"),
                liquidityTarget = listOf("REQH"),
                mistakes = listOf("Entered before 8:30 sweep", "Ignored opposing 15M FVG"),
                negativeEmotions = listOf("Impatient", "Fomo"),
                notesMarkdown = "Jumped in early during pre-open chop before equity open volume.",
                isDemo = true, provenance = SyncProvenance.LOCAL
            ),
            TradeRecord(
                id = "demo-12", date = "2026-12-15", entryTime = "09:45:00", exitTime = "10:12:00",
                direction = TradeDirection.LONG, pnl = 40.0, stopLoss = 50.0, maeR = 0.15, mfeR = 2.3,
                grade = ExecutionGrade.A_PLUS, followedPlan = true, tradeNumber = 1,
                playbook = listOf("15M Pullback"),
                confluences = listOf("15M FVG", "liquidity sweep of 8:30 AM low", "Equilibrium"),
                confirmations = listOf("iFVG", "Break LRL"),
                bonus = listOf("SMT", "CISD"),
                liquidityTarget = listOf("DAILY FVG"),
                positiveEmotions = listOf("Patient", "Focused", "Confident"),
                notesMarkdown = "Flawless 2.3R runner capped cleanly at target.",
                isDemo = true, provenance = SyncProvenance.LOCAL
            ),
            TradeRecord(
                id = "demo-13", date = "2026-12-17", entryTime = "10:02:00", exitTime = "10:21:00",
                direction = TradeDirection.SHORT, pnl = 40.0, stopLoss = 54.0, maeR = 0.29, mfeR = 1.4,
                grade = ExecutionGrade.A, followedPlan = true, tradeNumber = 1,
                playbook = listOf("15M Continuation"),
                confluences = listOf("1H FVG", "liquidity sweep of 8:30 AM high"),
                confirmations = listOf("iFVG", "Break LRL"),
                bonus = listOf("Displacement"),
                liquidityTarget = listOf("Session liquidity"),
                positiveEmotions = listOf("Selective", "Disciplined"),
                notesMarkdown = "Bearish 10:00 AM macro sweep gave effortless continuation.",
                isDemo = true, provenance = SyncProvenance.LOCAL
            ),
            TradeRecord(
                id = "demo-14", date = "2026-12-18", entryTime = "09:37:00", exitTime = "09:42:00",
                direction = TradeDirection.LONG, pnl = -20.0, stopLoss = 62.0, maeR = 1.0, mfeR = 0.55,
                grade = ExecutionGrade.B, followedPlan = true, tradeNumber = 1,
                playbook = listOf("Daily"),
                confluences = listOf("Daily FVG", "FVG"),
                confirmations = listOf("Retest"),
                liquidityTarget = listOf("Major high"),
                positiveEmotions = listOf("Calm", "Rule-Following"),
                notesMarkdown = "Valid loss — executed cleanly inside plan, market reversed on news spike.",
                isDemo = true, provenance = SyncProvenance.LOCAL
            ),
            TradeRecord(
                id = "demo-15", date = "2026-12-22", entryTime = "09:49:00", exitTime = "10:04:00",
                direction = TradeDirection.LONG, pnl = 40.0, stopLoss = 49.0, maeR = 0.14, mfeR = 1.75,
                grade = ExecutionGrade.A_PLUS, followedPlan = true, tradeNumber = 1,
                playbook = listOf("15M Pullback"),
                confluences = listOf("Daily FVG", "15M FVG", "liquidity sweep of 8:30 AM low"),
                confirmations = listOf("iFVG", "Break LRL"),
                bonus = listOf("SMT", "Displacement"),
                liquidityTarget = listOf("REQH"),
                positiveEmotions = listOf("Patient", "Focused", "Prepared"),
                notesMarkdown = "Another clean execution of the Golden A+ triplet.",
                isDemo = true, provenance = SyncProvenance.LOCAL
            )
        )
        return base.mapIndexed { i, t ->
            t.copy(
                account = "FundedNext Eval 1",
                plannedRr = 1.0,
                realizedRr = t.pnl / 20.0,
                entryPrice = 21450.0 + (i * 18.5),
                exitPrice = 21450.0 + (i * 18.5) + (if (t.direction == TradeDirection.LONG) t.pnl * 0.5 else -t.pnl * 0.5),
                updatedAtMs = System.currentTimeMillis() - ((15 - i) * 86_400_000L)
            )
        }
    }

    fun generateDemoReviews(): List<WeeklyReview> = listOf(
        WeeklyReview(
            id = "demo-rev-1",
            title = "Week 49 Review — Discipline Breakout",
            weekStart = "2026-12-01",
            weekEnd = "2026-12-07",
            bodyMarkdown = "## What Worked\nWaiting for the 8:30 AM liquidity sweep before engaging produced two effortless +2R/+1.8R wins.\n\n## What To Fix\nAvoid chasing after DATA HIGH is already swept.",
            keyLesson = "Only enter when HTF FVG + Sweep + iFVG/LRL align.",
            focusNextWeek = "Zero Trade #2 violations.",
            disciplineScore = 8,
            isDemo = true
        ),
        WeeklyReview(
            id = "demo-rev-2",
            title = "Week 50 Review — Golden Stack Consistency",
            weekStart = "2026-12-08",
            weekEnd = "2026-12-14",
            bodyMarkdown = "## Highlights\nPlan-followed trades outperformed total equity significantly. Trade #2 on Dec 9 cost \$20.\n\n## Next Week\nProtect the morning edge and stand down right after Trade #1.",
            keyLesson = "Trade #1 carries nearly all expectancy.",
            focusNextWeek = "Track MFE/MAE accurately on every single execution.",
            disciplineScore = 9,
            isDemo = true
        )
    )

    fun defaultStrategyRules(): StrategyDoc = StrategyDoc(
        docKey = "rules",
        title = "Strategy Rules",
        obsidianPath = "02 - Trading/Strategy Rules.md",
        bodyMarkdown = """
            # Strategy Rules — PO3 + LRL (NAS100)

            ## 9 Non-Negotiable Rules
            ${TaxonomyDefaults.nonNegotiableRules.mapIndexed { i, r -> "${i + 1}. $r" }.joinToString("\n")}

            ## Immediate Stand-Down Triggers
            ${TaxonomyDefaults.standDownTriggers.joinToString("\n") { "- $it" }}
        """.trimIndent()
    )

    fun defaultTradeSetups(): StrategyDoc = StrategyDoc(
        docKey = "setups",
        title = "Trade Setups",
        obsidianPath = "02 - Trading/Trade Setups.md",
        bodyMarkdown = """
            # Trade Setups — PO3 + LRL Playbook

            ## Top-Down Workflow
            - **HTF (Daily / 4H / 1H)**: Mark major FVGs, draw on liquidity, and session highs/lows.
            - **MTF (15M / 30M)**: Confirm equilibrium, opposing FVGs, and 8:30 AM manipulation sweep.
            - **LTF (1M / 5M)**: Execute on **iFVG + Break LRL + Displacement/SMT** inside 09:30–11:30 EST.

            ## Reference Charts
            - ![[strategy-po3-lrl-1.webp]]
            - ![[strategy-po3-lrl-2.webp]]
            - ![[strategy-po3-lrl-3.webp]]

            ## Backtesting Log
            | Date | Setup | Direction | Outcome | Notes |
            | --- | --- | --- | --- | --- |
            | 2026-12-01 | 15M Pullback | Long | +2.0R | Clean 8:30 low sweep + SMT |
            | 2026-12-09 | Manipulation | Short | +1.6R | 4H FVG rejection at 10:08 |
        """.trimIndent()
    )
}
