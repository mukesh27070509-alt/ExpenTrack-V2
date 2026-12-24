package com.expentrak.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.expentrak.app.ExpentrakApplication
import com.expentrak.app.ai.AiInsight
import com.expentrak.app.ai.AiPrediction
import com.expentrak.app.ai.AureliaAction
import com.expentrak.app.ai.AureliaActionType
import com.expentrak.app.ai.AureliaAssistantEngine
import com.expentrak.app.ai.AureliaChatMessage
import com.expentrak.app.ai.LocalAiInsightsEngine
import com.expentrak.app.ai.NaturalLanguageParser
import com.expentrak.app.data.Expense
import com.expentrak.app.data.ExpenseCategory
import com.expentrak.app.data.HistoryFilter
import com.expentrak.app.data.PaymentSource
import com.expentrak.app.sync.BankSmsParserHelper
import com.expentrak.app.sync.TransactionParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

enum class AppTab(val label: String) {
    HISTORY("History"),
    HOME("Home"),
    AURELIA("Aurelia"),
    ANALYSIS("Analysis")
}

data class CategoryBreakdown(
    val category: ExpenseCategory,
    val total: Double,
    val share: Float
)

data class DaySpend(
    val label: String,
    val amount: Double
)

data class ExpentrakUiState(
    val allExpenses: List<Expense> = emptyList(),
    val filteredHistory: List<Expense> = emptyList(),
    val historyFilter: HistoryFilter = HistoryFilter.TODAY,
    val historyTotal: Double = 0.0,
    val monthExpenses: List<Expense> = emptyList(),
    val monthSpent: Double = 0.0,
    val overallSpent: Double = 0.0,
    val monthlyBudget: Double = 25000.0,
    val budgetLeft: Double = 25000.0,
    val currencySymbol: String = "₹",
    val darkTheme: Boolean = true,
    val autoCaptureUpi: Boolean = true,
    val lastSyncNote: String = "Ready for local capture",
    val learnedPatternsCount: Int = 0,
    val categoryBreakdown: List<CategoryBreakdown> = emptyList(),
    val last7DaysSpend: List<DaySpend> = emptyList(),
    val aiInsights: List<AiInsight> = emptyList()
)

class ExpentrakViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as ExpentrakApplication
    private val repository = app.repository
    private val prefs = app.preferences
    val aiCategorizer = app.aiCategorizer

    private val _selectedTab = MutableStateFlow(AppTab.HOME)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _historyFilter = MutableStateFlow(HistoryFilter.TODAY)
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _toastEvent = MutableSharedFlow<String>()
    val toastEvent = _toastEvent.asSharedFlow()

    private val _chatMessages = MutableStateFlow(listOf(AureliaAssistantEngine.welcomeMessage()))
    val chatMessages: StateFlow<List<AureliaChatMessage>> = _chatMessages.asStateFlow()

    val uiState: StateFlow<ExpentrakUiState> = combine(
        repository.allExpenses,
        _historyFilter,
        _searchQuery,
        prefs.monthlyBudget,
        prefs.currencySymbol,
        prefs.darkTheme,
        prefs.autoCaptureUpi,
        prefs.lastSyncNote,
        repository.learnedPatternsCount
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val all = values[0] as List<Expense>
        val filter = values[1] as HistoryFilter
        val query = values[2] as String
        val budget = values[3] as Double
        val symbol = values[4] as String
        val dark = values[5] as Boolean
        val autoUpi = values[6] as Boolean
        val syncNote = values[7] as String
        val learnedCount = values[8] as Int

        val now = System.currentTimeMillis()
        val monthStart = startOfMonth(now)
        val monthList = all.filter { it.timestamp >= monthStart }
        val monthSpent = monthList.sumOf { it.amount }
        val overallSpent = all.sumOf { it.amount }

        val periodList = filterByPeriod(all, filter, now)
        val searched = if (query.isBlank()) {
            periodList
        } else {
            val q = query.trim().lowercase(Locale.ROOT)
            periodList.filter {
                it.note.lowercase(Locale.ROOT).contains(q) ||
                    it.merchant.lowercase(Locale.ROOT).contains(q) ||
                    it.category.label.lowercase(Locale.ROOT).contains(q) ||
                    it.paymentSource.label.lowercase(Locale.ROOT).contains(q)
            }
        }

        val breakdown = buildCategoryBreakdown(monthList, monthSpent)
        val weeklyBars = buildLast7Days(all)
        val insights = LocalAiInsightsEngine.generate(monthList, all, budget, symbol)

        ExpentrakUiState(
            allExpenses = all,
            filteredHistory = searched,
            historyFilter = filter,
            historyTotal = searched.sumOf { it.amount },
            monthExpenses = monthList,
            monthSpent = monthSpent,
            overallSpent = overallSpent,
            monthlyBudget = budget,
            budgetLeft = budget - monthSpent,
            currencySymbol = symbol,
            darkTheme = dark,
            autoCaptureUpi = autoUpi,
            lastSyncNote = syncNote,
            learnedPatternsCount = learnedCount,
            categoryBreakdown = breakdown,
            last7DaysSpend = weeklyBars,
            aiInsights = insights
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ExpentrakUiState()
    )

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun selectHistoryFilter(filter: HistoryFilter) {
        _historyFilter.value = filter
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun predictCategory(note: String, amountText: String): AiPrediction {
        val amount = amountText.replace(",", "").toDoubleOrNull()
        return aiCategorizer.predict(note, amount)
    }

    fun parseQuickNaturalLanguage(input: String) =
        NaturalLanguageParser.parse(input, aiCategorizer)

    fun sendChatMessage(input: String) {
        val text = input.trim()
        if (text.isEmpty()) return

        val state = uiState.value
        val userMsg = AureliaChatMessage(isUser = true, text = text)
        val reply = AureliaAssistantEngine.respond(
            userText = text,
            categorizer = aiCategorizer,
            allExpenses = state.allExpenses,
            monthExpenses = state.monthExpenses,
            monthlyBudget = state.monthlyBudget,
            currencySymbol = state.currencySymbol
        )

        reply.autoLogged?.let { parsed ->
            saveExpense(
                amount = parsed.amount,
                category = parsed.prediction.category,
                note = parsed.note,
                source = PaymentSource.MANUAL,
                aiCategorized = true,
                aiConfidence = parsed.prediction.confidence
            )
        }

        val botMsg = AureliaChatMessage(
            isUser = false,
            text = reply.text,
            subtitle = reply.subtitle,
            actions = reply.actions
        )
        _chatMessages.value = _chatMessages.value + userMsg + botMsg
    }

    fun executeChatLogAction(messageId: Long, action: AureliaAction) {
        if (action.type != AureliaActionType.LOG_EXPENSE || action.completed) return
        saveExpense(
            amount = action.amount,
            category = action.category,
            note = action.note,
            source = PaymentSource.GPAY,
            aiCategorized = true,
            aiConfidence = 0.9f
        )
        markChatActionCompleted(messageId, action)
    }

    fun markChatActionCompleted(messageId: Long, action: AureliaAction) {
        _chatMessages.value = _chatMessages.value.map { msg ->
            if (msg.id == messageId) {
                msg.copy(
                    actions = msg.actions.map { item ->
                        if (item == action) item.copy(completed = true) else item
                    }
                )
            } else {
                msg
            }
        }
    }

    fun clearChatHistory() {
        _chatMessages.value = listOf(AureliaAssistantEngine.welcomeMessage())
    }

    fun saveExpense(
        amount: Double,
        category: ExpenseCategory,
        note: String,
        source: PaymentSource = PaymentSource.MANUAL,
        aiCategorized: Boolean = false,
        aiConfidence: Float = 0f,
        timestamp: Long = System.currentTimeMillis()
    ) {
        if (amount <= 0.0) return
        viewModelScope.launch {
            val cleanNote = note.trim()
            repository.saveExpense(
                Expense(
                    amount = amount,
                    categoryName = category.name,
                    note = cleanNote,
                    merchant = cleanNote,
                    timestamp = timestamp,
                    source = source.name,
                    aiCategorized = aiCategorized,
                    aiConfidence = aiConfidence
                ),
                learnFromChoice = true
            )
            _toastEvent.emit("Saved ${formatCurrency(uiState.value.currencySymbol, amount)} • ${category.label}")
        }
    }

    fun updateExpenseCategory(expense: Expense, newCategory: ExpenseCategory) {
        viewModelScope.launch {
            repository.updateExpense(
                expense.copy(
                    categoryName = newCategory.name,
                    aiCategorized = false
                )
            )
            _toastEvent.emit("Updated to ${newCategory.label} (AI learned)")
        }
    }

    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
            _toastEvent.emit("Expense removed")
        }
    }

    fun setMonthlyBudget(amount: Double) {
        prefs.setMonthlyBudget(amount)
        viewModelScope.launch {
            _toastEvent.emit("Monthly budget updated")
        }
    }

    fun toggleTheme() {
        prefs.setDarkTheme(!prefs.darkTheme.value)
    }

    fun setAutoCaptureUpi(enabled: Boolean) {
        prefs.setAutoCaptureUpi(enabled)
    }

    fun setCurrencySymbol(symbol: String) {
        prefs.setCurrencySymbol(symbol)
    }

    fun importPastedAlert(rawAlertText: String) {
        viewModelScope.launch {
            val parsed = TransactionParser.parseNotificationOrSms(
                rawText = rawAlertText,
                source = PaymentSource.BANK_SMS,
                categorizer = aiCategorizer
            )
            if (parsed == null) {
                _toastEvent.emit("Could not detect a debit amount in that alert")
                return@launch
            }
            val id = repository.saveExpense(parsed, learnFromChoice = false)
            if (id > 0) {
                prefs.setLastSyncNote("Imported ${parsed.merchant} (${parsed.category.label})")
                _toastEvent.emit("AI added ${formatCurrency(uiState.value.currencySymbol, parsed.amount)} • ${parsed.category.label}")
            } else {
                _toastEvent.emit("This alert was already imported")
            }
        }
    }

    fun scanBankSmsAlerts() {
        viewModelScope.launch {
            val found = withContext(Dispatchers.IO) {
                BankSmsParserHelper.scanRecentBankDebits(app, aiCategorizer, daysBack = 30)
            }
            if (found.isEmpty()) {
                _toastEvent.emit("No new bank debit SMS alerts found")
                return@launch
            }
            val added = repository.importExpenses(found)
            prefs.setLastSyncNote("Scanned SMS: $added new expenses")
            _toastEvent.emit("Added $added bank transactions privately on-device")
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAll()
            _toastEvent.emit("All local expenses cleared")
        }
    }

    companion object {
        fun formatCurrency(symbol: String, amount: Double): String {
            val nf = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
                maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
                minimumFractionDigits = 0
            }
            val sign = if (amount < 0) "-" else ""
            return "$sign$symbol${nf.format(kotlin.math.abs(amount))}"
        }

        private fun filterByPeriod(list: List<Expense>, filter: HistoryFilter, nowMs: Long): List<Expense> {
            val startMs = when (filter) {
                HistoryFilter.TODAY -> startOfDay(nowMs)
                HistoryFilter.THIS_WEEK -> startOfWeek(nowMs)
                HistoryFilter.THIS_MONTH -> startOfMonth(nowMs)
                HistoryFilter.OVERALL -> return list
            }
            return list.filter { it.timestamp >= startMs }
        }

        private fun startOfDay(ms: Long): Long = Calendar.getInstance().apply {
            timeInMillis = ms
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        private fun startOfWeek(ms: Long): Long = Calendar.getInstance().apply {
            timeInMillis = ms
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        private fun startOfMonth(ms: Long): Long = Calendar.getInstance().apply {
            timeInMillis = ms
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        private fun buildCategoryBreakdown(expenses: List<Expense>, total: Double): List<CategoryBreakdown> {
            if (expenses.isEmpty() || total <= 0.0) return emptyList()
            return expenses
                .groupBy { it.category }
                .map { (cat, items) ->
                    val sum = items.sumOf { it.amount }
                    CategoryBreakdown(
                        category = cat,
                        total = sum,
                        share = (sum / total).toFloat().coerceIn(0f, 1f)
                    )
                }
                .sortedByDescending { it.total }
        }

        private fun buildLast7Days(expenses: List<Expense>): List<DaySpend> {
            val dayLabels = arrayOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
            val result = mutableListOf<DaySpend>()
            val cal = Calendar.getInstance()
            for (offset in 6 downTo 0) {
                val dayCal = (cal.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, -offset)
                }
                val start = startOfDay(dayCal.timeInMillis)
                val end = start + 24L * 60L * 60L * 1000L
                val total = expenses.filter { it.timestamp in start until end }.sumOf { it.amount }
                val label = dayLabels[(dayCal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
                result.add(DaySpend(label = label, amount = total))
            }
            return result
        }
    }
}
