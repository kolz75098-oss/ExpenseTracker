package com.example.expensetracker.ui.edit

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
import com.example.expensetracker.domain.usecase.InputError
import com.example.expensetracker.domain.usecase.TransactionInput
import com.example.expensetracker.domain.usecase.ValidateTransactionInputUseCase
import com.example.expensetracker.domain.usecase.ValidationResult
import com.example.expensetracker.ui.util.isAmountError
import com.example.expensetracker.ui.util.minorToInputText
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class EditUiState(
    val isEditing: Boolean = false,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountText: String = "",
    val categoryId: Long? = null,
    val note: String = "",
    val date: LocalDate = LocalDate.now(),
    val categories: List<Category> = emptyList(),
    val errors: Set<InputError> = emptySet(),
    val isLoading: Boolean = true,
    val isSaving: Boolean = false
) {
    val visibleCategories: List<Category> get() = categories.filter { it.type == type }
}

class EditTransactionViewModel(
    private val editId: Long?,
    private val transactionRepository: TransactionRepository,
    categoryRepository: CategoryRepository,
    private val validate: ValidateTransactionInputUseCase = ValidateTransactionInputUseCase()
) : ViewModel() {

    private val _state = MutableStateFlow(EditUiState())
    val state: StateFlow<EditUiState> = _state.asStateFlow()

    // Сигнал «закрыть экран» после сохранения или удаления
    private val _events = Channel<Unit>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        viewModelScope.launch {
            categoryRepository.observeAll().collect { list ->
                _state.update { it.copy(categories = list) }
            }
        }
        if (editId != null) {
            viewModelScope.launch {
                val transaction = transactionRepository.getById(editId)
                _state.update { s ->
                    if (transaction == null) {
                        s.copy(isLoading = false)
                    } else {
                        s.copy(
                            isEditing = true,
                            type = transaction.type,
                            amountText = minorToInputText(transaction.amountMinor),
                            categoryId = transaction.category.id,
                            note = transaction.note,
                            date = transaction.date,
                            isLoading = false
                        )
                    }
                }
            }
        } else {
            _state.update { it.copy(isLoading = false) }
        }
    }

    fun onTypeChange(type: TransactionType) = _state.update { s ->
        val keepCategory = s.categories.firstOrNull { it.id == s.categoryId }?.type == type
        s.copy(type = type, categoryId = if (keepCategory) s.categoryId else null)
    }

    fun onAmountChange(text: String) = _state.update { s ->
        val cleaned = text.filter { it.isDigit() || it == ',' || it == '.' }.take(13)
        s.copy(
            amountText = cleaned,
            errors = s.errors.filterNot { it.isAmountError }.toSet()
        )
    }

    fun onCategorySelect(id: Long) = _state.update { s ->
        s.copy(categoryId = id, errors = s.errors - InputError.CATEGORY_MISSING)
    }

    fun onNoteChange(text: String) = _state.update {
        it.copy(note = text.take(ValidateTransactionInputUseCase.MAX_NOTE_LENGTH))
    }

    fun onDateChange(date: LocalDate) = _state.update {
        it.copy(date = date, errors = it.errors - InputError.DATE_IN_FUTURE)
    }

    fun save() {
        val s = _state.value
        if (s.isSaving) return

        when (val result = validate(TransactionInput(s.amountText, s.categoryId, s.note, s.date))) {
            is ValidationResult.Invalid -> _state.update { it.copy(errors = result.errors) }
            is ValidationResult.Valid -> {
                val category = s.categories.firstOrNull { it.id == s.categoryId } ?: return
                _state.update { it.copy(isSaving = true, errors = emptySet()) }
                viewModelScope.launch {
                    transactionRepository.save(
                        Transaction(
                            id = editId ?: 0L,
                            amountMinor = result.amountMinor,
                            type = s.type,
                            category = category,
                            note = s.note.trim(),
                            date = s.date
                        )
                    )
                    _events.send(Unit)
                }
            }
        }
    }

    fun delete() {
        val id = editId ?: return
        viewModelScope.launch {
            transactionRepository.delete(id)
            _events.send(Unit)
        }
    }

    companion object {
        fun factory(container: AppContainer, editId: Long?): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    EditTransactionViewModel(
                        editId,
                        container.transactionRepository,
                        container.categoryRepository
                    )
                }
            }
    }
}