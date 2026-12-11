package com.example.expensetracker

import android.app.Application
import com.example.expensetracker.di.AppContainer
import com.example.expensetracker.notification.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ExpenseApp : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createChannel(this)
        NotificationHelper.showReminder(this)
        appScope.launch { container.categoryRepository.seedDefaultsIfEmpty() }
    }
}