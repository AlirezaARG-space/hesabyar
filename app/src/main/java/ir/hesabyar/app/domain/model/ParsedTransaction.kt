package ir.hesabyar.app.domain.model

/**
 * A transaction parsed from an external source (currently bank SMS).
 *
 * [rawBody] is kept only in memory for tests/diagnostics; it is never written to the
 * database or logs. Persist only [hash] as the deduplication key.
 */
data class ParsedTransaction(
    val amountRials: Long,
    val type: TransactionType,
    val timestamp: Long,
    val bankName: String?,
    val sender: String,
    val lastFour: String?,
    val balanceRials: Long?,
    val rawBody: String,
    val hash: String,
    val confidence: Float,
)
