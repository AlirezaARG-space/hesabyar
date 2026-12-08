package ir.hesabyar.app.domain.sms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsSenderIdsTest {

    @Test
    fun `parse splits comma separated ids`() {
        assertEquals(
            listOf("09830009417", "BankMelli"),
            SmsSenderIds.parse("09830009417, BankMelli"),
        )
    }

    @Test
    fun `parse accepts persian digits and separators`() {
        assertEquals(listOf("9830009417"), SmsSenderIds.parse("۹۸۳۰۰۰۹۴۱۷"))
        assertEquals(
            listOf("9830009417", "9830001111"),
            SmsSenderIds.parse("9830009417، 9830001111"),
        )
    }

    @Test
    fun `parse keeps digit groups of one sender together`() {
        assertEquals(listOf("09830009417"), SmsSenderIds.parse("0983 000 9417"))
        assertEquals(listOf("09830009417"), SmsSenderIds.parse("0983-000-9417"))
        assertEquals(
            listOf("09830009417", "09830009418"),
            SmsSenderIds.parse("0983 000 9417، 0983 000 9418"),
        )
    }

    @Test
    fun `legacy space-split ids are repaired`() {
        assertEquals(listOf("09830009417"), SmsSenderIds.parse("0983,000,9417"))
        assertEquals(listOf("9830009417"), SmsSenderIds.parse("9830,009,417"))
    }

    @Test
    fun `parse splits space separated complete ids`() {
        assertEquals(
            listOf("9830009417", "9830001111"),
            SmsSenderIds.parse("9830009417 9830001111"),
        )
    }

    @Test
    fun `matches ignores spaces and dashes`() {
        assertTrue(SmsSenderIds.matches("09830009417", "0983 000 9417"))
        assertTrue(SmsSenderIds.matches("0983-000-9417", "09830009417"))
        assertTrue(SmsSenderIds.matches("09830009417", "+98 983 000 9417"))
    }

    @Test
    fun `parse drops blanks and duplicates`() {
        assertEquals(listOf("1234"), SmsSenderIds.parse("1234, 1234, ,"))
        assertTrue(SmsSenderIds.parse(null).isEmpty())
    }

    @Test
    fun `format joins normalised ids`() {
        assertEquals("1234,5678", SmsSenderIds.format(listOf(" 1234 ", "5678")))
        assertNull(SmsSenderIds.format(emptyList()))
    }

    @Test
    fun `leading zero and country prefix match`() {
        assertTrue(SmsSenderIds.matches("09830009417", "9830009417"))
        assertTrue(SmsSenderIds.matches("9830009417", "09830009417"))
        assertTrue(SmsSenderIds.matches("+989830009417", "9830009417"))
        assertTrue(SmsSenderIds.matches("9830009417", "+9830009417"))
    }

    @Test
    fun `different numbers do not match`() {
        assertFalse(SmsSenderIds.matches("9830009417", "9830009418"))
        assertFalse(SmsSenderIds.matches("9830001111", "9830009417"))
    }

    @Test
    fun `alphanumeric senders need an exact match`() {
        assertTrue(SmsSenderIds.matches("BankMelli", "bankmelli"))
        assertFalse(SmsSenderIds.matches("BankMelli", "BankMelliSms"))
        assertFalse(SmsSenderIds.matches("BankMelli", "Melli"))
    }

    @Test
    fun `blank sender never matches`() {
        assertFalse(SmsSenderIds.matches("", "9830009417"))
        assertFalse(SmsSenderIds.matches("9830009417", "  "))
    }
}
