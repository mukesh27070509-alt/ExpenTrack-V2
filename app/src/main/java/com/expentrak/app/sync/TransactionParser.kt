package com.expentrak.app.sync

import com.expentrak.app.ai.LocalAiCategorizer
import com.expentrak.app.data.Expense
import com.expentrak.app.data.PaymentSource
import java.security.MessageDigest
import java.util.Locale

/**
 * 100% On-device parser for:
 * - Google Pay / PhonePe / Paytm / BHIM notifications
 * - Indian & global Bank Debit SMS alerts (HDFC, ICICI, SBI, Axis, Kotak, etc.)
 * Automatically categorizes parsed expenses with [LocalAiCategorizer].
 */
object TransactionParser {

    private val debitKeywords = listOf(
        "debited", "paid", "sent", "spent", "withdrawn", "purchase", "payment of", "charged", "deducted"
    )
    private val creditKeywords = listOf(
        "credited", "received", "refund", "cashback", "deposited", "reversed"
    )

    private val amountPatterns = listOf(
        Regex("(?:₹|rs\\.?|inr)\\s*([0-9]+(?:,[0-9]{2,3})*(?:\\.[0-9]{1,2})?)", RegexOption.IGNORE_CASE),
        Regex("(?:debited|paid|sent|spent|amt)\\s*(?:by|of|for|:)?\\s*(?:₹|rs\\.?|inr|\\$)?\\s*([0-9]+(?:,[0-9]{2,3})*(?:\\.[0-9]{1,2})?)", RegexOption.IGNORE_CASE)
    )

    private val merchantPatterns = listOf(
        Regex("(?:to|at|towards|for|vpa)\\s+([A-Za-z0-9@._&'\\- ]{2,36}?)(?:\\s+(?:on|via|ref|upi|from|using|avbl|avl|bal|\\.|,|\\())", RegexOption.IGNORE_CASE),
        Regex("(?:paid|sent)\\s+(?:₹|rs\\.?|inr)?\\s*[0-9,]+(?:\\.[0-9]{1,2})?\\s+to\\s+([A-Za-z0-9@._&'\\- ]{2,36})", RegexOption.IGNORE_CASE)
    )

    fun parseNotificationOrSms(
        rawText: String,
        source: PaymentSource,
        categorizer: LocalAiCategorizer,
        timestamp: Long = System.currentTimeMillis()
    ): Expense? {
        val text = rawText.trim()
        if (text.length < 8) return null
        val lower = text.lowercase(Locale.ROOT)

        // Ignore OTPs, promos, and pure credit messages
        if (lower.contains("otp") || lower.contains("verification code")) return null
        val hasDebit = debitKeywords.any { lower.contains(it) }
        val hasCredit = creditKeywords.any { lower.contains(it) }
        if (!hasDebit || (hasCredit && !lower.contains("debited"))) return null

        val amount = extractAmount(text) ?: return null
        if (amount <= 0.0 || amount > 10_000_000.0) return null

        val merchant = extractMerchant(text)
            .ifBlank { source.label }
            .take(40)

        val prediction = categorizer.predict("$merchant $text", amount)
        val bucketMinute = timestamp / 60_000L
        val hash = sha256("${source.name}|$amount|${merchant.lowercase(Locale.ROOT)}|$bucketMinute")

        return Expense(
            amount = amount,
            categoryName = prediction.category.name,
            note = merchant,
            merchant = merchant,
            timestamp = timestamp,
            source = source.name,
            aiCategorized = true,
            aiConfidence = prediction.confidence,
            externalHash = hash
        )
    }

    private fun extractAmount(text: String): Double? {
        for (pattern in amountPatterns) {
            val match = pattern.find(text)
            if (match != null) {
                val cleaned = match.groupValues[1].replace(",", "")
                val value = cleaned.toDoubleOrNull()
                if (value != null && value > 0.0) return value
            }
        }
        return null
    }

    private fun extractMerchant(text: String): String {
        for (pattern in merchantPatterns) {
            val match = pattern.find(text)
            if (match != null) {
                val raw = match.groupValues[1]
                    .replace(Regex("\\s+"), " ")
                    .trim(' ', '.', ',', '-', ':')
                if (raw.length >= 2 && !raw.equals("your", ignoreCase = true) && !raw.equals("a/c", ignoreCase = true)) {
                    return raw.replaceFirstChar { it.uppercase() }
                }
            }
        }
        return ""
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }
}
