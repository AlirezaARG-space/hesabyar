package ir.hesabyar.app.domain.sms

import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.ParsedTransaction
import ir.hesabyar.app.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsAccountRouterTest {

    private fun account(
        id: Long,
        bank: String = "بانک ملی ایران",
        card: String = "6037991234567890",
        sender: String? = null,
        active: Boolean = true,
    ) = Account(
        id = id,
        bankName = bank,
        cardNumber = card,
        smsSenderId = sender,
        colorHex = "#B71C1C",
        isActive = active,
    )

    private fun parsed(
        sender: String = "9830009417",
        bank: String? = "بانک ملی ایران",
        lastFour: String? = null,
    ) = ParsedTransaction(
        amountRials = 1_500_000L,
        type = TransactionType.EXPENSE,
        timestamp = 1_700_000_000_000L,
        bankName = bank,
        sender = sender,
        lastFour = lastFour,
        balanceRials = null,
        rawBody = "برداشت: 1,500,000 ریال",
        hash = "hash",
        confidence = 0.8f,
    )

    @Test
    fun `single active account is matched`() {
        val result = SmsAccountRouter.route(parsed(), listOf(account(1)))
        assertTrue(result is SmsAccountRouter.Result.Matched)
        assertEquals(1L, (result as SmsAccountRouter.Result.Matched).account.id)
    }

    @Test
    fun `sender id matches the right account`() {
        val accounts = listOf(
            account(1, card = "6037991111111111", sender = "9830009417"),
            account(2, card = "6104332222222222", sender = "9830001111", bank = "بانک ملت"),
        )
        val result = SmsAccountRouter.route(parsed(), accounts)
        assertEquals(1L, (result as SmsAccountRouter.Result.Matched).account.id)
    }

    @Test
    fun `last four digits disambiguate when sender is missing`() {
        val accounts = listOf(
            account(1, card = "6037991111111111"),
            account(2, card = "6037992222221234"),
        )
        val result = SmsAccountRouter.route(parsed(lastFour = "1234"), accounts)
        assertEquals(2L, (result as SmsAccountRouter.Result.Matched).account.id)
    }

    @Test
    fun `unique bank name is used when no other hint exists`() {
        val accounts = listOf(
            account(1, bank = "بانک ملی ایران"),
            account(2, bank = "بانک ملت", card = "6104332222222222"),
        )
        val result = SmsAccountRouter.route(parsed(), accounts)
        assertEquals(1L, (result as SmsAccountRouter.Result.Matched).account.id)
    }

    @Test
    fun `ambiguous accounts are not silently assigned`() {
        val accounts = listOf(
            account(1, card = "6037991111111111"),
            account(2, card = "6037992222222222"),
        )
        val result = SmsAccountRouter.route(parsed(lastFour = null), accounts)
        assertTrue(result is SmsAccountRouter.Result.Unassigned)
    }

    @Test
    fun `inactive accounts are ignored`() {
        val accounts = listOf(
            account(1, active = false),
            account(2, bank = "بانک ملت", card = "6104332222222222"),
        )
        val result = SmsAccountRouter.route(
            parsed(bank = "بانک ملت", sender = "9830001111"),
            accounts,
        )
        assertEquals(2L, (result as SmsAccountRouter.Result.Matched).account.id)
    }

    @Test
    fun `no active accounts returns unassigned`() {
        val result = SmsAccountRouter.route(parsed(), listOf(account(1, active = false)))
        assertTrue(result is SmsAccountRouter.Result.Unassigned)
    }

    @Test
    fun `sender match plus last four refines a shared sender`() {
        val accounts = listOf(
            account(1, card = "6037991111111111", sender = "9830009417"),
            account(2, card = "6037992222221234", sender = "9830009417"),
        )
        val result = SmsAccountRouter.route(parsed(lastFour = "1234"), accounts)
        assertEquals(2L, (result as SmsAccountRouter.Result.Matched).account.id)
    }
}
