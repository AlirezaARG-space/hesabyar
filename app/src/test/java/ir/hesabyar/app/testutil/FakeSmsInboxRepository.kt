package ir.hesabyar.app.testutil

import ir.hesabyar.app.domain.model.UnassignedSms
import ir.hesabyar.app.domain.repository.SmsInboxRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeSmsInboxRepository : SmsInboxRepository {

    private val state = MutableStateFlow<List<UnassignedSms>>(emptyList())
    private var nextId = 1L

    override fun observeAll(): Flow<List<UnassignedSms>> = state

    override fun observeCount(): Flow<Int> = state.map { it.size }

    override suspend fun get(id: Long): UnassignedSms? =
        state.value.firstOrNull { it.id == id }

    override suspend fun add(sms: UnassignedSms): Long {
        if (state.value.any { it.hash == sms.hash }) return -1L
        val id = nextId++
        state.update { it + sms.copy(id = id) }
        return id
    }

    override suspend fun delete(id: Long) {
        state.update { list -> list.filterNot { it.id == id } }
    }

    fun stored(): List<UnassignedSms> = state.value
}
