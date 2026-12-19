package com.example.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import com.example.core.formatCurrency
import com.example.core.formatIndianDate
import com.example.model.BudgetItem
import com.example.model.CategoryItem
import com.example.model.RecurringTransaction
import com.example.model.SavingsGoal
import com.example.model.TransactionRecord
import com.example.model.UserProfile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object ExportHelper {
    private const val TAG = "ExportHelper"

    private fun canonicalReceiptsDir(context: Context): File =
        File(context.filesDir, "receipts").apply { mkdirs() }.canonicalFile

    private fun resolveOwnedReceiptFile(context: Context, path: String?): File? {
        if (path.isNullOrBlank()) return null
        return try {
            val baseDir = canonicalReceiptsDir(context)
            val candidate = File(path).canonicalFile
            val basePrefix = baseDir.path + File.separator
            if (candidate.path.startsWith(basePrefix) && candidate.isFile) candidate else null
        } catch (e: Exception) {
            Log.w(TAG, "Invalid receipt path rejected", e)
            null
        }
    }

    private fun computeInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        while ((width / inSampleSize) > maxDim * 2 || (height / inSampleSize) > maxDim * 2) {
            inSampleSize *= 2
        }
        return inSampleSize.coerceAtLeast(1)
    }

    fun saveReceiptToInternalStorage(context: Context, sourceUri: Uri): String? {
        return try {
            val receiptsDir = canonicalReceiptsDir(context)
            val maxDim = 1280

            // Pass 1: decode bounds only to prevent OOM on large camera photos
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(sourceUri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            } ?: return null

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            // Pass 2: decode downsampled bitmap
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
            }
            val original = context.contentResolver.openInputStream(sourceUri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            val ratio = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
            val scaled = if (ratio < 1f) {
                Bitmap.createScaledBitmap(
                    original,
                    (original.width * ratio).toInt().coerceAtLeast(1),
                    (original.height * ratio).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                original
            }

            val file = File(receiptsDir, "receipt_${UUID.randomUUID()}.jpg")
            FileOutputStream(file).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            if (scaled !== original) scaled.recycle()
            original.recycle()
            file.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save receipt image", e)
            null
        }
    }

    fun loadReceiptBitmap(context: Context, path: String?): Bitmap? {
        val file = resolveOwnedReceiptFile(context, path) ?: return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val opts = BitmapFactory.Options().apply {
                inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, 1280)
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load receipt bitmap", e)
            null
        }
    }

    fun deleteReceiptIfOwned(context: Context, path: String?) {
        resolveOwnedReceiptFile(context, path)?.let { file ->
            runCatching { file.delete() }
        }
    }

    fun exportTransactionsCsv(
        context: Context,
        transactions: List<TransactionRecord>,
        currencyCode: String
    ): Uri? {
        return try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportDir, "spendwise_report_${System.currentTimeMillis()}.csv")
            val sb = StringBuilder()
            sb.appendLine("Date,Title,Type,Category,Payment Method,Amount ($currencyCode),Notes")
            transactions.forEach { tx ->
                val date = formatIndianDate(tx.dateMillis)
                val title = csvEscape(tx.title)
                val cat = csvEscape(tx.categoryName)
                val pm = csvEscape(tx.paymentMethod)
                val notes = csvEscape(tx.notes.orEmpty())
                sb.appendLine("$date,$title,${tx.type},$cat,$pm,${tx.amount},$notes")
            }
            file.writeText(sb.toString())
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } catch (e: Exception) {
            Log.e(TAG, "CSV export failed", e)
            null
        }
    }

    fun exportReportPdf(
        context: Context,
        periodLabel: String,
        transactions: List<TransactionRecord>,
        totalIncome: Double,
        totalExpense: Double,
        currencyCode: String,
        categoryBreakdown: List<Pair<String, Double>>
    ): Uri? {
        return try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportDir, "spendwise_report_${System.currentTimeMillis()}.pdf")
            val pdf = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            var page = pdf.startPage(pageInfo)
            var canvas: Canvas = page.canvas

            val titlePaint = Paint().apply {
                color = Color.rgb(15, 41, 66)
                textSize = 20f
                isFakeBoldText = true
            }
            val headerPaint = Paint().apply {
                color = Color.rgb(5, 150, 105)
                textSize = 13f
                isFakeBoldText = true
            }
            val bodyPaint = Paint().apply {
                color = Color.rgb(30, 41, 59)
                textSize = 11f
            }
            val mutedPaint = Paint().apply {
                color = Color.rgb(100, 116, 139)
                textSize = 10f
            }

            var y = 48f
            canvas.drawText("SpendWise Financial Report — $periodLabel", 40f, y, titlePaint)
            y += 22f
            canvas.drawText("Generated on ${formatIndianDate(System.currentTimeMillis())}", 40f, y, mutedPaint)
            y += 28f

            val netSavings = totalIncome - totalExpense
            canvas.drawText("Summary", 40f, y, headerPaint)
            y += 18f
            canvas.drawText("Total Income: ${formatCurrency(totalIncome, currencyCode)}", 40f, y, bodyPaint)
            y += 16f
            canvas.drawText("Total Expenses: ${formatCurrency(totalExpense, currencyCode)}", 40f, y, bodyPaint)
            y += 16f
            canvas.drawText("Net Savings: ${formatCurrency(netSavings, currencyCode)}", 40f, y, bodyPaint)
            y += 26f

            if (categoryBreakdown.isNotEmpty()) {
                canvas.drawText("Top Expense Categories", 40f, y, headerPaint)
                y += 18f
                categoryBreakdown.take(8).forEach { (cat, amt) ->
                    val pct = if (totalExpense > 0) (amt / totalExpense * 100) else 0.0
                    canvas.drawText(
                        "• $cat: ${formatCurrency(amt, currencyCode)} (${String.format("%.1f", pct)}%)",
                        48f,
                        y,
                        bodyPaint
                    )
                    y += 15f
                }
                y += 14f
            }

            canvas.drawText("Transactions (${transactions.size})", 40f, y, headerPaint)
            y += 18f

            val maxPdfRows = 300
            transactions.take(maxPdfRows).forEach { tx ->
                if (y > 790f) {
                    pdf.finishPage(page)
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pdf.pages.size + 1).create())
                    canvas = page.canvas
                    y = 48f
                }
                val sign = if (tx.type == "INCOME") "+" else "-"
                val line = "${formatIndianDate(tx.dateMillis)}  ${tx.title.take(28)}  [${tx.categoryName}]  $sign${formatCurrency(tx.amount, currencyCode)}"
                canvas.drawText(line, 40f, y, bodyPaint)
                y += 15f
            }
            if (transactions.size > maxPdfRows) {
                if (y > 790f) {
                    pdf.finishPage(page)
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pdf.pages.size + 1).create())
                    canvas = page.canvas
                    y = 48f
                }
                canvas.drawText(
                    "... and ${transactions.size - maxPdfRows} more transactions. Export CSV for the full list.",
                    40f,
                    y,
                    mutedPaint
                )
            }

            pdf.finishPage(page)
            FileOutputStream(file).use { out -> pdf.writeTo(out) }
            pdf.close()

            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } catch (e: Exception) {
            Log.e(TAG, "PDF export failed", e)
            null
        }
    }

    fun exportBackupJson(
        context: Context,
        profile: UserProfile?,
        transactions: List<TransactionRecord>,
        categories: List<CategoryItem>,
        budgets: List<BudgetItem>,
        goals: List<SavingsGoal>,
        recurring: List<RecurringTransaction>
    ): Uri? {
        return try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportDir, "spendwise_backup_${System.currentTimeMillis()}.json")

            val root = JSONObject().apply {
                put("exportedAt", formatIndianDate(System.currentTimeMillis()))
                put("currencyCode", profile?.currencyCode ?: "INR")
                put("monthlyBudgetLimit", profile?.monthlyBudgetLimit ?: 50000.0)
                put("transactions", JSONArray().apply {
                    transactions.forEach { tx ->
                        put(JSONObject().apply {
                            put("title", tx.title)
                            put("amount", tx.amount)
                            put("type", tx.type)
                            put("category", tx.categoryName)
                            put("date", formatIndianDate(tx.dateMillis))
                            put("paymentMethod", tx.paymentMethod)
                            put("notes", tx.notes.orEmpty())
                        })
                    }
                })
                put("categories", JSONArray().apply {
                    categories.forEach { c ->
                        put(JSONObject().apply {
                            put("name", c.name)
                            put("type", c.type)
                            put("custom", c.custom)
                        })
                    }
                })
                put("budgets", JSONArray().apply {
                    budgets.forEach { b ->
                        put(JSONObject().apply {
                            put("category", b.categoryName)
                            put("monthlyLimit", b.monthlyLimit)
                            put("monthKey", b.monthKey)
                        })
                    }
                })
                put("savingsGoals", JSONArray().apply {
                    goals.forEach { g ->
                        put(JSONObject().apply {
                            put("title", g.title)
                            put("targetAmount", g.targetAmount)
                            put("savedAmount", g.savedAmount)
                            put("targetDate", formatIndianDate(g.targetDateMillis))
                        })
                    }
                })
                put("recurringTransactions", JSONArray().apply {
                    recurring.forEach { r ->
                        put(JSONObject().apply {
                            put("title", r.title)
                            put("amount", r.amount)
                            put("frequency", r.frequency)
                            put("subscription", r.subscription)
                        })
                    }
                })
            }
            file.writeText(root.toString(2))
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } catch (e: Exception) {
            Log.e(TAG, "Backup JSON export failed", e)
            null
        }
    }

    fun launchShareIntent(context: Context, uri: Uri, mimeType: String, subject: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, subject).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(chooser)
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "No app available to share export", e)
        }
    }

    internal fun csvEscape(value: String): String {
        val sanitized = if (value.isNotEmpty() && value[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
            "'$value"
        } else {
            value
        }
        val escaped = sanitized.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
