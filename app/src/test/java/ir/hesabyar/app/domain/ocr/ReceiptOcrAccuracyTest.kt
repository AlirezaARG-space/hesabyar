package ir.hesabyar.app.domain.ocr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Comprehensive precision/accuracy test matrix simulating real Iranian banking screenshots,
 * fintech receipts (BluBank, Mellat/Banki, Melli/Bam, Sepah, Saman, Pasargad/Vepod, Wepod,
 * Resalat, Tejarat, AsanPardakht/Up, SnappPay, Digipay, POS slips) and adversarial false-positive
 * traps (balances, fees, discounts, daily limits, card numbers, IBANs, mobile numbers, dates,
 * times, `.00` decimals, reversed BiDi units, and cross-line OCR artifacts).
 */
class ReceiptOcrAccuracyTest {

    private data class Case(
        val name: String,
        val raw: String,
        val expectedAmountRials: Long?,
        val expectedTracking: String?
    )

    private val cases = listOf(
        // --- Real Digital Bank Screenshots ---
        Case(
            name = "BluBank dark screenshot (card directly above amount, label below)",
            raw = """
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
            """.trimIndent(),
            expectedAmountRials = 1_300_000L,
            expectedTracking = "811189021916"
        ),
        Case(
            name = "BluBank stacked amount above label with extra unrelated fee and balance",
            raw = """
                مبلغ انتقال
                2,500,000 ریال
                کارمزد انتقال: 7,200 ریال
                موجودی حساب: 48,750,000 ریال
                شماره پیگیری: 9482716354
            """.trimIndent(),
            expectedAmountRials = 2_500_000L,
            expectedTracking = "9482716354"
        ),
        Case(
            name = "Mellat / Banki screenshot with balance larger than amount",
            raw = """
                تراکنش موفق
                مبلغ تراکنش: 3,200,000 ریال
                کارمزد: 6,000 ریال
                مانده حساب: 95,410,000 ریال
                کد پیگیری: 412589
                شماره مرجع: 601234567890
                تاریخ: 1405/10/07
            """.trimIndent(),
            expectedAmountRials = 3_200_000L,
            expectedTracking = "412589"
        ),
        Case(
            name = "Melli / Bam screenshot with Toman unit and stacked tracking code",
            raw = """
                انتقال وجه موفق
                مبلغ
                450,000 تومان
                شماره پیگیری
                7845123690
                مقصد: حساب نمونه
            """.trimIndent(),
            expectedAmountRials = 4_500_000L,
            expectedTracking = "7845123690"
        ),
        Case(
            name = "Sepah / Omid receipt with Unicode Rial sign (﷼)",
            raw = """
                رسید پرداخت قبض
                مبلغ پرداختی: 1,850,000 ﷼
                کد پیگیری شاپرک: 5566778899
            """.trimIndent(),
            expectedAmountRials = 1_850_000L,
            expectedTracking = "5566778899"
        ),
        Case(
            name = "Saman screenshot with Rial unit reversed before digits (BiDi)",
            raw = """
                انتقال کارت به کارت
                ریال 7,600,000
                مبلغ انتقال
                811189021916 شماره مرجع
            """.trimIndent(),
            expectedAmountRials = 7_600_000L,
            expectedTracking = "811189021916"
        ),
        Case(
            name = "Wepod / Pasargad screenshot with decimal .00 suffix",
            raw = """
                مبلغ انتقال: 1,300,000.00 ریال
                کارمزد: 0.00 ریال
                کد رهگیری: 123456789
            """.trimIndent(),
            expectedAmountRials = 1_300_000L,
            expectedTracking = "123456789"
        ),
        Case(
            name = "AsanPardakht / Up receipt with compact label:value (no spaces)",
            raw = """
                خرید شارژ موفق
                مبلغ:200,000تومان
                مالیات:20,000تومان
                شماره پیگیری:99887766
            """.trimIndent(),
            expectedAmountRials = 2_000_000L,
            expectedTracking = "99887766"
        ),
        Case(
            name = "SnappPay / Digipay English fintech receipt (IRR)",
            raw = """
                Payment Successful
                Total Amount: 12,500,000 IRR
                Discount: 500,000 IRR
                Tracking Code: 7711223344
            """.trimIndent(),
            expectedAmountRials = 12_500_000L,
            expectedTracking = "7711223344"
        ),
        Case(
            name = "English fintech receipt in Toman (IRT)",
            raw = """
                Transfer Amount: 350,000 IRT
                Fee: 500 IRT
                Reference No: 654321987654
            """.trimIndent(),
            expectedAmountRials = 3_500_000L,
            expectedTracking = "654321987654"
        ),
        Case(
            name = "Stacked standalone label followed by comma-grouped value without unit",
            raw = """
                انتقال موفق
                مبلغ انتقال
                1,750,000
                شماره مرجع
                332211445566
            """.trimIndent(),
            expectedAmountRials = 1_750_000L,
            expectedTracking = "332211445566"
        ),
        Case(
            name = "Reversed stacked value above label (reference code above label)",
            raw = """
                6104 3387 1234 5678
                2,100,000 ریال
                مبلغ تراکنش
                908070605040
                شماره مرجع
            """.trimIndent(),
            expectedAmountRials = 2_100_000L,
            expectedTracking = "908070605040"
        ),
        Case(
            name = "POS receipt with kashida and OCR typo on Rial (ربال / ریـال / لایر)",
            raw = """
                مبـلغ قابل پرداخت: 980,000 ریـال
                پیگیری / مرجع: 001241505456 / 20
            """.trimIndent(),
            expectedAmountRials = 980_000L,
            expectedTracking = "001241505456/20"
        ),
        Case(
            name = "POS receipt with un-reversed لایر OCR artifact",
            raw = """
                570,000 لایر
                مبلغ خرید
                شماره پیگیری: 654321
            """.trimIndent(),
            expectedAmountRials = 570_000L,
            expectedTracking = "654321"
        ),
        Case(
            name = "Single-line packed fields with balance, fee, and real amount",
            raw = """
                مبلغ: 500,000 ریال | کارمزد: 7,200 ریال | مانده: 42,000,000 ریال
                شماره پیگیری: 445566
            """.trimIndent(),
            expectedAmountRials = 500_000L,
            expectedTracking = "445566"
        ),
        Case(
            name = "Label with Toman unit in parentheses",
            raw = """
                فپلغ(تومان): 57,000
                شماره پایانه: 12345678
                کد پیگیری: 112233.4
            """.trimIndent(),
            expectedAmountRials = 570_000L,
            expectedTracking = "112233.4"
        ),
        Case(
            name = "Transaction ID fallback when no tracking or reference label exists",
            raw = """
                واریز موفق
                مبلغ واریز: 8,000,000 ریال
                شماره تراکنش: 901234567890
            """.trimIndent(),
            expectedAmountRials = 8_000_000L,
            expectedTracking = "901234567890"
        ),
        Case(
            name = "Persian digits and Arabic thousands separator (U+066C) throughout",
            raw = """
                مبلغ قابل پرداخت: ۲٬۴۵۰٬۰۰۰ ریال
                موجودی فعلی: ۷۰٬۰۰۰٬۰۰۰ ریال
                شماره پیگیری: ۴۸۳۹۲۰۱
            """.trimIndent(),
            expectedAmountRials = 2_450_000L,
            expectedTracking = "4839201"
        ),
        Case(
            name = "Equivalent Rial and Toman on same line",
            raw = """
                مبلغ: 1,300,000 ریال (معادل 130,000 تومان)
                کد رهگیری: 887766
            """.trimIndent(),
            expectedAmountRials = 1_300_000L,
            expectedTracking = "887766"
        ),
        Case(
            name = "Dot-grouped thousands amount (common OCR comma-to-dot error)",
            raw = """
                مبلغ: 1.300.000 ریال
                کد پیگیری: 554433
            """.trimIndent(),
            expectedAmountRials = 1_300_000L,
            expectedTracking = "554433"
        ),
        Case(
            name = "Space-grouped thousands amount (missing commas)",
            raw = """
                مبلغ: 1 300 000 ریال
                کد پیگیری: 554433
            """.trimIndent(),
            expectedAmountRials = 1_300_000L,
            expectedTracking = "554433"
        ),
        Case(
            name = "Purchase receipt with subtotal + discount + final payable",
            raw = """
                مبلغ کالا: 1,000,000 ریال
                تخفیف: 200,000 ریال
                مبلغ قابل پرداخت: 800,000 ریال
                کد پیگیری: 778899
            """.trimIndent(),
            expectedAmountRials = 800_000L,
            expectedTracking = "778899"
        ),
        Case(
            name = "Daily transfer limit line ignored in favor of transfer amount",
            raw = """
                مبلغ انتقال: 5,000,000 ریال
                سقف انتقال روزانه: 100,000,000 ریال
                شماره مرجع: 123456789012
            """.trimIndent(),
            expectedAmountRials = 5_000_000L,
            expectedTracking = "123456789012"
        ),
        // --- Adversarial False-Positive Traps (MUST return null, NEVER garbage!) ---
        Case(
            name = "TRAP: Zero unreadable amount MUST NOT grab reference code as amount",
            raw = """
                مبلغ: 0 ریال شماره مرجع: 811189021916
                تاریخ: 1405/10/03
            """.trimIndent(),
            expectedAmountRials = null,
            expectedTracking = "811189021916"
        ),
        Case(
            name = "TRAP: Balance-only screenshot MUST NOT inject balance as transaction amount",
            raw = """
                موجودی حساب: 45,000,000 ریال
                مانده قابل برداشت: 44,500,000 ریال
                تاریخ: 1405/10/03
            """.trimIndent(),
            expectedAmountRials = null,
            expectedTracking = null
        ),
        Case(
            name = "TRAP: Fee-only line MUST NOT inject fee as transaction amount",
            raw = """
                کارمزد انتقال: 7,200 ریال
                مالیات بر ارزش افزوده: 9,000 ریال
            """.trimIndent(),
            expectedAmountRials = null,
            expectedTracking = null
        ),
        Case(
            name = "TRAP: Unmasked card number alone MUST NOT become amount or tracking code",
            raw = """
                کارت مقصد: 6104 3387 1234 5678
                پیگیری: 6104338712345678
            """.trimIndent(),
            expectedAmountRials = null,
            expectedTracking = null
        ),
        Case(
            name = "TRAP: Jalali date after پیگیری MUST NOT become tracking code",
            raw = """
                مبلغ: 500,000 ریال
                کد پیگیری: 1405/10/03
            """.trimIndent(),
            expectedAmountRials = 500_000L,
            expectedTracking = null
        ),
        Case(
            name = "TRAP: Jalali year alone after پیگیری MUST NOT become tracking code",
            raw = """
                مبلغ: 500,000 ریال
                کد پیگیری: 1405
            """.trimIndent(),
            expectedAmountRials = 500_000L,
            expectedTracking = null
        ),
        Case(
            name = "TRAP: Mobile phone number MUST NOT become amount or tracking code",
            raw = """
                مبلغ انتقال: نامشخص
                کد پیگیری: 09123456789
            """.trimIndent(),
            expectedAmountRials = null,
            expectedTracking = null
        ),
        Case(
            name = "TRAP: Amount next to پیگیری MUST NOT become tracking code",
            raw = """
                کد پیگیری: 1,300,000 ریال
            """.trimIndent(),
            expectedAmountRials = 1_300_000L,
            expectedTracking = null
        ),
        Case(
            name = "TRAP: IBAN/Shaba after مرجع MUST NOT become tracking code",
            raw = """
                مبلغ: 900,000 ریال
                شماره مرجع: IR120560081180001234567890
            """.trimIndent(),
            expectedAmountRials = 900_000L,
            expectedTracking = null
        ),
        Case(
            name = "TRAP: Time HH:MM after پیگیری MUST NOT become tracking code",
            raw = """
                مبلغ: 650,000 ریال
                کد پیگیری: 15:01
            """.trimIndent(),
            expectedAmountRials = 650_000L,
            expectedTracking = null
        ),
        Case(
            name = "TRAP: Ungrouped giant OCR concatenation (> 100 trillion Rials) rejected",
            raw = """
                مبلغ: 576888881300000 ریال
            """.trimIndent(),
            expectedAmountRials = null,
            expectedTracking = null
        ),
        Case(
            name = "TRAP: Amount label followed by date on same line MUST NOT grab year 1405",
            raw = """
                مبلغ: 1405/10/03
                کد پیگیری: 889900
            """.trimIndent(),
            expectedAmountRials = null,
            expectedTracking = "889900"
        ),
        Case(
            name = "TRAP: Card digits on previous line + comma amount + trailing label",
            raw = """
                6219 8610 1234 5678
                1,300,000 ریال
                مبلغ انتقال
                شماره مرجع: 112233445566
            """.trimIndent(),
            expectedAmountRials = 1_300_000L,
            expectedTracking = "112233445566"
        ),
        // --- Round 2 Red-Team Cases ---
        Case(
            name = "Total payable modified with با تخفیف must NOT be rejected",
            raw = """
                مبلغ کل پرداخت (با تخفیف): 800,000 ریال
                تخفیف: 200,000 ریال
                کد پیگیری: 665544
            """.trimIndent(),
            expectedAmountRials = 800_000L,
            expectedTracking = "665544"
        ),
        Case(
            name = "Payable amount including VAT (شامل مالیات) must NOT be rejected",
            raw = """
                مبلغ پرداختی (شامل مالیات بر ارزش افزوده): 1,090,000 ریال
                مالیات بر ارزش افزوده: 90,000 ریال
                شماره پیگیری: 33445566
            """.trimIndent(),
            expectedAmountRials = 1_090_000L,
            expectedTracking = "33445566"
        ),
        Case(
            name = "Transfer amount with بدون کارمزد suffix must NOT be rejected",
            raw = """
                مبلغ انتقال: 1,300,000 ریال (بدون کارمزد)
                شماره مرجع: 778899001122
            """.trimIndent(),
            expectedAmountRials = 1_300_000L,
            expectedTracking = "778899001122"
        ),
        Case(
            name = "Line containing اعتبارسنجی موفق must NOT block valid amount",
            raw = """
                اعتبارسنجی موفق — مبلغ انتقال: 1,300,000 ریال
                شماره پیگیری: 10203040
            """.trimIndent(),
            expectedAmountRials = 1_300_000L,
            expectedTracking = "10203040"
        ),
        Case(
            name = "3-line stacked fintech receipt (label / grouped number / unit)",
            raw = """
                مبلغ انتقال
                1,300,000
                ریال
                شماره پیگیری
                55443322
            """.trimIndent(),
            expectedAmountRials = 1_300_000L,
            expectedTracking = "55443322"
        ),
        Case(
            name = "TRAP: Dashed 16-digit card slice after کد پیگیری MUST be rejected",
            raw = """
                مبلغ: 500,000 ریال
                کد پیگیری: 6104-3387-1234-5678
            """.trimIndent(),
            expectedAmountRials = 500_000L,
            expectedTracking = null
        ),
        Case(
            name = "Amount with no unit next to primary label stops cleanly before pipe and fee",
            raw = """
                مبلغ انتقال: 500,000 | کارمزد: 7,200
                شماره پیگیری: 99112233
            """.trimIndent(),
            expectedAmountRials = 500_000L,
            expectedTracking = "99112233"
        )
    )

    @Test
    fun `achieves 100 percent precision across all Iranian screenshot and trap cases`() {
        val failures = mutableListOf<String>()
        for (c in cases) {
            val result = ReceiptOcrParser.parse(c.raw)
            if (result.amountRials != c.expectedAmountRials || result.trackingCode != c.expectedTracking) {
                failures.add(
                    "[${c.name}] expected amount=${c.expectedAmountRials}, track=${c.expectedTracking} " +
                        "but got amount=${result.amountRials}, track=${result.trackingCode}"
                )
            }
        }
        assertEquals(
            "Failed ${failures.size}/${cases.size} cases:\n${failures.joinToString("\n")}",
            0,
            failures.size
        )
    }

    @Test
    fun `keeps primary trackingCode and separate referenceCode when both appear`() {
        val raw = """
            مبلغ تراکنش: 3,200,000 ریال
            کد پیگیری: 412589
            شماره مرجع: 601234567890
        """.trimIndent()

        val result = ReceiptOcrParser.parse(raw)

        assertEquals(3_200_000L, result.amountRials)
        assertEquals("412589", result.trackingCode)
        assertEquals("601234567890", result.referenceCode)
    }

    @Test
    fun `does not duplicate referenceCode when only reference label is present`() {
        val raw = """
            مبلغ انتقال: 1,300,000 ریال
            شماره مرجع: 811189021916
        """.trimIndent()

        val result = ReceiptOcrParser.parse(raw)

        assertEquals(1_300_000L, result.amountRials)
        assertEquals("811189021916", result.trackingCode)
        assertNull(result.referenceCode)
    }

    @Test
    fun `extracts 30-digit tracking code from Mehr Iran text receipt`() {
        val raw = """
            رسید واریز وجه

            مبلغ: 520,000 ریال
            مبدأ:
             IR120930000000000000000001
            دارنده مبدأ:
            مقصد:
             5210********000001
            تاریخ: چهار‌شنبه 1405/10/9  04:31
            شماره پیگیری: 051008111160000000000000000802

            ارسال شده توسط همراه‌بانک قرض‌الحسنه مهر ایران
            https://qmehr724.com/
        """.trimIndent()

        val result = ReceiptOcrParser.parse(raw)

        assertEquals(520_000L, result.amountRials)
        assertEquals("051008111160000000000000000802", result.trackingCode)
        assertEquals(1405, result.date?.year)
        assertEquals(10, result.date?.month)
        assertEquals(9, result.date?.day)
        assertEquals("04:31", result.time)
    }

    @Test
    fun `still rejects 24-digit bare Shaba number in Shaba context`() {
        val raw = """
            مبلغ: 520,000 ریال
            شماره مرجع: شبا 120560081180001234567890
        """.trimIndent()

        val result = ReceiptOcrParser.parse(raw)

        assertEquals(520_000L, result.amountRials)
        assertNull(result.trackingCode)
    }
}
