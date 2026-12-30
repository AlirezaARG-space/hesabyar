package ir.hesabyar.app.domain.ocr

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
    }

    @Test
    fun `returns nulls for empty or unreadable text`() {
        val result = ReceiptOcrParser.parse("   ")
        assertNull(result.amountRials)
        assertNull(result.date)
        assertNull(result.trackingCode)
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
        assertEquals("001241505456/20", result.trackingCode)
    }

    @Test
    fun `parses Persian month-name date and time from BluBank dark receipt`() {
        val raw = """
            زمان ۱۵:۰۱ پنجشنبه، ۳ دی ۱۴۰۵
            انتقال دهنده محسن صمدی نژاد
            روش انتقال کارت به کارت
        """.trimIndent()

        val result = ReceiptOcrParser.parse(raw)

        assertEquals(JalaliDate(1405, 10, 3), result.date)
        assertEquals("15:01", result.time)
    }

    @Test
    fun `parses Persian written-words amount when digits are unreadable`() {
        val raw = """
            مبلغ ۰ یبال
            مبلغ به حروف یکصد و پنجاه و دو هزار تومان
            تاریخ انتقال ۱۴۰۵/۱۰/۰۵
        """.trimIndent()

        val result = ReceiptOcrParser.parse(raw)

        assertEquals(1_520_000L, result.amountRials)
        assertEquals(JalaliDate(1405, 10, 5), result.date)
    }

    @Test
    fun `parses BluBank text receipt with Arabic presentation forms and reference code`() {
        val raw = """
            بلو
            انتقال کارت به کارت محسن صمدی نژاد
            سپرده: ۶۲۱۹  ۸۶** ****  ۲۳۵۰
            مبلغ: ۲٬۰۰۰٬۰۰۰ ریال
            تاریخ: ۱۰:۰۷ شنبه، ۵ دی ۱۴۰۵
            واریز به: ۵۸۹۴۶۳۱۵۹۲۹۸۳۹۲۸
            به نام  ﻋﻟﯽ ﺻﻣدﯾ ﻧژﺎد
            شماره مرجع: ۸۲۶۷۰۳۹۹۲۵۶۸
        """.trimIndent()

        val result = ReceiptOcrParser.parse(raw)

        assertEquals(2_000_000L, result.amountRials)
        assertEquals(JalaliDate(1405, 10, 5), result.date)
        assertEquals("10:07", result.time)
        assertEquals("826703992568", result.trackingCode)
        assertEquals("علی صمدی نژاد", result.merchantName)
    }

    @Test
    fun `parses BluBank spaced masked card and transfer amount label`() {
        val raw = """
            مبلغ انتقال 1,300,000 ریال
            سپرده: 6219 86** **** 2350
            کد پیگیری: 826703992568.1
        """.trimIndent()

        val result = ReceiptOcrParser.parse(raw)

        assertEquals(1_300_000L, result.amountRials)
        assertEquals("621986******2350", result.cardMasked)
        assertEquals("826703992568.1", result.trackingCode)
    }

    @Test
    fun `prefers context-labeled time over phone status-bar clock`() {
        val raw = """
            03:01
            انتقال موفق
            زمان: 15:01 پنجشنبه، 3 دی 1405
            مبلغ انتقال: 1,300,000 ریال
        """.trimIndent()

        val result = ReceiptOcrParser.parse(raw)

        assertEquals("15:01", result.time)
        assertEquals(JalaliDate(1405, 10, 3), result.date)
    }

    @Test
    fun `prefers full HH MM SS timestamp over short status-bar clock`() {
        val raw = """
            03:01
            1405/10/03
            15:01:42
        """.trimIndent()

        val result = ReceiptOcrParser.parse(raw)

        assertEquals("15:01:42", result.time)
    }

    @Test
    fun `does not concatenate card number on previous line with Rial amount on next line`() {
        val raw = """
            76 l456و. 03:01 3
            رسید
            پذیرنده نمونه
            6104 3387 1234 5678
            1,300,000 ریال
            مبلغ انتقال
            انتقال موفق
            زمان 15:01 پنجشنبه, 3 دی 1405
            روش انتقال کارت به کارت
            کارت مبدا 6219 86******,2350
            شماره مرجع 811189021916
        """.trimIndent()

        val result = ReceiptOcrParser.parse(raw)

        assertEquals(1_300_000L, result.amountRials)
        assertEquals(JalaliDate(1405, 10, 3), result.date)
        assertEquals("15:01", result.time)
        assertEquals("811189021916", result.trackingCode)
    }

    @Test
    fun `does not merge same-line 16-digit card number into comma-formatted amount`() {
        val raw = "6104 3387 1234 5678 1,300,000 ریال"

        val result = ReceiptOcrParser.parse(raw)

        assertEquals(1_300_000L, result.amountRials)
    }

    @Test
    fun `parses space-grouped OCR amount with missing commas`() {
        val raw = "مبلغ: 1 300 000 ریال"

        val result = ReceiptOcrParser.parse(raw)

        assertEquals(1_300_000L, result.amountRials)
    }
}
