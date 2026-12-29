package ir.hesabyar.app.domain.ledger

import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType

/**
 * Pure mapping from a transaction to account balance changes.
 *
 * Keeping this outside Room makes the money direction unit-testable: income raises one
 * account, expense lowers it, and a transfer lowers the source and raises the destination by
 * the same amount. The repository multiplies by -1 to undo a row (edit/delete).
 */
object BalanceDeltas {

    fun forTransaction(transaction: Transaction): List<AccountDelta> {
        val amount = transaction.amountRials
        return when (transaction.type) {
            TransactionType.INCOME -> listOf(AccountDelta(transaction.accountId, amount))

            TransactionType.EXPENSE -> listOf(AccountDelta(transaction.accountId, -amount))

            TransactionType.INTERNAL_TRANSFER -> buildList {
                add(AccountDelta(transaction.accountId, -amount))
                transaction.targetAccountId?.let { targetId ->
                    add(AccountDelta(targetId, amount))
                }
            }
        }
    }
}

data class AccountDelta(val accountId: Long, val deltaRials: Long)
