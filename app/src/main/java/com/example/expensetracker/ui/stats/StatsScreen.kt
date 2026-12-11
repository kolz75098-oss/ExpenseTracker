package com.example.expensetracker.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.expensetracker.domain.model.TransactionType
import com.example.expensetracker.domain.usecase.CategoryShare
import com.example.expensetracker.ui.LocalAppContainer
import com.example.expensetracker.ui.components.AdaptiveContent
import com.example.expensetracker.ui.components.CategoryAvatar
import com.example.expensetracker.ui.components.DonutChart
import com.example.expensetracker.ui.components.DonutSlice
import com.example.expensetracker.ui.util.formatMoney
import com.example.expensetracker.ui.util.formatMonth
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen() {
    val container = LocalAppContainer.current
    val viewModel: StatsViewModel = viewModel(factory = StatsViewModel.factory(container))
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val slices = remember(state.shares) {
        state.shares.map { DonutSlice(it.fraction, Color(it.category.color)) }
    }
    val types = listOf(
        TransactionType.EXPENSE to "Расходы",
        TransactionType.INCOME to "Доходы"
    )

    Scaffold(topBar = { TopAppBar(title = { Text("Статистика") }) }) { padding ->
        AdaptiveContent(modifier = Modifier.padding(padding)) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "month") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = viewModel::previousMonth) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Предыдущий месяц"
                            )
                        }
                        Text(
                            text = formatMonth(state.month),
                            style = MaterialTheme.typography.titleLarge
                        )
                        IconButton(onClick = viewModel::nextMonth, enabled = state.canGoNext) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Следующий месяц"
                            )
                        }
                    }
                }

                item(key = "type") {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        types.forEachIndexed { index, (type, label) ->
                            SegmentedButton(
                                selected = state.type == type,
                                onClick = { viewModel.setType(type) },
                                shape = SegmentedButtonDefaults.itemShape(index, types.size),
                                label = { Text(label) }
                            )
                        }
                    }
                }

                item(key = "chart") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        DonutChart(slices = slices, modifier = Modifier.size(240.dp)) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (state.type == TransactionType.EXPENSE) "Расходы" else "Доходы",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatMoney(state.totalMinor),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (state.shares.isEmpty() && !state.isLoading) {
                    item(key = "empty") {
                        Text(
                            text = "За этот месяц нет данных",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp)
                        )
                    }
                } else {
                    items(state.shares, key = { it.category.id }) { share ->
                        ShareRow(share)
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareRow(share: CategoryShare) {
    val percent = (share.fraction * 100).roundToInt()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CategoryAvatar(share.category)
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(share.category.name, style = MaterialTheme.typography.bodyLarge)
                Text(
                    formatMoney(share.amountMinor),
                    style = MaterialTheme.typography.titleSmall
                )
            }
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { share.fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = Color(share.category.color),
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
        Text(
            text = if (percent == 0) "<1%" else "$percent%",
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.End,
            modifier = Modifier.width(44.dp)
        )
    }
}