package com.example.expensetracker.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.expensetracker.di.AppContainer
import com.example.expensetracker.domain.model.Category
import com.example.expensetracker.domain.model.Transaction
import com.example.expensetracker.domain.model.TransactionType
import com.example.expensetracker.domain.repository.CategoryRepository
import com.example.expensetracker.domain.repository.TransactionRepository
import com.example.expensetracker.domain.usecase.FilterTransactionsUseCase
import com.example.expensetracker.domain.usecase.SortOrder
import com.example.expensetracker.domain.usecase.TransactionFilter
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.YearMonth

data class TransactionsUiState(
    val filter: TransactionFilter = TransactionFilter(),
    val items: List<Transaction> = emptyList(),
    val categories: List<Category> = emptyList(),
    val totalCount: Int = 0,
    val isLoading: Boolean = true
)

sealed interface TransactionsEvent {
    data class Deleted(val transaction: Transaction) : TransactionsEvent
}

class TransactionsViewModel(
    private val transactionRepository: TransactionRepository,
    categoryRepository: CategoryRepository,
    private val filterTransactions: FilterTransactionsUseCase = FilterTransactionsUseCase()
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val otherFilter = MutableStateFlow(TransactionFilter())

    private val _events = Channel<TransactionsEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val uiState: StateFlow<TransactionsUiState> = combine(
        transactionRepository.observeAll(),
        categoryRepository.observeAll(),
        otherFilter,
        _query
    ) { all, categories, filter, query ->
        val fullFilter = filter.copy(query = query)
        TransactionsUiState(
            filter = fullFilter,
            items = filterTransactions(all, fullFilter),
            categories = categories,
            totalCount = all.size,
            isLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TransactionsUiState())

    fun onQueryChange(value: String) {
        _query.value = value
    }

    fun setType(type: TransactionType?) {
        // при смене типа категория сбрасывается: она может не подходить
        otherFilter.update { it.copy(type = type, categoryId = null) }
    }

    fun setCategory(id: Long?) = otherFilter.update { it.copy(categoryId = id) }

    fun setMonth(month: YearMonth?) = otherFilter.update { it.copy(month = month) }

    fun setSort(order: SortOrder) = otherFilter.update { it.copy(sort = order) }

    fun resetFilters() {
        _query.value = ""
        otherFilter.update { TransactionFilter(sort = it.sort) }
    }

    fun delete(transaction: Transaction) {
        viewModelScope.launch {
            transactionRepository.delete(transaction.id)
            _events.send(TransactionsEvent.Deleted(transaction))
        }
    }

    fun undoDelete(transaction: Transaction) {
        viewModelScope.launch { transactionRepository.save(transaction) }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                TransactionsViewModel(container.transactionRepository, container.categoryRepository)
            }
        }
    }
}