package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.formatCompactCurrency
import com.example.core.formatCurrency
import com.example.data.ExportHelper
import com.example.model.AnalyticsPeriod
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.IncomeExpenseBarChart
import com.example.ui.components.WeeklySpendingBarChart
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalSpendWiseColors
import com.example.viewmodel.AnalyticsSummary

@Composable
fun AnalyticsScreen(
    analytics: AnalyticsSummary,
    currencyCode: String,
    selectedPeriod: AnalyticsPeriod,
    onSelectPeriod: (AnalyticsPeriod) -> Unit,
    onNotify: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val semantic = LocalSpendWiseColors.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Bold Header + Period Icon Badge
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Analytics",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${selectedPeriod.label} performance overview",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = "Selected period",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Filled Pill Period Selector matching mockup
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnalyticsPeriod.entries.forEach { period ->
                    val selected = selectedPeriod == period
                    Surface(
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .border(
                                width = 1.dp,
                                color = if (selected) Color.Transparent else semantic.cardBorder,
                                shape = CircleShape
                            )
                            .clip(CircleShape)
                            .clickable { onSelectPeriod(period) }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = period.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Prominent Centered Donut Chart Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, semantic.cardBorder, MaterialTheme.shapes.large)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    CategoryDonutChart(
                        breakdown = analytics.categoryBreakdown,
                        currencyCode = currencyCode,
                        centerSummaryLayout = true
                    )
                }
            }
        }

        // Spending Trend Card (Violet Gradient Bars)
        item {
            DashboardSectionCard(title = "Spending Trend") {
                WeeklySpendingBarChart(
                    points = analytics.comparisonSeries,
                    currencyCode = currencyCode
                )
            }
        }

        // KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnalyticsKpiCard(
                        label = "Savings Rate",
                        value = "${String.format("%.1f", analytics.savingsPercentage)}%",
                        subtitle = "Net: ${formatCompactCurrency(analytics.netSavings, currencyCode)}",
                        accent = if (analytics.savingsPercentage >= 0f) semantic.income else semantic.expense,
                        modifier = Modifier.weight(1f)
                    )
                    AnalyticsKpiCard(
                        label = "Avg Daily Spend",
                        value = formatCompactCurrency(analytics.averageDailyExpense, currencyCode),
                        subtitle = "${analytics.periodTransactions.size} total entries",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val top = analytics.highestSpendingCategory
                    AnalyticsKpiCard(
                        label = "Top Category",
                        value = top?.categoryName ?: "None",
                        subtitle = if (top != null) formatCurrency(top.amount, currencyCode) else "No expenses",
                        accent = if (top != null) Color(top.colorHex) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    val mom = analytics.monthOverMonthExpenseDeltaPct
                    val momLabel = when {
                        mom == null -> "N/A"
                        mom >= 0f -> "+${String.format("%.1f", mom)}%"
                        else -> "${String.format("%.1f", mom)}%"
                    }
                    AnalyticsKpiCard(
                        label = "Month-over-Month",
                        value = momLabel,
                        subtitle = "Prev: ${formatCompactCurrency(analytics.previousMonthExpense, currencyCode)}",
                        accent = if (mom != null && mom > 0f) semantic.expense else semantic.income,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Month-over-Month Comparison Card
        item {
            DashboardSectionCard(title = "Month-over-Month Comparison") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("This Month", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = formatCurrency(analytics.currentMonthExpense, currencyCode),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    val delta = analytics.monthOverMonthExpenseDeltaPct
                    if (delta != null) {
                        val isHigher = delta > 0f
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = (if (isHigher) semantic.expense else semantic.income).copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isHigher) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown,
                                    contentDescription = null,
                                    tint = if (isHigher) semantic.expense else semantic.income,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${if (isHigher) "+" else ""}${String.format("%.1f", delta)}% vs last mo",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isHigher) semantic.expense else semantic.income,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Last Month", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = formatCurrency(analytics.previousMonthExpense, currencyCode),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Income vs Expense Comparison Chart
        item {
            DashboardSectionCard(title = "Income vs Expense Comparison") {
                IncomeExpenseBarChart(
                    points = analytics.comparisonSeries,
                    currencyCode = currencyCode
                )
            }
        }

        // Category Breakdown Bars
        if (analytics.categoryBreakdown.isNotEmpty()) {
            item {
                DashboardSectionCard(title = "Category Breakdown") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        analytics.categoryBreakdown.forEach { cat ->
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = cat.categoryName,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${formatCurrency(cat.amount, currencyCode)} (${String.format("%.1f", cat.percentage)}%)",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = JetBrainsMono
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (cat.percentage / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape),
                                    color = Color(cat.colorHex),
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    strokeCap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }
            }
        }

        // Export Actions (CSV & PDF)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val uri = ExportHelper.exportTransactionsCsv(
                            context,
                            analytics.periodTransactions,
                            currencyCode
                        )
                        if (uri != null) {
                            ExportHelper.launchShareIntent(context, uri, "text/csv", "SpendWise ${selectedPeriod.label} CSV Report")
                        } else {
                            onNotify("Unable to generate CSV report.", true)
                        }
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("export_csv_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export CSV")
                }

                Button(
                    onClick = {
                        val uri = ExportHelper.exportReportPdf(
                            context = context,
                            periodLabel = selectedPeriod.label,
                            transactions = analytics.periodTransactions,
                            totalIncome = analytics.totalIncome,
                            totalExpense = analytics.totalExpense,
                            currencyCode = currencyCode,
                            categoryBreakdown = analytics.categoryBreakdown.map { it.categoryName to it.amount }
                        )
                        if (uri != null) {
                            ExportHelper.launchShareIntent(context, uri, "application/pdf", "SpendWise ${selectedPeriod.label} PDF Report")
                        } else {
                            onNotify("Unable to generate PDF report.", true)
                        }
                    },
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("export_pdf_button")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export PDF")
                }
            }
        }
    }
}

@Composable
private fun AnalyticsKpiCard(
    label: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSpendWiseColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.border(1.dp, semantic.cardBorder, MaterialTheme.shapes.large)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
