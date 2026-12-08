package ir.hesabyar.app.domain.crypto

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs

data class NobitexStat(
    val latest: BigDecimal,
    /** Percent change over the last day, or null when the exchange does not report enough data. */
    val dayChangePercent: Double?,
)

/**
 * Extracts the fields we need from Nobitex `/market/stats` without a JSON dependency.
 *
 * Response shape (verified against `apiv2.nobitex.ir`):
 * `{"status":"ok","stats":{"btc-rls":{"latest":"141300000000","dayOpen":"143200000000",
 * "dayChange":"-1.33"},"usdt-rls":{...}}}`
 *
 * `dayChange` is a percentage string. If it is missing or implausible, the change is
 * derived from `dayOpen` so the value is always a real percentage, never an absolute
 * price delta.
 *
 * Pure Kotlin (no Android imports), fully unit-testable.
 */
object NobitexStatsParser {

    fun parse(body: String): Map<String, NobitexStat> {
        if (body.isBlank()) return emptyMap()
        val out = LinkedHashMap<String, NobitexStat>()
        STAT_BLOCK.findAll(body).forEach { match ->
            val symbol = match.groupValues[1].lowercase()
            val destination = match.groupValues[2].lowercase()
            val block = match.groupValues[3]
            val latest = decimal(LATEST.find(block)?.groupValues?.get(1)) ?: return@forEach
            val percent = arrayOf(DAY_CHANGE, DAY_CHANGE_PERCENT)
                .firstNotNullOfOrNull { regex ->
                    decimal(regex.find(block)?.groupValues?.get(1))?.toDouble()
                        ?.takeIf { abs(it) <= MAX_PLAUSIBLE_PERCENT }
                }
                ?: percentFromOpen(latest, decimal(DAY_OPEN.find(block)?.groupValues?.get(1)))
            out["$symbol-$destination"] = NobitexStat(latest, percent)
        }
        return out
    }

    private fun decimal(raw: String?): BigDecimal? =
        raw?.replace(",", "")?.toBigDecimalOrNull()

    private fun percentFromOpen(latest: BigDecimal, dayOpen: BigDecimal?): Double? {
        if (dayOpen == null || dayOpen <= BigDecimal.ZERO) return null
        return latest.subtract(dayOpen)
            .divide(dayOpen, 8, RoundingMode.HALF_UP)
            .movePointRight(2)
            .toDouble()
    }

    private const val MAX_PLAUSIBLE_PERCENT = 100.0

    private val STAT_BLOCK = Regex(
        "\"([A-Za-z0-9]+)-(rls|usdt)\"\\s*:\\s*\\{([^}]*)\\}",
        RegexOption.IGNORE_CASE,
    )
    private val LATEST = Regex("\"latest\"\\s*:\\s*\"?([0-9][0-9,]*(?:\\.[0-9]+)?)\"?")
    private val DAY_OPEN = Regex("\"dayOpen\"\\s*:\\s*\"?([0-9][0-9,]*(?:\\.[0-9]+)?)\"?")
    private val DAY_CHANGE = Regex("\"dayChange\"\\s*:\\s*\"?(-?[0-9]+(?:\\.[0-9]+)?)\"?")
    private val DAY_CHANGE_PERCENT =
        Regex("\"dayChangePercent\"\\s*:\\s*\"?(-?[0-9]+(?:\\.[0-9]+)?)\"?")
}
