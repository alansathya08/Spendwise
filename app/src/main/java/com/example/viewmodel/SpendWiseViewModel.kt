package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.endOfDayMillis
import com.example.core.endOfMonthMillis
import com.example.core.formatCurrency
import com.example.core.friendlyFirestoreMessage
import com.example.core.indianCalendar
import com.example.core.monthKeyFromMillis
import com.example.core.startOfDayMillis
import com.example.core.startOfMonthMillis
import com.example.core.startOfPreviousMonthMillis
import com.example.core.startOfWeekMillis
import com.example.core.startOfYearMillis
import com.example.data.SpendWiseRepository
import com.example.model.AnalyticsPeriod
import com.example.model.AppNotification
import com.example.model.BudgetItem
import com.example.model.CategoryItem
import com.example.model.DateFilterPreset
import com.example.model.NotificationKind
import com.example.model.RecurringTransaction
import com.example.model.SavingsGoal
import com.example.model.TransactionRecord
import com.example.model.TransactionType
import com.example.model.UiState
import com.example.model.UserProfile
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class CategoryBreakdown(
    val categoryId: String,
    val categoryName: String,
    val amount: Double,
    val percentage: Float,
    val colorHex: Long,
    val iconKey: String
)

data class BudgetStatus(
    val budget: BudgetItem,
    val spent: Double,
    val remaining: Double,
    val ratio: Float,
    val colorHex: Long,
    val iconKey: String
)

data class DailyAmountPoint(
    val label: String,
    val income: Double,
    val expense: Double
)

data class DashboardSummary(
    val profile: UserProfile?,
    val currencyCode: String,
    val totalBalance: Double,
    val periodIncome: Double,
    val periodExpense: Double,
    val periodSavings: Double,
    val savingsRatePercent: Float,
    val currentMonthExpense: Double,
    val currentMonthIncome: Double,
    val previousMonthExpense: Double,
    val previousMonthIncome: Double,
    val overallMonthlyBudget: Double,
    val budgetUtilizationRatio: Float,
    val remainingOverallBudget: Double,
    val recentTransactions: List<TransactionRecord>,
    val recentTransactionsForAi: List<TransactionRecord>,
    val filteredTransactions: List<TransactionRecord>,
    val categoryBreakdown: List<CategoryBreakdown>,
    val dailySeries: List<DailyAmountPoint>,
    val monthlySeries: List<DailyAmountPoint>,
    val budgetStatuses: List<BudgetStatus>,
    val allBudgets: List<BudgetItem>,
    val goals: List<SavingsGoal>,
    val categories: List<CategoryItem>,
    val recurring: List<RecurringTransaction>,
    val notifications: List<AppNotification>,
    val unreadNotificationsCount: Int,
    val dueRecurringCount: Int
)

data class AnalyticsSummary(
    val period: AnalyticsPeriod,
    val totalIncome: Double,
    val totalExpense: Double,
    val netSavings: Double,
    val savingsPercentage: Float,
    val averageDailyExpense: Double,
    val highestSpendingCategory: CategoryBreakdown?,
    val monthOverMonthExpenseDeltaPct: Float?,
    val currentMonthExpense: Double,
    val previousMonthExpense: Double,
    val categoryBreakdown: List<CategoryBreakdown>,
    val comparisonSeries: List<DailyAmountPoint>,
    val periodTransactions: List<TransactionRecord>
)

sealed interface UiEvent {
    data class ShowMessage(val message: String, val isError: Boolean = false) : UiEvent
    data class LocalAlert(val title: String, val message: String, val id: Int) : UiEvent
}

class SpendWiseViewModel(
    private val repository: SpendWiseRepository,
    private val currentUserId: String
) : ViewModel() {

    private companion object {
        const val TAG = "SpendWiseVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }

    private fun <T> Flow<T>.toUiStateFlow(): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val rootError = fsError ?: error
                Log.w(TAG, "Stream observation error", rootError)
                emit(UiState.Error(friendlyFirestoreMessage(rootError, "Unable to sync financial data.")))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiStateFlow()

    val transactionsState: StateFlow<UiState<List<TransactionRecord>>> =
        repository.observeTransactions(currentUserId).toUiStateFlow()

    val categoriesState: StateFlow<UiState<List<CategoryItem>>> =
        repository.observeCategories(currentUserId).toUiStateFlow()

    val budgetsState: StateFlow<UiState<List<BudgetItem>>> =
        repository.observeBudgets(currentUserId).toUiStateFlow()

    val goalsState: StateFlow<UiState<List<SavingsGoal>>> =
        repository.observeSavingsGoals(currentUserId).toUiStateFlow()

    val recurringState: StateFlow<UiState<List<RecurringTransaction>>> =
        repository.observeRecurringTransactions(currentUserId).toUiStateFlow()

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications(currentUserId).toUiStateFlow()

    private val _selectedDateFilter = MutableStateFlow(DateFilterPreset.THIS_MONTH)
    val selectedDateFilter: StateFlow<DateFilterPreset> = _selectedDateFilter.asStateFlow()

    private val _customDateRange = MutableStateFlow<Pair<Long, Long>?>(null)
    val customDateRange: StateFlow<Pair<Long, Long>?> = _customDateRange.asStateFlow()

    private val _analyticsPeriod = MutableStateFlow(AnalyticsPeriod.MONTHLY)
    val analyticsPeriod: StateFlow<AnalyticsPeriod> = _analyticsPeriod.asStateFlow()

    private val _uiEvents = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val uiEvents: SharedFlow<UiEvent> = _uiEvents.asSharedFlow()

    private val _isSavingTransaction = MutableStateFlow(false)
    val isSavingTransaction: StateFlow<Boolean> = _isSavingTransaction.asStateFlow()

    private val inFlightKeys = mutableSetOf<String>()
    private var bootstrappedUid: String? = null

    val dashboardState: StateFlow<UiState<DashboardSummary>> = combine(
        profileState,
        transactionsState,
        categoriesState,
        budgetsState,
        goalsState,
        recurringState,
        notificationsState,
        _selectedDateFilter,
        _customDateRange
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val profUi = values[0] as UiState<UserProfile?>
        @Suppress("UNCHECKED_CAST")
        val txUi = values[1] as UiState<List<TransactionRecord>>
        @Suppress("UNCHECKED_CAST")
        val catUi = values[2] as UiState<List<CategoryItem>>
        @Suppress("UNCHECKED_CAST")
        val budUi = values[3] as UiState<List<BudgetItem>>
        @Suppress("UNCHECKED_CAST")
        val goalUi = values[4] as UiState<List<SavingsGoal>>
        @Suppress("UNCHECKED_CAST")
        val recUi = values[5] as UiState<List<RecurringTransaction>>
        @Suppress("UNCHECKED_CAST")
        val notifUi = values[6] as UiState<List<AppNotification>>
        val filterPreset = values[7] as DateFilterPreset
        @Suppress("UNCHECKED_CAST")
        val customRange = values[8] as Pair<Long, Long>?

        val firstError = listOf(profUi, txUi, catUi, budUi, goalUi, recUi, notifUi)
            .filterIsInstance<UiState.Error>()
            .firstOrNull()
        if (firstError != null) {
            return@combine firstError
        }
        val anyLoading = listOf(profUi, txUi, catUi, budUi, goalUi, recUi, notifUi)
            .any { it is UiState.Loading }
        if (anyLoading) {
            return@combine UiState.Loading
        }

        val profile = (profUi as UiState.Success).data
        val transactions = (txUi as UiState.Success).data
        val categories = (catUi as UiState.Success).data
        val budgets = (budUi as UiState.Success).data
        val goals = (goalUi as UiState.Success).data
        val recurring = (recUi as UiState.Success).data
        val notifications = (notifUi as UiState.Success).data
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }

        val currency = profile?.currencyCode ?: "INR"
        val now = System.currentTimeMillis()
        val (rangeStart, rangeEnd) = resolveFilterBounds(filterPreset, customRange, now)
        val filteredTx = transactions.filter { it.dateMillis in rangeStart..rangeEnd }

        val allIncome = transactions.filter { it.transactionType == TransactionType.INCOME }.sumOf { it.amount }
        val allExpense = transactions.filter { it.transactionType == TransactionType.EXPENSE }.sumOf { it.amount }
        val totalBalance = allIncome - allExpense

        val periodIncome = filteredTx.filter { it.transactionType == TransactionType.INCOME }.sumOf { it.amount }
        val periodExpense = filteredTx.filter { it.transactionType == TransactionType.EXPENSE }.sumOf { it.amount }
        val periodSavings = periodIncome - periodExpense
        val savingsRate = if (periodIncome > 0.0) ((periodSavings / periodIncome) * 100.0).toFloat() else 0f

        val monthStart = startOfMonthMillis(now)
        val monthEnd = endOfMonthMillis(now)
        val prevMonthStart = startOfPreviousMonthMillis(now)
        val currentMonthTx = transactions.filter { it.dateMillis in monthStart..monthEnd }
        val prevMonthTx = transactions.filter { it.dateMillis in prevMonthStart until monthStart }
        val currentMonthExpense = currentMonthTx.filter { it.transactionType == TransactionType.EXPENSE }.sumOf { it.amount }
        val currentMonthIncome = currentMonthTx.filter { it.transactionType == TransactionType.INCOME }.sumOf { it.amount }
        val previousMonthExpense = prevMonthTx.filter { it.transactionType == TransactionType.EXPENSE }.sumOf { it.amount }
        val previousMonthIncome = prevMonthTx.filter { it.transactionType == TransactionType.INCOME }.sumOf { it.amount }
        val overallBudget = profile?.monthlyBudgetLimit ?: 50000.0
        val utilization = if (overallBudget > 0.0) (currentMonthExpense / overallBudget).toFloat() else 0f
        val remainingOverall = overallBudget - currentMonthExpense

        val catMap = categories.associateBy { it.id }
        val categoryBreakdown = computeCategoryBreakdown(filteredTx, catMap)

        val currentMonthKey = monthKeyFromMillis(now)
        val monthExpensesByCat = currentMonthTx
            .filter { it.transactionType == TransactionType.EXPENSE }
            .groupBy { it.categoryId }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        val budgetStatuses = budgets
            .filter { it.monthKey == currentMonthKey || it.monthKey == "ALL" }
            .map { b ->
                val spent = monthExpensesByCat[b.categoryId] ?: 0.0
                val cat = catMap[b.categoryId]
                BudgetStatus(
                    budget = b,
                    spent = spent,
                    remaining = b.monthlyLimit - spent,
                    ratio = if (b.monthlyLimit > 0.0) (spent / b.monthlyLimit).toFloat() else 0f,
                    colorHex = cat?.colorHex ?: 0xFF059669L,
                    iconKey = cat?.iconKey ?: "category"
                )
            }
            .sortedByDescending { it.ratio }

        val weeklySeries = buildWeeklySeries(transactions, now)
        val monthlySeries = buildMonthlySeries(transactions, now)
        val dueRecurringCount = recurring.count { it.active && it.nextDueMillis <= endOfDayMillis(now) }

        UiState.Success(
            DashboardSummary(
                profile = profile,
                currencyCode = currency,
                totalBalance = totalBalance,
                periodIncome = periodIncome,
                periodExpense = periodExpense,
                periodSavings = periodSavings,
                savingsRatePercent = savingsRate,
                currentMonthExpense = currentMonthExpense,
                currentMonthIncome = currentMonthIncome,
                previousMonthExpense = previousMonthExpense,
                previousMonthIncome = previousMonthIncome,
                overallMonthlyBudget = overallBudget,
                budgetUtilizationRatio = utilization,
                remainingOverallBudget = remainingOverall,
                recentTransactions = transactions.take(6),
                recentTransactionsForAi = transactions.take(15),
                filteredTransactions = filteredTx,
                categoryBreakdown = categoryBreakdown,
                dailySeries = weeklySeries,
                monthlySeries = monthlySeries,
                budgetStatuses = budgetStatuses,
                allBudgets = budgets,
                goals = goals,
                categories = categories,
                recurring = recurring,
                notifications = notifications,
                unreadNotificationsCount = notifications.count { !it.read },
                dueRecurringCount = dueRecurringCount
            )
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val analyticsState: StateFlow<UiState<AnalyticsSummary>> = combine(
        transactionsState,
        categoriesState,
        _analyticsPeriod
    ) { txUi, catUi, period ->
        if (txUi is UiState.Error) return@combine txUi
        if (catUi is UiState.Error) return@combine catUi
        if (txUi !is UiState.Success || catUi !is UiState.Success) return@combine UiState.Loading

        val transactions = txUi.data
        val catMap = catUi.data.associateBy { it.id }
        val now = System.currentTimeMillis()

        val (startMillis, daysCount) = when (period) {
            AnalyticsPeriod.DAILY -> startOfDayMillis(now) to 1
            AnalyticsPeriod.WEEKLY -> startOfWeekMillis(now) to 7
            AnalyticsPeriod.MONTHLY -> startOfMonthMillis(now) to indianCalendar(now).get(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
            AnalyticsPeriod.YEARLY -> startOfYearMillis(now) to indianCalendar(now).get(Calendar.DAY_OF_YEAR).coerceAtLeast(1)
        }

        val periodTx = transactions.filter { it.dateMillis in startMillis..endOfDayMillis(now) }
        val totalIncome = periodTx.filter { it.transactionType == TransactionType.INCOME }.sumOf { it.amount }
        val totalExpense = periodTx.filter { it.transactionType == TransactionType.EXPENSE }.sumOf { it.amount }
        val netSavings = totalIncome - totalExpense
        val savingsPct = if (totalIncome > 0.0) ((netSavings / totalIncome) * 100.0).toFloat() else 0f
        val avgDaily = totalExpense / daysCount.toDouble()
        val breakdown = computeCategoryBreakdown(periodTx, catMap)

        val currMonthStart = startOfMonthMillis(now)
        val currMonthEnd = endOfMonthMillis(now)
        val prevMonthStart = startOfPreviousMonthMillis(now)
        val currMonthExpense = transactions
            .filter { it.transactionType == TransactionType.EXPENSE && it.dateMillis in currMonthStart..currMonthEnd }
            .sumOf { it.amount }
        val prevMonthExpense = transactions
            .filter { it.transactionType == TransactionType.EXPENSE && it.dateMillis in prevMonthStart until currMonthStart }
            .sumOf { it.amount }

        val momDelta = if (prevMonthExpense > 0.0) {
            (((currMonthExpense - prevMonthExpense) / prevMonthExpense) * 100.0).toFloat()
        } else null

        val series = when (period) {
            AnalyticsPeriod.DAILY -> listOf(
                DailyAmountPoint("Today", totalIncome, totalExpense)
            )
            AnalyticsPeriod.WEEKLY -> buildWeeklySeries(transactions, now)
            AnalyticsPeriod.MONTHLY -> buildMonthlySeries(transactions, now)
            AnalyticsPeriod.YEARLY -> buildMonthlySeries(transactions, now, monthsBack = 12)
        }

        UiState.Success(
            AnalyticsSummary(
                period = period,
                totalIncome = totalIncome,
                totalExpense = totalExpense,
                netSavings = netSavings,
                savingsPercentage = savingsPct,
                averageDailyExpense = avgDaily,
                highestSpendingCategory = breakdown.firstOrNull(),
                monthOverMonthExpenseDeltaPct = momDelta,
                currentMonthExpense = currMonthExpense,
                previousMonthExpense = prevMonthExpense,
                categoryBreakdown = breakdown,
                comparisonSeries = series,
                periodTransactions = periodTx
            )
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    fun bootstrapUser(user: FirebaseUser) {
        if (bootstrappedUid == user.uid || !inFlightKeys.add("bootstrap_${user.uid}")) return
        viewModelScope.launch {
            try {
                val res = repository.ensureUserProfileAndSeedDefaults(user)
                if (res.isSuccess) {
                    bootstrappedUid = user.uid
                } else {
                    val msg = res.exceptionOrNull()?.let {
                        friendlyFirestoreMessage(it, "Unable to initialize profile")
                    } ?: "Unable to initialize profile"
                    _uiEvents.tryEmit(UiEvent.ShowMessage(msg, isError = true))
                }
            } finally {
                inFlightKeys.remove("bootstrap_${user.uid}")
            }
        }
    }

    fun setDateFilter(preset: DateFilterPreset, customRange: Pair<Long, Long>? = null) {
        _selectedDateFilter.value = preset
        if (customRange != null) {
            _customDateRange.value = customRange
        }
    }

    fun setAnalyticsPeriod(period: AnalyticsPeriod) {
        _analyticsPeriod.value = period
    }

    fun saveTransaction(
        existingId: String?,
        title: String,
        amount: Double,
        type: TransactionType,
        category: CategoryItem,
        dateMillis: Long,
        paymentMethod: String,
        notes: String?,
        receiptLocalPath: String?,
        onDone: () -> Unit
    ) {
        if (_isSavingTransaction.value) return
        _isSavingTransaction.value = true
        val isNew = existingId.isNullOrBlank()
        viewModelScope.launch {
            try {
                var savedTxId = existingId.orEmpty()
                val result = if (isNew) {
                    repository.addTransaction(
                        title = title,
                        amount = amount,
                        type = type.value,
                        categoryId = category.id,
                        categoryName = category.name,
                        dateMillis = dateMillis,
                        paymentMethod = paymentMethod,
                        notes = notes,
                        receiptLocalPath = receiptLocalPath
                    ).onSuccess { newId -> savedTxId = newId }.map { Unit }
                } else {
                    repository.updateTransaction(
                        transactionId = existingId,
                        title = title,
                        amount = amount,
                        type = type.value,
                        categoryId = category.id,
                        categoryName = category.name,
                        dateMillis = dateMillis,
                        paymentMethod = paymentMethod,
                        notes = notes,
                        receiptLocalPath = receiptLocalPath
                    )
                }

                if (result.isSuccess) {
                    _uiEvents.tryEmit(
                        UiEvent.ShowMessage(
                            if (isNew) "Transaction added" else "Transaction updated"
                        )
                    )
                    if (type == TransactionType.EXPENSE) {
                        evaluateExpenseAlerts(
                            savedTxId = savedTxId,
                            isNewEntry = isNew,
                            title = title,
                            newExpenseAmount = amount,
                            category = category,
                            dateMillis = dateMillis
                        )
                    }
                    onDone()
                } else {
                    val msg = result.exceptionOrNull()?.let {
                        friendlyFirestoreMessage(it, "Failed to save transaction")
                    } ?: "Failed to save transaction"
                    _uiEvents.tryEmit(UiEvent.ShowMessage(msg, isError = true))
                }
            } finally {
                _isSavingTransaction.value = false
            }
        }
    }

    fun deleteTransaction(transactionId: String) {
        viewModelScope.launch {
            val res = repository.deleteTransaction(transactionId)
            if (res.isSuccess) {
                _uiEvents.tryEmit(UiEvent.ShowMessage("Transaction deleted"))
            } else {
                val msg = res.exceptionOrNull()?.let { friendlyFirestoreMessage(it, "Delete failed") } ?: "Delete failed"
                _uiEvents.tryEmit(UiEvent.ShowMessage(msg, isError = true))
            }
        }
    }

    private suspend fun evaluateExpenseAlerts(
        savedTxId: String,
        isNewEntry: Boolean,
        title: String,
        newExpenseAmount: Double,
        category: CategoryItem,
        dateMillis: Long
    ) {
        val dash = (dashboardState.value as? UiState.Success)?.data ?: return
        val currency = dash.currencyCode
        val now = System.currentTimeMillis()
        val txMonthKey = monthKeyFromMillis(dateMillis)
        val currentMonthKey = monthKeyFromMillis(now)
        if (txMonthKey != currentMonthKey) return

        val rawTransactions = (transactionsState.value as? UiState.Success)?.data ?: emptyList()
        // Merge the just-saved transaction in case the Firestore snapshot listener has not emitted yet.
        val syntheticTx = TransactionRecord(
            id = savedTxId,
            userId = currentUserId,
            title = title,
            amount = newExpenseAmount,
            type = TransactionType.EXPENSE.value,
            categoryId = category.id,
            categoryName = category.name,
            dateMillis = dateMillis
        )
        val transactions = buildList {
            if (savedTxId.isNotBlank()) add(syntheticTx)
            rawTransactions.forEach { if (it.id != savedTxId) add(it) }
        }

        val monthStart = startOfMonthMillis(now)
        val monthEnd = endOfMonthMillis(now)
        val monthExpenses = transactions.filter {
            it.transactionType == TransactionType.EXPENSE && it.dateMillis in monthStart..monthEnd
        }
        val existingEventKeys = dash.notifications.mapNotNull { it.eventKey }.toSet()

        // 1. Category budget threshold check (80%, 90%, 100%)
        val matchingBudget = dash.budgetStatuses
            .firstOrNull { it.budget.categoryId == category.id }?.budget
        if (matchingBudget != null && matchingBudget.monthlyLimit > 0.0) {
            val catSpent = monthExpenses.filter { it.categoryId == category.id }.sumOf { it.amount }
            val pct = (catSpent / matchingBudget.monthlyLimit) * 100.0
            var sent80 = matchingBudget.alertThreshold80Sent
            var sent90 = matchingBudget.alertThreshold90Sent
            var sent100 = matchingBudget.alertThreshold100Sent
            var alertThreshold: Int? = null

            if (pct >= 100.0 && !sent100) {
                sent100 = true; sent90 = true; sent80 = true
                alertThreshold = 100
            } else if (pct >= 90.0 && !sent90) {
                sent90 = true; sent80 = true
                alertThreshold = 90
            } else if (pct >= 80.0 && !sent80) {
                sent80 = true
                alertThreshold = 80
            }

            if (alertThreshold != null) {
                val eventKey = "budget_${currentMonthKey}_${category.id}_$alertThreshold"
                val alertTitle = "${category.name} Budget at $alertThreshold%"
                val alertMsg = "You've spent ${formatCurrency(catSpent, currency)} of your ${formatCurrency(matchingBudget.monthlyLimit, currency)} ${category.name} budget."
                repository.updateBudgetAlertFlags(matchingBudget.id, sent80, sent90, sent100)
                if (eventKey !in existingEventKeys) {
                    repository.createNotification(
                        title = alertTitle,
                        message = alertMsg,
                        kind = NotificationKind.BUDGET_WARNING.value,
                        eventKey = eventKey
                    )
                    _uiEvents.tryEmit(UiEvent.LocalAlert(alertTitle, alertMsg, alertThreshold + category.id.hashCode()))
                }
            }
        }

        // 2. Overall monthly budget check (80%, 90%, 100%)
        if (dash.overallMonthlyBudget > 0.0) {
            val totalSpent = monthExpenses.sumOf { it.amount }
            val overallPct = (totalSpent / dash.overallMonthlyBudget) * 100.0
            val hitLevel = when {
                overallPct >= 100.0 -> 100
                overallPct >= 90.0 -> 90
                overallPct >= 80.0 -> 80
                else -> null
            }
            if (hitLevel != null) {
                val eventKey = "overall_${currentMonthKey}_$hitLevel"
                if (eventKey !in existingEventKeys) {
                    val alertTitle = "Monthly Budget Reached $hitLevel%"
                    val alertMsg = "Total monthly spending is ${formatCurrency(totalSpent, currency)} out of ${formatCurrency(dash.overallMonthlyBudget, currency)}."
                    repository.createNotification(
                        title = alertTitle,
                        message = alertMsg,
                        kind = NotificationKind.BUDGET_WARNING.value,
                        eventKey = eventKey
                    )
                    _uiEvents.tryEmit(UiEvent.LocalAlert(alertTitle, alertMsg, ("overall_$hitLevel").hashCode()))
                }
            }
        }

        // 3. Unusual spending spike detection (new entries only, excluding the new transaction from baseline)
        if (isNewEntry) {
            val historicalExpenses = rawTransactions.filter {
                it.transactionType == TransactionType.EXPENSE && it.id != savedTxId
            }
            if (historicalExpenses.size >= 4) {
                val avg = historicalExpenses.map { it.amount }.average()
                if (avg > 0.0 && newExpenseAmount >= avg * 2.5 && newExpenseAmount >= 1000.0) {
                    val alertTitle = "Unusual Spending Detected"
                    val alertMsg = "\"$title\" (${formatCurrency(newExpenseAmount, currency)}) is over 2.5x your usual transaction average (${formatCurrency(avg, currency)})."
                    repository.createNotification(
                        title = alertTitle,
                        message = alertMsg,
                        kind = NotificationKind.UNUSUAL_SPENDING.value
                    )
                    _uiEvents.tryEmit(UiEvent.LocalAlert(alertTitle, alertMsg, title.hashCode()))
                }
            }
        }
    }

    fun saveCategory(
        categoryId: String?,
        name: String,
        type: TransactionType,
        iconKey: String,
        colorHex: Long,
        onDone: () -> Unit
    ) {
        val opKey = "save_cat_${categoryId ?: "new"}"
        if (!inFlightKeys.add(opKey)) return
        viewModelScope.launch {
            try {
                val res = repository.saveCategory(categoryId, name, type.value, iconKey, colorHex)
                if (res.isSuccess) {
                    _uiEvents.tryEmit(UiEvent.ShowMessage("Category saved"))
                    onDone()
                } else {
                    _uiEvents.tryEmit(
                        UiEvent.ShowMessage(
                            res.exceptionOrNull()?.let { friendlyFirestoreMessage(it, "Failed to save category") } ?: "Failed",
                            isError = true
                        )
                    )
                }
            } finally {
                inFlightKeys.remove(opKey)
            }
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            val res = repository.deleteCategory(categoryId)
            if (res.isSuccess) {
                _uiEvents.tryEmit(UiEvent.ShowMessage("Category removed"))
            } else {
                _uiEvents.tryEmit(
                    UiEvent.ShowMessage(
                        res.exceptionOrNull()?.let { friendlyFirestoreMessage(it, "Unable to delete category") } ?: "Unable to delete category",
                        isError = true
                    )
                )
            }
        }
    }

    fun saveBudget(
        existingBudgetId: String?,
        category: CategoryItem,
        monthlyLimit: Double,
        onDone: () -> Unit
    ) {
        val opKey = "save_budget_${existingBudgetId ?: category.id}"
        if (!inFlightKeys.add(opKey)) return
        viewModelScope.launch {
            try {
                val monthKey = monthKeyFromMillis(System.currentTimeMillis())
                val resolvedId = existingBudgetId
                    ?: (dashboardState.value as? UiState.Success)?.data?.allBudgets
                        ?.firstOrNull { it.categoryId == category.id && it.monthKey == monthKey }?.id
                val res = repository.upsertBudget(resolvedId, category.id, category.name, monthlyLimit, monthKey)
                if (res.isSuccess) {
                    _uiEvents.tryEmit(UiEvent.ShowMessage("Budget updated for ${category.name}"))
                    onDone()
                } else {
                    _uiEvents.tryEmit(
                        UiEvent.ShowMessage(
                            res.exceptionOrNull()?.let { friendlyFirestoreMessage(it, "Failed to save budget") } ?: "Failed to save budget",
                            isError = true
                        )
                    )
                }
            } finally {
                inFlightKeys.remove(opKey)
            }
        }
    }

    fun deleteBudget(budgetId: String) {
        viewModelScope.launch {
            val res = repository.deleteBudget(budgetId)
            if (res.isSuccess) {
                _uiEvents.tryEmit(UiEvent.ShowMessage("Budget deleted"))
            } else {
                _uiEvents.tryEmit(
                    UiEvent.ShowMessage(
                        res.exceptionOrNull()?.let { friendlyFirestoreMessage(it, "Failed to delete budget") } ?: "Failed to delete budget",
                        isError = true
                    )
                )
            }
        }
    }

    fun updateOverallMonthlyBudget(limit: Double) {
        viewModelScope.launch {
            val res = repository.updateUserSettings(monthlyBudgetLimit = limit)
            if (res.isSuccess) {
                _uiEvents.tryEmit(UiEvent.ShowMessage("Monthly budget limit updated"))
            } else {
                _uiEvents.tryEmit(
                    UiEvent.ShowMessage(
                        res.exceptionOrNull()?.let { friendlyFirestoreMessage(it, "Failed to update monthly budget") } ?: "Failed to update monthly budget",
                        isError = true
                    )
                )
            }
        }
    }

    fun updateCurrency(currencyCode: String) {
        viewModelScope.launch {
            val res = repository.updateUserSettings(currencyCode = currencyCode)
            if (res.isSuccess) {
                _uiEvents.tryEmit(UiEvent.ShowMessage("Currency updated to $currencyCode"))
            } else {
                _uiEvents.tryEmit(
                    UiEvent.ShowMessage(
                        res.exceptionOrNull()?.let { friendlyFirestoreMessage(it, "Failed to update currency") } ?: "Failed to update currency",
                        isError = true
                    )
                )
            }
        }
    }

    fun updatePaymentMethods(methods: List<String>) {
        viewModelScope.launch {
            val res = repository.updateUserSettings(paymentMethods = methods)
            if (res.isSuccess) {
                _uiEvents.tryEmit(UiEvent.ShowMessage("Payment methods updated"))
            } else {
                _uiEvents.tryEmit(
                    UiEvent.ShowMessage(
                        res.exceptionOrNull()?.let { friendlyFirestoreMessage(it, "Failed to update payment methods") } ?: "Failed to update payment methods",
                        isError = true
                    )
                )
            }
        }
    }

    fun saveGoal(
        goalId: String?,
        title: String,
        targetAmount: Double,
        savedAmount: Double,
        targetDateMillis: Long,
        iconKey: String,
        colorHex: Long,
        onDone: () -> Unit
    ) {
        val opKey = "save_goal_${goalId ?: "new"}"
        if (!inFlightKeys.add(opKey)) return
        viewModelScope.launch {
            try {
                val res = repository.saveSavingsGoal(goalId, title, targetAmount, savedAmount, targetDateMillis, iconKey, colorHex)
                if (res.isSuccess) {
                    _uiEvents.tryEmit(UiEvent.ShowMessage("Savings goal saved"))
                    onDone()
                } else {
                    _uiEvents.tryEmit(
                        UiEvent.ShowMessage(
                            res.exceptionOrNull()?.let { friendlyFirestoreMessage(it, "Failed to save goal") } ?: "Failed to save goal",
                            isError = true
                        )
                    )
                }
            } finally {
                inFlightKeys.remove(opKey)
            }
        }
    }

    fun contributeToGoal(goal: SavingsGoal, amount: Double, currencyCode: String, onDone: () -> Unit) {
        val opKey = "contribute_${goal.id}"
        if (!inFlightKeys.add(opKey)) return
        viewModelScope.launch {
            try {
                val res = repository.contributeToGoal(goal, amount)
                if (res.isSuccess) {
                    val updated = res.getOrNull()!!
                    val oldSaved = (updated.savedAmount - amount).coerceAtLeast(0.0)
                    val oldPct = if (updated.targetAmount > 0) (oldSaved / updated.targetAmount * 100).toInt() else 0
                    val newPct = if (updated.targetAmount > 0) (updated.savedAmount / updated.targetAmount * 100).toInt() else 0
                    val milestone = listOf(100, 75, 50).firstOrNull { newPct >= it && oldPct < it }
                    if (milestone != null) {
                        val title = if (milestone == 100) "Goal Completed: ${goal.title}!" else "${goal.title} Reached $milestone%"
                        val msg = "You've saved ${formatCurrency(updated.savedAmount, currencyCode)} toward your ${formatCurrency(updated.targetAmount, currencyCode)} goal."
                        repository.createNotification(
                            title = title,
                            message = msg,
                            kind = NotificationKind.GOAL_MILESTONE.value,
                            eventKey = "goal_${goal.id}_$milestone"
                        )
                        _uiEvents.tryEmit(UiEvent.LocalAlert(title, msg, goal.id.hashCode() + milestone))
                    }
                    _uiEvents.tryEmit(UiEvent.ShowMessage("Contribution recorded!"))
                    onDone()
                } else {
                    _uiEvents.tryEmit(
                        UiEvent.ShowMessage(
                            res.exceptionOrNull()?.let { friendlyFirestoreMessage(it, "Failed to record contribution") } ?: "Failed to record contribution",
                            isError = true
                        )
                    )
                }
            } finally {
                inFlightKeys.remove(opKey)
            }
        }
    }

    fun deleteGoal(goalId: String) {
        viewModelScope.launch {
            val res = repository.deleteSavingsGoal(goalId)
            if (res.isSuccess) {
                _uiEvents.tryEmit(UiEvent.ShowMessage("Savings goal removed"))
            } else {
                _uiEvents.tryEmit(
                    UiEvent.ShowMessage(
                        res.exceptionOrNull()?.let { friendlyFirestoreMessage(it, "Failed to delete savings goal") } ?: "Failed to delete savings goal",
                        isError = true
                    )
                )
            }
        }
    }

    fun saveRecurring(
        recurringId: String?,
        title: String,
        amount: Double,
        type: TransactionType,
        category: CategoryItem,
        paymentMethod: String,
        frequency: String,
        nextDueMillis: Long,
        subscription: Boolean,
        active: Boolean,
        notes: String?,
        onDone: () -> Unit
    ) {
        val opKey = "save_rec_${recurringId ?: "new"}"
        if (!inFlightKeys.add(opKey)) return
        viewModelScope.launch {
            try {
                val res = repository.saveRecurringTransaction(
                    recurringId, title, amount, type.value, category.id, category.name,
                    paymentMethod, frequency, nextDueMillis, subscription, active, notes
                )
                if (res.isSuccess) {
                    _uiEvents.tryEmit(UiEvent.ShowMessage("Recurring schedule saved"))
                    onDone()
                } else {
                    _uiEvents.tryEmit(
                        UiEvent.ShowMessage(
                            res.exceptionOrNull()?.let { friendlyFirestoreMessage(it, "Failed to save recurring entry") } ?: "Failed to save recurring entry",
                            isError = true
                        )
                    )
                }
            } finally {
                inFlightKeys.remove(opKey)
            }
        }
    }

    fun logRecurringNow(item: RecurringTransaction) {
        val opKey = "log_rec_${item.id}"
        if (!inFlightKeys.add(opKey)) return
        viewModelScope.launch {
            try {
                val res = repository.logRecurringOccurrence(item)
                if (res.isSuccess) {
                    _uiEvents.tryEmit(UiEvent.ShowMessage("Logged ${item.title} and scheduled next cycle"))
                } else {
                    _uiEvents.tryEmit(
                        UiEvent.ShowMessage(
                            res.exceptionOrNull()?.let { friendlyFirestoreMessage(it, "Failed to log recurring entry") } ?: "Failed to log recurring entry",
                            isError = true
                        )
                    )
                }
            } finally {
                inFlightKeys.remove(opKey)
            }
        }
    }

    fun deleteRecurring(recurringId: String) {
        viewModelScope.launch {
            val res = repository.deleteRecurringTransaction(recurringId)
            if (res.isSuccess) {
                _uiEvents.tryEmit(UiEvent.ShowMessage("Recurring item removed"))
            } else {
                _uiEvents.tryEmit(
                    UiEvent.ShowMessage(
                        res.exceptionOrNull()?.let { friendlyFirestoreMessage(it, "Failed to delete recurring item") } ?: "Failed to delete recurring item",
                        isError = true
                    )
                )
            }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            val res = repository.markNotificationRead(id)
            if (res.isFailure) {
                _uiEvents.tryEmit(UiEvent.ShowMessage("Could not update notification", isError = true))
            }
        }
    }

    fun markAllNotificationsRead(ids: List<String>) {
        viewModelScope.launch {
            val res = repository.markAllNotificationsRead(ids)
            if (res.isFailure) {
                _uiEvents.tryEmit(UiEvent.ShowMessage("Could not mark notifications read", isError = true))
            }
        }
    }

    fun deleteNotification(id: String) {
        viewModelScope.launch {
            val res = repository.deleteNotification(id)
            if (res.isFailure) {
                _uiEvents.tryEmit(UiEvent.ShowMessage("Could not delete notification", isError = true))
            }
        }
    }

    fun generateMonthlySummaryNotification() {
        viewModelScope.launch {
            val dash = (dashboardState.value as? UiState.Success)?.data ?: return@launch
            val currency = dash.currencyCode
            val monthKey = monthKeyFromMillis(System.currentTimeMillis())
            val topCat = dash.categoryBreakdown.firstOrNull()?.let { "${it.categoryName} (${formatCurrency(it.amount, currency)})" } ?: "None yet"
            val savings = dash.currentMonthIncome - dash.currentMonthExpense
            val msg = "Income: ${formatCurrency(dash.currentMonthIncome, currency)} • Spent: ${formatCurrency(dash.currentMonthExpense, currency)} • Net: ${formatCurrency(savings, currency)}. Top category: $topCat."
            repository.createNotification(
                title = "Monthly Financial Summary ($monthKey)",
                message = msg,
                kind = NotificationKind.MONTHLY_SUMMARY.value
            )
            _uiEvents.tryEmit(UiEvent.ShowMessage("Monthly summary generated"))
        }
    }

    private fun resolveFilterBounds(
        preset: DateFilterPreset,
        custom: Pair<Long, Long>?,
        now: Long
    ): Pair<Long, Long> = when (preset) {
        DateFilterPreset.TODAY -> startOfDayMillis(now) to endOfDayMillis(now)
        DateFilterPreset.THIS_WEEK -> startOfWeekMillis(now) to endOfDayMillis(now)
        DateFilterPreset.THIS_MONTH -> startOfMonthMillis(now) to endOfDayMillis(now)
        DateFilterPreset.THIS_YEAR -> startOfYearMillis(now) to endOfDayMillis(now)
        DateFilterPreset.CUSTOM -> if (custom != null) {
            startOfDayMillis(custom.first) to endOfDayMillis(custom.second)
        } else {
            startOfMonthMillis(now) to endOfDayMillis(now)
        }
    }

    private fun computeCategoryBreakdown(
        transactions: List<TransactionRecord>,
        catMap: Map<String, CategoryItem>
    ): List<CategoryBreakdown> {
        val expenses = transactions.filter { it.transactionType == TransactionType.EXPENSE }
        val total = expenses.sumOf { it.amount }
        if (total <= 0.0) return emptyList()

        return expenses.groupBy { it.categoryId }
            .map { (catId, list) ->
                val sum = list.sumOf { it.amount }
                val cat = catMap[catId]
                CategoryBreakdown(
                    categoryId = catId,
                    categoryName = cat?.name ?: list.firstOrNull()?.categoryName ?: "Others",
                    amount = sum,
                    percentage = ((sum / total) * 100.0).toFloat(),
                    colorHex = cat?.colorHex ?: 0xFF64748BL,
                    iconKey = cat?.iconKey ?: "category"
                )
            }
            .sortedByDescending { it.amount }
    }

    private fun buildWeeklySeries(transactions: List<TransactionRecord>, now: Long): List<DailyAmountPoint> {
        val cal = indianCalendar(startOfDayMillis(now)).apply {
            add(Calendar.DAY_OF_YEAR, -6)
        }
        val dayLabels = arrayOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        val points = mutableListOf<DailyAmountPoint>()
        repeat(7) {
            val dayStart = cal.timeInMillis
            val dayEnd = endOfDayMillis(dayStart)
            val dayTx = transactions.filter { it.dateMillis in dayStart..dayEnd }
            val inc = dayTx.filter { it.transactionType == TransactionType.INCOME }.sumOf { it.amount }
            val exp = dayTx.filter { it.transactionType == TransactionType.EXPENSE }.sumOf { it.amount }
            val label = dayLabels[(cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
            points.add(DailyAmountPoint(label, inc, exp))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return points
    }

    private fun buildMonthlySeries(
        transactions: List<TransactionRecord>,
        now: Long,
        monthsBack: Int = 6
    ): List<DailyAmountPoint> {
        val monthNames = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val cal = indianCalendar(startOfMonthMillis(now)).apply {
            add(Calendar.MONTH, -(monthsBack - 1))
        }
        val points = mutableListOf<DailyAmountPoint>()
        repeat(monthsBack) {
            val mStart = cal.timeInMillis
            val nextCal = (cal.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
            val mEnd = nextCal.timeInMillis - 1L
            val mTx = transactions.filter { it.dateMillis in mStart..mEnd }
            val inc = mTx.filter { it.transactionType == TransactionType.INCOME }.sumOf { it.amount }
            val exp = mTx.filter { it.transactionType == TransactionType.EXPENSE }.sumOf { it.amount }
            val label = monthNames[cal.get(Calendar.MONTH)]
            points.add(DailyAmountPoint(label, inc, exp))
            cal.add(Calendar.MONTH, 1)
        }
        return points
    }
}
