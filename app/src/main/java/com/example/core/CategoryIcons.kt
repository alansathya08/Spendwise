package com.example.core

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.model.TransactionType

data class CategoryPreset(
    val id: String,
    val name: String,
    val type: TransactionType,
    val iconKey: String,
    val colorHex: Long
)

object CategoryPresets {
    val defaultCategories: List<CategoryPreset> = listOf(
        // 12 Predefined Expense Categories
        CategoryPreset("food_dining", "Food & Dining", TransactionType.EXPENSE, "restaurant", 0xFFE11D48L),
        CategoryPreset("transportation", "Transportation", TransactionType.EXPENSE, "directions_car", 0xFF2563EBL),
        CategoryPreset("shopping", "Shopping", TransactionType.EXPENSE, "shopping_bag", 0xFF7C3AEDL),
        CategoryPreset("education", "Education", TransactionType.EXPENSE, "school", 0xFF0891B2L),
        CategoryPreset("entertainment", "Entertainment", TransactionType.EXPENSE, "movie", 0xFFDB2777L),
        CategoryPreset("healthcare", "Healthcare", TransactionType.EXPENSE, "medical_services", 0xFF059669L),
        CategoryPreset("bills_utilities", "Bills & Utilities", TransactionType.EXPENSE, "receipt_long", 0xFFD97706L),
        CategoryPreset("rent", "Rent", TransactionType.EXPENSE, "home", 0xFF4F46E5L),
        CategoryPreset("travel", "Travel", TransactionType.EXPENSE, "flight", 0xFF0D9488L),
        CategoryPreset("groceries", "Groceries", TransactionType.EXPENSE, "local_grocery_store", 0xFF65A30DL),
        CategoryPreset("personal_care", "Personal Care", TransactionType.EXPENSE, "spa", 0xFFEA580CL),
        CategoryPreset("others", "Others", TransactionType.EXPENSE, "category", 0xFF64748BL),
        // Income Categories
        CategoryPreset("salary", "Salary", TransactionType.INCOME, "payments", 0xFF059669L),
        CategoryPreset("freelance", "Freelance", TransactionType.INCOME, "work", 0xFF0891B2L),
        CategoryPreset("investments", "Investments", TransactionType.INCOME, "trending_up", 0xFF2563EBL),
        CategoryPreset("other_income", "Other Income", TransactionType.INCOME, "card_giftcard", 0xFF7C3AEDL)
    )

    val selectableIcons: List<Pair<String, String>> = listOf(
        "restaurant" to "Dining",
        "directions_car" to "Transit",
        "shopping_bag" to "Shopping",
        "school" to "Education",
        "movie" to "Media",
        "medical_services" to "Health",
        "receipt_long" to "Bills",
        "home" to "Home",
        "flight" to "Travel",
        "local_grocery_store" to "Groceries",
        "spa" to "Care",
        "laptop" to "Tech",
        "shield" to "Emergency",
        "savings" to "Savings",
        "payments" to "Salary",
        "work" to "Work",
        "trending_up" to "Invest",
        "card_giftcard" to "Gift",
        "category" to "General"
    )

    fun iconForKey(key: String?): ImageVector = when (key) {
        "restaurant" -> Icons.Rounded.Restaurant
        "directions_car" -> Icons.Rounded.DirectionsCar
        "shopping_bag" -> Icons.Rounded.ShoppingBag
        "school" -> Icons.Rounded.School
        "movie" -> Icons.Rounded.Movie
        "medical_services" -> Icons.Rounded.MedicalServices
        "receipt_long" -> Icons.AutoMirrored.Rounded.ReceiptLong
        "home" -> Icons.Rounded.Home
        "flight" -> Icons.Rounded.Flight
        "local_grocery_store" -> Icons.Rounded.LocalGroceryStore
        "spa" -> Icons.Rounded.Spa
        "payments" -> Icons.Rounded.Payments
        "work" -> Icons.Rounded.Work
        "trending_up" -> Icons.AutoMirrored.Rounded.TrendingUp
        "card_giftcard" -> Icons.Rounded.CardGiftcard
        "laptop" -> Icons.Rounded.LaptopMac
        "shield" -> Icons.Rounded.Shield
        "savings" -> Icons.Rounded.Savings
        "wallet" -> Icons.Rounded.AccountBalanceWallet
        else -> Icons.Rounded.Category
    }
}
