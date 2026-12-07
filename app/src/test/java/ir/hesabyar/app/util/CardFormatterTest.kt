package ir.hesabyar.app.util

import org.junit.Assert.assertEquals
import org.junit.Test

class CardFormatterTest {

    @Test
    fun `formats a card number in groups of four`() {
        assertEquals("6037 - 9912 - 3456 - 7890", CardFormatter.format("6037991234567890"))
        assertEquals("۶۰۳۷ - ۹۹۱۲ - ۳۴۵۶ - ۷۸۹۰", CardFormatter.formatPersian("6037991234567890"))
    }

    @Test
    fun `normalises Persian digits and strips separators`() {
        assertEquals("6037991234567890", CardFormatter.digitsOnly("۶۰۳۷ - ۹۹۱۲ - ۳۴۵۶ - ۷۸۹۰"))
        assertEquals("6037991234567890", CardFormatter.digitsOnly("6037.9912.3456.7890"))
    }

    @Test
    fun `masks all but the last four digits`() {
        assertEquals("•••• •••• •••• ۷۸۹۰", CardFormatter.mask("6037991234567890"))
        assertEquals("7890", CardFormatter.lastFour("6037991234567890"))
    }

    @Test
    fun `formats IBAN in readable groups`() {
        assertEquals(
            "IR82 0170 0000 0012 3456 7890 12",
            CardFormatter.formatIban("IR820170000000123456789012"),
        )
    }
}
