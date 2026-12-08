package ir.hesabyar.app.testutil

import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeTransactionRepository : TransactionRepository {

    private val state = MutableStateFlow<List<Transaction>>(emptyList())
    private val seenHashes = mutableSetOf<String>()
    private var nextId = 1L
    var lastAdded: Transaction? = null
        private set

    override fun observeAll(): Flow<List<Transaction>> = state
    override fun observeRecent(limit: Int): Flow<List<Transaction>> = state
    override fun observeForAccount(accountId: Long): Flow<List<Transaction>> = state
    override fun observeBetween(
        fromTimestamp: Long,
        toTimestamp: Long,
    ): Flow<List<Transaction>> = state

    override suspend fun add(transaction: Transaction): Long {
        val hash = transaction.rawSmsHash
        if (hash != null && !seenHashes.add(hash)) return -1L
        val id = nextId++
        val stored = transaction.copy(id = id)
        lastAdded = stored
        state.update { it + stored }
        return id
    }

    override suspend fun delete(transaction: Transaction) {
        state.update { list -> list.filterNot { it.id == transaction.id } }
    }

    override suspend fun count(): Int = state.value.size
}
