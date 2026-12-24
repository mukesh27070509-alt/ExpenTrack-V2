package com.expentrak.app.ai

data class ParsedQuickEntry(
    val amount: Double,
    val note: String,
    val prediction: AiPrediction,
    val isPaymentIntent: Boolean = false,
    val payeeName: String = "",
    val payeeUpiId: String = ""
)

/**
 * Aurelia Natural-Language Parser.
 * Handles casual Indian phrasing like:
 * - "250 chicken briyani"
 * - "Fried rice 180"
 * - "Paid ₹60 for masala dosa"
 * - "GPay 220 to Swiggy"
 * - "Pay 500 to ramesh@okaxis via GPay"
 * - "Spent 120rs on dosa"
 */
object NaturalLanguageParser {
    private val amountRegex = Regex(
        "(?:₹|rs\\.?|inr|\\$|€)?\\s*([0-9]+(?:,[0-9]{2,3})*(?:\\.[0-9]{1,2})?)\\s*(?:rs\\.?|inr|rupees)?",
        RegexOption.IGNORE_CASE
    )
    private val upiIdRegex = Regex("([a-zA-Z0-9._-]{2,}@[a-zA-Z]{2,})")
    private val payKeywordRegex = Regex("\\b(gpay|google pay|pay|send money|upi pay)\\b", RegexOption.IGNORE_CASE)
    private val toPayeeRegex = Regex("\\bto\\s+([a-zA-Z][a-zA-Z0-9 ._-]{1,24}?)(?:\\s+(?:via|on|for|using|with|in)\\b|$)", RegexOption.IGNORE_CASE)

    fun parse(input: String, categorizer: LocalAiCategorizer): ParsedQuickEntry? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null

        val match = amountRegex.find(trimmed) ?: return null
        val amountStr = match.groupValues[1].replace(",", "")
        val amount = amountStr.toDoubleOrNull() ?: return null
        if (amount <= 0.0) return null

        val upiId = upiIdRegex.find(trimmed)?.groupValues?.get(1).orEmpty()
        val isPayment = payKeywordRegex.containsMatchIn(trimmed) || upiId.isNotBlank()
        val payeeMatch = toPayeeRegex.find(trimmed)?.groupValues?.get(1)?.trim().orEmpty()
        val cleanedPayee = if (payeeMatch.contains("@")) "" else payeeMatch

        val cleanedNote = trimmed
            .replaceRange(match.range, " ")
            .let { if (upiId.isNotBlank()) it.replace(upiId, " ") else it }
            .replace(
                Regex("\\b(paid|pay|spent|spend|send|sent|money|for|to|on|at|rs|inr|rupees|via|using|with|gpay|google pay|phonepe|paytm|bhim|upi|had|ate|got|bought|ordered)\\b", RegexOption.IGNORE_CASE),
                " "
            )
            .replace(Regex("[^a-zA-Z0-9\\s&]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .replaceFirstChar { it.uppercase() }

        val prediction = categorizer.predict(cleanedNote, amount)
        return ParsedQuickEntry(
            amount = amount,
            note = cleanedNote.ifEmpty {
                if (cleanedPayee.isNotBlank()) cleanedPayee else prediction.category.label
            },
            prediction = prediction,
            isPaymentIntent = isPayment,
            payeeName = cleanedPayee,
            payeeUpiId = upiId
        )
    }
}
