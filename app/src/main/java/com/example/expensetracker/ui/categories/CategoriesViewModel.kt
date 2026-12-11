package com.example.expensetracker.ui.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.expensetracker.di.AppContainer
import com.example.expensetracker.domain.model.Category
import com.example.expensetracker.domain.model.TransactionType
import com.example.expensetracker.domain.repository.CategoryRepository
import com.example.expensetracker.domain.repository.DeleteCategoryResult
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CategoriesUiState(
    val type: TransactionType = TransactionType.EXPENSE,
    val categories: List<Category> = emptyList()
)

class CategoriesViewModel(
    private val categoryRepository: CategoryRepository
) : ViewModel() {

    private val type = MutableStateFlow(TransactionType.EXPENSE)

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    val uiState: StateFlow<CategoriesUiState> = combine(
        categoryRepository.observeAll(),
        type
    ) { all, selectedType ->
        CategoriesUiState(selectedType, all.filter { it.type == selectedType })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CategoriesUiState())

    fun setType(newType: TransactionType) {
        type.value = newType
    }

    fun save(category: Category) {
        viewModelScope.launch { categoryRepository.save(category) }
    }

    fun delete(category: Category) {
        viewModelScope.launch {
            when (val result = categoryRepository.delete(category.id)) {
                DeleteCategoryResult.Deleted -> _messages.send("Категория удалена")
                is DeleteCategoryResult.InUse -> _messages.send(
                    "Нельзя удалить: с категорией связаны операции (${result.transactionsCount})"
                )
            }
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { CategoriesViewModel(container.categoryRepository) }
        }
    }
}