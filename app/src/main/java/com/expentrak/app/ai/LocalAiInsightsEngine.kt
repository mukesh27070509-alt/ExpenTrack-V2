package com.expentrak.app.ai

import com.expentrak.app.data.Expense
import com.expentrak.app.data.ExpenseCategory
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

enum class InsightTone { POSITIVE, INFO, WARNING, ALERT }

data class AiInsight(
    val title: String,
    val message: String,
    val tone: InsightTone,
    val metricBadge: String? = null
)

/**
 * Generates actionable financial insights 100% locally on the user's phone.
 */
object LocalAiInsightsEngine {

    fun generate(
        monthExpenses: List<Expense>,
        allExpenses: List<Expense>,
        monthlyBudget: Double,
        currencySymbol: String
    ): List<AiInsight> {
        if (allExpenses.isEmpty()) {
            return listOf(
                AiInsight(
                    title = "On-Device AI Ready",
                    message = "Log your first expense on Home or connect GPay/UPI alerts. Every prediction and insight runs privately on your phone.",
                    tone = InsightTone.INFO,
                    metricBadge = "100% Local"
                )
            )
        }

        val insights = mutableListOf<AiInsight>()
        val monthSpent = monthExpenses.sumOf { it.amount }
        val cal = Calendar.getInstance()
        val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(28)
        val remainingDays = (daysInMonth - dayOfMonth).coerceAtLeast(1)
        val dailyBurn = monthSpent / dayOfMonth
        val projectedSpend = dailyBurn * daysInMonth

        // 1. Budget pace & forecast
        if (monthlyBudget > 0) {
            val budgetLeft = monthlyBudget - monthSpent
            val pctUsed = ((monthSpent / monthlyBudget) * 100).toInt()
            if (budgetLeft < 0) {
                insights += AiInsight(
                    title = "Budget Exceeded",
                    message = "You're ${fmt(currencySymbol, -budgetLeft)} over your monthly budget. Try pausing non-essential categories for the next $remainingDays days.",
                    tone = InsightTone.ALERT,
                    metricBadge = "$pctUsed% used"
                )
            } else if (projectedSpend > monthlyBudget * 1.06) {
                val safeDaily = budgetLeft / remainingDays
                insights += AiInsight(
                    title = "Pace Alert",
                    message = "At ${fmt(currencySymbol, dailyBurn)}/day you may hit ${fmt(currencySymbol, projectedSpend)} this month. Aim for ${fmt(currencySymbol, safeDaily)}/day to stay under budget.",
                    tone = InsightTone.WARNING,
                    metricBadge = "Forecast"
                )
            } else {
                val safeDaily = budgetLeft / remainingDays
                insights += AiInsight(
                    title = "Right On Track",
                    message = "Great discipline! You can comfortably spend up to ${fmt(currencySymbol, safeDaily)}/day for the rest of the month.",
                    tone = InsightTone.POSITIVE,
                    metricBadge = "$pctUsed% used"
                )
            }
        }

        // 2. Top category concentration
        if (monthExpenses.isNotEmpty()) {
            val grouped = monthExpenses.groupBy { it.category }
                .mapValues { (_, list) -> list.sumOf { it.amount } }
                .entries
                .sortedByDescending { it.value }
            val top = grouped.first()
            val share = ((top.value / monthSpent.coerceAtLeast(1.0)) * 100).toInt()
            insights += AiInsight(
                title = "${top.key.label} Leads Spending",
                message = "${top.key.label} accounts for $share% (${fmt(currencySymbol, top.value)}) of your spending this month.",
                tone = if (share >= 45) InsightTone.WARNING else InsightTone.INFO,
                metricBadge = "$share% share"
            )
        }

        // 3. AI auto-organization ratio
        val aiCount = allExpenses.count { it.aiCategorized }
        if (aiCount > 0) {
            insights += AiInsight(
                title = "Smart Organization",
                message = "Your on-device AI auto-organized $aiCount of ${allExpenses.size} expenses and keeps improving with every save.",
                tone = InsightTone.POSITIVE,
                metricBadge = "AI Active"
            )
        }

        // 4. Anomaly detection (largest recent expense vs average)
        if (monthExpenses.size >= 4) {
            val avg = monthSpent / monthExpenses.size
            val outlier = monthExpenses.maxByOrNull { it.amount }
            if (outlier != null && outlier.amount > avg * 2.8) {
                insights += AiInsight(
                    title = "Notable Expense Detected",
                    message = "\"${outlier.note.ifBlank { outlier.category.label }}\" (${fmt(currencySymbol, outlier.amount)}) is ${(outlier.amount / avg).toInt()}× your average transaction.",
                    tone = InsightTone.INFO,
                    metricBadge = "Outlier"
                )
            }
        }

        return insights.take(4)
    }

    private fun fmt(symbol: String, amount: Double): String {
        val nf = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
            maximumFractionDigits = 0
        }
        return "$symbol${nf.format(amount)}"
    }
}
