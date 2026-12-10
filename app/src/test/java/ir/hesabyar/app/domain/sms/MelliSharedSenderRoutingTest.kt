package ir.hesabyar.app.domain.sms

import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Bank Melli SMS only carry the last five digits of `شماره حساب` — no card number — while every
 * Melli card of one user shares the same sender ID. This suite feeds real-shaped bodies through
 * the parser **and** the router, because the device check in 0.6.8 relies on the two working
 * together: the parser must keep the account suffix and the router must use it to pick the card.
 */
class MelliSharedSenderRoutingTest {

    private val receivedAt = 1_796_945_000_000L
    private val inboxSender = "9830009417"

    private fun card(id: Long, cardNumber: String, accountSuffix: String) = Account(
        id = id,
        bankName = "بانک ملی ایران",
        cardNumber = cardNumber,
        accountNumber = accountSuffix,
        smsSenderIds = listOf("09830009417"),
        colorHex = "#B71C1C",
    )

    private val cards = listOf(
        card(1, "6037997225264663", "54321"),
        card(2, "6037991234563489", "54322"),
        card(3, "6037999876545127", "54323"),
    )

    private fun melliBody(
        direction: String,
        amount: String,
        suffix: String,
        balance: String,
    ) = """
        بانك ملي ايران
        $direction:$amount
        شماره حساب:$suffix
        مانده:$balance
        0920-03:05
    """.trimIndent()

    @Test
    fun `income with only an account suffix is routed to its own card`() {
        val parsed = SmsParser.parse(
            inboxSender,
            melliBody("انتقال", "2,500,000+", "54322", "5,500,000"),
            receivedAt,
        ) ?: error("Melli deposit should parse")

        assertEquals(2_500_000L, parsed.amountRials)
        assertEquals(TransactionType.INCOME, parsed.type)
        assertEquals("54322", parsed.accountSuffix)
        assertEquals(5_500_000L, parsed.balanceRials)

        val result = SmsAccountRouter.route(parsed, cards)
        assertEquals(2L, (result as SmsAccountRouter.Result.Matched).account.id)
    }

    @Test
    fun `expense with only an account suffix is routed to its own card`() {
        val parsed = SmsParser.parse(
            inboxSender,
            melliBody("برداشت", "1,000,000-", "54323", "6,500,000"),
            receivedAt,
        ) ?: error("Melli withdrawal should parse")

        assertEquals(1_000_000L, parsed.amountRials)
        assertEquals(TransactionType.EXPENSE, parsed.type)
        assertEquals("54323", parsed.accountSuffix)
        assertEquals(6_500_000L, parsed.balanceRials)

        val result = SmsAccountRouter.route(parsed, cards)
        assertEquals(3L, (result as SmsAccountRouter.Result.Matched).account.id)
    }

    @Test
    fun `the first card is chosen when its account suffix appears`() {
        val parsed = SmsParser.parse(
            inboxSender,
            melliBody("برداشت", "700,000-", "54321", "1,599,000"),
            receivedAt,
        ) ?: error("Melli withdrawal should parse")

        val result = SmsAccountRouter.route(parsed, cards)
        assertEquals(1L, (result as SmsAccountRouter.Result.Matched).account.id)
    }

    @Test
    fun `an account suffix that matches no card is queued instead of guessed`() {
        val parsed = SmsParser.parse(
            inboxSender,
            melliBody("برداشت", "700,000-", "87007", "1,599,000"),
            receivedAt,
        ) ?: error("Melli withdrawal should parse")

        val result = SmsAccountRouter.route(parsed, cards)
        assertTrue(result is SmsAccountRouter.Result.Ambiguous)
        assertEquals(3, (result as SmsAccountRouter.Result.Ambiguous).candidates.size)
    }
}
