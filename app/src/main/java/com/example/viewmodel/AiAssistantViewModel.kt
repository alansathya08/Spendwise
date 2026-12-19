package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.formatCurrency
import com.example.core.formatIndianDate
import com.example.core.startOfMonthMillis
import com.example.core.startOfPreviousMonthMillis
import com.example.model.TransactionType
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String
)

data class StructuredFinancialInsight(
    val healthScore: Int,
    val headline: String,
    val topObservation: String,
    val unnecessarySpendingAlert: String,
    val recommendations: List<String>
)

sealed interface InsightUiState {
    data object Idle : InsightUiState
    data object Loading : InsightUiState
    data class Success(val insight: StructuredFinancialInsight) : InsightUiState
    data class Error(val message: String) : InsightUiState
}

sealed interface ReceiptScanUiState {
    data object Idle : ReceiptScanUiState
    data object Scanning : ReceiptScanUiState
    data class Result(
        val title: String,
        val amount: Double,
        val categoryName: String,
        val paymentMethod: String,
        val notes: String
    ) : ReceiptScanUiState
    data class Error(val message: String) : ReceiptScanUiState
}

class AiAssistantViewModel : ViewModel() {

    private companion object {
        const val TAG = "AiAssistantVM"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L
        val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_PHRASES = listOf(
            "unavailable", "overloaded", "high demand",
            "resource exhausted", "resource_exhausted", "quota",
            "rate limit", "too many requests", "deadline exceeded"
        )
    }

    private val chatSystemInstruction = content {
        text(
            "You are SpendWise AI Coach, an accurate personal financial assistant. " +
                "You MUST ground every number, category total, comparison, and recommendation strictly in the user's real financial snapshot provided in the prompt. " +
                "Never invent or fabricate transaction amounts or percentages. If the user has no transactions yet, state that clearly and offer practical setup advice. " +
                "Keep responses clear, structured, actionable, and concise."
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = chatSystemInstruction
        )

    private val primaryChatModel by lazy {
        createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val insightSchema = Schema.obj(
        properties = mapOf(
            "healthScore" to Schema.integer(description = "Financial health score from 0 to 100 based on savings rate and budget adherence"),
            "headline" to Schema.string(description = "Concise one-line financial status headline"),
            "topObservation" to Schema.string(description = "Key insight comparing current spending, categories, and previous month"),
            "unnecessarySpendingAlert" to Schema.string(description = "Specific non-essential or high-spend area to optimize"),
            "recommendations" to Schema.array(
                items = Schema.string(),
                description = "3 concrete saving or budgeting actions tailored to the user's real data"
            )
        )
    )

    private fun createInsightModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = insightSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryInsightModel by lazy {
        createInsightModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackInsightModel by lazy {
        createInsightModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val receiptSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Merchant or purchase name"),
            "amount" to Schema.double(description = "Total amount paid on the receipt"),
            "categoryName" to Schema.string(description = "Best matching expense category name from the provided list"),
            "paymentMethod" to Schema.string(description = "Best matching payment method from the provided list"),
            "notes" to Schema.string(description = "Brief summary of line items or bill details")
        )
    )

    private fun createReceiptModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = receiptSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryReceiptModel by lazy {
        createReceiptModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackReceiptModel by lazy {
        createReceiptModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _streamingText = MutableStateFlow<String?>(null)
    val streamingText: StateFlow<String?> = _streamingText.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _insightState = MutableStateFlow<InsightUiState>(InsightUiState.Idle)
    val insightState: StateFlow<InsightUiState> = _insightState.asStateFlow()

    private val _receiptScanState = MutableStateFlow<ReceiptScanUiState>(ReceiptScanUiState.Idle)
    val receiptScanState: StateFlow<ReceiptScanUiState> = _receiptScanState.asStateFlow()

    private val history = mutableListOf<Content>()

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun sendUserMessage(question: String, dashboard: DashboardSummary?) {
        val cleanQuestion = question.trim()
        if (cleanQuestion.isEmpty() || _isChatLoading.value) return

        val contextBlock = buildFinancialContext(dashboard)
        val userEntry = ChatMessage(id = "u_${UUID.randomUUID()}", isUser = true, text = cleanQuestion)
        _messages.value = _messages.value + userEntry
        _chatError.value = null
        _isChatLoading.value = true
        _streamingText.value = ""

        val augmentedPrompt = """
            |[USER FINANCIAL SNAPSHOT]
            |$contextBlock
            |
            |[USER QUESTION]
            |$cleanQuestion
        """.trimMargin()

        viewModelScope.launch {
            try {
                val replyText = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
                    val chat = model.startChat(history = history.toList())
                    val buffer = StringBuilder()
                    chat.sendMessageStream(augmentedPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _streamingText.value = buffer.toString()
                        }
                    }
                    buffer.toString()
                }
                if (replyText.isNotBlank()) {
                    history.add(content("user") { text(cleanQuestion) })
                    history.add(content("model") { text(replyText) })
                    _messages.value = _messages.value + ChatMessage(
                        id = "ai_${UUID.randomUUID()}",
                        isUser = false,
                        text = replyText
                    )
                } else {
                    _chatError.value = "AI Coach returned an empty response. Please try again."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _chatError.value = "Request timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat failed", e)
                _chatError.value = e.localizedMessage ?: "Unable to reach AI Coach."
            } finally {
                _streamingText.value = null
                _isChatLoading.value = false
            }
        }
    }

    fun generateStructuredInsights(dashboard: DashboardSummary) {
        if (_insightState.value is InsightUiState.Loading) return
        _insightState.value = InsightUiState.Loading

        val prompt = """
            |Analyze the user's real financial snapshot below and return a structured financial health assessment.
            |Base every observation strictly on these figures:
            |${buildFinancialContext(dashboard)}
        """.trimMargin()

        viewModelScope.launch {
            try {
                val jsonString = runWithFallback(primaryInsightModel, fallbackInsightModel) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        buffer.append(chunk.text.orEmpty())
                    }
                    buffer.toString()
                }
                if (jsonString.isBlank()) {
                    _insightState.value = InsightUiState.Error("Model returned empty insights.")
                    return@launch
                }
                val json = JSONObject(jsonString)
                val recsArray = json.optJSONArray("recommendations")
                val recs = if (recsArray != null) {
                    (0 until recsArray.length()).mapNotNull { idx ->
                        recsArray.optString(idx, "").trim().takeIf { it.isNotEmpty() }
                    }
                } else emptyList()

                _insightState.value = InsightUiState.Success(
                    StructuredFinancialInsight(
                        healthScore = json.optInt("healthScore", 70).coerceIn(0, 100),
                        headline = json.optString("headline", "Monthly Financial Snapshot"),
                        topObservation = json.optString("topObservation", ""),
                        unnecessarySpendingAlert = json.optString("unnecessarySpendingAlert", ""),
                        recommendations = recs
                    )
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Structured insights timed out", e)
                _insightState.value = InsightUiState.Error("Insight analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Structured insights failed", e)
                _insightState.value = InsightUiState.Error(e.localizedMessage ?: "Failed to analyze finances.")
            }
        }
    }

    fun scanReceipt(
        bitmap: Bitmap,
        categoryNames: List<String>,
        paymentMethods: List<String>
    ) {
        if (_receiptScanState.value is ReceiptScanUiState.Scanning) return
        _receiptScanState.value = ReceiptScanUiState.Scanning
        val prompt = content {
            image(bitmap)
            text(
                "Extract transaction details from this receipt image. " +
                    "Choose categoryName from: ${categoryNames.joinToString(", ")}. " +
                    "Choose paymentMethod from: ${paymentMethods.joinToString(", ")}. " +
                    "Return merchant/title, numeric total amount, categoryName, paymentMethod, and brief notes."
            )
        }

        viewModelScope.launch {
            try {
                val jsonString = runWithFallback(primaryReceiptModel, fallbackReceiptModel) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        buffer.append(chunk.text.orEmpty())
                    }
                    buffer.toString()
                }
                if (jsonString.isBlank()) {
                    _receiptScanState.value = ReceiptScanUiState.Error("Could not read receipt details.")
                    return@launch
                }
                val json = JSONObject(jsonString)
                val parsedAmount = json.optDouble("amount", 0.0)
                    .let { if (it.isFinite() && it > 0.0 && it <= 100_000_000.0) it else 0.0 }
                _receiptScanState.value = ReceiptScanUiState.Result(
                    title = json.optString("title", "Receipt Expense").take(100),
                    amount = parsedAmount,
                    categoryName = json.optString("categoryName", categoryNames.firstOrNull() ?: "Others"),
                    paymentMethod = json.optString("paymentMethod", paymentMethods.firstOrNull() ?: "UPI"),
                    notes = json.optString("notes", "").take(500)
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Receipt scan timed out", e)
                _receiptScanState.value = ReceiptScanUiState.Error("Receipt scan timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Receipt scan failed", e)
                _receiptScanState.value = ReceiptScanUiState.Error(e.localizedMessage ?: "Receipt scan failed.")
            }
        }
    }

    fun resetReceiptScanState() {
        _receiptScanState.value = ReceiptScanUiState.Idle
    }

    fun clearChat() {
        history.clear()
        _messages.value = emptyList()
        _chatError.value = null
    }

    private fun buildFinancialContext(dashboard: DashboardSummary?): String {
        if (dashboard == null) return "No financial data loaded yet."
        val c = dashboard.currencyCode
        val allTx = dashboard.recentTransactionsForAi
        val prevMonthExp = dashboard.previousMonthExpense

        val catLines = if (dashboard.categoryBreakdown.isEmpty()) {
            "None recorded in current filter"
        } else {
            dashboard.categoryBreakdown.joinToString("\n") {
                "- ${it.categoryName}: ${formatCurrency(it.amount, c)} (${String.format("%.1f", it.percentage)}%)"
            }
        }

        val budgetLines = if (dashboard.budgetStatuses.isEmpty()) {
            "No category budgets set"
        } else {
            dashboard.budgetStatuses.joinToString("\n") {
                "- ${it.budget.categoryName}: spent ${formatCurrency(it.spent, c)} / ${formatCurrency(it.budget.monthlyLimit, c)} (${(it.ratio * 100).toInt()}%)"
            }
        }

        val goalLines = if (dashboard.goals.isEmpty()) {
            "No active savings goals"
        } else {
            dashboard.goals.joinToString("\n") {
                "- ${it.title}: ${formatCurrency(it.savedAmount, c)} / ${formatCurrency(it.targetAmount, c)} (Target ${formatIndianDate(it.targetDateMillis)})"
            }
        }

        val recurringLines = if (dashboard.recurring.isEmpty()) {
            "None"
        } else {
            dashboard.recurring.filter { it.active }.joinToString("\n") {
                "- ${it.title}: ${formatCurrency(it.amount, c)} (${it.frequency}, ${if (it.subscription) "Subscription" else "Recurring"})"
            }
        }

        val recentLines = if (allTx.isEmpty()) {
            "No transactions yet"
        } else {
            allTx.take(15).joinToString("\n") {
                "- ${formatIndianDate(it.dateMillis)} | ${it.title} | ${it.type} | ${it.categoryName} | ${formatCurrency(it.amount, c)} | ${it.paymentMethod}"
            }
        }

        return """
            |Timezone: IST (Asia/Kolkata, UTC+05:30)
            |Today (IST): ${formatIndianDate(System.currentTimeMillis())}
            |Currency: $c
            |Total Net Balance: ${formatCurrency(dashboard.totalBalance, c)}
            |Current Month Income: ${formatCurrency(dashboard.currentMonthIncome, c)}
            |Current Month Expenses: ${formatCurrency(dashboard.currentMonthExpense, c)}
            |Previous Month Expenses (in view): ${formatCurrency(prevMonthExp, c)}
            |Overall Monthly Budget Limit: ${formatCurrency(dashboard.overallMonthlyBudget, c)} (${(dashboard.budgetUtilizationRatio * 100).toInt()}% used)
            |Period Income: ${formatCurrency(dashboard.periodIncome, c)}
            |Period Expenses: ${formatCurrency(dashboard.periodExpense, c)}
            |Period Savings Rate: ${String.format("%.1f", dashboard.savingsRatePercent)}%
            |
            |Category Expense Breakdown:
            |$catLines
            |
            |Category Budgets:
            |$budgetLines
            |
            |Savings Goals:
            |$goalLines
            |
            |Active Recurring & Subscriptions:
            |$recurringLines
            |
            |Recent Transactions:
            |$recentLines
        """.trimMargin()
    }
}
