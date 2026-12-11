package com.example.expensetracker.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import com.example.expensetracker.domain.usecase.InputError
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

// Форматирование

private val ruLocale: Locale = Locale.forLanguageTag("ru")

// 123456 -> "1 234,56 ₽", 120000 -> "1 200 ₽"
fun formatMoney(minor: Long, showPlus: Boolean = false): String {
    val absolute = abs(minor)
    val whole = absolute / 100
    val fraction = (absolute % 100).toInt()

    val wholeText = whole.toString()
        .reversed()
        .chunked(3)
        .joinToString("\u00A0")
        .reversed()
    val fractionText = if (fraction == 0) "" else String.format(Locale.ROOT, ",%02d", fraction)

    val sign = when {
        minor < 0 -> "−"
        showPlus && minor > 0 -> "+"
        else -> ""
    }
    return "$sign$wholeText$fractionText\u00A0₽"
}

fun formatDayHeader(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
    today -> "Сегодня"
    today.minusDays(1) -> "Вчера"
    else -> date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", ruLocale))
}

// "Декабрь 2026"
fun formatMonth(month: YearMonth): String =
    month.atDay(1)
        .format(DateTimeFormatter.ofPattern("LLLL yyyy", ruLocale))
        .replaceFirstChar { it.uppercase() }

// 125050 -> "1250,50", 120000 -> "1200" (для поля ввода)
fun minorToInputText(minor: Long): String {
    val whole = minor / 100
    val fraction = (minor % 100).toInt()
    return if (fraction == 0) whole.toString()
    else String.format(Locale.ROOT, "%d,%02d", whole, fraction)
}

// Тексты ошибок валидации

fun InputError.toMessage(): String = when (this) {
    InputError.AMOUNT_EMPTY -> "Введите сумму"
    InputError.AMOUNT_INVALID -> "Некорректная сумма. Пример: 1250,50"
    InputError.AMOUNT_TOO_LARGE -> "Слишком большая сумма"
    InputError.AMOUNT_NOT_POSITIVE -> "Сумма должна быть больше нуля"
    InputError.CATEGORY_MISSING -> "Выберите категорию"
    InputError.NOTE_TOO_LONG -> "Заметка слишком длинная"
    InputError.DATE_IN_FUTURE -> "Дата не может быть в будущем"
}

val InputError.isAmountError: Boolean
    get() = this == InputError.AMOUNT_EMPTY ||
            this == InputError.AMOUNT_INVALID ||
            this == InputError.AMOUNT_TOO_LARGE ||
            this == InputError.AMOUNT_NOT_POSITIVE

// Ширина экрана

enum class WindowWidth { COMPACT, MEDIUM, EXPANDED }

@Composable
fun rememberWindowWidth(): WindowWidth {
    val widthDp = LocalConfiguration.current.screenWidthDp
    return when {
        widthDp < 600 -> WindowWidth.COMPACT      // телефон
        widthDp < 840 -> WindowWidth.MEDIUM       // планшет вертикально
        else -> WindowWidth.EXPANDED              // планшет горизонтально
    }
}