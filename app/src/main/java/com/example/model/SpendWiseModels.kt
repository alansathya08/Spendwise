package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class TransactionType(val value: String, val label: String) {
    EXPENSE("EXPENSE", "Expense"),
    INCOME("INCOME", "Income");

    companion object {
        fun safeValueOf(raw: String?): TransactionType =
            entries.firstOrNull { it.value.equals(raw, ignoreCase = true) } ?: EXPENSE
    }
}

enum class RecurringFrequency(val value: String, val label: String) {
    DAILY("DAILY", "Daily"),
    WEEKLY("WEEKLY", "Weekly"),
    MONTHLY("MONTHLY", "Monthly"),
    YEARLY("YEARLY", "Yearly");

    companion object {
        fun safeValueOf(raw: String?): RecurringFrequency =
            entries.firstOrNull { it.value.equals(raw, ignoreCase = true) } ?: MONTHLY
    }
}

enum class NotificationKind(val value: String) {
    BUDGET_WARNING("BUDGET_WARNING"),
    UNUSUAL_SPENDING("UNUSUAL_SPENDING"),
    GOAL_MILESTONE("GOAL_MILESTONE"),
    MONTHLY_SUMMARY("MONTHLY_SUMMARY"),
    RECURRING_DUE("RECURRING_DUE");

    companion object {
        fun safeValueOf(raw: String?): NotificationKind =
            entries.firstOrNull { it.value.equals(raw, ignoreCase = true) } ?: BUDGET_WARNING
    }
}

enum class DateFilterPreset(val label: String) {
    TODAY("Today"),
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
    THIS_YEAR("This Year"),
    CUSTOM("Custom")
}

enum class AnalyticsPeriod(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val currencyCode: String = "INR",
    val monthlyBudgetLimit: Double = 50000.0,
    val paymentMethods: List<String> = listOf("UPI", "Credit Card", "Debit Card", "Cash", "Net Banking"),
    val seededDefaults: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TransactionRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    val type: String = TransactionType.EXPENSE.value,
    val categoryId: String = "",
    val categoryName: String = "",
    val dateMillis: Long = System.currentTimeMillis(),
    val paymentMethod: String = "UPI",
    val notes: String? = null,
    val receiptLocalPath: String? = null,
    val recurringSourceId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val transactionType: TransactionType
        get() = TransactionType.safeValueOf(type)
}

@Keep
@IgnoreExtraProperties
data class CategoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val type: String = TransactionType.EXPENSE.value,
    val iconKey: String = "category",
    val colorHex: Long = 0xFF059669L,
    val custom: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val transactionType: TransactionType
        get() = TransactionType.safeValueOf(type)
}

@Keep
@IgnoreExtraProperties
data class BudgetItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val monthlyLimit: Double = 0.0,
    val monthKey: String = "",
    val alertThreshold80Sent: Boolean = false,
    val alertThreshold90Sent: Boolean = false,
    val alertThreshold100Sent: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavingsGoal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val targetAmount: Double = 0.0,
    val savedAmount: Double = 0.0,
    val targetDateMillis: Long = System.currentTimeMillis(),
    val iconKey: String = "savings",
    val colorHex: Long = 0xFF059669L,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val progressFraction: Float
        get() = if (targetAmount <= 0.0) 0f else (savedAmount / targetAmount).toFloat().coerceIn(0f, 1f)
}

@Keep
@IgnoreExtraProperties
data class RecurringTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    val type: String = TransactionType.EXPENSE.value,
    val categoryId: String = "",
    val categoryName: String = "",
    val paymentMethod: String = "UPI",
    val frequency: String = RecurringFrequency.MONTHLY.value,
    val nextDueMillis: Long = System.currentTimeMillis(),
    val subscription: Boolean = false,
    val active: Boolean = true,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val kind: String = NotificationKind.BUDGET_WARNING.value,
    val read: Boolean = false,
    val eventKey: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
