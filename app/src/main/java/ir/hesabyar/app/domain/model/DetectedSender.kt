package ir.hesabyar.app.domain.model

/**
 * A message sender seen in the inbox that no account claims yet. Shown in Settings so the
 * user can attach the real bank sender ID to an account instead of guessing it by hand.
 */
data class DetectedSender(
    val sender: String,
    val bankName: String? = null,
    val messageCount: Int = 1,
    val lastSeenAt: Long = 0L,
)
