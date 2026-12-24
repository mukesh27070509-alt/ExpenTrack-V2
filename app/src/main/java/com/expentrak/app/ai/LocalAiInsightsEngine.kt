package com.expentrak.app.ai

import com.expentrak.app.data.Expense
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
 * Aurelia Insights Engine — generates actionable financial guidance 100% locally.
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
                    title = "Aurelia AI Ready",
                    message = "Log your first expense on Home or chat with Aurelia directly. Every prediction, reply, and insight runs privately on your device.",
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
                    message = "At ${fmt(currencySymbol, dailyBurn)}/day you may hit ${fmt(currencySymbol, projectedSpend)} this month. Aim for ${fmt(currencySymbol, safeDaily)}/day to stay within budget.",
                    tone = InsightTone.WARNING,
                    metricBadge = "Forecast"
                )
            } else {
                val safeDaily = budgetLeft / remainingDays
                insights += AiInsight(
                    title = "Well Paced",
                    message = "Refined discipline. You can comfortably spend up to ${fmt(currencySymbol, safeDaily)}/day for the rest of the month.",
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

        // 3. Aurelia auto-organization ratio
        val aiCount = allExpenses.count { it.aiCategorized }
        if (aiCount > 0) {
            insights += AiInsight(
                title = "Aurelia Organization",
                message = "Aurelia auto-classified $aiCount of ${allExpenses.size} expenses, including fuzzy Indian food & merchant matches.",
                tone = InsightTone.POSITIVE,
                metricBadge = "Aurelia v2"
            )
        }

        // 4. Anomaly detection
        if (monthExpenses.size >= 4) {
            val avg = monthSpent / monthExpenses.size
            val outlier = monthExpenses.maxByOrNull { it.amount }
            if (outlier != null && outlier.amount > avg * 2.8) {
                insights += AiInsight(
                    title = "Notable Expense",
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
