package com.example.expensetracker.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.expensetracker.di.AppContainer
import com.example.expensetracker.domain.model.Transaction
import com.example.expensetracker.domain.repository.TransactionRepository
import com.example.expensetracker.domain.usecase.CalculateMonthSummaryUseCase
import com.example.expensetracker.domain.usecase.MonthSummary
import com.example.expensetracker.ui.LocalAppContainer
import com.example.expensetracker.ui.components.AdaptiveContent
import com.example.expensetracker.ui.components.TransactionRow
import com.example.expensetracker.ui.util.formatMoney
import com.example.expensetracker.ui.util.formatMonth
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth

// Состояние и ViewModel

data class HomeUiState(
    val month: YearMonth = YearMonth.now(),
    val summary: MonthSummary = MonthSummary(0L, 0L),
    val recent: List<Transaction> = emptyList(),
    val isLoading: Boolean = true
)

class HomeViewModel(
    transactionRepository: TransactionRepository,
    calculateSummary: CalculateMonthSummaryUseCase = CalculateMonthSummaryUseCase()
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = transactionRepository.observeAll()
        .map { transactions ->
            val month = YearMonth.now()
            HomeUiState(
                month = month,
                summary = calculateSummary(transactions, month),
                recent = transactions.take(5),
                isLoading = false
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { HomeViewModel(container.transactionRepository) }
        }
    }
}

// Экран

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onAddClick: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    onShowAllClick: () -> Unit
) {
    val container = LocalAppContainer.current
    val viewModel: HomeViewModel = viewModel(factory = HomeViewModel.factory(container))
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Мои расходы")
                        Text(
                            text = formatMonth(state.month),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddClick,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Добавить") }
            )
        }
    ) { padding ->
        AdaptiveContent(modifier = Modifier.padding(padding)) {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp)
            ) {
                item(key = "balance") { BalanceCard(state.summary) }

                item(key = "recent-header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Последние операции",
                            style = MaterialTheme.typography.titleMedium
                        )
                        TextButton(onClick = onShowAllClick) { Text("Все") }
                    }
                }

                if (state.recent.isEmpty() && !state.isLoading) {
                    item(key = "empty") {
                        Text(
                            text = "Пока нет операций.\nНажмите «Добавить», чтобы записать первую.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp)
                        )
                    }
                } else {
                    items(state.recent, key = { it.id }) { transaction ->
                        TransactionRow(
                            transaction = transaction,
                            showDate = true,
                            onClick = { onTransactionClick(transaction.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BalanceCard(summary: MonthSummary) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("Баланс за месяц", style = MaterialTheme.typography.labelLarge)
            Text(
                text = formatMoney(summary.balanceMinor),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                SummaryValue("Доходы", formatMoney(summary.incomeMinor), Modifier.weight(1f))
                SummaryValue("Расходы", formatMoney(summary.expenseMinor), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SummaryValue(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}