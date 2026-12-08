package ir.hesabyar.app.domain.model

/**
 * A parsed bank SMS that could not be assigned to a single account.
 *
 * Only a short preview of the body is retained; the full SMS is never stored or logged.
 */
data class UnassignedSms(
    val id: Long = 0L,
    val amountRials: Long,
    val type: TransactionType,
    val timestamp: Long,
    val bankName: String? = null,
    val sender: String,
    val lastFour: String? = null,
    val balanceRials: Long? = null,
    val hash: String,
    val confidence: Float,
    val receivedAt: Long,
    val reason: String,
    val bodyPreview: String,
)
