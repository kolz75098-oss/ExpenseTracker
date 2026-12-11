package com.example.expensetracker.ui.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.expensetracker.domain.model.Category
import com.example.expensetracker.domain.model.Transaction
import com.example.expensetracker.domain.model.TransactionType
import com.example.expensetracker.domain.usecase.SortOrder
import com.example.expensetracker.ui.LocalAppContainer
import com.example.expensetracker.ui.components.AdaptiveContent
import com.example.expensetracker.ui.components.CategoryAvatar
import com.example.expensetracker.ui.components.TransactionRow
import com.example.expensetracker.ui.util.formatDayHeader
import com.example.expensetracker.ui.util.formatMoney
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    onAddClick: () -> Unit,
    onTransactionClick: (Long) -> Unit
) {
    val container = LocalAppContainer.current
    val viewModel: TransactionsViewModel =
        viewModel(factory = TransactionsViewModel.factory(container))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Снекбар «Операция удалена · Отменить»
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is TransactionsEvent.Deleted -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "Операция удалена",
                        actionLabel = "Отменить",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoDelete(event.transaction)
                    }
                }
            }
        }
    }

    val groupByDay = state.filter.sort == SortOrder.DATE_DESC ||
            state.filter.sort == SortOrder.DATE_ASC
    val grouped = remember(state.items) { state.items.groupBy { it.date } }
    val categoriesForFilter = remember(state.categories, state.filter.type) {
        state.categories.filter { state.filter.type == null || it.type == state.filter.type }
    }
    val thisMonth = remember { YearMonth.now() }
    val lastMonth = remember { thisMonth.minusMonths(1) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Операции") },
                actions = { SortMenu(state.filter.sort, viewModel::setSort) }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Icon(Icons.Filled.Add, contentDescription = "Добавить операцию")
            }
        }
    ) { padding ->
        AdaptiveContent(modifier = Modifier.padding(padding)) {
            LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
                item(key = "search") {
                    SearchField(query = query, onChange = viewModel::onQueryChange)
                }

                item(key = "filters-type") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = state.filter.type == null,
                                onClick = { viewModel.setType(null) },
                                label = { Text("Все") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = state.filter.type == TransactionType.EXPENSE,
                                onClick = { viewModel.setType(TransactionType.EXPENSE) },
                                label = { Text("Расходы") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = state.filter.type == TransactionType.INCOME,
                                onClick = { viewModel.setType(TransactionType.INCOME) },
                                label = { Text("Доходы") }
                            )
                        }
                        item {
                            CategoryFilterChip(
                                categories = categoriesForFilter,
                                selectedId = state.filter.categoryId,
                                onSelect = viewModel::setCategory
                            )
                        }
                    }
                }

                item(key = "filters-period") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = state.filter.month == null,
                                onClick = { viewModel.setMonth(null) },
                                label = { Text("Всё время") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = state.filter.month == thisMonth,
                                onClick = { viewModel.setMonth(thisMonth) },
                                label = { Text("Этот месяц") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = state.filter.month == lastMonth,
                                onClick = { viewModel.setMonth(lastMonth) },
                                label = { Text("Прошлый месяц") }
                            )
                        }
                    }
                }

                if (state.items.isEmpty() && !state.isLoading) {
                    item(key = "empty") {
                        EmptyState(
                            filterActive = state.filter.isActive,
                            onReset = viewModel::resetFilters,
                            onAdd = onAddClick
                        )
                    }
                } else if (groupByDay) {
                    grouped.forEach { (date, dayItems) ->
                        item(key = "day-${date.toEpochDay()}") {
                            DayHeader(date = date, dayItems = dayItems)
                        }
                        items(dayItems, key = { it.id }) { transaction ->
                            SwipeToDeleteRow(
                                transaction = transaction,
                                showDate = false,
                                onClick = { onTransactionClick(transaction.id) },
                                onDelete = { viewModel.delete(transaction) }
                            )
                        }
                    }
                } else {
                    items(state.items, key = { it.id }) { transaction ->
                        SwipeToDeleteRow(
                            transaction = transaction,
                            showDate = true,
                            onClick = { onTransactionClick(transaction.id) },
                            onDelete = { viewModel.delete(transaction) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        placeholder = { Text("Поиск по заметке и категории") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onChange("") }) {
                    Icon(Icons.Filled.Close, contentDescription = "Очистить поиск")
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(28.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
    )
}

@Composable
private fun CategoryFilterChip(
    categories: List<Category>,
    selectedId: Long?,
    onSelect: (Long?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = categories.firstOrNull { it.id == selectedId }

    Box {
        FilterChip(
            selected = selected != null,
            onClick = { expanded = true },
            label = { Text(selected?.name ?: "Категория") },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) }
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("Все категории") },
                onClick = {
                    onSelect(null)
                    expanded = false
                }
            )
            categories.forEach { category ->
                DropdownMenuItem(
                    text = { Text(category.name) },
                    leadingIcon = { CategoryAvatar(category, size = 28.dp) },
                    onClick = {
                        onSelect(category.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun SortMenu(current: SortOrder, onSelect: (SortOrder) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val options = listOf(
        SortOrder.DATE_DESC to "Сначала новые",
        SortOrder.DATE_ASC to "Сначала старые",
        SortOrder.AMOUNT_DESC to "Сначала крупные",
        SortOrder.AMOUNT_ASC to "Сначала мелкие"
    )
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Сортировка")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (order, label) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        onSelect(order)
                        expanded = false
                    },
                    trailingIcon = {
                        if (order == current) Icon(Icons.Filled.Check, contentDescription = null)
                    }
                )
            }
        }
    }
}

@Composable
private fun DayHeader(date: LocalDate, dayItems: List<Transaction>) {
    val net = dayItems.sumOf {
        if (it.type == TransactionType.INCOME) it.amountMinor else -it.amountMinor
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)
    ) {
        Text(
            text = formatDayHeader(date),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterStart)
        )
        Text(
            text = formatMoney(net, showPlus = true),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterEnd)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDeleteRow(
    transaction: Transaction,
    showDate: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else {
                false
            }
        }
    )
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Удалить",
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    ) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            TransactionRow(transaction = transaction, showDate = showDate, onClick = onClick)
        }
    }
}

@Composable
private fun EmptyState(filterActive: Boolean, onReset: () -> Unit, onAdd: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = if (filterActive) Icons.Filled.SearchOff else Icons.Filled.Receipt,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = if (filterActive) "Ничего не найдено" else "Операций пока нет",
            style = MaterialTheme.typography.titleMedium
        )
        if (filterActive) {
            OutlinedButton(onClick = onReset) { Text("Сбросить фильтры") }
        } else {
            Button(onClick = onAdd) { Text("Добавить операцию") }
        }
    }
}