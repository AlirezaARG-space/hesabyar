package ir.hesabyar.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyFormatterTest {

    @Test
    fun `groups thousands without locale tricks`() {
        assertEquals("1,234,567", MoneyFormatter.group(1_234_567))
        assertEquals("0", MoneyFormatter.group(0))
        assertEquals("-12,000", MoneyFormatter.group(-12_000))
    }

    @Test
    fun `formats Rials as Toman with Persian digits`() {
        assertEquals("۱۵۰,۰۰۰ تومان", MoneyFormatter.formatRials(1_500_000))
        assertEquals("۱۵۰,۰۰۰", MoneyFormatter.formatRials(1_500_000, withUnit = false))
        assertEquals("۱,۵۰۰,۰۰۰ ریال", MoneyFormatter.formatRials(1_500_000, unit = AmountUnit.RIAL))
    }

    @Test
    fun `parses grouped Persian input into Rials`() {
        assertEquals(15_000_000L, MoneyFormatter.parseToRials("۱,۵۰۰,۰۰۰"))
        assertEquals(15_000_000L, MoneyFormatter.parseToRials("1500000"))
        assertEquals(1_500_000L, MoneyFormatter.parseToRials("۱,۵۰۰,۰۰۰", unit = AmountUnit.RIAL))
        assertNull(MoneyFormatter.parseToRials(""))
        assertNull(MoneyFormatter.parseToRials("abc"))
    }

    @Test
    fun `guards against Toman to Rial overflow`() {
        assertNull(MoneyFormatter.parseToRials("9223372036854775807"))
    }

    @Test
    fun `formats signed expense and income deltas`() {
        assertEquals("− ۱۵۰,۰۰۰ تومان", MoneyFormatter.formatSignedRials(1_500_000, "−"))
        assertEquals("+ ۲,۵۰۰,۰۰۰ تومان", MoneyFormatter.formatSignedRials(25_000_000, "+"))
    }
}
