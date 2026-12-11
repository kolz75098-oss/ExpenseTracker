package com.example.expensetracker.domain.repository

import com.example.expensetracker.domain.model.AppSettings
import com.example.expensetracker.domain.model.Category
import com.example.expensetracker.domain.model.ThemeMode
import com.example.expensetracker.domain.model.Transaction
import kotlinx.coroutines.flow.Flow

interface TransactionRepository {
    fun observeAll(): Flow<List<Transaction>>
    suspend fun getById(id: Long): Transaction?
    // id == 0 -> новая запись, иначе обновление/восстановление
    suspend fun save(transaction: Transaction)
    suspend fun delete(id: Long)
}

sealed interface DeleteCategoryResult {
    data object Deleted : DeleteCategoryResult
    data class InUse(val transactionsCount: Int) : DeleteCategoryResult
}

interface CategoryRepository {
    fun observeAll(): Flow<List<Category>>
    suspend fun getById(id: Long): Category?
    suspend fun save(category: Category)
    suspend fun delete(id: Long): DeleteCategoryResult
    suspend fun seedDefaultsIfEmpty()
}

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setReminderEnabled(enabled: Boolean)
}

interface ReminderScheduler {
    fun schedule()
    fun cancel()
}