package com.expentrak.app.data

import com.expentrak.app.ai.LocalAiCategorizer
import kotlinx.coroutines.flow.Flow

class ExpenseRepository(
    private val dao: ExpenseDao,
    private val aiCategorizer: LocalAiCategorizer
) {
    val allExpenses: Flow<List<Expense>> = dao.observeAll()
    val learnedPatternsCount: Flow<Int> = dao.observeLearnedCount()

    suspend fun refreshAiModel() {
        val patterns = dao.getAllPatterns()
        aiCategorizer.loadLearnedPatterns(patterns)
    }

    suspend fun saveExpense(expense: Expense, learnFromChoice: Boolean = true): Long {
        if (expense.externalHash != null && dao.existsByHash(expense.externalHash) > 0) {
            return -1L
        }
        val id = dao.insert(expense)
        if (learnFromChoice) {
            learn(expense.note.ifBlank { expense.merchant }, expense.category)
            if (expense.merchant.isNotBlank() && expense.merchant != expense.note) {
                learn(expense.merchant, expense.category)
            }
        }
        return id
    }

    suspend fun updateExpense(expense: Expense) {
        dao.update(expense)
        learn(expense.note.ifBlank { expense.merchant }, expense.category)
    }

    suspend fun deleteExpense(expense: Expense) {
        dao.delete(expense)
    }

    suspend fun importExpenses(expenses: List<Expense>): Int {
        var added = 0
        for (expense in expenses) {
            if (expense.externalHash != null && dao.existsByHash(expense.externalHash) > 0) {
                continue
            }
            dao.insert(expense)
            added++
        }
        return added
    }

    suspend fun clearAll() {
        dao.clearAll()
    }

    private suspend fun learn(text: String, category: ExpenseCategory) {
        val tokens = aiCategorizer.extractLearnableTokens(text)
        for (token in tokens) {
            val existing = dao.getPattern(token)
            val newHits = if (existing != null && existing.categoryName == category.name) {
                existing.hitCount + 1
            } else {
                1
            }
            dao.upsertPattern(
                LearnedPattern(
                    keyword = token,
                    categoryName = category.name,
                    hitCount = newHits,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
        refreshAiModel()
    }
}
