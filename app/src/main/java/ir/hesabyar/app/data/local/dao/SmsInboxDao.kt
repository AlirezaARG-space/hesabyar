package ir.hesabyar.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import ir.hesabyar.app.data.local.entity.SmsInboxEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SmsInboxDao {

    @Query("SELECT * FROM sms_inbox ORDER BY receivedAt DESC")
    fun observeAll(): Flow<List<SmsInboxEntity>>

    @Query("SELECT * FROM sms_inbox WHERE id = :id")
    suspend fun getById(id: Long): SmsInboxEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: SmsInboxEntity): Long

    @Query("DELETE FROM sms_inbox WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    @Query("SELECT COUNT(*) FROM sms_inbox")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM sms_inbox")
    suspend fun count(): Int
}
