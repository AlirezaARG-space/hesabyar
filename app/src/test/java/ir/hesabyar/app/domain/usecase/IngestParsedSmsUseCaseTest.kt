package ir.hesabyar.app.domain.usecase

import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.Category
import ir.hesabyar.app.domain.model.ParsedTransaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.testutil.FakeAccountRepository
import ir.hesabyar.app.testutil.FakeCategoryRepository
import ir.hesabyar.app.testutil.FakeDebtLinkRepository
import ir.hesabyar.app.testutil.FakePreferencesRepository
import ir.hesabyar.app.testutil.FakeReconciliationRepository
import ir.hesabyar.app.testutil.FakeSmsInboxRepository
import ir.hesabyar.app.testutil.FakeTransactionRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IngestParsedSmsUseCaseTest {

    private val melli = Account(
        id = 1L,
        bankName = "بانک ملی ایران",
        cardNumber = "6037991234567890",
        smsSenderIds = listOf("9830009417"),
        balanceRials = 10_000_000L,
        colorHex = "#B71C1C",
    )

    private fun parsed(
        amount: Long = 1_500_000L,
        balance: Long? = null,
        hash: String = "hash-1",
    ) = ParsedTransaction(
        amountRials = amount,
        type = TransactionType.EXPENSE,
        timestamp = 1_700_000_000_000L,
        bankName = "بانک ملی ایران",
        sender = "9830009417",
        lastFour = "7890",
        balanceRials = balance,
        rawBody = "برداشت: 1,500,000 ریال",
        hash = hash,
        confidence = 0.9f,
    )

    private data class Fixture(
        val useCase: IngestParsedSmsUseCase,
        val transactions: FakeTransactionRepository,
        val inbox: FakeSmsInboxRepository,
        val reconciliations: FakeReconciliationRepository,
        val accounts: FakeAccountRepository,
        val preferences: FakePreferencesRepository,
        val debtLinks: FakeDebtLinkRepository,
        val categories: FakeCategoryRepository,
    )

    private fun fixture(
        accounts: List<Account> = listOf(melli),
        categoryList: List<Category> = emptyList(),
    ): Fixture {
        val transactionRepository = FakeTransactionRepository()
        val inbox = FakeSmsInboxRepository()
        val reconciliations = FakeReconciliationRepository()
        val preferences = FakePreferencesRepository()
        val accountRepository = FakeAccountRepository(accounts)
        val debtLinks = FakeDebtLinkRepository()
        val categories = FakeCategoryRepository(categoryList)
        return Fixture(
            useCase = IngestParsedSmsUseCase(
                accountRepository = accountRepository,
                categoryRepository = categories,
                transactionRepository = transactionRepository,
                debtLinkRepository = debtLinks,
                smsInboxRepository = inbox,
                reconciliationRepository = reconciliations,
                preferencesRepository = preferences,
            ),
            transactions = transactionRepository,
            inbox = inbox,
            reconciliations = reconciliations,
            accounts = accountRepository,
            preferences = preferences,
            debtLinks = debtLinks,
            categories = categories,
        )
    }

    @Test
    fun `matched expense sms offers itself for automatic debt linking`() = runTest {
        val fixture = fixture()
        val parsed = parsed()
        fixture.useCase(parsed)

        val call = fixture.debtLinks.autoLinkCalls.single()
        val inserted = fixture.transactions.lastAdded!!
        assertEquals(inserted.id, call.transactionId)
        assertEquals(1L, call.accountId)
        assertEquals(parsed.rawBody, call.smsBody)
        assertEquals(TransactionType.EXPENSE, call.transactionType)
    }

    @Test
    fun `income sms is not offered for debt linking`() = runTest {
        val fixture = fixture()
        fixture.useCase(parsed().copy(type = TransactionType.INCOME, hash = "hash-income"))

        assertTrue(fixture.debtLinks.autoLinkCalls.isEmpty())
    }

    @Test
    fun `matched SMS inserts one non-manual transaction with its hash`() = runTest {
        val fixture = fixture()
        val result = fixture.useCase(parsed())

        assertTrue(result is SmsIngestResult.Inserted)
        val stored = fixture.transactions.lastAdded!!
        assertEquals(1L, stored.accountId)
        assertEquals(1_500_000L, stored.amountRials)
        assertEquals(TransactionType.EXPENSE, stored.type)
        assertEquals("hash-1", stored.rawSmsHash)
        assertFalse(stored.isManual)
    }

    @Test
    fun `matched SMS keeps the reported balance for month-end history`() = runTest {
        val fixture = fixture()
        fixture.useCase(parsed(balance = 8_500_000L))

        assertEquals(8_500_000L, fixture.transactions.lastAdded!!.balanceAfterRials)
    }

    @Test
    fun `duplicate SMS backfills a missing reported balance`() = runTest {
        val fixture = fixture()
        // Row imported by an older build that did not persist `مانده`.
        fixture.transactions.add(
            ir.hesabyar.app.domain.model.Transaction(
                accountId = 1L,
                type = TransactionType.EXPENSE,
                amountRials = 1_500_000L,
                timestamp = 1_700_000_000_000L,
                rawSmsHash = "hash-1",
                isManual = false,
            ),
        )

        val result = fixture.useCase(parsed(balance = 6_400_000L))

        assertTrue(result is SmsIngestResult.Duplicate)
        assertEquals(6_400_000L, fixture.transactions.getAll().single().balanceAfterRials)
    }

    @Test
    fun `duplicate SMS is not inserted twice`() = runTest {
        val fixture = fixture()
        fixture.useCase(parsed())
        val second = fixture.useCase(parsed())

        assertTrue(second is SmsIngestResult.Duplicate)
        assertEquals(1, fixture.transactions.count())
    }

    @Test
    fun `ambiguous SMS is queued for review`() = runTest {
        val second = melli.copy(id = 2L, cardNumber = "6037992222222222")
        val fixture = fixture(listOf(melli, second))
        val result = fixture.useCase(parsed().copy(lastFour = null))

        assertTrue(result is SmsIngestResult.Queued)
        assertEquals(1, fixture.inbox.stored().size)
        assertEquals(0, fixture.transactions.count())
    }

    @Test
    fun `rotated sender is routed by the account number suffix`() = runTest {
        val withAccountNumber = melli.copy(accountNumber = "1234567890")
        val fixture = fixture(listOf(withAccountNumber))
        val result = fixture.useCase(
            parsed().copy(sender = "9830077000", accountSuffix = "67890"),
        )

        assertTrue(result is SmsIngestResult.Inserted)
        assertEquals(1, fixture.transactions.count())
    }

    @Test
    fun `unknown sender is ignored and never stored`() = runTest {
        val fixture = fixture()
        val result = fixture.useCase(parsed().copy(sender = "9830001111"))

        assertTrue(result is SmsIngestResult.Ignored)
        assertEquals(0, fixture.inbox.stored().size)
        assertEquals(0, fixture.transactions.count())
        // The bank-like unknown sender is offered in Settings instead of being imported.
        assertEquals("9830001111", fixture.preferences.detectedSenders.value.single().sender)
    }

    @Test
    fun `personal message from an unknown sender is not suggested`() = runTest {
        val fixture = fixture()
        val result = fixture.useCase(
            parsed().copy(sender = "09121234567", bankName = null, balanceRials = 1L),
        )

        assertTrue(result is SmsIngestResult.Ignored)
        assertTrue(fixture.preferences.detectedSenders.value.isEmpty())
    }

    @Test
    fun `no accounts ignores the SMS`() = runTest {
        val fixture = fixture(emptyList())
        val result = fixture.useCase(parsed())

        assertTrue(result is SmsIngestResult.Ignored)
        assertEquals(0, fixture.inbox.stored().size)
    }

    @Test
    fun `unsigned transfer direction follows the bank balance delta`() = runTest {
        // Current balance 10,000,000; the bank reports 11,500,000 for a 1,500,000
        // transfer, so the money must have come in even though `انتقال` reads as outgoing.
        val fixture = fixture()
        val result = fixture.useCase(parsed(amount = 1_500_000L, balance = 11_500_000L))

        assertTrue(result is SmsIngestResult.Inserted)
        assertEquals(TransactionType.INCOME, fixture.transactions.lastAdded!!.type)
    }

    @Test
    fun `explicit sign wins over the balance delta`() = runTest {
        val fixture = fixture()
        val result = fixture.useCase(
            parsed(amount = 1_500_000L, balance = 11_500_000L).copy(signProvided = true),
        )

        assertTrue(result is SmsIngestResult.Inserted)
        assertEquals(TransactionType.EXPENSE, fixture.transactions.lastAdded!!.type)
    }

    @Test
    fun `reported balance mismatch is always applied with a resolved audit`() = runTest {
        val fixture = fixture()
        val result = fixture.useCase(parsed(balance = 99_000_000L))

        assertTrue(result is SmsIngestResult.Inserted)
        assertFalse((result as SmsIngestResult.Inserted).reconciliationQueued)
        assertEquals(99_000_000L, fixture.accounts.stored().single().balanceRials)
        // An audit row exists but is already resolved, so it is not pending review.
        val audit = fixture.reconciliations.stored().single()
        assertEquals("AUTO_APPLIED", audit.resolution)
        assertFalse(audit.isPending)
    }

    @Test
    fun `reported balance equal to local balance does not create a reconciliation`() = runTest {
        // The fake transaction repository does not apply balance deltas, so use the
        // account's stored balance as the reported balance.
        val fixture = fixture()
        val result = fixture.useCase(parsed(balance = 10_000_000L))

        assertTrue(result is SmsIngestResult.Inserted)
        assertFalse((result as SmsIngestResult.Inserted).reconciliationQueued)
        assertTrue(fixture.reconciliations.stored().isEmpty())
    }

    @Test
    fun `negative reported balance is applied to the account`() = runTest {
        val fixture = fixture()
        val result = fixture.useCase(parsed(amount = 12_000_000L, balance = -7_000_000L))

        assertTrue(result is SmsIngestResult.Inserted)
        assertEquals(-7_000_000L, fixture.transactions.lastAdded!!.balanceAfterRials)
        assertEquals(-7_000_000L, fixture.accounts.stored().single().balanceRials)
        val audit = fixture.reconciliations.stored().single()
        assertEquals(-7_000_000L, audit.parsedBalanceRials)
        assertEquals("AUTO_APPLIED", audit.resolution)
    }

    @Test
    fun `duplicate SMS still applies the latest reported balance`() = runTest {
        val fixture = fixture()
        // First import applied 55M.
        fixture.useCase(parsed(balance = 55_000_000L))
        assertEquals(55_000_000L, fixture.accounts.stored().single().balanceRials)

        // Re-sync recognises the duplicate but still trusts the newest `مانده`.
        val result = fixture.useCase(parsed(balance = 77_000_000L))

        assertTrue(result is SmsIngestResult.Duplicate)
        assertEquals(1, fixture.transactions.count())
        assertEquals(77_000_000L, fixture.accounts.stored().single().balanceRials)
    }

    @Test
    fun `duplicate SMS can move the balance back to a negative reported value`() = runTest {
        val fixture = fixture()
        fixture.useCase(parsed(balance = 5_000_000L))
        fixture.useCase(parsed(balance = -7_000_000L))

        assertEquals(-7_000_000L, fixture.accounts.stored().single().balanceRials)
    }

    @Test
    fun `non-positive amount is rejected`() = runTest {
        val fixture = fixture()
        val result = fixture.useCase(parsed(amount = 0L))
        assertTrue(result is SmsIngestResult.Rejected)
        assertEquals(0, fixture.transactions.count())
    }

    @Test
    fun `smart suggestion stores only the matching category id for online shopping`() = runTest {
        val online = Category(
            id = 30L,
            name = "خرید اینترنتی",
            iconName = "shopping_cart",
            type = TransactionType.EXPENSE,
        )
        val fixture = fixture(categoryList = listOf(online))
        val result = fixture.useCase(
            parsed().copy(
                rawBody = "خرید اینترنتی: 1,500,000 ریال",
                hash = "hash-online",
            ),
        )

        assertTrue(result is SmsIngestResult.Inserted)
        val stored = fixture.transactions.lastAdded!!
        assertEquals(30L, stored.suggestedCategoryId)
        assertFalse(stored.description.orEmpty().contains("خرید اینترنتی"))
        assertNull(stored.categoryId)
    }

    @Test
    fun `smart suggestion picks the card-to-card category matching the transaction type`() = runTest {
        val expense = Category(
            id = 31L,
            name = "کارت به کارت",
            iconName = "swap_horiz",
            type = TransactionType.EXPENSE,
        )
        val income = Category(
            id = 32L,
            name = "کارت به کارت",
            iconName = "swap_horiz",
            type = TransactionType.INCOME,
        )
        val fixture = fixture(categoryList = listOf(expense, income))
        fixture.useCase(
            parsed().copy(
                type = TransactionType.INCOME,
                rawBody = "واریز کارت به کارت 2,000,000 ریال",
                hash = "hash-c2c",
            ),
        )

        assertEquals(32L, fixture.transactions.lastAdded!!.suggestedCategoryId)
    }

    @Test
    fun `smart suggestion is null when the default category is absent`() = runTest {
        val fixture = fixture(categoryList = emptyList())
        fixture.useCase(
            parsed().copy(
                rawBody = "خرید اینترنتی: 1,500,000 ریال",
                hash = "hash-no-category",
            ),
        )

        assertNull(fixture.transactions.lastAdded!!.suggestedCategoryId)
    }
}
