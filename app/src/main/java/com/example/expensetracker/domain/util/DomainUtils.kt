package com.example.expensetracker.domain.util

import java.math.BigDecimal
import java.math.BigInteger
import java.time.Duration
import java.time.LocalDateTime

sealed interface AmountParseResult {
    data object Empty : AmountParseResult
    data object Invalid : AmountParseResult
    data object TooLarge : AmountParseResult
    data object NotPositive : AmountParseResult
    data class Ok(val minor: Long) : AmountParseResult
}

object MoneyParser {
    // Максимум 999 999 999,99
    const val MAX_MINOR = 99_999_999_999L

    private val pattern = Regex("""\d+([.]\d{1,2})?""")

    fun parse(text: String): AmountParseResult {
        val normalized = text.filterNot { it.isWhitespace() }.replace(',', '.')
        if (normalized.isEmpty()) return AmountParseResult.Empty
        if (!pattern.matches(normalized)) return AmountParseResult.Invalid

        val minor = BigDecimal(normalized).movePointRight(2).toBigInteger()
        if (minor > BigInteger.valueOf(MAX_MINOR)) return AmountParseResult.TooLarge
        if (minor.signum() == 0) return AmountParseResult.NotPositive
        return AmountParseResult.Ok(minor.toLong())
    }
}

object ReminderTime {
    const val HOUR = 20
    const val MINUTE = 0

    // Сколько ждать от now до ближайшего времени напоминания (всегда > 0)
    fun initialDelay(now: LocalDateTime, hour: Int = HOUR, minute: Int = MINUTE): Duration {
        var next = now.toLocalDate().atTime(hour, minute)
        if (!next.isAfter(now)) next = next.plusDays(1)
        return Duration.between(now, next)
    }
}