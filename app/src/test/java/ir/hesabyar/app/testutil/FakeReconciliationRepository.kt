package ir.hesabyar.app.testutil

import ir.hesabyar.app.domain.model.Reconciliation
import ir.hesabyar.app.domain.repository.ReconciliationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeReconciliationRepository : ReconciliationRepository {

    private val state = MutableStateFlow<List<Reconciliation>>(emptyList())
    private var nextId = 1L

    override fun observePending(): Flow<List<Reconciliation>> =
        state.map { list -> list.filter { it.isPending } }

    override fun observePendingCount(): Flow<Int> =
        state.map { list -> list.count { it.isPending } }

    override suspend fun add(reconciliation: Reconciliation): Long {
        val id = nextId++
        state.update { it + reconciliation.copy(id = id) }
        return id
    }

    override suspend fun apply(id: Long) {
        resolve(id, "APPLIED")
    }

    override suspend fun dismiss(id: Long) {
        resolve(id, "DISMISSED")
    }

    private fun resolve(id: Long, resolution: String) {
        state.update { list ->
            list.map {
                if (it.id == id) {
                    it.copy(resolvedAt = 1L, resolution = resolution)
                } else {
                    it
                }
            }
        }
    }

    fun stored(): List<Reconciliation> = state.value
}
