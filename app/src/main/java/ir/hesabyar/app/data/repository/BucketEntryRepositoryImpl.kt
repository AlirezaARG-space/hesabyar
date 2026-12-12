package ir.hesabyar.app.data.repository

import ir.hesabyar.app.data.local.dao.BucketEntryDao
import ir.hesabyar.app.data.local.entity.BucketEntryEntity
import ir.hesabyar.app.data.mapper.toDomain
import ir.hesabyar.app.domain.model.BucketEntry
import ir.hesabyar.app.domain.model.SpendingBucket
import ir.hesabyar.app.domain.repository.BucketEntryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BucketEntryRepositoryImpl @Inject constructor(
    private val bucketEntryDao: BucketEntryDao,
) : BucketEntryRepository {

    override fun observeForMonth(year: Int, month: Int): Flow<List<BucketEntry>> =
        bucketEntryDao.observeForMonth(year, month)
            .map { entities -> entities.map { it.toDomain() } }

    override suspend fun add(
        year: Int,
        month: Int,
        bucket: SpendingBucket,
        amountRials: Long,
    ) {
        if (amountRials <= 0L) return
        bucketEntryDao.insert(
            BucketEntryEntity(
                year = year,
                month = month,
                bucket = bucket,
                amountRials = amountRials,
                createdAt = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun delete(id: Long) {
        if (id <= 0L) return
        bucketEntryDao.deleteById(id)
    }
}
