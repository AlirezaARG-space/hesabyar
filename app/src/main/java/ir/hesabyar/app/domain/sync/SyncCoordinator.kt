package ir.hesabyar.app.domain.sync

import ir.hesabyar.app.domain.model.ParsedTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.merge
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Merges every registered transaction source into one stream.
 *
 * SMS is the only active source today; notification/API sources are documented stubs.
 */
@Singleton
class SyncCoordinator @Inject constructor(
    private val smsSource: SmsSyncSource,
    private val notificationSource: NotificationSyncSource,
    private val bankApiSource: BankApiSyncSource,
) {

    fun observeIncomingTransactions(): Flow<ParsedTransaction> = merge(
        smsSource.observeIncomingTransactions(),
        notificationSource.observeIncomingTransactions(),
        bankApiSource.observeIncomingTransactions(),
    )

    val sources: List<TransactionSyncSource> = listOf(smsSource, notificationSource, bankApiSource)
}
