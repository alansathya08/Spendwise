package com.example

import com.example.core.endOfMonthMillis
import com.example.core.formatCurrency
import com.example.core.formatEditableAmount
import com.example.core.indianCalendar
import com.example.core.monthKeyFromMillis
import com.example.core.startOfDayMillis
import com.example.core.startOfMonthMillis
import com.example.data.ExportHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.concurrent.TimeUnit

class SpendWiseLogicTest {

    @Test
    fun endOfMonthMillis_excludesFirstMillisecondOfNextMonth_inIst() {
        val dec15 = indianCalendar(0L).apply {
            set(2026, Calendar.DECEMBER, 15, 14, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val monthStart = startOfMonthMillis(dec15)
        val monthEnd = endOfMonthMillis(dec15)
        val jan1Ist = indianCalendar(0L).apply {
            set(2027, Calendar.JANUARY, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        assertEquals("2026-12", monthKeyFromMillis(monthStart))
        assertEquals("2026-12", monthKeyFromMillis(monthEnd))
        assertTrue(dec15 in monthStart..monthEnd)
        assertFalse(jan1Ist in monthStart..monthEnd)
        assertEquals(jan1Ist - 1L, monthEnd)
    }

    @Test
    fun formatEditableAmount_handlesSpecialValuesSafely() {
        assertEquals("0", formatEditableAmount(0.0))
        assertEquals("0", formatEditableAmount(Double.NaN))
        assertEquals("0", formatEditableAmount(Double.POSITIVE_INFINITY))
        assertEquals("0", formatEditableAmount(Double.NEGATIVE_INFINITY))
        assertEquals("1250", formatEditableAmount(1250.0))
        assertEquals("99.5", formatEditableAmount(99.50))
    }

    @Test
    fun csvEscape_neutralizesFormulaInjectionAndQuotes() {
        assertEquals("\"'=SUM(A1:A2)\"", ExportHelper.csvEscape("=SUM(A1:A2)"))
        assertEquals("\"'+1+2\"", ExportHelper.csvEscape("+1+2"))
        assertEquals("\"'-100\"", ExportHelper.csvEscape("-100"))
        assertEquals("\"'@cmd\"", ExportHelper.csvEscape("@cmd"))
        assertEquals("\"'\tformula\"", ExportHelper.csvEscape("\tformula"))
        assertEquals("\"Coffee \"\"Large\"\"\"", ExportHelper.csvEscape("Coffee \"Large\""))
        assertEquals("\"Swiggy Lunch\"", ExportHelper.csvEscape("Swiggy Lunch"))
    }

    @Test
    fun formatCurrency_formatsInrCorrectly() {
        assertEquals("₹1,25,000.50", formatCurrency(125000.50, "INR", showDecimals = true))
        assertEquals("₹1,25,001", formatCurrency(125000.50, "INR", showDecimals = false))
    }

    @Test
    fun goalDaysLeft_usesIstCalendarDayBoundary() {
        val lateTodayIst = indianCalendar(0L).apply {
            set(2026, Calendar.DECEMBER, 19, 23, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val tomorrowStartIst = indianCalendar(0L).apply {
            set(2026, Calendar.DECEMBER, 20, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val daysLeft = TimeUnit.MILLISECONDS.toDays(startOfDayMillis(tomorrowStartIst) - startOfDayMillis(lateTodayIst))
        assertEquals(1L, daysLeft)
    }
}
