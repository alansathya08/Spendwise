package com.example.core

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

val INDIAN_TIME_ZONE: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")
private val UTC_TIME_ZONE: TimeZone = TimeZone.getTimeZone("UTC")

fun indianCalendar(millis: Long = System.currentTimeMillis()): Calendar =
    Calendar.getInstance(INDIAN_TIME_ZONE).apply {
        timeInMillis = millis
    }

/**
 * Converts an instant in IST into midnight UTC of the same calendar date for Material 3 DatePicker.
 */
fun istMillisToUtcDatePickerMillis(millis: Long): Long {
    val istCal = indianCalendar(millis)
    return Calendar.getInstance(UTC_TIME_ZONE).apply {
        clear()
        set(
            istCal.get(Calendar.YEAR),
            istCal.get(Calendar.MONTH),
            istCal.get(Calendar.DAY_OF_MONTH),
            0, 0, 0
        )
    }.timeInMillis
}

/**
 * Converts a Material 3 DatePicker UTC midnight value into midnight IST of the same calendar date.
 */
fun utcDatePickerMillisToIstStartOfDay(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(UTC_TIME_ZONE).apply { timeInMillis = utcMillis }
    return Calendar.getInstance(INDIAN_TIME_ZONE).apply {
        clear()
        set(
            utcCal.get(Calendar.YEAR),
            utcCal.get(Calendar.MONTH),
            utcCal.get(Calendar.DAY_OF_MONTH),
            0, 0, 0
        )
    }.timeInMillis
}

enum class CurrencyOption(val code: String, val symbol: String, val label: String) {
    INR("INR", "₹", "Indian Rupee (₹)"),
    USD("USD", "$", "US Dollar ($)"),
    EUR("EUR", "€", "Euro (€)"),
    GBP("GBP", "£", "British Pound (£)"),
    JPY("JPY", "¥", "Japanese Yen (¥)");

    companion object {
        fun fromCode(code: String): CurrencyOption =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: INR
    }
}

fun formatCurrency(amount: Double, currencyCode: String = "INR", showDecimals: Boolean = true): String {
    val option = CurrencyOption.fromCode(currencyCode)
    val sign = if (amount < 0) "-" else ""
    val absAmount = abs(amount)

    if (option == CurrencyOption.INR) {
        val formatted = formatIndianNumber(absAmount, showDecimals)
        return "$sign${option.symbol}$formatted"
    }

    val locale = when (option) {
        CurrencyOption.USD -> Locale.US
        CurrencyOption.EUR -> Locale.GERMANY
        CurrencyOption.GBP -> Locale.UK
        CurrencyOption.JPY -> Locale.JAPAN
        CurrencyOption.INR -> Locale.forLanguageTag("en-IN")
    }
    val formatter = NumberFormat.getNumberInstance(locale).apply {
        val decimals = if (option == CurrencyOption.JPY || !showDecimals) 0 else 2
        minimumFractionDigits = decimals
        maximumFractionDigits = decimals
    }
    return "$sign${option.symbol}${formatter.format(absAmount)}"
}

fun formatEditableAmount(value: Double): String {
    if (!value.isFinite() || value == 0.0) return "0"
    return runCatching {
        value.toBigDecimal().stripTrailingZeros().toPlainString()
    }.getOrElse {
        String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
    }
}

fun formatCompactCurrency(amount: Double, currencyCode: String = "INR"): String {
    val symbol = CurrencyOption.fromCode(currencyCode).symbol
    val sign = if (amount < 0) "-" else ""
    val absAmount = abs(amount)
    return when {
        currencyCode == "INR" && absAmount >= 10_000_000 ->
            "$sign$symbol${String.format(Locale.US, "%.1fCr", absAmount / 10_000_000.0)}"
        currencyCode == "INR" && absAmount >= 100_000 ->
            "$sign$symbol${String.format(Locale.US, "%.1fL", absAmount / 100_000.0)}"
        absAmount >= 1_000_000 ->
            "$sign$symbol${String.format(Locale.US, "%.1fM", absAmount / 1_000_000.0)}"
        absAmount >= 1_000 ->
            "$sign$symbol${String.format(Locale.US, "%.1fK", absAmount / 1_000.0)}"
        else -> formatCurrency(amount, currencyCode, showDecimals = false)
    }
}

private fun formatIndianNumber(value: Double, showDecimals: Boolean): String {
    val rounded = if (showDecimals) {
        String.format(Locale.US, "%.2f", value)
    } else {
        String.format(Locale.US, "%.0f", value)
    }
    val parts = rounded.split(".")
    val integerPart = parts[0]
    val decimalPart = if (parts.size > 1 && showDecimals) ".${parts[1]}" else ""

    if (integerPart.length <= 3) return integerPart + decimalPart

    val lastThree = integerPart.takeLast(3)
    val remaining = integerPart.dropLast(3)
    val grouped = StringBuilder()
    var i = remaining.length
    while (i > 0) {
        val start = maxOf(0, i - 2)
        if (grouped.isNotEmpty()) grouped.insert(0, ",")
        grouped.insert(0, remaining.substring(start, i))
        i -= 2
    }
    return "$grouped,$lastThree$decimalPart"
}

// Indian Date Format DD/MM/YYYY in IST (+05:30)
fun formatIndianDate(millis: Long): String {
    val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH).apply {
        timeZone = INDIAN_TIME_ZONE
    }
    return sdf.format(Date(millis))
}

fun formatShortDate(millis: Long): String {
    val sdf = SimpleDateFormat("dd MMM", Locale.ENGLISH).apply {
        timeZone = INDIAN_TIME_ZONE
    }
    return sdf.format(Date(millis))
}

fun formatMonthYear(millis: Long): String {
    val sdf = SimpleDateFormat("MMMM yyyy", Locale.ENGLISH).apply {
        timeZone = INDIAN_TIME_ZONE
    }
    return sdf.format(Date(millis))
}

fun monthKeyFromMillis(millis: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM", Locale.ENGLISH).apply {
        timeZone = INDIAN_TIME_ZONE
    }
    return sdf.format(Date(millis))
}

fun startOfDayMillis(millis: Long = System.currentTimeMillis()): Long {
    val cal = indianCalendar(millis).apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

fun endOfDayMillis(millis: Long = System.currentTimeMillis()): Long {
    val cal = indianCalendar(millis).apply {
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }
    return cal.timeInMillis
}

fun startOfWeekMillis(millis: Long = System.currentTimeMillis()): Long {
    val cal = indianCalendar(millis).apply {
        firstDayOfWeek = Calendar.MONDAY
        set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

fun startOfMonthMillis(millis: Long = System.currentTimeMillis()): Long {
    val cal = indianCalendar(millis).apply {
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

fun endOfMonthMillis(millis: Long = System.currentTimeMillis()): Long {
    val cal = indianCalendar(startOfMonthMillis(millis)).apply {
        add(Calendar.MONTH, 1)
    }
    return cal.timeInMillis - 1L
}

fun startOfPreviousMonthMillis(millis: Long = System.currentTimeMillis()): Long {
    val cal = indianCalendar(startOfMonthMillis(millis)).apply {
        add(Calendar.MONTH, -1)
    }
    return cal.timeInMillis
}

fun endOfPreviousMonthMillis(millis: Long = System.currentTimeMillis()): Long {
    return startOfMonthMillis(millis) - 1L
}

fun startOfYearMillis(millis: Long = System.currentTimeMillis()): Long {
    val cal = indianCalendar(millis).apply {
        set(Calendar.DAY_OF_YEAR, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

fun advanceRecurringMillis(currentMillis: Long, frequency: String): Long {
    val cal = indianCalendar(currentMillis)
    when (frequency) {
        "DAILY" -> cal.add(Calendar.DAY_OF_YEAR, 1)
        "WEEKLY" -> cal.add(Calendar.WEEK_OF_YEAR, 1)
        "MONTHLY" -> cal.add(Calendar.MONTH, 1)
        "YEARLY" -> cal.add(Calendar.YEAR, 1)
        else -> cal.add(Calendar.MONTH, 1)
    }
    return cal.timeInMillis
}
