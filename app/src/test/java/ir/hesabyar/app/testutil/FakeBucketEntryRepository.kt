package ir.hesabyar.app.testutil

import ir.hesabyar.app.domain.model.BucketEntry
import ir.hesabyar.app.domain.model.SpendingBucket
import ir.hesabyar.app.domain.repository.BucketEntryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeBucketEntryRepository(
    initial: List<BucketEntry> = emptyList(),
) : BucketEntryRepository {

    private val state = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1L

    override fun observeForMonth(year: Int, month: Int): Flow<List<BucketEntry>> =
        state.map { entries ->
            entries.filter { it.year == year && it.month == month }
        }

    override suspend fun add(
        year: Int,
        month: Int,
        bucket: SpendingBucket,
        amountRials: Long,
    ) {
        if (amountRials <= 0L) return
        val id = nextId++
        state.update { entries ->
            entries + BucketEntry(
                id = id,
                year = year,
                month = month,
                bucket = bucket,
                amountRials = amountRials,
                createdAt = id,
            )
        }
    }

    suspend fun entries(): List<BucketEntry> = state.value

    override suspend fun delete(id: Long) {
        state.update { entries -> entries.filterNot { it.id == id } }
    }
}
