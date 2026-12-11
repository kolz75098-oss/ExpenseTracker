package com.example.expensetracker.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import com.example.expensetracker.domain.model.Transaction
import com.example.expensetracker.domain.model.TransactionType
import com.example.expensetracker.ui.theme.income
import com.example.expensetracker.ui.util.formatDayHeader
import com.example.expensetracker.ui.util.formatMoney

@Composable
fun TransactionRow(
    transaction: Transaction,
    modifier: Modifier = Modifier,
    showDate: Boolean = false,
    onClick: () -> Unit
) {
    val isIncome = transaction.type == TransactionType.INCOME
    val amountText = if (isIncome) {
        formatMoney(transaction.amountMinor, showPlus = true)
    } else {
        formatMoney(-transaction.amountMinor)
    }
    val supportText = listOfNotNull(
        if (showDate) formatDayHeader(transaction.date) else null,
        transaction.note.takeIf { it.isNotBlank() }
    ).joinToString(" · ").ifEmpty { if (isIncome) "Доход" else "Расход" }

    ListItem(
        modifier = modifier.clickable(onClick = onClick),
        leadingContent = { CategoryAvatar(transaction.category) },
        headlineContent = { Text(transaction.category.name) },
        supportingContent = {
            Text(supportText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        trailingContent = {
            Text(
                text = amountText,
                style = MaterialTheme.typography.titleMedium,
                color = if (isIncome) MaterialTheme.colorScheme.income
                else MaterialTheme.colorScheme.onSurface
            )
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}