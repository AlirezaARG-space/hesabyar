package ir.hesabyar.app.domain.model

import java.math.BigDecimal

/**
 * Latest market price for one coin, quoted both in USD (≈USDT) and Toman.
 *
 * Prices are fetched from a public exchange API when the device is online and cached
 * locally so the Finance screen still shows the last known price offline.
 */
data class CoinPrice(
    val symbol: String,
    val priceUsd: BigDecimal,
    val priceToman: BigDecimal,
    val changePercent: Double? = null,
    val updatedAt: Long,
)
