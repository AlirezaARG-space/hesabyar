package ir.hesabyar.app.domain.repository

import ir.hesabyar.app.domain.model.BucketEntry
import ir.hesabyar.app.domain.model.SpendingBucket
import kotlinx.coroutines.flow.Flow

interface BucketEntryRepository {

    /** Entries recorded for one Jalali month, oldest first. */
    fun observeForMonth(year: Int, month: Int): Flow<List<BucketEntry>>

    /** Adds [amountRials] on top of the bucket's total for that month; non-positive is ignored. */
    suspend fun add(year: Int, month: Int, bucket: SpendingBucket, amountRials: Long)

    /** Removes one recorded amount so a wrong entry can be undone. */
    suspend fun delete(id: Long)
}
