package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.auth.signOut
import com.example.data.ExportHelper
import com.example.data.LocalNotificationHelper
import com.example.data.SpendWiseRepository
import com.example.model.ThemeMode
import com.example.model.TransactionRecord
import com.example.model.TransactionType
import com.example.model.UiState
import com.example.ui.components.AddEditTransactionSheet
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.ReceiptPreviewDialog
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.BudgetsScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.RecurringScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionsScreen
import com.example.viewmodel.AiAssistantViewModel
import com.example.viewmodel.SpendWiseViewModel
import com.example.viewmodel.UiEvent
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class TopLevelTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("dashboard", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    LEDGER("transactions", "Ledger", Icons.AutoMirrored.Rounded.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
    REPORTS("analytics", "Reports", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    GOALS("goals", "Goals", Icons.Rounded.Savings, Icons.Outlined.Savings),
    ASSISTANT("assistant", "AI Coach", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome)
}

private object SecondaryRoute {
    const val BUDGETS = "budgets"
    const val CATEGORIES = "categories"
    const val RECURRING = "recurring"
    const val NOTIFICATIONS = "notifications"
    const val SETTINGS = "settings"
}

@Composable
fun SpendWiseAuthenticatedShell(
    user: FirebaseUser,
    themeMode: ThemeMode,
    onSelectTheme: (ThemeMode) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val spendWiseViewModel: SpendWiseViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                SpendWiseViewModel(SpendWiseRepository(db), user.uid)
            }
        }
    )

    val aiViewModel: AiAssistantViewModel = viewModel(
        key = "ai_${user.uid}",
        factory = viewModelFactory {
            initializer { AiAssistantViewModel() }
        }
    )

    LaunchedEffect(user.uid) {
        spendWiseViewModel.bootstrapUser(user)
    }

    val dashboardState by spendWiseViewModel.dashboardState.collectAsStateWithLifecycle()
    val transactionsState by spendWiseViewModel.transactionsState.collectAsStateWithLifecycle()
    val analyticsState by spendWiseViewModel.analyticsState.collectAsStateWithLifecycle()
    val selectedDateFilter by spendWiseViewModel.selectedDateFilter.collectAsStateWithLifecycle()
    val customDateRange by spendWiseViewModel.customDateRange.collectAsStateWithLifecycle()
    val analyticsPeriod by spendWiseViewModel.analyticsPeriod.collectAsStateWithLifecycle()
    val isSavingTransaction by spendWiseViewModel.isSavingTransaction.collectAsStateWithLifecycle()

    val aiMessages by aiViewModel.messages.collectAsStateWithLifecycle()
    val aiStreamingText by aiViewModel.streamingText.collectAsStateWithLifecycle()
    val aiLoading by aiViewModel.isChatLoading.collectAsStateWithLifecycle()
    val aiError by aiViewModel.chatError.collectAsStateWithLifecycle()
    val aiInsightState by aiViewModel.insightState.collectAsStateWithLifecycle()
    val receiptScanState by aiViewModel.receiptScanState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        spendWiseViewModel.uiEvents.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is UiEvent.LocalAlert -> {
                    LocalNotificationHelper.showAlertIfPermitted(context, event.title, event.message, event.id)
                }
            }
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: TopLevelTab.HOME.route
    val isTopLevel = TopLevelTab.entries.any { it.route == currentRoute }

    var showTransactionSheet by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionRecord?>(null) }
    var previewingReceipt by remember { mutableStateOf<TransactionRecord?>(null) }

    val dashboard = (dashboardState as? UiState.Success)?.data
    val allTransactions = (transactionsState as? UiState.Success)?.data ?: emptyList()

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail && isTopLevel) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        TopLevelTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (isTopLevel && currentRoute != TopLevelTab.ASSISTANT.route && dashboard != null) {
                    ExtendedFloatingActionButton(
                        onClick = { editingTransaction = null; showTransactionSheet = true },
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        text = { Text("Add Entry") },
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.testTag("add_transaction_fab")
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && isTopLevel) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        TopLevelTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = TopLevelTab.HOME.route,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 860.dp)
                    ) {
                        composable(TopLevelTab.HOME.route) {
                            when (val state = dashboardState) {
                                UiState.Loading -> LoadingCenter()
                                is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateCard(state.message) }
                                is UiState.Success -> {
                                    DashboardScreen(
                                        summary = state.data,
                                        selectedFilter = selectedDateFilter,
                                        customDateRange = customDateRange,
                                        onSelectFilter = { preset, range -> spendWiseViewModel.setDateFilter(preset, range) },
                                        onOpenNotifications = { navController.navigate(SecondaryRoute.NOTIFICATIONS) },
                                        onOpenSettings = { navController.navigate(SecondaryRoute.SETTINGS) },
                                        onOpenBudgets = { navController.navigate(SecondaryRoute.BUDGETS) },
                                        onOpenCategories = { navController.navigate(SecondaryRoute.CATEGORIES) },
                                        onOpenRecurring = { navController.navigate(SecondaryRoute.RECURRING) },
                                        onOpenAllTransactions = { navigateTopLevel(TopLevelTab.LEDGER.route) },
                                        onOpenGoals = { navigateTopLevel(TopLevelTab.GOALS.route) },
                                        onAddTransaction = { editingTransaction = null; showTransactionSheet = true },
                                        onEditTransaction = { tx -> editingTransaction = tx; showTransactionSheet = true },
                                        onPreviewReceipt = { tx -> previewingReceipt = tx }
                                    )
                                }
                            }
                        }

                        composable(TopLevelTab.LEDGER.route) {
                            when (val state = dashboardState) {
                                UiState.Loading -> LoadingCenter()
                                is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateCard(state.message) }
                                is UiState.Success -> {
                                    TransactionsScreen(
                                        transactions = allTransactions,
                                        categories = state.data.categories,
                                        paymentMethods = state.data.profile?.paymentMethods
                                            ?: listOf("UPI", "Credit Card", "Debit Card", "Cash", "Net Banking"),
                                        currencyCode = state.data.currencyCode,
                                        onAddTransaction = { editingTransaction = null; showTransactionSheet = true },
                                        onEditTransaction = { tx -> editingTransaction = tx; showTransactionSheet = true },
                                        onPreviewReceipt = { tx -> previewingReceipt = tx }
                                    )
                                }
                            }
                        }

                        composable(TopLevelTab.REPORTS.route) {
                            when (val aState = analyticsState) {
                                UiState.Loading -> LoadingCenter()
                                is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateCard(aState.message) }
                                is UiState.Success -> {
                                    AnalyticsScreen(
                                        analytics = aState.data,
                                        currencyCode = dashboard?.currencyCode ?: "INR",
                                        selectedPeriod = analyticsPeriod,
                                        onSelectPeriod = { spendWiseViewModel.setAnalyticsPeriod(it) },
                                        onNotify = { msg, _ ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        }
                                    )
                                }
                            }
                        }

                        composable(TopLevelTab.GOALS.route) {
                            when (val state = dashboardState) {
                                UiState.Loading -> LoadingCenter()
                                is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateCard(state.message) }
                                is UiState.Success -> {
                                    GoalsScreen(
                                        goals = state.data.goals,
                                        currencyCode = state.data.currencyCode,
                                        onSaveGoal = { id, title, target, saved, dateMillis, iconKey, colorHex, onDone ->
                                            spendWiseViewModel.saveGoal(id, title, target, saved, dateMillis, iconKey, colorHex, onDone)
                                        },
                                        onContribute = { goal, amt, onDone ->
                                            spendWiseViewModel.contributeToGoal(goal, amt, state.data.currencyCode, onDone)
                                        },
                                        onDeleteGoal = { id -> spendWiseViewModel.deleteGoal(id) }
                                    )
                                }
                            }
                        }

                        composable(TopLevelTab.ASSISTANT.route) {
                            AiAssistantScreen(
                                dashboard = dashboard,
                                messages = aiMessages,
                                streamingText = aiStreamingText,
                                isChatLoading = aiLoading,
                                chatError = aiError,
                                insightState = aiInsightState,
                                onSendMessage = { q -> aiViewModel.sendUserMessage(q, dashboard) },
                                onAnalyzeMonth = {
                                    dashboard?.let { aiViewModel.generateStructuredInsights(it) }
                                },
                                onClearChat = { aiViewModel.clearChat() }
                            )
                        }

                        composable(SecondaryRoute.BUDGETS) {
                            val d = dashboard
                            if (d == null) {
                                LoadingCenter()
                            } else {
                                BudgetsScreen(
                                    overallLimit = d.overallMonthlyBudget,
                                    currentMonthSpent = d.currentMonthExpense,
                                    budgetStatuses = d.budgetStatuses,
                                    expenseCategories = d.categories.filter { it.transactionType == TransactionType.EXPENSE },
                                    currencyCode = d.currencyCode,
                                    onUpdateOverallLimit = { spendWiseViewModel.updateOverallMonthlyBudget(it) },
                                    onSaveCategoryBudget = { id, cat, limit, onDone ->
                                        spendWiseViewModel.saveBudget(id, cat, limit, onDone)
                                    },
                                    onDeleteBudget = { spendWiseViewModel.deleteBudget(it) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }

                        composable(SecondaryRoute.CATEGORIES) {
                            val d = dashboard
                            if (d == null) {
                                LoadingCenter()
                            } else {
                                CategoriesScreen(
                                    categories = d.categories,
                                    onSaveCategory = { id, name, type, iconKey, colorHex, onDone ->
                                        spendWiseViewModel.saveCategory(id, name, type, iconKey, colorHex, onDone)
                                    },
                                    onDeleteCategory = { spendWiseViewModel.deleteCategory(it) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }

                        composable(SecondaryRoute.RECURRING) {
                            val d = dashboard
                            if (d == null) {
                                LoadingCenter()
                            } else {
                                RecurringScreen(
                                    recurringItems = d.recurring,
                                    categories = d.categories,
                                    paymentMethods = d.profile?.paymentMethods
                                        ?: listOf("UPI", "Credit Card", "Debit Card", "Cash", "Net Banking"),
                                    currencyCode = d.currencyCode,
                                    onSaveRecurring = { id, title, amt, type, cat, pm, freq, due, sub, active, notes, onDone ->
                                        spendWiseViewModel.saveRecurring(id, title, amt, type, cat, pm, freq, due, sub, active, notes, onDone)
                                    },
                                    onLogNow = { spendWiseViewModel.logRecurringNow(it) },
                                    onDeleteRecurring = { spendWiseViewModel.deleteRecurring(it) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }

                        composable(SecondaryRoute.NOTIFICATIONS) {
                            val d = dashboard
                            if (d == null) {
                                LoadingCenter()
                            } else {
                                NotificationsScreen(
                                    notifications = d.notifications,
                                    onMarkRead = { spendWiseViewModel.markNotificationRead(it) },
                                    onMarkAllRead = { spendWiseViewModel.markAllNotificationsRead(it) },
                                    onDelete = { spendWiseViewModel.deleteNotification(it) },
                                    onGenerateMonthlySummary = { spendWiseViewModel.generateMonthlySummaryNotification() },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }

                        composable(SecondaryRoute.SETTINGS) {
                            val d = dashboard
                            SettingsScreen(
                                profile = d?.profile,
                                themeMode = themeMode,
                                transactions = allTransactions,
                                categories = d?.categories ?: emptyList(),
                                budgets = d?.allBudgets ?: emptyList(),
                                goals = d?.goals ?: emptyList(),
                                recurring = d?.recurring ?: emptyList(),
                                onSelectTheme = onSelectTheme,
                                onSelectCurrency = { spendWiseViewModel.updateCurrency(it) },
                                onUpdatePaymentMethods = { spendWiseViewModel.updatePaymentMethods(it) },
                                onSignOut = {
                                    signOut(credentialManager = credentialManager, scope = scope)
                                },
                                onNotify = { msg, _ ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTransactionSheet && dashboard != null) {
        AddEditTransactionSheet(
            existing = editingTransaction,
            categories = dashboard.categories,
            paymentMethods = dashboard.profile?.paymentMethods
                ?: listOf("UPI", "Credit Card", "Debit Card", "Cash", "Net Banking"),
            receiptScanState = receiptScanState,
            onScanReceipt = { bmp, cats, pms -> aiViewModel.scanReceipt(bmp, cats, pms) },
            onResetScan = { aiViewModel.resetReceiptScanState() },
            onSave = { id, title, amt, type, cat, dateMillis, pm, notes, receiptPath ->
                spendWiseViewModel.saveTransaction(
                    existingId = id,
                    title = title,
                    amount = amt,
                    type = type,
                    category = cat,
                    dateMillis = dateMillis,
                    paymentMethod = pm,
                    notes = notes,
                    receiptLocalPath = receiptPath,
                    onDone = { showTransactionSheet = false }
                )
            },
            onDelete = { id ->
                val receiptToDelete = allTransactions.firstOrNull { it.id == id }?.receiptLocalPath
                spendWiseViewModel.deleteTransaction(id)
                if (!receiptToDelete.isNullOrBlank()) {
                    ExportHelper.deleteReceiptIfOwned(context, receiptToDelete)
                }
            },
            onDismiss = { showTransactionSheet = false },
            isSaving = isSavingTransaction
        )
    }

    if (previewingReceipt != null && !previewingReceipt!!.receiptLocalPath.isNullOrBlank()) {
        ReceiptPreviewDialog(
            receiptPath = previewingReceipt!!.receiptLocalPath!!,
            title = previewingReceipt!!.title,
            onDismiss = { previewingReceipt = null }
        )
    }
}

@Composable
private fun LoadingCenter() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}
