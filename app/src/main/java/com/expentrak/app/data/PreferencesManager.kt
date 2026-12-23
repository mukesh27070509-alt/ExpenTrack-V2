package com.expentrak.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Local SharedPreferences wrapper storing budget target, currency symbol, theme mode,
 * and UPI auto-capture toggles. Everything stays exclusively on the user's device.
 */
class PreferencesManager(context: Context) {
    private val prefs = context.getSharedPreferences("expentrak_prefs", Context.MODE_PRIVATE)

    private val _monthlyBudget = MutableStateFlow(prefs.getFloat(KEY_MONTHLY_BUDGET, 25000f).toDouble())
    val monthlyBudget: StateFlow<Double> = _monthlyBudget.asStateFlow()

    private val _currencySymbol = MutableStateFlow(prefs.getString(KEY_CURRENCY, "₹") ?: "₹")
    val currencySymbol: StateFlow<String> = _currencySymbol.asStateFlow()

    private val _darkTheme = MutableStateFlow(prefs.getBoolean(KEY_DARK_THEME, true))
    val darkTheme: StateFlow<Boolean> = _darkTheme.asStateFlow()

    private val _autoCaptureUpi = MutableStateFlow(prefs.getBoolean(KEY_AUTO_CAPTURE_UPI, true))
    val autoCaptureUpi: StateFlow<Boolean> = _autoCaptureUpi.asStateFlow()

    private val _lastSyncNote = MutableStateFlow(prefs.getString(KEY_LAST_SYNC, "Ready for local capture") ?: "Ready for local capture")
    val lastSyncNote: StateFlow<String> = _lastSyncNote.asStateFlow()

    fun setMonthlyBudget(amount: Double) {
        val safe = amount.coerceAtLeast(0.0)
        prefs.edit().putFloat(KEY_MONTHLY_BUDGET, safe.toFloat()).apply()
        _monthlyBudget.value = safe
    }

    fun setCurrencySymbol(symbol: String) {
        val clean = symbol.trim().ifEmpty { "₹" }
        prefs.edit().putString(KEY_CURRENCY, clean).apply()
        _currencySymbol.value = clean
    }

    fun setDarkTheme(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_THEME, enabled).apply()
        _darkTheme.value = enabled
    }

    fun setAutoCaptureUpi(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_CAPTURE_UPI, enabled).apply()
        _autoCaptureUpi.value = enabled
    }

    fun isAutoCaptureUpiEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_CAPTURE_UPI, true)

    fun setLastSyncNote(note: String) {
        prefs.edit().putString(KEY_LAST_SYNC, note).apply()
        _lastSyncNote.value = note
    }

    companion object {
        private const val KEY_MONTHLY_BUDGET = "monthly_budget"
        private const val KEY_CURRENCY = "currency_symbol"
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_AUTO_CAPTURE_UPI = "auto_capture_upi"
        private const val KEY_LAST_SYNC = "last_sync_note"
    }
}
