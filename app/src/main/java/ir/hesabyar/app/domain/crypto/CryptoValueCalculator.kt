package ir.hesabyar.app.domain.crypto

import ir.hesabyar.app.domain.model.CoinPrice
import java.math.BigDecimal

/**
 * Pure value helpers for the crypto section. Coin amounts are decimal strings and fiat
 * math uses [BigDecimal], never floating point.
 */
object CryptoValueCalculator {

    fun amountOf(amount: String): BigDecimal = amount.toBigDecimalOrNull() ?: BigDecimal.ZERO

    fun valueToman(amount: String, price: CoinPrice?): BigDecimal =
        price?.let { amountOf(amount).multiply(it.priceToman) } ?: BigDecimal.ZERO

    fun valueUsd(amount: String, price: CoinPrice?): BigDecimal =
        price?.let { amountOf(amount).multiply(it.priceUsd) } ?: BigDecimal.ZERO

    /** Stored Rials -> Toman, without rounding loss. */
    fun manualToman(valueRials: Long?): BigDecimal =
        BigDecimal.valueOf(valueRials ?: 0L).movePointLeft(1)
}
