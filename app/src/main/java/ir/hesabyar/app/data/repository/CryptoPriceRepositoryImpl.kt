package ir.hesabyar.app.data.repository

import android.content.SharedPreferences
import ir.hesabyar.app.data.remote.NobitexPriceDataSource
import ir.hesabyar.app.domain.crypto.CryptoCatalog
import ir.hesabyar.app.domain.model.CoinPrice
import ir.hesabyar.app.domain.repository.CryptoPriceRepository
import ir.hesabyar.app.domain.repository.PriceRefreshResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Caches the last successful price snapshot in `SharedPreferences` so the Finance screen
 * still has data when the device is offline or the exchange is unreachable.
 */
@Singleton
class CryptoPriceRepositoryImpl @Inject constructor(
    private val dataSource: NobitexPriceDataSource,
    private val preferences: SharedPreferences,
) : CryptoPriceRepository {

    private val cached = loadCache()
    private val _prices = MutableStateFlow(cached.prices)
    override val prices: StateFlow<Map<String, CoinPrice>> = _prices.asStateFlow()

    private val _lastUpdated = MutableStateFlow(cached.updatedAt)
    override val lastUpdated: StateFlow<Long?> = _lastUpdated.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    override val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    override suspend fun refresh(): PriceRefreshResult {
        if (_isRefreshing.value) {
            return PriceRefreshResult.Success(_prices.value.size)
        }
        _isRefreshing.value = true
        return try {
            val symbols = CryptoCatalog.defaults.map { it.symbol }
            dataSource.fetch(symbols).fold(
                onSuccess = { fresh ->
                    _prices.value = fresh
                    val now = fresh.values.maxOfOrNull { it.updatedAt } ?: System.currentTimeMillis()
                    _lastUpdated.value = now
                    saveCache(fresh)
                    PriceRefreshResult.Success(fresh.size)
                },
                onFailure = { error ->
                    PriceRefreshResult.Failed(error.message ?: "network error")
                },
            )
        } finally {
            _isRefreshing.value = false
        }
    }

    private data class CachedPrices(
        val prices: Map<String, CoinPrice>,
        val updatedAt: Long?,
    )

    private fun loadCache(): CachedPrices {
        val raw = preferences.getString(KEY_PRICES, null) ?: return CachedPrices(emptyMap(), null)
        val map = LinkedHashMap<String, CoinPrice>()
        var updated = 0L
        raw.split('\n').forEach { line ->
            val parts = line.split('|')
            if (parts.size < 5) return@forEach
            val symbol = parts[0]
            val usd = parts[1].toBigDecimalOrNull() ?: return@forEach
            val toman = parts[2].toBigDecimalOrNull() ?: return@forEach
            val change = parts[3].toDoubleOrNull()
            val at = parts[4].toLongOrNull() ?: return@forEach
            map[symbol] = CoinPrice(symbol, usd, toman, change, at)
            updated = maxOf(updated, at)
        }
        return CachedPrices(map, updated.takeIf { it > 0L })
    }

    private fun saveCache(prices: Map<String, CoinPrice>) {
        val text = prices.values.joinToString("\n") { price ->
            listOf(
                price.symbol,
                price.priceUsd.toPlainString(),
                price.priceToman.toPlainString(),
                price.changePercent?.toString() ?: "",
                price.updatedAt.toString(),
            ).joinToString("|")
        }
        preferences.edit().putString(KEY_PRICES, text).apply()
    }

    private companion object {
        const val KEY_PRICES = "crypto_prices_cache"
    }
}
