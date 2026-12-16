package ir.hesabyar.app.domain.repository

import ir.hesabyar.app.domain.model.TransactionType

sealed interface DebtLinkResult {
    data class Linked(val debtId: Long, val appliedRials: Long) : DebtLinkResult
    data class Unlinked(val debtId: Long, val releasedRials: Long) : DebtLinkResult
    data class Failed(val message: String) : DebtLinkResult
}

/**
 * Links expense transactions to debts as repayments without creating a second transaction.
 *
 * Linking adds `min(transaction amount, debt remaining)` to the debt's paid total and stores that
 * applied amount on the transaction, so unlinking, editing or deleting the transaction releases
 * exactly the same amount again. Only expenses can be linked; a settled debt (nothing remaining)
 * cannot accept new links.
 */
interface DebtLinkRepository {

    /** Manually links [transactionId] to [debtId]. Transaction must be an unlinked expense. */
    suspend fun link(transactionId: Long, debtId: Long): DebtLinkResult

    /** Removes the existing link of [transactionId] and releases the applied amount. */
    suspend fun unlink(transactionId: Long): DebtLinkResult

    /**
     * Called after an SMS expense is ingested. When the message looks like a loan/installment
     * payment and [accountId] has exactly one auto-link debt still owing money, the transaction is
     * linked to it and the debt's paid total grows by the applied amount. Returns the linked debt
     * id, or null when nothing was linked (not an expense, no keyword, no single candidate, etc.).
     */
    suspend fun autoLinkSms(
        transactionId: Long,
        accountId: Long,
        smsBody: String,
        transactionType: TransactionType,
    ): Long?
}
