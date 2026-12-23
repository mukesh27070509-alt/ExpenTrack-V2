package com.expentrak.app.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ExpenseCategory(
    val label: String,
    val icon: ImageVector,
    val color: Color
) {
    FOOD("Food", Icons.Rounded.Restaurant, Color(0xFFFB7185)),
    GROCERIES("Groceries", Icons.Rounded.LocalGroceryStore, Color(0xFF34D399)),
    TRANSPORT("Transport", Icons.Rounded.DirectionsCar, Color(0xFF38BDF8)),
    SHOPPING("Shopping", Icons.Rounded.ShoppingBag, Color(0xFFA855F7)),
    BILLS("Bills", Icons.Rounded.ReceiptLong, Color(0xFFFBBF24)),
    ENTERTAINMENT("Fun", Icons.Rounded.Movie, Color(0xFFF472B6)),
    HEALTH("Health", Icons.Rounded.MedicalServices, Color(0xFF2DD4BF)),
    TRAVEL("Travel", Icons.Rounded.Flight, Color(0xFF60A5FA)),
    SUBSCRIPTIONS("Subs", Icons.Rounded.Subscriptions, Color(0xFF818CF8)),
    EDUCATION("Education", Icons.Rounded.School, Color(0xFFF59E0B)),
    SALARY_TRANSFER("Transfer", Icons.Rounded.AccountBalanceWallet, Color(0xFF94A3B8)),
    OTHERS("Others", Icons.Rounded.Category, Color(0xFF64748B));

    companion object {
        fun fromName(name: String): ExpenseCategory =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) || it.label.equals(name, ignoreCase = true) }
                ?: OTHERS
    }
}

enum class PaymentSource(val label: String) {
    MANUAL("Manual"),
    GPAY("GPay"),
    PHONEPE("PhonePe"),
    PAYTM("Paytm"),
    BHIM("BHIM UPI"),
    BANK_SMS("Bank Alert"),
    STATEMENT("Statement")
}

enum class HistoryFilter(val label: String) {
    TODAY("Today"),
    THIS_WEEK("This week"),
    THIS_MONTH("This month"),
    OVERALL("Overall")
}

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val amount: Double,
    val categoryName: String,
    val note: String = "",
    val merchant: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val source: String = PaymentSource.MANUAL.name,
    val aiCategorized: Boolean = false,
    val aiConfidence: Float = 0f,
    val externalHash: String? = null // Prevents duplicate auto-logged UPI/SMS alerts
) {
    val category: ExpenseCategory
        get() = ExpenseCategory.fromName(categoryName)

    val paymentSource: PaymentSource
        get() = PaymentSource.entries.firstOrNull { it.name == source } ?: PaymentSource.MANUAL
}
