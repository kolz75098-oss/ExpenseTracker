package com.example.expensetracker.domain.model

import java.time.LocalDate

enum class TransactionType { EXPENSE, INCOME }

data class Category(
    val id: Long = 0,
    val name: String,
    val iconKey: String,
    val color: Long,              // ARGB, например 0xFF66BB6A
    val type: TransactionType
)

data class Transaction(
    val id: Long = 0,
    val amountMinor: Long,        // сумма в копейках, чтобы не терять точность
    val type: TransactionType,
    val category: Category,
    val note: String,
    val date: LocalDate
)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val reminderEnabled: Boolean = false
)