package ir.hesabyar.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import ir.hesabyar.app.data.local.entity.AccountEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {

    @Query("SELECT * FROM accounts ORDER BY isActive DESC, id ASC")
    fun observeAll(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE id = :id")
    fun observeById(id: Long): Flow<AccountEntity?>

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun getById(id: Long): AccountEntity?

    @Query("SELECT * FROM accounts ORDER BY isActive DESC, id ASC")
    suspend fun getAll(): List<AccountEntity>

    @Query("SELECT COUNT(*) FROM accounts")
    suspend fun count(): Int

    @Query("UPDATE accounts SET balanceRials = :balanceRials WHERE id = :accountId")
    suspend fun setBalance(accountId: Long, balanceRials: Long)

    @Query("UPDATE accounts SET monthlyBudgetRials = :budgetRials WHERE id = :accountId")
    suspend fun setMonthlyBudget(accountId: Long, budgetRials: Long?)

    @Query("UPDATE accounts SET budgetTag = :tag WHERE id = :accountId")
    suspend fun setBudgetTag(accountId: Long, tag: String?)

    @Insert
    suspend fun insert(account: AccountEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(accounts: List<AccountEntity>)

    @Update
    suspend fun update(account: AccountEntity)

    @Delete
    suspend fun delete(account: AccountEntity)

    @Query("DELETE FROM accounts")
    suspend fun deleteAll()

    @Query("UPDATE accounts SET balanceRials = balanceRials + :deltaRials WHERE id = :accountId")
    suspend fun adjustBalance(accountId: Long, deltaRials: Long)
}
