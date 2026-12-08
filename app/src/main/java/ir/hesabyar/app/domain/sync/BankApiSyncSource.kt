package ir.hesabyar.app.domain.sync

import ir.hesabyar.app.domain.model.ParsedTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Placeholder for a future *offline* bank-API import (e.g. a user-supplied export file).
 *
 * It never performs network I/O. The app's only network path is the optional Nobitex
 * price read in `data/remote/`; bank data stays on-device.
 */
@Singleton
class BankApiSyncSource @Inject constructor() : TransactionSyncSource {

    override val id: String = "bank-api"

    override fun observeIncomingTransactions(): Flow<ParsedTransaction> = emptyFlow()
}
