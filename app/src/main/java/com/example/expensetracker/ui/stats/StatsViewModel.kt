package com.example.expensetracker.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.expensetracker.di.AppContainer
import com.example.expensetracker.domain.model.TransactionType
import com.example.expensetracker.domain.repository.TransactionRepository
import com.example.expensetracker.domain.usecase.BuildCategoryBreakdownUseCase
import com.example.expensetracker.domain.usecase.CategoryShare
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.YearMonth

data class StatsUiState(
    val month: YearMonth = YearMonth.now(),
    val type: TransactionType = TransactionType.EXPENSE,
    val shares: List<CategoryShare> = emptyList(),
    val totalMinor: Long = 0L,
    val canGoNext: Boolean = false,
    val isLoading: Boolean = true
)

class StatsViewModel(
    transactionRepository: TransactionRepository,
    breakdown: BuildCategoryBreakdownUseCase = BuildCategoryBreakdownUseCase()
) : ViewModel() {

    private val month = MutableStateFlow(YearMonth.now())
    private val type = MutableStateFlow(TransactionType.EXPENSE)

    val uiState: StateFlow<StatsUiState> = combine(
        transactionRepository.observeAll(),
        month,
        type
    ) { all, selectedMonth, selectedType ->
        val shares = breakdown(all, selectedMonth, selectedType)
        StatsUiState(
            month = selectedMonth,
            type = selectedType,
            shares = shares,
            totalMinor = shares.sumOf { it.amountMinor },
            canGoNext = selectedMonth < YearMonth.now(),
            isLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())

    fun previousMonth() = month.update { it.minusMonths(1) }

    fun nextMonth() = month.update { if (it < YearMonth.now()) it.plusMonths(1) else it }

    fun setType(newType: TransactionType) {
        type.value = newType
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { StatsViewModel(container.transactionRepository) }
        }
    }
}