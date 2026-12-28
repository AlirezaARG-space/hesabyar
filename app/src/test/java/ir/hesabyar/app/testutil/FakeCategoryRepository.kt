package ir.hesabyar.app.testutil

import ir.hesabyar.app.domain.model.Category
import ir.hesabyar.app.domain.model.TransactionType
import ir.hesabyar.app.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeCategoryRepository(
    initial: List<Category> = emptyList(),
) : CategoryRepository {

    private val state = MutableStateFlow(initial)
    private val archivedState = MutableStateFlow<List<Category>>(emptyList())

    override fun observeAll(): Flow<List<Category>> = state

    override fun observeByType(type: TransactionType): Flow<List<Category>> =
        state.map { list -> list.filter { it.type == type } }

    override fun observeArchived(): Flow<List<Category>> = archivedState

    override suspend fun getById(id: Long): Category? =
        state.value.firstOrNull { it.id == id } ?: archivedState.value.firstOrNull { it.id == id }

    override suspend fun count(): Int = state.value.size

    override suspend fun insert(category: Category): Long {
        val nextId = (state.value.maxOfOrNull { it.id } ?: 0L) + 1L
        state.value = state.value + category.copy(id = nextId)
        return nextId
    }

    override suspend fun insertAll(categories: List<Category>) {
        state.value = state.value + categories
    }

    override suspend fun archive(categoryId: Long) {
        val target = state.value.firstOrNull { it.id == categoryId } ?: return
        state.value = state.value.filterNot { it.id == categoryId }
        archivedState.value = archivedState.value + target
    }

    override suspend fun restore(categoryId: Long) {
        val target = archivedState.value.firstOrNull { it.id == categoryId } ?: return
        archivedState.value = archivedState.value.filterNot { it.id == categoryId }
        state.value = state.value + target
    }
}
