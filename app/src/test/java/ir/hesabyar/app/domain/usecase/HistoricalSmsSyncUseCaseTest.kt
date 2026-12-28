package ir.hesabyar.app.domain.usecase

import ir.hesabyar.app.data.sms.InboxSms
import ir.hesabyar.app.data.sms.SmsInboxSource
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.testutil.FakeAccountRepository
import ir.hesabyar.app.testutil.FakeCategoryRepository
import ir.hesabyar.app.testutil.FakeDebtLinkRepository
import ir.hesabyar.app.testutil.FakePreferencesRepository
import ir.hesabyar.app.testutil.FakeReconciliationRepository
import ir.hesabyar.app.testutil.FakeSmsInboxRepository
import ir.hesabyar.app.testutil.FakeTransactionRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoricalSmsSyncUseCaseTest {

    private val account = Account(
        id = 1L,
        bankName = "بانک ملی ایران",
        cardNumber = "6037991234567890",
        accountNumber = "54321",
        smsSenderIds = listOf("9830009417", "9830001234"),
        colorHex = "#B71C1C",
    )

    /** Mimics the reader: every message in range, oldest first, with no cap. */
    private class FakeSource(private val messages: List<InboxSms>) : SmsInboxSource {
        var fromTimestamp: Long? = null
        var toTimestamp: Long? = null

        override suspend fun read(fromTimestamp: Long, toTimestamp: Long): List<InboxSms> {
            this.fromTimestamp = fromTimestamp
            this.toTimestamp = toTimestamp
            return messages
                .filter { it.date in fromTimestamp..toTimestamp }
                .sortedBy { it.date }
        }
    }

    private data class Fixture(
        val useCase: HistoricalSmsSyncUseCase,
        val source: FakeSource,
        val transactions: FakeTransactionRepository,
        val accounts: FakeAccountRepository,
    )

    private fun fixture(messages: List<InboxSms>): Fixture {
        val accounts = FakeAccountRepository(listOf(account))
        val transactions = FakeTransactionRepository()
        val preferences = FakePreferencesRepository()
        val source = FakeSource(messages)
        val useCase = HistoricalSmsSyncUseCase(
            reader = source,
            ingest = IngestParsedSmsUseCase(
                accountRepository = accounts,
                categoryRepository = FakeCategoryRepository(),
                transactionRepository = transactions,
                debtLinkRepository = FakeDebtLinkRepository(),
                smsInboxRepository = FakeSmsInboxRepository(),
                reconciliationRepository = FakeReconciliationRepository(),
                preferencesRepository = preferences,
            ),
        )
        return Fixture(useCase, source, transactions, accounts)
    }

    @Test
    fun `imports every registered sender from the first message onwards`() = runTest {
        val fixture = fixture(
            listOf(
                InboxSms("9830009417", "واریز: 2,000,000 ریال", 1_500_000_000_000L),
                InboxSms("9830001234", "برداشت: 500,000 ریال", 1_600_000_000_000L),
                InboxSms("9830009417", "رمز پویا: 123456", 1_650_000_000_000L),
            ),
        )

        val summary = fixture.useCase(nowMillis = 2_000_000_000_000L)

        assertEquals(0L, fixture.source.fromTimestamp)
        assertEquals(2_000_000_000_000L + 5L * 60L * 1000L, fixture.source.toTimestamp)
        assertEquals(3, summary.scanned)
        assertEquals(2, summary.inserted)
        assertEquals(0, summary.ignored)
        assertEquals(1, summary.unparsed)
        assertEquals(1_500_000_000_000L, summary.oldestScannedAt)
        assertEquals(1_500_000_000_000L, summary.oldestInsertedAt)
        assertEquals(2, fixture.transactions.count())
    }

    @Test
    fun `the import keeps every message when the inbox holds more than five thousand`() = runTest {
        val messages = (0 until 5_100).map { index ->
            InboxSms(
                address = "9830009417",
                body = "برداشت: 1,000 ریال",
                date = 1_500_000_000_000L + index * 60_000L,
            )
        }
        val fixture = fixture(messages)

        val summary = fixture.useCase(nowMillis = 2_000_000_000_000L)

        assertEquals(5_100, summary.scanned)
        assertEquals(5_100, summary.inserted)
        assertEquals(5_100, fixture.transactions.count())
    }

    @Test
    fun `an older ignored sender is reported separately from the oldest imported row`() = runTest {
        val fixture = fixture(
            listOf(
                InboxSms("10009999", "واریز: 2,000,000 ریال", 1_400_000_000_000L),
                InboxSms("9830009417", "برداشت: 500,000 ریال", 1_600_000_000_000L),
            ),
        )

        val summary = fixture.useCase(nowMillis = 2_000_000_000_000L)

        assertEquals(2, summary.scanned)
        assertEquals(1, summary.inserted)
        assertEquals(1, summary.ignored)
        assertEquals(0, summary.unparsed)
        assertEquals(1_400_000_000_000L, summary.oldestScannedAt)
        assertEquals(1_600_000_000_000L, summary.oldestInsertedAt)
    }

    @Test
    fun `the newest reported balance wins after the oldest-first import`() = runTest {
        val fixture = fixture(
            listOf(
                InboxSms(
                    "9830009417",
                    "واریز: 1,000,000 ریال مانده: 5,000,000 ریال",
                    1_500_000_000_000L,
                ),
                InboxSms(
                    "9830001234",
                    "برداشت: 500,000 ریال مانده: 4,500,000 ریال",
                    1_600_000_000_000L,
                ),
            ),
        )

        fixture.useCase(nowMillis = 2_000_000_000_000L)

        assertEquals(4_500_000L, fixture.accounts.getAccount(1L)?.balanceRials)
    }

    @Test
    fun `a negative reported balance from the newest SMS becomes the account balance`() = runTest {
        val fixture = fixture(
            listOf(
                InboxSms(
                    "9830009417",
                    "برداشت: 2,000,000 ریال\nمانده: 5,000,000 ریال",
                    1_500_000_000_000L,
                ),
                InboxSms(
                    "9830009417",
                    "برداشت: 12,000,000 ریال\nمانده: -7,000,000 ریال",
                    1_600_000_000_000L,
                ),
            ),
        )

        fixture.useCase(nowMillis = 2_000_000_000_000L)

        assertEquals(-7_000_000L, fixture.accounts.getAccount(1L)?.balanceRials)
        assertEquals(2, fixture.transactions.count())
    }
}
