package ir.hesabyar.app.domain.ocr

import ir.hesabyar.app.domain.model.DefaultPaymentMethods
import ir.hesabyar.app.util.JalaliDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReceiptOcrParserTest {

    @Test
    fun `parses Persian POS receipt with Rials, Jalali date and tracking code`() {
        val raw = """
            رسید خرید کارتخوان
            پایانه: 12345678
            تاریخ: ۱۴۰۵/۱۰/۰۶
            مبلغ قابل پرداخت: ۲,۵۰۰,۰۰۰ ریال
            کد پیگیری: ۴۸۳۹۲۰
        """.trimIndent()

        val result = ReceiptOcrParser.parse(raw)

        assertEquals(2_500_000L, result.amountRials)
        assertEquals(JalaliDate(1405, 10, 6), result.date)
        assertEquals("483920", result.trackingCode)
        assertEquals(DefaultPaymentMethods.POS, result.paymentMethodHint)
        assertEquals("کد پیگیری: 483920", result.suggestedNote)
    }

    @Test
    fun `converts Toman amount to Rials`() {
        val raw = """
            رسید کارت به کارت
            مبلغ: 350,000 تومان
            شماره مرجع: 99887766
        """.trimIndent()

        val result = ReceiptOcrParser.parse(raw)

        assertEquals(3_500_000L, result.amountRials)
        assertEquals("99887766", result.trackingCode)
        assertEquals(DefaultPaymentMethods.CARD_TO_CARD, result.paymentMethodHint)
    }

    @Test
    fun `returns nulls for empty or unreadable text`() {
        val result = ReceiptOcrParser.parse("   ")
        assertNull(result.amountRials)
        assertNull(result.date)
        assertNull(result.trackingCode)
        assertNull(result.paymentMethodHint)
    }

    @Test
    fun `picks largest labeled total over smaller line item`() {
        val raw = """
            مبلغ کالا: 100,000 ریال
            جمع کل: 450,000 ریال
        """.trimIndent()

        val result = ReceiptOcrParser.parse(raw)
        assertEquals(450_000L, result.amountRials)
    }

    @Test
    fun `parses real POS receipt with 2-digit Jalali year and slash tracking label`() {
        val raw = """
            کافی نت عسکری 95872788
            پایانه/زمان: 05/10/05-10:44/60329387
            ملی ایران 603799******0313
            پیگیری/مرجع: 001241505456/20
            خرید - رسید مشتری - تراکنش موفق
            فپلغ(ریال): 570,000
        """.trimIndent()

        val result = ReceiptOcrParser.parse(raw)

        assertEquals(570_000L, result.amountRials)
        assertEquals(JalaliDate(1405, 10, 5), result.date)
        assertEquals("001241505456", result.trackingCode)
        assertEquals(DefaultPaymentMethods.POS, result.paymentMethodHint)
    }
}
