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
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1L

    override fun observeAll(): Flow<List<Category>> = state

    override fun observeByType(type: TransactionType): Flow<List<Category>> =
        state.map { list -> list.filter { it.type == type } }

    override suspend fun getAll(): List<Category> = state.value

    override suspend fun getById(id: Long): Category? =
        state.value.firstOrNull { it.id == id }

    override suspend fun getByType(type: TransactionType): List<Category> =
        state.value.filter { it.type == type }

    override suspend fun count(): Int = state.value.size

    override suspend fun insert(category: Category): Long {
        val name = category.name.trim()
        if (state.value.any { it.type == category.type && it.name.trim() == name }) return -1L
        val id = if (category.id != 0L) {
            category.id.also { nextId = maxOf(nextId, it + 1L) }
        } else {
            nextId++
        }
        state.value = state.value + category.copy(id = id, name = name)
        return id
    }

    override suspend fun insertAll(categories: List<Category>) {
        categories.forEach { category ->
            val name = category.name.trim()
            if (state.value.none { it.type == category.type && it.name.trim() == name }) {
                val id = nextId++
                state.value = state.value + category.copy(id = id, name = name)
            }
        }
    }
}
