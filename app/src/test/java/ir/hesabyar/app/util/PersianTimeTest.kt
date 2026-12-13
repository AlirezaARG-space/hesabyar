package ir.hesabyar.app.util

import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class PersianTimeTest {

    private val tehran = ZoneId.of("Asia/Tehran")

    private fun millisAt(hour: Int, minute: Int): Long =
        LocalDateTime.of(2026, 12, 13, hour, minute)
            .atZone(tehran)
            .toInstant()
            .toEpochMilli()

    @Test
    fun `renders hours and minutes in Persian digits with zero padding`() {
        assertEquals("۰۹:۰۵", PersianTime.format(millisAt(9, 5), tehran))
        assertEquals("۱۴:۳۲", PersianTime.format(millisAt(14, 32), tehran))
    }

    @Test
    fun `midnight is rendered as ۰۰-۰۰`() {
        assertEquals("۰۰:۰۰", PersianTime.format(millisAt(0, 0), tehran))
    }
}
