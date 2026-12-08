package ir.hesabyar.app.data.remote

import ir.hesabyar.app.domain.crypto.NobitexStatsParser
import ir.hesabyar.app.domain.model.CoinPrice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fetches public market prices from Nobitex. No authentication, no personal data, and the
 * response is reduced to prices before it leaves this class.
 *
 * Two calls are made: one quoted in Rial (`rls`) for Toman display, one quoted in USDT for
 * the USD view. Toman is derived as Rial / 10.
 */
@Singleton
class NobitexPriceDataSource @Inject constructor() {

    suspend fun fetch(symbols: List<String>): Result<Map<String, CoinPrice>> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(symbols.isNotEmpty()) { "no symbols" }
                val source = symbols.joinToString(",") { it.lowercase() }
                val rialStats = NobitexStatsParser.parse(
                    httpGet("$BASE_URL/market/stats?srcCurrency=$source&dstCurrency=rls"),
                )
                // The USD quote is secondary: a failure here still leaves Toman prices usable.
                val usdtStats = runCatching {
                    NobitexStatsParser.parse(
                        httpGet("$BASE_URL/market/stats?srcCurrency=$source&dstCurrency=usdt"),
                    )
                }.getOrDefault(emptyMap())
                val now = System.currentTimeMillis()
                val result = LinkedHashMap<String, CoinPrice>()
                for (symbol in symbols) {
                    val key = "${symbol.lowercase()}-rls"
                    val rialLatest = rialStats[key]?.latest ?: continue
                    val priceToman = rialLatest.movePointLeft(1)
                    if (priceToman <= BigDecimal.ZERO) continue
                    val priceUsd = if (symbol.equals("USDT", ignoreCase = true)) {
                        BigDecimal.ONE
                    } else {
                        usdtStats["${symbol.lowercase()}-usdt"]?.latest ?: BigDecimal.ZERO
                    }
                    result[symbol.uppercase()] = CoinPrice(
                        symbol = symbol.uppercase(),
                        priceUsd = priceUsd,
                        priceToman = priceToman,
                        changePercent = rialStats[key]?.dayChangePercent,
                        updatedAt = now,
                    )
                }
                if (result.isEmpty()) error("empty price response")
                result
            }
        }

    private fun httpGet(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.requestMethod = "GET"
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", USER_AGENT)
            val code = connection.responseCode
            if (code !in 200..299) error("HTTP $code")
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val BASE_URL = "https://api.nobitex.ir"
        const val TIMEOUT_MS = 10_000
        const val USER_AGENT = "HesabYar-Android"
    }
}
