package ir.hesabyar.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import ir.hesabyar.app.data.local.entity.AccountBudgetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountBudgetDao {

    @Query("SELECT * FROM account_budgets")
    fun observeAll(): Flow<List<AccountBudgetEntity>>

    @Query("SELECT * FROM account_budgets")
    suspend fun getAll(): List<AccountBudgetEntity>

    @Query("SELECT * FROM account_budgets WHERE year = :year AND month = :month")
    fun observeMonth(year: Int, month: Int): Flow<List<AccountBudgetEntity>>

    @Query("SELECT * FROM account_budgets WHERE year = :year AND month = :month")
    suspend fun getMonth(year: Int, month: Int): List<AccountBudgetEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM account_budgets WHERE year = :year AND month = :month)")
    suspend fun hasAny(year: Int, month: Int): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(budget: AccountBudgetEntity)

    @Query("DELETE FROM account_budgets WHERE accountId = :accountId AND year = :year AND month = :month")
    suspend fun delete(accountId: Long, year: Int, month: Int)

    /** Replaces an existing limit in one transaction; ids change but the unique key does not. */
    @Transaction
    suspend fun replace(accountId: Long, year: Int, month: Int, budgetRials: Long) {
        delete(accountId, year, month)
        upsert(
            AccountBudgetEntity(
                accountId = accountId,
                year = year,
                month = month,
                budgetRials = budgetRials,
            ),
        )
    }

    @Query("DELETE FROM account_budgets")
    suspend fun deleteAll()

    @Insert
    suspend fun insertAll(budgets: List<AccountBudgetEntity>)

    @Query("SELECT COUNT(*) FROM account_budgets")
    suspend fun count(): Int
}
