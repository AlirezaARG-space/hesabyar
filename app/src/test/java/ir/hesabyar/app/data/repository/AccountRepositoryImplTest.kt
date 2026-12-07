package ir.hesabyar.app.data.repository

import ir.hesabyar.app.domain.MAX_ACCOUNTS
import ir.hesabyar.app.domain.error.AccountLimitReachedException
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.testutil.FakeAccountDao
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountRepositoryImplTest {

    private fun account(index: Int): Account = Account(
        bankName = "بانک ملی ایران",
        cardNumber = "603799123456${index.toString().padStart(4, '0')}",
        colorHex = "#B71C1C",
    )

    @Test
    fun `rejects the account that exceeds MAX_ACCOUNTS`() = runTest {
        val repository = AccountRepositoryImpl(FakeAccountDao())

        repeat(MAX_ACCOUNTS) { index ->
            repository.addAccount(account(index))
        }
        assertEquals(MAX_ACCOUNTS, repository.countAccounts())

        val error = runCatching { repository.addAccount(account(99)) }.exceptionOrNull()
        assertTrue(error is AccountLimitReachedException)
        assertEquals(MAX_ACCOUNTS, repository.countAccounts())
    }

    @Test
    fun `update and delete round trip`() = runTest {
        val repository = AccountRepositoryImpl(FakeAccountDao())
        val id = repository.addAccount(account(1))

        repository.updateAccount(account(1).copy(id = id, balanceRials = 5_000_000L, isActive = false))
        val updated = repository.getAccount(id)
        assertEquals(5_000_000L, updated?.balanceRials)
        assertEquals(false, updated?.isActive)

        repository.deleteAccount(updated!!)
        assertEquals(0, repository.countAccounts())
    }
}
