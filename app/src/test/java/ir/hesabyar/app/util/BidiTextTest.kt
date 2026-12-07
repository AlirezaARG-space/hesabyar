package ir.hesabyar.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BidiTextTest {

    @Test
    fun `wraps numeric text in left-to-right marks`() {
        val isolated = BidiText.isolate("۶۰۳۷ - ۹۹۱۲")
        assertEquals("\u200E۶۰۳۷ - ۹۹۱۲\u200E", isolated)
        assertTrue(isolated.startsWith("\u200E"))
        assertTrue(isolated.endsWith("\u200E"))
    }

    @Test
    fun `keeps the original characters in logical order`() {
        val text = "۱۵۰,۰۰۰"
        assertEquals(text, BidiText.isolate(text).trim('\u200E'))
    }
}
