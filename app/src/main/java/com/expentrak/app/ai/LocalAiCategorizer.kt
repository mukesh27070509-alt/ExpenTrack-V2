package com.expentrak.app.ai

import com.expentrak.app.data.ExpenseCategory
import com.expentrak.app.data.LearnedPattern
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min

data class AiPrediction(
    val category: ExpenseCategory,
    val confidence: Float,
    val reason: String
)

/**
 * Aurelia v2 — 100% On-Device Hybrid AI Categorizer.
 *
 * Improvements over v1:
 * 1. User-trained local memory (highest priority, learns from every save & correction)
 * 2. Multi-word phrase matcher with disambiguation rules (e.g. "fried rice", "egg rice",
 *    "curd rice" always map to FOOD and suppress raw "rice" -> GROCERIES)
 * 3. Comprehensive Indian & regional culinary/merchant lexicon (South & North Indian,
 *    Indo-Chinese, street food, UPI apps, Indian transit, bills & healthcare)
 * 4. Fuzzy edit-distance matching so spelling variations like "briyani", "biriyani",
 *    "dosai", "chappathi", "parota", "noodels", "coffie" classify accurately
 * 5. Smart amount-band tie-breakers when text is sparse
 *
 * Zero cloud calls, zero latency, complete privacy.
 */
class LocalAiCategorizer {

    @Volatile
    private var learnedPatterns: Map<String, LearnedPattern> = emptyMap()

    fun loadLearnedPatterns(patterns: List<LearnedPattern>) {
        learnedPatterns = patterns.associateBy { it.keyword.lowercase(Locale.ROOT) }
    }

    fun predict(text: String, amount: Double? = null): AiPrediction {
        val rawLower = text.lowercase(Locale.ROOT).trim()
        val normalized = rawLower
            .replace(Regex("[^a-z0-9\\s&]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        if (normalized.isEmpty()) {
            return when {
                amount != null && amount in 1.0..180.0 ->
                    AiPrediction(ExpenseCategory.FOOD, 0.36f, "Typical small food spend")
                amount != null && amount >= 10000.0 ->
                    AiPrediction(ExpenseCategory.BILLS, 0.34f, "Large recurring-style amount")
                else ->
                    AiPrediction(ExpenseCategory.OTHERS, 0.20f, "Add a note for Aurelia")
            }
        }

        val scores = mutableMapOf<ExpenseCategory, Float>()
        val reasons = mutableMapOf<ExpenseCategory, String>()
        val tokens = normalized.split(" ").filter { it.isNotBlank() }
        val suppressedKeywords = mutableSetOf<String>()

        // 1. Learned on-device memory (highest priority)
        for (token in tokens) {
            val learned = learnedPatterns[token]
            if (learned != null) {
                val cat = ExpenseCategory.fromName(learned.categoryName)
                val boost = 4.6f + min(learned.hitCount * 0.65f, 3.2f)
                scores[cat] = (scores[cat] ?: 0f) + boost
                reasons[cat] = "Learned from your \"$token\""
            }
        }
        // Check learned full phrase as well
        val learnedFull = learnedPatterns[normalized]
        if (learnedFull != null) {
            val cat = ExpenseCategory.fromName(learnedFull.categoryName)
            val boost = 5.4f + min(learnedFull.hitCount * 0.7f, 3.5f)
            scores[cat] = (scores[cat] ?: 0f) + boost
            reasons[cat] = "Remembered \"$normalized\""
        }

        // 2. High-priority multi-word phrase matching & disambiguation suppressions
        for (rule in phraseRules) {
            if (containsPhrase(normalized, rule.phrase)) {
                scores[rule.category] = (scores[rule.category] ?: 0f) + rule.weight
                if (!reasons.containsKey(rule.category)) {
                    reasons[rule.category] = "Matched \"${rule.phrase}\""
                }
                suppressedKeywords.addAll(rule.suppressKeywords)
            }
        }

        // 3. Exact & substring lexicon matching (respecting suppressions)
        for ((category, keywords) in keywordLexicon) {
            for ((keyword, weight) in keywords) {
                if (keyword in suppressedKeywords) continue

                val exactMatch = if (keyword.contains(' ')) {
                    containsPhrase(normalized, keyword)
                } else {
                    tokens.contains(keyword)
                }

                val substringMatch = !exactMatch && keyword.length >= 4 &&
                    !keyword.contains(' ') &&
                    tokens.any { it.contains(keyword) }

                if (exactMatch) {
                    scores[category] = (scores[category] ?: 0f) + weight
                    if (!reasons.containsKey(category)) {
                        reasons[category] = "Matched \"$keyword\""
                    }
                } else if (substringMatch) {
                    scores[category] = (scores[category] ?: 0f) + (weight * 0.85f)
                    if (!reasons.containsKey(category)) {
                        reasons[category] = "Matched \"$keyword\""
                    }
                }
            }
        }

        // 4. Fuzzy typo matching (catches "briyani", "biriyani", "dosai", "noodels", "coffie", etc.)
        if (scores.isEmpty() || (scores.values.maxOrNull() ?: 0f) < 2.2f) {
            for (token in tokens) {
                if (token.length < 4 || token in stopWords || token.all { it.isDigit() }) continue
                val fuzzyHit = findBestFuzzyMatch(token, suppressedKeywords)
                if (fuzzyHit != null) {
                    val (cat, matchedWord, weight, distance) = fuzzyHit
                    val factor = if (distance == 1) 0.90f else 0.78f
                    scores[cat] = (scores[cat] ?: 0f) + (weight * factor)
                    if (!reasons.containsKey(cat)) {
                        reasons[cat] = "Recognized \"$token\" ≈ $matchedWord"
                    }
                }
            }
        }

        if (scores.isEmpty()) {
            return AiPrediction(
                category = ExpenseCategory.OTHERS,
                confidence = 0.25f,
                reason = "New item — Aurelia learns when you save"
            )
        }

        val sorted = scores.entries.sortedByDescending { it.value }
        val top = sorted.first()
        val total = scores.values.sum().coerceAtLeast(1f)
        val rawConfidence = (top.value / total) * 0.65f + min(top.value / 4.8f, 0.35f)
        val confidence = rawConfidence.coerceIn(0.45f, 0.99f)

        return AiPrediction(
            category = top.key,
            confidence = confidence,
            reason = reasons[top.key] ?: "Aurelia AI match"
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

    private fun containsPhrase(normalizedText: String, phrase: String): Boolean {
        return normalizedText == phrase ||
            normalizedText.startsWith("$phrase ") ||
            normalizedText.endsWith(" $phrase") ||
            normalizedText.contains(" $phrase ")
    }

    private data class FuzzyHit(
        val category: ExpenseCategory,
        val matchedWord: String,
        val weight: Float,
        val distance: Int
    )

    private fun findBestFuzzyMatch(token: String, suppressed: Set<String>): FuzzyHit? {
        var best: FuzzyHit? = null
        val maxAllowed = when {
            token.length <= 5 -> 1
            token.length <= 9 -> 2
            else -> 2
        }

        for ((word, catWeight) in singleWordIndex) {
            if (word in suppressed) continue
            if (abs(token.length - word.length) > maxAllowed) continue
            if (token.first() != word.first()) continue // Fast filter keeps matching instant & accurate

            val dist = levenshtein(token, word, maxAllowed)
            if (dist <= maxAllowed) {
                val (cat, weight) = catWeight
                if (best == null || dist < best.distance || (dist == best.distance && weight > best.weight)) {
                    best = FuzzyHit(cat, word, weight, dist)
                }
            }
        }
        return best
    }

    /** Bounded Levenshtein distance (including adjacent transposition check for "briyani" <-> "biryani"). */
    private fun levenshtein(a: String, b: String, maxDist: Int): Int {
        val m = a.length
        val n = b.length
        if (abs(m - n) > maxDist) return maxDist + 1

        val dp = Array(m + 1) { IntArray(n + 1) }
        for (i in 0..m) dp[i][0] = i
        for (j in 0..n) dp[0][j] = j

        for (i in 1..m) {
            var rowMin = Int.MAX_VALUE
            for (j in 1..n) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var value = min(
                    min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                    dp[i - 1][j - 1] + cost
                )
                // Damerau transposition (e.g., "briyani" vs "biryani")
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    value = min(value, dp[i - 2][j - 2] + 1)
                }
                dp[i][j] = value
                if (value < rowMin) rowMin = value
            }
            if (rowMin > maxDist) return maxDist + 1
        }
        return dp[m][n]
    }

    private data class PhraseRule(
        val phrase: String,
        val category: ExpenseCategory,
        val weight: Float,
        val suppressKeywords: Set<String> = emptySet()
    )

    companion object {
        const val AI_NAME = "Aurelia"

        private val stopWords = setOf(
            "the", "and", "for", "paid", "sent", "via", "upi", "from", "with", "this",
            "that", "today", "money", "amount", "rs", "inr", "usd", "pay", "payment",
            "order", "purchase", "bought", "spend", "spent", "account", "bank", "debited",
            "gpay", "phonepe", "paytm", "bhim", "got", "had", "ate"
        )

        /**
         * High-priority multi-word phrase rules with disambiguation suppressions.
         * Prevents phrases like "fried rice" or "curd rice" from falling into GROCERIES ("rice").
         */
        private val phraseRules: List<PhraseRule> = listOf(
            // Rice dishes -> ALWAYS FOOD (suppress grocery "rice")
            PhraseRule("fried rice", ExpenseCategory.FOOD, 4.8f, setOf("rice")),
            PhraseRule("egg rice", ExpenseCategory.FOOD, 4.6f, setOf("rice", "eggs", "egg")),
            PhraseRule("chicken rice", ExpenseCategory.FOOD, 4.8f, setOf("rice")),
            PhraseRule("mutton rice", ExpenseCategory.FOOD, 4.8f, setOf("rice")),
            PhraseRule("veg rice", ExpenseCategory.FOOD, 4.5f, setOf("rice")),
            PhraseRule("ghee rice", ExpenseCategory.FOOD, 4.6f, setOf("rice")),
            PhraseRule("jeera rice", ExpenseCategory.FOOD, 4.6f, setOf("rice")),
            PhraseRule("curd rice", ExpenseCategory.FOOD, 4.6f, setOf("rice")),
            PhraseRule("lemon rice", ExpenseCategory.FOOD, 4.6f, setOf("rice")),
            PhraseRule("tomato rice", ExpenseCategory.FOOD, 4.6f, setOf("rice")),
            PhraseRule("tamarind rice", ExpenseCategory.FOOD, 4.6f, setOf("rice")),
            PhraseRule("coconut rice", ExpenseCategory.FOOD, 4.6f, setOf("rice")),
            PhraseRule("variety rice", ExpenseCategory.FOOD, 4.6f, setOf("rice")),
            PhraseRule("schezwan rice", ExpenseCategory.FOOD, 4.8f, setOf("rice")),
            PhraseRule("prawn rice", ExpenseCategory.FOOD, 4.7f, setOf("rice")),
            PhraseRule("mushroom rice", ExpenseCategory.FOOD, 4.6f, setOf("rice")),
            PhraseRule("paneer rice", ExpenseCategory.FOOD, 4.6f, setOf("rice")),
            PhraseRule("rice bowl", ExpenseCategory.FOOD, 4.4f, setOf("rice")),
            PhraseRule("sambar rice", ExpenseCategory.FOOD, 4.7f, setOf("rice")),
            PhraseRule("rasam rice", ExpenseCategory.FOOD, 4.7f, setOf("rice")),
            PhraseRule("puliyogare", ExpenseCategory.FOOD, 4.5f, setOf("rice")),

            // Grocery rice explicitly
            PhraseRule("rice bag", ExpenseCategory.GROCERIES, 4.6f),
            PhraseRule("basmati rice", ExpenseCategory.GROCERIES, 4.2f),
            PhraseRule("sona masoori", ExpenseCategory.GROCERIES, 4.4f),
            PhraseRule("kg rice", ExpenseCategory.GROCERIES, 4.6f),
            PhraseRule("raw rice", ExpenseCategory.GROCERIES, 4.5f),

            // Dosa, Idli & South Indian combos
            PhraseRule("masala dosa", ExpenseCategory.FOOD, 4.8f),
            PhraseRule("plain dosa", ExpenseCategory.FOOD, 4.6f),
            PhraseRule("onion dosa", ExpenseCategory.FOOD, 4.6f),
            PhraseRule("rava dosa", ExpenseCategory.FOOD, 4.6f),
            PhraseRule("set dosa", ExpenseCategory.FOOD, 4.6f),
            PhraseRule("ghee roast", ExpenseCategory.FOOD, 4.7f),
            PhraseRule("paper roast", ExpenseCategory.FOOD, 4.7f),
            PhraseRule("podidosa", ExpenseCategory.FOOD, 4.7f),
            PhraseRule("podi dosa", ExpenseCategory.FOOD, 4.7f),
            PhraseRule("neer dosa", ExpenseCategory.FOOD, 4.6f),
            PhraseRule("idli vada", ExpenseCategory.FOOD, 4.7f),
            PhraseRule("sambar vada", ExpenseCategory.FOOD, 4.6f),
            PhraseRule("medu vada", ExpenseCategory.FOOD, 4.6f),
            PhraseRule("kothu parotta", ExpenseCategory.FOOD, 4.8f),
            PhraseRule("kothu parota", ExpenseCategory.FOOD, 4.8f),
            PhraseRule("egg parotta", ExpenseCategory.FOOD, 4.6f, setOf("egg")),
            PhraseRule("full meals", ExpenseCategory.FOOD, 4.7f),
            PhraseRule("veg meals", ExpenseCategory.FOOD, 4.7f),
            PhraseRule("banana leaf", ExpenseCategory.FOOD, 4.1f),

            // Biryani variants
            PhraseRule("chicken biryani", ExpenseCategory.FOOD, 4.9f),
            PhraseRule("chicken briyani", ExpenseCategory.FOOD, 4.9f),
            PhraseRule("mutton biryani", ExpenseCategory.FOOD, 4.9f),
            PhraseRule("mutton briyani", ExpenseCategory.FOOD, 4.9f),
            PhraseRule("veg biryani", ExpenseCategory.FOOD, 4.8f),
            PhraseRule("veg briyani", ExpenseCategory.FOOD, 4.8f),
            PhraseRule("egg biryani", ExpenseCategory.FOOD, 4.8f, setOf("egg")),
            PhraseRule("egg briyani", ExpenseCategory.FOOD, 4.8f, setOf("egg")),
            PhraseRule("dum biryani", ExpenseCategory.FOOD, 4.9f),
            PhraseRule("dum briyani", ExpenseCategory.FOOD, 4.9f),
            PhraseRule("hyderabadi biryani", ExpenseCategory.FOOD, 4.9f),
            PhraseRule("ambur biryani", ExpenseCategory.FOOD, 4.9f),
            PhraseRule("dindigul biryani", ExpenseCategory.FOOD, 4.9f),
            PhraseRule("bucket biryani", ExpenseCategory.FOOD, 4.9f),
            PhraseRule("fish biryani", ExpenseCategory.FOOD, 4.8f),
            PhraseRule("prawn biryani", ExpenseCategory.FOOD, 4.8f),
            PhraseRule("paneer biryani", ExpenseCategory.FOOD, 4.8f),

            // North Indian, Indo-Chinese & Drinks (suppress grocery "milk"/"bread")
            PhraseRule("milk shake", ExpenseCategory.FOOD, 4.5f, setOf("milk")),
            PhraseRule("milkshake", ExpenseCategory.FOOD, 4.5f, setOf("milk")),
            PhraseRule("badam milk", ExpenseCategory.FOOD, 4.4f, setOf("milk")),
            PhraseRule("rose milk", ExpenseCategory.FOOD, 4.4f, setOf("milk")),
            PhraseRule("cold coffee", ExpenseCategory.FOOD, 4.5f, setOf("milk")),
            PhraseRule("filter coffee", ExpenseCategory.FOOD, 4.6f),
            PhraseRule("garlic bread", ExpenseCategory.FOOD, 4.5f, setOf("bread")),
            PhraseRule("bread omelette", ExpenseCategory.FOOD, 4.6f, setOf("bread", "egg")),
            PhraseRule("bread omlet", ExpenseCategory.FOOD, 4.6f, setOf("bread", "egg")),
            PhraseRule("ice cream", ExpenseCategory.FOOD, 4.5f),
            PhraseRule("pani puri", ExpenseCategory.FOOD, 4.7f),
            PhraseRule("bhel puri", ExpenseCategory.FOOD, 4.6f),
            PhraseRule("sev puri", ExpenseCategory.FOOD, 4.6f),
            PhraseRule("dahi puri", ExpenseCategory.FOOD, 4.6f),
            PhraseRule("pav bhaji", ExpenseCategory.FOOD, 4.7f),
            PhraseRule("chole bhature", ExpenseCategory.FOOD, 4.7f),
            PhraseRule("vada pav", ExpenseCategory.FOOD, 4.7f),
            PhraseRule("butter chicken", ExpenseCategory.FOOD, 4.8f),
            PhraseRule("butter naan", ExpenseCategory.FOOD, 4.7f),
            PhraseRule("garlic naan", ExpenseCategory.FOOD, 4.7f),
            PhraseRule("paneer butter masala", ExpenseCategory.FOOD, 4.9f),
            PhraseRule("chilli chicken", ExpenseCategory.FOOD, 4.7f),
            PhraseRule("gobi manchurian", ExpenseCategory.FOOD, 4.7f),
            PhraseRule("hakka noodles", ExpenseCategory.FOOD, 4.7f),
            PhraseRule("chicken noodles", ExpenseCategory.FOOD, 4.7f),
            PhraseRule("egg noodles", ExpenseCategory.FOOD, 4.6f, setOf("egg")),
            PhraseRule("egg puffs", ExpenseCategory.FOOD, 4.4f, setOf("egg")),
            PhraseRule("chicken puff", ExpenseCategory.FOOD, 4.4f),
            PhraseRule("veg puff", ExpenseCategory.FOOD, 4.4f),
            PhraseRule("tender coconut", ExpenseCategory.FOOD, 4.2f),
            PhraseRule("sugarcane juice", ExpenseCategory.FOOD, 4.4f),
            PhraseRule("lemon juice", ExpenseCategory.FOOD, 4.2f),
            PhraseRule("saravana bhavan", ExpenseCategory.FOOD, 4.7f),
            PhraseRule("sangeetha", ExpenseCategory.FOOD, 4.5f),
            PhraseRule("burger king", ExpenseCategory.FOOD, 4.7f),
            PhraseRule("pizza hut", ExpenseCategory.FOOD, 4.7f),
            PhraseRule("food court", ExpenseCategory.FOOD, 4.6f),
            PhraseRule("egg curry", ExpenseCategory.FOOD, 4.5f, setOf("egg")),
            PhraseRule("egg fry", ExpenseCategory.FOOD, 4.4f, setOf("egg")),
            PhraseRule("fish fry", ExpenseCategory.FOOD, 4.5f),
            PhraseRule("chicken 65", ExpenseCategory.FOOD, 4.7f),
            PhraseRule("chicken lollypop", ExpenseCategory.FOOD, 4.7f),
            PhraseRule("chicken lollipop", ExpenseCategory.FOOD, 4.7f),
            PhraseRule("grill chicken", ExpenseCategory.FOOD, 4.7f),
            PhraseRule("tandoori chicken", ExpenseCategory.FOOD, 4.7f),

            // Transport / Travel ticket disambiguations
            PhraseRule("bus ticket", ExpenseCategory.TRANSPORT, 4.6f, setOf("ticket")),
            PhraseRule("train ticket", ExpenseCategory.TRANSPORT, 4.6f, setOf("ticket")),
            PhraseRule("metro ticket", ExpenseCategory.TRANSPORT, 4.6f, setOf("ticket")),
            PhraseRule("flight ticket", ExpenseCategory.TRAVEL, 4.8f, setOf("ticket")),
            PhraseRule("movie ticket", ExpenseCategory.ENTERTAINMENT, 4.7f),
            PhraseRule("petrol bunk", ExpenseCategory.TRANSPORT, 4.6f),
            PhraseRule("gas cylinder", ExpenseCategory.BILLS, 4.7f),
            PhraseRule("water can", ExpenseCategory.GROCERIES, 4.0f),
            PhraseRule("reliance smart", ExpenseCategory.GROCERIES, 4.4f),
            PhraseRule("youtube premium", ExpenseCategory.SUBSCRIPTIONS, 4.7f),
            PhraseRule("amazon prime", ExpenseCategory.SUBSCRIPTIONS, 4.6f, setOf("amazon")),
            PhraseRule("google one", ExpenseCategory.SUBSCRIPTIONS, 4.5f),
            PhraseRule("eb bill", ExpenseCategory.BILLS, 4.6f),
            PhraseRule("electricity bill", ExpenseCategory.BILLS, 4.7f),
            PhraseRule("water bill", ExpenseCategory.BILLS, 4.6f),
            PhraseRule("wifi bill", ExpenseCategory.BILLS, 4.6f),
            PhraseRule("mobile recharge", ExpenseCategory.BILLS, 4.6f),
            PhraseRule("house rent", ExpenseCategory.BILLS, 4.8f),
            PhraseRule("room rent", ExpenseCategory.BILLS, 4.8f),
            PhraseRule("blood test", ExpenseCategory.HEALTH, 4.6f),
            PhraseRule("health checkup", ExpenseCategory.HEALTH, 4.6f),
            PhraseRule("college fee", ExpenseCategory.EDUCATION, 4.6f),
            PhraseRule("school fee", ExpenseCategory.EDUCATION, 4.6f),
            PhraseRule("exam fee", ExpenseCategory.EDUCATION, 4.6f),
            PhraseRule("sent to", ExpenseCategory.SALARY_TRANSFER, 3.0f)
        )

        private val keywordLexicon: Map<ExpenseCategory, List<Pair<String, Float>>> = mapOf(
            ExpenseCategory.FOOD to listOf(
                // Delivery apps & chains
                "swiggy" to 4.0f, "zomato" to 4.0f, "eatsure" to 3.8f, "starbucks" to 3.8f,
                "dominos" to 3.9f, "mcdonalds" to 3.8f, "kfc" to 3.8f, "subway" to 3.7f,
                "haldiram" to 3.6f, "a2b" to 3.8f, "barbeque" to 3.7f, "baskin" to 3.6f,
                "dunkin" to 3.5f, "chaayos" to 3.7f, "darshini" to 3.6f, "mess" to 3.2f,
                "dhaba" to 3.4f, "eatery" to 3.4f, "bistro" to 3.4f, "bakery" to 3.3f,
                "cafe" to 3.4f, "canteen" to 3.4f, "restaurant" to 3.6f, "hotel" to 2.2f,
                // South Indian classics + common spellings
                "dosa" to 3.9f, "dosai" to 3.9f, "idli" to 3.9f, "idly" to 3.9f,
                "vada" to 3.7f, "vadai" to 3.7f, "pongal" to 3.8f, "upma" to 3.7f,
                "poori" to 3.7f, "puri" to 3.6f, "uttapam" to 3.8f, "uthappam" to 3.8f,
                "appam" to 3.7f, "idiappam" to 3.7f, "idiyappam" to 3.7f, "puttu" to 3.7f,
                "parotta" to 3.9f, "parota" to 3.9f, "porotta" to 3.9f, "kothu" to 3.8f,
                "sambar" to 3.5f, "rasam" to 3.4f, "paniyaram" to 3.7f, "chutney" to 3.2f,
                "meals" to 3.6f, "tiffin" to 3.7f, "thali" to 3.7f, "bisi" to 3.2f,
                // Biryani & rice variants
                "biryani" to 4.1f, "briyani" to 4.1f, "biriyani" to 4.1f, "birani" to 4.0f,
                "pulao" to 3.8f, "pulav" to 3.8f, "mandi" to 3.9f, "khichdi" to 3.6f,
                // North Indian & breads
                "chapati" to 3.7f, "chappathi" to 3.7f, "chapathi" to 3.7f, "roti" to 3.6f,
                "naan" to 3.8f, "paratha" to 3.8f, "kulcha" to 3.7f, "bhature" to 3.7f,
                "paneer" to 3.7f, "panner" to 3.7f, "dal" to 3.1f, "korma" to 3.5f,
                "curry" to 3.4f, "gravy" to 3.3f, "masala" to 3.2f, "rajma" to 3.5f,
                "chole" to 3.6f, "tandoori" to 3.7f, "tikka" to 3.7f, "kebab" to 3.7f,
                // Indo-Chinese & fast food
                "noodles" to 3.8f, "noodels" to 3.8f, "hakka" to 3.7f, "manchurian" to 3.8f,
                "momos" to 3.8f, "momo" to 3.7f, "maggi" to 3.7f, "gobi" to 3.5f,
                "shawarma" to 3.9f, "alfaham" to 3.9f, "grill" to 3.3f, "fried" to 2.5f,
                "pizza" to 3.8f, "burger" to 3.8f, "pasta" to 3.7f, "sandwich" to 3.7f,
                "wrap" to 3.4f, "roll" to 3.2f, "fries" to 3.5f, "soup" to 3.3f,
                "salad" to 3.3f, "chicken" to 3.0f, "mutton" to 3.0f, "omelette" to 3.5f,
                "omlet" to 3.5f, "toast" to 3.2f, "combo" to 2.6f,
                // Snacks & sweets
                "samosa" to 3.7f, "bajji" to 3.7f, "bonda" to 3.7f, "pakoda" to 3.6f,
                "puff" to 3.5f, "puffs" to 3.5f, "chaat" to 3.6f, "kachori" to 3.6f,
                "snack" to 3.3f, "snacks" to 3.3f, "cake" to 3.3f, "pastry" to 3.4f,
                "donut" to 3.4f, "dessert" to 3.5f, "gulab" to 3.4f, "jamun" to 3.4f,
                "payasam" to 3.6f, "halwa" to 3.5f, "laddu" to 3.4f, "jalebi" to 3.5f,
                "mysorepak" to 3.6f, "kulfi" to 3.5f, "icecream" to 3.6f, "sweets" to 3.3f,
                "chocolate" to 3.0f, "biscuit" to 2.7f,
                // Drinks
                "coffee" to 3.6f, "coffie" to 3.6f, "espresso" to 3.5f, "latte" to 3.5f,
                "cappuccino" to 3.6f, "tea" to 3.2f, "chai" to 3.5f, "sulaimani" to 3.5f,
                "lassi" to 3.5f, "buttermilk" to 3.4f, "juice" to 3.4f, "mojito" to 3.5f,
                "shake" to 3.2f, "smoothie" to 3.4f, "coke" to 3.1f, "pepsi" to 3.1f,
                "sprite" to 3.1f, "horlicks" to 3.0f, "boost" to 2.9f,
                // Meal times
                "breakfast" to 3.7f, "lunch" to 3.7f, "dinner" to 3.7f, "brunch" to 3.6f,
                "supper" to 3.5f, "food" to 3.7f, "meal" to 3.5f, "eat" to 2.8f,
                "ate" to 2.8f
            ),
            ExpenseCategory.GROCERIES to listOf(
                "blinkit" to 3.9f, "zepto" to 3.9f, "instamart" to 3.9f, "bigbasket" to 3.8f,
                "dmart" to 3.7f, "jiomart" to 3.7f, "more" to 2.0f, "grocery" to 3.6f,
                "groceries" to 3.6f, "vegetables" to 3.5f, "veggies" to 3.4f, "veg" to 1.8f,
                "fruits" to 3.4f, "milk" to 3.1f, "curd" to 2.8f, "bread" to 2.7f,
                "supermarket" to 3.5f, "kirana" to 3.5f, "provision" to 3.4f, "provisions" to 3.4f,
                "eggs" to 3.1f, "rice" to 2.2f, "atta" to 3.3f, "flour" to 3.2f,
                "oil" to 2.5f, "sugar" to 2.8f, "salt" to 2.5f, "onion" to 3.0f,
                "tomato" to 3.0f, "potato" to 3.0f, "market" to 2.4f, "ration" to 3.4f
            ),
            ExpenseCategory.TRANSPORT to listOf(
                "uber" to 3.9f, "ola" to 3.8f, "rapido" to 3.9f, "nammayatri" to 3.9f,
                "indrive" to 3.7f, "metro" to 3.5f, "auto" to 3.2f, "rickshaw" to 3.4f,
                "cab" to 3.4f, "taxi" to 3.4f, "petrol" to 3.8f, "diesel" to 3.8f,
                "fuel" to 3.6f, "cng" to 3.6f, "bus" to 3.2f, "train" to 3.4f,
                "parking" to 3.2f, "toll" to 3.4f, "fastag" to 3.7f, "irctc" to 3.6f,
                "redbus" to 3.7f, "puncture" to 3.4f, "service" to 2.1f
            ),
            ExpenseCategory.SHOPPING to listOf(
                "amazon" to 3.4f, "flipkart" to 3.6f, "myntra" to 3.8f, "ajio" to 3.7f,
                "meesho" to 3.6f, "nykaa" to 3.6f, "zudio" to 3.6f, "zara" to 3.6f,
                "westside" to 3.5f, "max" to 2.5f, "pantaloons" to 3.5f, "shoes" to 3.2f,
                "shirt" to 3.1f, "tshirt" to 3.2f, "jeans" to 3.2f, "dress" to 3.1f,
                "clothes" to 3.3f, "kurti" to 3.3f, "saree" to 3.3f, "mall" to 2.8f,
                "shopping" to 3.5f, "electronics" to 3.3f, "gadget" to 3.1f, "watch" to 2.8f,
                "earbuds" to 3.2f, "charger" to 3.0f, "perfume" to 3.2f, "bag" to 2.5f
            ),
            ExpenseCategory.BILLS to listOf(
                "electricity" to 3.9f, "bescom" to 3.9f, "tneb" to 3.9f, "tangedco" to 3.9f,
                "msedcl" to 3.9f, "cylinder" to 3.5f, "indane" to 3.6f, "hp gas" to 3.6f,
                "wifi" to 3.6f, "broadband" to 3.7f, "act" to 2.4f, "jio" to 3.2f,
                "airtel" to 3.2f, "bsnl" to 3.3f, "recharge" to 3.6f, "postpaid" to 3.5f,
                "rent" to 4.0f, "emi" to 3.9f, "loan" to 3.6f, "insurance" to 3.7f,
                "bill" to 3.2f, "maintenance" to 3.4f, "tax" to 3.2f, "creditcard" to 3.6f
            ),
            ExpenseCategory.ENTERTAINMENT to listOf(
                "bookmyshow" to 3.9f, "movie" to 3.6f, "cinema" to 3.6f, "theatre" to 3.5f,
                "pvr" to 3.7f, "inox" to 3.7f, "concert" to 3.5f, "game" to 3.0f,
                "gaming" to 3.2f, "steam" to 3.5f, "playstation" to 3.5f, "bowling" to 3.3f,
                "turf" to 3.4f, "party" to 3.2f, "club" to 3.0f, "outing" to 2.8f,
                "ticket" to 2.5f, "popcorn" to 2.9f
            ),
            ExpenseCategory.HEALTH to listOf(
                "pharmacy" to 3.9f, "apollo" to 3.7f, "medplus" to 3.7f, "1mg" to 3.7f,
                "pharmeasy" to 3.7f, "practo" to 3.6f, "medicine" to 3.7f, "tablet" to 3.3f,
                "doctor" to 3.8f, "hospital" to 3.9f, "clinic" to 3.7f, "dentist" to 3.7f,
                "lab" to 2.9f, "scan" to 2.8f, "checkup" to 3.5f, "gym" to 3.4f,
                "protein" to 2.9f, "fitness" to 3.1f, "health" to 3.3f, "salon" to 2.9f,
                "haircut" to 3.1f
            ),
            ExpenseCategory.TRAVEL to listOf(
                "flight" to 3.9f, "indigo" to 3.8f, "airindia" to 3.8f, "vistara" to 3.8f,
                "makemytrip" to 3.9f, "goibibo" to 3.9f, "cleartrip" to 3.8f, "easemytrip" to 3.8f,
                "airbnb" to 3.8f, "oyo" to 3.7f, "resort" to 3.6f, "trip" to 3.4f,
                "vacation" to 3.5f, "stay" to 2.6f, "luggage" to 3.1f, "hostel" to 2.8f
            ),
            ExpenseCategory.SUBSCRIPTIONS to listOf(
                "netflix" to 4.0f, "spotify" to 4.0f, "hotstar" to 3.9f, "jiohotstar" to 4.0f,
                "prime" to 3.4f, "icloud" to 3.8f, "chatgpt" to 3.9f, "gemini" to 3.6f,
                "subscription" to 3.8f, "membership" to 3.4f, "renewal" to 3.2f, "apple" to 2.4f
            ),
            ExpenseCategory.EDUCATION to listOf(
                "tuition" to 3.9f, "course" to 3.5f, "udemy" to 3.8f, "coursera" to 3.8f,
                "college" to 3.7f, "school" to 3.7f, "books" to 3.1f, "book" to 2.8f,
                "exam" to 3.4f, "fee" to 3.0f, "fees" to 3.2f, "stationery" to 3.4f,
                "xerox" to 3.2f, "printout" to 3.2f, "notebook" to 3.2f
            ),
            ExpenseCategory.SALARY_TRANSFER to listOf(
                "transfer" to 2.8f, "friend" to 2.6f, "split" to 2.8f, "wallet" to 2.5f,
                "self" to 2.6f, "withdraw" to 2.9f, "atm" to 3.2f, "lend" to 2.8f
            )
        )

        private val singleWordIndex: Map<String, Pair<ExpenseCategory, Float>> = buildMap {
            for ((cat, list) in keywordLexicon) {
                for ((word, weight) in list) {
                    if (!word.contains(' ') && word.length >= 4) {
                        val existing = this[word]
                        if (existing == null || weight > existing.second) {
                            this[word] = cat to weight
                        }
                    }
                }
            }
        }
    }
}
