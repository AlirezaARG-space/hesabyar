package ir.hesabyar.app.domain.ocr

import org.junit.Assert.assertEquals
import org.junit.Test

class ReceiptOcrBidiTest {

    @Test
    fun `keeps Persian and Arabic numeric amounts with U+066C separator left-to-right`() {
        assertEquals("1,520,000", ReceiptOcrBidi.visualToLogical("۱٬۵۲۰٬۰۰۰"))
        assertEquals("1,300,000", ReceiptOcrBidi.visualToLogical("١٬٣٠٠٬٠٠٠"))
        assertEquals("مبلغ 1,520,000 ریال", ReceiptOcrBidi.visualToLogical("لایر ۱٬۵۲۰٬۰۰۰ غلبم"))
    }

    @Test
    fun `reverses pure Persian words and mirrors parentheses`() {
        assertEquals("مبلغ (ریال)", ReceiptOcrBidi.visualToLogical("(لایر) غلبم"))
    }

    @Test
    fun `preserves masked card numbers and slash tracking codes in mixed lines`() {
        assertEquals(
            "شماره کارت 6219 86** **** 2350",
            ReceiptOcrBidi.visualToLogical("6219 86** **** 2350 تراک هرامش")
        )
        assertEquals(
            "پیگیری 001241505456/20",
            ReceiptOcrBidi.visualToLogical("001241505456/20 یریگیپ")
        )
    }

    @Test
    fun `preserves pure Latin and numeric strings without reversing`() {
        assertEquals("2026/12/29 15:01:42", ReceiptOcrBidi.visualToLogical("2026/12/29 15:01:42"))
        assertEquals("RRN 826703992568", ReceiptOcrBidi.visualToLogical("RRN 826703992568"))
    }

    @Test
    fun `groups detected boxes into horizontal rows ordered right-to-left`() {
        val items = listOf(
            ReceiptOcrBidi.PositionedText(left = 20f, top = 10f, right = 180f, bottom = 40f, text = "1,300,000 ریال"),
            ReceiptOcrBidi.PositionedText(left = 300f, top = 12f, right = 420f, bottom = 42f, text = "مبلغ"),
            ReceiptOcrBidi.PositionedText(left = 25f, top = 80f, right = 200f, bottom = 110f, text = "1405/10/03"),
            ReceiptOcrBidi.PositionedText(left = 310f, top = 82f, right = 420f, bottom = 112f, text = "تاریخ")
        )

        val rows = ReceiptOcrBidi.groupRowsRtl(items)

        assertEquals(listOf("مبلغ 1,300,000 ریال", "تاریخ 1405/10/03"), rows)
    }
}
