package ir.hesabyar.app.data.repository

import ir.hesabyar.app.data.local.dao.SmsInboxDao
import ir.hesabyar.app.data.mapper.toDomain
import ir.hesabyar.app.data.mapper.toEntity
import ir.hesabyar.app.domain.model.UnassignedSms
import ir.hesabyar.app.domain.repository.SmsInboxRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SmsInboxRepositoryImpl @Inject constructor(
    private val dao: SmsInboxDao,
) : SmsInboxRepository {

    override fun observeAll(): Flow<List<UnassignedSms>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observeCount(): Flow<Int> = dao.observeCount()

    override suspend fun get(id: Long): UnassignedSms? = dao.getById(id)?.toDomain()

    override suspend fun add(sms: UnassignedSms): Long =
        dao.insert(sms.copy(id = 0L).toEntity())

    override suspend fun delete(id: Long) {
        dao.deleteById(id)
    }
}
