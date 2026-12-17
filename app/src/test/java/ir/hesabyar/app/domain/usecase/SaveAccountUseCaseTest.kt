package ir.hesabyar.app.domain.usecase

import ir.hesabyar.app.domain.error.AccountValidationException
import ir.hesabyar.app.domain.model.Account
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
}
