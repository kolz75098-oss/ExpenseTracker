package com.example.expensetracker.di

import android.content.Context
import com.example.expensetracker.data.local.AppDatabase
import com.example.expensetracker.data.repository.CategoryRepositoryImpl
import com.example.expensetracker.data.repository.SettingsRepositoryImpl
import com.example.expensetracker.data.repository.TransactionRepositoryImpl
import com.example.expensetracker.domain.repository.CategoryRepository
import com.example.expensetracker.domain.repository.ReminderScheduler
import com.example.expensetracker.domain.repository.SettingsRepository
import com.example.expensetracker.domain.repository.TransactionRepository
import com.example.expensetracker.notification.WorkManagerReminderScheduler

class AppContainer(context: Context) {

    private val appContext = context.applicationContext
    private val database = AppDatabase.create(appContext)

    val transactionRepository: TransactionRepository =
        TransactionRepositoryImpl(database.transactionDao())
    val categoryRepository: CategoryRepository =
        CategoryRepositoryImpl(database.categoryDao())
    val settingsRepository: SettingsRepository = SettingsRepositoryImpl(appContext)
    val reminderScheduler: ReminderScheduler = WorkManagerReminderScheduler(appContext)
}