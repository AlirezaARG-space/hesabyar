package ir.hesabyar.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class JalaliDateTest {

    @Test
    fun `known Gregorian dates convert to Jalali`() {
        assertEquals(JalaliDate(1403, 1, 1), JalaliDate.fromGregorian(2024, 3, 20))
        assertEquals(JalaliDate(1402, 1, 1), JalaliDate.fromGregorian(2023, 3, 21))
        assertEquals(JalaliDate(1404, 1, 1), JalaliDate.fromGregorian(2025, 3, 21))
        assertEquals(JalaliDate(1402, 10, 11), JalaliDate.fromGregorian(2024, 1, 1))
        assertEquals(JalaliDate(1403, 5, 12), JalaliDate.fromGregorian(2024, 8, 2))
        assertEquals(JalaliDate(1403, 9, 17), JalaliDate.fromGregorian(2024, 12, 7))
    }

    @Test
    fun `last day of leap year 1403 is 1403 slash 12 slash 30`() {
        assertEquals(JalaliDate(1403, 12, 30), JalaliDate.fromGregorian(2025, 3, 20))
        assertTrue(JalaliCalendar.isLeapYear(1403))
        assertEquals(30, JalaliCalendar.daysInMonth(1403, 12))
        assertEquals(29, JalaliCalendar.daysInMonth(1404, 12))
    }

    @Test
    fun `leap years handle 1403 to 1408 five-year gap accurately`() {
        val expectedLeap = setOf(1399, 1403, 1408, 1412)
        for (year in 1398..1413) {
            val isLeap = JalaliCalendar.isLeapYear(year)
            assertEquals("year $year leap mismatch", year in expectedLeap, isLeap)
            assertEquals(if (year in expectedLeap) 30 else 29, JalaliCalendar.daysInMonth(year, 12))
        }
    }

    @Test
    fun `conversion round trips across a decade`() {
        var gregorian = LocalDate.of(2020, 1, 1)
        val end = LocalDate.of(2030, 12, 31)
        while (gregorian <= end) {
            val jalali = JalaliDate.fromGregorian(
                gregorian.year,
                gregorian.monthValue,
                gregorian.dayOfMonth,
            )
            assertEquals(
                "round trip failed for $gregorian",
                gregorian,
                jalali.toLocalDate(),
            )
            gregorian = gregorian.plusDays(17)
        }
    }

    @Test
    fun `month lengths follow the Persian calendar`() {
        val lengths = (1..12).map { JalaliCalendar.daysInMonth(1403, it) }
        assertEquals(listOf(31, 31, 31, 31, 31, 31, 30, 30, 30, 30, 30, 30), lengths)
    }

    @Test
    fun `formatting uses Persian labels and digits`() {
        val date = JalaliDate(1403, 9, 17)
        assertEquals("۱۷ آذر ۱۴۰۳", date.formatShort())
        assertEquals("۱۴۰۳/۰۹/۱۷", date.formatNumeric())
        assertEquals("آذر ۱۴۰۳", date.formatMonthYear())
        assertEquals("شنبه", JalaliDate.fromGregorian(2024, 12, 7).weekdayName())
    }

    @Test
    fun `month range covers the whole Jalali month`() {
        val range = JalaliCalendar.monthRange(JalaliDate(1403, 9, 17), ZoneOffset.UTC)
        val start = java.time.Instant.ofEpochMilli(range.first)
            .atZone(ZoneOffset.UTC)
            .toLocalDate()
        val end = java.time.Instant.ofEpochMilli(range.last).atZone(ZoneOffset.UTC)

        assertEquals(LocalDate.of(2024, 11, 21), start)
        assertEquals(LocalDate.of(2024, 12, 20), end.toLocalDate())
        assertEquals(23, end.hour)
        assertEquals(59, end.minute)
    }
}
