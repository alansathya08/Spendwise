package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.CategoryPresets
import com.example.core.formatCompactCurrency
import com.example.core.formatCurrency
import com.example.core.formatIndianDate
import com.example.core.istMillisToUtcDatePickerMillis
import com.example.core.utcDatePickerMillisToIstStartOfDay
import com.example.model.DateFilterPreset
import com.example.model.SavingsGoal
import com.example.model.TransactionRecord
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExpenseTrendLineChart
import com.example.ui.components.IncomeExpenseBarChart
import com.example.ui.components.TransactionRowCard
import com.example.ui.components.WeeklySpendingBarChart
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalSpendWiseColors
import com.example.viewmodel.DashboardSummary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    summary: DashboardSummary,
    selectedFilter: DateFilterPreset,
    customDateRange: Pair<Long, Long>?,
    onSelectFilter: (DateFilterPreset, Pair<Long, Long>?) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenRecurring: () -> Unit,
    onOpenAllTransactions: () -> Unit,
    onOpenGoals: () -> Unit,
    onAddTransaction: () -> Unit,
    onEditTransaction: (TransactionRecord) -> Unit,
    onPreviewReceipt: (TransactionRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSpendWiseColors.current
    val currency = summary.currencyCode
    val catMap = remember(summary.categories) { summary.categories.associateBy { it.id } }
    var showRangePicker by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Welcome back,",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = summary.profile?.displayName?.ifBlank { "SpendWise" } ?: "SpendWise",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (summary.unreadNotificationsCount > 0) {
                                    Badge(containerColor = semantic.expense) {
                                        Text("${summary.unreadNotificationsCount.coerceAtMost(99)}")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Notifications,
                                contentDescription = "Notifications"
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings"
                        )
                    }
                }
            }
        }

        // 2. Date Filter Pills
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DateFilterPreset.entries.forEach { preset ->
                    val label = if (preset == DateFilterPreset.CUSTOM && customDateRange != null && selectedFilter == DateFilterPreset.CUSTOM) {
                        "${formatIndianDate(customDateRange.first).take(5)}–${formatIndianDate(customDateRange.second).take(5)}"
                    } else {
                        preset.label
                    }
                    FilterChip(
                        selected = selectedFilter == preset,
                        onClick = {
                            if (preset == DateFilterPreset.CUSTOM) {
                                showRangePicker = true
                            } else {
                                onSelectFilter(preset, null)
                            }
                        },
                        leadingIcon = if (preset == DateFilterPreset.CUSTOM) {
                            { Icon(Icons.Rounded.DateRange, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        label = { Text(label) }
                    )
                }
            }
        }

        // 3. Hero Net Balance Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(colors = listOf(semantic.heroStart, semantic.heroEnd))
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Total Balance",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = formatCurrency(summary.totalBalance, currency),
                                style = MaterialTheme.typography.displaySmall,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "Savings Rate",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.75f)
                                )
                                Text(
                                    text = "${String.format("%.1f", summary.savingsRatePercent)}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                    color = if (summary.savingsRatePercent >= 0f) Color(0xFF6EE7B7) else Color(0xFFFDA4AF)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroCashflowPill(
                            label = "Income (${selectedFilter.label})",
                            amount = formatCurrency(summary.periodIncome, currency),
                            icon = Icons.Rounded.ArrowDownward,
                            accent = Color(0xFF6EE7B7),
                            modifier = Modifier.weight(1f)
                        )
                        HeroCashflowPill(
                            label = "Expenses (${selectedFilter.label})",
                            amount = formatCurrency(summary.periodExpense, currency),
                            icon = Icons.Rounded.ArrowUpward,
                            accent = Color(0xFFFDA4AF),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.10f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Monthly Net Savings",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            val monthSavings = summary.currentMonthIncome - summary.currentMonthExpense
                            Text(
                                text = formatCurrency(monthSavings, currency),
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                color = if (monthSavings >= 0) Color(0xFF6EE7B7) else Color(0xFFFDA4AF)
                            )
                        }
                    }
                }
            }
        }

        // 4. Quick Access Action Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickNavChip(
                    icon = Icons.Rounded.PieChart,
                    label = "Budgets",
                    tint = semantic.warning,
                    onClick = onOpenBudgets,
                    modifier = Modifier.weight(1f)
                )
                QuickNavChip(
                    icon = Icons.Rounded.Autorenew,
                    label = if (summary.dueRecurringCount > 0) "Bills (${summary.dueRecurringCount})" else "Recurring",
                    tint = semantic.aiAccent,
                    onClick = onOpenRecurring,
                    modifier = Modifier.weight(1f)
                )
                QuickNavChip(
                    icon = Icons.Rounded.Category,
                    label = "Categories",
                    tint = semantic.income,
                    onClick = onOpenCategories,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 5. Budget Utilization Card
        item {
            val util = summary.budgetUtilizationRatio.coerceIn(0f, 1.5f)
            val animProgress by animateFloatAsState(
                targetValue = util.coerceIn(0f, 1f),
                animationSpec = tween(600),
                label = "budgetUtil"
            )
            val statusColor = when {
                util >= 1.0f -> semantic.expense
                util >= 0.9f -> semantic.expense
                util >= 0.8f -> semantic.warning
                else -> semantic.income
            }
            val pct = (summary.budgetUtilizationRatio * 100f).toInt()

            DashboardSectionCard(
                title = "Monthly Budget Utilization",
                actionLabel = "Manage",
                onAction = onOpenBudgets
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${formatCurrency(summary.currentMonthExpense, currency)} spent",
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "of ${formatCurrency(summary.overallMonthlyBudget, currency)} monthly limit",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = statusColor.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (pct >= 80) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = "Budget warning",
                                    tint = statusColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = "$pct% used",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = statusColor
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { animProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape),
                    color = statusColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (summary.remainingOverallBudget >= 0) {
                        "${formatCurrency(summary.remainingOverallBudget, currency)} remaining this month"
                    } else {
                        "Exceeded by ${formatCurrency(-summary.remainingOverallBudget, currency)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (summary.remainingOverallBudget >= 0) MaterialTheme.colorScheme.onSurfaceVariant else semantic.expense
                )
            }
        }

        // 6. Income vs Expense Bar Chart
        item {
            DashboardSectionCard(title = "Income vs Expenses (6 Months)") {
                IncomeExpenseBarChart(
                    points = summary.monthlySeries,
                    currencyCode = currency
                )
            }
        }

        // 7. Category Breakdown Donut Chart
        item {
            DashboardSectionCard(title = "Expense Breakdown (${selectedFilter.label})") {
                CategoryDonutChart(
                    breakdown = summary.categoryBreakdown,
                    currencyCode = currency
                )
            }
        }

        // 8. Monthly Spending Trend Line Chart
        item {
            DashboardSectionCard(title = "Monthly Spending Trend") {
                ExpenseTrendLineChart(
                    points = summary.monthlySeries,
                    currencyCode = currency
                )
            }
        }

        // 9. Weekly Spending Chart
        item {
            DashboardSectionCard(title = "Weekly Spending (Last 7 Days)") {
                WeeklySpendingBarChart(
                    points = summary.dailySeries,
                    currencyCode = currency
                )
            }
        }

        // 10. Financial Goals Progress
        item {
            DashboardSectionCard(
                title = "Financial Goals",
                actionLabel = "All Goals",
                onAction = onOpenGoals
            ) {
                if (summary.goals.isEmpty()) {
                    Text(
                        text = "Create savings targets like an Emergency Fund or Laptop to track progress here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(summary.goals, key = { it.id }) { goal ->
                            GoalPreviewTile(goal = goal, currencyCode = currency, onClick = onOpenGoals)
                        }
                    }
                }
            }
        }

        // 11. Recent Transactions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Transactions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onOpenAllTransactions) {
                    Text("See All")
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }

        if (summary.recentTransactions.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = "No transactions yet",
                    subtitle = "Tap + Add Entry to log your first income or expense and unlock live charts & AI coaching.",
                    actionLabel = "Add First Entry",
                    onAction = onAddTransaction
                )
            }
        } else {
            items(summary.recentTransactions, key = { it.id }) { tx ->
                val cat = catMap[tx.categoryId]
                TransactionRowCard(
                    transaction = tx,
                    categoryColorHex = cat?.colorHex ?: 0xFF64748BL,
                    categoryIconKey = cat?.iconKey ?: "category",
                    currencyCode = currency,
                    onClick = { onEditTransaction(tx) },
                    onReceiptClick = if (!tx.receiptLocalPath.isNullOrBlank()) {
                        { onPreviewReceipt(tx) }
                    } else null
                )
            }
        }
    }

    if (showRangePicker) {
        val rangeState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = customDateRange?.first?.let(::istMillisToUtcDatePickerMillis),
            initialSelectedEndDateMillis = customDateRange?.second?.let(::istMillisToUtcDatePickerMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showRangePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val s = rangeState.selectedStartDateMillis?.let(::utcDatePickerMillisToIstStartOfDay)
                        val e = rangeState.selectedEndDateMillis?.let(::utcDatePickerMillisToIstStartOfDay) ?: s
                        if (s != null && e != null) {
                            onSelectFilter(DateFilterPreset.CUSTOM, s to e)
                        }
                        showRangePicker = false
                    }
                ) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showRangePicker = false }) { Text("Cancel") }
            }
        ) {
            DateRangePicker(
                state = rangeState,
                modifier = Modifier.height(420.dp)
            )
        }
    }
}

@Composable
private fun HeroCashflowPill(
    label: String,
    amount: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.12f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            }
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = amount,
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun QuickNavChip(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSpendWiseColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .border(1.dp, semantic.cardBorder, MaterialTheme.shapes.medium)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DashboardSectionCard(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val semantic = LocalSpendWiseColors.current
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, semantic.cardBorder, MaterialTheme.shapes.large)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (actionLabel != null && onAction != null) {
                    TextButton(onClick = onAction) {
                        Text(actionLabel)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun GoalPreviewTile(
    goal: SavingsGoal,
    currencyCode: String,
    onClick: () -> Unit
) {
    val tint = Color(goal.colorHex)
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier
            .width(180.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = CategoryPresets.iconForKey(goal.iconKey),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = goal.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            LinearProgressIndicator(
                progress = { goal.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape),
                color = tint,
                trackColor = MaterialTheme.colorScheme.surface
            )
            Text(
                text = "${formatCompactCurrency(goal.savedAmount, currencyCode)} / ${formatCompactCurrency(goal.targetAmount, currencyCode)}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMono,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
