package ir.hesabyar.app.testutil

import ir.hesabyar.app.domain.model.Transaction
import ir.hesabyar.app.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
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

    override fun observeById(id: Long): Flow<Transaction?> =
        state.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun getById(id: Long): Transaction? =
        state.value.firstOrNull { it.id == id }

    override suspend fun getAll(): List<Transaction> = state.value

    override suspend fun getAllDetailed(): List<Transaction> = state.value

    override suspend fun add(transaction: Transaction): Long {
        val hash = transaction.rawSmsHash
        if (hash != null && !seenHashes.add(hash)) return -1L
        val id = if (transaction.id != 0L) {
            nextId = maxOf(nextId, transaction.id + 1)
            transaction.id
        } else {
            nextId++
        }
        val stored = transaction.copy(id = id)
        lastAdded = stored
        state.update { it + stored }
        return id
    }

    override suspend fun update(transaction: Transaction) {
        val previous = state.value.firstOrNull { it.id == transaction.id }
            ?: throw IllegalArgumentException("not found")
        state.update { list ->
            list.map { if (it.id == transaction.id) transaction.copy(rawSmsHash = previous.rawSmsHash) else it }
        }
    }

    override suspend fun delete(transaction: Transaction) {
        state.update { list -> list.filterNot { it.id == transaction.id } }
    }

    override suspend fun setBalanceAfterForHash(hash: String, balanceRials: Long): Int {
        var updated = 0
        state.update { list ->
            list.map {
                if (it.rawSmsHash == hash && it.balanceAfterRials == null) {
                    updated++
                    it.copy(balanceAfterRials = balanceRials)
                } else {
                    it
                }
            }
        }
        return updated
    }

    override suspend fun setAttachmentUri(transactionId: Long, attachmentUri: String?): Int {
        var updated = 0
        state.update { list ->
            list.map {
                if (it.id == transactionId) {
                    updated++
                    it.copy(attachmentUri = attachmentUri)
                } else {
                    it
                }
            }
        }
        return updated
    }

    override suspend fun count(): Int = state.value.size
}
