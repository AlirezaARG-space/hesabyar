package ir.hesabyar.app.domain.usecase

import ir.hesabyar.app.testutil.FakeCryptoRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SaveCryptoWalletUseCaseTest {

    private val repository = FakeCryptoRepository()
    private val useCase = SaveCryptoWalletUseCase(repository)

    private fun draft(
        assetId: Long = 3L,
        label: String = "کیف پول اصلی",
        amount: String = "0.015",
        valueRials: Long? = 1_500_000L,
    ) = CryptoWalletDraft(
        assetId = assetId,
        label = label,
        amountText = amount,
        valueRials = valueRials,
    )

    @Test
    fun `valid wallet is stored`() = runTest {
        val result = useCase(draft())
        assertTrue(result is SaveCryptoWalletResult.Saved)
        val stored = repository.storedWallets().single()
        assertEquals("0.015", stored.amount)
        assertEquals(1_500_000L, stored.valueRials)
        assertEquals(false, stored.isConnected)
    }

    @Test
    fun `Persian decimal digits are normalised`() = runTest {
        useCase(draft(amount = "۰٫۵"))
        assertEquals("0.5", repository.storedWallets().single().amount)
    }

    @Test
    fun `blank label falls back to the coin name`() = runTest {
        useCase(draft(label = "  "))
        assertEquals("تتر", repository.storedWallets().single().label)
    }

    @Test
    fun `zero amount is rejected`() = runTest {
        val result = useCase(draft(amount = "0"))
        assertTrue(result is SaveCryptoWalletResult.InvalidAmount)
    }

    @Test
    fun `negative amount is rejected`() = runTest {
        val result = useCase(draft(amount = "-1"))
        assertTrue(result is SaveCryptoWalletResult.InvalidAmount)
    }

    @Test
    fun `non-numeric amount is rejected`() = runTest {
        val result = useCase(draft(amount = "abc"))
        assertTrue(result is SaveCryptoWalletResult.InvalidAmount)
    }

    @Test
    fun `more than eighteen decimals is rejected`() = runTest {
        val result = useCase(draft(amount = "0.0000000000000000001"))
        assertTrue(result is SaveCryptoWalletResult.InvalidAmount)
    }

    @Test
    fun `missing asset is reported`() = runTest {
        val result = useCase(draft(assetId = 999L))
        assertTrue(result is SaveCryptoWalletResult.MissingAsset)
    }

    @Test
    fun `update keeps the existing id`() = runTest {
        useCase(draft())
        val stored = repository.storedWallets().single()
        val result = useCase(draft(amount = "2").copy(id = stored.id))
        assertTrue(result is SaveCryptoWalletResult.Saved)
        assertEquals(stored.id, (result as SaveCryptoWalletResult.Saved).walletId)
        assertEquals("2", repository.storedWallets().single().amount)
    }
}
