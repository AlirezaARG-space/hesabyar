package ir.hesabyar.app.domain.sync

import ir.hesabyar.app.domain.model.ParsedTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Placeholder for local notification-listener ingestion (Phase 3+).
 *
 * Intentionally empty: the app has no notification-access permission and must stay
 * fully offline. It exists so the sync abstraction is proven before more sources land.
 */
@Singleton
class NotificationSyncSource @Inject constructor() : TransactionSyncSource {

    override val id: String = "notification"

    override fun observeIncomingTransactions(): Flow<ParsedTransaction> = emptyFlow()
}
