package ir.hesabyar.app.util

import org.junit.Assert.assertEquals
import org.junit.Test

class PersianDigitsTest {

    @Test
    fun `normalises Persian and Arabic digits`() {
        assertEquals("0123456789", PersianDigits.normalize("۰۱۲۳۴۵۶۷۸۹"))
        assertEquals("0123456789", PersianDigits.normalize("٠١٢٣٤٥٦٧٨٩"))
        assertEquals("1,234.5", PersianDigits.normalize("۱،۲۳۴٫۵"))
    }

    @Test
    fun `converts ASCII digits to Persian`() {
        assertEquals("۱۴۰۳/۰۹/۱۷", PersianDigits.toPersian("1403/09/17"))
        assertEquals("۱۲۳", PersianDigits.toPersian(123))
    }
}
