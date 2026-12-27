package ir.hesabyar.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import ir.hesabyar.app.data.local.entity.TransactionEntity
import ir.hesabyar.app.data.local.entity.TransactionWithDetails
import ir.hesabyar.app.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow

/** Expense total for one account inside a time range; feeds the 80% / 100% budget alerts. */
data class AccountSpentRow(
    val accountId: Long,
    val spentRials: Long,
)

@Dao
interface TransactionDao {

    @Query(
        """
        SELECT t.*,
               a.bankName AS accountName,
               COALESCE(NULLIF(substr(a.cardNumber, -4), ''), substr(a.accountNumber, -4)) AS accountLastFour,
               ta.bankName AS targetAccountName,
               COALESCE(NULLIF(substr(ta.cardNumber, -4), ''), substr(ta.accountNumber, -4)) AS targetAccountLastFour,
               c.name AS categoryName,
               c.iconName AS categoryIconName,
               pm.name AS paymentMethodName
        FROM transactions t
        LEFT JOIN accounts a ON a.id = t.accountId
        LEFT JOIN accounts ta ON ta.id = t.targetAccountId
        LEFT JOIN categories c ON c.id = t.categoryId
        LEFT JOIN payment_methods pm ON pm.id = t.paymentMethodId
        ORDER BY t.timestamp DESC
        """,
    )
    fun observeAllDetailed(): Flow<List<TransactionWithDetails>>

    @Query(
        """
        SELECT t.*,
               a.bankName AS accountName,
               COALESCE(NULLIF(substr(a.cardNumber, -4), ''), substr(a.accountNumber, -4)) AS accountLastFour,
               ta.bankName AS targetAccountName,
               COALESCE(NULLIF(substr(ta.cardNumber, -4), ''), substr(ta.accountNumber, -4)) AS targetAccountLastFour,
               c.name AS categoryName,
               c.iconName AS categoryIconName,
               pm.name AS paymentMethodName
        FROM transactions t
        LEFT JOIN accounts a ON a.id = t.accountId
        LEFT JOIN accounts ta ON ta.id = t.targetAccountId
        LEFT JOIN categories c ON c.id = t.categoryId
        LEFT JOIN payment_methods pm ON pm.id = t.paymentMethodId
        ORDER BY t.timestamp DESC
        LIMIT :limit
        """,
    )
    fun observeRecentDetailed(limit: Int): Flow<List<TransactionWithDetails>>

    @Query(
        """
        SELECT t.*,
               a.bankName AS accountName,
               COALESCE(NULLIF(substr(a.cardNumber, -4), ''), substr(a.accountNumber, -4)) AS accountLastFour,
               ta.bankName AS targetAccountName,
               COALESCE(NULLIF(substr(ta.cardNumber, -4), ''), substr(ta.accountNumber, -4)) AS targetAccountLastFour,
               c.name AS categoryName,
               c.iconName AS categoryIconName,
               pm.name AS paymentMethodName
        FROM transactions t
        LEFT JOIN accounts a ON a.id = t.accountId
        LEFT JOIN accounts ta ON ta.id = t.targetAccountId
        LEFT JOIN categories c ON c.id = t.categoryId
        LEFT JOIN payment_methods pm ON pm.id = t.paymentMethodId
        WHERE t.accountId = :accountId
        ORDER BY t.timestamp DESC
        """,
    )
    fun observeForAccount(accountId: Long): Flow<List<TransactionWithDetails>>

    @Query(
        """
        SELECT t.*,
               a.bankName AS accountName,
               COALESCE(NULLIF(substr(a.cardNumber, -4), ''), substr(a.accountNumber, -4)) AS accountLastFour,
               ta.bankName AS targetAccountName,
               COALESCE(NULLIF(substr(ta.cardNumber, -4), ''), substr(ta.accountNumber, -4)) AS targetAccountLastFour,
               c.name AS categoryName,
               c.iconName AS categoryIconName,
               pm.name AS paymentMethodName
        FROM transactions t
        LEFT JOIN accounts a ON a.id = t.accountId
        LEFT JOIN accounts ta ON ta.id = t.targetAccountId
        LEFT JOIN categories c ON c.id = t.categoryId
        LEFT JOIN payment_methods pm ON pm.id = t.paymentMethodId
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

    @Query(
        """
        SELECT t.*,
               a.bankName AS accountName,
               COALESCE(NULLIF(substr(a.cardNumber, -4), ''), substr(a.accountNumber, -4)) AS accountLastFour,
               ta.bankName AS targetAccountName,
               COALESCE(NULLIF(substr(ta.cardNumber, -4), ''), substr(ta.accountNumber, -4)) AS targetAccountLastFour,
               c.name AS categoryName,
               c.iconName AS categoryIconName,
               pm.name AS paymentMethodName
        FROM transactions t
        LEFT JOIN accounts a ON a.id = t.accountId
        LEFT JOIN accounts ta ON ta.id = t.targetAccountId
        LEFT JOIN categories c ON c.id = t.categoryId
        LEFT JOIN payment_methods pm ON pm.id = t.paymentMethodId
        WHERE t.id = :id
        """,
    )
    fun observeByIdDetailed(id: Long): Flow<TransactionWithDetails?>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: Long): TransactionEntity?

    @Query("SELECT * FROM transactions ORDER BY timestamp ASC")
    suspend fun getAll(): List<TransactionEntity>

    @Query(
        """
        SELECT accountId, COALESCE(SUM(amountRials), 0) AS spentRials
        FROM transactions
        WHERE type = :type AND timestamp BETWEEN :fromTimestamp AND :toTimestamp
        GROUP BY accountId
        """,
    )
    suspend fun sumByAccount(
        type: TransactionType,
        fromTimestamp: Long,
        toTimestamp: Long,
    ): List<AccountSpentRow>

    @Query(
        """
        SELECT t.*,
               a.bankName AS accountName,
               COALESCE(NULLIF(substr(a.cardNumber, -4), ''), substr(a.accountNumber, -4)) AS accountLastFour,
               ta.bankName AS targetAccountName,
               COALESCE(NULLIF(substr(ta.cardNumber, -4), ''), substr(ta.accountNumber, -4)) AS targetAccountLastFour,
               c.name AS categoryName,
               c.iconName AS categoryIconName,
               pm.name AS paymentMethodName
        FROM transactions t
        LEFT JOIN accounts a ON a.id = t.accountId
        LEFT JOIN accounts ta ON ta.id = t.targetAccountId
        LEFT JOIN categories c ON c.id = t.categoryId
        LEFT JOIN payment_methods pm ON pm.id = t.paymentMethodId
        ORDER BY t.timestamp ASC
        """,
    )
    suspend fun getAllDetailed(): List<TransactionWithDetails>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(transaction: TransactionEntity): Long

    /** Backfills the reported balance for a message imported by an older version. */
    @Query(
        """
        UPDATE transactions
        SET balanceAfterRials = :balanceRials
        WHERE rawSmsHash = :hash AND balanceAfterRials IS NULL
        """,
    )
    suspend fun setBalanceAfter(hash: String, balanceRials: Long): Int
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(transactions: List<TransactionEntity>)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    /** Links an expense transaction to a debt and stores the amount applied to its paid total. */
    @Query(
        "UPDATE transactions SET debtId = :debtId, debtAppliedRials = :appliedRials " +
            "WHERE id = :transactionId",
    )
    suspend fun setDebtLink(transactionId: Long, debtId: Long?, appliedRials: Long?)

    /** Clears links that pointed at a debt being deleted; the expense rows themselves stay. */
    @Query(
        "UPDATE transactions SET debtId = NULL, debtAppliedRials = NULL " +
            "WHERE debtId = :debtId",
    )
    suspend fun clearDebtLinks(debtId: Long)

    @Query(
        "UPDATE transactions SET debtId = NULL, debtAppliedRials = NULL " +
            "WHERE debtId IS NOT NULL",
    )
    suspend fun clearAllDebtLinks()

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun count(): Int
}
