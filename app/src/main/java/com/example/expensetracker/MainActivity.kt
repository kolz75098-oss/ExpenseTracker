package com.example.expensetracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.expensetracker.ui.AppRoot
import com.example.expensetracker.ui.LocalAppContainer
import com.example.expensetracker.ui.theme.ExpenseTrackerTheme
import com.example.expensetracker.ui.MainViewModel

class MainActivity : ComponentActivity() {

    private val container by lazy { (application as ExpenseApp).container }

    private val mainViewModel: MainViewModel by viewModels {
        MainViewModel.factory(container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by mainViewModel.settings.collectAsStateWithLifecycle()
            settings?.let { current ->
                ExpenseTrackerTheme(themeMode = current.themeMode) {
                    CompositionLocalProvider(LocalAppContainer provides container) {
                        AppRoot()
                    }
                }
            }
        }
    }
}