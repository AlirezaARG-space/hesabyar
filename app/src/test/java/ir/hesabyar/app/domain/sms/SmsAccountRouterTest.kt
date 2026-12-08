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
        accountNumber: String? = null,
        senders: List<String> = emptyList(),
        active: Boolean = true,
    ) = Account(
        id = id,
        bankName = bank,
        cardNumber = card,
        accountNumber = accountNumber,
        smsSenderIds = senders,
        colorHex = "#B71C1C",
        isActive = active,
    )

    private fun parsed(
        sender: String = "9830009417",
        bank: String? = "بانک ملی ایران",
        lastFour: String? = null,
        accountSuffix: String? = null,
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
        accountSuffix = accountSuffix,
    )

    @Test
    fun `sender id routes to its account`() {
        val accounts = listOf(
            account(1, senders = listOf("09830009417")),
            account(2, bank = "بانک ملت", card = "6104332222222222", senders = listOf("9830001111")),
        )
        val result = SmsAccountRouter.route(parsed(), accounts)
        assertEquals(1L, (result as SmsAccountRouter.Result.Matched).account.id)
    }

    @Test
    fun `account with no sender ids is never matched`() {
        val accounts = listOf(account(1))
        assertTrue(SmsAccountRouter.route(parsed(), accounts) is SmsAccountRouter.Result.UnknownSender)
    }

    @Test
    fun `unknown sender is rejected even with a matching bank name`() {
        val accounts = listOf(account(1, senders = listOf("9830001111")))
        val result = SmsAccountRouter.route(parsed(), accounts)
        assertTrue(result is SmsAccountRouter.Result.UnknownSender)
    }

    @Test
    fun `matching last four disambiguates a shared sender`() {
        val accounts = listOf(
            account(1, card = "6037991111111111", senders = listOf("9830009417")),
            account(2, card = "6037992222221234", senders = listOf("9830009417")),
        )
        val result = SmsAccountRouter.route(parsed(lastFour = "1234"), accounts)
        assertEquals(2L, (result as SmsAccountRouter.Result.Matched).account.id)
    }

    @Test
    fun `account number suffix disambiguates a shared sender`() {
        val accounts = listOf(
            account(1, card = "6037991111111111", accountNumber = "1111123456", senders = listOf("9830009417")),
            account(2, card = "6037992222222222", accountNumber = "2222267890", senders = listOf("9830009417")),
        )
        val result = SmsAccountRouter.route(parsed(accountSuffix = "67890"), accounts)
        assertEquals(2L, (result as SmsAccountRouter.Result.Matched).account.id)
    }

    @Test
    fun `rotated sender is routed by account suffix when the message is bank-like`() {
        val accounts = listOf(account(1, accountNumber = "1234567890"))
        val result = SmsAccountRouter.route(
            parsed(sender = "9830077000", accountSuffix = "67890"),
            accounts,
        )
        assertEquals(1L, (result as SmsAccountRouter.Result.Matched).account.id)
    }

    @Test
    fun `personal message with an account suffix but no bank identity stays unknown`() {
        val accounts = listOf(account(1, accountNumber = "1234567890"))
        val result = SmsAccountRouter.route(
            parsed(sender = "09121234567", bank = null, accountSuffix = "67890"),
            accounts,
        )
        assertTrue(result is SmsAccountRouter.Result.UnknownSender)
    }

    @Test
    fun `suffix shorter than five digits does not open the fallback`() {
        val accounts = listOf(account(1, accountNumber = "1234567890"))
        val result = SmsAccountRouter.route(
            parsed(sender = "9830077000", accountSuffix = "7890"),
            accounts,
        )
        assertTrue(result is SmsAccountRouter.Result.UnknownSender)
    }

    @Test
    fun `shared sender without last four is ambiguous`() {
        val accounts = listOf(
            account(1, card = "6037991111111111", senders = listOf("9830009417")),
            account(2, card = "6037992222222222", senders = listOf("9830009417")),
        )
        val result = SmsAccountRouter.route(parsed(lastFour = null), accounts)
        assertTrue(result is SmsAccountRouter.Result.Ambiguous)
        assertEquals(2, (result as SmsAccountRouter.Result.Ambiguous).candidates.size)
    }

    @Test
    fun `inactive account does not claim its sender`() {
        val accounts = listOf(
            account(1, senders = listOf("9830009417"), active = false),
            account(2, bank = "بانک ملت", card = "6104332222222222", senders = listOf("9830001111")),
        )
        val result = SmsAccountRouter.route(parsed(), accounts)
        assertTrue(result is SmsAccountRouter.Result.UnknownSender)
    }

    @Test
    fun `no active accounts returns no accounts`() {
        val result = SmsAccountRouter.route(parsed(), listOf(account(1, active = false)))
        assertTrue(result is SmsAccountRouter.Result.NoAccounts)
    }

    @Test
    fun `several sender ids on one account all route to it`() {
        val accounts = listOf(account(1, senders = listOf("9830001111", "09830009417")))
        val result = SmsAccountRouter.route(parsed(sender = "09830009417"), accounts)
        assertEquals(1L, (result as SmsAccountRouter.Result.Matched).account.id)
    }
}
