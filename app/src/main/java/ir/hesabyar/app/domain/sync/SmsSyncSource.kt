package ir.hesabyar.app.domain.sync

import ir.hesabyar.app.domain.model.ParsedTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * In-process bridge between the Android SMS receiver and the sync pipeline.
 *
 * The receiver emits here after parsing, then persists through the ingestion use case.
 * Keeping this separate from Android APIs makes the pipeline testable on the JVM.
 */
@Singleton
class SmsSyncSource @Inject constructor() : TransactionSyncSource {

    private val incoming = MutableSharedFlow<ParsedTransaction>(extraBufferCapacity = 16)

    override val id: String = "sms"

    override fun observeIncomingTransactions(): Flow<ParsedTransaction> = incoming.asSharedFlow()

    fun emit(parsed: ParsedTransaction) {
        incoming.tryEmit(parsed)
    }
}
