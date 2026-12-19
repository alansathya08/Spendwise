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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.components.MintWalletBadge
import com.example.ui.components.TransactionRowCard
import com.example.ui.components.WeeklySpendingBarChart
import com.example.ui.theme.IndigoHeroEnd
import com.example.ui.theme.IndigoHeroMid
import com.example.ui.theme.IndigoHeroStart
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
    onOpenAiCoach: () -> Unit,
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

    val firstName = remember(summary.profile?.displayName) {
        summary.profile?.displayName
            ?.trim()
            ?.substringBefore(' ')
            ?.takeIf { it.isNotBlank() }
            ?: "there"
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Curved Royal Indigo-Violet Header + Overlapping White Available Balance Card
        item {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Header Gradient Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                        .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(IndigoHeroStart, IndigoHeroMid, IndigoHeroEnd)
                            )
                        )
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hello, $firstName!",
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Here's your financial overview",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(
                                onClick = onOpenAiCoach,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .testTag("header_ai_coach_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "AI Coach",
                                    tint = Color.White,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            IconButton(
                                onClick = onOpenNotifications,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .testTag("notifications_button")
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
                                        contentDescription = "Notifications",
                                        tint = Color.White,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Overlapping Elevated White Available Balance Card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = 98.dp)
                        .border(1.dp, semantic.cardBorder, RoundedCornerShape(24.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Available Balance",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = formatCurrency(summary.totalBalance, currency),
                                style = MaterialTheme.typography.displaySmall,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))
                            val positiveRate = summary.savingsRatePercent >= 0f
                            val trendColor = if (positiveRate) semantic.income else semantic.expense
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (positiveRate) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                    contentDescription = null,
                                    tint = trendColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${if (positiveRate) "+" else ""}${String.format("%.1f", summary.savingsRatePercent)}% savings rate",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = trendColor
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        MintWalletBadge(size = 54.dp)
                    }
                }
            }
        }

        // 2. Underline Period Selector Tabs (Matching reference screen)
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                val presets = listOf(
                    DateFilterPreset.THIS_MONTH,
                    DateFilterPreset.THIS_WEEK,
                    DateFilterPreset.THIS_YEAR,
                    DateFilterPreset.CUSTOM
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    presets.forEach { preset ->
                        val isSelected = selectedFilter == preset
                        val label = if (preset == DateFilterPreset.CUSTOM && customDateRange != null && isSelected) {
                            "${formatIndianDate(customDateRange.first).take(5)}–${formatIndianDate(customDateRange.second).take(5)}"
                        } else {
                            preset.label
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    if (preset == DateFilterPreset.CUSTOM) {
                                        showRangePicker = true
                                    } else {
                                        onSelectFilter(preset, null)
                                    }
                                }
                                .padding(horizontal = 4.dp, vertical = 8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (preset == DateFilterPreset.CUSTOM) {
                                    Icon(
                                        imageVector = Icons.Rounded.DateRange,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .width(if (isSelected) 54.dp else 0.dp)
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }
                HorizontalDivider(color = semantic.cardBorder.copy(alpha = 0.7f))
            }
        }

        // 3. Smooth Lavender Area Line Chart (Primary visual from Home mockup)
        item {
            DashboardSectionCard(
                title = "Spending Overview",
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                ExpenseTrendLineChart(
                    points = summary.monthlySeries,
                    currencyCode = currency
                )
            }
        }

        // 4. Side-by-Side Total Expenses & Total Savings Cards
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val momExpDelta = if (summary.previousMonthExpense > 0.0) {
                    ((summary.currentMonthExpense - summary.previousMonthExpense) / summary.previousMonthExpense) * 100.0
                } else null
                val expDeltaLabel = momExpDelta?.let {
                    "${if (it >= 0) "+" else ""}${String.format("%.0f", it)}% vs last mo"
                } ?: "${selectedFilter.label}"
                val expIsHigher = (momExpDelta ?: 0.0) > 0.0

                MetricMiniCard(
                    label = "Total Expenses",
                    amount = formatCurrency(summary.periodExpense, currency),
                    deltaText = expDeltaLabel,
                    isPositive = !expIsHigher && momExpDelta != null,
                    isNeutral = momExpDelta == null,
                    icon = Icons.Rounded.ArrowDownward,
                    modifier = Modifier.weight(1f)
                )

                val savingsPositive = summary.periodSavings >= 0.0
                MetricMiniCard(
                    label = "Total Savings",
                    amount = formatCurrency(summary.periodSavings, currency),
                    deltaText = "${if (summary.savingsRatePercent >= 0f) "+" else ""}${String.format("%.0f", summary.savingsRatePercent)}% rate",
                    isPositive = savingsPositive,
                    isNeutral = summary.periodIncome <= 0.0,
                    icon = if (savingsPositive) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 5. Compact Quick Access Strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Rounded.PieChart,
                    label = "Budgets",
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = onOpenBudgets,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                    label = "Ledger",
                    tint = Color(0xFF2196F3),
                    onClick = onOpenAllTransactions,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.Autorenew,
                    label = if (summary.dueRecurringCount > 0) "Bills (${summary.dueRecurringCount})" else "Bills",
                    tint = semantic.warning,
                    onClick = onOpenRecurring,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.Category,
                    label = "Tags",
                    tint = semantic.income,
                    onClick = onOpenCategories,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 6. Budget Utilization Card
        item {
            val util = summary.budgetUtilizationRatio.coerceIn(0f, 1.5f)
            val animProgress by animateFloatAsState(
                targetValue = util.coerceIn(0f, 1f),
                animationSpec = tween(600),
                label = "budgetUtil"
            )
            val statusColor = when {
                util >= 0.9f -> semantic.expense
                util >= 0.8f -> semantic.warning
                else -> semantic.income
            }
            val pct = (summary.budgetUtilizationRatio * 100f).toInt()

            DashboardSectionCard(
                title = "Monthly Budget",
                actionLabel = "Manage",
                onAction = onOpenBudgets,
                modifier = Modifier.padding(horizontal = 16.dp)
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
                                    modifier = Modifier.size(15.dp)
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animProgress)
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    colors = if (util >= 0.9f) {
                                        listOf(semantic.warning, semantic.expense)
                                    } else {
                                        listOf(semantic.income, MaterialTheme.colorScheme.primary)
                                    }
                                )
                            )
                    )
                }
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

        // 7. Expense Breakdown Donut Chart
        item {
            DashboardSectionCard(
                title = "Expense Breakdown (${selectedFilter.label})",
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                CategoryDonutChart(
                    breakdown = summary.categoryBreakdown,
                    currencyCode = currency
                )
            }
        }

        // 8. Income vs Expense Bar Chart
        item {
            DashboardSectionCard(
                title = "Income vs Expenses (6 Months)",
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                IncomeExpenseBarChart(
                    points = summary.monthlySeries,
                    currencyCode = currency
                )
            }
        }

        // 9. Weekly Spending Chart
        item {
            DashboardSectionCard(
                title = "Weekly Spending (Last 7 Days)",
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                WeeklySpendingBarChart(
                    points = summary.dailySeries,
                    currencyCode = currency
                )
            }
        }

        // 10. Financial Goals Progress
        item {
            DashboardSectionCard(
                title = "Savings Goals",
                actionLabel = "All Goals",
                onAction = onOpenGoals,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                if (summary.goals.isEmpty()) {
                    Text(
                        text = "Create savings targets like Dream Vacation or Emergency Fund to track progress here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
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
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    EmptyStateCard(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        title = "No transactions yet",
                        subtitle = "Tap + below to log your first income or expense and unlock live charts & AI coaching.",
                        actionLabel = "Add First Entry",
                        onAction = onAddTransaction
                    )
                }
            }
        } else {
            items(summary.recentTransactions, key = { it.id }) { tx ->
                val cat = catMap[tx.categoryId]
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    TransactionRowCard(
                        transaction = tx,
                        categoryColorHex = cat?.colorHex ?: 0xFF6B698AL,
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
private fun MetricMiniCard(
    label: String,
    amount: String,
    deltaText: String,
    isPositive: Boolean,
    isNeutral: Boolean,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSpendWiseColors.current
    val accent = when {
        isNeutral -> MaterialTheme.colorScheme.onSurfaceVariant
        isPositive -> semantic.income
        else -> semantic.expense
    }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        modifier = modifier.border(1.dp, semantic.cardBorder, RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = amount,
                style = MaterialTheme.typography.titleLarge,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (!isNeutral) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
                }
                Text(
                    text = deltaText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSpendWiseColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .border(1.dp, semantic.cardBorder, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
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
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val semantic = LocalSpendWiseColors.current
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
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
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = Modifier
            .width(184.dp)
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
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(tint.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = CategoryPresets.iconForKey(goal.iconKey),
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(16.dp)
                    )
                }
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
                trackColor = MaterialTheme.colorScheme.surface,
                strokeCap = StrokeCap.Round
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
