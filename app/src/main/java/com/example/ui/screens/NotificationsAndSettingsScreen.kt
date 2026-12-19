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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
                title = { Text("Notifications", fontWeight = FontWeight.ExtraBold) },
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
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Summarize, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Monthly Summary")
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        OutlinedButton(
                            onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            shape = RoundedCornerShape(12.dp),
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
                                    .padding(top = 4.dp)
                                    .size(10.dp)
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
    onOpenBudgets: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenRecurring: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAiCoach: () -> Unit,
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
    val photoUrl = profile?.photoUrl

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profile & Settings", fontWeight = FontWeight.ExtraBold) },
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Centered Circular Avatar Profile Header matching mockup
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = photoUrl,
                            contentDescription = "Profile photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(86.dp)
                                .clip(CircleShape)
                                .border(3.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(86.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .border(3.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = (profile?.displayName?.firstOrNull() ?: 'S').uppercase(),
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = profile?.displayName ?: "SpendWise User",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (!profile?.email.isNullOrBlank()) {
                        Text(
                            text = profile?.email ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = semantic.incomeContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = semantic.income,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "IST (+05:30) • Google Sign-In",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = semantic.income
                            )
                        }
                    }
                }
            }

            // Management Navigation Group (all real routes!)
            item {
                Text(
                    text = "Manage",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, semantic.cardBorder, MaterialTheme.shapes.large)
                ) {
                    Column {
                        SettingsNavRow(
                            icon = Icons.Rounded.AutoAwesome,
                            iconTint = MaterialTheme.colorScheme.primary,
                            title = "AI Financial Coach",
                            subtitle = "Insights & Q&A from your real transactions",
                            onClick = onOpenAiCoach
                        )
                        HorizontalDivider(color = semantic.cardBorder, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsNavRow(
                            icon = Icons.Rounded.PieChart,
                            iconTint = semantic.income,
                            title = "Budgets & Alerts",
                            subtitle = "Monthly & category limits (80/90/100%)",
                            onClick = onOpenBudgets
                        )
                        HorizontalDivider(color = semantic.cardBorder, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsNavRow(
                            icon = Icons.Rounded.Autorenew,
                            iconTint = Color(0xFFF59E0B),
                            title = "Recurring & Subscriptions",
                            subtitle = "Rent, salary, SIPs & streaming bills",
                            onClick = onOpenRecurring
                        )
                        HorizontalDivider(color = semantic.cardBorder, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsNavRow(
                            icon = Icons.Rounded.Category,
                            iconTint = Color(0xFF2196F3),
                            title = "Categories",
                            subtitle = "Customize income & expense tags",
                            onClick = onOpenCategories
                        )
                        HorizontalDivider(color = semantic.cardBorder, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsNavRow(
                            icon = Icons.Rounded.Notifications,
                            iconTint = semantic.expense,
                            title = "Notifications",
                            subtitle = "Budget warnings & spending milestones",
                            onClick = onOpenNotifications
                        )
                    }
                }
            }

            // App Preferences
            item {
                Text(
                    text = "App Preferences",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, semantic.cardBorder, MaterialTheme.shapes.large)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Segmented Light / Dark / Auto toggle matching mockup
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Theme Mode", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ThemeMode.entries.forEach { mode ->
                                        val selected = themeMode == mode
                                        Surface(
                                            shape = RoundedCornerShape(9.dp),
                                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                                .clickable { onSelectTheme(mode) }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = mode.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Currency Selector
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Currency", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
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

                        // Payment Methods
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Payment Methods", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = newMethodText,
                                    onValueChange = { newMethodText = it.take(40) },
                                    label = { Text("Add method (e.g. Wallet)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        val clean = newMethodText.trim()
                                        if (clean.isNotEmpty() && !methods.contains(clean)) {
                                            onUpdatePaymentMethods(methods + clean)
                                            newMethodText = ""
                                        }
                                    },
                                    modifier = Modifier.height(52.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Add payment method")
                                }
                            }
                        }
                    }
                }
            }

            // Data & Security
            item {
                Text(
                    text = "Data & Security",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, semantic.cardBorder, MaterialTheme.shapes.large)
                ) {
                    Column {
                        SettingsNavRow(
                            icon = Icons.Rounded.Download,
                            iconTint = MaterialTheme.colorScheme.primary,
                            title = "Export CSV",
                            subtitle = "Download spreadsheet of all transactions",
                            onClick = {
                                val uri = ExportHelper.exportTransactionsCsv(context, transactions, currency)
                                if (uri != null) {
                                    ExportHelper.launchShareIntent(context, uri, "text/csv", "SpendWise Transactions CSV")
                                } else {
                                    onNotify("CSV export failed", true)
                                }
                            }
                        )
                        HorizontalDivider(color = semantic.cardBorder, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsNavRow(
                            icon = Icons.Rounded.Backup,
                            iconTint = semantic.income,
                            title = "Export JSON Backup",
                            subtitle = "Full backup of categories, budgets, goals & bills",
                            onClick = {
                                val uri = ExportHelper.exportBackupJson(
                                    context, profile, transactions, categories, budgets, goals, recurring
                                )
                                if (uri != null) {
                                    ExportHelper.launchShareIntent(context, uri, "application/json", "SpendWise Full Backup")
                                } else {
                                    onNotify("Backup failed", true)
                                }
                            }
                        )
                    }
                }
            }

            // Coral-tinted Log Out button matching mockup
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = semantic.expenseContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onSignOut)
                        .testTag("sign_out_button")
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            tint = semantic.expense,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Log Out",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = semantic.expense
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconTint.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
