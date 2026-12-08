package ir.hesabyar.app.domain.crypto

import ir.hesabyar.app.domain.model.CoinPrice
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class CryptoValueCalculatorTest {

    private val btc = CoinPrice(
        symbol = "BTC",
        priceUsd = BigDecimal("100000.00"),
        priceToman = BigDecimal("6000000000"),
        updatedAt = 1L,
    )

    @Test
    fun `toman value multiplies amount by toman price`() {
        val value = CryptoValueCalculator.valueToman("0.5", btc)
        assertEquals(0, BigDecimal("3000000000").compareTo(value))
    }

    @Test
    fun `usd value multiplies amount by usd price`() {
        val value = CryptoValueCalculator.valueUsd("2", btc)
        assertEquals(0, BigDecimal("200000.00").compareTo(value))
    }

    @Test
    fun `missing price yields zero`() {
        assertEquals(0, BigDecimal.ZERO.compareTo(CryptoValueCalculator.valueToman("1", null)))
        assertEquals(0, BigDecimal.ZERO.compareTo(CryptoValueCalculator.valueUsd("1", null)))
    }

    @Test
    fun `invalid amount yields zero`() {
        assertEquals(0, BigDecimal.ZERO.compareTo(CryptoValueCalculator.valueToman("abc", btc)))
    }

    @Test
    fun `manual rials convert to toman exactly`() {
        assertEquals(0, BigDecimal("1500000").compareTo(CryptoValueCalculator.manualToman(15_000_000L)))
    }
}
