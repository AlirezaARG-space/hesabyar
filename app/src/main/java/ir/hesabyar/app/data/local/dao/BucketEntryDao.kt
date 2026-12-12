package ir.hesabyar.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import ir.hesabyar.app.data.local.entity.BucketEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BucketEntryDao {

    @Query(
        "SELECT * FROM bucket_entries WHERE year = :year AND month = :month " +
            "ORDER BY createdAt ASC, id ASC",
    )
    fun observeForMonth(year: Int, month: Int): Flow<List<BucketEntryEntity>>

    @Query("SELECT * FROM bucket_entries ORDER BY id ASC")
    suspend fun getAll(): List<BucketEntryEntity>

    @Insert
    suspend fun insert(entry: BucketEntryEntity): Long

    @Insert
    suspend fun insertAll(entries: List<BucketEntryEntity>)

    @Query("DELETE FROM bucket_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM bucket_entries")
    suspend fun deleteAll()
}
