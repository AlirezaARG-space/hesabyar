package ir.hesabyar.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import ir.hesabyar.app.data.local.entity.DebtEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DebtDao {

    @Query("SELECT * FROM debts ORDER BY id ASC")
    fun observeAll(): Flow<List<DebtEntity>>

    @Query("SELECT * FROM debts ORDER BY id ASC")
    suspend fun getAll(): List<DebtEntity>

    @Query("SELECT * FROM debts WHERE id = :id")
    suspend fun getById(id: Long): DebtEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(debt: DebtEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(debts: List<DebtEntity>)

    @Delete
    suspend fun delete(debt: DebtEntity)

    @Query("DELETE FROM debts WHERE id = :id")
    suspend fun deleteById(id: Long)

    /**
     * Adds a repayment in one statement. `MIN` caps the paid total at the original amount so a
     * stale UI can never push paid above the debt.
     */
    @Query(
        "UPDATE debts SET paidAmountRials = MIN(totalAmountRials, paidAmountRials + :deltaRials) " +
            "WHERE id = :id",
    )
    suspend fun addPayment(id: Long, deltaRials: Long)

    /** Releases a previously applied repayment (unlink/edit/delete); never goes below zero. */
    @Query(
        "UPDATE debts SET paidAmountRials = MAX(0, paidAmountRials - :deltaRials) " +
            "WHERE id = :id",
    )
    suspend fun subtractPayment(id: Long, deltaRials: Long)

    @Query("DELETE FROM debts")
    suspend fun deleteAll()
}
