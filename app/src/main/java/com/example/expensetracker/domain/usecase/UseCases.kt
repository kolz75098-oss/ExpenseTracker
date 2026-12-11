package com.example.expensetracker.domain.usecase

import com.example.expensetracker.domain.model.Category
import com.example.expensetracker.domain.model.Transaction
import com.example.expensetracker.domain.model.TransactionType
import com.example.expensetracker.domain.util.AmountParseResult
import com.example.expensetracker.domain.util.MoneyParser
import java.time.LocalDate
import java.time.YearMonth

// Валидация формы операции

enum class InputError {
    AMOUNT_EMPTY,
    AMOUNT_INVALID,
    AMOUNT_TOO_LARGE,
    AMOUNT_NOT_POSITIVE,
    CATEGORY_MISSING,
    NOTE_TOO_LONG,
    DATE_IN_FUTURE
}

data class TransactionInput(
    val amountText: String,
    val categoryId: Long?,
    val note: String,
    val date: LocalDate
)

sealed interface ValidationResult {
    data class Valid(val amountMinor: Long) : ValidationResult
    data class Invalid(val errors: Set<InputError>) : ValidationResult
}

class ValidateTransactionInputUseCase {

    operator fun invoke(
        input: TransactionInput,
        today: LocalDate = LocalDate.now()
    ): ValidationResult {
        val errors = mutableSetOf<InputError>()
        var amountMinor = 0L

        when (val parsed = MoneyParser.parse(input.amountText)) {
            AmountParseResult.Empty -> errors += InputError.AMOUNT_EMPTY
            AmountParseResult.Invalid -> errors += InputError.AMOUNT_INVALID
            AmountParseResult.TooLarge -> errors += InputError.AMOUNT_TOO_LARGE
            AmountParseResult.NotPositive -> errors += InputError.AMOUNT_NOT_POSITIVE
            is AmountParseResult.Ok -> amountMinor = parsed.minor
        }
        if (input.categoryId == null) errors += InputError.CATEGORY_MISSING
        if (input.note.trim().length > MAX_NOTE_LENGTH) errors += InputError.NOTE_TOO_LONG
        if (input.date.isAfter(today)) errors += InputError.DATE_IN_FUTURE

        return if (errors.isEmpty()) ValidationResult.Valid(amountMinor)
        else ValidationResult.Invalid(errors)
    }

    companion object {
        const val MAX_NOTE_LENGTH = 100
    }
}

// Поиск, фильтры, сортировка

enum class SortOrder { DATE_DESC, DATE_ASC, AMOUNT_DESC, AMOUNT_ASC }

data class TransactionFilter(
    val query: String = "",
    val type: TransactionType? = null,
    val categoryId: Long? = null,
    val month: YearMonth? = null,        // null = за всё время
    val sort: SortOrder = SortOrder.DATE_DESC
) {
    val isActive: Boolean
        get() = query.isNotBlank() || type != null || categoryId != null || month != null
}

class FilterTransactionsUseCase {

    operator fun invoke(
        transactions: List<Transaction>,
        filter: TransactionFilter
    ): List<Transaction> {
        val q = filter.query.trim().lowercase()

        val filtered = transactions.filter { t ->
            (filter.type == null || t.type == filter.type) &&
                    (filter.categoryId == null || t.category.id == filter.categoryId) &&
                    (filter.month == null || YearMonth.from(t.date) == filter.month) &&
                    (q.isEmpty() ||
                            t.note.lowercase().contains(q) ||
                            t.category.name.lowercase().contains(q))
        }

        return when (filter.sort) {
            SortOrder.DATE_DESC -> filtered.sortedWith(
                compareByDescending<Transaction> { it.date }.thenByDescending { it.id }
            )
            SortOrder.DATE_ASC -> filtered.sortedWith(
                compareBy<Transaction> { it.date }.thenBy { it.id }
            )
            SortOrder.AMOUNT_DESC -> filtered.sortedByDescending { it.amountMinor }
            SortOrder.AMOUNT_ASC -> filtered.sortedBy { it.amountMinor }
        }
    }
}

// Статистика

data class MonthSummary(val incomeMinor: Long, val expenseMinor: Long) {
    val balanceMinor: Long get() = incomeMinor - expenseMinor
}

class CalculateMonthSummaryUseCase {
    operator fun invoke(transactions: List<Transaction>, month: YearMonth): MonthSummary {
        var income = 0L
        var expense = 0L
        for (t in transactions) {
            if (YearMonth.from(t.date) != month) continue
            if (t.type == TransactionType.INCOME) income += t.amountMinor
            else expense += t.amountMinor
        }
        return MonthSummary(income, expense)
    }
}

data class CategoryShare(
    val category: Category,
    val amountMinor: Long,
    val fraction: Float
)

class BuildCategoryBreakdownUseCase {
    operator fun invoke(
        transactions: List<Transaction>,
        month: YearMonth,
        type: TransactionType
    ): List<CategoryShare> {
        val filtered = transactions.filter {
            it.type == type && YearMonth.from(it.date) == month
        }
        val total = filtered.sumOf { it.amountMinor }
        if (total == 0L) return emptyList()

        return filtered
            .groupBy { it.category.id }
            .map { (_, items) ->
                val sum = items.sumOf { it.amountMinor }
                CategoryShare(items.first().category, sum, sum.toFloat() / total)
            }
            .sortedByDescending { it.amountMinor }
    }
}