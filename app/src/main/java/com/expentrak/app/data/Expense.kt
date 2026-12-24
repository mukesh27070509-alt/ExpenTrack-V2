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
    FOOD("Food", Icons.Rounded.Restaurant, Color(0xFFD9737C)),
    GROCERIES("Groceries", Icons.Rounded.LocalGroceryStore, Color(0xFF39A87E)),
    TRANSPORT("Transport", Icons.Rounded.DirectionsCar, Color(0xFF5398B8)),
    SHOPPING("Shopping", Icons.Rounded.ShoppingBag, Color(0xFF9C72C4)),
    BILLS("Bills", Icons.Rounded.ReceiptLong, Color(0xFFD4AF6A)),
    ENTERTAINMENT("Fun", Icons.Rounded.Movie, Color(0xFFC978A4)),
    HEALTH("Health", Icons.Rounded.MedicalServices, Color(0xFF3D9C94)),
    TRAVEL("Travel", Icons.Rounded.Flight, Color(0xFF6B8CC9)),
    SUBSCRIPTIONS("Subs", Icons.Rounded.Subscriptions, Color(0xFF837DC4)),
    EDUCATION("Education", Icons.Rounded.School, Color(0xFFC99142)),
    SALARY_TRANSFER("Transfer", Icons.Rounded.AccountBalanceWallet, Color(0xFF8C929C)),
    OTHERS("Others", Icons.Rounded.Category, Color(0xFF7A7368));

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
