package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.CategoryPresets
import com.example.core.formatCurrency
import com.example.core.formatEditableAmount
import com.example.core.formatIndianDate
import com.example.core.istMillisToUtcDatePickerMillis
import com.example.core.utcDatePickerMillisToIstStartOfDay
import com.example.data.ExportHelper
import com.example.model.CategoryItem
import com.example.model.TransactionRecord
import com.example.model.TransactionType
import com.example.ui.theme.IndigoHeroEnd
import com.example.ui.theme.IndigoHeroStart
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalSpendWiseColors
import com.example.viewmodel.ReceiptScanUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TransactionRowCard(
    transaction: TransactionRecord,
    categoryColorHex: Long,
    categoryIconKey: String,
    currencyCode: String,
    onClick: () -> Unit,
    onReceiptClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSpendWiseColors.current
    val isIncome = transaction.transactionType == TransactionType.INCOME
    val amountColor = if (isIncome) semantic.income else semantic.expense
    val sign = if (isIncome) "+" else "-"
    val tint = Color(categoryColorHex)

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, semantic.cardBorder, MaterialTheme.shapes.medium)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = CategoryPresets.iconForKey(categoryIconKey),
                    contentDescription = transaction.categoryName,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = transaction.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = transaction.categoryName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text("•", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = transaction.paymentMethod,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            if (!transaction.receiptLocalPath.isNullOrBlank() && onReceiptClick != null) {
                IconButton(onClick = onReceiptClick) {
                    Icon(
                        imageVector = Icons.Rounded.Receipt,
                        contentDescription = "View receipt",
                        tint = semantic.aiAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$sign${formatCurrency(transaction.amount, currencyCode)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                    color = amountColor
                )
                Text(
                    text = formatIndianDate(transaction.dateMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTransactionSheet(
    existing: TransactionRecord?,
    categories: List<CategoryItem>,
    paymentMethods: List<String>,
    receiptScanState: ReceiptScanUiState,
    onScanReceipt: (Bitmap, List<String>, List<String>) -> Unit,
    onResetScan: () -> Unit,
    onSave: (
        existingId: String?,
        title: String,
        amount: Double,
        type: TransactionType,
        category: CategoryItem,
        dateMillis: Long,
        paymentMethod: String,
        notes: String?,
        receiptLocalPath: String?
    ) -> Unit,
    onDelete: ((String) -> Unit)?,
    onDismiss: () -> Unit,
    isSaving: Boolean = false
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val semantic = LocalSpendWiseColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var type by remember(existing) {
        mutableStateOf(existing?.transactionType ?: TransactionType.EXPENSE)
    }
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var amountText by remember(existing) {
        mutableStateOf(if (existing != null) formatEditableAmount(existing.amount) else "")
    }
    val filteredCategories = remember(categories, type) {
        categories.filter { it.transactionType == type }.ifEmpty { categories }
    }
    var selectedCategory by remember(existing, filteredCategories) {
        mutableStateOf(
            filteredCategories.firstOrNull { it.id == existing?.categoryId }
                ?: filteredCategories.firstOrNull()
        )
    }
    var dateMillis by remember(existing) { mutableLongStateOf(existing?.dateMillis ?: System.currentTimeMillis()) }
    var paymentMethod by remember(existing, paymentMethods) {
        mutableStateOf(existing?.paymentMethod ?: paymentMethods.firstOrNull() ?: "UPI")
    }
    var notes by remember(existing) { mutableStateOf(existing?.notes ?: "") }
    var receiptPath by remember(existing) { mutableStateOf(existing?.receiptLocalPath) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val receiptBitmap by produceState<Bitmap?>(initialValue = null, context, receiptPath) {
        value = withContext(Dispatchers.IO) {
            ExportHelper.loadReceiptBitmap(context, receiptPath)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    ExportHelper.saveReceiptToInternalStorage(context, uri)
                }
                if (savedPath != null) {
                    val previous = receiptPath
                    receiptPath = savedPath
                    if (previous != null && previous != existing?.receiptLocalPath) {
                        withContext(Dispatchers.IO) { ExportHelper.deleteReceiptIfOwned(context, previous) }
                    }
                } else {
                    validationError = "Could not load selected receipt image."
                }
            }
        }
    }

    LaunchedEffect(receiptScanState) {
        if (receiptScanState is ReceiptScanUiState.Result) {
            type = TransactionType.EXPENSE
            if (receiptScanState.title.isNotBlank()) title = receiptScanState.title.take(100)
            if (receiptScanState.amount > 0.0 && receiptScanState.amount.isFinite()) {
                amountText = formatEditableAmount(receiptScanState.amount)
            }
            val expenseCats = categories.filter { it.transactionType == TransactionType.EXPENSE }.ifEmpty { categories }
            val matchedCat = expenseCats.firstOrNull {
                it.name.equals(receiptScanState.categoryName, ignoreCase = true)
            }
            if (matchedCat != null) selectedCategory = matchedCat
            val matchedPm = paymentMethods.firstOrNull {
                it.equals(receiptScanState.paymentMethod, ignoreCase = true)
            }
            if (matchedPm != null) paymentMethod = matchedPm
            if (receiptScanState.notes.isNotBlank()) notes = receiptScanState.notes.take(500)
            onResetScan()
        }
    }

    val headerLabel = when {
        existing != null -> "Edit ${type.label}"
        type == TransactionType.INCOME -> "Add Income"
        else -> "Add Expense"
    }
    val ctaLabel = when {
        existing != null -> "Update Transaction"
        type == TransactionType.INCOME -> "Add Income"
        else -> "Add Expense"
    }

    ModalBottomSheet(
        onDismissRequest = {
            onResetScan()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = headerLabel,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                if (existing != null && onDelete != null) {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete transaction",
                            tint = semantic.expense
                        )
                    }
                }
            }

            // Segmented Expense / Income Pill Toggle
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TransactionType.entries.forEach { option ->
                        val selected = type == option
                        val selectedColor = if (option == TransactionType.INCOME) semantic.income else MaterialTheme.colorScheme.primary
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = if (selected) selectedColor else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .clickable {
                                    type = option
                                    val firstMatch = categories.firstOrNull { it.transactionType == option }
                                    if (firstMatch != null) selectedCategory = firstMatch
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Soft lavender-tinted Add Receipt (Optional) banner matching mockup
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val bitmapToScan = receiptBitmap
                    if (bitmapToScan == null) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = "Add receipt",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = if (receiptPath != null) "Receipt attached (loading preview...)" else "Add Receipt",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "(Optional) — Tap to attach & AI auto-fill",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Receipt Attached",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                ) { Text("Replace") }
                                IconButton(onClick = { receiptPath = null }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove receipt", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        Image(
                            bitmap = bitmapToScan.asImageBitmap(),
                            contentDescription = "Attached receipt preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(116.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        OutlinedButton(
                            onClick = {
                                onScanReceipt(
                                    bitmapToScan,
                                    categories.filter { it.transactionType == TransactionType.EXPENSE }.map { it.name },
                                    paymentMethods
                                )
                            },
                            enabled = receiptScanState !is ReceiptScanUiState.Scanning,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (receiptScanState is ReceiptScanUiState.Scanning) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Scanning receipt with AI...")
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Auto-fill from Receipt (AI)")
                            }
                        }
                    }

                    if (receiptScanState is ReceiptScanUiState.Error) {
                        Text(
                            text = receiptScanState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.expense
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(100); validationError = null },
                label = { Text("Title") },
                placeholder = { Text("e.g., Coffee, Swiggy Lunch, Salary") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_title_input")
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                        amountText = input
                        validationError = null
                    }
                },
                label = { Text("Amount") },
                placeholder = { Text("0.00") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_amount_input")
            )

            // Date field (DD/MM/YYYY)
            OutlinedButton(
                onClick = { showDatePicker = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Date: ${formatIndianDate(dateMillis)}")
            }

            // Category chips
            Text("Category", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filteredCategories.forEach { cat ->
                    val isSelected = selectedCategory?.id == cat.id
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCategory = cat },
                        leadingIcon = {
                            Icon(
                                imageVector = CategoryPresets.iconForKey(cat.iconKey),
                                contentDescription = null,
                                tint = Color(cat.colorHex),
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(cat.name) }
                    )
                }
            }

            // Payment Method chips
            Text("Payment Method", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                paymentMethods.forEach { pm ->
                    FilterChip(
                        selected = paymentMethod == pm,
                        onClick = { paymentMethod = pm },
                        label = { Text(pm) }
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(500) },
                label = { Text("Notes (optional)") },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.expense
                )
            }

            // Full-width royal indigo-violet gradient CTA button
            val buttonEnabled = !isSaving
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (buttonEnabled) Brush.horizontalGradient(listOf(IndigoHeroStart, IndigoHeroEnd))
                        else Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.surfaceVariant,
                                MaterialTheme.colorScheme.surfaceVariant
                            )
                        )
                    )
                    .clickable(enabled = buttonEnabled) {
                        val cleanTitle = title.trim()
                        val parsedAmount = amountText.toDoubleOrNull()
                        val cat = selectedCategory
                        when {
                            cleanTitle.isEmpty() -> validationError = "Please enter a transaction name."
                            parsedAmount == null || !parsedAmount.isFinite() || parsedAmount <= 0.0 ->
                                validationError = "Please enter an amount greater than 0."
                            parsedAmount > 100_000_000.0 ->
                                validationError = "Amount cannot exceed 100,000,000."
                            cat == null -> validationError = "Please select a category."
                            else -> onSave(
                                existing?.id,
                                cleanTitle,
                                parsedAmount,
                                type,
                                cat,
                                dateMillis,
                                paymentMethod,
                                notes.trim().takeIf { it.isNotEmpty() },
                                receiptPath
                            )
                        }
                    }
                    .testTag("save_transaction_button"),
                contentAlignment = Alignment.Center
            ) {
                if (isSaving) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text("Saving...", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    Text(
                        text = ctaLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = istMillisToUtcDatePickerMillis(dateMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let {
                            dateMillis = utcDatePickerMillisToIstStartOfDay(it)
                        }
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDeleteConfirm && existing != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete transaction?") },
            text = { Text("Remove \"${existing.title}\" from your records? This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existing.id)
                        onDismiss()
                    }
                ) {
                    Text("Delete", color = semantic.expense)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun ReceiptPreviewDialog(
    receiptPath: String,
    title: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, context, receiptPath) {
        value = withContext(Dispatchers.IO) {
            ExportHelper.loadReceiptBitmap(context, receiptPath)
        }
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close preview")
                    }
                }
                val loadedBitmap = bitmap
                if (loadedBitmap != null) {
                    Image(
                        bitmap = loadedBitmap.asImageBitmap(),
                        contentDescription = "Receipt image for $title",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(360.dp)
                            .clip(MaterialTheme.shapes.medium)
                    )
                } else {
                    Text(
                        text = "Receipt file not available on this device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSpendWiseColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, semantic.cardBorder, MaterialTheme.shapes.large)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun ErrorStateCard(
    message: String,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSpendWiseColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = semantic.expenseContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = "Error",
                tint = semantic.expense
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = semantic.expense
            )
        }
    }
}
