package ir.hesabyar.app.domain.repository

import ir.hesabyar.app.domain.model.Transaction
import kotlinx.coroutines.flow.Flow

interface TransactionRepository {
    fun observeAll(): Flow<List<Transaction>>
    fun observeRecent(limit: Int): Flow<List<Transaction>>
    fun observeForAccount(accountId: Long): Flow<List<Transaction>>
    fun observeBetween(fromTimestamp: Long, toTimestamp: Long): Flow<List<Transaction>>

    /** Inserts the row and applies the balance delta atomically. Returns -1 when deduplicated. */
    suspend fun add(transaction: Transaction): Long

    /** Deletes the row and reverts its balance delta atomically. */
    suspend fun delete(transaction: Transaction)

    suspend fun count(): Int
}
