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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.endOfDayMillis
import com.example.core.formatCurrency
import com.example.core.formatIndianDate
import com.example.core.formatMonthYear
import com.example.core.indianCalendar
import com.example.core.startOfDayMillis
import com.example.model.CategoryItem
import com.example.model.TransactionRecord
import com.example.model.TransactionType
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalSpendWiseColors
import java.util.Calendar

@Composable
fun TransactionsScreen(
    transactions: List<TransactionRecord>,
    categories: List<CategoryItem>,
    paymentMethods: List<String>,
    currencyCode: String,
    onAddTransaction: () -> Unit,
    onEditTransaction: (TransactionRecord) -> Unit,
    onPreviewReceipt: (TransactionRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSpendWiseColors.current
    val catMap = remember(categories) { categories.associateBy { it.id } }

    var searchQuery by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf<TransactionType?>(null) }
    var categoryFilterId by remember { mutableStateOf<String?>(null) }
    var paymentFilter by remember { mutableStateOf<String?>(null) }
    var receiptsOnly by remember { mutableStateOf(false) }
    var calendarMode by remember { mutableStateOf(false) }
    var selectedCalendarDayMillis by remember { mutableStateOf<Long?>(null) }

    val filtered = remember(
        transactions, searchQuery, typeFilter, categoryFilterId, paymentFilter, receiptsOnly, calendarMode, selectedCalendarDayMillis
    ) {
        transactions.filter { tx ->
            val matchesSearch = searchQuery.isBlank() ||
                tx.title.contains(searchQuery, ignoreCase = true) ||
                tx.categoryName.contains(searchQuery, ignoreCase = true) ||
                tx.paymentMethod.contains(searchQuery, ignoreCase = true) ||
                (tx.notes?.contains(searchQuery, ignoreCase = true) == true)
            val matchesType = typeFilter == null || tx.transactionType == typeFilter
            val matchesCat = categoryFilterId == null || tx.categoryId == categoryFilterId
            val matchesPm = paymentFilter == null || tx.paymentMethod == paymentFilter
            val matchesReceipt = !receiptsOnly || !tx.receiptLocalPath.isNullOrBlank()
            val matchesDay = if (calendarMode && selectedCalendarDayMillis != null) {
                tx.dateMillis in startOfDayMillis(selectedCalendarDayMillis!!)..endOfDayMillis(selectedCalendarDayMillis!!)
            } else true
            matchesSearch && matchesType && matchesCat && matchesPm && matchesReceipt && matchesDay
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Transactions",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${filtered.size} entries shown",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = { calendarMode = false; selectedCalendarDayMillis = null },
                        modifier = Modifier.testTag("list_view_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                            contentDescription = "List view",
                            tint = if (!calendarMode) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { calendarMode = true },
                        modifier = Modifier.testTag("calendar_view_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = "Calendar view",
                            tint = if (calendarMode) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search name, category, UPI, notes...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("transaction_search_input")
            )
        }

        // Primary Filters Row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = typeFilter == null,
                    onClick = { typeFilter = null },
                    label = { Text("All") }
                )
                FilterChip(
                    selected = typeFilter == TransactionType.EXPENSE,
                    onClick = { typeFilter = if (typeFilter == TransactionType.EXPENSE) null else TransactionType.EXPENSE },
                    label = { Text("Expenses") }
                )
                FilterChip(
                    selected = typeFilter == TransactionType.INCOME,
                    onClick = { typeFilter = if (typeFilter == TransactionType.INCOME) null else TransactionType.INCOME },
                    label = { Text("Income") }
                )
                FilterChip(
                    selected = receiptsOnly,
                    onClick = { receiptsOnly = !receiptsOnly },
                    leadingIcon = { Icon(Icons.Rounded.Receipt, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Receipts") }
                )
            }
        }

        // Category & Payment Method quick filter strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = categoryFilterId == cat.id,
                        onClick = { categoryFilterId = if (categoryFilterId == cat.id) null else cat.id },
                        label = { Text(cat.name) }
                    )
                }
                paymentMethods.forEach { pm ->
                    FilterChip(
                        selected = paymentFilter == pm,
                        onClick = { paymentFilter = if (paymentFilter == pm) null else pm },
                        label = { Text(pm) }
                    )
                }
            }
        }

        // Interactive Transaction Calendar
        if (calendarMode) {
            item {
                TransactionCalendarCard(
                    transactions = transactions,
                    selectedDayMillis = selectedCalendarDayMillis,
                    onSelectDay = { day ->
                        selectedCalendarDayMillis = if (selectedCalendarDayMillis == day) null else day
                    }
                )
            }
            if (selectedCalendarDayMillis != null) {
                item {
                    val dayTx = filtered
                    val dayExpense = dayTx.filter { it.transactionType == TransactionType.EXPENSE }.sumOf { it.amount }
                    val dayIncome = dayTx.filter { it.transactionType == TransactionType.INCOME }.sumOf { it.amount }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Entries on ${formatIndianDate(selectedCalendarDayMillis!!)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "+${formatCurrency(dayIncome, currencyCode, false)} / -${formatCurrency(dayExpense, currencyCode, false)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMono,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = if (receiptsOnly) Icons.Rounded.Receipt else Icons.Rounded.Search,
                    title = "No matching transactions",
                    subtitle = if (transactions.isEmpty()) {
                        "Tap + Add Entry to start recording your daily spending and income."
                    } else {
                        "Try clearing search or filter chips to view all entries."
                    },
                    actionLabel = if (transactions.isEmpty()) "Add Transaction" else null,
                    onAction = if (transactions.isEmpty()) onAddTransaction else null
                )
            }
        } else {
            items(filtered, key = { it.id }) { tx ->
                val cat = catMap[tx.categoryId]
                TransactionRowCard(
                    transaction = tx,
                    categoryColorHex = cat?.colorHex ?: 0xFF64748BL,
                    categoryIconKey = cat?.iconKey ?: "category",
                    currencyCode = currencyCode,
                    onClick = { onEditTransaction(tx) },
                    onReceiptClick = if (!tx.receiptLocalPath.isNullOrBlank()) {
                        { onPreviewReceipt(tx) }
                    } else null
                )
            }
        }
    }
}

@Composable
private fun TransactionCalendarCard(
    transactions: List<TransactionRecord>,
    selectedDayMillis: Long?,
    onSelectDay: (Long) -> Unit
) {
    val semantic = LocalSpendWiseColors.current
    val initialCal = remember { indianCalendar() }
    var monthOffset by remember { mutableIntStateOf(0) }

    val displayCal = remember(monthOffset) {
        (initialCal.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    val monthTitle = remember(displayCal) {
        formatMonthYear(displayCal.timeInMillis)
    }
    val daysInMonth = displayCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOfWeek = displayCal.get(Calendar.DAY_OF_WEEK) - 1 // 0=Sun

    val dayActivity = remember(transactions, displayCal) {
        val map = mutableMapOf<Int, Pair<Boolean, Boolean>>() // dayOfMonth -> (hasIncome, hasExpense)
        val targetMonth = displayCal.get(Calendar.MONTH)
        val targetYear = displayCal.get(Calendar.YEAR)
        val cal = indianCalendar()
        transactions.forEach { tx ->
            cal.timeInMillis = tx.dateMillis
            if (cal.get(Calendar.MONTH) == targetMonth && cal.get(Calendar.YEAR) == targetYear) {
                val d = cal.get(Calendar.DAY_OF_MONTH)
                val prev = map[d] ?: (false to false)
                map[d] = if (tx.transactionType == TransactionType.INCOME) {
                    true to prev.second
                } else {
                    prev.first to true
                }
            }
        }
        map
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, semantic.cardBorder, MaterialTheme.shapes.large)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { monthOffset -= 1 }) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
                }
                Text(
                    text = monthTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = { monthOffset += 1 }) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                    Text(
                        text = d,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val totalCells = firstDayOfWeek + daysInMonth
            val rows = (totalCells + 6) / 7
            for (r in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (c in 0..6) {
                        val cellIdx = r * 7 + c
                        val dayNum = cellIdx - firstDayOfWeek + 1
                        if (dayNum in 1..daysInMonth) {
                            val cellCal = (displayCal.clone() as Calendar).apply {
                                set(Calendar.DAY_OF_MONTH, dayNum)
                            }
                            val dayMillis = cellCal.timeInMillis
                            val isSelected = selectedDayMillis != null &&
                                startOfDayMillis(selectedDayMillis) == startOfDayMillis(dayMillis)
                            val (hasInc, hasExp) = dayActivity[dayNum] ?: (false to false)

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)
                                        else Color.Transparent
                                    )
                                    .border(
                                        width = if (isSelected) 1.5.dp else 0.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.secondary else Color.Transparent,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { onSelectDay(dayMillis) },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$dayNum",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                    if (hasInc || hasExp) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            if (hasInc) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(semantic.income)
                                                )
                                            }
                                            if (hasExp) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(semantic.expense)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
