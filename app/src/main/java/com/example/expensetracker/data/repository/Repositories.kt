package com.example.expensetracker.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.expensetracker.data.local.CategoryDao
import com.example.expensetracker.data.local.DefaultCategories
import com.example.expensetracker.data.local.TransactionDao
import com.example.expensetracker.data.local.toDomain
import com.example.expensetracker.data.local.toEntity
import com.example.expensetracker.domain.model.AppSettings
import com.example.expensetracker.domain.model.Category
import com.example.expensetracker.domain.model.ThemeMode
import com.example.expensetracker.domain.model.Transaction
import com.example.expensetracker.domain.repository.CategoryRepository
import com.example.expensetracker.domain.repository.DeleteCategoryResult
import com.example.expensetracker.domain.repository.SettingsRepository
import com.example.expensetracker.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TransactionRepositoryImpl(private val dao: TransactionDao) : TransactionRepository {

    override fun observeAll(): Flow<List<Transaction>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getById(id: Long): Transaction? = dao.getById(id)?.toDomain()

    override suspend fun save(transaction: Transaction) = dao.upsert(transaction.toEntity())

    override suspend fun delete(id: Long) = dao.delete(id)
}

class CategoryRepositoryImpl(private val dao: CategoryDao) : CategoryRepository {

    override fun observeAll(): Flow<List<Category>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getById(id: Long): Category? = dao.getById(id)?.toDomain()

    override suspend fun save(category: Category) = dao.upsert(category.toEntity())

    override suspend fun delete(id: Long): DeleteCategoryResult {
        val used = dao.usageCount(id)
        if (used > 0) return DeleteCategoryResult.InUse(used)
        dao.delete(id)
        return DeleteCategoryResult.Deleted
    }

    override suspend fun seedDefaultsIfEmpty() {
        if (dao.count() > 0) return
        dao.insertAll(DefaultCategories.all.map { it.toEntity() })
    }
}

private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsRepositoryImpl(context: Context) : SettingsRepository {

    private val store = context.applicationContext.dataStore

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val REMINDER = booleanPreferencesKey("reminder")
    }

    override val settings: Flow<AppSettings> = store.data.map { p ->
        AppSettings(
            themeMode = p[Keys.THEME]
                ?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } }
                ?: ThemeMode.SYSTEM,
            reminderEnabled = p[Keys.REMINDER] ?: false
        )
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        store.edit { it[Keys.THEME] = mode.name }
    }

    override suspend fun setReminderEnabled(enabled: Boolean) {
        store.edit { it[Keys.REMINDER] = enabled }
    }
}