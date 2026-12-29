package ir.hesabyar.app.presentation.transactions

import org.junit.Assert.assertEquals
import org.junit.Test

class TrackingCodeSanitizerTest {

    @Test
    fun `normalizes Persian and Arabic digits and keeps allowed symbols`() {
        assertEquals("001241505456/20", sanitizeTrackingCode("۰۰۱۲۴۱۵۰۵۴۵۶/۲۰"))
        assertEquals("826703992568.1", sanitizeTrackingCode("٨٢٦٧٠٣٩٩٢٥٦٨.١"))
        assertEquals("12-34_56#78", sanitizeTrackingCode("12-34_56#78"))
    }

    @Test
    fun `blocks Persian, Latin, and other letters, spaces, and emojis`() {
        assertEquals("123456/78", sanitizeTrackingCode("abc۱۲۳سشذ456xyz/78"))
        assertEquals("123456", sanitizeTrackingCode("پیگیری: 12 34🔥56 Δ"))
        assertEquals("", sanitizeTrackingCode("سلامHelloمرحبا"))
    }

    @Test
    fun `caps tracking code length at 40 characters`() {
        val longInput = "1234567890".repeat(5)
        assertEquals(40, sanitizeTrackingCode(longInput).length)
    }
}
