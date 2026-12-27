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
    /**
     * Last five digits of the account number (`شماره حساب`) printed in the message, when
     * present. Used to pick the right account when a sender ID belongs to more than one,
     * and as a fallback for banks that rotate their SMS short codes.
     */
    val accountSuffix: String? = null,
    /**
     * True when the direction came from an explicit trailing `+`/`-`. Unsigned messages
     * can be cross-checked against the bank's reported balance during ingest.
     */
    val signProvided: Boolean = false,
    /** Optional canonical payment method name inferred from SMS wording (e.g. کارت‌به‌کارت, کارتخوان). */
    val paymentMethodHint: String? = null,
)
