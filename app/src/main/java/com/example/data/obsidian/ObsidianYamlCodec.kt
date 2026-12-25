package com.example.data.obsidian

import com.example.core.math.TradeCalculator
import com.example.core.model.*
import java.util.UUID

object ObsidianYamlCodec {

    private val knownTradeKeys = setOf(
        "type", "symbol", "date", "asset_class", "trade_type", "direction", "session", "strategy",
        "followed_plan", "account", "tags", "entry_price", "exit_price", "stop_loss", "target",
        "pnl", "size_qty", "planned_rr", "realized_rr", "entry_time", "exit_time", "timezone",
        "mae", "mfe", "mae_r", "mfe_r", "trade_number", "moved_to_be", "be_impact",
        "post_loss_entry", "result", "grade", "playbook", "confluences", "confirmations",
        "bonus", "liquidity_target", "mistakes", "positive_emotions", "negative_emotions",
        "weekday", "entry_hour", "hold_time_min", "hold_bucket", "stop_loss_unit"
    )

    private val knownSettingsKeys = setOf(
        "type", "breakeven_threshold", "account_name", "account_size", "risk_per_trade_usd",
        "profit_target_usd", "max_daily_loss_usd", "max_drawdown_usd", "consistency_cap_pct",
        "min_combo_sample", "max_trades_per_day", "default_symbol", "default_strategy",
        "default_session", "default_timezone"
    )

    private val knownReviewKeys = setOf(
        "type", "title", "week_start", "week_end", "key_lesson", "focus_next_week", "discipline_score"
    )

    private val frontmatterRegex = Regex("^---\\r?\\n([\\s\\S]*?)\\r?\\n---\\r?\\n?([\\s\\S]*)$")
    private val wikiEmbedRegex = Regex("!\\[\\[([^|\\]]+)(?:\\|[^\\]]*)?]]")
    private val backupUrlRegex = Regex("\\*Source backup URL: \\[[^\\]]*]\\((https?://[^)]+)\\)\\*")

    data class ParsedMarkdown(
        val scalarMap: Map<String, String>,
        val listMap: Map<String, List<String>>,
        val rawFrontmatter: Map<String, String>,
        val body: String
    )

    fun splitFrontmatter(raw: String): ParsedMarkdown {
        val match = frontmatterRegex.matchEntire(raw.trimStart('\uFEFF'))
            ?: return ParsedMarkdown(emptyMap(), emptyMap(), emptyMap(), raw)
        val yaml = match.groupValues[1]
        val body = match.groupValues[2]

        val scalars = linkedMapOf<String, String>()
        val lists = linkedMapOf<String, MutableList<String>>()
        val rawEntries = linkedMapOf<String, String>()

        var currentListKey: String? = null
        val lines = yaml.lines()
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue

            if (line.startsWith("  - ") || line.startsWith("- ")) {
                val key = currentListKey
                if (key != null) {
                    val item = trimmed.removePrefix("-").trim()
                        .removeSurrounding("\"").removeSurrounding("'")
                    if (item.isNotEmpty()) {
                        lists.getOrPut(key) { mutableListOf() }.add(item)
                    }
                }
                continue
            }

            val colonIdx = line.indexOf(':')
            if (colonIdx > 0 && !line.startsWith(" ")) {
                val key = line.substring(0, colonIdx).trim()
                val valueRaw = line.substring(colonIdx + 1).trim()
                currentListKey = null

                when {
                    valueRaw.isEmpty() -> {
                        currentListKey = key
                        lists.getOrPut(key) { mutableListOf() }
                    }
                    valueRaw.startsWith("[") && valueRaw.endsWith("]") -> {
                        val inner = valueRaw.removeSurrounding("[", "]").trim()
                        val items = if (inner.isEmpty()) emptyList() else {
                            inner.split(",").map {
                                it.trim().removeSurrounding("\"").removeSurrounding("'")
                            }.filter { it.isNotEmpty() }
                        }
                        lists[key] = items.toMutableList()
                    }
                    else -> {
                        val unquoted = valueRaw.removeSurrounding("\"").removeSurrounding("'")
                        scalars[key] = unquoted
                        rawEntries[key] = valueRaw
                    }
                }
            }
        }
        return ParsedMarkdown(scalars, lists, rawEntries, body)
    }

    fun parseTrade(
        rawContent: String,
        relativePath: String,
        fileName: String,
        modifiedMs: Long,
        existingId: String? = null
    ): TradeRecord? {
        if (rawContent.isBlank()) return null
        val parsed = splitFrontmatter(rawContent)
        val type = parsed.scalarMap["type"]?.lowercase()
        if (type != null && type != "trade") return null
        // Require at least date or pnl or symbol to avoid parsing blank/corrupted notes as trades
        if (parsed.scalarMap["date"] == null && parsed.scalarMap["pnl"] == null && parsed.scalarMap["symbol"] == null) {
            return null
        }

        val s = parsed.scalarMap
        val l = parsed.listMap
        val unknown = linkedMapOf<String, String>()
        parsed.rawFrontmatter.forEach { (k, v) -> if (k !in knownTradeKeys) unknown[k] = v }

        val dateFromFile = Regex("^(\\d{4}-\\d{2}-\\d{2})").find(fileName)?.groupValues?.get(1)
        val dateStr = s["date"]?.take(10) ?: dateFromFile ?: "2026-12-25"
        val entryTime = parseYamlTime(s["entry_time"]) ?: "09:30:00"
        val exitTime = parseYamlTime(s["exit_time"]) ?: entryTime

        val charts = wikiEmbedRegex.findAll(parsed.body)
            .map { it.groupValues[1].trim() }
            .filter {
                val lower = it.lowercase()
                lower.endsWith(".webp") || lower.endsWith(".png") || lower.endsWith(".jpg") ||
                    lower.endsWith(".jpeg") || lower.endsWith(".gif")
            }
            .distinct()
            .toList()

        val backupUrls = backupUrlRegex.findAll(parsed.body)
            .map { it.groupValues[1].trim() }
            .distinct()
            .toList()

        val idFromUnknown = s["glassedge_id"] ?: s["liquid_journal_id"]?.trim()
        val id = existingId ?: idFromUnknown?.takeIf { it.isNotBlank() }
            ?: UUID.nameUUIDFromBytes(relativePath.toByteArray(Charsets.UTF_8)).toString()

        val pnl = s["pnl"]?.replace("$", "")?.replace(",", "")?.toDoubleOrNull() ?: 0.0
        val stopUnitRaw = s["stop_loss_unit"]
        val stopUnit = if (stopUnitRaw.equals("PRICE", true)) StopLossUnit.PRICE else StopLossUnit.POINTS

        return TradeRecord(
            id = id,
            symbol = s["symbol"] ?: "NAS100",
            date = dateStr,
            assetClass = s["asset_class"] ?: "Futures",
            tradeType = s["trade_type"] ?: "Day Trade",
            direction = TradeDirection.fromString(s["direction"]),
            session = s["session"] ?: "NY AM",
            strategy = s["strategy"] ?: "PO3 + LRL",
            followedPlan = parseNullableBool(s["followed_plan"]),
            account = s["account"] ?: "FundedNext Eval 1",
            tags = l["tags"]?.ifEmpty { listOf("trade") } ?: listOf("trade"),
            entryPrice = s["entry_price"]?.toDoubleOrNull(),
            exitPrice = s["exit_price"]?.toDoubleOrNull(),
            stopLoss = s["stop_loss"]?.toDoubleOrNull(),
            stopLossUnit = stopUnit,
            target = s["target"]?.toDoubleOrNull(),
            pnl = pnl,
            sizeQty = s["size_qty"]?.toDoubleOrNull(),
            plannedRr = s["planned_rr"]?.toDoubleOrNull() ?: 1.0,
            realizedRr = s["realized_rr"]?.toDoubleOrNull(),
            entryTime = entryTime,
            exitTime = exitTime,
            timezone = s["timezone"] ?: "New York (UTC-5)",
            mae = s["mae"]?.toDoubleOrNull()?.let { kotlin.math.abs(it) },
            mfe = s["mfe"]?.toDoubleOrNull()?.let { kotlin.math.abs(it) },
            maeR = s["mae_r"]?.toDoubleOrNull()?.let { kotlin.math.abs(it) }
                ?: run {
                    val raw = s["mae"]?.toDoubleOrNull()?.let { kotlin.math.abs(it) }
                    val sl = s["stop_loss"]?.toDoubleOrNull()
                    val ep = s["entry_price"]?.toDoubleOrNull()
                    if (raw != null && sl != null) {
                        val dist = if (stopUnit == StopLossUnit.PRICE && ep != null) kotlin.math.abs(ep - sl) else kotlin.math.abs(sl)
                        if (dist > 1e-9) raw / dist else null
                    } else null
                },
            mfeR = s["mfe_r"]?.toDoubleOrNull()?.let { kotlin.math.abs(it) }
                ?: run {
                    val raw = s["mfe"]?.toDoubleOrNull()?.let { kotlin.math.abs(it) }
                    val sl = s["stop_loss"]?.toDoubleOrNull()
                    val ep = s["entry_price"]?.toDoubleOrNull()
                    if (raw != null && sl != null) {
                        val dist = if (stopUnit == StopLossUnit.PRICE && ep != null) kotlin.math.abs(ep - sl) else kotlin.math.abs(sl)
                        if (dist > 1e-9) raw / dist else null
                    } else null
                },
            tradeNumber = s["trade_number"]?.toIntOrNull() ?: 1,
            movedToBe = parseNullableBool(s["moved_to_be"]) ?: false,
            beImpact = BeImpact.fromString(s["be_impact"]),
            postLossEntry = parseNullableBool(s["post_loss_entry"]) ?: false,
            resultOverride = TradeResult.fromString(s["result"]),
            grade = ExecutionGrade.fromString(s["grade"]),
            playbook = l["playbook"].orEmpty(),
            confluences = l["confluences"].orEmpty(),
            confirmations = l["confirmations"].orEmpty(),
            bonus = l["bonus"].orEmpty(),
            liquidityTarget = l["liquidity_target"].orEmpty(),
            mistakes = l["mistakes"].orEmpty(),
            positiveEmotions = l["positive_emotions"].orEmpty(),
            negativeEmotions = l["negative_emotions"].orEmpty(),
            chartAttachments = charts,
            backupChartUrls = backupUrls,
            notesMarkdown = parsed.body.trim(),
            obsidianRelativePath = relativePath,
            obsidianFileName = fileName,
            lastSyncedHash = TradeCalculator.sha256(rawContent),
            lastSyncedModifiedMs = modifiedMs,
            updatedAtMs = modifiedMs.takeIf { it > 0 } ?: System.currentTimeMillis(),
            provenance = SyncProvenance.OBSIDIAN,
            unknownFrontmatter = unknown
        )
    }

    fun serializeTrade(trade: TradeRecord, settings: TradingSettings): String {
        val result = TradeCalculator.computeResult(trade, settings)
        val realizedR = TradeCalculator.computeRealizedRr(trade, settings)
        val weekday = TradeCalculator.computeWeekday(trade.date)
        val entryTime = TradeCalculator.formatTimeQuoted(trade.entryTime)
        val exitTime = TradeCalculator.formatTimeQuoted(trade.exitTime)
        val entryHour = TradeCalculator.computeEntryHour(entryTime)
        val holdMin = TradeCalculator.computeHoldTimeMinutes(entryTime, exitTime)
        val holdBucket = TradeCalculator.computeHoldBucket(holdMin)

        val sb = StringBuilder()
        sb.appendLine("---")
        sb.appendLine("type: trade")
        sb.appendLine("symbol: ${quoteIfNeeded(trade.symbol)}")
        sb.appendLine("date: ${trade.date}") // unquoted YYYY-MM-DD per schema contract
        sb.appendLine("asset_class: ${quoteIfNeeded(trade.assetClass)}")
        sb.appendLine("trade_type: ${quoteIfNeeded(trade.tradeType)}")
        sb.appendLine("direction: ${trade.direction.label}")
        sb.appendLine("session: ${quoteIfNeeded(trade.session)}")
        sb.appendLine("strategy: ${quoteIfNeeded(trade.strategy)}")
        sb.appendLine("followed_plan: ${trade.followedPlan?.toString() ?: ""}")
        sb.appendLine("account: ${quoteIfNeeded(trade.account)}")
        writeYamlList(sb, "tags", trade.tags.ifEmpty { listOf("trade") })
        sb.appendLine("entry_price: ${trade.entryPrice?.toString() ?: ""}")
        sb.appendLine("exit_price: ${trade.exitPrice?.toString() ?: ""}")
        sb.appendLine("stop_loss: ${trade.stopLoss?.toString() ?: ""}")
        sb.appendLine("target: ${trade.target?.toString() ?: ""}")
        sb.appendLine("pnl: ${formatNumber(trade.pnl)}")
        sb.appendLine("size_qty: ${trade.sizeQty?.toString() ?: ""}")
        sb.appendLine("planned_rr: ${formatNumber(trade.plannedRr)}")
        sb.appendLine("realized_rr: ${formatNumber(realizedR)}")
        sb.appendLine("entry_time: '$entryTime'") // MUST quote on write!
        sb.appendLine("exit_time: '$exitTime'")   // MUST quote on write!
        sb.appendLine("timezone: ${quoteIfNeeded(trade.timezone)}")
        val effMae = trade.mae?.let { kotlin.math.abs(it) }
        val effMfe = trade.mfe?.let { kotlin.math.abs(it) }
        val effMaeR = TradeCalculator.effectiveMaeR(trade, settings)
        val effMfeR = TradeCalculator.effectiveMfeR(trade, settings)
        sb.appendLine("mae: ${effMae?.let { formatNumber(it) } ?: ""}")
        sb.appendLine("mfe: ${effMfe?.let { formatNumber(it) } ?: ""}")
        sb.appendLine("mae_r: ${effMaeR?.let { formatNumber(it) } ?: ""}")
        sb.appendLine("mfe_r: ${effMfeR?.let { formatNumber(it) } ?: ""}")
        sb.appendLine("trade_number: ${trade.tradeNumber}")
        sb.appendLine("moved_to_be: ${trade.movedToBe}")
        sb.appendLine("be_impact: ${trade.beImpact.label}")
        sb.appendLine("post_loss_entry: ${trade.postLossEntry}")
        sb.appendLine("result: ${result.label}")
        sb.appendLine("grade: ${trade.grade?.label ?: ""}")
        writeYamlList(sb, "playbook", trade.playbook)
        writeYamlList(sb, "confluences", trade.confluences)
        writeYamlList(sb, "confirmations", trade.confirmations)
        writeYamlList(sb, "bonus", trade.bonus)
        writeYamlList(sb, "liquidity_target", trade.liquidityTarget)
        writeYamlList(sb, "mistakes", trade.mistakes)
        writeYamlList(sb, "positive_emotions", trade.positiveEmotions)
        writeYamlList(sb, "negative_emotions", trade.negativeEmotions)
        // Computed fields for PC Python compatibility
        sb.appendLine("weekday: $weekday")
        sb.appendLine("entry_hour: '$entryHour'")
        sb.appendLine("hold_time_min: $holdMin")
        sb.appendLine("hold_bucket: ${quoteIfNeeded(holdBucket)}")
        // Preserve ALL unknown YAML keys on round-trip
        trade.unknownFrontmatter.forEach { (k, v) ->
            sb.appendLine("$k: $v")
        }
        sb.appendLine("---")
        sb.appendLine()

        val bodyBuilder = StringBuilder(trade.notesMarkdown.trim())
        // Ensure attached charts are embedded if not already referenced
        trade.chartAttachments.forEach { fileName ->
            if (!bodyBuilder.contains("![[$fileName]]")) {
                if (bodyBuilder.isNotEmpty()) bodyBuilder.append("\n\n")
                bodyBuilder.append("![[$fileName]]")
            }
        }
        sb.append(bodyBuilder.toString())
        sb.appendLine()
        return sb.toString()
    }

    fun parseSettings(rawContent: String, path: String): TradingSettings? {
        if (rawContent.isBlank()) return null
        val parsed = splitFrontmatter(rawContent)
        val s = parsed.scalarMap
        if (s.isEmpty()) return null
        val unknown = linkedMapOf<String, String>()
        parsed.rawFrontmatter.forEach { (k, v) -> if (k !in knownSettingsKeys) unknown[k] = v }

        return TradingSettings(
            breakevenThreshold = s["breakeven_threshold"]?.toDoubleOrNull() ?: 2.0,
            accountName = s["account_name"] ?: "FundedNext Eval 1",
            accountSize = s["account_size"]?.toDoubleOrNull() ?: 5000.0,
            riskPerTradeUsd = s["risk_per_trade_usd"]?.toDoubleOrNull() ?: 20.0,
            profitTargetUsd = s["profit_target_usd"]?.toDoubleOrNull() ?: 400.0,
            maxDailyLossUsd = s["max_daily_loss_usd"]?.toDoubleOrNull() ?: 250.0,
            maxDrawdownUsd = s["max_drawdown_usd"]?.toDoubleOrNull() ?: 500.0,
            consistencyCapPct = s["consistency_cap_pct"]?.toDoubleOrNull() ?: 40.0,
            minComboSample = s["min_combo_sample"]?.toIntOrNull() ?: 2,
            maxTradesPerDay = s["max_trades_per_day"]?.toIntOrNull() ?: 1,
            defaultSymbol = s["default_symbol"] ?: "NAS100",
            defaultStrategy = s["default_strategy"] ?: "PO3 + LRL",
            defaultSession = s["default_session"] ?: "NY AM",
            defaultTimezone = s["default_timezone"] ?: "New York (UTC-5)",
            obsidianPath = path,
            lastSyncedHash = TradeCalculator.sha256(rawContent),
            unknownFrontmatter = unknown
        )
    }

    fun serializeSettings(settings: TradingSettings): String {
        val sb = StringBuilder()
        sb.appendLine("---")
        sb.appendLine("type: settings")
        sb.appendLine("breakeven_threshold: ${formatNumber(settings.breakevenThreshold)}")
        sb.appendLine("account_name: ${quoteIfNeeded(settings.accountName)}")
        sb.appendLine("account_size: ${formatNumber(settings.accountSize)}")
        sb.appendLine("risk_per_trade_usd: ${formatNumber(settings.riskPerTradeUsd)}")
        sb.appendLine("profit_target_usd: ${formatNumber(settings.profitTargetUsd)}")
        sb.appendLine("max_daily_loss_usd: ${formatNumber(settings.maxDailyLossUsd)}")
        sb.appendLine("max_drawdown_usd: ${formatNumber(settings.maxDrawdownUsd)}")
        sb.appendLine("consistency_cap_pct: ${formatNumber(settings.consistencyCapPct)}")
        sb.appendLine("min_combo_sample: ${settings.minComboSample}")
        sb.appendLine("max_trades_per_day: ${settings.maxTradesPerDay}")
        settings.unknownFrontmatter.forEach { (k, v) -> sb.appendLine("$k: $v") }
        sb.appendLine("---")
        sb.appendLine()
        sb.appendLine("# Trading Settings")
        sb.appendLine()
        sb.appendLine("Managed by GlassEdge & compatible with your Obsidian trading engine.")
        return sb.toString()
    }

    fun parseWeeklyReview(rawContent: String, relativePath: String, fileName: String, modifiedMs: Long): WeeklyReview? {
        if (rawContent.isBlank()) return null
        val parsed = splitFrontmatter(rawContent)
        if (!parsed.scalarMap["type"].equals("weekly-review", ignoreCase = true)) return null
        val s = parsed.scalarMap
        val unknown = linkedMapOf<String, String>()
        parsed.rawFrontmatter.forEach { (k, v) -> if (k !in knownReviewKeys) unknown[k] = v }

        return WeeklyReview(
            id = UUID.nameUUIDFromBytes(relativePath.toByteArray(Charsets.UTF_8)).toString(),
            title = s["title"] ?: fileName.removeSuffix(".md"),
            weekStart = s["week_start"] ?: "",
            weekEnd = s["week_end"] ?: "",
            bodyMarkdown = parsed.body.trim(),
            keyLesson = s["key_lesson"].orEmpty(),
            focusNextWeek = s["focus_next_week"].orEmpty(),
            disciplineScore = s["discipline_score"]?.toIntOrNull() ?: 8,
            obsidianRelativePath = relativePath,
            lastSyncedHash = TradeCalculator.sha256(rawContent),
            updatedAtMs = modifiedMs.takeIf { it > 0 } ?: System.currentTimeMillis(),
            unknownFrontmatter = unknown
        )
    }

    fun serializeWeeklyReview(review: WeeklyReview): String {
        val sb = StringBuilder()
        sb.appendLine("---")
        sb.appendLine("type: weekly-review")
        sb.appendLine("title: ${quoteIfNeeded(review.title)}")
        sb.appendLine("week_start: ${review.weekStart}")
        sb.appendLine("week_end: ${review.weekEnd}")
        sb.appendLine("key_lesson: ${quoteIfNeeded(review.keyLesson)}")
        sb.appendLine("focus_next_week: ${quoteIfNeeded(review.focusNextWeek)}")
        sb.appendLine("discipline_score: ${review.disciplineScore}")
        review.unknownFrontmatter.forEach { (k, v) -> sb.appendLine("$k: $v") }
        sb.appendLine("---")
        sb.appendLine()
        sb.appendLine(review.bodyMarkdown.trim())
        return sb.toString()
    }

    fun serializeStrategyDoc(doc: StrategyDoc): String {
        val sb = StringBuilder()
        sb.appendLine("---")
        val typeValue = if (doc.docKey == "rules") "rules" else "strategy-guide"
        sb.appendLine("type: $typeValue")
        doc.frontmatterExtras.filterKeys { it != "type" }.forEach { (k, v) -> sb.appendLine("$k: $v") }
        sb.appendLine("---")
        sb.appendLine()
        sb.appendLine(doc.bodyMarkdown.trim())
        return sb.toString()
    }

    fun buildTradeFileName(trade: TradeRecord): String {
        val cleanSym = trade.symbol.replace(Regex("[^A-Za-z0-9]"), "")
        return "${trade.date} - $cleanSym - ${trade.direction.label} (${trade.id.take(6)}).md"
    }

    private fun parseYamlTime(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim().removeSurrounding("'").removeSurrounding("\"")
        // Handle YAML 1.1 sexagesimal integer (e.g. 09:35:00 parsed as 34500)
        val asLong = cleaned.toLongOrNull()
        if (asLong != null) {
            return TradeCalculator.sexagesimalToTimeString(asLong)
        }
        return TradeCalculator.formatTimeQuoted(cleaned)
    }

    private fun parseNullableBool(raw: String?): Boolean? = when (raw?.trim()?.lowercase()) {
        "true", "yes", "1" -> true
        "false", "no", "0" -> false
        else -> null
    }

    private fun writeYamlList(sb: StringBuilder, key: String, items: List<String>) {
        if (items.isEmpty()) {
            sb.appendLine("$key: []")
        } else {
            sb.appendLine("$key:")
            items.forEach { item ->
                sb.appendLine("  - ${quoteIfNeeded(item)}")
            }
        }
    }

    private fun quoteIfNeeded(raw: String): String {
        if (raw.isEmpty()) return "\"\""
        val needsQuotes = raw.contains(":") || raw.contains("#") || raw.contains("'") ||
            raw.contains("\"") || raw.contains("[") || raw.contains("]") ||
            raw.startsWith(" ") || raw.endsWith(" ")
        return if (needsQuotes) "\"${raw.replace("\"", "\\\"")}\"" else raw
    }

    private fun formatNumber(value: Double): String {
        return if (value % 1.0 == 0.0) value.toLong().toString()
        else String.format(java.util.Locale.US, "%.2f", value)
    }
}
