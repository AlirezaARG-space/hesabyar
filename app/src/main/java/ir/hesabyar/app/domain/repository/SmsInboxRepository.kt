package ir.hesabyar.app.domain.repository

import ir.hesabyar.app.domain.model.UnassignedSms
import kotlinx.coroutines.flow.Flow

interface SmsInboxRepository {
    fun observeAll(): Flow<List<UnassignedSms>>
    fun observeCount(): Flow<Int>
    suspend fun get(id: Long): UnassignedSms?
    suspend fun add(sms: UnassignedSms): Long
    suspend fun delete(id: Long)
}
