package ir.hesabyar.app.domain.sync

import ir.hesabyar.app.domain.model.ParsedTransaction
import kotlinx.coroutines.flow.Flow

/**
 * A source of transactions that did not come from the manual entry form.
 *
 * Implementations must be offline and must not log raw message bodies.
 */
interface TransactionSyncSource {

    /** Stable identifier used in diagnostics/tests, e.g. "sms". */
    val id: String

    fun observeIncomingTransactions(): Flow<ParsedTransaction>
}
