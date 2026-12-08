package ir.hesabyar.app.domain.model

/**
 * A bank-reported balance that differs from the locally computed balance.
 *
 * Reconciliation is never silent: the user must explicitly apply or dismiss it.
 */
data class Reconciliation(
    val id: Long = 0L,
    val accountId: Long,
    val transactionId: Long? = null,
    val parsedBalanceRials: Long,
    val currentBalanceRials: Long,
    val observedAt: Long,
    val resolvedAt: Long? = null,
    val resolution: String? = null,
) {
    val isPending: Boolean get() = resolvedAt == null
}
