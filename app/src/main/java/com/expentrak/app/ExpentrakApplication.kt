package com.expentrak.app

import android.app.Application
import com.expentrak.app.ai.LocalAiCategorizer
import com.expentrak.app.data.ExpenseRepository
import com.expentrak.app.data.ExpentrakDatabase
import com.expentrak.app.data.PreferencesManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ExpentrakApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: ExpentrakDatabase
        private set
    lateinit var preferences: PreferencesManager
        private set
    lateinit var aiCategorizer: LocalAiCategorizer
        private set
    lateinit var repository: ExpenseRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = ExpentrakDatabase.getInstance(this)
        preferences = PreferencesManager(this)
        aiCategorizer = LocalAiCategorizer()
        repository = ExpenseRepository(database.expenseDao(), aiCategorizer)

        appScope.launch {
            repository.refreshAiModel()
        }
    }
}
