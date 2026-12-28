package ir.hesabyar.app.domain.repository

import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow

interface TransactionRepository {
    fun observeAll(): Flow<List<Transaction>>
    fun observeRecent(limit: Int): Flow<List<Transaction>>
    fun observeForAccount(accountId: Long): Flow<List<Transaction>>
    fun observeBetween(fromTimestamp: Long, toTimestamp: Long): Flow<List<Transaction>>
    fun observeById(id: Long): Flow<Transaction?>
    suspend fun getById(id: Long): Transaction?
    suspend fun getAll(): List<Transaction>

    /** Category ids this type of transaction used most recently (newest first). */
    suspend fun recentCategoryIds(type: TransactionType, limit: Int): List<Long>

    /** Same rows as [getAll] but with account/category names joined for export and detail. */
    suspend fun getAllDetailed(): List<Transaction>

    /** Inserts the row and applies the balance delta atomically. Returns -1 when deduplicated. */
    suspend fun add(transaction: Transaction): Long

    /** Replaces an existing row and moves both balance deltas atomically. */
    suspend fun update(transaction: Transaction)

    /** Deletes the row and reverts its balance delta atomically. */
    suspend fun delete(transaction: Transaction)

    /**
     * Stores the bank-reported balance for an already imported SMS (identified by hash).
     * Used to backfill rows imported by versions that did not persist `مانده`.
     */
    suspend fun setBalanceAfterForHash(hash: String, balanceRials: Long): Int

    suspend fun count(): Int
}
