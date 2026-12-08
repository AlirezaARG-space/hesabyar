package ir.hesabyar.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import ir.hesabyar.app.data.local.entity.ReconciliationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReconciliationDao {

    @Query("SELECT * FROM reconciliations WHERE resolvedAt IS NULL ORDER BY observedAt DESC")
    fun observePending(): Flow<List<ReconciliationEntity>>

    @Query("SELECT * FROM reconciliations WHERE id = :id")
    suspend fun getById(id: Long): ReconciliationEntity?

    @Insert
    suspend fun insert(entity: ReconciliationEntity): Long

    @Query(
        "UPDATE reconciliations SET resolvedAt = :resolvedAt, resolution = :resolution WHERE id = :id",
    )
    suspend fun resolve(id: Long, resolvedAt: Long, resolution: String)

    @Query("SELECT COUNT(*) FROM reconciliations WHERE resolvedAt IS NULL")
    fun observePendingCount(): Flow<Int>
}
