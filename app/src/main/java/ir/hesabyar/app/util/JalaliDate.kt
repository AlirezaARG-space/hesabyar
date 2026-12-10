package ir.hesabyar.app.util

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * A date in the Iranian (Jalali/Shamsi) calendar.
 *
 * Conversion is pure Kotlin (no Android dependency), which keeps it unit-testable
 * and avoids pulling a third-party calendar library into the foundation phase.
 */
data class JalaliDate(
    val year: Int,
    val month: Int,
    val day: Int,
) : Comparable<JalaliDate> {

    init {
        require(month in 1..12) { "month must be 1..12, was $month" }
        require(day in 1..31) { "day must be 1..31, was $day" }
    }

    val monthName: String get() = JalaliCalendar.MONTH_NAMES[month - 1]

    fun startOfDayMillis(zoneId: ZoneId = ZoneId.systemDefault()): Long =
        JalaliCalendar.toEpochMillis(this, endOfDay = false, zoneId = zoneId)

    fun endOfDayMillis(zoneId: ZoneId = ZoneId.systemDefault()): Long =
        JalaliCalendar.toEpochMillis(this, endOfDay = true, zoneId = zoneId)

    fun startOfMonth(): JalaliDate = copy(day = 1)
    fun endOfMonth(): JalaliDate = copy(day = JalaliCalendar.daysInMonth(year, month))

    fun plusDays(days: Long): JalaliDate = JalaliCalendar.fromEpochMillis(
        toLocalDate().plusDays(days).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
    )

    fun toLocalDate(): LocalDate = JalaliCalendar.toGregorianDate(this)

    fun weekdayIndex(): Int = when (toLocalDate().dayOfWeek) {
        DayOfWeek.SATURDAY -> 0
        DayOfWeek.SUNDAY -> 1
        DayOfWeek.MONDAY -> 2
        DayOfWeek.TUESDAY -> 3
        DayOfWeek.WEDNESDAY -> 4
        DayOfWeek.THURSDAY -> 5
        DayOfWeek.FRIDAY -> 6
        else -> 0
    }

    fun weekdayName(): String = JalaliCalendar.WEEKDAY_NAMES[weekdayIndex()]

    /** ۱۲ آذر ۱۴۰۳ */
    fun formatShort(): String =
        "${PersianDigits.toPersian(day)} $monthName ${PersianDigits.toPersian(year)}"

    /** ۱۴۰۳/۰۹/۱۲ */
    fun formatNumericLatin(): String {
        val yearPart = year.toString().padStart(4, '0')
        val monthPart = month.toString().padStart(2, '0')
        val dayPart = day.toString().padStart(2, '0')
        return "$yearPart/$monthPart/$dayPart"
    }

    fun formatNumeric(): String {
        val yearPart = year.toString().padStart(4, '0')
        val monthPart = month.toString().padStart(2, '0')
        val dayPart = day.toString().padStart(2, '0')
        return PersianDigits.toPersian("$yearPart/$monthPart/$dayPart")
    }

    /** آذر ۱۴۰۳ */
    fun formatMonthYear(): String = "$monthName ${PersianDigits.toPersian(year)}"

    /** شنبه ۱۲ آذر */
    fun formatWeekdayDayMonth(): String =
        "${weekdayName()} ${PersianDigits.toPersian(day)} $monthName"

    override fun compareTo(other: JalaliDate): Int =
        compareValuesBy(this, other, { it.year }, { it.month }, { it.day })

    companion object {
        fun today(zoneId: ZoneId = ZoneId.systemDefault()): JalaliDate =
            JalaliCalendar.today(zoneId)

        fun fromEpochMillis(
            millis: Long,
            zoneId: ZoneId = ZoneId.systemDefault(),
        ): JalaliDate = JalaliCalendar.fromEpochMillis(millis, zoneId)

        fun fromGregorian(gy: Int, gm: Int, gd: Int): JalaliDate =
            JalaliCalendar.fromGregorian(gy, gm, gd)
    }
}

object JalaliCalendar {

    val MONTH_NAMES: List<String> = listOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند",
    )

    /** Index 0 = Saturday, matching the Persian week. */
    val WEEKDAY_NAMES: List<String> = listOf(
        "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه",
    )

    fun fromGregorian(gy: Int, gm: Int, gd: Int): JalaliDate {
        val gregorianMonthDays = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) +
            ((gy2 + 399) / 400) + gd + gregorianMonthDays[gm - 1]

        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }

        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + (days / 31)
            jd = 1 + (days % 31)
        } else {
            jm = 7 + ((days - 186) / 30)
            jd = 1 + ((days - 186) % 30)
        }
        return JalaliDate(jy, jm, jd)
    }

    fun toGregorian(jalaliDate: JalaliDate): Triple<Int, Int, Int> {
        val jy = jalaliDate.year + 1595
        var days = -355668 + (365 * jy) + ((jy / 33) * 8) + (((jy % 33) + 3) / 4) + jalaliDate.day
        days += if (jalaliDate.month < 7) {
            (jalaliDate.month - 1) * 31
        } else {
            ((jalaliDate.month - 7) * 30) + 186
        }

        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            gy += 100 * (--days / 36524)
            days %= 36524
            if (days >= 365) days++
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }

        var gd = days + 1
        val isLeap = (gy % 4 == 0 && gy % 100 != 0) || gy % 400 == 0
        val monthDays = intArrayOf(
            0, 31, if (isLeap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31,
        )
        var gm = 1
        while (gm <= 12 && gd > monthDays[gm]) {
            gd -= monthDays[gm]
            gm++
        }
        return Triple(gy, gm, gd)
    }

    fun toGregorianDate(jalaliDate: JalaliDate): LocalDate {
        val (gy, gm, gd) = toGregorian(jalaliDate)
        return LocalDate.of(gy, gm, gd)
    }

    fun daysInMonth(year: Int, month: Int): Int {
        require(month in 1..12)
        val first = toGregorianDate(JalaliDate(year, month, 1))
        val next = if (month == 12) {
            toGregorianDate(JalaliDate(year + 1, 1, 1))
        } else {
            toGregorianDate(JalaliDate(year, month + 1, 1))
        }
        return ChronoUnit.DAYS.between(first, next).toInt()
    }

    fun isLeapYear(year: Int): Boolean = daysInMonth(year, 12) == 30

    fun today(zoneId: ZoneId = ZoneId.systemDefault()): JalaliDate =
        fromEpochMillis(System.currentTimeMillis(), zoneId)

    fun fromEpochMillis(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): JalaliDate {
        val date = Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()
        return fromGregorian(date.year, date.monthValue, date.dayOfMonth)
    }

    fun toEpochMillis(
        date: JalaliDate,
        endOfDay: Boolean = false,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Long {
        val start = toGregorianDate(date).atStartOfDay(zoneId)
        return if (endOfDay) {
            start.plusDays(1).minusNanos(1_000_000).toInstant().toEpochMilli()
        } else {
            start.toInstant().toEpochMilli()
        }
    }

    /** Timestamp range covering the Jalali month containing [date]. */
    fun monthRange(date: JalaliDate, zoneId: ZoneId = ZoneId.systemDefault()): LongRange =
        date.startOfMonth().startOfDayMillis(zoneId)..date.endOfMonth().endOfDayMillis(zoneId)
}
