package com.expentrak.app.ai

import com.expentrak.app.data.Expense
import com.expentrak.app.data.ExpenseCategory
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

data class AureliaAction(
    val label: String,
    val type: AureliaActionType,
    val amount: Double = 0.0,
    val note: String = "",
    val category: ExpenseCategory = ExpenseCategory.OTHERS,
    val payeeName: String = "",
    val payeeUpiId: String = "",
    val completed: Boolean = false
)

enum class AureliaActionType {
    LOG_EXPENSE,
    PAY_GPAY
}

data class AureliaChatMessage(
    val id: Long = System.nanoTime(),
    val isUser: Boolean,
    val text: String,
    val subtitle: String? = null,
    val actions: List<AureliaAction> = emptyList(),
    val timestamp: Long = System.currentTimeMillis()
)

data class AureliaReply(
    val text: String,
    val subtitle: String? = null,
    val actions: List<AureliaAction> = emptyList(),
    val autoLogged: ParsedQuickEntry? = null
)

/**
 * Aurelia Conversational Helper Bot — 100% on-device money concierge.
 * Understands:
 * - Natural expense logging ("250 chicken briyani", "fried rice 180", "masala dosa 70")
 * - Direct Google Pay commands ("Pay 250 for briyani on GPay", "Pay 500 to ramesh@okaxis")
 * - Spending & budget Q&A ("how much today?", "budget left", "food spending", "last 5")
 * - Category checks ("what category is fried rice?", "is briyani food?")
 * - Savings advice & greetings
 */
object AureliaAssistantEngine {

    fun welcomeMessage(): AureliaChatMessage = AureliaChatMessage(
        isUser = false,
        text = "Welcome! I'm Aurelia, your private on-device expense concierge.\n\nYou can log meals like \"250 chicken briyani\" or \"fried rice 180\", ask about your budget, or tell me \"Pay 150 on GPay\".",
        subtitle = "Aurelia v2 • 100% Offline & Private"
    )

    fun respond(
        userText: String,
        categorizer: LocalAiCategorizer,
        allExpenses: List<Expense>,
        monthExpenses: List<Expense>,
        monthlyBudget: Double,
        currencySymbol: String
    ): AureliaReply {
        val raw = userText.trim()
        val lower = raw.lowercase(Locale.ROOT)

        // 1. Greeting
        if (lower.matches(Regex("^(hi|hello|hey|hii|helo|yo|namaste|vanakkam|good\\s*(morning|afternoon|evening))\\b.*"))) {
            val todaySpent = todayTotal(allExpenses)
            val left = monthlyBudget - monthExpenses.sumOf { it.amount }
            return AureliaReply(
                text = "Hello! Today's spending is ${fmt(currencySymbol, todaySpent)}, and you have ${fmt(currencySymbol, left)} left in this month's budget.\n\nHow can I assist you?",
                subtitle = "Aurelia AI"
            )
        }

        // 2. Help / Capabilities
        if (lower.contains("help") || lower.contains("what can you do") || lower.contains("commands")) {
            return AureliaReply(
                text = "Here's what I can do for you privately on your phone:\n\n" +
                    "• Log expenses: \"250 chicken briyani\" or \"fried rice 180\"\n" +
                    "• Pay via GPay: \"Pay 250 for dosa on GPay\" or \"Pay 500 name@upi\"\n" +
                    "• Check totals: \"Spent today\", \"This month\", \"Budget left\"\n" +
                    "• Category lookup: \"How much on food?\" or \"What category is idli?\"\n" +
                    "• Recent log: \"Last 5 expenses\"",
                subtitle = "Aurelia Guide"
            )
        }

        // 3. Direct category test ("what category is fried rice", "is dosa food")
        if (lower.contains("what category") || lower.startsWith("categorize ") || lower.startsWith("is ")) {
            val cleaned = lower
                .replace(Regex("(what category is|what category|categorize|is|\\?|food|groceries|transport|shopping|bills)"), " ")
                .trim()
            if (cleaned.isNotEmpty()) {
                val pred = categorizer.predict(cleaned)
                return AureliaReply(
                    text = "I classify \"$cleaned\" as ${pred.category.label} (${(pred.confidence * 100).toInt()}% confidence).\nReason: ${pred.reason}.",
                    subtitle = "Aurelia v2 Classifier"
                )
            }
        }

        // 4. Parse expense or Google Pay payment command
        val parsed = NaturalLanguageParser.parse(raw, categorizer)
        if (parsed != null && !isQuestionAboutSpending(lower)) {
            val amountLabel = fmt(currencySymbol, parsed.amount)
            return if (parsed.isPaymentIntent) {
                val payeeDesc = when {
                    parsed.payeeUpiId.isNotBlank() -> parsed.payeeUpiId
                    parsed.payeeName.isNotBlank() -> parsed.payeeName
                    else -> parsed.note
                }
                AureliaReply(
                    text = "Ready to pay $amountLabel for \"$payeeDesc\" (${parsed.prediction.category.label}) via Google Pay.\n\nTap below to open GPay directly and confirm with your UPI PIN.",
                    subtitle = "Aurelia • GPay Direct",
                    actions = listOf(
                        AureliaAction(
                            label = "Pay $amountLabel on GPay",
                            type = AureliaActionType.PAY_GPAY,
                            amount = parsed.amount,
                            note = parsed.note,
                            category = parsed.prediction.category,
                            payeeName = parsed.payeeName,
                            payeeUpiId = parsed.payeeUpiId
                        ),
                        AureliaAction(
                            label = "Log $amountLabel as ${parsed.prediction.category.label}",
                            type = AureliaActionType.LOG_EXPENSE,
                            amount = parsed.amount,
                            note = parsed.note,
                            category = parsed.prediction.category
                        )
                    )
                )
            } else {
                AureliaReply(
                    text = "Logged $amountLabel under ${parsed.prediction.category.label} for \"${parsed.note}\".\n(${parsed.prediction.reason} • ${(parsed.prediction.confidence * 100).toInt()}% match)",
                    subtitle = "Saved by Aurelia v2",
                    autoLogged = parsed,
                    actions = listOf(
                        AureliaAction(
                            label = "Pay $amountLabel on GPay",
                            type = AureliaActionType.PAY_GPAY,
                            amount = parsed.amount,
                            note = parsed.note,
                            category = parsed.prediction.category
                        )
                    )
                )
            }
        }

        // 5. Bare GPay request without amount
        if (lower.contains("gpay") || lower.contains("google pay") || lower.contains("open upi")) {
            return AureliaReply(
                text = "Tap below to open Google Pay directly, or send me something like \"Pay 250 for briyani on GPay\" to prefill the amount.",
                subtitle = "Google Pay Direct",
                actions = listOf(
                    AureliaAction(
                        label = "Open Google Pay",
                        type = AureliaActionType.PAY_GPAY,
                        note = "Expentrak payment"
                    )
                )
            )
        }

        // 6. Budget / remaining balance
        if (lower.contains("budget") || lower.contains("left") || lower.contains("remaining") || lower.contains("balance")) {
            val monthSpent = monthExpenses.sumOf { it.amount }
            val left = monthlyBudget - monthSpent
            val cal = Calendar.getInstance()
            val daysLeft = (cal.getActualMaximum(Calendar.DAY_OF_MONTH) - cal.get(Calendar.DAY_OF_MONTH)).coerceAtLeast(1)
            return if (left >= 0) {
                val safeDaily = left / daysLeft
                AureliaReply(
                    text = "You have ${fmt(currencySymbol, left)} remaining out of your ${fmt(currencySymbol, monthlyBudget)} monthly budget.\n\nSafe daily spend for the next $daysLeft days: ${fmt(currencySymbol, safeDaily)}/day.",
                    subtitle = "Budget Summary"
                )
            } else {
                AureliaReply(
                    text = "You've exceeded your monthly budget of ${fmt(currencySymbol, monthlyBudget)} by ${fmt(currencySymbol, -left)}.\nI'd recommend pausing non-essential orders for the next $daysLeft days.",
                    subtitle = "Budget Alert"
                )
            }
        }

        // 7. Today's spending
        if (lower.contains("today")) {
            val today = todayExpenses(allExpenses)
            val total = today.sumOf { it.amount }
            val summary = if (today.isEmpty()) {
                "You haven't spent anything today yet — clean slate!"
            } else {
                val topList = today.take(3).joinToString("\n") {
                    "• ${it.note.ifBlank { it.category.label }} — ${fmt(currencySymbol, it.amount)}"
                }
                "You've spent ${fmt(currencySymbol, total)} today across ${today.size} expense${if (today.size == 1) "" else "s"}:\n$topList"
            }
            return AureliaReply(text = summary, subtitle = "Today's Snapshot")
        }

        // 8. Category-specific spending ("how much on food?", "transport spend")
        val matchedCategory = ExpenseCategory.entries.firstOrNull { cat ->
            lower.contains(cat.label.lowercase(Locale.ROOT)) ||
                (cat == ExpenseCategory.ENTERTAINMENT && (lower.contains("movie") || lower.contains("entertainment"))) ||
                (cat == ExpenseCategory.SUBSCRIPTIONS && lower.contains("subscription"))
        }
        if (matchedCategory != null) {
            val catExpenses = monthExpenses.filter { it.category == matchedCategory }
            val total = catExpenses.sumOf { it.amount }
            val monthTotal = monthExpenses.sumOf { it.amount }.coerceAtLeast(1.0)
            val share = ((total / monthTotal) * 100).toInt()
            return AureliaReply(
                text = "This month, you've spent ${fmt(currencySymbol, total)} on ${matchedCategory.label} ($share% of monthly spending across ${catExpenses.size} transaction${if (catExpenses.size == 1) "" else "s"}).",
                subtitle = "${matchedCategory.label} Report"
            )
        }

        // 9. Top category / biggest spend
        if (lower.contains("top") || lower.contains("most") || lower.contains("highest") || lower.contains("biggest")) {
            if (monthExpenses.isEmpty()) {
                return AureliaReply(
                    text = "No expenses recorded this month yet. Log a meal or scan your bank alerts to unlock insights.",
                    subtitle = "Top Spending"
                )
            }
            val topCat = monthExpenses.groupBy { it.category }
                .mapValues { (_, list) -> list.sumOf { it.amount } }
                .maxByOrNull { it.value }!!
            val largest = monthExpenses.maxByOrNull { it.amount }!!
            return AureliaReply(
                text = "Your highest category this month is ${topCat.key.label} at ${fmt(currencySymbol, topCat.value)}.\n\nSingle largest expense: \"${largest.note.ifBlank { largest.category.label }}\" (${fmt(currencySymbol, largest.amount)}).",
                subtitle = "Spending Leader"
            )
        }

        // 10. Recent / last expenses
        if (lower.contains("recent") || lower.contains("last") || lower.contains("history")) {
            val recent = allExpenses.take(5)
            return if (recent.isEmpty()) {
                AureliaReply(text = "Your expense log is currently empty.", subtitle = "Recent Activity")
            } else {
                val lines = recent.joinToString("\n") {
                    "• ${it.note.ifBlank { it.category.label }} (${it.category.label}) — ${fmt(currencySymbol, it.amount)}"
                }
                AureliaReply(text = "Your latest ${recent.size} expenses:\n\n$lines", subtitle = "Recent Activity")
            }
        }

        // 11. This month / overall total
        if (lower.contains("month") || lower.contains("total") || lower.contains("summary") || lower.contains("spent")) {
            val monthSpent = monthExpenses.sumOf { it.amount }
            val overallSpent = allExpenses.sumOf { it.amount }
            return AureliaReply(
                text = "This month: ${fmt(currencySymbol, monthSpent)} (${monthExpenses.size} transactions).\nOverall recorded: ${fmt(currencySymbol, overallSpent)}.",
                subtitle = "Spending Summary"
            )
        }

        // 12. Save / tips
        if (lower.contains("save") || lower.contains("tip") || lower.contains("advice")) {
            val insights = LocalAiInsightsEngine.generate(monthExpenses, allExpenses, monthlyBudget, currencySymbol)
            val tip = insights.firstOrNull()?.message ?: "Track every small snack and UPI payment — Aurelia automatically keeps them organized."
            return AureliaReply(text = tip, subtitle = "Aurelia Advice")
        }

        // 13. Fallback: try classifying the text cleanly
        val guess = categorizer.predict(raw)
        return if (guess.category != ExpenseCategory.OTHERS) {
            AureliaReply(
                text = "I recognized \"${raw}\" as ${guess.category.label} (${guess.reason}). Include an amount like \"200 $raw\" to log it immediately, or \"Pay 200 for $raw on GPay\".",
                subtitle = "Aurelia Suggestion"
            )
        } else {
            AureliaReply(
                text = "I'm ready to help! Try:\n• \"250 chicken briyani\" to log a meal\n• \"Pay 180 for fried rice on GPay\"\n• \"How much did I spend today?\"\n• \"Budget left\"",
                subtitle = "Aurelia AI"
            )
        }
    }

    private fun isQuestionAboutSpending(lower: String): Boolean {
        return lower.startsWith("how much") ||
            lower.startsWith("what is") ||
            lower.startsWith("what's") ||
            lower.startsWith("show ") ||
            lower.contains("last 5")
    }

    private fun todayExpenses(all: List<Expense>): List<Expense> {
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        return all.filter { it.timestamp >= start }
    }

    private fun todayTotal(all: List<Expense>): Double = todayExpenses(all).sumOf { it.amount }

    private fun fmt(symbol: String, amount: Double): String {
        val nf = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
            maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
        }
        val sign = if (amount < 0) "-" else ""
        return "$sign$symbol${nf.format(kotlin.math.abs(amount))}"
    }
}
