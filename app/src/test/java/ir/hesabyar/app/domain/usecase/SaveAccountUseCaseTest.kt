package ir.hesabyar.app.domain.usecase

import ir.hesabyar.app.domain.error.AccountValidationException
import ir.hesabyar.app.domain.model.Account
import ir.hesabyar.app.domain.model.AccountType
import ir.hesabyar.app.domain.model.DEFAULT_OVERDRAFT_RATE_BPS
import ir.hesabyar.app.testutil.FakeAccountRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SaveAccountUseCaseTest {

    private val sender = listOf("09830009417")

    @Test
    fun `normalises Persian card digits, bank and IBAN`() = runTest {
        val repository = FakeAccountRepository()
        val useCase = SaveAccountUseCase(repository)

        val id = useCase(
            Account(
                bankName = "",
                cardNumber = "۶۰۳۷ - ۹۹۱۲ - ۳۴۵۶ - ۷۸۹۰",
                accountNumber = "54321",
                iban = " ir820170000000123456789012 ",
                colorHex = "#000000",
                smsSenderIds = listOf("۰۹۸۳۰۰۰۹۴۱۷"),
            ),
        )

        assertTrue(id > 0)
        val saved = repository.stored().single()
        assertEquals("6037991234567890", saved.cardNumber)
        assertEquals("بانک ملی ایران", saved.bankName)
        assertEquals("#B71C1C", saved.colorHex)
        assertEquals("IR820170000000123456789012", saved.iban)
        assertEquals("54321", saved.accountNumber)
        assertEquals(listOf("09830009417"), saved.smsSenderIds)
    }

    @Test
    fun `rejects a new account without the account suffix`() = runTest {
        val repository = FakeAccountRepository()
        val useCase = SaveAccountUseCase(repository)

        val error = runCatching {
            useCase(
                Account(
                    bankName = "",
                    cardNumber = "6037991234567890",
                    colorHex = "#000000",
                    smsSenderIds = sender,
                ),
            )
        }.exceptionOrNull()

        assertTrue(error is AccountValidationException)
        assertEquals(0, repository.addCalls)
    }

    @Test
    fun `rejects an account without SMS sender IDs`() = runTest {
        val repository = FakeAccountRepository()
        val useCase = SaveAccountUseCase(repository)

        val error = runCatching {
            useCase(
                Account(
                    bankName = "",
                    cardNumber = "6037991234567890",
                    accountNumber = "54321",
                    colorHex = "#000000",
                ),
            )
        }.exceptionOrNull()

        assertTrue(error is AccountValidationException)
        assertEquals(0, repository.addCalls)
    }

    @Test
    fun `keeps only the last five digits of a longer account number`() = runTest {
        val repository = FakeAccountRepository()
        val useCase = SaveAccountUseCase(repository)

        useCase(
            Account(
                bankName = "",
                cardNumber = "6037991234567890",
                accountNumber = "0102030405",
                colorHex = "#000000",
                smsSenderIds = sender,
            ),
        )

        assertEquals("30405", repository.stored().single().accountNumber)
    }

    @Test
    fun `allows updating a legacy account that has no suffix yet`() = runTest {
        val repository = FakeAccountRepository()
        val useCase = SaveAccountUseCase(repository)

        useCase(
            Account(
                id = 7L,
                bankName = "",
                cardNumber = "6037991234567890",
                colorHex = "#000000",
                smsSenderIds = sender,
            ),
        )

        assertEquals(1, repository.updateCalls)
    }

    @Test
    fun `rejects a card number that is not 16 digits`() = runTest {
        val useCase = SaveAccountUseCase(FakeAccountRepository())

        val error = runCatching {
            useCase(
                Account(
                    bankName = "",
                    cardNumber = "603799123456789",
                    colorHex = "#000000",
                    smsSenderIds = sender,
                ),
            )
        }.exceptionOrNull()

        assertTrue(error is AccountValidationException)
    }

    @Test
    fun `rejects an unknown BIN`() = runTest {
        val useCase = SaveAccountUseCase(FakeAccountRepository())

        val error = runCatching {
            useCase(
                Account(
                    bankName = "",
                    cardNumber = "9999991234567890",
                    colorHex = "#000000",
                    smsSenderIds = sender,
                ),
            )
        }.exceptionOrNull()

        assertTrue(error is AccountValidationException)
    }

    @Test
    fun `accepts a card-less account when a supported bank is chosen`() = runTest {
        val repository = FakeAccountRepository()
        val useCase = SaveAccountUseCase(repository)

        val id = useCase(
            Account(
                bankName = "بانک ملت",
                cardNumber = "",
                accountNumber = "54321",
                colorHex = "#000000",
                smsSenderIds = sender,
            ),
        )

        assertTrue(id > 0)
        val saved = repository.stored().single()
        assertEquals("", saved.cardNumber)
        assertEquals("بانک ملت", saved.bankName)
        assertEquals("#E53935", saved.colorHex)
    }

    @Test
    fun `rejects a card-less account without a supported bank`() = runTest {
        val repository = FakeAccountRepository()
        val useCase = SaveAccountUseCase(repository)

        val error = runCatching {
            useCase(
                Account(
                    bankName = "",
                    cardNumber = "",
                    accountNumber = "54321",
                    colorHex = "#000000",
                    smsSenderIds = sender,
                ),
            )
        }.exceptionOrNull()

        assertTrue(error is AccountValidationException)
        assertEquals(0, repository.addCalls)
    }

    @Test
    fun `rejects a malformed IBAN`() = runTest {
        val useCase = SaveAccountUseCase(FakeAccountRepository())

        val error = runCatching {
            useCase(
                Account(
                    bankName = "",
                    cardNumber = "6037991234567890",
                    accountNumber = "54321",
                    iban = "IR123",
                    colorHex = "#000000",
                    smsSenderIds = sender,
                ),
            )
        }.exceptionOrNull()

        assertTrue(error is AccountValidationException)
    }

    @Test
    fun `editing an existing account updates instead of inserting`() = runTest {
        val repository = FakeAccountRepository()
        val useCase = SaveAccountUseCase(repository)
        val id = useCase(
            Account(
                bankName = "",
                cardNumber = "6037991234567890",
                accountNumber = "54321",
                colorHex = "#000000",
                smsSenderIds = sender,
            ),
        )

        useCase(
            Account(
                id = id,
                bankName = "",
                cardNumber = "6104331234567890",
                accountNumber = "54321",
                colorHex = "#000000",
                balanceRials = 1_000_000L,
                smsSenderIds = sender,
            ),
        )

        assertEquals(1, repository.addCalls)
        assertEquals(1, repository.updateCalls)
        val saved = repository.stored().single()
        assertEquals("بانک ملت", saved.bankName)
        assertEquals(1_000_000L, saved.balanceRials)
    }

    @Test
    fun `rejects a new account with a negative starting balance`() = runTest {
        val repository = FakeAccountRepository()
        val useCase = SaveAccountUseCase(repository)

        val error = runCatching {
            useCase(
                Account(
                    bankName = "بانک ملت",
                    cardNumber = "",
                    accountNumber = "54321",
                    balanceRials = -100_000L,
                    colorHex = "#000000",
                    smsSenderIds = sender,
                    accountType = AccountType.CURRENT,
                    overdraftLimitRials = 1_000_000L,
                ),
            )
        }.exceptionOrNull()

        assertTrue(error is AccountValidationException)
        assertEquals(0, repository.addCalls)
    }

    @Test
    fun `keeps a negative balance on a current account within its ceiling when editing`() = runTest {
        val existing = Account(
            id = 3L,
            bankName = "بانک ملت",
            cardNumber = "6037991234567890",
            accountNumber = "54321",
            balanceRials = -4_000_000L,
            smsSenderIds = sender,
            colorHex = "#000000",
            accountType = AccountType.CURRENT,
            overdraftLimitRials = 10_000_000L,
            overdraftRateBps = 2400,
        )
        val repository = FakeAccountRepository(listOf(existing))
        val useCase = SaveAccountUseCase(repository)

        val id = useCase(
            Account(
                id = 3L,
                bankName = "بانک ملت",
                cardNumber = "6037991234567890",
                accountNumber = "54321",
                balanceRials = -4_000_000L,
                colorHex = "#000000",
                smsSenderIds = sender,
                accountType = AccountType.CURRENT,
                overdraftLimitRials = 10_000_000L,
                overdraftRateBps = 2450,
            ),
        )

        assertEquals(3L, id)
        val saved = repository.stored().single()
        assertEquals(-4_000_000L, saved.balanceRials)
        assertEquals(10_000_000L, saved.overdraftLimitRials)
        assertEquals(2450, saved.overdraftRateBps)
    }

    @Test
    fun `rejects lowering the overdraft ceiling below the current debt`() = runTest {
        val useCase = SaveAccountUseCase(FakeAccountRepository())

        val error = runCatching {
            useCase(
                Account(
                    id = 3L,
                    bankName = "بانک ملت",
                    cardNumber = "6037991234567890",
                    accountNumber = "54321",
                    balanceRials = -4_000_000L,
                    colorHex = "#000000",
                    smsSenderIds = sender,
                    accountType = AccountType.CURRENT,
                    overdraftLimitRials = 3_000_000L,
                ),
            )
        }.exceptionOrNull()

        assertTrue(error is AccountValidationException)
    }

    @Test
    fun `rejects switching a negative account to a type without overdraft`() = runTest {
        for (type in listOf(AccountType.SHORT_TERM, AccountType.QARZ_AL_HASANEH)) {
            val useCase = SaveAccountUseCase(FakeAccountRepository())
            val error = runCatching {
                useCase(
                    Account(
                        id = 3L,
                        bankName = "بانک ملت",
                        cardNumber = "6037991234567890",
                        accountNumber = "54321",
                        balanceRials = -1_000L,
                        colorHex = "#000000",
                        smsSenderIds = sender,
                        accountType = type,
                    ),
                )
            }.exceptionOrNull()
            assertTrue("expected rejection for $type", error is AccountValidationException)
        }
    }

    @Test
    fun `non-current accounts drop any overdraft ceiling and reset the rate`() = runTest {
        val repository = FakeAccountRepository()
        val useCase = SaveAccountUseCase(repository)

        useCase(
            Account(
                bankName = "بانک ملت",
                cardNumber = "6037991234567890",
                accountNumber = "54321",
                balanceRials = 1_000_000L,
                colorHex = "#000000",
                smsSenderIds = sender,
                accountType = AccountType.SHORT_TERM,
                overdraftLimitRials = 50_000_000L,
                overdraftRateBps = 1234,
            ),
        )

        val saved = repository.stored().single()
        assertEquals(AccountType.SHORT_TERM, saved.accountType)
        assertEquals(0L, saved.overdraftLimitRials)
        assertEquals(DEFAULT_OVERDRAFT_RATE_BPS, saved.overdraftRateBps)
    }

    @Test
    fun `rejects an overdraft rate above 100 percent`() = runTest {
        val useCase = SaveAccountUseCase(FakeAccountRepository())

        val error = runCatching {
            useCase(
                Account(
                    bankName = "بانک ملت",
                    cardNumber = "6037991234567890",
                    accountNumber = "54321",
                    balanceRials = 0L,
                    colorHex = "#000000",
                    smsSenderIds = sender,
                    accountType = AccountType.CURRENT,
                    overdraftRateBps = 10_001,
                ),
            )
        }.exceptionOrNull()

        assertTrue(error is AccountValidationException)
    }
}
