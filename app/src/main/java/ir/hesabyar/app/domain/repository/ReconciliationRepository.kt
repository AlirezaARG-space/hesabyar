package ir.hesabyar.app.domain.repository

import ir.hesabyar.app.domain.model.Reconciliation
import kotlinx.coroutines.flow.Flow

interface ReconciliationRepository {
    fun observePending(): Flow<List<Reconciliation>>
    fun observePendingCount(): Flow<Int>
    suspend fun add(reconciliation: Reconciliation): Long
    suspend fun apply(id: Long)
    suspend fun dismiss(id: Long)
}
