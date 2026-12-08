package ir.hesabyar.app.domain.crypto

import java.math.BigDecimal
import java.math.RoundingMode

data class NobitexStat(
    val latest: BigDecimal,
    /** Percent change over the last day, or null when the exchange does not report enough data. */
    val dayChangePercent: Double?,
)

/**
 * Extracts the fields we need from Nobitex `/market/stats` without a JSON dependency.
 *
 * Response shape:
 * `{"status":"ok","stats":{"btc-rls":{"latest":"1.23","dayOpen":"1.20",...}, ...}}`
 *
 * The `stats` entries contain only scalar fields, so `[^}]*` safely delimits each block.
 *
 * Change percent is taken from `dayChangePercent` when present; otherwise it is computed
 * from `dayOpen` so we never depend on the ambiguous `dayChange` field (which the exchange
 * has reported both as an absolute delta and as a percentage over time).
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
            val latest = LATEST.find(block)?.groupValues?.get(1)?.toBigDecimalOrNull()
                ?: return@forEach
            val explicitPercent = DAY_CHANGE_PERCENT.find(block)
                ?.groupValues?.get(1)?.toDoubleOrNull()
            val dayOpen = DAY_OPEN.find(block)?.groupValues?.get(1)?.toBigDecimalOrNull()
            val percent = explicitPercent ?: percentFromOpen(latest, dayOpen)
            out["$symbol-$destination"] = NobitexStat(latest, percent)
        }
        return out
    }

    private fun percentFromOpen(latest: BigDecimal, dayOpen: BigDecimal?): Double? {
        if (dayOpen == null || dayOpen <= BigDecimal.ZERO) return null
        return latest.subtract(dayOpen)
            .divide(dayOpen, 8, RoundingMode.HALF_UP)
            .movePointRight(2)
            .toDouble()
    }

    private val STAT_BLOCK = Regex(
        "\"([A-Za-z0-9]+)-(rls|usdt)\"\\s*:\\s*\\{([^}]*)\\}",
        RegexOption.IGNORE_CASE,
    )
    private val LATEST = Regex("\"latest\"\\s*:\\s*\"?([0-9]+(?:\\.[0-9]+)?)\"?")
    private val DAY_OPEN = Regex("\"dayOpen\"\\s*:\\s*\"?([0-9]+(?:\\.[0-9]+)?)\"?")
    private val DAY_CHANGE_PERCENT =
        Regex("\"dayChangePercent\"\\s*:\\s*\"?(-?[0-9]+(?:\\.[0-9]+)?)\"?")
}
