package ir.hesabyar.app.domain.model

/**
 * A bank SMS sender ID discovered in the device inbox for the account form's sender picker.
 *
 * Only the sender address, an optional derived bank name and aggregate counts leave the inbox;
 * raw message bodies are never stored, logged or exposed to the UI.
 */
data class SmsSenderCandidate(
    val sender: String,
    val bankName: String? = null,
    val messageCount: Int = 0,
    val lastSeenAt: Long = 0L,
)
