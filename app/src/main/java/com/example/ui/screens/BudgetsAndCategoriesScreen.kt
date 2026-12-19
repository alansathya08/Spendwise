package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.CategoryPresets
import com.example.core.formatCurrency
import com.example.core.formatEditableAmount
import com.example.model.BudgetItem
import com.example.model.CategoryItem
import com.example.model.TransactionType
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.ChartPalette
import com.example.ui.theme.IndigoHeroEnd
import com.example.ui.theme.IndigoHeroMid
import com.example.ui.theme.IndigoHeroStart
import com.example.ui.theme.IndigoLight
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalSpendWiseColors
import com.example.ui.theme.Mint400
import com.example.ui.theme.Mint500
import com.example.viewmodel.BudgetStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetsScreen(
    overallLimit: Double,
    currentMonthSpent: Double,
    budgetStatuses: List<BudgetStatus>,
    expenseCategories: List<CategoryItem>,
    currencyCode: String,
    onUpdateOverallLimit: (Double) -> Unit,
    onSaveCategoryBudget: (existingId: String?, category: CategoryItem, limit: Double, onDone: () -> Unit) -> Unit,
    onDeleteBudget: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val semantic = LocalSpendWiseColors.current
    var showOverallDialog by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<BudgetItem?>(null) }
    var showAddBudgetDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Budgets", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingBudget = null; showAddBudgetDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.testTag("add_budget_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add category budget")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Vibrant Royal Indigo-Violet Monthly Budget Hero Card matching mockup
            item {
                val ratio = if (overallLimit > 0.0) (currentMonthSpent / overallLimit).toFloat() else 0f
                val pct = (ratio * 100f).toInt()
                val progressBarBrush = when {
                    ratio >= 0.95f -> Brush.horizontalGradient(listOf(Color(0xFFFF6B81), semantic.expense))
                    ratio >= 0.80f -> Brush.horizontalGradient(listOf(Mint400, Color(0xFFFBBF24)))
                    else -> Brush.horizontalGradient(listOf(Mint500, IndigoLight))
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(IndigoHeroStart, IndigoHeroMid, IndigoHeroEnd)
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Monthly Budget",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White.copy(alpha = 0.84f)
                                )
                                Text(
                                    text = formatCurrency(overallLimit, currencyCode),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = "${formatCurrency(currentMonthSpent, currencyCode)} spent • Alerts at 80/90/100%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                            IconButton(
                                onClick = { showOverallDialog = true },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.16f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit monthly budget",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.22f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(ratio.coerceIn(0f, 1f))
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(progressBarBrush)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "$pct% used",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                val remaining = (overallLimit - currentMonthSpent)
                                Text(
                                    text = if (remaining >= 0) "${formatCurrency(remaining, currencyCode)} left"
                                    else "Over by ${formatCurrency(-remaining, currencyCode)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMono,
                                    color = Color.White.copy(alpha = 0.86f)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Categories",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (budgetStatuses.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.PieChart,
                        title = "No category budgets yet",
                        subtitle = "Set monthly limits on Food & Dining, Shopping, or Travel to get automatic 80/90/100% warnings.",
                        actionLabel = "Set Category Budget",
                        onAction = { editingBudget = null; showAddBudgetDialog = true }
                    )
                }
            } else {
                items(budgetStatuses, key = { it.budget.id }) { status ->
                    val pct = (status.ratio * 100f).toInt()
                    val color = when {
                        status.ratio >= 0.9f -> semantic.expense
                        status.ratio >= 0.8f -> semantic.warning
                        else -> Color(status.colorHex)
                    }
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, semantic.cardBorder, MaterialTheme.shapes.large)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(status.colorHex).copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = CategoryPresets.iconForKey(status.iconKey),
                                            contentDescription = null,
                                            tint = Color(status.colorHex),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column {
                                        Text(status.budget.categoryName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = if (status.remaining >= 0) "${formatCurrency(status.remaining, currencyCode)} left"
                                            else "Over by ${formatCurrency(-status.remaining, currencyCode)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (status.remaining >= 0) MaterialTheme.colorScheme.onSurfaceVariant else semantic.expense
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { editingBudget = status.budget; showAddBudgetDialog = true }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit budget", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onDeleteBudget(status.budget.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete budget", tint = semantic.expense, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            LinearProgressIndicator(
                                progress = { status.ratio.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(9.dp)
                                    .clip(CircleShape),
                                color = color,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeCap = StrokeCap.Round
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${formatCurrency(status.spent, currencyCode)} / ${formatCurrency(status.budget.monthlyLimit, currencyCode)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = JetBrainsMono
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (pct >= 80) {
                                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
                                    }
                                    Text(
                                        text = "$pct%",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = color
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showOverallDialog) {
        var text by remember { mutableStateOf(formatEditableAmount(overallLimit)) }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showOverallDialog = false },
            title = { Text("Overall Monthly Budget") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) text = it; err = null },
                        label = { Text("Monthly Limit") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    if (err != null) Text(err!!, color = semantic.expense, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val v = text.toDoubleOrNull()
                    if (v == null || !v.isFinite() || v <= 0.0) err = "Enter a positive amount"
                    else if (v > 100_000_000.0) err = "Limit cannot exceed 100,000,000"
                    else {
                        onUpdateOverallLimit(v)
                        showOverallDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showOverallDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddBudgetDialog) {
        var selectedCat by remember(editingBudget, expenseCategories) {
            mutableStateOf(
                expenseCategories.firstOrNull { it.id == editingBudget?.categoryId }
                    ?: expenseCategories.firstOrNull()
            )
        }
        var limitText by remember(editingBudget) {
            mutableStateOf(editingBudget?.monthlyLimit?.let { formatEditableAmount(it) } ?: "")
        }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddBudgetDialog = false },
            title = { Text(if (editingBudget == null) "Set Category Budget" else "Edit Category Budget") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (editingBudget == null) {
                        Text("Category", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            expenseCategories.forEach { cat ->
                                FilterChip(
                                    selected = selectedCat?.id == cat.id,
                                    onClick = { selectedCat = cat },
                                    label = { Text(cat.name) }
                                )
                            }
                        }
                    } else {
                        Text("Category: ${editingBudget!!.categoryName}", style = MaterialTheme.typography.titleSmall)
                    }
                    OutlinedTextField(
                        value = limitText,
                        onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) limitText = it; err = null },
                        label = { Text("Monthly Limit") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err != null) Text(err!!, color = semantic.expense, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val v = limitText.toDoubleOrNull()
                    val cat = selectedCat
                    if (cat == null) err = "Select a category"
                    else if (v == null || !v.isFinite() || v <= 0.0) err = "Enter a positive budget limit"
                    else if (v > 100_000_000.0) err = "Limit cannot exceed 100,000,000"
                    else onSaveCategoryBudget(editingBudget?.id, cat, v) { showAddBudgetDialog = false }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddBudgetDialog = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    categories: List<CategoryItem>,
    onSaveCategory: (id: String?, name: String, type: TransactionType, iconKey: String, colorHex: Long, onDone: () -> Unit) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val semantic = LocalSpendWiseColors.current
    var selectedType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var editingCat by remember { mutableStateOf<CategoryItem?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    val shown = remember(categories, selectedType) {
        categories.filter { it.transactionType == selectedType }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Categories", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingCat = null; showDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add custom category")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    TransactionType.entries.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text("${t.label} Categories") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (shown.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Category,
                        title = "No categories",
                        subtitle = "Tap + to add a custom category."
                    )
                }
            } else {
                items(shown, key = { it.id }) { cat ->
                    val tint = Color(cat.colorHex)
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, semantic.cardBorder, MaterialTheme.shapes.medium)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(tint.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = CategoryPresets.iconForKey(cat.iconKey),
                                        contentDescription = cat.name,
                                        tint = tint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(cat.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = if (cat.custom) "Custom" else "Default",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row {
                                IconButton(onClick = { editingCat = cat; showDialog = true }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit category", modifier = Modifier.size(18.dp))
                                }
                                if (cat.custom) {
                                    IconButton(onClick = { onDeleteCategory(cat.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete category", tint = semantic.expense, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var name by remember(editingCat) { mutableStateOf(editingCat?.name ?: "") }
        var type by remember(editingCat) { mutableStateOf(editingCat?.transactionType ?: selectedType) }
        var iconKey by remember(editingCat) { mutableStateOf(editingCat?.iconKey ?: "category") }
        var colorHex by remember(editingCat) { mutableLongStateOf(editingCat?.colorHex ?: ChartPalette.first().toArgb().toLong() and 0xFFFFFFFFL) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editingCat == null) "New Category" else "Edit Category") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(50); err = null },
                        label = { Text("Category Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TransactionType.entries.forEach { t ->
                            FilterChip(
                                selected = type == t,
                                onClick = { type = t },
                                label = { Text(t.label) }
                            )
                        }
                    }
                    Text("Icon", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CategoryPresets.selectableIcons.forEach { (key, label) ->
                            FilterChip(
                                selected = iconKey == key,
                                onClick = { iconKey = key },
                                leadingIcon = {
                                    Icon(CategoryPresets.iconForKey(key), contentDescription = label, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                    Text("Color", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ChartPalette.forEach { swatch ->
                            val hex = swatch.toArgb().toLong() and 0xFFFFFFFFL
                            val isSelected = colorHex == hex
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(if (isSelected) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    .clickable { colorHex = hex }
                            )
                        }
                    }
                    if (err != null) Text(err!!, color = semantic.expense, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val clean = name.trim()
                    if (clean.isEmpty()) err = "Enter a category name"
                    else onSaveCategory(editingCat?.id, clean, type, iconKey, colorHex) { showDialog = false }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }
}
