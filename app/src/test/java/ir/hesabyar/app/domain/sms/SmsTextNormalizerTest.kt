package ir.hesabyar.app.domain.sms

import org.junit.Assert.assertEquals
import org.junit.Test

class SmsTextNormalizerTest {

    @Test
    fun `Persian digits become ASCII`() {
        assertEquals("1403/08/12 1,500,000", SmsTextNormalizer.normalize("۱۴۰۳/۰۸/۱۲ ۱,۵۰۰,۰۰۰"))
    }

    @Test
    fun `Arabic digits become ASCII`() {
        assertEquals("1234567890", SmsTextNormalizer.normalize("١٢٣٤٥٦٧٨٩٠"))
    }

    @Test
    fun `Arabic yeh and kaf become Persian`() {
        assertEquals("بانک ملی ایران", SmsTextNormalizer.normalize("بانك ملي ايران"))
    }

    @Test
    fun `ZWNJ and bidi controls are removed`() {
        assertEquals("حساب" + "یار", SmsTextNormalizer.normalize("حساب\u200Cیار\u200F\u200E"))
    }

    @Test
    fun `Arabic separators become commas`() {
        assertEquals("1,500,000", SmsTextNormalizer.normalize("1٬500٬000"))
    }

    @Test
    fun `whitespace is collapsed and trimmed`() {
        assertEquals("بانک ملت واریز", SmsTextNormalizer.normalize("  بانک   ملت \n\n واریز  "))
    }

    @Test
    fun `normalising twice is stable`() {
        val once = SmsTextNormalizer.normalize("بانك ملي ۱٬۵۰۰\u200C")
        assertEquals(once, SmsTextNormalizer.normalize(once))
    }
}
