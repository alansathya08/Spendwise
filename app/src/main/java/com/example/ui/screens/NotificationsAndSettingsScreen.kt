package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.CurrencyOption
import com.example.core.formatIndianDate
import com.example.data.ExportHelper
import com.example.model.AppNotification
import com.example.model.BudgetItem
import com.example.model.CategoryItem
import com.example.model.NotificationKind
import com.example.model.RecurringTransaction
import com.example.model.SavingsGoal
import com.example.model.ThemeMode
import com.example.model.TransactionRecord
import com.example.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.LocalSpendWiseColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: (List<String>) -> Unit,
    onDelete: (String) -> Unit,
    onGenerateMonthlySummary: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val semantic = LocalSpendWiseColors.current
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {}

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Notifications", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    val unreadIds = notifications.filter { !it.read }.map { it.id }
                    if (unreadIds.isNotEmpty()) {
                        IconButton(onClick = { onMarkAllRead(unreadIds) }) {
                            Icon(Icons.Rounded.DoneAll, contentDescription = "Mark all as read")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onGenerateMonthlySummary,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Summarize, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Monthly Summary")
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        OutlinedButton(
                            onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Enable Push")
                        }
                    }
                }
            }

            if (notifications.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Notifications,
                        title = "All caught up",
                        subtitle = "Budget warnings (80/90/100%), unusual spending spikes, and savings milestones will appear here."
                    )
                }
            } else {
                items(notifications, key = { it.id }) { item ->
                    val kind = NotificationKind.safeValueOf(item.kind)
                    val accent = when (kind) {
                        NotificationKind.BUDGET_WARNING -> semantic.warning
                        NotificationKind.UNUSUAL_SPENDING -> semantic.expense
                        NotificationKind.GOAL_MILESTONE -> semantic.income
                        NotificationKind.MONTHLY_SUMMARY -> semantic.aiAccent
                        NotificationKind.RECURRING_DUE -> semantic.warning
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (item.read) MaterialTheme.colorScheme.surface else accent.copy(alpha = 0.08f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, if (item.read) semantic.cardBorder else accent.copy(alpha = 0.35f), MaterialTheme.shapes.medium)
                            .clickable { if (!item.read) onMarkRead(item.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .padding(top = 4.dp)
                                    .clip(CircleShape)
                                    .background(if (item.read) MaterialTheme.colorScheme.outline else accent)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(item.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                item.createdAt?.toDate()?.time?.let { millis ->
                                    Text(formatIndianDate(millis), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            IconButton(onClick = { onDelete(item.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete alert", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    profile: UserProfile?,
    themeMode: ThemeMode,
    transactions: List<TransactionRecord>,
    categories: List<CategoryItem>,
    budgets: List<BudgetItem>,
    goals: List<SavingsGoal>,
    recurring: List<RecurringTransaction>,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectCurrency: (String) -> Unit,
    onUpdatePaymentMethods: (List<String>) -> Unit,
    onSignOut: () -> Unit,
    onNotify: (String, Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val semantic = LocalSpendWiseColors.current
    val currency = profile?.currencyCode ?: "INR"
    val methods = profile?.paymentMethods ?: listOf("UPI", "Credit Card", "Debit Card", "Cash", "Net Banking")
    var newMethodText by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profile & Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Profile Card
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (!profile?.photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = profile?.photoUrl,
                                contentDescription = "Profile photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = (profile?.displayName?.firstOrNull() ?: 'S').uppercase(),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile?.displayName ?: "SpendWise User",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = profile?.email ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "DD/MM/YYYY • IST (+05:30) • Google Sign-In",
                                style = MaterialTheme.typography.labelSmall,
                                color = semantic.income
                            )
                        }
                    }
                }
            }

            // Theme Mode
            item {
                DashboardSectionCard(title = "Appearance") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onSelectTheme(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Currency Selector (INR Default)
            item {
                DashboardSectionCard(title = "Primary Currency") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CurrencyOption.entries.forEach { opt ->
                            FilterChip(
                                selected = currency == opt.code,
                                onClick = { onSelectCurrency(opt.code) },
                                label = { Text(opt.label) }
                            )
                        }
                    }
                }
            }

            // Payment Method Management
            item {
                DashboardSectionCard(title = "Payment Methods") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        methods.forEach { pm ->
                            InputChip(
                                selected = true,
                                onClick = {},
                                label = { Text(pm) },
                                trailingIcon = if (methods.size > 1) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove $pm",
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(16.dp)
                                                .clickable { onUpdatePaymentMethods(methods - pm) }
                                        )
                                    }
                                } else null
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newMethodText,
                            onValueChange = { newMethodText = it.take(40) },
                            label = { Text("Add method (e.g. Wallet)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val clean = newMethodText.trim()
                                if (clean.isNotEmpty() && !methods.contains(clean)) {
                                    onUpdatePaymentMethods(methods + clean)
                                    newMethodText = ""
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add payment method")
                        }
                    }
                }
            }

            // Data Backup & Export
            item {
                DashboardSectionCard(title = "Data Backup & Export") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val uri = ExportHelper.exportTransactionsCsv(context, transactions, currency)
                                if (uri != null) {
                                    ExportHelper.launchShareIntent(context, uri, "text/csv", "SpendWise Transactions CSV")
                                } else {
                                    onNotify("CSV export failed", true)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("CSV Export")
                        }
                        OutlinedButton(
                            onClick = {
                                val uri = ExportHelper.exportBackupJson(
                                    context, profile, transactions, categories, budgets, goals, recurring
                                )
                                if (uri != null) {
                                    ExportHelper.launchShareIntent(context, uri, "application/json", "SpendWise Full Backup")
                                } else {
                                    onNotify("Backup failed", true)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("JSON Backup")
                        }
                    }
                }
            }

            // Sign Out
            item {
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = semantic.expenseContainer,
                        contentColor = semantic.expense
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }
    }
}
