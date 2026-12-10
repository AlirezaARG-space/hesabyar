package ir.hesabyar.app.domain.usecase

import ir.hesabyar.app.domain.error.TransactionValidationException
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.testutil.FakeAccountRepository
import ir.hesabyar.app.testutil.FakeCategoryRepository
import ir.hesabyar.app.testutil.FakeTransactionRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferAndEditTransactionTest {

    private val source = Account(
        id = 1L,
        bankName = "بانک ملی ایران",
        cardNumber = "6037991234567890",
        accountNumber = "54321",
        balanceRials = 10_000_000L,
        colorHex = "#B71C1C",
    )
    private val target = Account(
        id = 2L,
        bankName = "بانک سامان",
        cardNumber = "6219861234567890",
        accountNumber = "12345",
        balanceRials = 2_000_000L,
        colorHex = "#0D47A1",
    )

    private suspend fun fixture(
        accounts: List<Account> = listOf(source, target),
        transactions: List<Transaction> = emptyList(),
    ): Triple<AddTransactionUseCase, UpdateTransactionUseCase, FakeTransactionRepository> {
        val accountRepository = FakeAccountRepository(accounts)
        val transactionRepository = FakeTransactionRepository()
        transactions.forEach { transaction -> transactionRepository.add(transaction) }
        return Triple(
            AddTransactionUseCase(
                transactionRepository,
                accountRepository,
                FakeCategoryRepository(),
            ),
            UpdateTransactionUseCase(
                transactionRepository,
                accountRepository,
                FakeCategoryRepository(),
            ),
            transactionRepository,
        )
    }

    @Test
    fun `transfer writes one internal transfer row with source and destination`() = runTest {
        val (addTransaction, _, repository) = fixture()

        addTransaction(
            TransactionDraft(
                accountId = source.id,
                targetAccountId = target.id,
                type = TransactionType.INTERNAL_TRANSFER,
                amountRials = 3_000_000L,
                categoryId = null,
                timestamp = 1_700_000_000_000L,
                description = "پس‌انداز",
            ),
        )

        val stored = repository.lastAdded!!
        assertEquals(TransactionType.INTERNAL_TRANSFER, stored.type)
        assertEquals(source.id, stored.accountId)
        assertEquals(target.id, stored.targetAccountId)
        assertEquals(3_000_000L, stored.amountRials)
        assertNull(stored.categoryId)
    }

    @Test
    fun `transfer to the same account is rejected`() = runTest {
        val (addTransaction, _, repository) = fixture()

        val error = runCatching {
            addTransaction(
                TransactionDraft(
                    accountId = source.id,
                    targetAccountId = source.id,
                    type = TransactionType.INTERNAL_TRANSFER,
                    amountRials = 1_000_000L,
                    categoryId = null,
                    timestamp = 1_700_000_000_000L,
                ),
            )
        }.exceptionOrNull()

        assertTrue(error is TransactionValidationException)
        assertEquals(0, repository.count())
    }

    @Test
    fun `transfer from an inactive account is rejected`() = runTest {
        val (addTransaction, _, _) = fixture(
            accounts = listOf(source.copy(isActive = false), target),
        )

        val error = runCatching {
            addTransaction(
                TransactionDraft(
                    accountId = source.id,
                    targetAccountId = target.id,
                    type = TransactionType.INTERNAL_TRANSFER,
                    amountRials = 1_000_000L,
                    categoryId = null,
                    timestamp = 1_700_000_000_000L,
                ),
            )
        }.exceptionOrNull()

        assertTrue(error is TransactionValidationException)
    }

    @Test
    fun `update replaces amount and account but keeps the SMS hash`() = runTest {
        val original = Transaction(
            id = 9L,
            accountId = source.id,
            type = TransactionType.EXPENSE,
            amountRials = 500_000L,
            timestamp = 1_700_000_000_000L,
            rawSmsHash = "abc123",
            isManual = false,
        )
        val (_, updateTransaction, repository) = fixture(transactions = listOf(original))

        updateTransaction(
            original.id,
            TransactionDraft(
                accountId = target.id,
                type = TransactionType.EXPENSE,
                amountRials = 700_000L,
                categoryId = null,
                timestamp = original.timestamp,
                description = "ویرایش شد",
            ),
        )

        val stored = repository.getById(original.id)!!
        assertEquals(target.id, stored.accountId)
        assertEquals(700_000L, stored.amountRials)
        assertEquals("ویرایش شد", stored.description)
        assertEquals("abc123", stored.rawSmsHash)
    }
}
