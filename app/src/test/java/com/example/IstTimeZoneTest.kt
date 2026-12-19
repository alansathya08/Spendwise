package com.example

import com.example.core.INDIAN_TIME_ZONE
import com.example.core.endOfDayMillis
import com.example.core.formatIndianDate
import com.example.core.formatMonthYear
import com.example.core.formatShortDate
import com.example.core.istMillisToUtcDatePickerMillis
import com.example.core.monthKeyFromMillis
import com.example.core.startOfDayMillis
import com.example.core.startOfMonthMillis
import com.example.core.startOfWeekMillis
import com.example.core.utcDatePickerMillisToIstStartOfDay
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class IstTimeZoneTest {

    private fun utcMillis(year: Int, monthZeroBased: Int, day: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, monthZeroBased, day, hour, minute, 0)
        }.timeInMillis

    @Test
    fun formatsLateUtcAsNextDayInIst() {
        val originalDefault = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
            // 2026-12-31 19:00 UTC == 2027-01-01 00:30 IST (+05:30)
            val instant = utcMillis(2026, Calendar.DECEMBER, 31, 19, 0)

            assertEquals("01/01/2027", formatIndianDate(instant))
            assertEquals("01 Jan", formatShortDate(instant))
            assertEquals("January 2027", formatMonthYear(instant))
            assertEquals("2027-01", monthKeyFromMillis(instant))

            val dayStart = startOfDayMillis(instant)
            val dayEnd = endOfDayMillis(instant)
            val expectedStart = utcMillis(2026, Calendar.DECEMBER, 31, 18, 30)
            val expectedEnd = utcMillis(2027, Calendar.JANUARY, 1, 18, 29) + 59_999L
            assertEquals(expectedStart, dayStart)
            assertEquals(expectedEnd, dayEnd)
            assertEquals(expectedStart, startOfMonthMillis(instant))
        } finally {
            TimeZone.setDefault(originalDefault)
        }
    }

    @Test
    fun datePickerUtcRoundTripPreservesIstCalendarDay() {
        val originalDefault = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
            // 2026-12-18 20:30 UTC == 2026-12-19 02:00 IST
            val istEarlyMorning = utcMillis(2026, Calendar.DECEMBER, 18, 20, 30)
            val pickerUtc = istMillisToUtcDatePickerMillis(istEarlyMorning)
            assertEquals(utcMillis(2026, Calendar.DECEMBER, 19, 0, 0), pickerUtc)

            val backToIstStart = utcDatePickerMillisToIstStartOfDay(pickerUtc)
            assertEquals(startOfDayMillis(istEarlyMorning), backToIstStart)
            assertEquals("19/12/2026", formatIndianDate(backToIstStart))
        } finally {
            TimeZone.setDefault(originalDefault)
        }
    }

    @Test
    fun indianTimeZoneOffsetIsPlus530() {
        val offsetMillis = INDIAN_TIME_ZONE.getOffset(System.currentTimeMillis())
        assertEquals(5 * 60 + 30, offsetMillis / 60_000)

        // 2026-12-20 is Sunday in IST -> startOfWeek should be Monday 2026-12-14
        val sundayIst = utcMillis(2026, Calendar.DECEMBER, 20, 6, 0)
        assertEquals("14/12/2026", formatIndianDate(startOfWeekMillis(sundayIst)))
    }
}
