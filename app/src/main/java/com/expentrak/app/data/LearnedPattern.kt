package com.expentrak.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Stores user corrections locally so the on-device AI learns personal spending habits
 * without ever sending data to the cloud.
 */
@Entity(tableName = "learned_patterns")
data class LearnedPattern(
    @PrimaryKey
    val keyword: String,
    val categoryName: String,
    val hitCount: Int = 1,
    val updatedAt: Long = System.currentTimeMillis()
)
