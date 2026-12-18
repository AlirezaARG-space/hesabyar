package ir.hesabyar.app.domain.usecase

import ir.hesabyar.app.domain.error.TransactionValidationException
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.AccountType
import ir.hesabyar.app.domain.model.Category
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.testutil.FakeAccountRepository
import ir.hesabyar.app.testutil.FakeCategoryRepository
import ir.hesabyar.app.testutil.FakeTransactionRepository
import ir.hesabyar.app.util.JalaliDate
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AddTransactionUseCaseTest {

    private val activeAccount = Account(
        id = 1L,
        bankName = "بانک ملی ایران",
        cardNumber = "6037991234567890",
        colorHex = "#B71C1C",
        balanceRials = 100_000_000L,
        isActive = true,
    )

    private val expenseCategory = Category(
        id = 10L,
        name = "خوراک",
        iconName = "restaurant",
        type = TransactionType.EXPENSE,
    )

    private val incomeCategory = Category(
        id = 11L,
        name = "حقوق",
        iconName = "work",
        type = TransactionType.INCOME,
    )

    private fun useCase(
        accounts: FakeAccountRepository = FakeAccountRepository(listOf(activeAccount)),
        categories: FakeCategoryRepository = FakeCategoryRepository(
            listOf(expenseCategory, incomeCategory),
        ),
        transactions: FakeTransactionRepository = FakeTransactionRepository(),
    ) = AddTransactionUseCase(transactions, accounts, categories) to transactions

    @Test
    fun `rejects a non-positive amount`() = runTest {
        val (addTransaction, _) = useCase()

        val error = runCatching {
            addTransaction(
                TransactionDraft(
                    accountId = 1L,
                    type = TransactionType.EXPENSE,
                    amountRials = 0L,
                    categoryId = 10L,
                    timestamp = 1L,
                ),
            )
        }.exceptionOrNull()

        assertTrue(error is TransactionValidationException)
    }

    @Test
    fun `rejects a missing account`() = runTest {
        val (addTransaction, _) = useCase(accounts = FakeAccountRepository())

        val error = runCatching {
            addTransaction(
                TransactionDraft(
                    accountId = 42L,
                    type = TransactionType.EXPENSE,
                    amountRials = 100_000L,
                    categoryId = null,
                    timestamp = 1L,
                ),
            )
        }.exceptionOrNull()

        assertTrue(error is TransactionValidationException)
    }

    @Test
    fun `rejects an inactive account`() = runTest {
        val (addTransaction, _) = useCase(
            accounts = FakeAccountRepository(listOf(activeAccount.copy(isActive = false))),
        )

        val error = runCatching {
            addTransaction(
                TransactionDraft(
                    accountId = 1L,
                    type = TransactionType.EXPENSE,
                    amountRials = 100_000L,
                    categoryId = null,
                    timestamp = 1L,
                ),
            )
        }.exceptionOrNull()

        assertTrue(error is TransactionValidationException)
    }

    @Test
    fun `rejects a category of the wrong type`() = runTest {
        val (addTransaction, _) = useCase()

        val error = runCatching {
            addTransaction(
                TransactionDraft(
                    accountId = 1L,
                    type = TransactionType.EXPENSE,
                    amountRials = 100_000L,
                    categoryId = incomeCategory.id,
                    timestamp = 1L,
                ),
            )
        }.exceptionOrNull()

        assertTrue(error is TransactionValidationException)
    }

    @Test
    fun `records a valid manual expense`() = runTest {
        val (addTransaction, transactions) = useCase()

        val id = addTransaction(
            TransactionDraft(
                accountId = 1L,
                type = TransactionType.EXPENSE,
                amountRials = 15_000_000L,
                categoryId = expenseCategory.id,
                timestamp = 1_724_000_000_000L,
                description = "  ناهار  ",
            ),
        )

        assertEquals(1L, id)
        val stored = transactions.lastAdded
        assertNotNull(stored)
        assertEquals(15_000_000L, stored!!.amountRials)
        assertEquals("ناهار", stored.description)
        assertTrue(stored.isManual)
    }

    @Test
    fun `rejects a date in the future`() = runTest {
        val (addTransaction, _) = useCase()

        val error = runCatching {
            addTransaction(
                TransactionDraft(
                    accountId = 1L,
                    type = TransactionType.EXPENSE,
                    amountRials = 100_000L,
                    categoryId = null,
                    timestamp = JalaliDate.today().plusDays(1).startOfDayMillis(),
                ),
            )
        }.exceptionOrNull()

        assertTrue(error is TransactionValidationException)
    }

    @Test
    fun `accepts today and past dates`() = runTest {
        val (addTransaction, transactions) = useCase()

        val todayId = addTransaction(
            TransactionDraft(
                accountId = 1L,
                type = TransactionType.EXPENSE,
                amountRials = 100_000L,
                categoryId = null,
                timestamp = JalaliDate.today().startOfDayMillis(),
            ),
        )
        val pastId = addTransaction(
            TransactionDraft(
                accountId = 1L,
                type = TransactionType.EXPENSE,
                amountRials = 200_000L,
                categoryId = null,
                timestamp = JalaliDate.today().plusDays(-3).startOfDayMillis(),
            ),
        )

        assertEquals(1L, todayId)
        assertEquals(2L, pastId)
        assertEquals(2, transactions.count())
    }

    @Test
    fun `a current account without a ceiling cannot go negative`() = runTest {
        val (addTransaction, _) = useCase(
            accounts = FakeAccountRepository(listOf(activeAccount.copy(balanceRials = 5_000_000L))),
        )

        val error = runCatching {
            addTransaction(
                TransactionDraft(
                    accountId = 1L,
                    type = TransactionType.EXPENSE,
                    amountRials = 5_000_001L,
                    categoryId = null,
                    timestamp = 1L,
                ),
            )
        }.exceptionOrNull()

        assertTrue(error is TransactionValidationException)
    }

    @Test
    fun `a current account may use its agreed overdraft ceiling`() = runTest {
        val account = activeAccount.copy(balanceRials = 5_000_000L, overdraftLimitRials = 10_000_000L)
        val (addTransaction, transactions) = useCase(accounts = FakeAccountRepository(listOf(account)))

        val id = addTransaction(
            TransactionDraft(
                accountId = 1L,
                type = TransactionType.EXPENSE,
                amountRials = 15_000_000L,
                categoryId = null,
                timestamp = 1L,
            ),
        )
        assertEquals(1L, id)

        // A separate attempt that would go 1 Rial beyond the ceiling is rejected.
        val (overdraw, overdrawTransactions) = useCase(
            accounts = FakeAccountRepository(listOf(account)),
        )
        val error = runCatching {
            overdraw(
                TransactionDraft(
                    accountId = 1L,
                    type = TransactionType.EXPENSE,
                    amountRials = 15_000_001L,
                    categoryId = null,
                    timestamp = 1L,
                ),
            )
        }.exceptionOrNull()
        assertTrue(error is TransactionValidationException)
        assertEquals(0, overdrawTransactions.count())
        assertEquals(1, transactions.count())
    }

    @Test
    fun `short-term and qarz accounts can never go negative`() = runTest {
        for (type in listOf(AccountType.SHORT_TERM, AccountType.QARZ_AL_HASANEH)) {
            val account = activeAccount.copy(
                accountType = type,
                balanceRials = 5_000_000L,
                // A stale or imported ceiling must still not allow overdraft on these types.
                overdraftLimitRials = 10_000_000L,
            )
            val (addTransaction, _) = useCase(accounts = FakeAccountRepository(listOf(account)))

            val error = runCatching {
                addTransaction(
                    TransactionDraft(
                        accountId = 1L,
                        type = TransactionType.EXPENSE,
                        amountRials = 5_000_001L,
                        categoryId = null,
                        timestamp = 1L,
                    ),
                )
            }.exceptionOrNull()

            assertTrue("expected rejection for $type", error is TransactionValidationException)
        }
    }

    @Test
    fun `income can bring a negative current account back up`() = runTest {
        val account = activeAccount.copy(balanceRials = -5_000_000L, overdraftLimitRials = 10_000_000L)
        val (addTransaction, _) = useCase(accounts = FakeAccountRepository(listOf(account)))

        val id = addTransaction(
            TransactionDraft(
                accountId = 1L,
                type = TransactionType.INCOME,
                amountRials = 20_000_000L,
                categoryId = incomeCategory.id,
                timestamp = 1L,
            ),
        )

        assertEquals(1L, id)
    }

    @Test
    fun `a transfer without a destination account is rejected`() = runTest {
        val (addTransaction, _) = useCase()

        val error = runCatching {
            addTransaction(
                TransactionDraft(
                    accountId = 1L,
                    type = TransactionType.INTERNAL_TRANSFER,
                    amountRials = 100_000L,
                    categoryId = null,
                    timestamp = 1L,
                ),
            )
        }.exceptionOrNull()

        assertTrue(error is TransactionValidationException)
    }
}
