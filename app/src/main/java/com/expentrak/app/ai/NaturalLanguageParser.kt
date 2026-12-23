package com.expentrak.app.ai

import com.expentrak.app.data.ExpenseCategory

data class ParsedQuickEntry(
    val amount: Double,
    val note: String,
    val prediction: AiPrediction
)

/**
 * Parses natural-language expense entries locally on the phone.
 * Examples:
 * - "250 Starbucks coffee"
 * - "Swiggy 480 dinner"
 * - "Paid ₹1,299 for Jio wifi"
 */
object NaturalLanguageParser {
    private val amountRegex = Regex("(?:₹|rs\\.?|inr|\\$|€)?\\s*([0-9]+(?:,[0-9]{2,3})*(?:\\.[0-9]{1,2})?)", RegexOption.IGNORE_CASE)

    fun parse(input: String, categorizer: LocalAiCategorizer): ParsedQuickEntry? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null

        val match = amountRegex.find(trimmed) ?: return null
        val amountStr = match.groupValues[1].replace(",", "")
        val amount = amountStr.toDoubleOrNull() ?: return null
        if (amount <= 0.0) return null

        val cleanedNote = trimmed
            .replaceRange(match.range, " ")
            .replace(Regex("\\b(paid|spent|for|to|on|at|rs|inr|via|upi)\\b", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .replaceFirstChar { it.uppercase() }

        val prediction = categorizer.predict(cleanedNote, amount)
        return ParsedQuickEntry(
            amount = amount,
            note = cleanedNote.ifEmpty { prediction.category.label },
            prediction = prediction
        )
    }
}
