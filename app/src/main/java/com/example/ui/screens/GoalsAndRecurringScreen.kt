package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.CategoryPresets
import com.example.core.endOfDayMillis
import com.example.core.formatCurrency
import com.example.core.formatEditableAmount
import com.example.core.formatIndianDate
import com.example.core.istMillisToUtcDatePickerMillis
import com.example.core.startOfDayMillis
import com.example.core.utcDatePickerMillisToIstStartOfDay
import com.example.model.CategoryItem
import com.example.model.RecurringFrequency
import com.example.model.RecurringTransaction
import com.example.model.SavingsGoal
import com.example.model.TransactionType
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.ChartPalette
import com.example.ui.theme.IndigoHeroEnd
import com.example.ui.theme.IndigoHeroStart
import com.example.ui.theme.IndigoLight
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalSpendWiseColors
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    goals: List<SavingsGoal>,
    currencyCode: String,
    onSaveGoal: (id: String?, title: String, target: Double, saved: Double, dateMillis: Long, iconKey: String, colorHex: Long, onDone: () -> Unit) -> Unit,
    onContribute: (SavingsGoal, Double, onDone: () -> Unit) -> Unit,
    onDeleteGoal: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSpendWiseColors.current
    var editingGoal by remember { mutableStateOf<SavingsGoal?>(null) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var contributingGoal by remember { mutableStateOf<SavingsGoal?>(null) }

    val featuredGoal = remember(goals) { goals.firstOrNull { !it.completed } ?: goals.firstOrNull() }
    val remainingGoals = remember(goals, featuredGoal) {
        if (featuredGoal != null) goals.filter { it.id != featuredGoal.id } else emptyList()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header with circular + badge
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Savings Goals",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${goals.count { it.completed }} of ${goals.size} completed",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable { editingGoal = null; showGoalDialog = true }
                        .testTag("new_goal_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "New savings goal",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // Featured Gradient Hero Goal Card matching mockup
        if (featuredGoal != null) {
            item {
                val animProgress by animateFloatAsState(
                    targetValue = featuredGoal.progressFraction,
                    animationSpec = tween(550),
                    label = "featured_goal_${featuredGoal.id}"
                )
                val todayStart = startOfDayMillis(System.currentTimeMillis())
                val targetStart = startOfDayMillis(featuredGoal.targetDateMillis)
                val daysLeft = TimeUnit.MILLISECONDS.toDays(targetStart - todayStart)
                val pct = (featuredGoal.progressFraction * 100).toInt()

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(IndigoLight, IndigoHeroStart, IndigoHeroEnd)
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.20f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = CategoryPresets.iconForKey(featuredGoal.iconKey),
                                    contentDescription = featuredGoal.title,
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = featuredGoal.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (featuredGoal.completed) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Completed",
                                            tint = Color(0xFF6EE7B7),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${formatCurrency(featuredGoal.savedAmount, currencyCode)} / ${formatCurrency(featuredGoal.targetAmount, currencyCode)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontFamily = JetBrainsMono,
                                    color = Color.White.copy(alpha = 0.90f)
                                )
                                Text(
                                    text = "Target: ${formatIndianDate(featuredGoal.targetDateMillis)}" +
                                        if (!featuredGoal.completed && daysLeft >= 0) " • $daysLeft days left" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                            IconButton(
                                onClick = { editingGoal = featuredGoal; showGoalDialog = true },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.14f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit goal",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.25f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(animProgress.coerceIn(0f, 1f))
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!featuredGoal.completed) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White.copy(alpha = 0.20f),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { contributingGoal = featuredGoal }
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Contribute",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { onDeleteGoal(featuredGoal.id) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.14f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete goal",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (goals.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Savings,
                    title = "No savings goals yet",
                    subtitle = "Set targets for an Emergency Fund, Laptop, Travel, or Education and track contributions.",
                    actionLabel = "Create First Goal",
                    onAction = { editingGoal = null; showGoalDialog = true }
                )
            }
        } else if (remainingGoals.isNotEmpty()) {
            item {
                Text(
                    text = "My Goals",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(remainingGoals, key = { it.id }) { goal ->
                val tint = Color(goal.colorHex)
                val animProgress by animateFloatAsState(
                    targetValue = goal.progressFraction,
                    animationSpec = tween(550),
                    label = "goal_${goal.id}"
                )
                val todayStart = startOfDayMillis(System.currentTimeMillis())
                val targetStart = startOfDayMillis(goal.targetDateMillis)
                val daysLeft = TimeUnit.MILLISECONDS.toDays(targetStart - todayStart)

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
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(tint.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = CategoryPresets.iconForKey(goal.iconKey),
                                        contentDescription = goal.title,
                                        tint = tint,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(goal.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        if (goal.completed) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Completed", tint = semantic.income, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Text(
                                        text = "Target: ${formatIndianDate(goal.targetDateMillis)}" +
                                            if (!goal.completed && daysLeft >= 0) " ($daysLeft days left)" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row {
                                IconButton(onClick = { editingGoal = goal; showGoalDialog = true }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit goal", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteGoal(goal.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete goal", tint = semantic.expense, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        LinearProgressIndicator(
                            progress = { animProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(CircleShape),
                            color = if (goal.completed) semantic.income else tint,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${formatCurrency(goal.savedAmount, currencyCode)} / ${formatCurrency(goal.targetAmount, currencyCode)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = JetBrainsMono
                            )
                            Text(
                                text = "${(goal.progressFraction * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                color = tint
                            )
                        }

                        if (!goal.completed) {
                            OutlinedButton(
                                onClick = { contributingGoal = goal },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Contribution")
                            }
                        }
                    }
                }
            }
        }

        // Full-width vibrant royal indigo-violet "Add New Goal" CTA button
        if (goals.isNotEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.horizontalGradient(listOf(IndigoHeroStart, IndigoHeroEnd)))
                        .clickable { editingGoal = null; showGoalDialog = true },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Add New Goal",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }

    if (showGoalDialog) {
        var title by remember(editingGoal) { mutableStateOf(editingGoal?.title ?: "") }
        var targetText by remember(editingGoal) {
            mutableStateOf(editingGoal?.targetAmount?.let { formatEditableAmount(it) } ?: "")
        }
        var savedText by remember(editingGoal) {
            mutableStateOf(editingGoal?.savedAmount?.let { formatEditableAmount(it) } ?: "0")
        }
        var targetDate by remember(editingGoal) {
            mutableLongStateOf(editingGoal?.targetDateMillis ?: (System.currentTimeMillis() + TimeUnit.DAYS.toMillis(90)))
        }
        var iconKey by remember(editingGoal) { mutableStateOf(editingGoal?.iconKey ?: "savings") }
        var colorHex by remember(editingGoal) { mutableLongStateOf(editingGoal?.colorHex ?: ChartPalette.first().toArgb().toLong() and 0xFFFFFFFFL) }
        var showDatePicker by remember { mutableStateOf(false) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            title = { Text(if (editingGoal == null) "New Savings Goal" else "Edit Goal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(80); err = null },
                        label = { Text("Goal Name") },
                        placeholder = { Text("e.g., Emergency Fund, Laptop") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) targetText = it; err = null },
                        label = { Text("Target Amount") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = savedText,
                        onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) savedText = it; err = null },
                        label = { Text("Initial / Current Saved") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Target Date: ${formatIndianDate(targetDate)}")
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("savings" to "Savings", "laptop" to "Tech", "shield" to "Emergency", "flight" to "Travel", "school" to "Education").forEach { (k, l) ->
                            FilterChip(
                                selected = iconKey == k,
                                onClick = { iconKey = k },
                                label = { Text(l) }
                            )
                        }
                    }
                    if (err != null) Text(err!!, color = semantic.expense, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val t = title.trim()
                    val target = targetText.toDoubleOrNull()
                    val saved = savedText.toDoubleOrNull() ?: 0.0
                    when {
                        t.isEmpty() -> err = "Enter a goal name"
                        target == null || !target.isFinite() || target <= 0.0 -> err = "Target must be > 0"
                        target > 1_000_000_000.0 -> err = "Target cannot exceed 1,000,000,000"
                        !saved.isFinite() || saved < 0.0 -> err = "Saved cannot be negative"
                        saved > 1_000_000_000.0 -> err = "Saved cannot exceed 1,000,000,000"
                        else -> onSaveGoal(editingGoal?.id, t, target, saved, targetDate, iconKey, colorHex) {
                            showGoalDialog = false
                        }
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showGoalDialog = false }) { Text("Cancel") } }
        )

        if (showDatePicker) {
            val state = rememberDatePickerState(
                initialSelectedDateMillis = istMillisToUtcDatePickerMillis(targetDate)
            )
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        state.selectedDateMillis?.let {
                            targetDate = utcDatePickerMillisToIstStartOfDay(it)
                        }
                        showDatePicker = false
                    }) {
                        Text("OK")
                    }
                },
                dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
            ) { DatePicker(state = state) }
        }
    }

    if (contributingGoal != null) {
        val goal = contributingGoal!!
        var amountText by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { contributingGoal = null },
            title = { Text("Contribute to ${goal.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Remaining: ${formatCurrency((goal.targetAmount - goal.savedAmount).coerceAtLeast(0.0), currencyCode)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) amountText = it; err = null },
                        label = { Text("Contribution Amount") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err != null) Text(err!!, color = semantic.expense, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val v = amountText.toDoubleOrNull()
                    if (v == null || !v.isFinite() || v <= 0.0) err = "Enter a positive amount"
                    else if (v > 1_000_000_000.0) err = "Amount cannot exceed 1,000,000,000"
                    else onContribute(goal, v) { contributingGoal = null }
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { contributingGoal = null }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringScreen(
    recurringItems: List<RecurringTransaction>,
    categories: List<CategoryItem>,
    paymentMethods: List<String>,
    currencyCode: String,
    onSaveRecurring: (
        id: String?, title: String, amount: Double, type: TransactionType,
        category: CategoryItem, paymentMethod: String, frequency: String,
        nextDueMillis: Long, subscription: Boolean, active: Boolean, notes: String?, onDone: () -> Unit
    ) -> Unit,
    onLogNow: (RecurringTransaction) -> Unit,
    onDeleteRecurring: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val semantic = LocalSpendWiseColors.current
    var subsOnly by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<RecurringTransaction?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    val shown = remember(recurringItems, subsOnly) {
        recurringItems.filter { !subsOnly || it.subscription }
    }
    val monthlyCommitment = remember(recurringItems) {
        recurringItems.filter { it.active && it.type == TransactionType.EXPENSE.value }.sumOf { item ->
            when (item.frequency) {
                "DAILY" -> item.amount * 30.0
                "WEEKLY" -> item.amount * 4.33
                "MONTHLY" -> item.amount
                "YEARLY" -> item.amount / 12.0
                else -> item.amount
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Recurring & Subscriptions", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add recurring transaction")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, semantic.cardBorder, MaterialTheme.shapes.large)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Est. Monthly Recurring Outflow", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = formatCurrency(monthlyCommitment, currencyCode),
                                style = MaterialTheme.typography.headlineSmall,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                color = semantic.expense
                            )
                        }
                        FilterChip(
                            selected = subsOnly,
                            onClick = { subsOnly = !subsOnly },
                            leadingIcon = { Icon(Icons.Rounded.Subscriptions, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Subscriptions") }
                        )
                    }
                }
            }

            if (shown.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Autorenew,
                        title = "No recurring schedules",
                        subtitle = "Track rent, salary, SIPs, or streaming subscriptions like Netflix and log them in one tap.",
                        actionLabel = "Add Schedule",
                        onAction = { editing = null; showDialog = true }
                    )
                }
            } else {
                items(shown, key = { it.id }) { item ->
                    val isDue = item.active && item.nextDueMillis <= endOfDayMillis(System.currentTimeMillis())
                    val isIncome = item.type == TransactionType.INCOME.value
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, if (isDue) semantic.warning else semantic.cardBorder, MaterialTheme.shapes.large)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        if (item.subscription) {
                                            Surface(shape = RoundedCornerShape(6.dp), color = semantic.aiAccentContainer) {
                                                Text(
                                                    text = "SUB",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = semantic.aiAccent,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "${item.frequency} • ${item.categoryName} • Next: ${formatIndianDate(item.nextDueMillis)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${if (isIncome) "+" else "-"}${formatCurrency(item.amount, currencyCode)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isIncome) semantic.income else semantic.expense
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(onClick = { onLogNow(item) }) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isDue) "Log Due Now" else "Log Early")
                                }
                                Row {
                                    IconButton(onClick = { editing = item; showDialog = true }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit recurring", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onDeleteRecurring(item.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete recurring", tint = semantic.expense, modifier = Modifier.size(18.dp))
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
        var title by remember(editing) { mutableStateOf(editing?.title ?: "") }
        var amountText by remember(editing) {
            mutableStateOf(editing?.amount?.let { formatEditableAmount(it) } ?: "")
        }
        var type by remember(editing) {
            mutableStateOf(TransactionType.safeValueOf(editing?.type))
        }
        val filteredCats = remember(categories, type) {
            categories.filter { it.transactionType == type }.ifEmpty { categories }
        }
        var selectedCat by remember(editing, filteredCats) {
            mutableStateOf(filteredCats.firstOrNull { it.id == editing?.categoryId } ?: filteredCats.firstOrNull())
        }
        var pm by remember(editing, paymentMethods) {
            mutableStateOf(editing?.paymentMethod ?: paymentMethods.firstOrNull() ?: "UPI")
        }
        var freq by remember(editing) {
            mutableStateOf(RecurringFrequency.safeValueOf(editing?.frequency))
        }
        var nextDue by remember(editing) { mutableLongStateOf(editing?.nextDueMillis ?: System.currentTimeMillis()) }
        var isSub by remember(editing) { mutableStateOf(editing?.subscription ?: false) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editing == null) "New Recurring Schedule" else "Edit Schedule") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(100); err = null },
                        label = { Text("Title (e.g. Netflix, Rent, Salary)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) amountText = it; err = null },
                        label = { Text("Amount") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TransactionType.entries.forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RecurringFrequency.entries.forEach { f ->
                            FilterChip(selected = freq == f, onClick = { freq = f }, label = { Text(f.label) })
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filteredCats.forEach { cat ->
                            FilterChip(selected = selectedCat?.id == cat.id, onClick = { selectedCat = cat }, label = { Text(cat.name) })
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Mark as Subscription", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = isSub, onCheckedChange = { isSub = it })
                    }
                    if (err != null) Text(err!!, color = semantic.expense, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val t = title.trim()
                    val v = amountText.toDoubleOrNull()
                    val c = selectedCat
                    when {
                        t.isEmpty() -> err = "Title is required"
                        v == null || !v.isFinite() || v <= 0.0 -> err = "Amount must be > 0"
                        v > 100_000_000.0 -> err = "Amount cannot exceed 100,000,000"
                        c == null -> err = "Select a category"
                        else -> onSaveRecurring(
                            editing?.id, t, v, type, c, pm, freq.value, nextDue, isSub, true, null
                        ) { showDialog = false }
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }
}
