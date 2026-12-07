package ir.hesabyar.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import ir.hesabyar.app.data.local.entity.TransactionEntity
import ir.hesabyar.app.data.local.entity.TransactionWithDetails
import ir.hesabyar.app.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Query(
        """
        SELECT t.*,
               a.bankName AS accountName,
               ta.bankName AS targetAccountName,
               c.name AS categoryName,
               c.iconName AS categoryIconName
        FROM transactions t
        LEFT JOIN accounts a ON a.id = t.accountId
        LEFT JOIN accounts ta ON ta.id = t.targetAccountId
        LEFT JOIN categories c ON c.id = t.categoryId
        ORDER BY t.timestamp DESC
        """,
    )
    fun observeAllDetailed(): Flow<List<TransactionWithDetails>>

    @Query(
        """
        SELECT t.*,
               a.bankName AS accountName,
               ta.bankName AS targetAccountName,
               c.name AS categoryName,
               c.iconName AS categoryIconName
        FROM transactions t
        LEFT JOIN accounts a ON a.id = t.accountId
        LEFT JOIN accounts ta ON ta.id = t.targetAccountId
        LEFT JOIN categories c ON c.id = t.categoryId
        ORDER BY t.timestamp DESC
        LIMIT :limit
        """,
    )
    fun observeRecentDetailed(limit: Int): Flow<List<TransactionWithDetails>>

    @Query(
        """
        SELECT t.*,
               a.bankName AS accountName,
               ta.bankName AS targetAccountName,
               c.name AS categoryName,
               c.iconName AS categoryIconName
        FROM transactions t
        LEFT JOIN accounts a ON a.id = t.accountId
        LEFT JOIN accounts ta ON ta.id = t.targetAccountId
        LEFT JOIN categories c ON c.id = t.categoryId
        WHERE t.accountId = :accountId
        ORDER BY t.timestamp DESC
        """,
    )
    fun observeForAccount(accountId: Long): Flow<List<TransactionWithDetails>>

    @Query(
        """
        SELECT t.*,
               a.bankName AS accountName,
               ta.bankName AS targetAccountName,
               c.name AS categoryName,
               c.iconName AS categoryIconName
        FROM transactions t
        LEFT JOIN accounts a ON a.id = t.accountId
        LEFT JOIN accounts ta ON ta.id = t.targetAccountId
        LEFT JOIN categories c ON c.id = t.categoryId
        WHERE t.timestamp BETWEEN :fromTimestamp AND :toTimestamp
        ORDER BY t.timestamp DESC
        """,
    )
    fun observeBetween(
        fromTimestamp: Long,
        toTimestamp: Long,
    ): Flow<List<TransactionWithDetails>>

    @Query(
        """
        SELECT COALESCE(SUM(amountRials), 0)
        FROM transactions
        WHERE type = :type AND timestamp BETWEEN :fromTimestamp AND :toTimestamp
        """,
    )
    fun observeTotal(
        type: TransactionType,
        fromTimestamp: Long,
        toTimestamp: Long,
    ): Flow<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(transaction: TransactionEntity): Long

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun count(): Int
}
