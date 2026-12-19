package com.example.data

import android.content.Context
import com.example.R
import com.example.core.CategoryPresets
import com.example.core.OperationType
import com.example.core.advanceRecurringMillis
import com.example.core.handleFirestoreError
import com.example.model.AppNotification
import com.example.model.BudgetItem
import com.example.model.CategoryItem
import com.example.model.RecurringTransaction
import com.example.model.SavingsGoal
import com.example.model.TransactionRecord
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SpendWiseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> observeSubcollection(
        userId: String,
        subcollection: String,
        queryBuilder: (Query) -> Query = { it },
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch." }
        val path = "users/$uid/$subcollection"
        val baseQuery = userDoc(uid).collection(subcollection)
        emitAll(
            queryBuilder(baseQuery)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val exceptionToLog = fsError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch." }
        val path = "users/$uid"
        emitAll(
            userDoc(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val exceptionToLog = fsError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String): Flow<List<TransactionRecord>> =
        observeSubcollection(
            userId = userId,
            subcollection = "transactions",
            queryBuilder = { it.orderBy("dateMillis", Query.Direction.DESCENDING) },
            clazz = TransactionRecord::class.java
        )

    fun observeCategories(userId: String): Flow<List<CategoryItem>> =
        observeSubcollection(
            userId = userId,
            subcollection = "categories",
            clazz = CategoryItem::class.java
        )

    fun observeBudgets(userId: String): Flow<List<BudgetItem>> =
        observeSubcollection(
            userId = userId,
            subcollection = "budgets",
            clazz = BudgetItem::class.java
        )

    fun observeSavingsGoals(userId: String): Flow<List<SavingsGoal>> =
        observeSubcollection(
            userId = userId,
            subcollection = "savingsGoals",
            clazz = SavingsGoal::class.java
        )

    fun observeRecurringTransactions(userId: String): Flow<List<RecurringTransaction>> =
        observeSubcollection(
            userId = userId,
            subcollection = "recurringTransactions",
            clazz = RecurringTransaction::class.java
        )

    fun observeNotifications(userId: String): Flow<List<AppNotification>> =
        observeSubcollection(
            userId = userId,
            subcollection = "notifications",
            clazz = AppNotification::class.java
        )

    suspend fun ensureUserProfileAndSeedDefaults(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val path = "users/$uid"
        return try {
            require(uid == requireUserId()) { "Session UID mismatch" }
            val docRef = userDoc(uid)
            val snap = docRef.get().await()
            val safeName = user.displayName?.takeIf { it.isNotBlank() }?.take(80) ?: "SpendWise User"
            val safeEmail = (user.email ?: "").take(120)
            val safePhoto = user.photoUrl?.toString()?.take(500)

            var needsSeed = false
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "photoUrl" to safePhoto,
                    "currencyCode" to "INR",
                    "monthlyBudgetLimit" to 50000.0,
                    "paymentMethods" to listOf("UPI", "Credit Card", "Debit Card", "Cash", "Net Banking"),
                    "seededDefaults" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
                needsSeed = true
            } else {
                val seeded = snap.getBoolean("seededDefaults") ?: false
                needsSeed = !seeded
            }

            if (needsSeed) {
                val batch = db.batch()
                val catCollection = docRef.collection("categories")
                CategoryPresets.defaultCategories.forEach { preset ->
                    val catRef = catCollection.document(preset.id)
                    val catMap = mapOf(
                        "userId" to uid,
                        "name" to preset.name,
                        "type" to preset.type.value,
                        "iconKey" to preset.iconKey,
                        "colorHex" to preset.colorHex,
                        "custom" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batch.set(catRef, catMap)
                }
                batch.update(
                    docRef,
                    mapOf(
                        "seededDefaults" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserSettings(
        currencyCode: String? = null,
        monthlyBudgetLimit: Double? = null,
        paymentMethods: List<String>? = null,
        displayName: String? = null
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (currencyCode != null) {
                require(currencyCode in listOf("INR", "USD", "EUR", "GBP", "JPY")) { "Unsupported currency" }
                updates["currencyCode"] = currencyCode
            }
            if (monthlyBudgetLimit != null) {
                require(monthlyBudgetLimit.isFinite() && monthlyBudgetLimit >= 0.0 && monthlyBudgetLimit <= 100_000_000.0) { "Invalid monthly budget" }
                updates["monthlyBudgetLimit"] = monthlyBudgetLimit
            }
            if (paymentMethods != null) {
                val cleaned = paymentMethods.map { it.trim().take(40) }.filter { it.isNotBlank() }.distinct().take(20)
                require(cleaned.isNotEmpty()) { "At least one payment method is required" }
                updates["paymentMethods"] = cleaned
            }
            if (displayName != null) {
                val trimmed = displayName.trim().take(80)
                require(trimmed.isNotEmpty()) { "Display name cannot be blank" }
                updates["displayName"] = trimmed
            }
            userDoc(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addTransaction(
        title: String,
        amount: Double,
        type: String,
        categoryId: String,
        categoryName: String,
        dateMillis: Long,
        paymentMethod: String,
        notes: String?,
        receiptLocalPath: String?,
        recurringSourceId: String? = null
    ): Result<String> {
        var path = "users/unknown/transactions"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "Transaction name is required" }
            require(amount.isFinite() && amount > 0.0 && amount <= 100_000_000.0) { "Amount must be greater than 0" }
            require(type == "EXPENSE" || type == "INCOME") { "Invalid type" }
            require(categoryId.isNotBlank() && categoryName.isNotBlank()) { "Category is required" }
            require(dateMillis >= 0L) { "Invalid date" }
            require(paymentMethod.isNotBlank()) { "Payment method is required" }

            val docRef = userDoc(uid).collection("transactions").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "amount" to amount,
                "type" to type,
                "categoryId" to categoryId.take(64),
                "categoryName" to categoryName.take(60),
                "dateMillis" to dateMillis,
                "paymentMethod" to paymentMethod.trim().take(40),
                "notes" to notes?.trim()?.take(500)?.takeIf { it.isNotEmpty() },
                "receiptLocalPath" to receiptLocalPath?.take(300)?.takeIf { it.isNotEmpty() },
                "recurringSourceId" to recurringSourceId?.take(64)?.takeIf { it.isNotEmpty() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTransaction(
        transactionId: String,
        title: String,
        amount: Double,
        type: String,
        categoryId: String,
        categoryName: String,
        dateMillis: Long,
        paymentMethod: String,
        notes: String?,
        receiptLocalPath: String?
    ): Result<Unit> {
        var path = "users/unknown/transactions/$transactionId"
        return try {
            val uid = requireUserId()
            require(transactionId.isNotBlank()) { "Transaction ID missing" }
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "Transaction name is required" }
            require(amount.isFinite() && amount > 0.0 && amount <= 100_000_000.0) { "Amount must be greater than 0" }
            require(type == "EXPENSE" || type == "INCOME") { "Invalid type" }

            val docRef = userDoc(uid).collection("transactions").document(transactionId)
            path = docRef.path
            val updates = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "amount" to amount,
                "type" to type,
                "categoryId" to categoryId.take(64),
                "categoryName" to categoryName.take(60),
                "dateMillis" to dateMillis,
                "paymentMethod" to paymentMethod.trim().take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val cleanNotes = notes?.trim()?.take(500)
            if (!cleanNotes.isNullOrEmpty()) {
                updates["notes"] = cleanNotes
            } else {
                updates["notes"] = FieldValue.delete()
            }
            if (!receiptLocalPath.isNullOrBlank()) {
                updates["receiptLocalPath"] = receiptLocalPath.take(300)
            } else {
                updates["receiptLocalPath"] = FieldValue.delete()
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(transactionId: String): Result<Unit> {
        var path = "users/unknown/transactions/$transactionId"
        return try {
            val uid = requireUserId()
            require(transactionId.isNotBlank()) { "Transaction ID missing" }
            val docRef = userDoc(uid).collection("transactions").document(transactionId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCategory(
        categoryId: String?,
        name: String,
        type: String,
        iconKey: String,
        colorHex: Long,
        custom: Boolean = true
    ): Result<Unit> {
        var path = "users/unknown/categories"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(50)
            require(cleanName.isNotEmpty()) { "Category name is required" }
            require(type == "EXPENSE" || type == "INCOME") { "Invalid type" }
            val col = userDoc(uid).collection("categories")
            if (categoryId.isNullOrBlank()) {
                val docRef = col.document()
                path = docRef.path
                val payload = mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "type" to type,
                    "iconKey" to iconKey.take(40),
                    "colorHex" to colorHex,
                    "custom" to custom,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val docRef = col.document(categoryId)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "type" to type,
                        "iconKey" to iconKey.take(40),
                        "colorHex" to colorHex,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> {
        var path = "users/unknown/categories/$categoryId"
        return try {
            val uid = requireUserId()
            require(categoryId.isNotBlank()) { "Category ID missing" }
            val docRef = userDoc(uid).collection("categories").document(categoryId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertBudget(
        existingBudgetId: String?,
        categoryId: String,
        categoryName: String,
        monthlyLimit: Double,
        monthKey: String
    ): Result<Unit> {
        var path = "users/unknown/budgets"
        return try {
            val uid = requireUserId()
            require(categoryId.isNotBlank() && categoryName.isNotBlank()) { "Category is required" }
            require(monthlyLimit.isFinite() && monthlyLimit > 0.0 && monthlyLimit <= 100_000_000.0) { "Budget limit must be > 0" }
            val col = userDoc(uid).collection("budgets")
            if (existingBudgetId.isNullOrBlank()) {
                val safeMonth = monthKey.take(10)
                val safeCatId = categoryId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(50)
                val docRef = col.document("${safeMonth}_${safeCatId}")
                path = docRef.path
                val existing = docRef.get().await()
                if (existing.exists()) {
                    docRef.update(
                        mapOf(
                            "monthlyLimit" to monthlyLimit,
                            "alertThreshold80Sent" to false,
                            "alertThreshold90Sent" to false,
                            "alertThreshold100Sent" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    val payload = mapOf(
                        "userId" to uid,
                        "categoryId" to categoryId.take(64),
                        "categoryName" to categoryName.take(60),
                        "monthlyLimit" to monthlyLimit,
                        "monthKey" to safeMonth,
                        "alertThreshold80Sent" to false,
                        "alertThreshold90Sent" to false,
                        "alertThreshold100Sent" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.set(payload).await()
                }
            } else {
                val docRef = col.document(existingBudgetId)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "monthlyLimit" to monthlyLimit,
                        "alertThreshold80Sent" to false,
                        "alertThreshold90Sent" to false,
                        "alertThreshold100Sent" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBudgetAlertFlags(
        budgetId: String,
        sent80: Boolean,
        sent90: Boolean,
        sent100: Boolean
    ): Result<Unit> {
        var path = "users/unknown/budgets/$budgetId"
        return try {
            val uid = requireUserId()
            require(budgetId.isNotBlank()) { "Budget ID missing" }
            val docRef = userDoc(uid).collection("budgets").document(budgetId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "alertThreshold80Sent" to sent80,
                    "alertThreshold90Sent" to sent90,
                    "alertThreshold100Sent" to sent100,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBudget(budgetId: String): Result<Unit> {
        var path = "users/unknown/budgets/$budgetId"
        return try {
            val uid = requireUserId()
            require(budgetId.isNotBlank()) { "Budget ID missing" }
            val docRef = userDoc(uid).collection("budgets").document(budgetId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSavingsGoal(
        goalId: String?,
        title: String,
        targetAmount: Double,
        savedAmount: Double,
        targetDateMillis: Long,
        iconKey: String,
        colorHex: Long
    ): Result<Unit> {
        var path = "users/unknown/savingsGoals"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Goal title is required" }
            require(targetAmount > 0.0 && targetAmount <= 1_000_000_000.0) { "Target amount must be > 0" }
            require(savedAmount >= 0.0 && savedAmount <= 1_000_000_000.0) { "Saved amount must be >= 0" }
            val completed = savedAmount >= targetAmount
            val col = userDoc(uid).collection("savingsGoals")
            if (goalId.isNullOrBlank()) {
                val docRef = col.document()
                path = docRef.path
                val payload = mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "targetAmount" to targetAmount,
                    "savedAmount" to savedAmount,
                    "targetDateMillis" to targetDateMillis,
                    "iconKey" to iconKey.take(40),
                    "colorHex" to colorHex,
                    "completed" to completed,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val docRef = col.document(goalId)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "targetAmount" to targetAmount,
                        "savedAmount" to savedAmount,
                        "targetDateMillis" to targetDateMillis,
                        "iconKey" to iconKey.take(40),
                        "colorHex" to colorHex,
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun contributeToGoal(goal: SavingsGoal, amount: Double): Result<SavingsGoal> {
        var path = "users/unknown/savingsGoals/${goal.id}"
        return try {
            val uid = requireUserId()
            require(goal.id.isNotBlank()) { "Goal ID missing" }
            require(amount.isFinite() && amount > 0.0 && amount <= 1_000_000_000.0) { "Contribution must be > 0" }
            val docRef = userDoc(uid).collection("savingsGoals").document(goal.id)
            path = docRef.path
            val updatedGoal = db.runTransaction { transaction ->
                val snapshot = transaction.get(docRef)
                check(snapshot.exists()) { "Savings goal no longer exists" }
                val currentSaved = snapshot.getDouble("savedAmount") ?: goal.savedAmount
                val targetAmount = snapshot.getDouble("targetAmount") ?: goal.targetAmount
                val newSaved = (currentSaved + amount).coerceAtMost(1_000_000_000.0)
                val completed = newSaved >= targetAmount
                transaction.update(
                    docRef,
                    mapOf(
                        "savedAmount" to newSaved,
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                goal.copy(
                    savedAmount = newSaved,
                    targetAmount = targetAmount,
                    completed = completed
                )
            }.await()
            Result.success(updatedGoal)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSavingsGoal(goalId: String): Result<Unit> {
        var path = "users/unknown/savingsGoals/$goalId"
        return try {
            val uid = requireUserId()
            require(goalId.isNotBlank()) { "Goal ID missing" }
            val docRef = userDoc(uid).collection("savingsGoals").document(goalId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveRecurringTransaction(
        recurringId: String?,
        title: String,
        amount: Double,
        type: String,
        categoryId: String,
        categoryName: String,
        paymentMethod: String,
        frequency: String,
        nextDueMillis: Long,
        subscription: Boolean,
        active: Boolean,
        notes: String?
    ): Result<Unit> {
        var path = "users/unknown/recurringTransactions"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "Title is required" }
            require(amount > 0.0) { "Amount must be > 0" }
            val col = userDoc(uid).collection("recurringTransactions")
            if (recurringId.isNullOrBlank()) {
                val docRef = col.document()
                path = docRef.path
                val payload = mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "amount" to amount,
                    "type" to type,
                    "categoryId" to categoryId.take(64),
                    "categoryName" to categoryName.take(60),
                    "paymentMethod" to paymentMethod.take(40),
                    "frequency" to frequency,
                    "nextDueMillis" to nextDueMillis,
                    "subscription" to subscription,
                    "active" to active,
                    "notes" to notes?.trim()?.take(500)?.takeIf { it.isNotEmpty() },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val docRef = col.document(recurringId)
                path = docRef.path
                val updates = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "amount" to amount,
                    "type" to type,
                    "categoryId" to categoryId.take(64),
                    "categoryName" to categoryName.take(60),
                    "paymentMethod" to paymentMethod.take(40),
                    "frequency" to frequency,
                    "nextDueMillis" to nextDueMillis,
                    "subscription" to subscription,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val cleanNotes = notes?.trim()?.take(500)
                if (!cleanNotes.isNullOrEmpty()) {
                    updates["notes"] = cleanNotes
                } else {
                    updates["notes"] = FieldValue.delete()
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun logRecurringOccurrence(item: RecurringTransaction): Result<Unit> {
        var path = "users/unknown/recurringTransactions/${item.id}"
        return try {
            val uid = requireUserId()
            require(item.id.isNotBlank()) { "Recurring ID missing" }
            require(item.amount.isFinite() && item.amount > 0.0 && item.amount <= 100_000_000.0) { "Invalid recurring amount" }
            val safeRecId = item.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(50)
            val txDocId = "rec_${safeRecId}_${item.nextDueMillis}"
            val txRef = userDoc(uid).collection("transactions").document(txDocId)
            val recRef = userDoc(uid).collection("recurringTransactions").document(item.id)
            path = recRef.path

            val nextMillis = advanceRecurringMillis(item.nextDueMillis, item.frequency)
            val txPayload = mapOf(
                "userId" to uid,
                "title" to item.title.trim().take(100),
                "amount" to item.amount,
                "type" to item.type,
                "categoryId" to item.categoryId.take(64),
                "categoryName" to item.categoryName.take(60),
                "dateMillis" to System.currentTimeMillis(),
                "paymentMethod" to item.paymentMethod.trim().take(40),
                "notes" to (item.notes ?: if (item.subscription) "Subscription payment" else "Recurring entry")
                    .trim().take(500).takeIf { it.isNotEmpty() },
                "recurringSourceId" to item.id.take(64),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val batch = db.batch()
            batch.set(txRef, txPayload)
            batch.update(
                recRef,
                mapOf(
                    "nextDueMillis" to nextMillis,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRecurringTransaction(recurringId: String): Result<Unit> {
        var path = "users/unknown/recurringTransactions/$recurringId"
        return try {
            val uid = requireUserId()
            require(recurringId.isNotBlank()) { "Recurring ID missing" }
            val docRef = userDoc(uid).collection("recurringTransactions").document(recurringId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createNotification(
        title: String,
        message: String,
        kind: String,
        eventKey: String? = null
    ): Result<Unit> {
        var path = "users/unknown/notifications"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("notifications")
            val docRef = if (!eventKey.isNullOrBlank()) {
                val safeKey = eventKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(80)
                col.document(safeKey)
            } else {
                col.document()
            }
            path = docRef.path
            if (!eventKey.isNullOrBlank()) {
                val existing = docRef.get().await()
                if (existing.exists()) {
                    return Result.success(Unit)
                }
            }
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().take(100),
                "message" to message.trim().take(400),
                "kind" to kind,
                "read" to false,
                "eventKey" to eventKey?.take(80),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        var path = "users/unknown/notifications/$notificationId"
        return try {
            val uid = requireUserId()
            require(notificationId.isNotBlank()) { "Notification ID missing" }
            val docRef = userDoc(uid).collection("notifications").document(notificationId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "read" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(ids: List<String>): Result<Unit> {
        var path = "users/unknown/notifications"
        return try {
            val uid = requireUserId()
            path = "users/$uid/notifications"
            val validIds = ids.filter { it.isNotBlank() }.distinct()
            if (validIds.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            val col = userDoc(uid).collection("notifications")
            validIds.forEach { id ->
                batch.update(
                    col.document(id),
                    mapOf(
                        "read" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotification(notificationId: String): Result<Unit> {
        var path = "users/unknown/notifications/$notificationId"
        return try {
            val uid = requireUserId()
            require(notificationId.isNotBlank()) { "Notification ID missing" }
            val docRef = userDoc(uid).collection("notifications").document(notificationId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
