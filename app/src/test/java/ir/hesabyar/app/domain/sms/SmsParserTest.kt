package ir.hesabyar.app.domain.sms

import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.util.JalaliDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class SmsParserTest {

    private val receivedAt = 1_731_000_000_000L

    // ---------------------------------------------------------- PRD samples

    @Test
    fun `PRD sample 1 - Bank Melli withdrawal`() {
        val body = """
            بانک ملی ایران
            برداشت: 1,500,000 ریال
            حساب: 0105...89
            مانده: 45,200,000 ریال
            1403/08/12 14:30
        """.trimIndent()

        val parsed = SmsParser.parse("9830009417", body, receivedAt)

        assertNotNull(parsed)
        parsed!!
        assertEquals(1_500_000L, parsed.amountRials)
        assertEquals(TransactionType.EXPENSE, parsed.type)
        assertEquals(45_200_000L, parsed.balanceRials)
        assertEquals("بانک ملی ایران", parsed.bankName)
        assertEquals("89", parsed.lastFour)
        val date = JalaliDate.fromEpochMillis(parsed.timestamp)
        assertEquals(1403, date.year)
        assertEquals(8, date.month)
        assertEquals(12, date.day)
        val hour = Instant.ofEpochMilli(parsed.timestamp).atZone(ZoneId.systemDefault()).hour
        assertEquals(14, hour)
    }

    @Test
    fun `PRD sample 2 - Bank Mellat deposit`() {
        val body = """
            بانک ملت
            واریز مبلغ 25,000,000 ریال به حساب 123456
            مانده: 70,200,000 ریال
        """.trimIndent()

        val parsed = SmsParser.parse("9830001111", body, receivedAt)

        assertNotNull(parsed)
        parsed!!
        assertEquals(25_000_000L, parsed.amountRials)
        assertEquals(TransactionType.INCOME, parsed.type)
        assertEquals(70_200_000L, parsed.balanceRials)
        assertEquals("بانک ملت", parsed.bankName)
        assertEquals("3456", parsed.lastFour)
    }

    @Test
    fun `PRD sample 3 - BluBank purchase in Toman`() {
        val body = """
            خرید 350,000 تومان از فروشگاه افق کوروش
            مانده: 12,400,000 تومان
        """.trimIndent()

        val parsed = SmsParser.parse("9830003333", body, receivedAt)

        assertNotNull(parsed)
        parsed!!
        assertEquals(3_500_000L, parsed.amountRials)
        assertEquals(TransactionType.EXPENSE, parsed.type)
        assertEquals(124_000_000L, parsed.balanceRials)
        assertEquals("بلوبانک", parsed.bankName)
    }

    @Test
    fun `PRD sample 4 - Persian digits and mixed transfer`() {
        val body = "انتقال وجه: ۲,۰۰۰,۰۰۰ ریال کسر شد. موجودی: ۱۰,۰۰۰,۰۰۰ ریال"

        val parsed = SmsParser.parse("1000", body, receivedAt)

        assertNotNull(parsed)
        parsed!!
        assertEquals(2_000_000L, parsed.amountRials)
        assertEquals(TransactionType.EXPENSE, parsed.type)
        assertEquals(10_000_000L, parsed.balanceRials)
        assertNull(parsed.bankName)
    }

    // ------------------------------------------------ negative (overdraft) balance

    @Test
    fun `negative balance with a leading minus is parsed without touching the amount`() {
        val body = """
            بانک ملی ایران
            برداشت: 12,000,000 ریال
            مانده: -7,000,000 ریال
        """.trimIndent()

        val parsed = SmsParser.parse("9830009417", body, receivedAt)!!

        assertEquals(12_000_000L, parsed.amountRials)
        assertEquals(TransactionType.EXPENSE, parsed.type)
        assertEquals(-7_000_000L, parsed.balanceRials)
    }

    @Test
    fun `negative balance with a trailing minus is parsed`() {
        val body = "خرید 350,000 تومان\nمانده: 70,000,000- ریال"
        val parsed = SmsParser.parse("9830003333", body, receivedAt)!!

        assertEquals(3_500_000L, parsed.amountRials)
        assertEquals(-70_000_000L, parsed.balanceRials)
    }

    @Test
    fun `negative Toman balance with Persian digits and unicode minus is parsed`() {
        val body = "برداشت: ۲,۰۰۰,۰۰۰ ریال\nموجودی: −۷,۰۰۰,۰۰۰ ریال"
        val parsed = SmsParser.parse("1000", body, receivedAt)!!

        assertEquals(2_000_000L, parsed.amountRials)
        assertEquals(-7_000_000L, parsed.balanceRials)
    }

    @Test
    fun `negative bare Rial balance is parsed`() {
        val body = "بانک ملی ایران\nبرداشت: 1,500,000 ریال\nمانده: -7,000,000"
        val parsed = SmsParser.parse("9830009417", body, receivedAt)!!

        assertEquals(1_500_000L, parsed.amountRials)
        assertEquals(-7_000_000L, parsed.balanceRials)
    }

    @Test
    fun `zero reported balance is parsed`() {
        val body = "برداشت: 1,500,000 ریال\nمانده: 0 ریال"
        val parsed = SmsParser.parse("1000", body, receivedAt)!!

        assertEquals(0L, parsed.balanceRials)
    }

    // ------------------------------------------------------- amount handling

    @Test
    fun `message without amount is ignored`() {
        assertNull(SmsParser.parse("1000", "برداشت از حساب شما انجام شد.", receivedAt))
    }

    @Test
    fun `zero amount is ignored`() {
        assertNull(SmsParser.parse("1000", "برداشت: 0 ریال", receivedAt))
    }

    @Test
    fun `negative amount is ignored`() {
        assertNull(SmsParser.parse("1000", "برداشت: -1,500,000 ریال", receivedAt))
    }

    @Test
    fun `overflowing amount is ignored`() {
        assertNull(SmsParser.parse("1000", "برداشت: 999999999999999999999 ریال", receivedAt))
    }

    @Test
    fun `multiple amounts choose the labelled transaction amount`() {
        val body = "خرید 350,000 تومان کارمزد 5,000 ریال مانده 12,400,000 تومان"
        val parsed = SmsParser.parse("1000", body, receivedAt)!!
        assertEquals(3_500_000L, parsed.amountRials)
        assertEquals(124_000_000L, parsed.balanceRials)
    }

    @Test
    fun `balance-only message is ignored`() {
        assertNull(SmsParser.parse("1000", "موجودی: 10,000,000 ریال", receivedAt))
    }

    @Test
    fun `toman amount is multiplied by ten`() {
        val parsed = SmsParser.parse("1000", "خرید 350,000 تومان", receivedAt)!!
        assertEquals(3_500_000L, parsed.amountRials)
    }

    @Test
    fun `rial amount is kept as-is`() {
        val parsed = SmsParser.parse("1000", "خرید 350,000 ریال", receivedAt)!!
        assertEquals(350_000L, parsed.amountRials)
    }

    @Test
    fun `amount before the label is still detected`() {
        val parsed = SmsParser.parse("1000", "25,000,000 ریال واریز شد", receivedAt)!!
        assertEquals(25_000_000L, parsed.amountRials)
        assertEquals(TransactionType.INCOME, parsed.type)
    }

    @Test
    fun `amount without a currency unit defaults to rials`() {
        val body = "برداشت: 1,500,000\nشماره حساب: 1234567890\n1403/08/12 14:30"
        val parsed = SmsParser.parse("1000", body, receivedAt)!!
        assertEquals(1_500_000L, parsed.amountRials)
        assertEquals(TransactionType.EXPENSE, parsed.type)
        assertEquals("67890", parsed.accountSuffix)
    }

    // ------------------------------------------------------------ type rules

    @Test
    fun `increase balance is income`() {
        val parsed = SmsParser.parse("1000", "افزایش موجودی: 500,000 ریال", receivedAt)!!
        assertEquals(TransactionType.INCOME, parsed.type)
        assertEquals(500_000L, parsed.amountRials)
        assertNull(parsed.balanceRials)
    }

    @Test
    fun `profit is income`() {
        val parsed = SmsParser.parse("1000", "سود سپرده: 1,200,000 ریال", receivedAt)!!
        assertEquals(TransactionType.INCOME, parsed.type)
    }

    @Test
    fun `bill payment is expense`() {
        val parsed = SmsParser.parse("1000", "پرداخت قبض: 2,000,000 ریال", receivedAt)!!
        assertEquals(TransactionType.EXPENSE, parsed.type)
    }

    @Test
    fun `plain transfer keyword is expense`() {
        val parsed = SmsParser.parse("1000", "انتقال 2,000,000 ریال", receivedAt)!!
        assertEquals(TransactionType.EXPENSE, parsed.type)
        assertEquals(2_000_000L, parsed.amountRials)
    }

    @Test
    fun `transfer to the account is income`() {
        val parsed = SmsParser.parse("1000", "انتقال به حساب شما: 2,000,000 ریال", receivedAt)!!
        assertEquals(TransactionType.INCOME, parsed.type)
    }

    @Test
    fun `mobile charge purchase is expense`() {
        val parsed = SmsParser.parse("1000", "خرید شارژ 500,000 ریال", receivedAt)!!
        assertEquals(TransactionType.EXPENSE, parsed.type)
    }

    @Test
    fun `message with amount but no direction is ignored`() {
        assertNull(SmsParser.parse("1000", "مبلغ 1,500,000 ریال", receivedAt))
    }

    @Test
    fun `promotional SMS is ignored`() {
        val body = "تخفیف ویژه خرید 350,000 تومان فقط امروز"
        assertNull(SmsParser.parse("1000", body, receivedAt))
    }

    @Test
    fun `OTP SMS is ignored`() {
        val body = "رمز پویا: 12345 مبلغ 1,500,000 ریال"
        assertNull(SmsParser.parse("1000", body, receivedAt))
    }

    // ------------------------------------------------------- text normalising

    @Test
    fun `Arabic yeh and kaf are normalised`() {
        val body = "بانك ملي ايران\nبرداشت: 1,500,000 ريال"
        val parsed = SmsParser.parse("1000", body, receivedAt)!!
        assertEquals("بانک ملی ایران", parsed.bankName)
        assertEquals(1_500_000L, parsed.amountRials)
    }

    @Test
    fun `ZWNJ and bidi marks do not break parsing`() {
        val body = "برداشت: 1,500,000 ریال\u200C\nمانده: 2,000,000 ریال\u200F"
        val parsed = SmsParser.parse("1000", body, receivedAt)!!
        assertEquals(1_500_000L, parsed.amountRials)
        assertEquals(2_000_000L, parsed.balanceRials)
    }

    @Test
    fun `English digits parse`() {
        val parsed = SmsParser.parse("1000", "برداشت: 1,500,000 ریال", receivedAt)!!
        assertEquals(1_500_000L, parsed.amountRials)
    }

    // --------------------------------------------------------------- routing

    @Test
    fun `sender catalogue identifies Bank Melli`() {
        val parsed = SmsParser.parse("9830009417", "برداشت: 1,500,000 ریال", receivedAt)!!
        assertEquals("بانک ملی ایران", parsed.bankName)
    }

    @Test
    fun `unknown sender still parses with a null bank`() {
        val parsed = SmsParser.parse("+989121234567", "برداشت: 1,500,000 ریال", receivedAt)!!
        assertNull(parsed.bankName)
    }

    @Test
    fun `masked card number provides last four digits`() {
        val body = "خرید 100,000 ریال\nکارت 6104 **** **** 1234"
        val parsed = SmsParser.parse("1000", body, receivedAt)!!
        assertEquals("1234", parsed.lastFour)
    }

    @Test
    fun `account number provides last four digits`() {
        val body = "واریز مبلغ 25,000,000 ریال به حساب 123456"
        val parsed = SmsParser.parse("1000", body, receivedAt)!!
        assertEquals("3456", parsed.lastFour)
    }

    @Test
    fun `account number provides last five digits`() {
        val body = "برداشت: 1,500,000 ریال\nشماره حساب: 1234567890"
        val parsed = SmsParser.parse("1000", body, receivedAt)!!
        assertEquals("67890", parsed.accountSuffix)
    }

    @Test
    fun `spaced account number provides last five digits`() {
        val body = "خرید 100,000 ریال\nشماره حساب: 123 456 7890"
        val parsed = SmsParser.parse("1000", body, receivedAt)!!
        assertEquals("67890", parsed.accountSuffix)
    }

    @Test
    fun `account number grouped with mixed space lengths parses`() {
        val body = "خرید 25,000 ریال\nشماره حساب: 12 345 67890"
        val parsed = SmsParser.parse("1000", body, receivedAt)!!
        assertEquals("67890", parsed.accountSuffix)
    }

    @Test
    fun `balance amount is not mistaken for the account number`() {
        val body = "برداشت: 1,500,000 ریال\nموجودی حساب: 9,900,000 ریال"
        val parsed = SmsParser.parse("1000", body, receivedAt)!!
        assertNull(parsed.accountSuffix)
    }

    // ----------------------------------------------------------------- dates

    @Test
    fun `missing date falls back to receive time`() {
        val parsed = SmsParser.parse("1000", "برداشت: 1,500,000 ریال", receivedAt)!!
        assertEquals(receivedAt, parsed.timestamp)
    }

    @Test
    fun `invalid Jalali date falls back to receive time`() {
        val body = "برداشت: 1,500,000 ریال\n1403/13/40 99:99"
        val parsed = SmsParser.parse("1000", body, receivedAt)!!
        assertEquals(receivedAt, parsed.timestamp)
    }

    @Test
    fun `Jalali date with dashes parses`() {
        val body = "برداشت: 1,500,000 ریال\n1403-08-12 09:05"
        val parsed = SmsParser.parse("1000", body, receivedAt)!!
        val date = JalaliDate.fromEpochMillis(parsed.timestamp)
        assertEquals(1403, date.year)
        assertEquals(8, date.month)
        assertEquals(12, date.day)
    }

    @Test
    fun `date followed by saat keyword still reads the time`() {
        val body = "برداشت: 1,500,000 ریال\n1403/08/12 ساعت 14:30"
        val parsed = SmsParser.parse("1000", body, receivedAt)!!
        val hour = Instant.ofEpochMilli(parsed.timestamp).atZone(ZoneId.systemDefault()).hour
        assertEquals(14, hour)
    }

    @Test
    fun `dash separated date and time parse`() {
        val body = "برداشت: 1,500,000 ریال\n1403/08/12-09:05"
        val parsed = SmsParser.parse("1000", body, receivedAt)!!
        val hour = Instant.ofEpochMilli(parsed.timestamp).atZone(ZoneId.systemDefault()).hour
        assertEquals(9, hour)
    }

    @Test
    fun `two digit Jalali year parses as 1400s`() {
        val body = "برداشت: 1,500,000 ریال\n03/08/12 09:05"
        val parsed = SmsParser.parse("1000", body, receivedAt)!!
        val date = JalaliDate.fromEpochMillis(parsed.timestamp)
        assertEquals(1403, date.year)
        assertEquals(8, date.month)
        assertEquals(12, date.day)
    }

    @Test
    fun `time on the next line is still used`() {
        val body = "برداشت: 1,500,000 ریال\n1403/08/12\nساعت 21:15"
        val parsed = SmsParser.parse("1000", body, receivedAt)!!
        val hour = Instant.ofEpochMilli(parsed.timestamp).atZone(ZoneId.systemDefault()).hour
        assertEquals(21, hour)
    }

    // ------------------------------------------------------------ dedupe hash

    @Test
    fun `same message in the same minute has the same hash`() {
        val body = "برداشت: 1,500,000 ریال"
        val first = SmsParser.parse("1000", body, 1_000_000L)!!
        val second = SmsParser.parse("1000", body, 1_010_000L)!!
        assertEquals(first.hash, second.hash)
    }

    @Test
    fun `different senders produce different hashes`() {
        val body = "برداشت: 1,500,000 ریال"
        val first = SmsParser.parse("1000", body, receivedAt)!!
        val second = SmsParser.parse("2000", body, receivedAt)!!
        assertTrue(first.hash != second.hash)
    }

    @Test
    fun `confidence stays within zero and one`() {
        val parsed = SmsParser.parse("1000", "برداشت: 1,500,000 ریال", receivedAt)!!
        assertTrue(parsed.confidence in 0f..1f)
    }

    // ------------------------------------------------- real-world format extras

    @Test
    fun `melli withdrawal with trailing minus is an expense`() {
        val body = """
            بانك ملي ايران
            برداشت:1,234,000-
            حساب:54321
            مانده:45,678,900
            0916-22:33
        """.trimIndent()

        val parsed = SmsParser.parse("09830009417", body, receivedAt)!!

        assertEquals(1_234_000L, parsed.amountRials)
        assertEquals(TransactionType.EXPENSE, parsed.type)
        assertEquals(45_678_900L, parsed.balanceRials)
        assertEquals("54321", parsed.accountSuffix)
        val date = JalaliDate.fromEpochMillis(parsed.timestamp)
        assertEquals(9, date.month)
        assertEquals(16, date.day)
        val time = Instant.ofEpochMilli(parsed.timestamp).atZone(ZoneId.systemDefault())
        assertEquals(22, time.hour)
        assertEquals(33, time.minute)
    }

    @Test
    fun `melli transfer with trailing plus is income`() {
        val body = """
            بانك ملي ايران
            انتقال:3,210,000+
            حساب:54321
            مانده:7,654,321
            0917-09:58
        """.trimIndent()

        val parsed = SmsParser.parse("09830009417", body, receivedAt)!!

        assertEquals(3_210_000L, parsed.amountRials)
        assertEquals(TransactionType.INCOME, parsed.type)
        assertEquals(7_654_321L, parsed.balanceRials)
        assertEquals("54321", parsed.accountSuffix)
        val date = JalaliDate.fromEpochMillis(parsed.timestamp)
        assertEquals(9, date.month)
        assertEquals(17, date.day)
        val time = Instant.ofEpochMilli(parsed.timestamp).atZone(ZoneId.systemDefault())
        assertEquals(9, time.hour)
        assertEquals(58, time.minute)
    }

    @Test
    fun `trailing sign decides direction for currency amounts too`() {
        val expense = SmsParser.parse("1000", "برداشت: 1,500,000 ریال-", receivedAt)!!
        assertEquals(TransactionType.EXPENSE, expense.type)
        val income = SmsParser.parse("1000", "انتقال: 1,500,000 ریال+", receivedAt)!!
        assertEquals(TransactionType.INCOME, income.type)
    }

    @Test
    fun `paylink label with trailing plus parses as income`() {
        val body = """
            بانك ملي ايران
            حواله پل:1,250,000+
            حساب:54321
            مانده:4,500,000
            0905-21:35
        """.trimIndent()

        val parsed = SmsParser.parse("09830009417", body, receivedAt)!!

        assertEquals(1_250_000L, parsed.amountRials)
        assertEquals(TransactionType.INCOME, parsed.type)
        assertEquals(4_500_000L, parsed.balanceRials)
        assertTrue(parsed.signProvided)
    }

    @Test
    fun `internal transfer label with trailing plus parses as income`() {
        val body = "بانك ملي ايران\nانتقالي:2,000,000+\nحساب:54321\nمانده:12,000,000\n0917-06:35"

        val parsed = SmsParser.parse("09830009417", body, receivedAt)!!

        assertEquals(2_000_000L, parsed.amountRials)
        assertEquals(TransactionType.INCOME, parsed.type)
    }

    @Test
    fun `online purchase label without spaces parses as expense`() {
        val body = "بانك ملي ايران\nخريداينترنتي:3,400,000-\nحساب:54321\nمانده:8,600,000\n0917-06:49"

        val parsed = SmsParser.parse("09830009417", body, receivedAt)!!

        assertEquals(3_400_000L, parsed.amountRials)
        assertEquals(TransactionType.EXPENSE, parsed.type)
        assertEquals(8_600_000L, parsed.balanceRials)
    }

    @Test
    fun `unknown label with a trailing sign still parses`() {
        val body = "بانك ملي ايران\nحواله جديد:12,000,000-\nحساب:54321\nمانده:8,000,000\n0905-10:00"

        val parsed = SmsParser.parse("09830009417", body, receivedAt)!!

        assertEquals(12_000_000L, parsed.amountRials)
        assertEquals(TransactionType.EXPENSE, parsed.type)
        assertTrue(parsed.signProvided)
    }

    @Test
    fun `charge purchase label parses as expense`() {
        val body = "بانك ملي ايران\nخريد شارژ:789,000-\nحساب:54321\nمانده:5,432,100\n0612-01:10"

        val parsed = SmsParser.parse("09830009417", body, receivedAt)!!

        assertEquals(789_000L, parsed.amountRials)
        assertEquals(TransactionType.EXPENSE, parsed.type)
        assertTrue(parsed.signProvided)
    }

    @Test
    fun `date dash is never read as a signed amount`() {
        val body = "بانك ملي ايران\nمانده:8,765,432\n0917-09:58"

        assertNull(SmsParser.parse("09830009417", body, receivedAt))
    }

    @Test
    fun `dot thousands separators parse`() {
        val body = "برداشت: 1.500.000 ریال\nمانده: 45.200.000 ریال"
        val parsed = SmsParser.parse("1000", body, receivedAt)!!
        assertEquals(1_500_000L, parsed.amountRials)
        assertEquals(45_200_000L, parsed.balanceRials)
    }

    @Test
    fun `available balance wording parses`() {
        val body = "واریز 2,000,000 ریال\nموجودی قابل برداشت: 12,000,000 ریال"
        val parsed = SmsParser.parse("1000", body, receivedAt)!!
        assertEquals(2_000_000L, parsed.amountRials)
        assertEquals(12_000_000L, parsed.balanceRials)
        assertEquals(TransactionType.INCOME, parsed.type)
    }

    @Test
    fun `salary deposit is detected as income`() {
        val body = "واریز حقوق 35,000,000 ریال به حساب شما"
        val parsed = SmsParser.parse("1000", body, receivedAt)!!
        assertEquals(TransactionType.INCOME, parsed.type)
        assertEquals(35_000_000L, parsed.amountRials)
    }

    @Test
    fun `masked card with dashes provides last four digits`() {
        val body = "خرید 100,000 ریال\nکارت 6104-****-1234"
        val parsed = SmsParser.parse("1000", body, receivedAt)!!
        assertEquals("1234", parsed.lastFour)
    }

    @Test
    fun `withdrawal with amount after verb parses as expense`() {
        val body = "از حساب شما 250,000 ریال برداشت شد"
        val parsed = SmsParser.parse("1000", body, receivedAt)!!
        assertEquals(250_000L, parsed.amountRials)
        assertEquals(TransactionType.EXPENSE, parsed.type)
    }

    @Test
    fun `tab-separated fields parse`() {
        val body = "خرید\t350,000 ریال\tمانده\t1,000,000 ریال"
        val parsed = SmsParser.parse("1000", body, receivedAt)!!
        assertEquals(350_000L, parsed.amountRials)
        assertEquals(1_000_000L, parsed.balanceRials)
    }
}
