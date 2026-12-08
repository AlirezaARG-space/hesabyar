package ir.hesabyar.app.data.remote

import ir.hesabyar.app.domain.crypto.NobitexStat
import ir.hesabyar.app.domain.crypto.NobitexStatsParser
import ir.hesabyar.app.domain.model.CoinPrice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.math.RoundingMode
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fetches public market prices from Nobitex (`apiv2.nobitex.ir`). No authentication, no
 * personal data; the response is reduced to prices before it leaves this class.
 *
 * Two details matter and are easy to get wrong:
 * - Nobitex rejects the **whole** request when a single symbol is unknown, so a failed
 *   batch is split in half and retried until the valid symbols come through.
 * - The USD view is derived from the USDT/Rial rate reported in the same response, so only
 *   one HTTP call is needed (the stats endpoint allows 20 calls/minute).
 */
@Singleton
class NobitexPriceDataSource @Inject constructor() {

    suspend fun fetch(symbols: List<String>): Result<Map<String, CoinPrice>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val wanted = symbols.map { it.lowercase() }.distinct()
                require(wanted.isNotEmpty()) { "no symbols" }
                val stats = fetchStats(wanted)
                val usdtToman = stats["usdt-rls"]?.latest
                    ?.movePointLeft(1)
                    ?.takeIf { it > BigDecimal.ZERO }
                val now = System.currentTimeMillis()
                val result = LinkedHashMap<String, CoinPrice>()
                for (symbol in wanted) {
                    val stat = stats["$symbol-rls"] ?: continue
                    val priceToman = stat.latest.movePointLeft(1)
                    if (priceToman <= BigDecimal.ZERO) continue
                    val priceUsd = when {
                        symbol == "usdt" -> BigDecimal.ONE
                        usdtToman != null -> priceToman.divide(usdtToman, 6, RoundingMode.HALF_UP)
                        else -> BigDecimal.ZERO
                    }
                    result[symbol.uppercase()] = CoinPrice(
                        symbol = symbol.uppercase(),
                        priceUsd = priceUsd,
                        priceToman = priceToman,
                        changePercent = stat.dayChangePercent,
                        updatedAt = now,
                    )
                }
                if (result.isEmpty()) {
                    error("هیچ قیمتی از نوبیتکس دریافت نشد.")
                }
                result
            }
        }

    /**
     * Requests the stats for [symbols] in one call. If the exchange rejects the batch
     * (HTTP 400 means at least one symbol is unknown), the batch is split recursively so
     * one unsupported coin never hides the others.
     */
    private fun fetchStats(symbols: List<String>): Map<String, NobitexStat> {
        val url = "$BASE_URL/market/stats?srcCurrency=" +
            symbols.joinToString(",") + "&dstCurrency=rls"
        val body = try {
            httpGet(url)
        } catch (error: HttpStatusException) {
            if (error.code == 400) {
                return if (symbols.size > 1) splitAndFetch(symbols) else emptyMap()
            }
            throw error
        }
        val parsed = NobitexStatsParser.parse(body)
        if (parsed.isNotEmpty() || symbols.size == 1) return parsed
        return splitAndFetch(symbols)
    }

    private fun splitAndFetch(symbols: List<String>): Map<String, NobitexStat> {
        if (symbols.size <= 1) return emptyMap()
        val middle = symbols.size / 2
        return fetchStats(symbols.subList(0, middle)) +
            fetchStats(symbols.subList(middle, symbols.size))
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
            if (code !in 200..299) throw HttpStatusException(code)
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private class HttpStatusException(val code: Int) : Exception("HTTP $code")

    private companion object {
        const val BASE_URL = "https://apiv2.nobitex.ir"
        const val TIMEOUT_MS = 10_000
        const val USER_AGENT = "TraderBot/HesabYar-1.0"
    }
}
