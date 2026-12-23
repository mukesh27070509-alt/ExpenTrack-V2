package com.expentrak.app.ai

import com.expentrak.app.data.ExpenseCategory
import com.expentrak.app.data.LearnedPattern
import java.util.Locale
import kotlin.math.min

data class AiPrediction(
    val category: ExpenseCategory,
    val confidence: Float,
    val reason: String
)

/**
 * 100% On-Device AI Categorizer.
 * Combines:
 * 1. User-trained local memory (learned from every correction/save)
 * 2. Weighted merchant & Indian/global keyword lexicon
 * 3. Amount-band priors (subtle tie-breaker when text is sparse)
 * Zero cloud calls, zero latency, complete privacy.
 */
class LocalAiCategorizer {

    @Volatile
    private var learnedPatterns: Map<String, LearnedPattern> = emptyMap()

    fun loadLearnedPatterns(patterns: List<LearnedPattern>) {
        learnedPatterns = patterns.associateBy { it.keyword.lowercase(Locale.ROOT) }
    }

    fun predict(text: String, amount: Double? = null): AiPrediction {
        val normalized = text.lowercase(Locale.ROOT).trim()
        if (normalized.isEmpty()) {
            val fallback = when {
                amount != null && amount in 1.0..180.0 -> AiPrediction(ExpenseCategory.FOOD, 0.35f, "Small amount pattern")
                amount != null && amount >= 10000.0 -> AiPrediction(ExpenseCategory.BILLS, 0.32f, "Large amount pattern")
                else -> AiPrediction(ExpenseCategory.OTHERS, 0.2f, "Add a note for smarter AI")
            }
            return fallback
        }

        val scores = mutableMapOf<ExpenseCategory, Float>()
        val reasons = mutableMapOf<ExpenseCategory, String>()

        val tokens = tokenize(normalized)

        // 1. Learned on-device memory (highest priority)
        for (token in tokens) {
            val learned = learnedPatterns[token]
            if (learned != null) {
                val cat = ExpenseCategory.fromName(learned.categoryName)
                val boost = 4.2f + min(learned.hitCount * 0.6f, 3.0f)
                scores[cat] = (scores[cat] ?: 0f) + boost
                reasons[cat] = "Learned from your past \"$token\""
            }
        }

        // 2. Built-in weighted merchant & keyword model
        for ((category, keywords) in keywordLexicon) {
            for ((keyword, weight) in keywords) {
                val matched = if (keyword.contains(' ')) {
                    normalized.contains(keyword)
                } else {
                    tokens.contains(keyword) || (keyword.length >= 4 && normalized.contains(keyword))
                }
                if (matched) {
                    scores[category] = (scores[category] ?: 0f) + weight
                    if (!reasons.containsKey(category)) {
                        reasons[category] = "Matched \"$keyword\""
                    }
                }
            }
        }

        if (scores.isEmpty()) {
            return AiPrediction(ExpenseCategory.OTHERS, 0.25f, "New merchant — I'll learn it when you save")
        }

        val sorted = scores.entries.sortedByDescending { it.value }
        val top = sorted.first()
        val total = scores.values.sum().coerceAtLeast(1f)
        val rawConfidence = (top.value / total) * 0.65f + min(top.value / 5.5f, 0.35f)
        val confidence = rawConfidence.coerceIn(0.35f, 0.98f)

        return AiPrediction(
            category = top.key,
            confidence = confidence,
            reason = reasons[top.key] ?: "On-device AI match"
        )
    }

    fun extractLearnableTokens(text: String): List<String> {
        return tokenize(text.lowercase(Locale.ROOT))
            .filter { it.length >= 3 && it !in stopWords && !it.all { ch -> ch.isDigit() } }
            .distinct()
            .take(4)
    }

    private fun tokenize(input: String): List<String> {
        return input
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
    }

    companion object {
        private val stopWords = setOf(
            "the", "and", "for", "paid", "sent", "via", "upi", "from", "with", "this",
            "that", "today", "money", "amount", "rs", "inr", "usd", "pay", "payment",
            "order", "purchase", "bought", "spend", "spent", "account", "bank", "debited"
        )

        private val keywordLexicon: Map<ExpenseCategory, List<Pair<String, Float>>> = mapOf(
            ExpenseCategory.FOOD to listOf(
                "swiggy" to 3.4f, "zomato" to 3.4f, "starbucks" to 3.2f, "cafe" to 2.6f,
                "coffee" to 2.8f, "tea" to 2.1f, "chai" to 2.4f, "restaurant" to 2.9f,
                "dinner" to 2.8f, "lunch" to 2.8f, "breakfast" to 2.8f, "pizza" to 2.9f,
                "burger" to 2.7f, "mcdonalds" to 3.0f, "kfc" to 3.0f, "dominos" to 3.2f,
                "biryani" to 2.8f, "snack" to 2.3f, "bakery" to 2.4f, "juice" to 2.0f,
                "food" to 2.8f, "meal" to 2.5f, "canteen" to 2.5f, "hotel" to 1.8f
            ),
            ExpenseCategory.GROCERIES to listOf(
                "blinkit" to 3.5f, "zepto" to 3.5f, "instamart" to 3.5f, "bigbasket" to 3.4f,
                "dmart" to 3.2f, "reliance smart" to 3.2f, "grocery" to 3.0f, "groceries" to 3.0f,
                "vegetables" to 2.8f, "veggies" to 2.6f, "fruits" to 2.6f, "milk" to 2.5f,
                "bread" to 2.1f, "supermarket" to 2.9f, "kirana" to 2.8f, "eggs" to 2.2f,
                "rice" to 2.0f, "market" to 2.0f, "fresh" to 1.8f
            ),
            ExpenseCategory.TRANSPORT to listOf(
                "uber" to 3.4f, "ola" to 3.3f, "rapido" to 3.4f, "metro" to 3.0f,
                "auto" to 2.6f, "cab" to 2.8f, "taxi" to 2.9f, "petrol" to 3.2f,
                "diesel" to 3.2f, "fuel" to 3.1f, "bus" to 2.6f, "train" to 2.8f,
                "parking" to 2.6f, "toll" to 2.8f, "fastag" to 3.2f, "irctc" to 3.0f
            ),
            ExpenseCategory.SHOPPING to listOf(
                "amazon" to 3.1f, "flipkart" to 3.2f, "myntra" to 3.4f, "ajio" to 3.3f,
                "meesho" to 3.2f, "nykaa" to 3.2f, "zudio" to 3.0f, "zara" to 3.2f,
                "h&m" to 3.1f, "shoes" to 2.6f, "shirt" to 2.5f, "dress" to 2.5f,
                "clothes" to 2.7f, "mall" to 2.4f, "shopping" to 3.0f, "electronics" to 2.8f,
                "gadget" to 2.6f, "watch" to 2.2f, "phone" to 2.2f
            ),
            ExpenseCategory.BILLS to listOf(
                "electricity" to 3.5f, "eb bill" to 3.5f, "bescom" to 3.5f, "tneb" to 3.5f,
                "water bill" to 3.4f, "gas bill" to 3.3f, "cylinder" to 3.0f, "wifi" to 3.2f,
                "broadband" to 3.3f, "jio" to 2.9f, "airtel" to 2.9f, "vi " to 2.4f,
                "recharge" to 3.1f, "rent" to 3.6f, "emi" to 3.5f, "loan" to 3.2f,
                "insurance" to 3.3f, "bill" to 2.8f, "maintenance" to 2.9f, "tax" to 2.8f
            ),
            ExpenseCategory.ENTERTAINMENT to listOf(
                "bookmyshow" to 3.4f, "movie" to 3.1f, "cinema" to 3.1f, "pvr" to 3.2f,
                "inox" to 3.2f, "concert" to 3.0f, "game" to 2.6f, "gaming" to 2.8f,
                "steam" to 3.0f, "playstation" to 3.0f, "bowling" to 2.8f, "party" to 2.7f,
                "club" to 2.6f, "outing" to 2.4f, "ticket" to 2.1f
            ),
            ExpenseCategory.HEALTH to listOf(
                "pharmacy" to 3.4f, "apollo" to 3.2f, "medplus" to 3.2f, "1mg" to 3.3f,
                "medicine" to 3.2f, "doctor" to 3.3f, "hospital" to 3.4f, "clinic" to 3.2f,
                "dentist" to 3.2f, "lab" to 2.5f, "checkup" to 3.0f, "gym" to 2.9f,
                "protein" to 2.4f, "fitness" to 2.6f, "health" to 2.9f
            ),
            ExpenseCategory.TRAVEL to listOf(
                "flight" to 3.5f, "indigo" to 3.4f, "airindia" to 3.4f, "makemytrip" to 3.5f,
                "goibibo" to 3.4f, "airbnb" to 3.4f, "booking.com" to 3.4f, "resort" to 3.2f,
                "trip" to 2.9f, "vacation" to 3.0f, "stay" to 2.3f, "luggage" to 2.6f
            ),
            ExpenseCategory.SUBSCRIPTIONS to listOf(
                "netflix" to 3.6f, "spotify" to 3.6f, "youtube premium" to 3.6f, "hotstar" to 3.5f,
                "prime" to 3.1f, "icloud" to 3.4f, "google one" to 3.4f, "chatgpt" to 3.5f,
                "subscription" to 3.3f, "membership" to 3.0f, "renewal" to 2.8f, "plan" to 1.8f
            ),
            ExpenseCategory.EDUCATION to listOf(
                "tuition" to 3.5f, "course" to 3.1f, "udemy" to 3.4f, "coursera" to 3.4f,
                "college" to 3.3f, "school" to 3.3f, "books" to 2.7f, "book" to 2.3f,
                "exam" to 3.0f, "fee" to 2.6f, "fees" to 2.8f, "stationery" to 3.0f
            ),
            ExpenseCategory.SALARY_TRANSFER to listOf(
                "transfer" to 2.5f, "sent to" to 2.4f, "friend" to 2.3f, "split" to 2.4f,
                "wallet" to 2.2f, "self" to 2.3f, "withdraw" to 2.5f, "atm" to 2.8f
            )
        )
    }
}
