package com.example.core.math

import com.example.core.model.TradeRecord
import com.example.core.model.TradeResult
import com.example.core.model.TradingSettings
import java.security.MessageDigest
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object TradeCalculator {

    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss")

    fun computeResult(trade: TradeRecord, settings: TradingSettings): TradeResult {
        if (abs(trade.pnl) <= settings.breakevenThreshold) return TradeResult.BE
        return if (trade.pnl > 0.0) TradeResult.WIN else TradeResult.LOSS
    }

    fun computeRealizedRr(trade: TradeRecord, settings: TradingSettings): Double {
        if (trade.realizedRr != null && trade.realizedRr.isFinite()) return trade.realizedRr
        val risk = if (settings.riskPerTradeUsd > 0.0) settings.riskPerTradeUsd else 20.0
        return trade.pnl / risk
    }

    fun computeWeekday(dateStr: String): String {
        return try {
            val d = LocalDate.parse(dateStr.trim().take(10))
            d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
        } catch (_: Exception) {
            "Unknown"
        }
    }

    fun computeWeekdayIndex(dateStr: String): Int {
        return try {
            val d = LocalDate.parse(dateStr.trim().take(10))
            d.dayOfWeek.value - 1 // Mon=0..Sun=6
        } catch (_: Exception) {
            0
        }
    }

    fun parseTimeSafe(raw: String?): LocalTime? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim().removeSurrounding("'").removeSurrounding("\"")
        return try {
            when {
                cleaned.count { it == ':' } == 2 -> LocalTime.parse(cleaned, timeFormatter)
                cleaned.count { it == ':' } == 1 -> LocalTime.parse("$cleaned:00", timeFormatter)
                else -> null
            }
        } catch (_: Exception) {
            try {
                val parts = cleaned.split(":")
                if (parts.size >= 2) {
                    LocalTime.of(
                        parts[0].toInt().coerceIn(0, 23),
                        parts[1].toInt().coerceIn(0, 59),
                        parts.getOrNull(2)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
                    )
                } else null
            } catch (_: Exception) {
                null
            }
        }
    }

    fun formatTimeQuoted(raw: String?): String {
        val t = parseTimeSafe(raw) ?: return "00:00:00"
        return String.format(Locale.US, "%02d:%02d:%02d", t.hour, t.minute, t.second)
    }

    /**
     * Converts YAML 1.1 sexagesimal integer (e.g., "09:35:00" parsed as 34500 seconds) back to HH:MM:SS.
     */
    fun sexagesimalToTimeString(seconds: Long): String {
        val clamped = seconds.coerceAtLeast(0L) % 86400L
        val h = clamped / 3600
        val m = (clamped % 3600) / 60
        val s = clamped % 60
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    }

    fun computeEntryHour(entryTime: String): String {
        val t = parseTimeSafe(entryTime) ?: return "00:00"
        return String.format(Locale.US, "%02d:00", t.hour)
    }

    fun computeEntryHourInt(entryTime: String): Int = parseTimeSafe(entryTime)?.hour ?: 9

    fun computeHoldTimeMinutes(entryTime: String, exitTime: String): Int {
        val start = parseTimeSafe(entryTime) ?: return 0
        val end = parseTimeSafe(exitTime) ?: return 0
        var mins = Duration.between(start, end).toMinutes()
        if (mins < 0) mins += 1440
        return mins.toInt()
    }

    fun computeHoldBucket(holdMinutes: Int): String = when {
        holdMinutes < 5 -> "< 5 min"
        holdMinutes < 15 -> "5–15 min"
        holdMinutes < 60 -> "15–60 min"
        else -> "60+ min"
    }

    fun computeNyKillzone(entryTime: String): String {
        val t = parseTimeSafe(entryTime) ?: return "Post-NY AM 11:30+"
        val totalMin = t.hour * 60 + t.minute
        return when {
            totalMin < 8 * 60 + 30 -> "Pre-NY/London 00:00-08:29"
            totalMin < 9 * 60 + 30 -> "NY Pre-Open 08:30-09:29"
            totalMin < 10 * 60 -> "NY Equity Open 09:30-09:59"
            totalMin < 11 * 60 + 30 -> "NY AM Mid 10:00-11:29"
            else -> "Post-NY AM 11:30+"
        }
    }

    fun isInsideNyAmSession(now: ZonedDateTime = ZonedDateTime.now(ZoneId.of("America/New_York"))): Boolean {
        val ny = now.withZoneSameInstant(ZoneId.of("America/New_York"))
        val totalMin = ny.hour * 60 + ny.minute
        return totalMin in (8 * 60 + 30)..(11 * 60 + 30)
    }

    fun isOffSessionTime(entryTime: String): Boolean {
        val t = parseTimeSafe(entryTime) ?: return true
        val totalMin = t.hour * 60 + t.minute
        return totalMin < 8 * 60 + 30 || totalMin > 11 * 60 + 30
    }

    fun isPlanCompliant(trade: TradeRecord, settings: TradingSettings): Boolean =
        trade.followedPlan == true && trade.tradeNumber <= settings.maxTradesPerDay

    fun normalizeFactorAlias(raw: String, enabled: Boolean): String {
        val trimmed = raw.trim()
        if (!enabled) return trimmed
        return when {
            trimmed.equals("15FVG", ignoreCase = true) -> "15M FVG"
            trimmed.equals("DAILY FVG", ignoreCase = true) -> "Daily FVG"
            trimmed.equals("1H fvg", ignoreCase = true) -> "1H FVG"
            trimmed.equals("4H fvg", ignoreCase = true) -> "4H FVG"
            trimmed.equals("30M fvg", ignoreCase = true) -> "30M FVG"
            trimmed.equals("5M fvg", ignoreCase = true) -> "5M FVG"
            trimmed.startsWith("liquidity sweep", ignoreCase = true) -> "Liquidity sweep"
            else -> trimmed
        }
    }

    fun isSweepFactor(raw: String): Boolean =
        raw.contains("sweep", ignoreCase = true)

    fun formatUsd(value: Double, showSign: Boolean = true): String {
        val sign = when {
            value > 0.005 && showSign -> "+"
            value < -0.005 -> "-"
            else -> ""
        }
        val absVal = abs(value)
        return if (absVal == absVal.roundToInt().toDouble() && absVal < 100000) {
            "$sign\$${absVal.roundToInt()}"
        } else {
            String.format(Locale.US, "%s$%.2f", sign, absVal)
        }
    }

    fun formatPct(value: Double?): String =
        if (value == null || !value.isFinite()) "—" else String.format(Locale.US, "%.1f%%", value)

    fun formatR(value: Double?, showSign: Boolean = true): String {
        if (value == null || !value.isFinite()) return "—"
        val sign = if (showSign && value > 0.005) "+" else ""
        return String.format(Locale.US, "%s%.2fR", sign, value)
    }

    fun formatPf(value: Double?): String =
        if (value == null) "∞" else String.format(Locale.US, "%.2f", value)

    fun sha256(content: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(content.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun sha256Bytes(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(bytes).joinToString("") { "%02x".format(it) }
    }
}
