package ir.hesabyar.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import ir.hesabyar.app.domain.model.SpendingBucket

@Entity(
    tableName = "bucket_entries",
    indices = [Index(value = ["year", "month"])],
)
data class BucketEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val year: Int,
    val month: Int,
    val bucket: SpendingBucket,
    val amountRials: Long,
    val createdAt: Long,
)
