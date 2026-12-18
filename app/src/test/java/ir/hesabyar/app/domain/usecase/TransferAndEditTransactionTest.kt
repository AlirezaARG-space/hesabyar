package ir.hesabyar.app.domain.usecase

import ir.hesabyar.app.domain.error.TransactionValidationException
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.AccountType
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

    @Test
    fun `editing an expense respects the current account overdraft ceiling`() = runTest {
        val current = source.copy(
            balanceRials = 5_000_000L,
            accountType = AccountType.CURRENT,
            overdraftLimitRials = 3_000_000L,
        )
        val original = Transaction(
            id = 9L,
            accountId = current.id,
            type = TransactionType.EXPENSE,
            amountRials = 1_000_000L,
            timestamp = 1_700_000_000_000L,
        )
        val (_, updateTransaction, repository) = fixture(
            accounts = listOf(current, target),
            transactions = listOf(original),
        )
        val draftAtCeiling = TransactionDraft(
            accountId = current.id,
            type = TransactionType.EXPENSE,
            amountRials = 9_000_000L,
            categoryId = null,
            timestamp = original.timestamp,
        )

        // 5M current balance includes the old 1M expense: 5M + 1M - 9M = -3M, exactly the ceiling.
        updateTransaction(original.id, draftAtCeiling)
        assertEquals(9_000_000L, repository.getById(original.id)!!.amountRials)

        // One Rial beyond the ceiling is rejected; the stored row keeps its previous amount.
        val usedUp = source.copy(
            balanceRials = -3_000_000L,
            accountType = AccountType.CURRENT,
            overdraftLimitRials = 3_000_000L,
        )
        val existing = original.copy(amountRials = 9_000_000L)
        val (_, updateBlocked, blockedRepository) = fixture(
            accounts = listOf(usedUp, target),
            transactions = listOf(existing),
        )
        val error = runCatching {
            updateBlocked(
                existing.id,
                draftAtCeiling.copy(amountRials = 9_000_001L),
            )
        }.exceptionOrNull()
        assertTrue(error is TransactionValidationException)
        assertEquals(9_000_000L, blockedRepository.getById(existing.id)!!.amountRials)
    }

    @Test
    fun `editing an expense cannot overdraw a non-current account`() = runTest {
        val savings = source.copy(
            balanceRials = 5_000_000L,
            accountType = AccountType.SHORT_TERM,
            overdraftLimitRials = 50_000_000L,
        )
        val original = Transaction(
            id = 9L,
            accountId = savings.id,
            type = TransactionType.EXPENSE,
            amountRials = 1_000_000L,
            timestamp = 1_700_000_000_000L,
        )
        val (_, updateTransaction, repository) = fixture(
            accounts = listOf(savings, target),
            transactions = listOf(original),
        )

        // 5M + 1M - 6,000,001 = -1 Rial -> rejected even though a stale ceiling is set.
        val error = runCatching {
            updateTransaction(
                original.id,
                TransactionDraft(
                    accountId = savings.id,
                    type = TransactionType.EXPENSE,
                    amountRials = 6_000_001L,
                    categoryId = null,
                    timestamp = original.timestamp,
                ),
            )
        }.exceptionOrNull()
        assertTrue(error is TransactionValidationException)
        assertEquals(1_000_000L, repository.getById(original.id)!!.amountRials)
    }
}
